import ComposeApp
import SwiftUI
import UIKit

/// Today's lesson (`LessonScreen.kt`), the root of the full-screen cover (`Router.openLesson()`): the system navigation bar (a cross on the
/// left, the block as the title with «Step 1 of 3 · ≈6 min» under it, «⋯» on the right), then the card the person works on (the new
/// passage in three steps, then the repetitions one by one) and the summary, with ONE bottom bar (UX26-D).
///
/// - The cross leaves the lesson; after the first action (a listening, a hint, an answer: `needsExitConfirm`) it asks first with a
///   system alert ("Leave the lesson? Your progress is saved": «Leave» / «Stay»); before that it closes directly.
/// - The title is a menu too (the blocks of the day and the steps of the new passage), but it is not the only way: the step row at the
///   top of the scroll does the same for the steps.
/// - «⋯» lists «Translation», «Listening settings» and «How the lesson works», each with its words.
/// - Every card is written the moment it is graded, so leaving loses nothing; the position inside the card is kept as text in
///   `@SceneStorage` (the process may die) and restored into the view model.
/// - The screen stays awake while a card is being worked on, and the lesson clock runs only while the screen is in the foreground.
struct LessonScreen: View {
    @LazyModel private var model = LessonModel()
    @Environment(Router.self) private var router
    @Environment(Copy.self) private var copy
    @Environment(AppEnvironment.self) private var env
    @Environment(\.qh) private var qh
    @Environment(\.scenePhase) private var scenePhase
    @Environment(\.qhLayout) private var layout
    @SceneStorage("lesson.cardProgress") private var savedProgress = ""
    @State private var pause: PlanPause?
    @State private var showExit = false
    @State private var started = false
    @State private var settingsOpen = false
    @State private var introOpen = false
    @State private var listenPrefs = LessonListenPrefs()

    var body: some View {
        let ui = model.ui.value
        let welcome = model.welcomeBack.value
        let c = copy.lessonCopy
        let working: LessonUiWorking? = {
            if case let .working(w) = onEnum(of: ui), welcome == nil { return w }
            return nil
        }()
        let opened = model.needsExitConfirm.value.boolValue
        let isSummary: Bool = { if case .summary = onEnum(of: ui) { return true } else { return false } }()
        ZStack {
            QhPaperBackground()
            // The listening and reading of a new passage use the whole wide window (ayah | steps and passage); the rest stays a column.
            content(ui: ui, welcome: welcome)
                .qhReadableWidth(layout.isWide && passagePhase(working) ? .infinity : QhAdaptive.reading)
        }
        .qhReadingSurface()
        .navigationBarTitleDisplayMode(.inline)
        .modifier(LessonBarTitle(title: barTitle(ui: ui, welcome: welcome, working: working), subtitle: "",
                                 menu: TitleMenu(model: model, work: working)))
        .toolbar(.hidden, for: .tabBar)
        .toolbar {
            ToolbarItem(placement: .cancellationAction) {
                Button { Track.tap("lesson_back"); back(opened: opened) } label: {
                    Label(c.close, systemImage: "xmark").labelStyle(.iconOnly)
                }
                .accessibilityLabel(c.close)
            }
            ToolbarItem(placement: .primaryAction) {
                if !isSummary {
                Menu {
                    Toggle(isOn: Track.bind(Binding(get: { model.translationOn.value.boolValue }, set: { model.vm.setTranslationOn(on: $0) }), "lesson_binding")) {
                        Label(c.menuTranslation, systemImage: "character.book.closed")
                    }
                    if working?.card is LessonCardNew {
                        Button { Track.tap("lesson_settings_open"); settingsOpen = true } label: { Label(c.listenSettings, systemImage: "slider.horizontal.3") }
                    }
                    Button { Track.tap("lesson_intro_open"); introOpen = true } label: { Label(c.menuHowItWorks, systemImage: "questionmark.circle") }
                } label: {
                    Label(c.menuLabel, systemImage: "ellipsis.circle").labelStyle(.iconOnly)
                }
                .accessibilityLabel(c.menuLabel)
                }
            }
        }
        .sheet(isPresented: $settingsOpen) { ListenSettingsSheet(prefs: listenPrefs) }
        .fullScreenCover(isPresented: $introOpen) { LessonIntroSheet { introOpen = false } }
        .alert(c.exitTitle, isPresented: $showExit) {
            Button(c.leave, role: .destructive) { Track.tap("lesson_leave");
                model.vm.onLeaveConfirmed()
                leave()
            }
            Button(c.stay, role: .cancel) { Track.tap("lesson_stay");}
        } message: {
            Text(copy.lessonListenCopy.exitProgressSaved)
        }
        .task {
            guard !started else { return }
            started = true
            model.bind(toaster: env.toaster, copy: copy)
            model.restore(savedProgress)
            model.vm.onForeground()
            for await next in IosLessonBridge.shared.pauseToday() { pause = next }
        }
        .task { await model.saveProgress { savedProgress = $0 } }
        .onChange(of: copy.language, initial: false) { _, language in model.vm.onLanguage(language: language) }
        .onChange(of: scenePhase) { _, phase in
            if phase == .active {
                IosUi.shared.ticker.refresh()
                model.vm.onForeground()
            } else {
                model.vm.onBackground()
            }
        }
        .onChange(of: working != nil, initial: true) { _, awake in IdleLock.set(awake, owner: model) }
        .onDisappear {
            model.vm.onBackground()
            IdleLock.set(false, owner: model)
        }
        // A finished lesson is the happy moment for the store's review card (`ReviewPrompt` decides whether it is due); the wait lets
        // the summary and its celebration play first.
        .task(id: isSummary) {
            guard isSummary else { return }
            HifzPlusStore.shared.lessonCompleted()
            try? await Task.sleep(for: .seconds(2.5))
            try? await IosLessonBridge.shared.onLessonFinished()
            if case let .summary(done) = onEnum(of: ui), let days = done.summary?.streakDays, days == 7 { ReviewHook.moment(.streak7, after: 0) }
        }
    }

