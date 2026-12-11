import ComposeApp
import SwiftUI
import UIKit

/// The welcome for people who updated (phase 5, A; W2): shown once, over the main tabs, after the launch gate; never to a new install.
/// A swipeable carousel of short looping demos of what is new (one page each; nothing advances by itself), then the goals, the first
/// tab and a ready page. «Оставить как есть» on every page, and closing it (swipe down) means the same. Nothing is written until the
/// last button. The state lives in Kotlin (`UpdateWelcomeViewModel`); the pictures are `DemoPicture`s (see `DemoKit.swift`).
/// The look is the showcase of the Hifz+ tour (`ShowcaseKit.swift`, owner 2026-12-03) in the colours of the person's theme
/// (`ShowcaseStyle`, light or dark): the words on top, each demo playing in the big iPhone under them, the capsule button on a fade.
struct UpdateWelcomeView: View {
    @Environment(\.dismiss) private var dismiss
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @Environment(\.showcase) private var sc
    @Environment(\.qhReduceMotion) private var reduced
    @LazyModel private var model = UpdateWelcomeModel()
    /// The demo page on the screen (the id of the page in the carousel).
    @State private var demoPage: Int? = 0
    /// How far the carousel is scrolled, in pages (0...count-1): the gradient follows it.
    @State private var scrollPos: Double = 0

    /// Three demos only (the tabs, Today, the lesson's listening); a shorter shared list is taken as it is.
    private let demos: [UpdateDemo] = {
        let all = Array(UpdateDemos.shared.all)
        if all.count <= 3 { return all }
        let keep = ["tabs", "today", "listen"]
        return all.filter { keep.contains($0.analyticsName) }
    }()

    private var page: Int { demoPage ?? 0 }

    /// Where the flow is on the line of the gradients: a demo page, then the goals, the tab and the ready page.
    private func position(_ ui: UpdateWelcomeUi) -> Double {
        switch ui.step {
        case .changes: return scrollPos
        case .goals: return Double(demos.count)
        case .screen: return Double(demos.count + 1)
        case .ready: return Double(demos.count + 2)
        }
    }

    var body: some View {
        let ui = model.ui.value
        let c = copy.updateWelcome
        let tint = sc.onSolid
        GeometryReader { geo in
            ZStack {
                ShowcasePageBackground()
                Group {
                    switch ui.step {
                    case .changes:
                        DemoCarousel(demos: demos, copy: c, page: $demoPage, position: $scrollPos, visible: ui.step == .changes,
                                     topInset: geo.safeAreaInsets.top + 60)
                    case .goals: GoalsPage(model: model, ui: ui, copy: c, tint: tint)
                    case .screen: ScreenPage(model: model, ui: ui, copy: c, tint: tint)
                    case .ready: ReadyPage(model: model, ui: ui, copy: c, tint: tint)
                    }
                }
                .id(ui.step)
                .transition(.welcomeMove(forward: model.forward, reduced: reduced))
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                VStack(spacing: 0) {
                    topRow(ui, c)
                    Spacer(minLength: 0)
                }
                VStack(spacing: 0) {
                    Spacer(minLength: 0)
                    footer(ui, c, tint: tint)
                }
            }
        }
        // the pages below set `\.qh` to the glass theme: they keep the style of the person's theme
        .environment(\.showcaseOverride, sc)
        .environment(\.colorScheme, sc.scheme)
        .preferredColorScheme(sc.scheme)
        .qhAnimation(QhMotion.enter(0.38), value: ui.step)
        .onAppear {
            model.vm.shown()
            #if DEBUG
            // QA and screenshots: `-qhUpdateSkip 3` goes straight to the third step (the goals).
            for _ in 0..<UserDefaults.standard.integer(forKey: "qhUpdateSkip") { model.next() }
            #endif
        }
        .onChange(of: ui.step) { _, _ in UIAccessibility.post(notification: .screenChanged, argument: nil) }
        // A swipe down (or any other way out) is "Keep as it is"; after a button it does nothing.
        .onDisappear { model.keepAsIs() }
    }

    // MARK: Moves

    private func goNext(_ ui: UpdateWelcomeUi) {
        if ui.step == .changes && page < demos.count - 1 {
            QhHaptics.shared.perform(.step)
            withQhAnimation(QhMotion.gentle) { demoPage = page + 1 }
        } else if ui.step == .goals {
            // «What to open first?» is gone: the Quran tab is the default, so the goals lead straight to the ready page.
            model.next()
            model.next()
        } else {
            model.next()
        }
    }

