import ComposeApp
import SwiftUI

/// A small drawing of the tab bar as it will be: a capsule with a hairline like the real bar, the order follows the switches (animated).
/// Used by "My goals and screen" and by the "Your screen is ready" step of the first run (phase 4).
struct TabBarPreview: View {
    let tabs: TabConfig
    /// The line under the bar; «This is how it looks at the bottom» on the Tabs screen, the shared caption elsewhere.
    var caption: String? = nil

    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh

    var body: some View {
        let order = Array(tabs.order())
        return VStack(alignment: .leading, spacing: QhSpacing.x2) {
            HStack(spacing: 0) {
                ForEach(order, id: \.self) { tab in
                    VStack(spacing: 2) {
                        Image(systemName: icon(tab)).qhIcon(18, weight: .semibold, relativeTo: .body)
                            // One height for every glyph (the gear is taller than the book), so the labels share a baseline.
                            .frame(height: 24, alignment: .bottom)
                        Text(name(tab)).qhText({ $0.overline }, color: { _ in qh.colors.inkSecondary }).tracking(0).lineLimit(1).minimumScaleFactor(0.7)
                    }
                    .foregroundStyle(tab == order.first ? qh.colors.primary : qh.colors.inkSecondary)
                    .frame(maxWidth: .infinity)
                    // The first tab is picked out, as the selected one of the real bar.
                    .padding(.vertical, 2)
                    .background(tab == order.first ? qh.colors.primary.opacity(0.12) : Color.clear, in: Capsule())
                    .transition(.scale.combined(with: .opacity))
                }
            }
            // A picture of the real bar, which does not grow with Dynamic Type: the labels are never cut.
            .dynamicTypeSize(...DynamicTypeSize.xLarge)
            .padding(.vertical, QhSpacing.x2)
            .padding(.horizontal, QhSpacing.x2)
            .frame(maxWidth: .infinity)
            .background(.regularMaterial, in: Capsule())
            .overlay { Capsule().strokeBorder(qh.colors.hairline, lineWidth: 0.5) }
            .qhAnimation(QhMotion.snappy, value: order)
            .allowsHitTesting(false)
            .accessibilityHidden(true)
            Text(caption ?? copy.today.tabsPreviewCaption).qhText({ $0.label }, color: { $0.inkTertiary }).fontWeight(.regular)
                .frame(maxWidth: .infinity, alignment: .center)
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("\(caption ?? copy.today.tabsPreviewCaption): \(order.map(name).joined(separator: ", "))")
    }

    private func icon(_ tab: TabId) -> String {
        switch tab {
        case .today: return "calendar"
        case .quran: return "book"
        case .settings: return "gearshape"
        }
    }

    private func name(_ tab: TabId) -> String {
        switch tab {
        case .today: return copy.tabs.tabToday
        case .quran: return copy.tabs.tabQuran
        case .settings: return copy.tabs.tabSettings
        }
    }
}
