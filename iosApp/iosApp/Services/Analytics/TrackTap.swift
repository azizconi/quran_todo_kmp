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

    /// The screen under the covers (the tab or the pushed screen): `screen_view` goes back to it when a cover closes.
    nonisolated(unsafe) static var base: String = AnalyticsScreens.shared.TAB_TODAY

    /// The covers that are up, the newest last (a paywall over the wallpaper screen goes back to the wallpaper screen).
    nonisolated(unsafe) private static var covers: [String] = []

    nonisolated(unsafe) private static var lastSent: [String: Date] = [:]

    /// The person is on [name] (a tab or a pushed screen): one `screen_view`, and the one the covers fall back to.
    static func reportScreen(_ name: String) {
        base = name
        // A cover keeps the screen while it is up (the tab under it may report itself, e.g. after a deep link).
        guard covers.isEmpty else { return }
        screen = name
        AppTelemetry.shared.logScreen(screenName: name, params: [:])
    }

    /// A full-screen cover is up: its own `screen_view`; `Track.coverClosed()` returns to the screen below.
    static func coverOpened(_ name: String) {
        covers.append(name)
        screen = name
        AppTelemetry.shared.logScreen(screenName: name, params: [:])
    }

    /// A cover or a welcome sheet closed: the time goes to the screen below again.
    static func coverClosed() {
        if !covers.isEmpty { covers.removeLast() }
        screen = covers.last ?? base
        AppTelemetry.shared.logScreen(screenName: screen, params: [:])
    }

    /// A tap on a button, row, tab, chip or switch.
    static func tap(_ element: String) {
        lastTap = Date()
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

    nonisolated(unsafe) private static var lastTap = Date.distantPast

    /// `iosApp/ReaderSheets.swift` -> `reader_sheets_sheet`.
    static func sheetId(_ file: String) -> String {
        var name = (file.split(separator: "/").last.map(String.init) ?? file).replacingOccurrences(of: ".swift", with: "")
        name = name.replacingOccurrences(of: "+", with: "_")
        var out = ""
        for (i, ch) in name.enumerated() {
            if ch.isUppercase { if i > 0, out.last != "_" { out.append("_") }; out.append(contentsOf: ch.lowercased()) } else { out.append(ch) }
        }
        return out + "_sheet"
    }

    /// A sheet went away: a swipe or a tap outside when no control of the app was tapped in the last second.
    static func sheetClosed(_ sheet: String) {
        if Date().timeIntervalSince(lastTap) > 1.0 { gesture("dismiss", sheet) }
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
    /// A full-screen cover with its own screen name: a `screen_view` when it appears, the one below again when it goes.
    func trackCover(_ name: String) -> some View {
        onAppear { Track.coverOpened(name) }.onDisappear { Track.coverClosed() }
    }

    /// A sheet that is closed without a choice (swipe down, tap outside): `ui_gesture{dismiss, <sheet>}`. Put it on the sheet's content. A sheet
    /// closed by one of its own buttons is not a dismiss: the button reports its tap, and the gesture is skipped within a second of it.
    /// Without an id the id is made from the file name (`ReaderSheets.swift` -> `reader_sheets_sheet`): fixed in code, never user text.
    func trackDismiss(_ sheet: String? = nil, file: String = #fileID) -> some View {
        let id = sheet ?? Track.sheetId(file)
        return onDisappear { Track.sheetClosed(id) }
    }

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