    private func goBack(_ ui: UpdateWelcomeUi) {
        if ui.step == .changes && page > 0 {
            withQhAnimation(QhMotion.gentle) { demoPage = page - 1 }
        } else if ui.step == .ready {
            model.back()
            model.back()
        } else {
            model.back()
        }
    }

    // MARK: Chrome

    /// One row of dots for the whole welcome: the demos, then goals, the tab and ready.
    private func topRow(_ ui: UpdateWelcomeUi, _ c: UpdateWelcomeCopy) -> some View {
        // The flow is changes (one dot per demo), goals, ready: «What to open first?» is not on the path, so it has no dot.
        let total = demos.count + Int(ui.stepCount) - 1
        let index = ui.step == .changes ? page : demos.count + Int(ui.stepIndex) - 1
        return HStack(spacing: QhSpacing.x3) {
            ZStack {
                if index > 0 {
                    QhIconButton(icon: "chevron.backward", label: backLabel, filled: false, tint: sc.fg) { Track.tap("update_back_label"); goBack(ui) }
                        .transition(.scale(scale: 0.6).combined(with: .opacity))
                }
            }
            .frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch)
            HStack(spacing: 6) {
                ForEach(0..<total, id: \.self) { i in
                    Capsule()
                        .fill(sc.fg.opacity(i == index ? 1 : (i < index ? 0.55 : 0.3)))
                        .frame(width: i == index ? 20 : 7, height: 7)
                        .qhAnimation(QhMotion.snappy, value: index)
                }
            }
            .frame(maxWidth: .infinity)
            .accessibilityElement(children: .ignore)
            .accessibilityLabel(c.stepOf(step: Int32(index + 1), total: Int32(total)))
            // The same «keep as is» is the text button under «Next»: one exit per page, so the corner stays empty (it balances the back button).
            Color.clear.frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch).accessibilityHidden(true)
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

    /// The capsule on a fade of the page's bottom colour, and «keep as it is» under it as plain text.
    private func footer(_ ui: UpdateWelcomeUi, _ c: UpdateWelcomeCopy, tint: Color) -> some View {
        let last = ui.step == .ready
        return VStack(spacing: QhSpacing.x1) {
            if model.failed {
                Text(copy.onboarding.finishFailed)
                    .font(.custom("Manrope-SemiBold", size: 15, relativeTo: .callout))
                    .foregroundStyle(sc.fg)
                    .multilineTextAlignment(.center)
                    .fixedSize(horizontal: false, vertical: true)
            }
            ShowcaseButton(title: last ? c.done : c.next, enabled: ui.canContinue && !ui.finishing) { Track.tap("update_tap");
                if last {
                    QhHaptics.shared.perform(.success)
                    Task {
                        if await model.finish() { dismiss() }
                    }
                } else {
                    goNext(ui)
                }
            }
            Button(c.keepAsIs) { Track.tap("update_keep_as_is");
                model.keepAsIs()
                dismiss()
            }
            .font(.custom("Manrope-SemiBold", size: 16, relativeTo: .body))
            .foregroundStyle(sc.fg.opacity(0.75))
            .frame(minHeight: 44)
            .disabled(ui.finishing)
        }
        .padding(.horizontal, QhSpacing.x5)
        .qhReadableWidth(QhAdaptive.panel)
        .padding(.top, 44)
        .padding(.bottom, QhSpacing.x3)
        .background(alignment: .bottom) { ShowcaseBottomFade().allowsHitTesting(false) }
    }
}

private extension QhTheme {
    /// For the content on the gradient of a dark page: white words, white 0.14 cards (the steppers, the cards' texts) and a white accent.
    /// On a light page (a light theme): the app's own paper colours, with a clear background.
    static func showcaseGlass(_ base: QhTheme) -> QhTheme {
        if !base.isDark {
            var c = QhColors.resolve(dark: false, palette: base.palette)
            c.bg = .clear
            c.bgGrouped = .clear
            return QhTheme(colors: c, palette: base.palette)
        }
        var c = QhColors.resolve(dark: true, palette: base.palette)
        c.bg = .clear
        c.bgGrouped = .clear
        c.surface = .white.opacity(0.14)
        c.surfaceMuted = .white.opacity(0.2)
        c.surfaceStrong = .white.opacity(0.3)
        c.hairline = .white.opacity(0.2)
        c.ink = .white
        c.inkSecondary = .white.opacity(0.85)
        c.inkTertiary = .white.opacity(0.6)
        c.primary = .white
        c.onPrimary = .black
        c.primaryContainer = .white.opacity(0.24)
        c.onPrimaryContainer = .white
        c.isDark = true
        return QhTheme(colors: c, palette: base.palette)
    }

