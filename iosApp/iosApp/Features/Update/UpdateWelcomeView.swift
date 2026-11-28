import ComposeApp
import SwiftUI
import UIKit

/// The welcome for people who updated (phase 5, A): shown once, over the main tabs, after the launch gate; never to a new install.
/// Four steps (what changed, goals and measures, the screen, ready), «Оставить как есть» on every step, and closing it (swipe down, the
/// close button) means the same. Nothing is written until the last button. The state lives in Kotlin (`UpdateWelcomeViewModel`).
struct UpdateWelcomeView: View {
    @Environment(\.dismiss) private var dismiss
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    @State private var model = UpdateWelcomeModel()

    var body: some View {
        let ui = model.ui.value
        let c = copy.updateWelcome
        VStack(spacing: 0) {
            topRow(ui, c)
            ZStack {
                Group {
                    switch ui.step {
                    case .changes: ChangesStep(copy: c)
                    case .goals: GoalsAndMeasuresStep(model: model, ui: ui, copy: c)
                    case .screen: MainScreenStep(model: model, ui: ui, copy: c)
                    case .ready: ReadyStep(model: model, ui: ui, copy: c)
                    }
                }
                .id(ui.step)
                .transition(.welcomeMove(forward: model.forward, reduced: reduced))
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .clipped()
            footer(ui, c)
        }
        .background(qh.colors.bg.ignoresSafeArea())
        .qhAnimation(QhMotion.enter(0.38), value: ui.step)
        .onAppear { model.vm.shown() }
        .onChange(of: ui.step) { _, _ in UIAccessibility.post(notification: .screenChanged, argument: nil) }
        // A swipe down (or any other way out) is "Keep as it is"; after a button it does nothing.
        .onDisappear { model.keepAsIs() }
    }

    // MARK: Chrome

    private func topRow(_ ui: UpdateWelcomeUi, _ c: UpdateWelcomeCopy) -> some View {
        let index = Int(ui.stepIndex)
        let total = Int(ui.stepCount)
        return HStack(spacing: QhSpacing.x3) {
            ZStack {
                if index > 0 {
                    QhIconButton(icon: "chevron.backward", label: backLabel, filled: false) { model.back() }
                        .transition(.scale(scale: 0.6).combined(with: .opacity))
                }
            }
            .frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch)
            HStack(spacing: 6) {
                ForEach(0..<total, id: \.self) { i in
                    Capsule().fill(i <= index ? qh.colors.primary : qh.colors.surfaceStrong).frame(height: 4)
                        .qhAnimation(QhMotion.snappy, value: index)
                }
            }
            .accessibilityElement(children: .ignore)
            .accessibilityLabel(c.stepOf(step: Int32(index + 1), total: Int32(total)))
            QhIconButton(icon: "xmark", label: c.keepAsIs, filled: false) {
                model.keepAsIs()
                dismiss()
            }
        }
        .padding(.horizontal, QhSpacing.x2)
        .qhAnimation(QhMotion.snappy, value: index > 0)
    }

    private var backLabel: String {
        switch copy.language {
        case .ru: return "Назад"
        case .tg: return "Ба қафо"
        case .uz: return "Orqaga"
        case .tr: return "Geri"
        default: return "Back"
        }
    }

    private func footer(_ ui: UpdateWelcomeUi, _ c: UpdateWelcomeCopy) -> some View {
        let last = ui.step == .ready
        return VStack(spacing: QhSpacing.x1) {
            if model.failed {
                Text(copy.onboarding.finishFailed).qhText({ $0.callout }, color: { $0.danger }).multilineTextAlignment(.center)
            }
            QhButton(last ? c.done : c.next, loading: ui.finishing, fullWidth: true, haptic: last ? .success : nil) {
                if last {
                    Task {
                        if await model.finish() { dismiss() }
                    }
                } else {
                    model.next()
                }
            }
            .disabled(!ui.canContinue || ui.finishing)
            QhButton(c.keepAsIs, variant: .text, fullWidth: true) {
                model.keepAsIs()
                dismiss()
            }
            .disabled(ui.finishing)
        }
        .padding(.horizontal, QhSpacing.screen)
        .padding(.top, QhSpacing.x2).padding(.bottom, QhSpacing.x2)
        .background(qh.colors.bg)
    }
}

// MARK: - Step motion

private struct WelcomeShift: ViewModifier {
    let x: CGFloat
    let opacity: Double
    func body(content: Content) -> some View { content.offset(x: x).opacity(opacity) }
}

