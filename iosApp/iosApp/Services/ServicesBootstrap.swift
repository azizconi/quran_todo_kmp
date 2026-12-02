import BackgroundTasks
import ComposeApp
import UIKit
import UserNotifications

/// The one place that connects the Swift services to the shared layer (task IOS-S2).
///
/// Call `ServicesBootstrap.register()` once, in `iOSApp.init()`, right after `KoinInitializerKt.InitKoinIos()`.
/// It registers the Swift hooks (widget reload, PDF, share sheet, review), the notification delegate (deep links and the "In an hour"
/// action), the background refresh task of the reminders, and the foreground observer; then it tells the shared layer that the app started.
///
/// Optional, for downloads that finish while the app is not running: add
/// `@UIApplicationDelegateAdaptor(ServicesAppDelegate.self) var appDelegate` to the `App` struct.
enum ServicesBootstrap {
    /// The identifier in `BGTaskSchedulerPermittedIdentifiers` (Info.plist).
    static let refreshTaskId = "tj.app.quran-todo.reminders.refresh"
    private static var registered = false

    @MainActor
    static func register() {
        guard !registered else { return }
        registered = true

        IosServices.shared.hooks = SwiftPlatformHooks()
        // Analytics + Crashlytics: always on in Release (owner decision 2026-12-01, docs/redesign/ANALYTICS_FULL_PLAN.md);
        // a Debug build only prints the events to the console.
        FirebaseTelemetryBackend.register()
        // «После аята читать перевод»: the system voice reads the translation between two ayahs.
        IosUi.shared.setTranslationVoice(backend: SpeechTranslationVoice.shared)
        UNUserNotificationCenter.current().delegate = NotificationRouter.shared

        BGTaskScheduler.shared.register(forTaskWithIdentifier: refreshTaskId, using: nil) { task in
            guard let task = task as? BGAppRefreshTask else { return }
            handleRefresh(task)
        }

        let center = NotificationCenter.default
        center.addObserver(forName: UIApplication.willEnterForegroundNotification, object: nil, queue: .main) { _ in
            IosServicesRuntime.shared.onForeground()
            IosUsage.shared.runWeeklySummaryIfDue()
        }
        center.addObserver(forName: UIApplication.didEnterBackgroundNotification, object: nil, queue: .main) { _ in
            scheduleRefresh()
        }

        // The speech model download is a background session: create it now, so a transfer of an earlier run is picked up again.
        ModelDownloader.shared.activate()

        SyncCenter.shared.start()
        IosServicesRuntime.shared.onLaunch()
        IosUsage.shared.runWeeklySummaryIfDue()
    }

    /// Asks the system for a refresh in about six hours (it decides when, and whether).
    static func scheduleRefresh() {
        let request = BGAppRefreshTaskRequest(identifier: refreshTaskId)
        request.earliestBeginDate = Date(timeIntervalSinceNow: 6 * 3600)
        try? BGTaskScheduler.shared.submit(request)
    }

    private static func handleRefresh(_ task: BGAppRefreshTask) {
        scheduleRefresh()
        // The system may call the expiration handler on any queue while the Kotlin callback arrives on another: one lock decides who completes the task.
        let lock = NSLock()
        var finished = false
        func finish(success: Bool) {
            lock.lock()
            let first = !finished
            finished = true
            lock.unlock()
            if first { task.setTaskCompleted(success: success) }
        }
        let job = IosServicesRuntime.shared.refreshReminders { ok in
            finish(success: ok.boolValue)
        }
        task.expirationHandler = {
            job.cancel(cause: nil)
            finish(success: false)
        }
    }
}

/// Only for the transfer of files of background `URLSession` events: the speech model session is ours, the others go to the shared layer.
final class ServicesAppDelegate: NSObject, UIApplicationDelegate {
    func application(
        _ application: UIApplication,
        handleEventsForBackgroundURLSession identifier: String,
        completionHandler: @escaping () -> Void
    ) {
        if identifier == ModelDownloader.identifier {
            // The speech model: the downloader calls the handler when its session has delivered the events.
            ModelDownloader.shared.setBackgroundCompletion(completionHandler)
        } else {
            IosServicesRuntime.shared.handleBackgroundSessionEvents(completion: completionHandler)
        }
    }
}
