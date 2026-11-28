import ComposeApp
import SwiftUI

/// The goal rows shared by the "My goals" sheet (after «Изменить») and the "My goals and screen" screen: per goal a toggle and the measure
/// stepper; the path of the goal is the footer of its section. Memorize steps the minutes of the lesson ("≈ N new ayahs a day"), shows
/// "By date: N ayahs a day · Change plan" for a plan with a target date, or "Make a plan" without a plan. The last footer says nothing is erased.
struct GoalsSections: View {
    let model: TodayModel
    let actions: TodayActions
    /// The place the edits were made in, for the analytics (`TodayPlace`).
    var place: String = TodayPlace.myGoals
    /// Called before a navigation action (a sheet closes itself first).
    var beforeNavigate: (@escaping () -> Void) -> Void = { $0() }

    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh

    var body: some View {
        let ui = model.ui.value
        ForEach(todayGoalOrder, id: \.self) { goal in
            let on = ui.goals.has(goal: goal)
            let last = goal == todayGoalOrder.last
            Section {
                Toggle(isOn: Binding(
                    get: { on },
                    set: { value in
                        QhHaptics.shared.perform(.segment)
                        withQhAnimation(QhMotion.snappy) { model.vm.setGoalEnabled(goal: goal, enabled: value, source: place) }
                    },
                )) {
                    Text(copy.today.goalName(goal: goal)).qhText({ $0.title2 })
                }
                .tint(qh.colors.primary)
                .frame(minHeight: QhSpacing.minTouch)
                if on { detail(goal, ui) }
            } footer: {
                VStack(alignment: .leading, spacing: QhSpacing.x1) {
                    if on, let path = copy.pathText(goal: goal, ui: ui) {
                        Text(path.line).fixedSize(horizontal: false, vertical: true)
                    }
                    if last { Text(copy.today.goalsFooter).fixedSize(horizontal: false, vertical: true) }
                }
                .qhText({ $0.callout }, color: { $0.inkSecondary })
            }
        }
    }

    @ViewBuilder private func detail(_ goal: Goal, _ ui: TodayUi_) -> some View {
        switch goal {
        case .read:
            MeasureStepper(goal: goal, value: ui.goals.pages, title: copy.today.pagesPerDay(count: ui.goals.pages), note: nil, model: model, place: place)
            if let path = copy.pathText(goal: goal, ui: ui), path.link == .makeKhatm {
                PathLinkRow(title: copy.today.pathMakeKhatm) { beforeNavigate(actions.openKhatm) }
            }
        case .meaning:
            MeasureStepper(goal: goal, value: ui.goals.ayahs, title: copy.today.ayahsPerDay(count: ui.goals.ayahs), note: nil, model: model, place: place)
        case .memorize:
            memorize(ui)
        }
    }

    @ViewBuilder private func memorize(_ ui: TodayUi_) -> some View {
        let m = ui.memorize
        if m.noPlan {
            PathLinkRow(title: copy.today.makePlan) { beforeNavigate(actions.openPlan) }
        } else if m.dateMode {
            VStack(alignment: .leading, spacing: 0) {
                Text(copy.today.byDatePerDay(perDay: m.perDay?.int32Value ?? 0)).qhText({ $0.body }, color: { $0.inkSecondary })
                PathLinkRow(title: copy.today.changePlanLink) { beforeNavigate(actions.openPlan) }
            }
        } else {
            MeasureStepper(goal: .memorize, value: m.minutes, title: copy.today.lessonMinutes(minutes: m.minutes),
                           note: m.perDay.map { copy.today.doNewPerDay(perDay: $0.int32Value) }, model: model, place: place)
            PathLinkRow(title: copy.today.changePlanLink) { beforeNavigate(actions.openPlan) }
        }
    }
}

/// A chevron link row of a goal ("Change plan >", "Make a plan >", "Make a khatm plan >").
struct PathLinkRow: View {
    let title: String
    let action: () -> Void
    @Environment(\.qh) private var qh

    var body: some View {
        Button(action: action) {
            HStack(spacing: QhSpacing.x1) {
                Text(title).qhText({ $0.callout }, color: { $0.primary }).multilineTextAlignment(.leading)
                Image(systemName: "chevron.forward").qhIcon(12, weight: .semibold, relativeTo: .footnote)
                    .foregroundStyle(qh.colors.primary).accessibilityHidden(true)
            }
            .frame(minHeight: QhSpacing.minTouch, alignment: .leading)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }
}

/// The measure of one goal as a stepper along `GoalMeasure.steps`: the digits roll (`.numericText`), the step haptic plays on a real
/// change and nothing happens at the end of the scale. [note] is the line under the value ("≈ 5 new ayahs a day").
struct MeasureStepper: View {
    let goal: Goal
    let value: Int32
    let title: String
    let note: String?
    let model: TodayModel
    let place: String

    @Environment(Copy.self) private var copy
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(\.dynamicTypeSize) private var typeSize