private extension AnyTransition {
    /// Forward slides in from the trailing side (`.push(from: .trailing)`), back from the leading side; Reduce Motion only fades.
    static func welcomeMove(forward: Bool, reduced: Bool) -> AnyTransition {
        if reduced { return .opacity }
        let dx: CGFloat = 46 * (forward ? 1 : -1)
        return .asymmetric(
            insertion: .modifier(active: WelcomeShift(x: dx, opacity: 0), identity: WelcomeShift(x: 0, opacity: 1)),
            removal: .modifier(active: WelcomeShift(x: -dx, opacity: 0), identity: WelcomeShift(x: 0, opacity: 1))
        )
    }
}

// MARK: - Step 1: what changed

private struct ChangesStep: View {
    let copy: UpdateWelcomeCopy
    @Environment(\.qh) private var qh
    @Environment(\.dynamicTypeSize) private var typeSize

    private static let icons = ["rectangle.split.3x1", "sun.max", "rectangle.stack"]

    var body: some View {
        StepColumn(title: copy.changesTitle, subtitle: "") {
            ForEach(Array(copy.changesLines.enumerated()), id: \.offset) { index, line in
                let icon = Image(systemName: Self.icons[min(index, Self.icons.count - 1)])
                    .qhIcon(24, weight: .semibold, relativeTo: .title2)
                    .foregroundStyle(qh.colors.primary)
                    .accessibilityHidden(true)
                let texts = VStack(alignment: .leading, spacing: 4) {
                    Text(line.title).qhText({ $0.title1 }).fixedSize(horizontal: false, vertical: true)
                    Text(line.body).qhText({ $0.callout }, color: { $0.inkSecondary }).fixedSize(horizontal: false, vertical: true)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                Group {
                    if typeSize.isAccessibilitySize {
                        VStack(alignment: .leading, spacing: QhSpacing.x2) { icon; texts }
                    } else {
                        HStack(alignment: .top, spacing: QhSpacing.x3) { icon.frame(width: 32, alignment: .leading); texts }
                    }
                }
                .padding(QhSpacing.card)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(qh.colors.surface, in: qh.shapes.lgShape)
                .accessibilityElement(children: .combine)
            }
        }
    }
}

// MARK: - Step 2: goals and measures

private struct GoalsAndMeasuresStep: View {
    let model: UpdateWelcomeModel
    let ui: UpdateWelcomeUi
    let copy: UpdateWelcomeCopy
    @Environment(Copy.self) private var all
    @Environment(\.qh) private var qh

    private static let order: [Goal] = [.memorize, .read, .meaning]

    var body: some View {
        let c = all.onboarding
        StepColumn(title: copy.goalsTitle, subtitle: copy.goalsHint) {
            GoalCards(goals: ui.goals) { model.vm.toggleGoal(goal: $0) }
            ForEach(Self.order.filter { ui.goals.contains($0) }, id: \.self) { goal in
                MeasureStepperRow(goal: goal, value: value(goal), label: label(goal, c)) { up in
                    QhHaptics.shared.perform(.step)
                    step(goal, up: up)
                }
                .padding(.horizontal, QhSpacing.card)
                .background(qh.colors.surface, in: qh.shapes.lgShape)
            }
            if ui.showKeepPlanNote {
                Text(copy.keepPlanNote).qhText({ $0.callout }, color: { $0.inkSecondary }).fixedSize(horizontal: false, vertical: true)
                    .transition(.opacity)
            }
            if ui.goals.isEmpty {
                Text(c.goalsNeedOne).qhText({ $0.callout }, color: { $0.inkSecondary })
            }
        }
        .qhAnimation(QhMotion.gentle, value: ui.goals)
    }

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

    private func step(_ goal: Goal, up: Bool) {
        let current = value(goal)
        let next = up ? GoalMeasure.shared.stepUp(goal: goal, value: current) : GoalMeasure.shared.stepDown(goal: goal, value: current)
        switch goal {
        case .read: model.vm.setPages(value: next)
        case .meaning: model.vm.setAyahs(value: next)
        case .memorize: model.vm.setMinutes(value: next)
        }
    }
}

// MARK: - Step 3: the screen

private struct MainScreenStep: View {
    let model: UpdateWelcomeModel
    let ui: UpdateWelcomeUi
    let copy: UpdateWelcomeCopy
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced

    private var spring: Animation { reduced ? .easeInOut(duration: QhMotion.short) : QhMotion.snappy }

    var body: some View {
        // Without Today on the bar the Quran is the main tab whatever the choice says.
        let todayMain = ui.todayVisible && ui.todayFirst
        StepColumn(title: copy.screenTitle, subtitle: "") {
            Text(copy.mainTabLabel).qhText({ $0.title2 }).accessibilityAddTraits(.isHeader)
            VStack(spacing: QhSpacing.x2) {
                TabChoice(title: copy.tabToday, selected: todayMain, enabled: ui.todayVisible) { setFirst(true) }
                TabChoice(title: copy.tabQuran, selected: !todayMain, enabled: true) { setFirst(false) }
            }
            AdaptiveToggleRow(title: copy.showToday, isOn: Binding(get: { ui.todayVisible }, set: setVisible))
                .padding(.horizontal, QhSpacing.card)
                .background(qh.colors.surface, in: qh.shapes.lgShape)
            TabBarPreview(tabs: ui.preview.tabs)
            if ui.showKeepPlanNote {
                Text(copy.keepPlanNote).qhText({ $0.callout }, color: { $0.inkSecondary }).fixedSize(horizontal: false, vertical: true)
            }
        }
        .qhAnimation(spring, value: ui.todayVisible)
        .qhAnimation(spring, value: ui.todayFirst)
    }

