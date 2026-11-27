import SwiftUI

// Top bars (UX26): every screen inside a `NavigationStack` uses the system navigation bar with a large title; `.qhNavigationStyle()`
// lets the iOS 26 scroll-edge glass show. The old self-drawn large title (`QhLargeTopBar`, `QhLargeTitleScroll`) is gone.

extension View {
    /// Navigation bar look of the new UI for screens that use the system bar (UX26): on iOS 26 the bar draws no background so the
    /// system scroll-edge glass shows; on every version the page background is the system grouped one (nothing is painted here).
    func qhNavigationStyle() -> some View { modifier(QhNavigationStyle()) }
}

private struct QhNavigationStyle: ViewModifier {
    @Environment(\.qh) private var qh
    func body(content: Content) -> some View {
        if #available(iOS 26.0, *) {
            content
                .toolbarBackgroundVisibility(.hidden, for: .navigationBar)
                .scrollContentBackground(.hidden)
        } else {
            content.scrollContentBackground(.hidden)
        }
    }
}
