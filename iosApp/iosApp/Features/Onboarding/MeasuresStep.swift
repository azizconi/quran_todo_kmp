import ComposeApp
import SwiftUI

/// Step 3 (phase 4): the measure of each chosen goal, in a native Form. A stepper per goal over the shared scales (`GoalMeasure.steps`);
/// the button at the end of the scale is off and makes no haptic. Memorize also shows «≈ N новых аятов в день» and «Что учить».
struct MeasuresStep: View {
    let model: OnboardingModel
    let ui: OnboardingUi
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @Environment(\.dynamicTypeSize) private var typeSize
    @State private var adding = false

    private static let order: [Goal] = [.memorize, .read, .meaning]

    var body: some View {
        let c = copy.onboarding
        Form {
            Section {
                VStack(alignment: .leading, spacing: QhSpacing.x2) {
                    Text(c.measuresTitle).qhText({ $0.headline }).accessibilityAddTraits(.isHeader)
                    Text(c.measuresSubtitle).qhText({ $0.body }, color: { $0.inkSecondary })
                }
                .listRowBackground(Color.clear)
                // 4 pt so the first glyph is not cut by the cell and the title aligns with the 20 pt margin of the other steps.
                .listRowInsets(EdgeInsets(top: 0, leading: 4, bottom: QhSpacing.x1, trailing: 4))
            }
            ForEach(Self.order.filter { ui.goals.contains($0) }, id: \.self) { goal in
                Section {
                    stepperRow(goal, c)
                    if goal == .memorize { memorizeRows(c) }
                }
            }
        }
        .qhListBackground()
        .scrollIndicators(.hidden)
        .sheet(isPresented: $adding) {
            AddSurahSheet(catalog: ui.catalog, taken: Set(ui.selection.customQueue.map(\.int32Value))) { model.vm.addCustom(surah: $0) }
        }
    }

    // MARK: Stepper rows

    private func value(_ goal: Goal) -> Int32 {
        switch goal {
        case .read: return ui.pages
        case .meaning: return ui.ayahs
        case .memorize: return ui.minutes
        }
    }

    private func label(_ goal: Goal, _ c: OnboardingCopy) -> String {
        let v = value(goal)
        switch goal {
        case .read: return c.measureRead(pages: v)
        case .meaning: return c.measureMeaning(ayahs: v)
        case .memorize: return c.measureMemorize(minutes: v)
        }
    }

    @ViewBuilder private func stepperRow(_ goal: Goal, _ c: OnboardingCopy) -> some View {
        MeasureStepperRow(goal: goal, value: value(goal), label: label(goal, c)) { up in
            QhHaptics.shared.perform(.step)
            model.vm.stepMeasure(goal: goal, up: up)
        }
    }

    // MARK: Memorize: the pace hint and the list to learn

    @ViewBuilder private func memorizeRows(_ c: OnboardingCopy) -> some View {
        if let perDay = ui.perDayForMinutes?.int32Value {
            Text(c.perDayHint(perDay: perDay))
                .qhText({ $0.callout }, color: { $0.inkSecondary })
                .contentTransition(.numericText(value: Double(perDay)))
                .qhAnimation(QhMotion.snappy, value: perDay)
        }
        presetPicker(c)
        if ui.selection.preset == .custom {
            if !ui.selection.customQueue.isEmpty {
                Text(c.customOrderHint).qhText({ $0.callout }, color: { $0.inkSecondary })
                WrapChips {
                    ForEach(Array(ui.selection.customQueue.enumerated()), id: \.element) { index, number in
                        let surah = ui.surahName(number: number.int32Value) ?? "\(number)"
                        RemovableChip(label: "\(index + 1). \(surah)", removeLabel: c.remove(name: surah)) {
                            model.vm.removeCustom(surah: number.int32Value)
                        }
                    }
                }
            }
            QhButton(copy.plan.addSurah, variant: .tonal, size: .m, icon: "plus", fullWidth: true) { adding = true }
        }
    }

    /// «Что учить»: the menu picker; at accessibility sizes the title sits above an inline list so no option is cut.
    @ViewBuilder private func presetPicker(_ c: OnboardingCopy) -> some View {
        let selection = Binding(get: { ui.selection.preset ?? .juzAmma }, set: choose)
        if typeSize.isAccessibilitySize {
            VStack(alignment: .leading, spacing: QhSpacing.x2) {
                Text(c.whatToLearnTitle).qhText({ $0.title2 }).fixedSize(horizontal: false, vertical: true)
                Picker(c.whatToLearnTitle, selection: selection) {
                    ForEach(PresetChoice.allCases, id: \.self) { preset in
                        Text(name(preset, c)).fixedSize(horizontal: false, vertical: true).tag(preset)
                    }
                }
                .pickerStyle(.inline)
                .labelsHidden()
                .tint(qh.colors.primary)
            }
        } else {
            Picker(c.whatToLearnTitle, selection: selection) {
                ForEach(PresetChoice.allCases, id: \.self) { preset in
                    Text(name(preset, c)).tag(preset)
                }
            }
            .pickerStyle(.menu)
            .tint(qh.colors.primary)
            .frame(minHeight: QhSpacing.minTouch)
        }
    }

    private func choose(_ preset: PresetChoice) {
        guard preset != ui.selection.preset else { return }
        QhHaptics.shared.perform(.segment)
        withQhAnimation(QhMotion.snappy) { model.vm.choosePreset(preset: preset) }
        if preset == .custom && ui.selection.customQueue.isEmpty { adding = true }
    }

    private func name(_ preset: PresetChoice, _ c: OnboardingCopy) -> String {
        switch preset {
        case .juzAmma: return c.presetJuzAmma
        case .juzTabarak: return c.presetJuzTabarak
        case .fromStart: return c.presetFromStart
        default: return c.presetChoose
        }
    }
}

/// One measure of a goal: its sentence («≈ 3 страницы в день») with a stepper over the shared scale (`GoalMeasure`), or the two large
/// buttons at accessibility sizes. A scale end turns its button off. Shared by the first run and the welcome after an update.
struct MeasureStepperRow: View {
    let goal: Goal
    let value: Int32
    let label: String
    /// `true` for «+», `false` for «−».
    let onStep: (Bool) -> Void
    @Environment(\.dynamicTypeSize) private var typeSize

    var body: some View {
        let text = Text(label)
            .qhText({ $0.title2 })
            .contentTransition(.numericText(value: Double(value)))
            .qhAnimation(QhMotion.snappy, value: value)
        let atTop = GoalMeasure.shared.atTop(goal: goal, value: value)
        let atBottom = GoalMeasure.shared.atBottom(goal: goal, value: value)
        let up: (() -> Void)? = atTop ? nil : { onStep(true) }
        let down: (() -> Void)? = atBottom ? nil : { onStep(false) }
        if typeSize.isAccessibilitySize {
            VStack(alignment: .leading, spacing: QhSpacing.x2) {
                text.fixedSize(horizontal: false, vertical: true)
                LargeStepButtons(label: label, onUp: up, onDown: down)
            }
        } else {
            Stepper(onIncrement: up, onDecrement: down) { text }
                .frame(minHeight: QhSpacing.minTouch)
        }
    }
}