    private func setFirst(_ today: Bool) {
        QhHaptics.shared.perform(.segment)
        withQhAnimation(spring) { model.vm.setTodayFirst(value: today) }
    }

    private func setVisible(_ value: Bool) {
        QhHaptics.shared.perform(.tick)
        withQhAnimation(spring) { model.vm.setTodayVisible(value: value) }
    }
}

/// A one-of-two row: the title and a filled or empty circle. Selected is announced as such.
private struct TabChoice: View {
    let title: String
    let selected: Bool
    let enabled: Bool
    let action: () -> Void
    @Environment(\.qh) private var qh

    var body: some View {
        let shape = qh.shapes.lgShape
        Button(action: action) {
            HStack(spacing: QhSpacing.x3) {
                Text(title).qhText({ $0.title2 }).frame(maxWidth: .infinity, alignment: .leading).fixedSize(horizontal: false, vertical: true)
                Image(systemName: selected ? "checkmark.circle.fill" : "circle")
                    .font(.title2)
                    .foregroundStyle(selected ? qh.colors.primary : qh.colors.inkTertiary)
                    .accessibilityHidden(true)
            }
            .padding(QhSpacing.card)
            .frame(maxWidth: .infinity, minHeight: QhSpacing.minTouch, alignment: .leading)
            .background(selected ? qh.colors.primaryContainer : qh.colors.surface, in: shape)
            .overlay { shape.stroke(selected ? qh.colors.primary : qh.colors.hairline, lineWidth: selected ? 1.5 : 1) }
            .contentShape(shape)
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
        .opacity(enabled ? 1 : 0.5)
        .accessibilityAddTraits(selected ? [.isButton, .isSelected] : .isButton)
    }
}

// MARK: - Step 4: ready

private struct ReadyStep: View {
    let model: UpdateWelcomeModel
    let ui: UpdateWelcomeUi
    let copy: UpdateWelcomeCopy
    @Environment(Copy.self) private var all
    @Environment(\.qh) private var qh
    @Environment(\.dynamicTypeSize) private var typeSize

    var body: some View {
        StepColumn(title: copy.readyTitle, subtitle: copy.readyHint) {
            if !typeSize.isAccessibilitySize {
                ScreenPreviewPanel(preview: ui.preview, todayVisible: ui.todayVisible)
            }
            TabBarPreview(tabs: ui.preview.tabs)
            if let offer = ui.translation {
                translationBlock(offer)
            }
            consentBlock
        }
    }

    /// The line about the translation: what it is now and, where the platform allows the previous edition, a switch to keep it.
    @ViewBuilder private func translationBlock(_ offer: TranslationUpgradeOffer) -> some View {
        VStack(alignment: .leading, spacing: QhSpacing.x2) {
            Text(copy.translationNow(name: offer.newEditionName)).qhText({ $0.body }).fixedSize(horizontal: false, vertical: true)
            if offer.canKeepPrevious, let previous = offer.previousEditionName {
                AdaptiveToggleRow(title: copy.keepPrevious(name: previous),
                                  isOn: Binding(get: { ui.keepPreviousTranslation },
                                                set: { QhHaptics.shared.perform(.tick); model.vm.keepPreviousTranslation(keep: $0) }))
            }
        }
        .padding(QhSpacing.card)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(qh.colors.surface, in: qh.shapes.lgShape)
        .accessibilityElement(children: .contain)
    }

    /// The honest line about the anonymous statistics next to a switch that is off until the person turns it on.
    private var consentBlock: some View {
        VStack(alignment: .leading, spacing: QhSpacing.x1) {
            AdaptiveToggleRow(title: all.consent.toggle,
                              isOn: Binding(get: { ui.analytics }, set: { QhHaptics.shared.perform(.tick); model.vm.setAnalytics(on: $0) }))
            Text(all.consent.body).qhText({ $0.callout }, color: { $0.inkSecondary }).fixedSize(horizontal: false, vertical: true)
                .padding(.bottom, QhSpacing.x2)
        }
        .padding(.horizontal, QhSpacing.card)
        .background(qh.colors.surface, in: qh.shapes.lgShape)
        .accessibilityElement(children: .contain)
    }
}