    private func passagePhase(_ work: LessonUiWorking?) -> Bool {
        guard let work, work.card is LessonCardNew else { return false }
        return work.progress.phase == .listen || work.progress.phase == .read
    }

    private func leave() { router.closeLesson() }
    private func back(opened: Bool) { if opened { showExit = true } else { leave() } }

    // MARK: The bar

    /// The block is the title; the summary and the screens without a card use the name of the tab.
    private func barTitle(ui: LessonUi, welcome: WelcomeBackUi?, working: LessonUiWorking?) -> String {
        let c = copy.lessonCopy
        if welcome != nil { return copy.welcomeBack.title }
        if let working { return working.card.block.name(c) }
        if case .summary = onEnum(of: ui) { return c.summaryTitle }
        return c.title
    }

    // MARK: Faces

    @ViewBuilder
    private func content(ui: LessonUi, welcome: WelcomeBackUi?) -> some View {
        let c = copy.lessonCopy
        let emptyAndPaused: Bool = {
            switch onEnum(of: ui) {
            case .noPlan, .nothingToday: return pause != nil
            default: return false
            }
        }()
        if emptyAndPaused, let pause {
            LessonEmpty(title: copy.pause.cardTitle(untilDate: copy.day(Int(pause.untilEpochDay))),
                        message: copy.pause.lessonBody(resumeDate: copy.day(Int(pause.resumeEpochDay))),
                        actionLabel: c.done, action: { Track.tap("lesson_leave_2"); leave() })
        } else if let welcome {
            WelcomeBackView(ui: welcome, onCatchUp: { Track.tap("lesson_catch_up"); model.vm.chooseCatchUp() }, onLighter: { Track.tap("lesson_lighter"); model.vm.chooseLighter() })
                .transition(.opacity)
        } else {
            switch onEnum(of: ui) {
            case .loading:
                LessonLoading()
            case .noPlan:
                LessonEmpty(title: c.noPlanTitle, message: nil, actionLabel: c.noPlanAction,
                            action: { Track.tap("lesson_no_plan_title"); router.replaceTop(with: .plan) })
            case let .nothingToday(state):
                let finished = state.plan.planFinished
                LessonEmpty(title: finished ? c.planDoneTitle : c.nothingTitle, message: finished ? c.planDoneBody : c.nothingBody,
                            actionLabel: c.done, action: { Track.tap("lesson_leave_3"); leave() })
            case let .working(work):
                LessonBody(model: model, work: work, summary: nil)
            case let .summary(summary):
                LessonBody(model: model, work: nil, summary: summary)
            }
        }
    }
}

