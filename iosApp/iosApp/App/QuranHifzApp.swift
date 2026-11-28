import ComposeApp
import SwiftUI

@main
struct QuranHifzApp: App {
    @UIApplicationDelegateAdaptor(ServicesAppDelegate.self) private var appDelegate
    private let env: AppEnvironment
    @State private var router = Router()
    private let showOnboardingAtLaunch: Bool
    private let whatsNewPending: Bool
    private let updateWelcomePending: Bool

    init() {
        // The source profile first: audio, word timings and meanings, tajweed and translations all ask it (task G).
        #if DEBUG
        let debugBuild = true
        #else
        let debugBuild = false
        #endif
        let info = Bundle.main
        IosSources.shared.configure(debug: debugBuild,
                                    clientId: info.object(forInfoDictionaryKey: "QFClientId") as? String,
                                    clientSecret: info.object(forInfoDictionaryKey: "QFClientSecret") as? String,
                                    environment: info.object(forInfoDictionaryKey: "QFEnvironment") as? String)
        KoinInitializerKt.InitKoinIos()
        ServicesBootstrap.register()
        #if DEBUG
        // QA: `-qhSeedDemo YES` passes the onboarding, fills the database (a plan, history, hard ayahs) in `.task` below.
        if UserDefaults.standard.bool(forKey: "qhSeedDemo") { IosDebugSeed.shared.passOnboarding() }
        #endif
        // The gate first (it marks an existing user as having passed), then the What's-new decision that reads it.
        let gate = IosStartup.shared.resolveGate()
        showOnboardingAtLaunch = gate.showsOnboarding
        // The welcome for people who updated (phase 5) replaces the older "What's new" sheet: one of them, never both.
        updateWelcomePending = IosStartup.shared.updateWelcomePending(gate: gate)
        whatsNewPending = IosStartup.shared.whatsNewPending() && !updateWelcomePending
        env = AppEnvironment.shared
        QhHaptics.shared.prepare()
        QhTips.configure()
        HifzPlusStore.shared.start()
    }

    @ViewBuilder private var rootView: some View {
        #if DEBUG
        // The recitation lab (Движок-1) instead of the app: `-qhVoiceLab YES`.
        if UserDefaults.standard.bool(forKey: "qhVoiceLab") {
            RecitationDebugView()
        } else {
            AppRoot(showOnboardingAtLaunch: showOnboardingAtLaunch, whatsNewPending: whatsNewPending, updateWelcomePending: updateWelcomePending)
        }
        #else
        AppRoot(showOnboardingAtLaunch: showOnboardingAtLaunch, whatsNewPending: whatsNewPending, updateWelcomePending: updateWelcomePending)
        #endif
    }

    var body: some Scene {
        WindowGroup {
            QhThemeRoot(settings: env.theme) {
                rootView
            }
            .qhTracksTouch()
            .qhToastHost(env.toaster)
            .environment(env)
            .environment(env.copy)
            .environment(router)
            .onOpenURL { _ = router.open(url: $0) }
            .task {
                // A tapped reminder: the link of a cold start waits in the router of notifications, later ones come live.
                NotificationRouter.shared.onLink = { url in _ = router.open(url: url) }
                if let url = NotificationRouter.shared.consumePendingURL() { _ = router.open(url: url) }
                #if DEBUG
                if UserDefaults.standard.bool(forKey: "qhSeedDemo") {
                    do { try await IosDebugSeed.shared.seed(withKhatm: UserDefaults.standard.bool(forKey: "qhSeedKhatm")) } catch { NSLog("SEEDFAIL \(error)") }
                }
                // QA and screenshots: `-qhTajweed YES` / `-qhMushaf YES` switch the reader prefs for a capture.
                // Only when the argument is passed, so an ordinary debug run keeps the reader settings.
                if UserDefaults.standard.object(forKey: "qhTajweed") != nil {
                    IosUi.shared.uiPrefs.setTajweed(value: UserDefaults.standard.bool(forKey: "qhTajweed"))
                }
                if UserDefaults.standard.object(forKey: "qhMushaf") != nil {
                    IosUi.shared.uiPrefs.setReaderLayout(value: UserDefaults.standard.bool(forKey: "qhMushaf") ? .mushaf : .list)
                }
                // QA and screenshots: `-qhOpen quranhifz://plan` as a launch argument opens that place (simulator taps are not scriptable).
                if let link = UserDefaults.standard.string(forKey: "qhOpen"), let url = URL(string: link) {
                    try? await Task.sleep(for: .milliseconds(600))
                    _ = router.open(url: url)
                }
                #endif
            }
        }
    }
}

/// Onboarding or the main tabs, with a cross-fade between them when the onboarding ends.
struct AppRoot: View {
    let whatsNewPending: Bool
    @State private var onboarding: Bool
    @State private var showUpdateWelcome = false
    private let updateWelcomePending: Bool
    @Environment(Router.self) private var router
    @Environment(\.qh) private var qh

    init(showOnboardingAtLaunch: Bool, whatsNewPending: Bool, updateWelcomePending: Bool) {
        self.whatsNewPending = whatsNewPending
        self.updateWelcomePending = updateWelcomePending
        _onboarding = State(initialValue: showOnboardingAtLaunch)
    }

    var body: some View {
        ZStack {
            qh.colors.bg.ignoresSafeArea()
            if onboarding {
                OnboardingView { exit in
                    router.finishedOnboarding(exit)
                    withQhAnimation(QhMotion.emphasized(QhMotion.long)) { onboarding = false }
                }
                .transition(.opacity)
            } else {
                MainTabs(whatsNewPending: whatsNewPending)
                    .transition(.opacity)
            }
        }
        .background(ListeningActivityHost())
        .task {
            // Once per launch, after the launch gate and the first frame of the tabs; the sheet itself marks the welcome as seen.
            guard updateWelcomePending, !onboarding else { return }
            try? await Task.sleep(for: .milliseconds(500))
            showUpdateWelcome = true
        }
        .sheet(isPresented: $showUpdateWelcome) {
            UpdateWelcomeView()
        }
    }
}
