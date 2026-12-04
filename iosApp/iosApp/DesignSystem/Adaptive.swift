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
private struct QhListColumn: ViewModifier {
    let max: CGFloat
    @State private var width: CGFloat = 0

    func body(content: Content) -> some View {
        content
            .contentMargins(.horizontal, Swift.max(0, (width - max) / 2), for: .scrollContent)
            .onGeometryChange(for: CGFloat.self) { $0.size.width } action: { width = $0 }
    }
}

extension View {
    /// `List`/`Form` counterpart of `qhReadableWidth`.
    func qhListColumn(_ max: CGFloat = QhAdaptive.content) -> some View { modifier(QhListColumn(max: max)) }
}