extension LessonBlock {
    /// «New», «Recent», «Old» in the language of the app.
    func name(_ c: LessonCopy) -> String {
        switch self {
        case .theNew: return c.stepNew
        case .recent: return c.stepRecent
        default: return c.stepOld
        }
    }
}

// MARK: - The title

/// The title of the bar: iOS 26 draws the block with «Step 1 of 3 · ≈6 min» as its subtitle and the system chevron of the title menu; before
/// 26 the same two lines are a `Menu` in the principal place (two lines that scale with Dynamic Type, and the chevron says it opens).
private struct LessonBarTitle<MenuContent: View>: ViewModifier {
    @Environment(\.qh) private var qh
    let title: String
    let subtitle: String
    let menu: MenuContent

    func body(content: Content) -> some View {
        if #available(iOS 26.0, *) {
            content
                .navigationTitle(title)
                .navigationSubtitle(subtitle)
                .toolbarTitleMenu { menu }
        } else {
            content
                .navigationTitle(title)
                .toolbar {
                    ToolbarItem(placement: .principal) {
                        Menu { menu } label: {
                            VStack(spacing: 0) {
                                HStack(spacing: 4) {
                                    Text(title).qhText({ $0.title2 })
                                    Image(systemName: "chevron.down").qhIcon(11, weight: .bold, relativeTo: .footnote)
                                        .foregroundStyle(qh.colors.inkSecondary)
                                }
                                if !subtitle.isEmpty {
                                    Text(subtitle).qhText({ $0.label }, color: { $0.inkSecondary })
                                }
                            }
                        }
                        .accessibilityElement(children: .combine)
                    }
                }
        }
    }
}

/// The shortcut of the title: the blocks of the day (with a check when done), and for the new passage its three steps.
private struct TitleMenu: View {
    @Environment(Copy.self) private var copy
    let model: LessonModel
    let work: LessonUiWorking?

    var body: some View {
        let c = copy.lessonCopy
        if let work {
            Section {
                ForEach(Array(work.steps.enumerated()), id: \.offset) { _, step in
                    Button { Track.tap("lesson_focus_block"); model.vm.focusBlock(block: step.block) } label: {
                        Label("\(step.block.name(c)) · \(c.stepProgress(done: step.done, total: step.total))",
                              systemImage: step.complete ? "checkmark.circle.fill" : (step.block == work.card.block ? "circle.inset.filled" : "circle"))
                    }
                }
            }
            if work.card is LessonCardNew {
                let l = copy.lessonListenCopy
                Section {
                    stepButton(l.stepListen, icon: "headphones", phase: .listen)
                    stepButton(l.stepRead, icon: "book", phase: .read)
                    stepButton(l.stepRecall, icon: "brain.head.profile", phase: .recall)
                    if work.hasWhole { stepButton(l.stepWhole, icon: "rectangle.stack", phase: .whole) }
                }
            }
        }
    }

    @ViewBuilder
    private func stepButton(_ name: String, icon: String, phase: CardPhase) -> some View {
        if let work {
            Button { Track.tap("lesson_go_to"); model.vm.goTo(work: work, phase: phase) } label: { Label(name, systemImage: icon) }
        }
    }
}

/// «How the lesson works»: the one-sheet explanation, opened on request only (the first lesson is its own tutorial).
private struct LessonIntroSheet: View {
    @Environment(Copy.self) private var copy
    let onClose: () -> Void

    var body: some View {
        let f = copy.lessonFeaturesCopy
        FeatureIntroSheet(icon: "graduationcap", title: f.title(id: .lesson), oneLine: f.oneLine(id: .lesson), steps: f.steps(id: .lesson),
                          startLabel: f.gotIt, note: copy.lessonCard.teacherNote, onStart: onClose)
    }
}

