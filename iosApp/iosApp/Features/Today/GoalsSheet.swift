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
    @Environment(\.dynamicTypeSize) private var typeSize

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
            stepperRow(copy.today.pagesPerDay(count: goals.pages),
                       Binding(get: { Int(goals.pages) }, set: { step(); model.vm.setPages(value: Int32($0)) }), 1 ... 20)
        case .meaning:
            stepperRow(copy.today.ayahsPerDay(count: goals.ayahs),
                       Binding(get: { Int(goals.ayahs) }, set: { step(); model.vm.setAyahs(value: Int32($0)) }), 1 ... 50)
        case .memorize:
            let ring = model.ui.value.strip.rings.first { $0.goal == .memorize }
            let noPlan = ring?.state == .noPlan
            let minutes = Int(ring?.target ?? 0)
            VStack(alignment: .leading, spacing: QhSpacing.x1) {
                if !noPlan && minutes > 0 {
                    Text(copy.today.lessonMinutes(minutes: Int32(minutes))).qhText({ $0.body }, color: { $0.inkSecondary })
                }
                Button { beforeNavigate(actions.openPlan) } label: {
                    HStack(spacing: QhSpacing.x1) {
                        Text(noPlan ? copy.today.pending_makePlan : copy.today.changePlan).qhText({ $0.callout }, color: { $0.primary })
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

    /// A stepper with its label; at accessibility sizes the label sits above the stepper instead of breaking one word per line.
    @ViewBuilder private func stepperRow(_ title: String, _ value: Binding<Int>, _ range: ClosedRange<Int>) -> some View {
        if typeSize.isAccessibilitySize {
            VStack(alignment: .leading, spacing: QhSpacing.x2) {
                Text(title).qhText({ $0.body }, color: { $0.inkSecondary }).fixedSize(horizontal: false, vertical: true)
                Stepper(value: value, in: range) { EmptyView() }.labelsHidden()
                    .accessibilityLabel(title)
            }
        } else {
            Stepper(value: value, in: range) { Text(title).qhText({ $0.body }, color: { $0.inkSecondary }) }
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
            .contentMargins(.top, QhSpacing.x2, for: .scrollContent)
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
