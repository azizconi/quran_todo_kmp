import ComposeApp
import SwiftUI

/// The goal rows shared by the "My goals" sheet and the "My goals and screen" screen: per goal a toggle and a stepper; Memorize shows
/// "Lesson ≈ N min" and "Change plan >" instead of a stepper. The footer says nothing is erased.
struct GoalsSections: View {
    let model: TodayModel
    let actions: TodayActions
    /// Called before a navigation action (a sheet closes itself first).
    var beforeNavigate: (@escaping () -> Void) -> Void = { $0() }

    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh

    var body: some View {
        let goals = model.ui.value.goals
        Section {
            ForEach(todayGoalOrder, id: \.self) { goal in
                let on = goals.has(goal: goal)
                Toggle(isOn: Binding(
                    get: { on },
                    set: { value in
                        QhHaptics.shared.perform(.segment)
                        withQhAnimation(QhMotion.snappy) { model.vm.setGoalEnabled(goal: goal, enabled: value) }
                    },
                )) {
                    Text(copy.today.goalName(goal: goal)).qhText({ $0.title2 })
                }
                .tint(qh.colors.primary)
                .frame(minHeight: QhSpacing.minTouch)
                if on { detail(goal, goals) }
            }
        } footer: {
            Text(copy.today.goalsFooter).qhText({ $0.callout }, color: { $0.inkSecondary })
        }
    }

    @ViewBuilder private func detail(_ goal: Goal, _ goals: GoalsState) -> some View {
        switch goal {
        case .read:
            Stepper(value: Binding(get: { Int(goals.pages) }, set: { step(); model.vm.setPages(value: Int32($0)) }), in: 1 ... 20) {
                Text(copy.today.pagesPerDay(count: goals.pages)).qhText({ $0.body }, color: { $0.inkSecondary })
            }
        case .meaning:
            Stepper(value: Binding(get: { Int(goals.ayahs) }, set: { step(); model.vm.setAyahs(value: Int32($0)) }), in: 1 ... 50) {
                Text(copy.today.ayahsPerDay(count: goals.ayahs)).qhText({ $0.body }, color: { $0.inkSecondary })
            }
        case .memorize:
            VStack(alignment: .leading, spacing: QhSpacing.x1) {
                Text(copy.today.lessonMinutes(minutes: goals.minutes)).qhText({ $0.body }, color: { $0.inkSecondary })
                Button { beforeNavigate(actions.openPlan) } label: {
                    HStack(spacing: QhSpacing.x1) {
                        Text(copy.today.changePlan).qhText({ $0.callout }, color: { $0.primary })
                        Image(systemName: "chevron.forward").qhIcon(12, weight: .semibold, relativeTo: .footnote)
                            .foregroundStyle(qh.colors.primary).accessibilityHidden(true)
                    }
                    .frame(minHeight: QhSpacing.minTouch, alignment: .leading)
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
            }
        }
    }

    private func step() { QhHaptics.shared.perform(.step) }
}

/// "My goals" (the strip opens it): a sheet with `.medium` and `.large` detents holding the goal rows and a link to the full screen.
struct GoalsSheet: View {
    let model: TodayModel
    let actions: TodayActions
    let onDismiss: () -> Void

    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh

    var body: some View {
        NavigationStack {
            Form {
                GoalsSections(model: model, actions: actions, beforeNavigate: navigate)
                Section {
                    Button { navigate(actions.openMyGoals) } label: {
                        HStack {
                            Text(copy.today.myGoalsScreenTitle).qhText({ $0.title2 }, color: { $0.primary })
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
            .navigationTitle(copy.today.myGoalsTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) { Button(copy.today.done, action: onDismiss) }
            }
        }
        .presentationDetents([.medium, .large])
        .presentationDragIndicator(.visible)
    }

    /// Close the sheet, then let the shell navigate.
    private func navigate(_ action: @escaping () -> Void) {
        onDismiss()
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.35, execute: action)
    }
}
