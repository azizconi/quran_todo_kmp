import SwiftUI
import UIKit

/// Which splash plays on this launch (docs/redesign/splash/SPLASH_COLONNADE.md). Decided once per process, before the first frame.
enum SplashVariant: String {
    case full, short
    /// Reduce Motion: a still frame, no haptics.
    case still = "static"
}

enum SplashPlan {
    /// "Full splash seen for build" lives in a key of its own (not in UiPrefs).
    private static let seenKey = "qh.splash.fullSeenBuild"
    nonisolated(unsafe) private static var taken = false

    /// The variant for this launch, or nil for none. Called once; later calls (a second scene) get nil.
    @MainActor static func take() -> SplashVariant? {
        guard !taken else { return nil }
        taken = true
        let defaults = UserDefaults.standard
        var forced: SplashVariant?
        #if DEBUG
        // QA: `-splash full|short` as a launch argument.
        forced = defaults.string(forKey: "splash").flatMap(SplashVariant.init(rawValue:))
        #endif
        // A cold start from a notification tap shows the content first (links and widgets cancel the overlay later).
        if forced == nil, NotificationRouter.shared.pendingURL != nil { return nil }
        if UIAccessibility.isReduceMotionEnabled { return .still }
        if let forced { return forced }
        let build = (Bundle.main.object(forInfoDictionaryKey: "CFBundleVersion") as? String) ?? "0"
        if defaults.string(forKey: seenKey) != build {
            defaults.set(build, forKey: seenKey)
            return .full
        }
        return .short
    }
}
