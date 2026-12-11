import ComposeApp
import Foundation

/// The Firebase Analytics + Crashlytics side of the telemetry (docs/redesign/ANALYTICS_FULL_PLAN.md).
///
/// Analytics is always on (owner decision 2026-12-01): no switch in Settings, no question in onboarding. Rules this backend keeps:
/// - collection starts off (`Info.plist` `FIREBASE_ANALYTICS_COLLECTION_ENABLED = NO`) and `init` switches it on for App Store installs
///   only, so a TestFlight build never sends a single analytics event, not even the automatic `first_open`;
/// - IDFA only for counting installs from our own Google Ads: the `FirebaseAnalytics` product (with identity support) is linked, so the
///   IDFA is read only after the person allows tracking in the ATT prompt (MetaAttribution asks once, after onboarding); ads are never
///   personalized (`GOOGLE_ANALYTICS_DEFAULT_ALLOW_AD_PERSONALIZATION_SIGNALS = NO`, `GOOGLE_ANALYTICS_IDFV_COLLECTION_ENABLED = NO`);
/// - no automatic `screen_view` (`FirebaseAutomaticScreenReportingEnabled = NO` in `Info.plist`): the only screens are the ones the
///   app logs itself (`AnalyticsScreens`), not view controller classes such as the Compose host (Android does the same in its manifest);
/// - names and values arrive already cleaned by the shared gate (no free text), so they are passed on as they are.
///
/// The code is inside `#if canImport(FirebaseAnalytics)` so the file still compiles if the package is ever unlinked.
enum FirebaseTelemetryBackend {
    /// TestFlight (and ad hoc) installs have a sandbox receipt; App Store installs have the production one.
    static var buildChannel: String {
        Bundle.main.appStoreReceiptURL?.lastPathComponent == "sandboxReceipt" ? "testflight" : "app_store"
    }

    /// Only real App Store installs are reported (Firebase and the Meta install attribution): never Debug, the Simulator or TestFlight.
    static var sendsAnalytics: Bool {
        #if DEBUG || targetEnvironment(simulator)
        return false
        #else
        return buildChannel == "app_store"
        #endif
    }

    /// Registers the backend with the shared layer. Call it once in `ServicesBootstrap.register()`, before the first event.
    ///
    /// A Debug build and any build in the Simulator (Release ones too: agents and screenshot runs use them) never reach Firebase, so the
    /// production project shows only real devices (as on Android): Firebase is not even configured (no automatic
    /// `first_open`/`session_start`, no Crashlytics), and the events are printed to the Xcode console.
    /// TestFlight builds send crash reports to Crashlytics (their crashes matter, tagged `build_channel = testflight`) but no analytics
    /// at all (owner decision 2026-12-10): the statistics count only App Store installs.
    static func register() {
        #if DEBUG || targetEnvironment(simulator)
        IosTelemetry.shared.register(backend: ConsoleBackend())
        #elseif canImport(FirebaseAnalytics)
        guard Bundle.main.path(forResource: "GoogleService-Info", ofType: "plist") != nil else { return }
        IosTelemetry.shared.register(backend: Backend())
        #endif
    }
}

#if DEBUG || targetEnvironment(simulator)
/// Debug and Simulator builds: the events are printed to the console and never leave the device.
private final class ConsoleBackend: NSObject, IosTelemetryBackend {
    func setCollectionEnabled(enabled: Bool) {}

    func clearStoredData() {}

    func logEvent(name: String, params: [String: String]) {
        print("[AppTelemetry] event \(name) \(params)")
    }

    func logScreen(screenName: String, screenClass: String, params: [String: String]) {
        print("[AppTelemetry] screen \(screenName) class=\(screenClass) \(params)")
    }

    func setUserProperty(name: String, value: String?) {
        print("[AppTelemetry] userprop \(name)=\(value ?? "nil")")
    }
}
#endif

#if canImport(FirebaseAnalytics)
import FirebaseAnalytics
import FirebaseCore
#if canImport(FirebaseCrashlytics)
import FirebaseCrashlytics
#endif

private final class Backend: NSObject, IosTelemetryBackend {
    override init() {
        if FirebaseApp.app() == nil { FirebaseApp.configure() }
        Analytics.setAnalyticsCollectionEnabled(Self.sendsAnalytics)
        #if canImport(FirebaseCrashlytics)
        Crashlytics.crashlytics().setCrashlyticsCollectionEnabled(true)
        #endif
        super.init()
        tagBuildChannel()
    }

    /// TestFlight (and ad hoc) installs have a sandbox receipt; App Store installs have the production one.
    private static var buildChannel: String { FirebaseTelemetryBackend.buildChannel }

    /// Only App Store installs send analytics; TestFlight (and ad hoc) builds keep it off, whatever the shared layer asks.
    private static var sendsAnalytics: Bool { FirebaseTelemetryBackend.sendsAnalytics }

    /// Set again after `resetAnalyticsData`, which drops user properties.
    private func tagBuildChannel() {
        let channel = Self.buildChannel
        Analytics.setUserProperty(channel, forName: "build_channel")
        #if canImport(FirebaseCrashlytics)
        Crashlytics.crashlytics().setCustomValue(channel, forKey: "build_channel")
        #endif
    }

    func setCollectionEnabled(enabled: Bool) {
        Analytics.setAnalyticsCollectionEnabled(enabled && Self.sendsAnalytics)
    }

    func clearStoredData() {
        Analytics.resetAnalyticsData()
        tagBuildChannel()
    }

    func logEvent(name: String, params: [String: String]) {
        Analytics.logEvent(name, parameters: params)
    }

    func logScreen(screenName: String, screenClass: String, params: [String: String]) {
        var all: [String: Any] = params
        all[AnalyticsParameterScreenName] = screenName
        all[AnalyticsParameterScreenClass] = screenClass
        Analytics.logEvent(AnalyticsEventScreenView, parameters: all)
        #if canImport(FirebaseCrashlytics)
        Crashlytics.crashlytics().log("screen: \(screenName)")
        #endif
    }

    func setUserProperty(name: String, value: String?) {
        Analytics.setUserProperty(value, forName: name)
    }
}
#endif