    /// For what draws the app itself (the demos, the mini screens): the light paper, as on the screen of the big iPhone.
    static func showcaseLight(_ base: QhTheme) -> QhTheme { QhTheme.resolve(dark: false, palette: base.palette) }
}

/// A card on the gradient: the style's glass.
private extension View {
    func glassCard(radius: CGFloat = 18) -> some View { modifier(GlassCard(radius: radius)) }
}

private struct GlassCard: ViewModifier {
    let radius: CGFloat
    @Environment(\.showcase) private var sc
    func body(content: Content) -> some View {
        content.background(sc.glass(0.14), in: RoundedRectangle(cornerRadius: radius, style: .continuous))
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
    @Binding var position: Double
    let visible: Bool
    /// The room the dots take at the top (the safe area and the row): the words start under it.
    let topInset: CGFloat

    @Environment(\.qhReduceMotion) private var reduced

    var body: some View {
        GeometryReader { geo in
            ScrollView(.horizontal) {
                LazyHStack(spacing: 0) {
                    ForEach(Array(demos.enumerated()), id: \.offset) { index, demo in
                        DemoPage(demo: demo, copy: copy, active: visible && (page ?? 0) == index, topInset: topInset, reduced: reduced)
                            .containerRelativeFrame([.horizontal, .vertical])
                            .id(index)
                    }
                }
                .scrollTargetLayout()
            }
            .scrollTargetBehavior(.paging)
            .scrollPosition(id: $page)
            .scrollIndicators(.hidden)
            .onScrollGeometryChange(for: CGFloat.self) { abs($0.contentOffset.x) } action: { _, x in
                let width = max(geo.size.width, 1)
                position = Double(min(max(x / width, 0), CGFloat(max(demos.count - 1, 0))))
            }
        }
        .ignoresSafeArea()
        .onAppear { position = Double(page ?? 0) }
    }
}

private struct DemoPage: View {
    @Environment(\.showcase) private var sc
    let demo: UpdateDemo
    let copy: UpdateWelcomeCopy
    let active: Bool
    let topInset: CGFloat
    let reduced: Bool
    @Environment(\.qh) private var qh
    @Environment(\.dynamicTypeSize) private var typeSize
    @Environment(Copy.self) private var appCopy: Copy?

