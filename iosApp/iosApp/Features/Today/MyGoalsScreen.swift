import ComposeApp
import SwiftUI

/// "My goals and screen" (Settings, first row; `Route.myGoals`): a toggle and a stepper per goal, "Lesson ≈ N min" with "Change plan" for
/// Memorize, then "Tabs" (show Today, the first tab, a mini preview of the bar) and "Memorize" (`actions.openMemorize`).
struct MyGoalsScreen: View {
    let actions: TodayActions
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @State private var model = TodayModel()
    @State private var confirmReset = false

    init(actions: TodayActions) {
        self.actions = actions
    }

    var body: some View {
        let ui = model.ui.value
        Form {
            GoalsSections(model: model, actions: actions, place: TodayPlace.myGoals)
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
                TabBarPreview(tabs: ui.tabs)
            } header: {
                Text(copy.today.tabsSection)
            } footer: {
                Text(copy.today.tabsHint).qhText({ $0.callout }, color: { $0.inkSecondary })
            }
            Section {
                Button { confirmReset = true } label: {
                    Text(copy.today.resetCards).qhText({ $0.title2 }, color: { $0.primary })
                        .frame(maxWidth: .infinity, minHeight: QhSpacing.minTouch, alignment: .leading)
                        .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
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
        .confirmationDialog(copy.today.resetCardsTitle, isPresented: $confirmReset, titleVisibility: .visible) {
            Button(copy.today.resetCardsConfirm, role: .destructive) {
                QhHaptics.shared.perform(.tick)
                model.vm.resetCards(source: TodayPlace.myGoals)
            }
            Button(copy.today.cancel, role: .cancel) {}
        } message: {
            Text(copy.today.resetCardsBody)
        }
        .navigationTitle(copy.today.myGoalsScreenTitle)
        .navigationBarTitleDisplayMode(.inline)
    }

    private func setVisible(_ visible: Bool) {
        withQhAnimation(QhMotion.snappy) { model.vm.setTodayTabVisible(visible: visible, source: TodayPlace.myGoals) }
        actions.todayTabVisibleChanged(visible)
    }

    private func setFirst(_ first: Bool) {
        withQhAnimation(QhMotion.snappy) { model.vm.setTodayTabFirst(first: first) }
    }
}
