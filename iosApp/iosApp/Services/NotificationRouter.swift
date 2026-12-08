import ComposeApp
import UIKit
import UserNotifications

/// The delegate of the notification centre: a banner while the app is open, the deep link when a reminder is tapped, and the
/// "In an hour" action (one more notification, 60 minutes from now, with the same text).
///
/// A tap opens `quranhifz://lesson` (or `quranhifz://reader?surah=&ayah=`) through the system, which reaches the app's `onOpenURL`.
/// `pendingURL` keeps the last link until the shell has consumed it (a cold start from a tap happens before the views exist).
final class NotificationRouter: NSObject, UNUserNotificationCenterDelegate {
    static let shared = NotificationRouter()

    /// A link from a tap that no one has handled yet; the shell reads and clears it.
    private(set) var pendingURL: URL?

    /// Set by the shell: called on the main thread with the link of a tapped notification.
    var onLink: ((URL) -> Void)?

    func consumePendingURL() -> URL? {
        defer { pendingURL = nil }
        return pendingURL
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification
    ) async -> UNNotificationPresentationOptions {
        NotificationAnalytics.logShown(notification)
        return [.banner, .sound, .list]
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse
    ) async {
        // Shown / opened / swiped away, before anything below can return early.
        NotificationAnalytics.logResponse(response)
        let content = response.notification.request.content
        if response.actionIdentifier == IosReminderPlanner.companion.ACTION_SNOOZE {
            snooze(content, center: center)
            return
        }
        // The ayah notifications: "Read" opens the ayah like a tap, "Share" opens it with the share sheet over it.
        let ayah = IosAyahNotifPlanner.shared
        let isAyah = content.categoryIdentifier == ayah.CATEGORY
        let action = response.actionIdentifier
        guard action == UNNotificationDefaultActionIdentifier || (isAyah && (action == ayah.ACTION_READ || action == ayah.ACTION_SHARE)),
              let text = content.userInfo["url"] as? String,
              let link = URL(string: text) else { return }
        // Notifications scheduled before the update (up to 28 days ahead, and delivered ones in Notification Center) carry a link
        // without the mark; the ayah notification shows the translation, so its tap opens the reader with it.
        let url = (isAyah ? URL(string: DeepLink.shared.withTranslation(url: link.absoluteString)) : nil) ?? link
        if isAyah {
            let theme = content.userInfo[ayah.KEY_THEME] as? String
            let how = action == ayah.ACTION_SHARE ? IosAyahNotif.shared.actionShare
                : action == ayah.ACTION_READ ? IosAyahNotif.shared.actionRead : IosAyahNotif.shared.actionTap
            IosAyahNotif.shared.opened(theme: theme, action: how)
        }
        await MainActor.run {
            if let onLink {
                onLink(url)
            } else {
                // Cold start: the shell has not attached yet; it consumes the link once its task runs. Not also through the system
                // (`UIApplication.open` -> `onOpenURL`), or the place would open twice.
                pendingURL = url
            }
        }
        if isAyah, action == ayah.ACTION_SHARE, let share = content.userInfo[ayah.KEY_SHARE] as? String {
            // Not a fixed wait: the sheet comes when the app is active, the shell has taken the link and the navigation has settled.
            await AyahShareSheet.presentWhenSettled(text: share) { NotificationRouter.shared.pendingURL == nil }
        }
    }

    private func snooze(_ content: UNNotificationContent, center: UNUserNotificationCenter) {
        let copy = (content.mutableCopy() as? UNMutableNotificationContent) ?? UNMutableNotificationContent()
        let trigger = UNTimeIntervalNotificationTrigger(timeInterval: 3600, repeats: false)
        center.add(UNNotificationRequest(identifier: "\(IosReminderPlanner.companion.ID_PREFIX).snooze", content: copy, trigger: trigger))
    }
}