    var body: some View {
        let words = copy.demo(demo: demo)
        let light = QhTheme.showcaseLight(qh)
        ZStack(alignment: .top) {
            // At accessibility sizes the words take the room of the phone (it is only a picture; the spoken words stay).
            if !typeSize.isAccessibilitySize {
                Group {
                    if let clip = ShowcaseClips.name(demo.analyticsName, language: appCopy?.language) {
                        // The real app, recorded (screen.py); its own 9:41 and island.
                        ShowcasePhoneStage(top: typeSize > .xLarge ? 0.46 : 300.0 / 874, statusBar: false) {
                            ShowcaseScreenVideo(name: clip, playing: active)
                        }
                    } else {
                        ShowcasePhoneStage(top: typeSize > .xLarge ? 0.46 : 300.0 / 874) {
                            DemoPicture(demo: demo, active: active, label: "", anchorBottom: demo != .offline, bare: demo != .offline, scene: Pen.scene(for: demo))
                                .padding(QhSpacing.x3)
                                .frame(maxWidth: .infinity, maxHeight: .infinity)
                                .environment(\.qh, light)
                        }
                    }
                }
                // The phone travels a little faster than the text, and fades towards the edges.
                .visualEffect { content, proxy in
                    let minX = proxy.frame(in: .scrollView(axis: .horizontal)).minX
                    let far = min(1, abs(minX) / max(proxy.size.width, 1))
                    return content
                        .offset(x: reduced ? 0 : minX * 0.16)
                        .opacity(reduced ? 1 : 1 - far * 0.5)
                }
            }
            wordsBlock(words)
                .padding(.horizontal, QhSpacing.x5)
                .qhReadableWidth(QhAdaptive.panel)
                .padding(.top, topInset)
                .visualEffect { content, proxy in
                    let minX = proxy.frame(in: .scrollView(axis: .horizontal)).minX
                    return content.opacity(reduced ? 1 : max(0, 1 - min(1, abs(minX) / max(proxy.size.width, 1)) * 1.4))
                }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
    }

    @ViewBuilder private func wordsBlock(_ words: UpdateDemoCopy) -> some View {
        let block = VStack(spacing: QhSpacing.x2) {
            Text(copy.whatsNew)
                .font(.custom("Manrope-ExtraBold", size: 12, relativeTo: .caption))
                .tracking(1.2)
                .foregroundStyle(sc.fg)
                .padding(.horizontal, 9).padding(.vertical, 4)
                .background(sc.fg.opacity(0.2), in: Capsule())
            ShowcaseWords(title: words.title, line: words.caption)
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("\(copy.whatsNew). \(words.title). \(words.caption). \(words.spoken)")
        .accessibilityAddTraits(.isHeader)
        if typeSize.isAccessibilitySize {
            ScrollView { block.padding(.bottom, 200) }.scrollIndicators(.hidden)
        } else {
            block
        }
    }
}

// MARK: - A page after the demos

/// The title, one line, then the cards to choose from, on the gradient. Scrolls at large text; the room under it is for the button.
private struct PageColumn<Content: View>: View {
    let title: String
    let hint: String?
    @ViewBuilder var content: () -> Content
    @Environment(\.qh) private var qh

    var body: some View {
        ScrollView {
            VStack(spacing: QhSpacing.x5) {
                ShowcaseWords(title: title, line: hint)
                    .padding(.horizontal, QhSpacing.x2)
                VStack(spacing: QhSpacing.x3) { content() }
                    .environment(\.qh, QhTheme.showcaseGlass(qh))
            }
            .padding(.horizontal, QhSpacing.x5)
            .padding(.top, 60).padding(.bottom, 210)
            .frame(maxWidth: .infinity)
        }
        .qhListColumn()
        .scrollIndicators(.hidden)
    }
}

/// A switch with its title, white on a glass card (the switch is the app's gold: a white one would vanish).
private struct GlassToggleRow: View {
    @Environment(\.showcase) private var sc
    let title: String
    @Binding var isOn: Bool
    @Environment(\.dynamicTypeSize) private var typeSize

    var body: some View {
        let label = Text(title).font(.custom("Manrope-SemiBold", size: 16, relativeTo: .body)).foregroundStyle(sc.fg)
            .fixedSize(horizontal: false, vertical: true)
        if typeSize.isAccessibilitySize {
            VStack(alignment: .leading, spacing: QhSpacing.x2) {
                label
                Toggle(title, isOn: $isOn).labelsHidden().tint(sc.dark ? Color(argb: 0xFFDDB76A) : sc.solid)
            }
            .frame(maxWidth: .infinity, minHeight: QhSpacing.minTouch, alignment: .leading)
            .padding(.vertical, QhSpacing.x2)
            .accessibilityElement(children: .combine)
        } else {
            Toggle(isOn: $isOn) { label }
                .tint(sc.dark ? Color(argb: 0xFFDDB76A) : sc.solid)
                .frame(minHeight: QhSpacing.minTouch)
        }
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

/// The round check that pops into the corner of a chosen tile: the page colour with a white tick on the white card.
private struct CheckBadge: View {
    @Environment(\.showcase) private var sc
    let visible: Bool
    let tint: Color
    @Environment(\.qhReduceMotion) private var reduced

    var body: some View {
        ZStack {
            if visible {
                Image(systemName: "checkmark")
                    .font(.system(size: 12, weight: .bold))
                    .foregroundStyle(sc.solid)
                    .frame(width: 24, height: 24)
                    .background(tint, in: Circle())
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
    @Environment(\.showcase) private var sc
    let model: UpdateWelcomeModel
    let ui: UpdateWelcomeUi
    let copy: UpdateWelcomeCopy
    let tint: Color
    @Environment(Copy.self) private var all
    @Environment(\.dynamicTypeSize) private var typeSize

    private static let order: [Goal] = [.read, .meaning, .memorize]
    /// The width the tile row is offered (0 until measured).
    @State private var rowWidth: CGFloat = 0

    /// Whether every title wraps in at most two lines and keeps each word whole inside a tile of a three-in-a-row layout. An estimate in
    /// the system font with a margin: the tile's inner width is a third of the row minus two gaps and the side padding.
    private static func fitsInRow(_ titles: [String], rowWidth: CGFloat) -> Bool {
        let inner = (rowWidth - 2 * QhSpacing.x3) / 3 - 2 * QhSpacing.x3
        let font = UIFontMetrics(forTextStyle: .body).scaledFont(for: .systemFont(ofSize: 17, weight: .semibold))
        for title in titles {
            let longest = title.split(separator: " ").map { (String($0) as NSString).size(withAttributes: [.font: font]).width }.max() ?? 0
            if longest * 1.02 > inner { return false }
            let box = (title as NSString).boundingRect(with: CGSize(width: inner / 1.02, height: .greatestFiniteMagnitude),
                                                       options: .usesLineFragmentOrigin, attributes: [.font: font], context: nil)
            if box.height > font.lineHeight * 2.5 { return false }
        }
        return true
    }

    var body: some View {
        let c = all.onboarding
        PageColumn(title: copy.goalsTitle, hint: copy.goalsHint) {
            // Three tiles side by side only up to the default text size: a word such as "Understand" must have room inside its tile.
            // ...and only while every title fits in two lines with no word broken (tg, uz and tr words are long): else a column of rows.
            let titles = Self.order.map { title($0, c) }
            let stacked = typeSize <= .large && (rowWidth == 0 || Self.fitsInRow(titles, rowWidth: rowWidth))
            let tiles = ForEach(Self.order, id: \.self) { goal in
                GoalTile(icon: icon(goal), title: title(goal, c), selected: ui.goals.contains(goal), stacked: stacked, tint: tint) {
                    Track.tap("update_goal")
                    QhHaptics.shared.perform(.segment)
                    model.vm.toggleGoal(goal: goal)
                }
            }
            Group {
                if stacked {
                    // One height for the three tiles: the row is as tall as its tallest tile and each tile fills it.
                    HStack(alignment: .top, spacing: QhSpacing.x3) { tiles }.fixedSize(horizontal: false, vertical: true)
                } else {
                    VStack(spacing: QhSpacing.x3) { tiles }
                }
            }
            .onGeometryChange(for: CGFloat.self) { $0.size.width } action: { rowWidth = $0 }
            // The measure of a goal only while that goal is on: compact rows under the tiles.
            ForEach(Self.order.filter { ui.goals.contains($0) }, id: \.self) { goal in
                MeasureStepperRow(goal: goal, value: value(goal), label: label(goal, c)) { up in
                    QhHaptics.shared.perform(.step)
                    step(goal, up: up)
                }
                .padding(.horizontal, QhSpacing.card)
                .glassCard()
                .transition(.opacity.combined(with: .scale(scale: 0.96)))
            }
            if ui.goals.isEmpty {
                Text(c.goalsNeedOne)
                    .font(.custom("Manrope-Medium", size: 14, relativeTo: .callout)).foregroundStyle(sc.fg.opacity(0.85))
                    .multilineTextAlignment(.center)
            }
            // Memorize off with a plan in place: the cards go, the plan stays.
            if ui.showKeepPlanNote {
                Text(copy.keepPlanNote)
                    .font(.custom("Manrope-Medium", size: 14, relativeTo: .callout)).foregroundStyle(sc.fg.opacity(0.85))
                    .multilineTextAlignment(.center)
                    .fixedSize(horizontal: false, vertical: true)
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
    @Environment(\.showcase) private var sc
    let icon: String
    let title: String
    let selected: Bool
    /// An icon over the title (three in a row); false is a full-width row (large text).
    let stacked: Bool
    let tint: Color
    let action: () -> Void
    @Environment(\.qhReduceMotion) private var reduced

    var body: some View {
        let shape = RoundedRectangle(cornerRadius: 20, style: .continuous)
        let ink: Color = selected ? tint : sc.fg
        let badge = Image(systemName: icon)
            .font(.system(size: 26, weight: .semibold))
            .imageScale(.medium)
            .foregroundStyle(selected ? sc.solid : ink)
            .frame(width: 56, height: 56)
            .background(selected ? tint : sc.glass(0.2), in: Circle())
            .accessibilityHidden(true)
        Button(action: action) {
            Group {
                if stacked {
                    VStack(spacing: QhSpacing.x3) {
                        badge
                        // Room on both sides (the word never touches the edge of the tile) and two lines if it ever needs them; no shrinking.
                        Text(title).font(.custom("Manrope-Bold", size: 16, relativeTo: .body)).foregroundStyle(ink)
                            .multilineTextAlignment(.center).lineLimit(2)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                    .padding(.horizontal, QhSpacing.x3).padding(.vertical, QhSpacing.x5)
                } else {
                    HStack(spacing: QhSpacing.x4) {
                        badge
                        Text(title).font(.custom("Manrope-ExtraBold", size: 20, relativeTo: .title2)).foregroundStyle(ink)
                            .frame(maxWidth: .infinity, alignment: .leading).fixedSize(horizontal: false, vertical: true)
                    }
                    .padding(QhSpacing.cardLarge)
                }
            }
            .frame(maxWidth: .infinity, minHeight: 44, maxHeight: stacked ? .infinity : nil, alignment: stacked ? .top : .center)
            .background(selected ? sc.solid : sc.glass(0.14), in: shape)
            .overlay(alignment: .topTrailing) { CheckBadge(visible: selected, tint: tint).padding(QhSpacing.x2) }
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
    let tint: Color
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(\.dynamicTypeSize) private var typeSize

    private var spring: Animation { reduced ? .easeInOut(duration: QhMotion.short) : QhMotion.snappy }

    var body: some View {
        // Without Today on the bar the Quran is the main tab whatever the choice says.
        let todayMain = ui.todayVisible && ui.todayFirst
        PageColumn(title: copy.screenTitle, hint: nil) {
            let quran = ScreenTile(kind: .quran, title: copy.tabQuran, hint: copy.tabQuranHint, selected: !todayMain, enabled: true, tint: tint) { setFirst(false) }
            let today = ScreenTile(kind: .today, title: copy.tabToday, hint: copy.tabTodayHint, selected: todayMain, enabled: ui.todayVisible, tint: tint) { setFirst(true) }
            if typeSize.isAccessibilitySize {
                VStack(spacing: QhSpacing.x3) { quran; today }
            } else {
                HStack(spacing: QhSpacing.x3) { quran; today }
            }
            // A picture of the bar, as the app draws it: on a white card, in the light paper.
            TabBarPreview(tabs: ui.preview.tabs)
                .environment(\.qh, QhTheme.showcaseLight(qh))
                .padding(QhSpacing.x2)
                .background(Color.white, in: RoundedRectangle(cornerRadius: 18, style: .continuous))
            GlassToggleRow(title: copy.showToday, isOn: Track.bind(Binding(get: { ui.todayVisible }, set: setVisible), "update_show_today"))
                .padding(.horizontal, QhSpacing.card)
                .glassCard()
        }
        .qhAnimation(spring, value: ui.todayVisible)
        .qhAnimation(spring, value: ui.todayFirst)
    }

    private func setFirst(_ today: Bool) {
        Track.tap("update_first_tab")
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
    @Environment(\.showcase) private var sc
    let kind: TileKind
    let title: String
    let hint: String
    let selected: Bool
    let enabled: Bool
    let tint: Color
    let action: () -> Void
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced

    var body: some View {
        let shape = RoundedRectangle(cornerRadius: 20, style: .continuous)
        Button(action: action) {
            VStack(spacing: QhSpacing.x3) {
                // The picture melts into the card at its foot: a mask, as the card is glass or white.
                TilePicture(kind: kind, floor: .clear)
                    .environment(\.qh, QhTheme.showcaseLight(qh))
                    .frame(width: 120, height: 112)
                    .mask(LinearGradient(stops: [.init(color: .black, location: 0.55), .init(color: .clear, location: 1)], startPoint: .top, endPoint: .bottom))
                Text(title).font(.custom("Manrope-ExtraBold", size: 20, relativeTo: .title2)).foregroundStyle(selected ? tint : sc.fg)
                    .multilineTextAlignment(.center).minimumScaleFactor(0.8).lineLimit(2)
            }
            .padding(QhSpacing.x3)
            .frame(maxWidth: .infinity, minHeight: 44)
            .background(selected ? sc.solid : sc.glass(0.14), in: shape)
            .overlay(alignment: .topTrailing) { CheckBadge(visible: selected, tint: tint).padding(QhSpacing.x3) }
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

/// The little picture of a tab: the top of the list of surahs, or of the rings and cards of the day. Drawn in a 120 x 112 box; the screen goes
/// on below the box, so it is cut by the bottom edge and melts into the colour of the tile (`floor`) instead of ending hard.
private struct TilePicture: View {
    let kind: TileKind
    let floor: Color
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
            // The screen, taller than the box.
            rr(10, 4, 100, 150, 16, c.bg)
            rr(10, 4, 100, 150, 16, c.hairline, stroke: true)
            switch kind {
            case .quran:
                for i in 0...4 {
                    let y = 14 + CGFloat(i) * 24
                    rr(18, y, 84, 19, 7, c.surface)
                    rr(18, y, 84, 19, 7, c.hairline, stroke: true)
                    disc(28, y + 9.5, 5.5, c.primaryContainer)
                    rr(38, y + 5.5, 34 - CGFloat(i % 4) * 4, 4, 2, c.ink.opacity(0.6))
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
                for j in 0...2 {
                    let y = 62 + CGFloat(j) * 25
                    rr(18, y, 84, 20, 7, c.surface)
                    rr(18, y, 84, 20, 7, c.hairline, stroke: true)
                    disc(30, y + 10, 6, j == 1 ? c.goldContainer : c.primaryContainer)
                    rr(42, y + 5, 40 - CGFloat(j) * 8, 4, 2, c.ink.opacity(0.6))
                    rr(42, y + 12, 24, 3, 1.5, c.surfaceStrong)
                }
            }
            // The soft fade over the last third of the box: the screen goes on below it.
            ctx.fill(Path(CGRect(x: 0, y: u(66), width: size.width, height: size.height - u(66))),
                     with: .linearGradient(Gradient(colors: [floor.opacity(0), floor]), startPoint: CGPoint(x: 0, y: u(66)), endPoint: CGPoint(x: 0, y: u(112))))
        }
        .clipped()
        .accessibilityHidden(true)
    }
}

// MARK: Ready: the screen as a small phone, the translation and the statistics

private struct ReadyPage: View {
    @Environment(\.showcase) private var sc
    let model: UpdateWelcomeModel
    let ui: UpdateWelcomeUi
    let copy: UpdateWelcomeCopy
    let tint: Color
    @Environment(Copy.self) private var all
    @Environment(\.qh) private var qh
    @Environment(\.dynamicTypeSize) private var typeSize

    var body: some View {
        PageColumn(title: copy.readyTitle, hint: typeSize.isAccessibilitySize ? nil : copy.readyHint) {
            if !typeSize.isAccessibilitySize {
                PhoneFrame(label: copy.previewDescription, bar: { MiniTabBar(order: Array(ui.preview.tabs.order())) }) {
                    // The screen the person will see first: the Quran list when the Quran is first, Today only when Today is.
                    if ui.preview.tabs.launchTab() == .today {
                        MiniToday(ui: ui)
                    } else {
                        MiniQuran(readingStarted: ui.readingStarted)
                    }
                }
                .environment(\.qh, QhTheme.showcaseLight(qh))
            }
            if let offer = ui.translation { translationBlock(offer) }
        }
    }

    /// One short line about the translation and, where the platform allows the previous edition, a switch to keep it.
    @ViewBuilder private func translationBlock(_ offer: TranslationUpgradeOffer) -> some View {
        VStack(alignment: .leading, spacing: 0) {
            Text(copy.translationNow(name: offer.newEditionName))
                .font(.custom("Manrope-Medium", size: 15, relativeTo: .body)).foregroundStyle(sc.fg)
                .fixedSize(horizontal: false, vertical: true)
                .padding(.vertical, QhSpacing.x3)
            if offer.canKeepPrevious, let previous = offer.previousEditionName {
                GlassToggleRow(title: copy.keepPrevious(name: previous),
                               isOn: Track.bind(Binding(get: { ui.keepPreviousTranslation },
                                                set: { QhHaptics.shared.perform(.tick); model.vm.keepPreviousTranslation(keep: $0) }), "update_binding"))
            }
        }
        .padding(.horizontal, QhSpacing.card)
        .frame(maxWidth: .infinity, alignment: .leading)
        .glassCard()
        .accessibilityElement(children: .contain)
    }
}

/// A card of a mini screen: an icon and its name, which takes two lines instead of being cut.
private struct MiniRow: View {
    let icon: String
    let title: String
    var highlighted = false
    @Environment(\.qh) private var qh

    var body: some View {
        HStack(spacing: QhSpacing.x2) {
            Image(systemName: icon).qhIcon(15, weight: .semibold, relativeTo: .callout).foregroundStyle(qh.colors.primary).frame(width: 20)
            Text(title).qhText({ $0.callout }).lineLimit(2).fixedSize(horizontal: false, vertical: true).frame(maxWidth: .infinity, alignment: .leading)
        }
        .padding(.horizontal, QhSpacing.x3).padding(.vertical, QhSpacing.x2)
        .background(highlighted ? qh.colors.primaryContainer : qh.colors.surface, in: qh.shapes.mdShape)
        .overlay { qh.shapes.mdShape.stroke(highlighted ? qh.colors.primary : qh.colors.hairline, lineWidth: 1) }
    }
}

/// The mini Today: the rings of the goals and the names of the first cards.
private struct MiniToday: View {
    let ui: UpdateWelcomeUi
    @Environment(Copy.self) private var copy

    var body: some View {
        VStack(alignment: .leading, spacing: QhSpacing.x2) {
            GoalStripView(strip: GoalStripUi(rings: ui.preview.rings, allDone: false, welcomeBack: false),
                          allDoneCelebrated: true, onCelebrated: { Track.tap("update_celebrated");}, onTap: { Track.tap("update_tap_2");})
                .allowsHitTesting(false)
                .accessibilityRemoveTraits(.isButton)
            ForEach(Array(ui.preview.cards), id: \.self) { card in
                MiniRow(icon: TodayCardStyle.icon(card),
                        title: (card.key == "continue" && !ui.readingStarted ? copy.onboarding.startReadFromStart : nil) ?? copy.today.cardTitle(card: card))
            }
        }
    }
}

/// The mini Quran tab: its name, the line that continues (or starts) the reading and the first surahs.
private struct MiniQuran: View {
    let readingStarted: Bool
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh

    var body: some View {
        let face = ReadingPrefs.shared.face
        VStack(alignment: .leading, spacing: QhSpacing.x2) {
            Text(copy.tabs.tabQuran).qhText({ $0.headline })
            // The two real action cards of the Quran tab, as the person will see them.
            ScrollEntryButtons(item: nil, onRead: { Track.tap("update_read");}, onScroll: { Track.tap("update_scroll");})
                .allowsHitTesting(false)
                .accessibilityHidden(true)
            ForEach(0..<4, id: \.self) { i in
                HStack(spacing: QhSpacing.x3) {
                    Text("\(i + 1)").qhText({ $0.overline }, color: { $0.primary })
                        .frame(width: 24, height: 24).background(qh.colors.primaryContainer, in: Circle())
                    Capsule().fill(qh.colors.surfaceStrong).frame(height: 5)
                    Text(QuranGlyphs.prepare(surahNames[i], face: face)).font(.custom(face.postScriptName, fixedSize: 16)).foregroundStyle(qh.colors.ink)
                }
                .padding(.horizontal, QhSpacing.x3).padding(.vertical, QhSpacing.x2)
                .background(qh.colors.surface, in: qh.shapes.mdShape)
                .overlay { qh.shapes.mdShape.stroke(qh.colors.hairline, lineWidth: 1) }
            }
        }
    }
}

/// The bar of the phone as it will be: the real icons, the first tab lit.
private struct MiniTabBar: View {
    let order: [TabId]
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh

    var body: some View {
        HStack(spacing: 0) {
            ForEach(Array(order.enumerated()), id: \.offset) { index, tab in
                let on = index == 0
                VStack(spacing: 2) {
                    Image(systemName: icon(tab)).qhIcon(16, weight: .semibold, relativeTo: .body)
                        .foregroundStyle(on ? qh.colors.primary : qh.colors.inkTertiary)
                        .frame(width: 44, height: 22)
                        .background(on ? qh.colors.primaryContainer : Color.clear, in: Capsule())
                    Text(name(tab)).qhText({ $0.overline }, color: { _ in on ? qh.colors.primary : qh.colors.inkSecondary }).tracking(0).lineLimit(2).minimumScaleFactor(0.8).multilineTextAlignment(.center)
                }
                .frame(maxWidth: .infinity)
            }
        }
        // A picture of the bar: its text does not grow with Dynamic Type.
        .dynamicTypeSize(...DynamicTypeSize.large)
        .padding(.vertical, QhSpacing.x1).padding(.horizontal, QhSpacing.x2)
        .background(qh.colors.surface)
        .overlay(alignment: .top) { Rectangle().fill(qh.colors.hairline).frame(height: 0.5) }
    }

    private func icon(_ tab: TabId) -> String {
        switch tab {
        case .today: return "calendar"
        case .quran: return "book"
        case .settings: return "gearshape"
        }
    }

    private func name(_ tab: TabId) -> String {
        switch tab {
        case .today: return copy.tabs.tabToday
        case .quran: return copy.tabs.tabQuran
        case .settings: return copy.tabs.tabSettings
        }
    }
}

/// A phone: rounded bezel, the camera pill, the screen with its bar at the foot and the lower part of the content fading out.
private struct PhoneFrame<Bar: View, Content: View>: View {
    let label: String
    @ViewBuilder var bar: () -> Bar
    @ViewBuilder var content: () -> Content
    @Environment(\.qh) private var qh

    var body: some View {
        let bezel: Color = qh.colors.isDark ? qh.colors.inkTertiary.opacity(0.7) : qh.colors.ink.opacity(0.92)
        let screen = RoundedRectangle(cornerRadius: 29, style: .continuous)
        ZStack(alignment: .bottom) {
            VStack(spacing: 0) {
                content()
                    .padding(.horizontal, QhSpacing.x3).padding(.top, 30)
                    .frame(maxWidth: .infinity, alignment: .topLeading)
                Spacer(minLength: 0)
            }
            .frame(maxHeight: .infinity, alignment: .top)
            // The content goes on under the bar: it melts away above it.
            LinearGradient(colors: [qh.colors.bg.opacity(0), qh.colors.bg], startPoint: .top, endPoint: .bottom)
                .frame(height: 64).padding(.bottom, 44).allowsHitTesting(false)
            bar()
        }
        .frame(width: 250, height: 340)
        .background(qh.colors.bg)
        .clipShape(screen)
        .overlay(alignment: .top) { Capsule().fill(bezel).frame(width: 56, height: 14).padding(.top, 9) }
        .padding(5)
        .background(bezel, in: RoundedRectangle(cornerRadius: 34, style: .continuous))
        .frame(maxWidth: .infinity)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(label)
    }
}
