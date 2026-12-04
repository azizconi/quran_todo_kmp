import SwiftUI

// Top bars (UX26): every screen inside a `NavigationStack` uses the system navigation bar with a large title; `.qhNavigationStyle()`
// lets the iOS 26 scroll-edge glass show. The old self-drawn large title (`QhLargeTopBar`, `QhLargeTitleScroll`) is gone.

extension View {
    /// Navigation bar look of the new UI for screens that use the system bar (UX26): on iOS 26 the bar draws no background so the
    /// system scroll-edge glass shows; on every version the page background is the `qh.colors.bg` token.
    func qhNavigationStyle(grouped: Bool = false) -> some View { modifier(QhNavigationStyle(grouped: grouped)) }
}

extension View {
    /// Paints the app background token behind a `Form` / `List` (dark mode: the system grouped background is pure black, the token is
    /// near-black; in light mode the token equals the grouped background, so nothing changes).
    /// `grouped` = the warmer background of Settings, its pages, Goals and Memorize (`bgGrouped`).
    func qhListBackground(grouped: Bool = false) -> some View { modifier(QhListBackground(grouped: grouped)) }
}

private struct QhListBackground: ViewModifier {
    @Environment(\.qh) private var qh
    var grouped = false
    func body(content: Content) -> some View {
        content.scrollContentBackground(.hidden)
            // Room under the floating tab bar: the last row never ends beneath it.
            .contentMargins(.bottom, QhSpacing.x6, for: .scrollContent)
            .qhListColumn()
            .background((grouped ? qh.colors.bgGrouped : qh.colors.bg).ignoresSafeArea())
    }
}

private struct QhNavigationStyle: ViewModifier {
    @Environment(\.qh) private var qh
    var grouped = false
    func body(content: Content) -> some View {
        if #available(iOS 26.0, *) {
            content
                .toolbarBackgroundVisibility(.hidden, for: .navigationBar)
                .qhListBackground(grouped: grouped)
        } else {
            content.qhListBackground(grouped: grouped)
        }
    }
}

private struct QhRowsModifier: ViewModifier {
    @Environment(\.qh) private var qh
    func body(content: Content) -> some View { content.listRowBackground(qh.colors.surface) }
}

extension View {
    /// The rows of a `Section` on the theme's card colour (in dark mode the system's secondary grey would show instead).
    func qhRows() -> some View { modifier(QhRowsModifier()) }
}
