import ComposeApp
import SwiftUI
import UIKit

/// The welcome for people who updated (phase 5, A; W2): shown once, over the main tabs, after the launch gate; never to a new install.
/// A swipeable carousel of short looping demos of what is new (one page each; nothing advances by itself), then the goals, the first
/// tab and a ready page. «Оставить как есть» on every page, and closing it (swipe down) means the same. Nothing is written until the
/// last button. The state lives in Kotlin (`UpdateWelcomeViewModel`); the pictures are `DemoPicture`s (see `DemoKit.swift`).
struct UpdateWelcomeView: View {
    @Environment(\.dismiss) private var dismiss
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    @State private var model = UpdateWelcomeModel()
    /// The demo page on the screen (the id of the page in the carousel).
    @State private var demoPage: Int? = 0

    private let demos: [UpdateDemo] = Array(UpdateDemos.shared.all)

    private var page: Int { demoPage ?? 0 }

    var body: some View {
        let ui = model.ui.value
        let c = copy.updateWelcome
        VStack(spacing: 0) {
            topRow(ui, c)
            ZStack {
                Group {
                    switch ui.step {
                    case .changes: DemoCarousel(demos: demos, copy: c, page: $demoPage, visible: ui.step == .changes)
                    case .goals: GoalsPage(model: model, ui: ui, copy: c)
                    case .screen: ScreenPage(model: model, ui: ui, copy: c)
                    case .ready: ReadyPage(model: model, ui: ui, copy: c)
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

    // MARK: Moves

    private func goNext(_ ui: UpdateWelcomeUi) {
        if ui.step == .changes && page < demos.count - 1 {
            QhHaptics.shared.perform(.step)
            withQhAnimation(QhMotion.gentle) { demoPage = page + 1 }
        } else {
            model.next()
        }
    }

    private func goBack(_ ui: UpdateWelcomeUi) {
        if ui.step == .changes && page > 0 {
            withQhAnimation(QhMotion.gentle) { demoPage = page - 1 }
        } else {
            model.back()
        }
    }

    // MARK: Chrome

    /// One row of dots for the whole welcome: the demos, then goals, the tab and ready.
    private func topRow(_ ui: UpdateWelcomeUi, _ c: UpdateWelcomeCopy) -> some View {
        let total = demos.count + Int(ui.stepCount) - 1
        let index = ui.step == .changes ? page : demos.count + Int(ui.stepIndex) - 1
        return HStack(spacing: QhSpacing.x3) {
            ZStack {
                if index > 0 {
                    QhIconButton(icon: "chevron.backward", label: backLabel, filled: false) { goBack(ui) }
                        .transition(.scale(scale: 0.6).combined(with: .opacity))
                }
            }
            .frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch)
            HStack(spacing: 6) {
                ForEach(0..<total, id: \.self) { i in
                    Capsule()
                        .fill(i == index ? qh.colors.primary : (i < index ? qh.colors.primary.opacity(0.4) : qh.colors.surfaceStrong))
                        .frame(width: i == index ? 20 : 7, height: 7)
                        .qhAnimation(QhMotion.snappy, value: index)
                }
            }
            .frame(maxWidth: .infinity)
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
                    goNext(ui)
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
    /// Forward slides in from the trailing side, back from the leading side; Reduce Motion only fades.
    static func welcomeMove(forward: Bool, reduced: Bool) -> AnyTransition {
        if reduced { return .opacity }
        let dx: CGFloat = 46 * (forward ? 1 : -1)
        return .asymmetric(
            insertion: .modifier(active: WelcomeShift(x: dx, opacity: 0), identity: WelcomeShift(x: 0, opacity: 1)),
            removal: .modifier(active: WelcomeShift(x: -dx, opacity: 0), identity: WelcomeShift(x: 0, opacity: 1))
        )
    }
}

// MARK: - The carousel of demos

private struct DemoCarousel: View {
    let demos: [UpdateDemo]
    let copy: UpdateWelcomeCopy
    @Binding var page: Int?
    let visible: Bool

    @Environment(\.qhReduceMotion) private var reduced
    @Environment(\.dynamicTypeSize) private var typeSize

    /// How tall the picture is: all the room that is left at normal text, 130 pt at AX3 and AX4, none at AX5 (the shared rule of `InkMotion`).
    private func pictureHeight(_ available: CGFloat) -> CGFloat? {
        switch InkIllustration.size(for: typeSize) {
        case .full: return min(max(available, 210), 420)
        case .hidden: return nil
        default: return 130
        }
    }

    var body: some View {
        GeometryReader { geo in
            let height = pictureHeight(geo.size.height - 190)
            ScrollView(.horizontal) {
                LazyHStack(spacing: 0) {
                    ForEach(Array(demos.enumerated()), id: \.offset) { index, demo in
                        DemoPage(demo: demo, copy: copy, active: visible && (page ?? 0) == index, pictureHeight: height, reduced: reduced)
                            .containerRelativeFrame([.horizontal, .vertical])
                            .id(index)
                    }
                }
                .scrollTargetLayout()
            }
            .scrollTargetBehavior(.paging)
            .scrollPosition(id: $page)
            .scrollIndicators(.hidden)
        }
    }
}

private struct DemoPage: View {
    let demo: UpdateDemo
    let copy: UpdateWelcomeCopy
    let active: Bool
    let pictureHeight: CGFloat?
    let reduced: Bool
    @Environment(\.qh) private var qh

    var body: some View {
        let words = copy.demo(demo: demo)
        ScrollView {
            VStack(alignment: .leading, spacing: QhSpacing.x5) {
                if let pictureHeight {
                    DemoPicture(demo: demo, active: active, label: words.spoken, anchorBottom: demo != .offline, scene: Pen.scene(for: demo))
                        .frame(height: pictureHeight)
                        // The picture travels a little faster than the text, and fades towards the edges.
                        .visualEffect { content, proxy in
                            let minX = proxy.frame(in: .scrollView(axis: .horizontal)).minX
                            let far = min(1, abs(minX) / max(proxy.size.width, 1))
                            return content
                                .offset(x: reduced ? 0 : minX * 0.16)
                                .opacity(reduced ? 1 : 1 - far * 0.5)
                        }
                }
                VStack(alignment: .leading, spacing: QhSpacing.x2) {
                    Text(copy.whatsNew).qhText({ $0.callout }, color: { $0.primary })
                    Text(words.title).qhText({ $0.headline }).accessibilityAddTraits(.isHeader)
                        .fixedSize(horizontal: false, vertical: true)
                    Text(words.caption).qhText({ $0.body }, color: { $0.inkSecondary })
                        .fixedSize(horizontal: false, vertical: true)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .visualEffect { content, proxy in
                    let minX = proxy.frame(in: .scrollView(axis: .horizontal)).minX
                    return content.opacity(reduced ? 1 : max(0, 1 - min(1, abs(minX) / max(proxy.size.width, 1)) * 1.4))
                }
            }
            .padding(.horizontal, QhSpacing.screen)
            .padding(.top, QhSpacing.x2).padding(.bottom, QhSpacing.x4)
        }
        .scrollIndicators(.hidden)
    }
}

// MARK: - A page after the demos

/// The title, one line, then the pictures to choose from. Scrolls at large text.
private struct PageColumn<Content: View>: View {
    let title: String
    let hint: String?
    @ViewBuilder var content: () -> Content

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: QhSpacing.x5) {
                VStack(alignment: .leading, spacing: QhSpacing.x2) {
                    Text(title).qhText({ $0.headline }).accessibilityAddTraits(.isHeader).fixedSize(horizontal: false, vertical: true)
                    if let hint { Text(hint).qhText({ $0.body }, color: { $0.inkSecondary }).fixedSize(horizontal: false, vertical: true) }
                }
                content()
            }
            .padding(.horizontal, QhSpacing.screen)
            .padding(.top, QhSpacing.x2).padding(.bottom, QhSpacing.x4)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .scrollIndicators(.hidden)
    }
}

/// A tile that scales up a little when chosen, a press squeeze, and the colours of a chosen thing.
private struct TileStyle: ButtonStyle {
    let selected: Bool
    let reduced: Bool
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .scaleEffect(reduced ? 1 : (configuration.isPressed ? 0.97 : (selected ? 1.03 : 1)))
            .animation(reduced ? nil : QhMotion.bouncy, value: selected)
            .animation(reduced ? nil : QhMotion.press, value: configuration.isPressed)
    }
}

/// The round check that pops into the corner of a chosen tile.
private struct CheckBadge: View {
    let visible: Bool
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced

    var body: some View {
        ZStack {
            if visible {
                Image(systemName: "checkmark")
                    .font(.system(size: 12, weight: .bold))
                    .foregroundStyle(qh.colors.onPrimary)
                    .frame(width: 24, height: 24)
                    .background(qh.colors.primary, in: Circle())
                    .transition(reduced ? .opacity : .scale(scale: 0.4).combined(with: .opacity))
            }
        }
        .frame(width: 24, height: 24)
        .qhAnimation(QhMotion.bouncy, value: visible)
        .accessibilityHidden(true)
    }
}

// MARK: Goals: big icon tiles, several can be on

private struct GoalsPage: View {
    let model: UpdateWelcomeModel
    let ui: UpdateWelcomeUi
    let copy: UpdateWelcomeCopy
    @Environment(Copy.self) private var all
    @Environment(\.qh) private var qh
    @Environment(\.dynamicTypeSize) private var typeSize

    private static let order: [Goal] = [.memorize, .read, .meaning]

    var body: some View {
        let c = all.onboarding
        PageColumn(title: copy.goalsTitle, hint: copy.goalsHint) {
            let tiles = ForEach(Self.order, id: \.self) { goal in
                GoalTile(icon: icon(goal), title: title(goal, c), selected: ui.goals.contains(goal), stacked: !typeSize.isAccessibilitySize) {
                    QhHaptics.shared.perform(.segment)
                    model.vm.toggleGoal(goal: goal)
                }
            }
            if typeSize.isAccessibilitySize {
                VStack(spacing: QhSpacing.x3) { tiles }
            } else {
                HStack(spacing: QhSpacing.x3) { tiles }
            }
            // The measure of a goal only while that goal is on: compact rows under the tiles.
            ForEach(Self.order.filter { ui.goals.contains($0) }, id: \.self) { goal in
                MeasureStepperRow(goal: goal, value: value(goal), label: label(goal, c)) { up in
                    QhHaptics.shared.perform(.step)
                    step(goal, up: up)
                }
                .padding(.horizontal, QhSpacing.card)
                .background(qh.colors.surface, in: qh.shapes.lgShape)
                .transition(.opacity.combined(with: .scale(scale: 0.96)))
            }
            if ui.goals.isEmpty {
                Text(c.goalsNeedOne).qhText({ $0.callout }, color: { $0.inkSecondary })
            }
            // Memorize off with a plan in place: the cards go, the plan stays.
            if ui.showKeepPlanNote {
                Text(copy.keepPlanNote).qhText({ $0.callout }, color: { $0.inkSecondary }).fixedSize(horizontal: false, vertical: true)
                    .transition(.opacity)
            }
        }
        .qhAnimation(QhMotion.gentle, value: ui.goals)
    }

    private func icon(_ goal: Goal) -> String {
        switch goal {
        case .read: return "book"
        case .meaning: return "text.quote"
        case .memorize: return "graduationcap"
        }
    }

    private func title(_ goal: Goal, _ c: OnboardingCopy) -> String {
        switch goal {
        case .read: return c.goalReadTitle
        case .meaning: return c.goalMeaningTitle
        case .memorize: return c.goalMemorizeTitle
        }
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

private struct GoalTile: View {
    let icon: String
    let title: String
    let selected: Bool
    /// An icon over the title (three in a row); false is a full-width row (large text).
    let stacked: Bool
    let action: () -> Void
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced

    var body: some View {
        let shape = qh.shapes.lgShape
        let badge = Image(systemName: icon)
            .qhIcon(26, weight: .semibold, relativeTo: .title2)
            .foregroundStyle(selected ? qh.colors.onPrimary : qh.colors.inkSecondary)
            .frame(width: 56, height: 56)
            .background(selected ? qh.colors.primary : qh.colors.surfaceMuted, in: Circle())
            .accessibilityHidden(true)
        Button(action: action) {
            Group {
                if stacked {
                    VStack(spacing: QhSpacing.x3) {
                        badge
                        Text(title).qhText({ $0.title2 }).multilineTextAlignment(.center).minimumScaleFactor(0.8).lineLimit(2)
                    }
                    .padding(.horizontal, QhSpacing.x2).padding(.vertical, QhSpacing.x5)
                } else {
                    HStack(spacing: QhSpacing.x4) {
                        badge
                        Text(title).qhText({ $0.title1 }).frame(maxWidth: .infinity, alignment: .leading).fixedSize(horizontal: false, vertical: true)
                    }
                    .padding(QhSpacing.cardLarge)
                }
            }
            .frame(maxWidth: .infinity)
            .background(selected ? qh.colors.primaryContainer : qh.colors.surface, in: shape)
            .overlay { shape.stroke(selected ? qh.colors.primary : qh.colors.hairline, lineWidth: selected ? 2.5 : 1) }
            .overlay(alignment: .topTrailing) { CheckBadge(visible: selected).padding(QhSpacing.x2) }
            .contentShape(shape)
        }
        .buttonStyle(TileStyle(selected: selected, reduced: reduced))
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(title)
        .accessibilityAddTraits(selected ? [.isButton, .isSelected] : .isButton)
    }
}

// MARK: The first tab: the Quran or Today, as two pictures

private struct ScreenPage: View {
    let model: UpdateWelcomeModel
    let ui: UpdateWelcomeUi
    let copy: UpdateWelcomeCopy
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(\.dynamicTypeSize) private var typeSize

    private var spring: Animation { reduced ? .easeInOut(duration: QhMotion.short) : QhMotion.snappy }

    var body: some View {
        // Without Today on the bar the Quran is the main tab whatever the choice says.
        let todayMain = ui.todayVisible && ui.todayFirst
        PageColumn(title: copy.screenTitle, hint: nil) {
            let quran = ScreenTile(kind: .quran, title: copy.tabQuran, hint: copy.tabQuranHint, selected: !todayMain, enabled: true) { setFirst(false) }
            let today = ScreenTile(kind: .today, title: copy.tabToday, hint: copy.tabTodayHint, selected: todayMain, enabled: ui.todayVisible) { setFirst(true) }
            if typeSize.isAccessibilitySize {
                VStack(spacing: QhSpacing.x3) { quran; today }
            } else {
                HStack(spacing: QhSpacing.x3) { quran; today }
            }
            TabBarPreview(tabs: ui.preview.tabs)
            AdaptiveToggleRow(title: copy.showToday, isOn: Binding(get: { ui.todayVisible }, set: setVisible))
                .padding(.horizontal, QhSpacing.card)
                .background(qh.colors.surface, in: qh.shapes.lgShape)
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

private enum TileKind { case quran, today }

private struct ScreenTile: View {
    let kind: TileKind
    let title: String
    let hint: String
    let selected: Bool
    let enabled: Bool
    let action: () -> Void
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced

    var body: some View {
        let shape = qh.shapes.xlShape
        Button(action: action) {
            VStack(spacing: QhSpacing.x3) {
                TilePicture(kind: kind).frame(width: 120, height: 112)
                Text(title).qhText({ $0.title1 }).multilineTextAlignment(.center).minimumScaleFactor(0.8).lineLimit(2)
            }
            .padding(QhSpacing.x3)
            .frame(maxWidth: .infinity)
            .background(selected ? qh.colors.primaryContainer : qh.colors.surface, in: shape)
            .overlay { shape.stroke(selected ? qh.colors.primary : qh.colors.hairline, lineWidth: selected ? 3 : 1) }
            .overlay(alignment: .topTrailing) { CheckBadge(visible: selected).padding(QhSpacing.x3) }
            .contentShape(shape)
        }
        .buttonStyle(TileStyle(selected: selected, reduced: reduced))
        .disabled(!enabled)
        .opacity(enabled ? 1 : 0.5)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("\(title). \(hint)")
        .accessibilityAddTraits(selected ? [.isButton, .isSelected] : .isButton)
    }
}

/// The little picture of a tab: the list of surahs, or the rings and cards of the day. Drawn in a 120 x 112 box.
private struct TilePicture: View {
    let kind: TileKind
    @Environment(\.qh) private var qh

    var body: some View {
        let c = qh.colors
        Canvas { ctx, size in
            let k = size.width / 120
            func u(_ v: CGFloat) -> CGFloat { v * k }
            func rr(_ x: CGFloat, _ y: CGFloat, _ w: CGFloat, _ h: CGFloat, _ r: CGFloat, _ color: Color, stroke: Bool = false) {
                let path = Path(roundedRect: CGRect(x: u(x), y: u(y), width: u(w), height: u(h)), cornerRadius: u(r), style: .continuous)
                if stroke { ctx.stroke(path, with: .color(color), lineWidth: u(1)) } else { ctx.fill(path, with: .color(color)) }
            }
            func disc(_ cx: CGFloat, _ cy: CGFloat, _ r: CGFloat, _ color: Color) {
                ctx.fill(Path(ellipseIn: CGRect(x: u(cx - r), y: u(cy - r), width: u(2 * r), height: u(2 * r))), with: .color(color))
            }
            rr(10, 4, 100, 108, 16, c.bg)
            rr(10, 4, 100, 108, 16, c.hairline, stroke: true)
            switch kind {
            case .quran:
                for i in 0...3 {
                    let y = 14 + CGFloat(i) * 24
                    rr(18, y, 84, 19, 7, c.surface)
                    rr(18, y, 84, 19, 7, c.hairline, stroke: true)
                    disc(28, y + 9.5, 5.5, c.primaryContainer)
                    rr(38, y + 5.5, 34 - CGFloat(i) * 4, 4, 2, c.ink.opacity(0.6))
                    rr(38, y + 12, 20, 3, 1.5, c.surfaceStrong)
                    rr(80, y + 6, 14, 7, 3, c.inkTertiary.opacity(0.55))
                }
            case .today:
                rr(18, 14, 84, 42, 10, c.surface)
                rr(18, 14, 84, 42, 10, c.hairline, stroke: true)
                let tints = [c.primary, c.gold, c.learned]
                let goals: [Double] = [0.75, 0.5, 1]
                for i in 0...2 {
                    let cx = 34 + CGFloat(i) * 26
                    ctx.stroke(Path(ellipseIn: CGRect(x: u(cx - 9), y: u(26), width: u(18), height: u(18))), with: .color(c.surfaceStrong), lineWidth: u(3.6))
                    var arc = Path()
                    arc.addArc(center: CGPoint(x: u(cx), y: u(35)), radius: u(9), startAngle: .degrees(-90), endAngle: .degrees(-90 + 360 * goals[i]), clockwise: false)
                    ctx.stroke(arc, with: .color(tints[i]), style: StrokeStyle(lineWidth: u(3.6), lineCap: .round))
                }
                for j in 0...1 {
                    let y = 62 + CGFloat(j) * 25
                    rr(18, y, 84, 20, 7, c.surface)
                    rr(18, y, 84, 20, 7, c.hairline, stroke: true)
                    disc(30, y + 10, 6, j == 0 ? c.primaryContainer : c.goldContainer)
                    rr(42, y + 5, 40 - CGFloat(j) * 8, 4, 2, c.ink.opacity(0.6))
                    rr(42, y + 12, 24, 3, 1.5, c.surfaceStrong)
                }
            }
            // A soft fade at the bottom edge: the screen goes on.
            ctx.fill(Path(CGRect(x: u(10), y: u(88), width: u(100), height: u(24))),
                     with: .linearGradient(Gradient(colors: [c.bg.opacity(0), c.bg]), startPoint: CGPoint(x: 0, y: u(90)), endPoint: CGPoint(x: 0, y: u(112))))
        }
        .accessibilityHidden(true)
    }
}

// MARK: Ready: the screen as a small phone, the translation and the statistics

private struct ReadyPage: View {
    let model: UpdateWelcomeModel
    let ui: UpdateWelcomeUi
    let copy: UpdateWelcomeCopy
    @Environment(Copy.self) private var all
    @Environment(\.qh) private var qh
    @Environment(\.dynamicTypeSize) private var typeSize

    var body: some View {
        PageColumn(title: copy.readyTitle, hint: typeSize.isAccessibilitySize ? nil : copy.readyHint) {
            if !typeSize.isAccessibilitySize {
                PhoneFrame(label: copy.previewDescription) {
                    VStack(alignment: .leading, spacing: QhSpacing.x3) {
                        ScreenPreviewPanel(preview: ui.preview, todayVisible: ui.todayVisible,
                                           firstCardTitle: ui.readingStarted ? nil : all.onboarding.startReadFromStart)
                        TabBarPreview(tabs: ui.preview.tabs)
                    }
                }
            }
            if let offer = ui.translation { translationBlock(offer) }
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

/// The preview inside the frame of a phone: rounded bezel, the camera pill, the lower edge fading out.
private struct PhoneFrame<Content: View>: View {
    let label: String
    @ViewBuilder var content: () -> Content
    @Environment(\.qh) private var qh

    var body: some View {
        let bezel: Color = qh.colors.isDark ? qh.colors.inkTertiary.opacity(0.7) : qh.colors.ink.opacity(0.92)
        content()
            .padding(.horizontal, QhSpacing.x3)
            .padding(.top, 30).padding(.bottom, QhSpacing.x3)
            .frame(width: 250, height: 330, alignment: .top)
            .background(qh.colors.bg)
            .clipShape(RoundedRectangle(cornerRadius: 29, style: .continuous))
            .overlay(alignment: .bottom) {
                LinearGradient(colors: [qh.colors.bg.opacity(0), qh.colors.bg], startPoint: .top, endPoint: .bottom)
                    .frame(height: 56).allowsHitTesting(false)
                    .clipShape(RoundedRectangle(cornerRadius: 29, style: .continuous))
            }
            .overlay(alignment: .top) { Capsule().fill(bezel).frame(width: 56, height: 14).padding(.top, 9) }
            .padding(5)
            .background(bezel, in: RoundedRectangle(cornerRadius: 34, style: .continuous))
            .frame(maxWidth: .infinity)
            .accessibilityElement(children: .ignore)
            .accessibilityLabel(label)
    }
}
