import ComposeApp
import SwiftUI

/// Step 3 (mockup «How much a day?»): one white card per chosen goal with its tile, its name, the value in green and a segmented control of
/// three or four amounts (pages 1/2/4/10, ayahs 3/5/10, minutes 3/6/12). Under them «What do you already know?» (Memorize only; it opens
/// the list of known surahs in a sheet) and the note «This is a guide, not a promise». The old menu «What to learn» is gone: the list starts
/// with Juz Amma and is changed in «My plan».
struct MeasuresStep: View {
    let model: OnboardingModel
    let ui: OnboardingUi
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @State private var knownOpen = false

    private static let order: [Goal] = todayGoalOrder

    var body: some View {
        let c = copy.onboarding
        StepColumn(title: c.measuresTitle, subtitle: c.measuresSubtitle) {
            ForEach(Self.order.filter { ui.goals.contains($0) }, id: \.self) { goal in
                MeasureCardView(goal: goal, value: value(goal), onStep: { up in
                    QhHaptics.shared.perform(.step)
                    model.vm.stepMeasure(goal: goal, up: up)
                })
            }
            if ui.goals.contains(.memorize) {
                Button { knownOpen = true } label: {
                    HStack(spacing: QhSpacing.x2) {
                        Text(c.knownTitle).qhText({ $0.body }).multilineTextAlignment(.leading).fixedSize(horizontal: false, vertical: true)
                        Spacer(minLength: QhSpacing.x2)
                        Text(ui.selection.known.isEmpty ? c.knownNone : c.knownCount(count: Int32(ui.selection.known.count)))
                            .qhText({ $0.body }, color: { $0.inkSecondary }).multilineTextAlignment(.trailing)
                    }
                    .padding(.horizontal, 16)
                    .frame(maxWidth: .infinity, minHeight: 56, alignment: .leading)
                    .background(qh.colors.surface, in: MockCard.shape)
                    .contentShape(MockCard.shape)
                }
                .buttonStyle(.plain)
                .accessibilityAddTraits(.isButton)
            }
            Text(c.measuresNote).qhText({ $0.label }, color: { $0.inkTertiary }).fontWeight(.regular)
                .multilineTextAlignment(.center).frame(maxWidth: .infinity).padding(.horizontal, QhSpacing.x2)
        }
        .sheet(isPresented: $knownOpen) {
            NavigationStack {
                KnownStep(model: model, ui: ui)
                    .navigationTitle(c.knownTitle).navigationBarTitleDisplayMode(.inline)
                    .toolbar { ToolbarItem(placement: .confirmationAction) { Button(copy.today.done) { knownOpen = false } } }
            }
            .presentationDetents([.large])
        }
    }

    private func value(_ goal: Goal) -> Int32 {
        switch goal {
        case .read: return ui.pages
        case .meaning: return ui.ayahs
        case .memorize: return ui.minutes
        }
    }
}

/// One measure card (mockup): tile, name, the value in green and the segmented control of the usual amounts. The control picks the amount
/// nearest to the saved value; a tap steps along the shared scale until it reaches the amount.
private struct MeasureCardView: View {
    let goal: Goal
    let value: Int32
    let onStep: (Bool) -> Void
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh

    var body: some View {
        let c = copy.onboarding
        let (name, icon, line, segments): (String, String, String, [Int32]) = {
            switch goal {
            case .read: return (c.measureReadLabel, "book", c.measureRead(pages: value), c.measureSegmentsRead.map { $0.int32Value })
            case .meaning: return (c.measureMeaningLabel, "text.quote", c.measureMeaning(ayahs: value), c.measureSegmentsMeaning.map { $0.int32Value })
            default: return (c.measureMemorizeLabel, "graduationcap", c.measureMemorize(minutes: value), c.measureSegmentsMemorize.map { $0.int32Value })
            }
        }()
        let amount = line.hasPrefix("\(name): ") ? String(line.dropFirst(name.count + 2)) : line
        let nearest = segments.indices.min(by: { abs(segments[$0] - value) < abs(segments[$1] - value) }) ?? 0
        let selection = Binding<Int>(get: { nearest }, set: { index in moveTo(segments[index]) })
        MockSurface(padding: EdgeInsets(top: 14, leading: 16, bottom: 14, trailing: 16)) {
            HStack(spacing: 12) {
                Image(systemName: icon).qhIcon(18, weight: .semibold, relativeTo: .body).foregroundStyle(qh.colors.primary)
                    .frame(width: 36, height: 36).background(qh.colors.primaryContainer, in: RoundedRectangle(cornerRadius: 11, style: .continuous))
                    .accessibilityHidden(true)
                Text(name).qhText({ $0.title2 }).multilineTextAlignment(.leading).fixedSize(horizontal: false, vertical: true)
                Spacer(minLength: 0)
                Text(amount).qhText({ $0.title2 }, color: { $0.primary }).multilineTextAlignment(.trailing)
                    .contentTransition(.numericText(value: Double(value)))
                    .qhAnimation(QhMotion.snappy, value: value)
            }
            QhSegmentedControl(options: segments.map { String($0) }, selection: selection)
                .padding(.top, 12)
                .accessibilityLabel(name)
        }
    }

    /// Steps along the scale of the goal until [target] is reached.
    private func moveTo(_ target: Int32) {
        let steps = GoalMeasure.shared.steps(goal: goal).map { $0.int32Value }
        guard let b = steps.firstIndex(of: target) else { return }
        let a = steps.lastIndex(where: { $0 <= value }) ?? 0
        let up = b > a || (b == a && value < target)
        let count = max(abs(b - a), steps[a] != value ? 1 : 0)
        for _ in 0..<count { onStep(up) }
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
