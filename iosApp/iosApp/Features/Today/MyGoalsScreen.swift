import ComposeApp
import SwiftUI

/// "My goals and screen" (Settings, first row; `Route.myGoals`): a toggle and a stepper per goal, "Lesson ≈ N min" with "Change plan" for
/// Memorize, then "Tabs" (show Today, the first tab, a mini preview of the bar) and "Memorize" (`actions.openMemorize`).
struct MyGoalsScreen: View {
    let actions: TodayActions
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @LazyModel private var model = TodayModel()
    @State private var confirmReset = false

    init(actions: TodayActions) {
        self.actions = actions
    }

    var body: some View {
        let ui = model.ui.value
        Form {
            GoalsSections(model: model, actions: actions, place: TodayPlace.myGoals)
            Section {
                NavigationLink {
                    TabsScreen(model: model, actions: actions)
                } label: {
                    Text(copy.today.tabsSection).qhText({ $0.title2 }).frame(minHeight: QhSpacing.minTouch, alignment: .leading)
                }
                .trackTap("today_open_tabs")
                AdaptiveToggleRow(title: copy.today.showTabToggle, isOn: Track.bind(Binding(get: { ui.tabs.todayVisible }, set: setVisible), "today_show_tab_toggle"))
            }.qhRows()
            Section {
                Button { Track.tap("today_confirm_reset"); confirmReset = true } label: {
                    Text(copy.today.resetCards).qhText({ $0.title2 }, color: { $0.primary })
                        .frame(maxWidth: .infinity, minHeight: QhSpacing.minTouch, alignment: .leading)
                        .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
            }.qhRows()
            Section {
                Button(action: { Track.tap("today_open_memorize"); actions.openMemorize() }) {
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
            }.qhRows()
        }
        .qhListBackground(grouped: true)
        .confirmationDialog(copy.today.resetCardsTitle, isPresented: $confirmReset, titleVisibility: .visible) {
            Button(copy.today.resetCardsConfirm, role: .destructive) { Track.tap("today_reset_cards_confirm");
                QhHaptics.shared.perform(.success)
                model.vm.resetCards(source: TodayPlace.myGoals)
            }
            Button(copy.today.cancel, role: .cancel) { Track.tap("today_cancel");}
        } message: {
            Text(copy.today.resetCardsBody)
        }
        .navigationTitle(copy.today.myGoalsScreenTitle)
        .navigationBarTitleDisplayMode(.inline)
    }

    private func setVisible(_ visible: Bool) {
        QhHaptics.shared.perform(.tick)
        withQhAnimation(QhMotion.snappy) { model.vm.setTodayTabVisible(visible: visible, source: TodayPlace.myGoals) }
        actions.todayTabVisibleChanged(visible)
    }

    private func setFirst(_ first: Bool) {
        withQhAnimation(QhMotion.snappy) { model.vm.setTodayTabFirst(first: first) }
    }
}
