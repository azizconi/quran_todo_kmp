import ComposeApp
import SwiftUI

/// Owns the Kotlin `OnboardingViewModel` and its flows.
@MainActor
@Observable
final class OnboardingModel {
    @ObservationIgnored private let holder = VMHolder { IosUi.shared.onboarding() }
    @ObservationIgnored private var events: FlowEvents<OnboardingEvent>?

    let ui: FlowState<OnboardingUi>
    var vm: OnboardingViewModel { holder.vm }

    init() {
        ui = FlowState(holder.vm.ui)
    }

    func bind(onFinished: @escaping (OnboardingExit) -> Void, onFailed: @escaping () -> Void) {
        guard events == nil else { return }
        events = FlowEvents(vm.eventFlow) { event in
            switch onEnum(of: event) {
            case .finished(let done):
                onFinished(done.exit)
                // The reminders are on by default: the system asks once now, then everything is planned (lesson, ayahs, seasons).
                Task {
                    if await NotificationPermission.status() == .undetermined { _ = await NotificationPermission.request() }
                    IosAyahNotif.shared.replan()
                }
            case .finishFailed: onFailed()
            }
        }
    }
}

/// A move of the steps: forward slides in from the trailing side, back from the leading side (12% of the width + a fade).
private struct StepShift: ViewModifier {
    let x: CGFloat
    let opacity: Double
    func body(content: Content) -> some View { content.offset(x: x).opacity(opacity) }
}

private extension AnyTransition {
    static func stepMove(forward: Bool, reduced: Bool) -> AnyTransition {
        if reduced { return .opacity }
        let dx: CGFloat = 46 * (forward ? 1 : -1)
        return .asymmetric(
            insertion: .modifier(active: StepShift(x: dx, opacity: 0), identity: StepShift(x: 0, opacity: 1)),
            removal: .modifier(active: StepShift(x: -dx, opacity: 0), identity: StepShift(x: 0, opacity: 1))
        )
    }
}

/// The first run (onboarding v2): Language -> Text size -> Goals -> Measures -> «Ваш экран готов», whose one button is the first action of
/// the goals. No tour, no feature slides, no permission requests. Nothing of the progress is written until the last screen. The pages also
/// move with a horizontal swipe: the page follows the finger, the progress bar fills with the drag, a release past 28% of the width (or a
/// fling) moves on; forward only when the main button is enabled. Every page change gives a step haptic.
struct OnboardingView: View {
    @Environment(\.dynamicTypeSize) private var typeSize
    let onFinished: (OnboardingExit) -> Void

    @Environment(Copy.self) private var copy
    @Environment(AppEnvironment.self) private var env
    @Environment(\.showcase) private var sc
    @Environment(\.qhReduceMotion) private var reduced
    @LazyModel private var model = OnboardingModel()
    @State private var forward = true
    /// The swipe in points (negative = toward the next page); nil while no horizontal swipe is under way.
    @State private var dragX: CGFloat = 0
    @State private var swiping: Bool?
    @State private var pageWidth: CGFloat = 1
    /// The dial or a pinch of the text-size page holds the finger: no page swipe then.
    @State private var held = false
    /// The height of the button area: the steps leave this room at their bottom.
    @State private var footerHeight: CGFloat = 96

