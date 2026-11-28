import ComposeApp
import SwiftUI

/// A small drawing of the tab bar as it will be: a capsule with a hairline like the real bar, the order follows the switches (animated).
/// Used by "My goals and screen" and by the "Your screen is ready" step of the first run (phase 4).
struct TabBarPreview: View {
    let tabs: TabConfig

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
                        Text(name(tab)).qhText({ $0.overline }, color: { _ in qh.colors.inkSecondary }).lineLimit(1).minimumScaleFactor(0.7)
                    }
                    .foregroundStyle(tab == order.first ? qh.colors.primary : qh.colors.inkSecondary)
                    .frame(maxWidth: .infinity)
                    .transition(.scale.combined(with: .opacity))
                }
            }
            // A picture of the real bar, which does not grow with Dynamic Type: the labels are never cut.
            .dynamicTypeSize(...DynamicTypeSize.xLarge)
            .padding(.vertical, QhSpacing.x2)
            .padding(.horizontal, QhSpacing.x2)
            .frame(maxWidth: .infinity)
            .background(qh.colors.surface, in: Capsule())
            .overlay { Capsule().stroke(qh.colors.hairline, lineWidth: 1) }
            .qhAnimation(QhMotion.snappy, value: order)
            .allowsHitTesting(false)
            .accessibilityHidden(true)
            Text(copy.today.tabsPreviewCaption).qhText({ $0.callout }, color: { $0.inkSecondary })
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("\(copy.today.tabsPreviewCaption): \(order.map(name).joined(separator: ", "))")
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
