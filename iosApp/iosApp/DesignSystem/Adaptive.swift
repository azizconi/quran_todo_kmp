import SwiftUI

/// Adaptive layout for iPad (docs/redesign/ADAPTIVE_PLAN.md, iPad section). An iPhone looks exactly as before: every rule below only
/// kicks in when the window is wide (iPad full screen, Split View and Slide Over halves wider than a phone, Stage Manager windows).
enum QhAdaptive {
    /// Lists, settings, cards, forms: the column is centred and at most this wide.
    static let content: CGFloat = 640
    /// Running text (translation, tafsir, the reader): a comfortable line length.
    static let reading: CGFloat = 720
    /// Floating panels (the mini player) on wide windows.
    static let panel: CGFloat = 560
    /// From this window width the mushaf shows two pages side by side (in landscape).
    static let spreadMinWidth: CGFloat = 900
}

extension View {
    /// Keeps a column of content at a readable width: centred and at most [max] wide, while the view itself still fills the width (so a
    /// background or a scroll view around it spans the window). On an iPhone the cap is wider than the screen, so nothing changes.
    func qhReadableWidth(_ max: CGFloat = QhAdaptive.content) -> some View {
        frame(maxWidth: max).frame(maxWidth: .infinity)
    }
}

extension EnvironmentValues {
    /// True on a regular-width window (iPad full screen or a wide multitasking window), false on an iPhone and narrow iPad windows.
    var qhWide: Bool { horizontalSizeClass == .regular }
}

/// Caps the rows of a `List`/`Form` at [max]: the scroll view stays full width and the rest becomes a scroll content margin, worked out
/// from the width the list really has (so Split View and Stage Manager windows are right). No margin when the list is narrower than [max].
private struct QhListColumnAppliedKey: EnvironmentKey { static let defaultValue = false }

extension EnvironmentValues {
    /// A column margin is already given by a modifier further out: contentMargins add up when nested, so the inner one stays out
    /// (`qhNavigationStyle` and `qhListBackground` apply it too, and so do the screens, which doubled the margins on an iPad).
    fileprivate var qhListColumnApplied: Bool {
        get { self[QhListColumnAppliedKey.self] }
        set { self[QhListColumnAppliedKey.self] = newValue }
    }
}

private struct QhListColumn: ViewModifier {
    let max: CGFloat
    @State private var frame = Frame()
    @Environment(\.qhListColumnApplied) private var applied

    struct Frame: Equatable { var width: CGFloat = 0; var leading: CGFloat = 0; var trailing: CGFloat = 0 }

    func body(content: Content) -> some View {
        // A sidebar floating over the list (iPadOS 26) is a side safe area: the column is centred in what is left, and the margins
        // count from the edges of the list (a content margin does not add to the safe area, the larger of the two wins).
        // No extra room (phones): nil keeps the system margins of an inset-grouped Form; a 0 would stretch its sections edge to edge.
        let room = frame.width - frame.leading - frame.trailing
        let extra = Swift.max(0, (room - max) / 2)
        if applied { content } else {
        content
            .environment(\.qhListColumnApplied, true)
            .contentMargins(.leading, extra > 0 ? frame.leading + extra : nil, for: .scrollContent)
            .contentMargins(.trailing, extra > 0 ? frame.trailing + extra : nil, for: .scrollContent)
            .onGeometryChange(for: Frame.self) {
                Frame(width: $0.size.width + $0.safeAreaInsets.leading + $0.safeAreaInsets.trailing,
                      leading: $0.safeAreaInsets.leading, trailing: $0.safeAreaInsets.trailing)
            } action: { frame = $0 }
        }
    }
}

extension View {
    /// `List`/`Form` counterpart of `qhReadableWidth`.
    func qhListColumn(_ max: CGFloat = QhAdaptive.content) -> some View { modifier(QhListColumn(max: max)) }
}

// MARK: - Stage 2: list-detail and two-pane layouts (docs/redesign/ADAPTIVE_PLAN.md, package H)

/// The shape of the window: an iPhone-like one (compact, or narrower than 600 pt), a wide one that is also wider than tall (panes side by
/// side), or a wide one that is tall (panes stacked, lists slide in). It is worked out once in `MainTabs` from the window, so Split View
/// and Stage Manager resizes follow; no state of a screen is keyed by it.
enum QhLayout: Equatable {
    case phone, landscape, portrait

    static let minWide: CGFloat = 600

    static func of(_ size: CGSize, regular: Bool) -> QhLayout {
        guard regular, size.width >= minWide else { return .phone }
        return size.width > size.height ? .landscape : .portrait
    }

    var isWide: Bool { self != .phone }
}

private struct QhLayoutKey: EnvironmentKey { static let defaultValue = QhLayout.phone }

extension EnvironmentValues {
    var qhLayout: QhLayout {
        get { self[QhLayoutKey.self] }
        set { self[QhLayoutKey.self] = newValue }
    }
}

/// How a reader sits in the Quran tab's detail pane (`.none` everywhere else: pushed full screen).
enum QhReaderPane { case none, landscape, portrait }

private struct QhReaderPaneKey: EnvironmentKey { static let defaultValue = QhReaderPane.none }

extension EnvironmentValues {
    var qhReaderPane: QhReaderPane {
        get { self[QhReaderPaneKey.self] }
        set { self[QhReaderPaneKey.self] = newValue }
    }
}

/// Puts `\.qhLayout` into the environment from the size of the view it wraps (the whole window when applied at the shell).
private struct QhLayoutProvider: ViewModifier {
    @Environment(\.horizontalSizeClass) private var sizeClass
    @State private var size = UIScreen.main.bounds.size

    func body(content: Content) -> some View {
        content
            .onGeometryChange(for: CGSize.self) { $0.size } action: { if $0 != .zero { size = $0 } }
            .environment(\.qhLayout, QhLayout.of(size, regular: sizeClass == .regular))
    }
}

extension View {
    func qhLayoutProvider() -> some View { modifier(QhLayoutProvider()) }
}