    var body: some View {
        let ui = model.ui.value
        let step = ui.position.step
        let c = copy.onboarding
        ZStack(alignment: .bottom) {
            // The theme's gradient (owner 2026-12-03: the background by the app's themes, light and dark).
            ShowcasePageBackground().accessibilityHidden(true)
            VStack(spacing: 0) {
            topRow(ui)
            ZStack {
                Group {
                    switch step {
                    case .language: LanguageStep(language: env.language, onSelect: { Track.tap("onboarding_select"); env.setLanguage($0) })
                    case .textSize: TextSizeStep(language: env.language, onHold: { Track.tap("onboarding_hold"); held = $0 })
                    case .goals: GoalsStep(model: model, ui: ui)
                    case .measures: MeasuresStep(model: model, ui: ui)
                    case .known: KnownStep(model: model, ui: ui)
                    case .ready: ScreenReadyStep(model: model, ui: ui)
                    }
                }
                .id(step)
                .transition(.stepMove(forward: forward, reduced: reduced))
            }
            .offset(x: reduced ? 0 : dragX * 0.6)
            .opacity(reduced ? 1 : 1 - min(abs(dragX) / pageWidth, 1) * 0.35)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .clipped()
            .background { GeometryReader { geo in Color.clear.onAppear { pageWidth = max(geo.size.width, 1) } } }
            .simultaneousGesture(swipe(ui: ui, step: step))
            }
            .qhReadableWidth()
            footer(ui: ui, step: step, c: c)
                .qhReadableWidth()
                .onGeometryChange(for: CGFloat.self) { $0.size.height } action: { footerHeight = $0 }
        }
        .environment(\.onboardingBottomInset, footerHeight)
        .preferredColorScheme(sc.scheme)
        .qhAnimation(QhMotion.enter(0.38), value: step)
        .qhHaptic(.step, trigger: step)
        .onAppear {
            model.bind(onFinished: onFinished, onFailed: { env.toaster.show(copy.onboarding.finishFailed, kind: .error) })
            model.vm.setLanguage(next: env.language)
        }
        .onChange(of: copy.language) { _, language in model.vm.setLanguage(next: language) }
    }

    private var backLabel: String {
        switch copy.language {
        case .ru: return "Назад"
        case .tg: return "Ба қафо"
        case .uz: return "Orqaga"
        case .tr: return "Geri"
        case .en: return "Back"
        default: return "Back"
        }
    }

    // MARK: Swipe

    private func canForward(_ ui: OnboardingUi, _ step: OnboardingStep) -> Bool {
        let sel = ui.selection
        switch step {
        case .language, .textSize: return true
        case .goals: return !ui.goals.isEmpty
        case .measures: return ui.goals.contains(.memorize) ? !sel.queue.isEmpty : true
        case .known: return !OnboardingPlanMath.shared.nothingToLearn(selection: sel)
        case .ready: return false
        }
    }

    private func goBack() {
        forward = false
        _ = model.vm.back()
    }

    /// A horizontal drag moves the pages; a mostly vertical one is left to the scroll view. A blocked direction (back on page 1, forward
    /// with a disabled button) follows the finger with resistance, so the page still feels alive, and springs back.
    private func swipe(ui: OnboardingUi, step: OnboardingStep) -> some Gesture {
        DragGesture(minimumDistance: 16)
            .onChanged { value in
                if held { return }
                let dx = value.translation.width
                let dy = value.translation.height
                if swiping == nil { swiping = abs(dx) > abs(dy) * 1.3 }
                guard swiping == true else { return }
                let blocked = (dx < 0 && !canForward(ui, step)) || (dx > 0 && Int(ui.segmentIndex) == 0)
                dragX = blocked ? dx * 0.18 : dx
            }
            .onEnded { value in
                defer { swiping = nil }
                guard swiping == true, !held else {
                    withQhAnimation(QhMotion.bouncy) { dragX = 0 }
                    return
                }
                Track.gesture(dragX < 0 ? "swipe_left" : "swipe_right", "onboarding_page")
                let predicted = value.predictedEndTranslation.width
                let threshold = pageWidth * 0.28
                if (dragX < -threshold || predicted < -pageWidth * 0.6) && dragX < 0 && canForward(ui, step) {
                    forward = true
                    withQhAnimation(QhMotion.enter(0.38)) {
                        dragX = 0
                        model.vm.next()
                    }
                } else if (dragX > threshold || predicted > pageWidth * 0.6) && dragX > 0 && Int(ui.segmentIndex) > 0 {
                    forward = false
                    withQhAnimation(QhMotion.enter(0.38)) {
                        dragX = 0
                        _ = model.vm.back()
                    }
                } else {
                    withQhAnimation(QhMotion.bouncy) { dragX = 0 }
                }
            }
    }

    // MARK: Chrome

