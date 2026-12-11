import ComposeApp
import SwiftUI

@main
struct QuranHifzApp: App {
    @UIApplicationDelegateAdaptor(ServicesAppDelegate.self) private var appDelegate
    @Environment(\.scenePhase) private var scenePhase
    private let env: AppEnvironment
    @State private var router = Router()
    private let showOnboardingAtLaunch: Bool
    private let updateWelcomePending: Bool

    init() {
        // The source profile first: audio, word timings and meanings, tajweed and translations all ask it (task G).
        #if DEBUG
        let debugBuild = true
        #else
        let debugBuild = false
        #endif
        let info = Bundle.main
        // The Quran Foundation client secret is NOT in the bundle (anyone can read an Info.plist). Without it the profile has no
        // Quran Foundation credentials and the features that need the token (word timings and word meanings, QF-hosted reciters)
        // fall back as documented in IosSources.
        // TODO(token proxy): when the owner runs a token proxy, read its URL from the Info.plist key `QF_TOKEN_PROXY_URL` and
        // let the Kotlin client fetch the token from it instead of using a secret.
        #if DEBUG
        // Local runs only: the secret comes from the scheme's environment (QF_CLIENT_SECRET), never from a file in the app.
        let debugSecret = ProcessInfo.processInfo.environment["QF_CLIENT_SECRET"]
        #else
        let debugSecret: String? = nil
        #endif
        IosSources.shared.configure(debug: debugBuild,
                                    clientId: info.object(forInfoDictionaryKey: "QFClientId") as? String,
                                    clientSecret: debugSecret,
                                    environment: info.object(forInfoDictionaryKey: "QFEnvironment") as? String)
        KoinInitializerKt.InitKoinIos()
        ServicesBootstrap.register()
        #if DEBUG
        // QA: `-qhSeedDemo YES` passes the onboarding, fills the database (a plan, history, hard ayahs) in `.task` below.
        if UserDefaults.standard.bool(forKey: "qhSeedDemo") {
            IosDebugSeed.shared.passOnboarding()
            IosUi.shared.uiPrefs.setScrollHintDone() // DEBUG screenshots: no «Листайте вверх» hint over the feed
            IosUi.shared.uiPrefs.setTranslationOfferAnswered(value: true) // DEBUG screenshots: no "turn on translation?" question in the reader
        }
        // A native reader checks an edition before it is approved: `-qhTranslationReview YES` (AGENTS.md: the human check).
        if UserDefaults.standard.bool(forKey: "qhTranslationReview") { TranslationCatalog.shared.reviewMode = true }
        #endif
        // The gate first (it marks an existing user as having passed), then the welcome decision that reads it.
        let gate = IosStartup.shared.resolveGate()
        showOnboardingAtLaunch = gate.showsOnboarding
        // The welcome for people who updated (phase 5): once, never on a new install.
        #if DEBUG
        // QA and screenshots: `-qhUpdateWelcome YES` shows the welcome after an update, `NO` hides it (with `-qhSeedDemo YES` so the onboarding is passed).
        updateWelcomePending = UserDefaults.standard.string(forKey: "qhUpdateWelcome") == "NO" ? false : (IosStartup.shared.updateWelcomePending(gate: gate) || UserDefaults.standard.bool(forKey: "qhUpdateWelcome"))
        #else
        updateWelcomePending = IosStartup.shared.updateWelcomePending(gate: gate)
        #endif
        env = AppEnvironment.shared
        QhHaptics.shared.prepare()
        QhTips.configure()
        HifzPlusStore.shared.start()
        MetaAttribution.start(onboardingCompleted: IosStartup.shared.flags().completed)
    }

    @ViewBuilder private var rootView: some View {
        #if DEBUG
        // The recitation lab (Движок-1) instead of the app: `-qhVoiceLab YES`.
        if UserDefaults.standard.bool(forKey: "qhVoiceLab") {
            RecitationDebugView()
        } else {
            AppRoot(showOnboardingAtLaunch: showOnboardingAtLaunch, updateWelcomePending: updateWelcomePending)
                .modifier(DebugTranslationPicker()) // DEBUG screenshots
        }
        #else
        AppRoot(showOnboardingAtLaunch: showOnboardingAtLaunch, updateWelcomePending: updateWelcomePending)
        #endif
    }

