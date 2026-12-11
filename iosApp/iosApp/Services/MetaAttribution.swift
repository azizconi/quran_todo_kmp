import AppTrackingTransparency
import FacebookCore
import Foundation
import UIKit

/// Install attribution for Meta (Facebook) ad campaigns. Nothing else: no custom events, no user data, no Facebook Login.
///
/// - Starts only in real App Store installs (`FirebaseTelemetryBackend.sendsAnalytics`: not Debug, not the Simulator, not TestFlight)
///   and only when `FacebookClientToken` is in the Info.plist (empty token = the SDK is never started).
/// - The Info.plist keys keep everything off (`FacebookAutoInitEnabled`, `FacebookAutoLogAppEventsEnabled`,
///   `FacebookAdvertiserIDCollectionEnabled` = NO); the code switches on app-activation logging, and the advertising ID only when the
///   person allowed tracking in the App Tracking Transparency prompt.
/// - The prompt is not shown at the first launch nor during the onboarding: see `askTrackingIfDue`. It is shown in every build (also
///   TestFlight, App Review and the Simulator), because App Review must see it; only the data stays gated: in a build that sends
///   nothing the answer is merely stored by iOS, and neither Meta nor Firebase is started.
/// - Firebase Analytics (linked with identity support) reads the IDFA by itself once tracking is allowed, for Google Ads conversions;
///   its collection is gated the same way (`FirebaseTelemetryBackend.sendsAnalytics`).
@MainActor
enum MetaAttribution {
    private static let askedKey = "qh.att.asked"
    private static var started = false
    private static var launched = false
    private static var startedWithOnboardingOpen = false
    private static var activations = 0

    private static var clientToken: String {
        let raw = Bundle.main.object(forInfoDictionaryKey: "FacebookClientToken") as? String ?? ""
        // An unresolved build setting stays as `$(FACEBOOK_CLIENT_TOKEN)`: treat it as empty.
        return raw.hasPrefix("$(") ? "" : raw.trimmingCharacters(in: .whitespaces)
    }

    private static var enabled: Bool { FirebaseTelemetryBackend.sendsAnalytics && !clientToken.isEmpty }

    /// Call once from the app's `init`. `onboardingCompleted` is the flag of this launch.
    static func start(onboardingCompleted: Bool) {
        guard !launched else { return }
        launched = true
        startedWithOnboardingOpen = !onboardingCompleted
        guard enabled else { return }
        started = true
        Settings.shared.isAutoLogAppEventsEnabled = true
        Settings.shared.isAdvertiserIDCollectionEnabled = ATTrackingManager.trackingAuthorizationStatus == .authorized
        ApplicationDelegate.shared.application(UIApplication.shared, didFinishLaunchingWithOptions: nil)
    }

    /// Call on every `.active` of the scene. Asks once, on a later activation after the onboarding was completed: never in the session
    /// where the onboarding is still open (only after a return from the background), and not at the start while a welcome is waiting.
    static func askTrackingIfDue(onboardingCompleted: Bool, welcomePending: Bool) {
        guard launched else { return }
        activations += 1
        guard onboardingCompleted, !UserDefaults.standard.bool(forKey: askedKey) else { return }
        if (startedWithOnboardingOpen || welcomePending) && activations < 2 { return }
        guard ATTrackingManager.trackingAuthorizationStatus == .notDetermined else {
            UserDefaults.standard.set(true, forKey: askedKey)
            return
        }
        UserDefaults.standard.set(true, forKey: askedKey)
        Task {
            // The screen has settled; the system asks only while the app is active.
            try? await Task.sleep(for: .seconds(1))
            guard UIApplication.shared.applicationState == .active else {
                UserDefaults.standard.set(false, forKey: askedKey)
                return
            }
            let status = await ATTrackingManager.requestTrackingAuthorization()
            if started { Settings.shared.isAdvertiserIDCollectionEnabled = status == .authorized }
        }
    }
}
