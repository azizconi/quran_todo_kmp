import SwiftUI

/// iOS 18 zoom transitions: the lesson card zooms into the lesson and a surah row into the reader.
/// The namespace is shared through the environment: `MainTabs` provides it, a source view marks itself with `qhZoomSource`, the
/// destination gets `qhZoomDestination` where the stacks build it.
private struct ZoomNamespaceKey: EnvironmentKey { static let defaultValue: Namespace.ID? = nil }

extension EnvironmentValues {
    var qhZoomNamespace: Namespace.ID? {
        get { self[ZoomNamespaceKey.self] }
        set { self[ZoomNamespaceKey.self] = newValue }
    }
}

enum QhZoomID {
    static let lesson = "zoom.lesson"
    /// The full lesson card of Today (the variant with the buttons): a source of its own, so the two variants never share an id.
    static let lessonCard = "zoom.lesson.card"
    /// The compact lesson card on top of the Quran tab (a source of its own: both tabs are alive at once).
    static let lessonStrip = "zoom.lesson.strip"
    /// The «Продолжить» card of the Today screen (phase 2); pairs with the reader or the lesson it continues.
    static let continueReading = "zoom.continue"
    static func surah(_ number: Int) -> String { "zoom.surah.\(number)" }
}

extension Route {
    /// The stable key of a zoom destination: the screen, not the whole route value (origin, ayah and range may differ between the card
    /// that opened it and the route the stack holds). Every mushaf page is one key, since the Pages mode reroutes the reader to it.
    var zoomKey: String? {
        switch self {
        case let .reader(surah, _, _, _, _, _, _): return "reader.\(surah)"
        case .mushaf: return "mushaf"
        default: return nil
        }
    }

    /// The source that pairs with this destination, nil for routes that keep the push.
    /// [remembered] is the id the opener recorded in `router.zoomSources` (the Today card): it wins, and it also holds for the mushaf the
    /// Pages mode sends the reader to. Without it only a surah row of the Quran tab is a source.
    func zoomSourceID(from tab: AppTab, remembered: String? = nil) -> String? {
        if let remembered { return remembered }
        switch self {
        case .lesson: return tab == .quran ? QhZoomID.lessonStrip : QhZoomID.lesson
        case let .reader(surah, _, _, _, _, _, _): return tab == .quran ? QhZoomID.surah(surah) : nil
        default: return nil
        }
    }
}

private struct ZoomSource: ViewModifier {
    @Environment(\.qhZoomNamespace) private var namespace
    let id: String

    @ViewBuilder func body(content: Content) -> some View {
        if let namespace {
            content.matchedTransitionSource(id: id, in: namespace)
        } else {
            content
        }
    }
}

private struct ZoomDestination: ViewModifier {
    @Environment(\.qhZoomNamespace) private var namespace
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(Router.self) private var router
    let route: Route
    let tab: AppTab

    @ViewBuilder func body(content: Content) -> some View {
        // Reduced motion (the system flag or the toggle of the app) keeps the plain push.
        if !reduced, let namespace, let id = route.zoomSourceID(from: tab, remembered: route.zoomKey.flatMap { router.zoomSources[$0] }) {
            content.navigationTransition(.zoom(sourceID: id, in: namespace))
        } else {
            content
        }
    }
}

extension View {
    func qhZoomSource(_ id: String) -> some View { modifier(ZoomSource(id: id)) }
    func qhZoomDestination(_ route: Route, from tab: AppTab) -> some View { modifier(ZoomDestination(route: route, tab: tab)) }
}

/// The zoom of the lesson cover out of its card (Today, the Quran strip); nothing when no source was given or motion is reduced.
private struct ZoomCover: ViewModifier {
    @Environment(\.qhZoomNamespace) private var namespace
    @Environment(\.qhReduceMotion) private var reduced
    let sourceID: String?

    @ViewBuilder func body(content: Content) -> some View {
        if !reduced, let namespace, let sourceID {
            content.navigationTransition(.zoom(sourceID: sourceID, in: namespace))
        } else {
            content
        }
    }
}

extension View {
    func qhZoomCover(sourceID: String?) -> some View { modifier(ZoomCover(sourceID: sourceID)) }
}