    var body: some Scene {
        WindowGroup {
            QhThemeRoot(settings: env.theme) {
                rootView.qhKnownBar()
            }
            .qhTracksTouch()
            .qhSplash()
            .qhToastHost(env.toaster)
            .environment(env)
            .environment(env.copy)
            .environment(router)
            .onOpenURL { _ = router.open(url: $0) }
            // The app in front and in the background (`app_opened` / `app_closed` / `screen_time`). `.inactive` (Control Center, a call
            // banner) is not a close. The first `.active` of a launch comes before `onChange` can see it, so the task asks once.
            .onChange(of: scenePhase) { _, phase in
                if phase == .active {
                    AppSessionTelemetry.shared.foreground()
                    NotificationAnalytics.countDelivered()
                    MetaAttribution.askTrackingIfDue(onboardingCompleted: IosStartup.shared.flags().completed, welcomePending: updateWelcomePending)
                } else if phase == .background {
                    AppSessionTelemetry.shared.background()
                }
            }
            .task {
                // The first screen is up: the background queue (the chosen translation, then the whole Quran) starts a second later.
                IosStartup.shared.startBackgroundWarmup()
                // Idle: when the recitation model is already on the phone, open its session now so the first recitation starts at once.
                if VoiceEngineHost.shared.modelIsOnPhone {
                    Task(priority: .utility) {
                        try? await Task.sleep(for: .seconds(4))
                        _ = try? await VoiceEngineHost.shared.load()
                    }
                }
                if scenePhase == .active {
                    AppSessionTelemetry.shared.foreground()
                    NotificationAnalytics.countDelivered()
                    MetaAttribution.askTrackingIfDue(onboardingCompleted: IosStartup.shared.flags().completed, welcomePending: updateWelcomePending)
                }
                // A tapped reminder: the link of a cold start waits in the router of notifications, later ones come live.
                NotificationRouter.shared.onLink = { url in _ = router.open(url: url, source: "notification") }
                if let url = NotificationRouter.shared.consumePendingURL() { _ = router.open(url: url, source: "notification") }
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
                // QA and screenshots: `-qhView translation` saves that view of the reader (a key of `ReaderView`: arabic_translation,
                // translation, arabic, pages), for the views that otherwise need a tap in «Aa».
                if let key = UserDefaults.standard.string(forKey: "qhView"), let view = ReaderView.companion.fromKey(key: key) {
                    IosUi.shared.uiPrefs.setReaderView(value: view, source: AnalyticsValues.shared.SOURCE_UNKNOWN)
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
    @State private var onboarding: Bool
    @State private var showUpdateWelcome = false
    @State private var showAutoPaywall = false
    private let updateWelcomePending: Bool
    @Environment(Router.self) private var router
    @Environment(\.qh) private var qh

    init(showOnboardingAtLaunch: Bool, updateWelcomePending: Bool) {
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
                MainTabs()
                    .transition(.opacity)
            }
        }
        // Live Activity of listening is off: it duplicates the system "Now Playing" (phase 5 review no. 16); ListeningActivityHost stays for later.
        .task {
            // Once per launch, after the launch gate and the first frame of the tabs; the sheet itself marks the welcome as seen.
            guard updateWelcomePending, !onboarding else { return }
            try? await Task.sleep(for: .milliseconds(500))
            showUpdateWelcome = true
        }
        .fullScreenCover(isPresented: $showUpdateWelcome, onDismiss: { Track.coverClosed() }) {
            // Its steps report themselves (Kotlin); closing it puts the time back on the screen below.
            UpdateWelcomeView()
                .onAppear { Track.coverOpened(AnalyticsScreens.shared.UPDATE_WELCOME_CHANGES) }
                .trackDismiss("update_welcome")
        }
        // The paywall comes once, after the first finished lesson: when the lesson cover is closed and the request is waiting.
        .onChange(of: router.showLesson) { _, _ in presentAutoPaywallIfDue() }
        .onChange(of: HifzPlusStore.shared.autoPaywallPending) { _, _ in presentAutoPaywallIfDue() }
        .fullScreenCover(isPresented: $showAutoPaywall) { PaywallView() }
    }

    private func presentAutoPaywallIfDue() {
        let store = HifzPlusStore.shared
        guard store.autoPaywallPending, !router.showLesson, !onboarding, !showUpdateWelcome else { return }
        store.consumeAutoPaywall()
        guard store.isAvailable, !store.isPlus else { return }
        showAutoPaywall = true
    }
}