    var body: some View {
        let label = VStack(alignment: .leading, spacing: 2) {
            Text(title).qhText({ $0.body }, color: { $0.inkSecondary })
                .contentTransition(reduced ? .identity : .numericText())
                .fixedSize(horizontal: false, vertical: true)
            if let note {
                Text(note).qhText({ $0.callout }, color: { $0.inkTertiary })
                    .contentTransition(reduced ? .identity : .numericText())
                    .fixedSize(horizontal: false, vertical: true)
            }
        }
        .qhAnimation(QhMotion.snappy, value: title)
        .qhAnimation(QhMotion.snappy, value: note)
        // At accessibility sizes the label sits above the stepper instead of breaking one word per line.
        if typeSize.isAccessibilitySize {
            VStack(alignment: .leading, spacing: QhSpacing.x2) {
                label
                stepper.labelsHidden()
            }
        } else {
            Stepper(onIncrement: { step(up: true) }, onDecrement: { step(up: false) }) { label }
                .accessibilityLabel(title)
        }
    }

    private var stepper: some View {
        Stepper(onIncrement: { step(up: true) }, onDecrement: { step(up: false) }) { EmptyView() }
            .accessibilityLabel(title)
    }

    private func step(up: Bool) {
        let measure = GoalMeasure.shared
        let next = up ? measure.stepUp(goal: goal, value: value) : measure.stepDown(goal: goal, value: value)
        guard next != value else { return }
        QhHaptics.shared.perform(.step)
        model.vm.stepMeasure(goal: goal, up: up, source: place)
    }
}

/// "My goals" (the strip opens it): a sheet with `.medium` and `.large` detents. First the summary (per goal the measure of the day, what
/// was done today and the path); «Изменить» in the bar opens the form of `GoalsSections`, and a link goes on to the full screen.
struct GoalsSheet: View {
    let model: TodayModel
    let actions: TodayActions
    let onDismiss: () -> Void

    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @State private var editing = false

    var body: some View {
        let ui = model.ui.value
        let enabled = todayGoalOrder.filter { ui.goals.has(goal: $0) }
        NavigationStack {
            Group {
                if enabled.isEmpty {
                    Form { form }
                } else {
                    List {
                        ForEach(enabled, id: \.self) { goal in summary(goal, ui) }
                        Section { screenLink }
                    }
                }
            }
            .qhListBackground()
            .contentMargins(.top, QhSpacing.x2, for: .scrollContent)
            .navigationTitle(copy.today.myGoalsTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                if !enabled.isEmpty {
                    ToolbarItem(placement: .cancellationAction) {
                        Button(copy.today.goalsEdit) {
                            QhHaptics.shared.perform(.tick)
                            editing = true
                        }
                    }
                }
                ToolbarItem(placement: .confirmationAction) { Button(copy.today.done, action: onDismiss) }
            }
            .navigationDestination(isPresented: $editing) {
                Form { form }
                    .qhListBackground()
                    .contentMargins(.top, QhSpacing.x2, for: .scrollContent)
                    .navigationTitle(copy.today.myGoalsTitle)
                    .navigationBarTitleDisplayMode(.inline)
            }
        }
        .presentationDetents([.medium, .large])
        .presentationDragIndicator(.visible)
    }

    @ViewBuilder private var form: some View {
        GoalsSections(model: model, actions: actions, place: TodayPlace.goalsSheet, beforeNavigate: navigate)
        Section { screenLink }
    }

    /// One goal: its name, then the measure of the day, what was done today and the path.
    private func summary(_ goal: Goal, _ ui: TodayUi_) -> some View {
        let ring = ui.strip.rings.first { $0.goal == goal }
        let path = copy.pathText(goal: goal, ui: ui)
        return Section {
            SummaryLine(caption: copy.today.goalMeasureCaption, value: summaryMeasure(goal, ui))
            if let ring { SummaryLine(caption: copy.today.goalTodayCaption, value: copy.today.ringValue(ring: ring)) }
            if let path {
                SummaryLine(caption: copy.today.goalPathCaption, value: path.line)
                if let link = path.link {
                    PathLinkRow(title: link == .makeKhatm ? copy.today.pathMakeKhatm : copy.today.makePlan) {
                        navigate(link == .makeKhatm ? actions.openKhatm : actions.openPlan)
                    }
                }
            }
        } header: {
            Text(copy.today.goalName(goal: goal))
        }
    }

    /// "Read: 2 p."; for Memorize the minutes, or the pace of the date when the plan has one.
    private func summaryMeasure(_ goal: Goal, _ ui: TodayUi_) -> String {
        if goal == .memorize, ui.memorize.dateMode, let perDay = ui.memorize.perDay {
            return copy.today.byDatePerDay(perDay: perDay.int32Value)
        }
        let line = copy.measureText(goal: goal, ui: ui)
        if goal == .memorize, ui.memorize.editable, let perDay = ui.memorize.perDay {
            return line + " · " + copy.today.doNewPerDay(perDay: perDay.int32Value)
        }
        return line
    }

    private var screenLink: some View {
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

    /// Close the sheet, then let the shell navigate.
    private func navigate(_ action: @escaping () -> Void) {
        onDismiss()
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.35, execute: action)
    }
}

/// A caption over a value, one line of the summary of a goal.
private struct SummaryLine: View {
    let caption: String
    let value: String

    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(caption).qhText({ $0.callout }, color: { $0.inkSecondary })
            Text(value).qhText({ $0.body }).fixedSize(horizontal: false, vertical: true)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.vertical, 2)
        .accessibilityElement(children: .combine)
    }
}
