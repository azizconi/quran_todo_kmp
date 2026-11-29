import ComposeApp
import Foundation

/// The Firebase Analytics side of the telemetry (docs/redesign/ANALYTICS_SCREENS_PLAN.md, 5-6).
///
/// The whole implementation is inside `#if canImport(FirebaseAnalytics)`: until the owner adds the Firebase Swift package the file
/// compiles to a no-op and the app builds and runs exactly as before. Rules this backend keeps:
/// - collection is OFF at start (`Info.plist` `FIREBASE_ANALYTICS_COLLECTION_ENABLED = NO`) and stays off until the shared layer says
///   the person agreed (`IosTelemetry`, `UiPrefs.analyticsEnabled`, off by default);
/// - no IDFA: add the `FirebaseAnalytics` product only (NOT `FirebaseAnalyticsIdentitySupport`, which brings AdSupport; on an older SDK
///   use `FirebaseAnalyticsWithoutAdId`), no AdSupport framework, and `GOOGLE_ANALYTICS_DEFAULT_ALLOW_AD_PERSONALIZATION_SIGNALS = NO`,
///   `GOOGLE_ANALYTICS_IDFV_COLLECTION_ENABLED = NO` in `Info.plist`;
/// - names and values arrive already cleaned by the shared gate, so they are passed on as they are.
enum FirebaseTelemetryBackend {
    /// The Firebase package is linked (the analytics switch in Settings is shown only then).
    static var isLinked: Bool {
        #if canImport(FirebaseAnalytics)
        return true
        #else
        return false
        #endif
    }

    /// Registers the backend with the shared layer. Call it once in `ServicesBootstrap.register()`, before the first event.
    static func register() {
        #if canImport(FirebaseAnalytics)
        guard Bundle.main.path(forResource: "GoogleService-Info", ofType: "plist") != nil else { return }
        IosTelemetry.shared.register(backend: Backend())
        #endif
    }
}

#if canImport(FirebaseAnalytics)
import FirebaseAnalytics
import FirebaseCore

private final class Backend: NSObject, IosTelemetryBackend {
    override init() {
        // The plist already says collection is off (FIREBASE_ANALYTICS_COLLECTION_ENABLED = NO); configure() reads it.
        if FirebaseApp.app() == nil { FirebaseApp.configure() }
        Analytics.setAnalyticsCollectionEnabled(false)
        super.init()
    }

    func setCollectionEnabled(enabled: Bool) {
        Analytics.setAnalyticsCollectionEnabled(enabled)
    }

    func clearStoredData() {
        Analytics.resetAnalyticsData()
    }

    func logEvent(name: String, params: [String: String]) {
        Analytics.logEvent(name, parameters: params)
    }

    func logScreen(screenName: String, screenClass: String, params: [String: String]) {
        var all: [String: Any] = params
        all[AnalyticsParameterScreenName] = screenName
        all[AnalyticsParameterScreenClass] = screenClass
        Analytics.logEvent(AnalyticsEventScreenView, parameters: all)
    }

    func setUserProperty(name: String, value: String?) {
        Analytics.setUserProperty(value, forName: name)
    }
}
#endif
