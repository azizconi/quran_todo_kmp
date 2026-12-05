import SwiftUI

/// A container for bottom controls (UX26), used with `.safeAreaInset(edge: .bottom) { QhBottomBar { ... } }`.
/// iOS 26: a `GlassEffectContainer` with a floating glass rounded rectangle. Below 26: `.bar` material with a top hairline.
/// It sets `qhInBar` for its children, so `QhButton` and `QhIconButton` pick the glass styles on iOS 26.
struct QhBottomBar<Content: View>: View {
    private let content: Content

    init(@ViewBuilder content: () -> Content) { self.content = content() }

    var body: some View {
        if #available(iOS 26.0, *) {
            GlassEffectContainer(spacing: QhSpacing.x3) {
                content
                    .environment(\.qhInBar, true)
                    .padding(QhSpacing.x3)
                    .glassEffect(.regular, in: RoundedRectangle(cornerRadius: 28, style: .continuous))
            }
            // On an iPad the bar keeps a reading width in the middle instead of stretching across the window.
            .frame(maxWidth: QhAdaptive.panel)
            .frame(maxWidth: .infinity)
            .padding(.horizontal, QhSpacing.x4)
            .padding(.bottom, QhSpacing.x2)
        } else {
            content
                .environment(\.qhInBar, true)
                .padding(.horizontal, QhSpacing.x4)
                .padding(.vertical, QhSpacing.x3)
                .qhReadableWidth(QhAdaptive.panel)
                .background(.bar)
                .overlay(alignment: .top) { Divider() }
        }
    }
}

#Preview("BottomBar light") { BottomBarPreview().qhPreviewTheme() }
#Preview("BottomBar dark") { BottomBarPreview().qhPreviewTheme(dark: true) }

private struct BottomBarPreview: View {
    var body: some View {
        ScrollView { Color.clear.frame(height: 800) }
            .safeAreaInset(edge: .bottom) {
                QhBottomBar {
                    QhButton("Continue", icon: "play.fill", fullWidth: true) {}
                }
            }
    }
}
