import ComposeApp
import SwiftUI

/// Full analytics coverage on iOS (docs/redesign/ANALYTICS_FULL_PLAN.md, owner decision 2026-12-01): every tap and gesture is one
/// `ui_tap{screen_name, element}` / `ui_gesture{screen_name, gesture, element}` event through the shared `UiTelemetry`.
///
/// - `Track.screen` is the screen the person is on. `MainTabs` sets it where it logs the `screen_view` (a tab or a pushed
///   destination); sheets and dialogs keep the screen under them, so their element ids carry the feature name.
/// - Element ids are short snake_case words fixed in code (`feature_what`), never user text.
/// - `Track.tap("id")` is a line to put at the start of an action; `.trackTap("id")` is the modifier for a view without an action
///   of its own; `Track.bind(binding, "id")` wraps a toggle, picker, stepper or slider binding.
enum Track {
    /// The screen name of the last `screen_view` (`AnalyticsScreens`).
    nonisolated(unsafe) static var screen: String = AnalyticsScreens.shared.TAB_TODAY

    nonisolated(unsafe) private static var lastSent: [String: Date] = [:]

    /// A tap on a button, row, tab, chip or switch.
    static func tap(_ element: String) {
        UiTelemetry.shared.tap(screen: screen, element: element)
    }

    /// A gesture: `UiTelemetry.Gestures` words (`swipe_left`, `pinch_out`, `long_press`, `double_tap`, `drag` ...).
    static func gesture(_ gesture: String, _ element: String = "content") {
        UiTelemetry.shared.gesture(screen: screen, gesture: gesture, element: element)
    }

    /// A surah was opened. `source`: surah_list, search, today, plan, bookmark, deep_link, notification, widget, continue, goto.
    static func surahOpened(_ surah: Int, source: String, readingMode: String) {
        guard (1...114).contains(surah) else { return }
        UiTelemetry.shared.surahOpened(surah: Int32(surah), source: source, readingMode: readingMode)
    }

    /// The same element at most once in `seconds` (a slider or a stepper held down is one change).
    static func tapThrottled(_ element: String, seconds: TimeInterval = 0.8) {
        let now = Date()
        if let last = lastSent[element], now.timeIntervalSince(last) < seconds { return }
        lastSent[element] = now
        tap(element)
    }

    /// A binding that reports a tap when the person changes it. A change made by the code itself is not a tap, but a binding is only
    /// written by the control, so the setter is the control being used.
    static func bind<T>(_ binding: Binding<T>, _ element: String) -> Binding<T> {
        Binding(get: { binding.wrappedValue }, set: { value in
            Track.tapThrottled(element)
            binding.wrappedValue = value
        })
    }
}

extension View {
    /// Reports a tap on this view without taking the touch from it (`simultaneousGesture`). Use it for views that have no action
    /// of their own; a `Button` reports from its action with `Track.tap`.
    func trackTap(_ element: String) -> some View {
        simultaneousGesture(TapGesture().onEnded { Track.tap(element) })
    }

    /// Reports a long press on this view without taking the touch from it.
    func trackLongPress(_ element: String, minimumDuration: Double = 0.5) -> some View {
        simultaneousGesture(LongPressGesture(minimumDuration: minimumDuration).onEnded { _ in Track.gesture("long_press", element) })
    }
}
