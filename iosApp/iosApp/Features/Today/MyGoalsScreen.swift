import ComposeApp
import SwiftUI

/// "My goals and screen" (Settings, first row; `Route.myGoals`): a toggle and a stepper per goal, "Lesson ≈ N min" with "Change plan" for
/// Memorize, then "Tabs" (show Today, the first tab, a mini preview of the bar) and "Memorize" (`actions.openMemorize`).
struct MyGoalsScreen: View {
    let actions: TodayActions
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @State private var model = TodayModel()

    init(actions: TodayActions) {
        self.actions = actions
    }

    var body: some View {
        let ui = model.ui.value
        Form {
            GoalsSections(model: model, actions: actions)
            Section {
                Toggle(isOn: Binding(get: { ui.tabs.todayVisible }, set: setVisible)) {
                    Text(copy.today.showTabToggle).qhText({ $0.title2 })
                }
                .tint(qh.colors.primary)
                .frame(minHeight: QhSpacing.minTouch)
                if ui.tabs.todayVisible {
                    Picker(copy.today.firstTab, selection: Binding(get: { ui.tabs.todayFirst }, set: setFirst)) {
                        Text(copy.tabs.tabToday).tag(true)
                        Text(copy.tabs.tabQuran).tag(false)
                    }
                    .pickerStyle(.segmented)
                    .accessibilityLabel(copy.today.firstTab)
                }
                tabBarPreview(ui.tabs)
            } header: {
                Text(copy.today.tabsSection)
            } footer: {
                Text(copy.today.tabsHint).qhText({ $0.callout }, color: { $0.inkSecondary })
            }
            Section {
                Button(action: actions.openMemorize) {
                    HStack {
                        Text(copy.today.memorizeTitle).qhText({ $0.title2 })
                        Spacer(minLength: QhSpacing.x2)
                        Image(systemName: "chevron.forward").qhIcon(13, weight: .semibold, relativeTo: .footnote)
                            .foregroundStyle(qh.colors.inkTertiary).accessibilityHidden(true)
                    }
                    .frame(minHeight: QhSpacing.minTouch)
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
            }
        }
        .qhListBackground()
        .navigationTitle(copy.today.myGoalsScreenTitle)
        .navigationBarTitleDisplayMode(.inline)
    }

    private func setVisible(_ visible: Bool) {
        withQhAnimation(QhMotion.snappy) { model.vm.setTodayTabVisible(visible: visible) }
        actions.todayTabVisibleChanged(visible)
    }

    private func setFirst(_ first: Bool) {
        withQhAnimation(QhMotion.snappy) { model.vm.setTodayTabFirst(first: first) }
    }

    /// A small drawing of the bar as it will be: a capsule with a hairline like the real bar, the order follows the switches (animated).
    private func tabBarPreview(_ tabs: TabConfig) -> some View {
        let order = Array(tabs.order())
        return VStack(alignment: .leading, spacing: QhSpacing.x2) {
            HStack(spacing: 0) {
                ForEach(order, id: \.self) { tab in
                    VStack(spacing: 2) {
                        Image(systemName: icon(tab)).qhIcon(18, weight: .semibold, relativeTo: .body)
                        Text(name(tab)).qhText({ $0.overline }, color: { _ in qh.colors.inkSecondary }).lineLimit(1).minimumScaleFactor(0.7)
                    }
                    .foregroundStyle(tab == order.first ? qh.colors.primary : qh.colors.inkSecondary)
                    .frame(maxWidth: .infinity)
                    .transition(.scale.combined(with: .opacity))
                }
            }
            .padding(.vertical, QhSpacing.x2)
            .padding(.horizontal, QhSpacing.x2)
            .frame(maxWidth: .infinity)
            .background(qh.colors.surface, in: Capsule())
            .overlay { Capsule().stroke(qh.colors.hairline, lineWidth: 1) }
            .qhAnimation(QhMotion.snappy, value: order)
            .allowsHitTesting(false)
            .accessibilityHidden(true)
            Text(copy.today.pending_tabsPreviewCaption).qhText({ $0.callout }, color: { $0.inkSecondary })
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("\(copy.today.pending_tabsPreviewCaption): \(order.map(name).joined(separator: ", "))")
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