// MARK: - Body: the sliding card

private struct LessonBody: View {
    let model: LessonModel
    let work: LessonUiWorking?
    let summary: LessonUiSummary?
    @Environment(\.qhReduceMotion) private var reduced

    private var cardKey: String { work?.card.key ?? "summary" }

    var body: some View {
        VStack(spacing: 0) {
            if let step = currentStep, step.total > 1 {
                LessonSegments(done: Int(step.done), total: Int(step.total))
                    .padding(.horizontal, 20).padding(.top, QhSpacing.x2).padding(.bottom, QhSpacing.x1)
                    .transition(.opacity)
            }
            // Mockup MotionLesson: the card that is done leaves UP (-420, fading, 0.4 s standard curve), the next one rises from below
            // (+380) with the arrival curve (a slight overshoot). Reduced motion: a short cross-fade, no movement.
            ZStack {
                card
                    .id(cardKey)
                    .transition(reduced ? .opacity : .asymmetric(
                        insertion: .modifier(active: SlideFade(y: 380, opacity: 0), identity: SlideFade(y: 0, opacity: 1)),
                        removal: .modifier(active: SlideFade(y: -420, opacity: 0), identity: SlideFade(y: 0, opacity: 1))))
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .clipped()
        }
        .animation(reduced ? QhMotion.fade : QhMotion.arrive(0.6), value: cardKey)
    }

    /// The step of the block the card belongs to: its «done of total» fills the segments at the top.
    private var currentStep: LessonStep? {
        guard let work else { return nil }
        return work.steps.first { $0.block == work.card.block }
    }

    @ViewBuilder private var card: some View {
        if let work {
            switch onEnum(of: work.card) {
            case .new: NewPassageCard(model: model, work: work)
            case let .review(review): ReviewCard(model: model, work: work, card: review)
            }
        } else if let summary {
            LessonSummaryView(model: model, summary: summary)
        }
    }
}

/// Moves the card up or down and fades it (the card change of MotionLesson).
private struct SlideFade: ViewModifier {
    let y: CGFloat
    let opacity: Double
    func body(content: Content) -> some View { content.offset(y: y).opacity(opacity) }
}

/// The segments of the block at the top (mockup `lsSeg`): one per card, the done ones filled; the newest fills from the left with the
/// arrival curve when a card is done. Reduced motion: the fill is a cross-fade. At most 20 segments (a long block fills in steps).
private struct LessonSegments: View {
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    let done: Int
    let total: Int

    var body: some View {
        let count = min(max(total, 1), 20)
        let filled = total <= 20 ? done : Int((Double(done) / Double(total) * Double(count)).rounded(.down))
        HStack(spacing: 6) {
            ForEach(0..<count, id: \.self) { i in
                ZStack(alignment: .leading) {
                    Capsule().fill(qh.colors.surfaceStrong)
                    Capsule().fill(qh.colors.primary)
                        .scaleEffect(x: i < filled ? 1 : 0, anchor: .leading)
                        .opacity(reduced ? (i < filled ? 1 : 0) : 1)
                }
                .frame(height: 5)
                .clipShape(Capsule())
            }
        }
        .animation(reduced ? QhMotion.fade : QhMotion.arrive(0.5), value: filled)
        .accessibilityHidden(true)
    }
}

// MARK: - Loading and empty

private struct LessonLoading: View {
    @Environment(\.qh) private var qh

    var body: some View {
        VStack(spacing: QhSpacing.x4) {
            Skeleton().frame(height: 24)
            Skeleton(shape: qh.shapes.lgShape).frame(height: 160)
            Skeleton().frame(height: 20).padding(.trailing, 120)
            Spacer(minLength: 0)
        }
        .padding(.horizontal, QhSpacing.screen).padding(.vertical, QhSpacing.x4)
    }
}

private struct LessonEmpty: View {
    let title: String
    let message: String?
    let actionLabel: String
    let action: () -> Void

    var body: some View {
        QhEmptyState(title: title, message: message, actionLabel: actionLabel, onAction: action)
            .frame(maxHeight: .infinity)
    }
}
