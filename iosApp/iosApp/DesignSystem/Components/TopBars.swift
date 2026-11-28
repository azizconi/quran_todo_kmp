import SwiftUI

// Top bars (UX26): every screen inside a `NavigationStack` uses the system navigation bar with a large title; `.qhNavigationStyle()`
// lets the iOS 26 scroll-edge glass show. The old self-drawn large title (`QhLargeTopBar`, `QhLargeTitleScroll`) is gone.

extension View {
    /// Navigation bar look of the new UI for screens that use the system bar (UX26): on iOS 26 the bar draws no background so the
    /// system scroll-edge glass shows; on every version the page background is the `qh.colors.bg` token.
    func qhNavigationStyle() -> some View { modifier(QhNavigationStyle()) }
}

extension View {
    /// Paints the app background token behind a `Form` / `List` (dark mode: the system grouped background is pure black, the token is
    /// near-black; in light mode the token equals the grouped background, so nothing changes).
    func qhListBackground() -> some View { modifier(QhListBackground()) }
}

private struct QhListBackground: ViewModifier {
    @Environment(\.qh) private var qh
    func body(content: Content) -> some View {
        content.scrollContentBackground(.hidden).background(qh.colors.bg.ignoresSafeArea())
    }
}

private struct QhNavigationStyle: ViewModifier {
    @Environment(\.qh) private var qh
    func body(content: Content) -> some View {
        if #available(iOS 26.0, *) {
            content
                .toolbarBackgroundVisibility(.hidden, for: .navigationBar)
                .qhListBackground()
        } else {
            content.qhListBackground()
        }
    }
}
