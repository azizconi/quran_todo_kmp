import SwiftUI
import UIKit

/// Semantic haptic effects, one grammar (PHASE_0_MOTION.md section 1). No vibration on every touch.
enum QhHapticKind: Equatable {
    /// Light: only meaningful actions (start a lesson, play/pause, enter edit mode, hide a tab, open a sheet from a primary action).
    case tick
    /// Selection: tab change, segments, chips, switches.
    case segment
    /// Selection: slider steps, list reorder shift, the ayah wheel.
    case step
    /// Medium: long press, start of a drag.
    case longPress
    /// Success: "Memorized", lesson done, saved, downloaded, daily goal.
    case success
    /// Silent by design: errors and "С ошибкой" make no vibration. Kept so call sites still say "this is an error".
    case reject
}

/// Plays `QhHapticKind`s through UIKit feedback generators. The generators are kept and prepared so the first tap has no latency.
/// `enabled` is the in-app toggle; the system "System Haptics" setting is respected by the OS.
final class QhHaptics {
    static let shared = QhHaptics()

    var enabled = true

    private let light = UIImpactFeedbackGenerator(style: .light)
    private let medium = UIImpactFeedbackGenerator(style: .medium)
    private let selection = UISelectionFeedbackGenerator()
    private let notification = UINotificationFeedbackGenerator()

    private init() {}

    /// Call when a screen with controls appears.
    func prepare() {
        guard enabled else { return }
        light.prepare()
        selection.prepare()
    }

    func perform(_ kind: QhHapticKind) {
        guard enabled else { return }
        switch kind {
        case .tick:
            light.impactOccurred(intensity: 0.8)
            light.prepare()
        case .segment:
            selection.selectionChanged()
            selection.prepare()
        case .step:
            selection.selectionChanged()
        case .longPress:
            medium.impactOccurred()
        case .success:
            notification.notificationOccurred(.success)
        case .reject:
            break // silent by design
        }
    }
}

extension QhHapticKind {
    /// The matching `sensoryFeedback` for declarative use; `nil` for the silent `.reject`.
    var sensory: SensoryFeedback? {
        switch self {
        case .tick: return .impact(weight: .light)
        case .segment: return .selection
        case .step: return .selection
        case .longPress: return .impact(weight: .medium)
        case .success: return .success
        case .reject: return nil
        }
    }
}

extension View {
    /// Plays a haptic when `trigger` changes, honouring the in-app toggle.
    func qhHaptic<T: Equatable>(_ kind: QhHapticKind, trigger: T) -> some View {
        onChange(of: trigger) { _, _ in QhHaptics.shared.perform(kind) }
    }
}