    private func topRow(_ ui: OnboardingUi) -> some View {
        let index = Int(ui.segmentIndex)
        let total = Int(ui.segmentCount)
        return HStack(spacing: QhSpacing.x3) {
            ZStack {
                if index > 0 {
                    Button { Track.tap("onboarding_back_label"); goBack() } label: {
                        Image(systemName: "chevron.backward")
                            .font(.system(size: 13, weight: .bold))
                            .foregroundStyle(sc.fg)
                            .frame(width: 32, height: 32)
                            .background(sc.glass(0.18), in: Circle())
                            .frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch)
                            .contentShape(Rectangle())
                    }
                    .accessibilityLabel(backLabel)
                    .transition(.scale(scale: 0.6).combined(with: .opacity))
                }
            }
            .frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch)
            HStack(spacing: 4) {
                // Filled up to the page index minus the swipe in pages: a drag toward the next page fills its segment with the finger.
                let progress = CGFloat(index) - max(min(dragX / pageWidth, 1), -1)
                ForEach(0..<total, id: \.self) { i in
                    let fill = min(max(progress + 1 - CGFloat(i), 0), 1)
                    GeometryReader { geo in
                        ZStack(alignment: .leading) {
                            Capsule().fill(sc.glass(0.3))
                            Capsule().fill(sc.solid).frame(width: geo.size.width * fill)
                        }
                    }
                    .frame(height: 3)
                    .animation(swiping == true || reduced ? nil : QhMotion.gentle, value: fill)
                }
            }
            .accessibilityElement(children: .ignore)
            .accessibilityLabel(copy.onboarding.stepLabel(step: Int32(index + 1), total: Int32(total)))
            Color.clear.frame(width: QhSpacing.minTouch, height: 1)
        }
        .padding(.horizontal, QhSpacing.x2)
        .qhAnimation(QhMotion.snappy, value: index > 0)
    }

    private func firstActionLabel(_ ui: OnboardingUi, _ c: OnboardingCopy) -> String {
        switch ui.firstAction {
        case .lesson: return c.readyStart
        case .readFromStart: return c.startReadFromStart
        case .continueReading:
            let place = ui.continuePlace
            return c.continueReading(surah: place?.surah ?? 1, ayah: place?.ayahInSurah?.int32Value ?? 1)
        case .scroll: return c.startScroll
        }
    }

    private func footer(ui: OnboardingUi, step: OnboardingStep, c: OnboardingCopy) -> some View {
        let sel = ui.selection
        let known = sel.known
        var primary = c.next
        var note: String?
        var enabled = true
        var loading = false
        var onPrimary: () -> Void = { forward = true; model.vm.next() }

        switch step {
        case .language:
            primary = c.start
        case .textSize:
            break
        case .goals:
            enabled = !ui.goals.isEmpty
            // At accessibility sizes the hint would cover the goal cards: the disabled button says enough.
            note = ui.goals.isEmpty && !typeSize.isAccessibilitySize ? c.goalsNeedOne : nil
        case .measures:
            enabled = ui.goals.contains(.memorize) ? !sel.queue.isEmpty : true
        case .known:
            if OnboardingPlanMath.shared.nothingToLearn(selection: sel) {
                enabled = false
                switch sel.preset {
                case .juzAmma: note = c.allKnownJuzAmma
                case .juzTabarak: note = c.allKnownJuzTabarak
                case .fromStart: note = c.allKnownFromStart
                default: note = c.allKnownCustom
                }
            } else {
                primary = known.isEmpty ? c.knownNone : c.next
                note = known.isEmpty ? nil : c.knownCount(count: Int32(known.count))
            }
        case .ready:
            primary = firstActionLabel(ui, c)
            loading = ui.finishing
            enabled = !ui.finishing
            onPrimary = { model.vm.finish() }
        }
        return VStack(spacing: QhSpacing.x2) {
            if let note {
                Text(note).font(.custom("Manrope-Medium", size: 14, relativeTo: .callout)).foregroundStyle(sc.fg.opacity(0.85))
                    .multilineTextAlignment(.center)
                    .transition(.opacity.combined(with: .move(edge: .bottom)))
            }
            ShowcaseButton(title: primary, enabled: enabled && !loading) { Track.tap("onboarding_primary"); onPrimary() }
                .overlay { if loading { ProgressView().tint(sc.onSolid) } }
        }
        .padding(.horizontal, QhSpacing.screen)
        .padding(.top, QhSpacing.x2).padding(.bottom, QhSpacing.x2)
        // The page's bottom colour fades in under the button, from above it.
        .background(alignment: .bottom) { ShowcaseBottomFade().padding(.top, -44) }
        .qhAnimation(QhMotion.gentle, value: note)
    }
}
