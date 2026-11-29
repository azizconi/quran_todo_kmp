import ComposeApp
import SwiftUI

/// Holds the model of a screen so it is made once, on the first `body`, and not on every init of the (value type) view.
final class LazyModelBox<Model> {
    var value: Model?
}

// MARK: - Frames of the rows (reading line, collapse, pinned row)

struct RowFrame: Equatable {
    let index: Int   // 0 header, 1...n ayahs, n + 1 the end card
    let minY: CGFloat
    let height: CGFloat
}

struct RowFramesKey: PreferenceKey {
    static var defaultValue: [RowFrame] = []
    static func reduce(value: inout [RowFrame], nextValue: () -> [RowFrame]) { value.append(contentsOf: nextValue()) }
}

extension View {
    func trackRow(_ index: Int, space: String) -> some View {
        background(GeometryReader { g in
            let f = g.frame(in: .named(space))
            Color.clear.preference(key: RowFramesKey.self, value: [RowFrame(index: index, minY: f.minY, height: f.height)])
        })
    }
}

/// `ayahOnReadingLine` of Kotlin (ReadingLine.kt) without the allocation of Kotlin objects on every scroll frame: the ayah crossing a
/// line a fifth of the way down the visible area; at the end of the list the last ayah on screen. -2 not measured, -1 header, else index.
func ayahOnReadingLine(_ frames: [RowFrame], top: CGFloat, visibleHeight: CGFloat, atEnd: Bool, total: Int) -> Int {
    let items = frames.sorted { $0.index < $1.index }
    guard !items.isEmpty, visibleHeight > 0 else { return ReaderViewModel.companion.NotMeasured.int }
    let item: RowFrame
    if atEnd {
        item = items.last { $0.index >= 1 && $0.index <= total && $0.minY - top < visibleHeight } ?? items[items.count - 1]
    } else {
        let line = visibleHeight / 5
        item = items.first { ($0.minY - top) + $0.height > line } ?? items[items.count - 1]
    }
    if item.index == 0 { return ReaderViewModel.companion.HeaderOnTop.int }
    return item.index <= total ? item.index - 1 : total - 1
}

// MARK: - Screen

/// The text reader (S5.1): the surah as a list (header with the cartouche, Bismillah, ayahs, the next surah), the native bar that takes
/// over when the header scrolls away, and the player dock. Audio belongs to the shared `PlaybackController`, so leaving the screen
/// never interrupts it.
struct ReaderScreen: View {
    let route: Route
    @State private var box = LazyModelBox<ReaderModel>()
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @Environment(\.scenePhase) private var scenePhase

    private var model: ReaderModel {
        if let made = box.value { return made }
        let made = ReaderModel(route: route)
        box.value = made
        return made
    }

    var body: some View {
        let model = model
        Group {
            if model.surah == nil {
                ReaderLoading(model: model)
            } else {
                ReaderContent(model: model)
            }
        }
        .qhReadingSurface()
        .background(qh.colors.readerBg.ignoresSafeArea())
        .toolbar(.hidden, for: .tabBar)
        .ownsMiniPlayer()
        .toolbarBackground(qh.colors.readerBg, for: .navigationBar)
        .toolbarColorScheme(qh.isDark ? .dark : .light, for: .navigationBar)
        .navigationBarTitleDisplayMode(.inline)
        .task(id: copy.language.name) { model.vm.onLanguage(language: copy.language) }
        .onChange(of: scenePhase) { _, phase in
            if phase == .active { model.vm.reloadPrefs(); model.vm.ensureTranslations() }
        }
        .onDisappear { model.vm.flushReadingPosition() }
    }
}

private struct ReaderLoading: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    let model: ReaderModel

    var body: some View {
        let r = copy.reader
        Group {
            if model.loadFailed.value.boolValue {
                // A symbol, never a drawing, in reading (decision 5).
                QhStateView(screen: .general, kind: .error, onAction: { model.vm.retryLoading() })
                    .padding(.top, QhSpacing.x12)
            } else {
                // Nothing for the first 300 ms, then the lines of ayahs, and the line "Loading…" after 5 s (decision 7).
                QhLoadingGate(loading: true, skeleton: { AyahSkeleton(lines: 5, label: copy.state.loadingSlow) }) { EmptyView() }
                    .padding(.horizontal, QhSpacing.screen).padding(.vertical, QhSpacing.x6)
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
        .navigationTitle("")
    }
}

// MARK: - Content

/// The room under the glass buttons (the text starts below them and scrolls up under their gradient), the buttons themselves, and the
/// swipe back of the navigation stack that the hidden native bar would turn off.
private struct GlassBarRoom: ViewModifier {
    let show: Bool
    let bar: AnyView

    func body(content: Content) -> some View {
        content
            .safeAreaInset(edge: .top, spacing: 0) { if show { Color.clear.frame(height: ReaderGlassBar<EmptyView>.rowHeight) } }
            .overlay(alignment: .top) { if show { bar } }
            .background(SwipeBackGuard(enabled: true))
    }
}

private struct ReaderContent: View {
    let model: ReaderModel

    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(Copy.self) private var copy
    @Environment(Router.self) private var router
    @Environment(AppEnvironment.self) private var env
    @Environment(\.scenePhase) private var scenePhase
    @Environment(\.accessibilityVoiceOverEnabled) private var voiceOver

    @State private var sheet: ReaderSheet?
    @State private var following = true
    @State private var flash: Int?
    @State private var celebration = 0
    @State private var reading = ReaderViewModel.companion.NotMeasured.int
    @State private var collapsed: CGFloat = 0
    @State private var frames: [RowFrame] = []
    @State private var viewport = CGSize.zero
    @State private var insets = EdgeInsets()
    @State private var enter: CGFloat = 0
    @State private var meaning: (ayah: Int, word: Int)?
    @State private var sheetAfter: ReaderSheet?
    @State private var recall: ReaderRecall?
    @State private var scrollTarget: Int?
    @State private var gradeReady = false
    @State private var readAlong = ReadAlong()
    /// The bar goes away while the person reads downwards and comes back going up (`HeaderAutoHide`).
    @State private var headerHidden = false
    @State private var scrollDy: CGFloat = 0
    @State private var scrollPhase = ScrollPhase.idle
    @State private var scrubbing = false
    /// The chip «Назад к стр. N» after a jump of the scrubber or «Перейти» (it leaves by itself after 8 s).
    @State private var jumpBack: JumpBack?

    private let space = "reader-scroll"
    private let total: Int
    private let initialIndex: Int

    init(model: ReaderModel) {
        self.model = model
        total = model.ayahs.count
        initialIndex = Int(model.vm.initialAyahIndex)
        _flash = State(initialValue: model.vm.initialFlashIndex.map { Int(truncating: $0) })
    }

    // MARK: Body

    var body: some View {
        effects(listAndSheets)
    }

    private var listAndSheets: some View {
        let prefs = ReadingPrefs.shared
        let player = model.player.value
        let playingHere = player.active && (player.isPlaying || player.isPreparing)
        return ScrollViewReader { proxy in
            ScrollView {
                LazyVStack(spacing: 0) {
                    ReaderHeaderView(model: model, celebration: celebration, enter: enter,
                                     onStatus: { sheet = .surah(status: true) },
                                     offerVisible: offerVisible, onOffer: answerOffer)
                        .id(-1).trackRow(0, space: space)
                    ForEach(0..<total, id: \.self) { index in
                        row(index).id(index).trackRow(index + 1, space: space)
                    }
                    NextSurahCardView(next: model.nextSurah(copy: copy),
                                      onOpen: { router.openReader(model.number + 1, origin: "next") },
                                      onStartOver: { router.openReader(1, origin: "next") })
                        .opacity(enter).trackRow(total + 1, space: space).padding(.bottom, QhSpacing.x4)
                }
            }
            .coordinateSpace(name: space)
            .scrollDismissesKeyboard(.interactively)
            .background(GeometryReader { g in Color.clear.onAppear { updateGeometry(g) }.onChange(of: g.size) { _, _ in updateGeometry(g) } })
            .onPreferenceChange(RowFramesKey.self) { handle($0) }
            .simultaneousGesture(DragGesture(minimumDistance: 10).onChanged { _ in if following { following = false } })
            .onScrollPhaseChange { _, phase in scrollPhase = phase }
            .onScrollGeometryChange(for: CGFloat.self) { $0.contentOffset.y + $0.contentInsets.top } action: { old, new in
                onScrolled(from: old, to: new)
            }
            .softBottomEdge()
            .modifier(GlassBarRoom(show: recall?.active != true, bar: AnyView(glassBar)))
            .overlay(alignment: .bottom) { floaters(proxy: proxy, player: player, playingHere: playingHere) }
            .overlay(alignment: .trailing) { scrubber(proxy: proxy) }
            .safeAreaInset(edge: .bottom, spacing: 0) {
                if readAlong.state != .idle {
                    ListeningPanel(readAlong: readAlong, onNextSurah: model.number < 114 ? { nextSurahReadAlong() } : nil)
                } else if recall == nil {
                    ListenDock(surah: model.number, currentAyah: Int(truncating: model.currentAyah.value))
                }
            }
            .onAppear { start(proxy) }
            .onChange(of: followTarget(playingHere)) { _, target in
                guard let target else { return }
                bring(target, proxy: proxy, anchor: 0.3)
            }
            .onChange(of: player.index) { _, now in
                if !player.active, player.selected { bringIfHidden(Int(now), proxy: proxy) }
            }
            .onChange(of: playingHere) { _, now in if now { following = true } }
            .onChange(of: recall?.currentIndex) { old, now in
                guard let now else { return }
                DispatchQueue.main.asyncAfter(deadline: .now() + (reduced ? 0 : 0.16)) { bring(now, proxy: proxy, anchor: 0.3) }
                DispatchQueue.main.asyncAfter(deadline: .now() + (reduced ? 0 : 0.55)) { revealRow(now, proxy: proxy, force: true) }
            }
            .onChange(of: readAlong.state) { _, state in
                if state == .listening { following = true; bring(max(readAlong.ayah - 1, 0), proxy: proxy, anchor: 0.3) }
            }
            .onChange(of: scrollTarget) { _, target in
                guard let target else { return }
                scrollTarget = nil
                bring(target, proxy: proxy, anchor: 0.3)
            }
            .onChange(of: reading) { _, index in model.vm.onVisibleAyah(index: Int32(index)) }
            .onChange(of: prefs.wordMeanings) { _, on in if !on { meaning = nil } }
            .onChange(of: prefs.style) { _, _ in model.rebuildDisplays() }
        }
        .toolbar { toolbar }
        // The native bar is only for the check mode; the reader draws its own glass buttons (`glassBar`).
        .toolbarVisibility(recall?.active == true && !headerHidden ? .visible : .hidden, for: .navigationBar)
        .navigationTitle("")
        .sheet(item: $sheet, onDismiss: presentQueuedSheet) { sheetContent($0) }
        .navigationBarBackButtonHidden(recall?.active == true)
        .toolbarBackground(recall?.active == true ? qh.colors.goldContainer : qh.colors.readerBg, for: .navigationBar)
        .sheet(isPresented: Binding(get: { recall?.exitPrompt == true && recall?.session?.finished == false },
                                     set: { if !$0 { recall?.dismissExitPrompt() } })) {
            if let recall { RecallLeaveSheet(recall: recall) }
        }
        .sheet(isPresented: Binding(get: { gradeReady && recall?.session?.finished == true },
                                     set: { if !$0 { gradeReady = false; if recall?.session?.finished == true { recall?.exit() } } })) {
            if let recall, let session = recall.session {
                RecallGradeSheet(session: session, title: recallPassageTitle(session), copy: recall.copy, busy: recall.saving, initial: nil) { grade, hard in
                    recall.finish(grade, hard: hard)
                }
            }
        }
    }

    /// What the screen reacts to: the check mode, the audio and the voice, the first task, the flash.
    private func effects<V: View>(_ content: V) -> some View {
        let prefs = ReadingPrefs.shared
        let player = model.player.value
        let anything = model.anythingPlaying.value.boolValue
        return content
        .onChange(of: recall?.session?.finished) { _, finished in
            if finished == true {
                DispatchQueue.main.asyncAfter(deadline: .now() + (reduced ? 0 : 0.48)) { if recall?.session?.finished == true { gradeReady = true } }
            } else { gradeReady = false }
        }
        .onChange(of: recall?.ended) { _, ended in if ended == true { withQhAnimation(QhMotion.gentle) { recall = nil } } }
        .onChange(of: recall?.active) { _, on in if on == true { meaning = nil; setHeader(hidden: false); IdleLock.set(true, owner: self.model) } }
        .onChange(of: model.statuses.value.count) { _, _ in }
        .onChange(of: anything || prefs.keepScreenOn) { _, on in IdleLock.set(on, owner: model) }
        // The audio and the voice never run together: sound that starts ends the listening.
        .onChange(of: anything) { _, on in if on, readAlong.isActive { readAlong.stop() } }
        .onChange(of: scenePhase) { _, phase in
            if phase == .background { readAlong.stop() }
            if phase != .active { recall?.voice.reset() }
        }
        .readAlongHost(readAlong)
        .readerVoiceHost(recall)
        .onChange(of: player.hasError) { _, error in if error { QhHaptics.shared.perform(.reject) } }
        .task {
            IdleLock.set(anything || prefs.keepScreenOn, owner: model)
            model.bindEvents(toaster: env.toaster, copy: copy) { celebration += 1 }
            model.vm.onOpened()
            // The coloured letters explain themselves once.
            if prefs.tajweed, ReaderText.takeTajweedHint() { env.toaster.show(ReaderText.tajweedHint(copy.language), kind: .info, duration: 6) }
            // The link `quranhifz://follow/S/A` and the catalog open the reader and ask for the voice.
            if let request = router.pendingReadAlong, request.surah == model.number {
                router.pendingReadAlong = nil
                readAlong.request(surah: request.surah, ayah: min(max(request.ayah, 1), max(total, 1)))
            }
            #if DEBUG
            if let name = UserDefaults.standard.string(forKey: "s5sheet") {
                try? await Task.sleep(nanoseconds: 2_000_000_000)
                switch name {
                case "ayah": sheet = .ayah(1)
                case "aa": sheet = .appearance
                case "goto": sheet = .goTo
                case "surah": sheet = .surah(status: false)
                default: break
                }
            }
            #endif
            if prefs.tajweed { TajweedService.shared.prepare(surah: model.number) }
        }
        .onChange(of: prefs.tajweed) { _, on in if on { TajweedService.shared.prepare(surah: model.number) } }
        .onDisappear { IdleLock.set(false, owner: model); readAlong.stop(); recall?.voice.reset() }
        .task(id: flash) {
            guard flash != nil else { return }
            try? await Task.sleep(nanoseconds: 1_500_000_000)
            withQhAnimation(QhMotion.gentle) { flash = nil }
        }
        .environment(\.layoutDirection, .leftToRight)
    }

    // MARK: Rows

    private var offerVisible: Bool {
        !model.view.value.showsTranslation && !IosUi.shared.uiPrefs.translationOfferAnswered.value.boolValue && offerState
    }
    @State private var offerState = true

    private func answerOffer(_ yes: Bool) {
        IosUi.shared.uiPrefs.setTranslationOfferAnswered(value: true)
        AppTelemetry.shared.logEvent(name: "translation_offer_answer", params: ["answer": yes ? "yes" : "no"])
        withQhAnimation(QhMotion.gentle) { offerState = false }
        if yes { model.vm.setShowTranslation(show: true) }
    }

    @ViewBuilder private func row(_ index: Int) -> some View {
        if let recall, recall.active {
            let prefs = ReadingPrefs.shared
            let ayah = model.ayahs[index]
            RecallRowView(recall: recall, ayah: model.display(at: index, tajweed: prefs.tajweed) ?? model.displays[index],
                          status: rdStatus(model.statusOf(ayah)), weak: model.isWeak(ayah),
                          translation: model.view.value.showsTranslation ? model.translation(ayah) : nil,
                          face: prefs.face, size: CGFloat(prefs.size), tajweed: prefs.tajweed)
                .opacity(enter).offset(y: (1 - enter) * 24)
        } else {
            normalRow(index)
        }
    }

    private func normalRow(_ index: Int) -> some View {
        let prefs = ReadingPrefs.shared
        let ayah = model.ayahs[index]
        let player = model.player.value
        let marks = model.marks(at: index)
        let view = model.view.value
        let translation = view.showsTranslation ? model.translation(ayah) : nil
        let hidden = recall == nil && view == .translation && translation != nil && !model.isRevealed(index)
        let follow = recall == nil && Int(truncating: player.followIndex ?? -1) == index
        let readHere = readAlong.state == .listening && recall == nil && readAlong.ayah - 1 == index
        let marked = recall != nil ? false : (model.highlightIndex() == index || flash == index || readHere)
        let hasLine = marks?.hasLine == true
        let line: [String?]? = hasLine ? { let l = copy.mushaf.markLine(marks: marks!); return [l.start, l.end] }() : nil
        let practice = model.practice.value
        let range: ClosedRange<Int>? = practice.rangeEnabled ? (Int(practice.startAyah) - 1)...(Int(practice.endAyah) - 1) : nil
        let data = AyahRowData(
            index: index, number: Int(ayah.numberInSurah),
            ayah: model.display(at: index, tajweed: prefs.tajweed) ?? model.displays[index],
            translation: translation,
            footnotes: view.showsTranslation ? model.footnotesOf(ayah) : nil,
            status: rdStatus(model.statusOf(ayah)), weak: model.isWeak(ayah), hasNote: model.hasNote(ayah),
            marked: marked, range: rangePosition(index, range),
            markLine: line, markSpoken: hasLine ? copy.mushaf.markLine(marks: marks!).spoken : "",
            arabicHidden: hidden, revealHint: hidden && index == firstHiddenIndex(),
            translationMissing: index == 0 && model.translationMissing.value.boolValue,
            follow: follow, playing: player.active && player.isPlaying,
            meaningsOn: prefs.wordMeanings && recall == nil, meaningWord: meaning?.ayah == index ? meaning?.word : nil,
            tajweed: prefs.tajweed, face: prefs.face, size: prefs.size,
            similar: prefs.similarMarks && recall == nil && SimilarService.shared.hasSimilar(surah: model.number, ayah: Int(ayah.numberInSurah)),
            voiceWord: readHere ? readAlong.wordInAyah : nil
        )
        let callbacks = AyahRowCallbacks(
            select: { tap($0) },
            more: { openSheet($0) },
            retryTranslation: { model.vm.retryTranslation() },
            wordTap: { index, word, startMs in wordTap(index, word, startMs) }
        )
        return AyahRowView(data: data, sajdaValue: marks?.sajda, callbacks: callbacks)
            .equatable()
            .opacity(enter)
            .offset(y: (1 - enter) * 24)
    }

    /// A tap on an ayah opens its sheet; in «Только перевод» it shows or hides the Arabic of that ayah first (the number opens the sheet).
    private func tap(_ index: Int) {
        QhHaptics.shared.perform(.step)
        following = true
        meaning = nil
        setHeader(hidden: false)
        if model.view.value == .translation, model.translation(model.ayahs[index]) != nil {
            withQhAnimation(QhMotion.gentle) { model.vm.toggleArabic(index: Int32(index)) }
        } else {
            openSheet(index)
        }
    }

    private func openSheet(_ index: Int) {
        model.vm.selectAyah(index: Int32(index))
        sheet = .ayah(index)
    }

    /// The first ayah in view whose Arabic is hidden: it alone carries the hint line.
    private func firstHiddenIndex() -> Int? { max(reading, 0) }

    private func wordTap(_ index: Int, _ word: Int, _ startMs: Int?) {
        if ReadingPrefs.shared.wordMeanings {
            withQhAnimation(QhMotion.snappy) { meaning = (meaning?.ayah == index && meaning?.word == word) ? nil : (index, word) }
        } else if let startMs {
            // A repeat that is running is not restarted by a tap on another ayah (a stray tap).
            if model.repeatProgress.value != nil, Int(model.player.value.index) != index { return }
            following = true
            model.vm.onWordTap(index: Int32(index), startMs: Int32(startMs))
        }
    }

    // MARK: Header and scrubber

    /// The bar hides after 24 pt of reading down and comes back after 24 pt up (`HeaderAutoHide`); not while the person is not the one
    /// scrolling, with VoiceOver, with reduced motion, over a sheet, in the check mode or while the scrubber is held.
    private func onScrolled(from old: CGFloat, to new: CGFloat) {
        let delta = new - old
        guard delta != 0, scrollPhase == .interacting || scrollPhase == .decelerating else { return }
        if (delta > 0) != (scrollDy > 0) { scrollDy = 0 }
        scrollDy += delta
        let locked = reduced || voiceOver || sheet != nil || recall != nil || scrubbing
        let visible = HeaderAutoHide.shared.next(visible: !headerHidden, accumulatedDy: Float(scrollDy), atTop: new <= 24, locked: locked)
        setHeader(hidden: !visible)
    }

    private func setHeader(hidden: Bool) {
        guard hidden != headerHidden else { return }
        if hidden { scrollDy = 0 }
        withQhAnimation(QhMotion.snappy) { headerHidden = hidden }
    }

    private func offerJumpBack(from: Int, to: Int) {
        guard let back = SurahScrubber.shared.jumpBack(surah: Int32(model.number), fromAyah: Int32(from), toAyah: Int32(to)) else { return }
        withQhAnimation(QhMotion.snappy) { jumpBack = back }
    }

    /// The scrubber along the surah (text views only): a drag moves the reading to that ayah, the bubble says «Аят · стр. · джуз».
    @ViewBuilder private func scrubber(proxy: ScrollViewProxy) -> some View {
        if recall == nil, total > 1, model.view.value != .pages {
            let current = min(max(reading, 0), total - 1) + 1
            SurahScrubberView(surah: model.number, ayahCount: total, current: current, topInset: insets.top + QhSpacing.x2,
                              bottomInset: max(insets.bottom, 0) + 120,
                              onBegin: { scrubbing = true; following = false; setHeader(hidden: false) },
                              onScrub: { ayah in
                                  var transaction = Transaction(); transaction.disablesAnimations = true
                                  withTransaction(transaction) { proxy.scrollTo(ayah - 1, anchor: .top) }
                              },
                              onEnd: { from, to in
                                  scrubbing = false
                                  offerJumpBack(from: from, to: to)
                              })
        }
    }

    // MARK: Geometry and scrolling

    private func updateGeometry(_ g: GeometryProxy) {
        viewport = g.size
        insets = g.safeAreaInsets
    }

    private func handle(_ next: [RowFrame]) {
        frames = next
        let top = insets.top
        if let header = next.first(where: { $0.index == 0 }) {
            let scrolled = top - header.minY
            let value = min(max((scrolled - 72) / 60, 0), 1)
            if abs(value - collapsed) > 0.02 { collapsed = value }
        } else if collapsed != 1 { collapsed = 1 }
        let visible = viewport.height - insets.top - insets.bottom
        let end = next.first { $0.index == total + 1 }
        let atEnd = end.map { $0.minY + $0.height <= viewport.height - insets.bottom + 1 } ?? false
        let index = ayahOnReadingLine(next, top: top, visibleHeight: visible, atEnd: atEnd, total: total)
        if index != reading { reading = index }
    }

    private func start(_ proxy: ScrollViewProxy) {
        if initialIndex > 0 {
            DispatchQueue.main.async { proxy.scrollTo(initialIndex, anchor: .top) }
            DispatchQueue.main.asyncAfter(deadline: .now() + 0.12) { proxy.scrollTo(initialIndex, anchor: .top) }
        }
        DispatchQueue.main.asyncAfter(deadline: .now() + (initialIndex > 0 ? 0.2 : 0.12)) {
            withAnimation(reduced ? .easeOut(duration: 0.15) : QhMotion.enter(QhMotion.long)) { enter = 1 }
        }
    }

    private func followTarget(_ playingHere: Bool) -> Int? {
        guard following, recall == nil else { return nil }
        if readAlong.state == .listening { return max(readAlong.ayah - 1, 0) }
        return playingHere ? Int(model.player.value.index) : nil
    }

    private func bring(_ index: Int, proxy: ScrollViewProxy, anchor: CGFloat) {
        guard total > 0 else { return }
        let i = min(max(index, 0), total - 1)
        if let f = frames.first(where: { $0.index == i + 1 }) {
            let wanted = insets.top + (viewport.height - insets.top - insets.bottom) * anchor
            if abs(f.minY - wanted) < 16 { return }
        }
        withQhAnimation(.smooth(duration: 0.45)) { proxy.scrollTo(i, anchor: UnitPoint(x: 0.5, y: anchor)) }
    }

    private func bringIfHidden(_ index: Int, proxy: ScrollViewProxy) {
        let bottom = viewport.height - insets.bottom
        if let f = frames.first(where: { $0.index == index + 1 }), f.minY >= insets.top, f.minY + f.height <= bottom { return }
        bring(index, proxy: proxy, anchor: 0.3)
    }

    /// Once the row of actions has opened, make sure it is not hidden behind the dock.
    private func revealRow(_ index: Int, proxy: ScrollViewProxy, force: Bool = false) {
        guard force, let f = frames.first(where: { $0.index == index + 1 }) else { return }
        let bottom = viewport.height - insets.bottom
        let visible = bottom - insets.top
        if f.minY + f.height > bottom, f.height < visible {
            withQhAnimation(.smooth(duration: 0.3)) { proxy.scrollTo(index, anchor: .bottom) }
        }
    }

    // MARK: Floating chips

    @ViewBuilder private func floaters(proxy: ScrollViewProxy, player: PlayerUi, playingHere: Bool) -> some View {
        let r = copy.reader
        let readingAlong = readAlong.state == .listening
        let current = readingAlong ? max(readAlong.ayah - 1, 0) : Int(player.index)
        let currentVisible = frames.contains { $0.index == current + 1 }
        let showJump = !following && (playingHere || readingAlong) && !currentVisible && recall == nil
        let pointsUp = frames.map(\.index).min().map { $0 > current + 1 } ?? false
        VStack(spacing: QhSpacing.x2) {
            if let back = jumpBack {
                FloatingChip(icon: "arrow.uturn.backward", label: copy.reading.backToPage(page: Int32(back.page))) {
                    let index = min(max(Int(back.ayah) - 1, 0), max(total - 1, 0))
                    following = false
                    withQhAnimation(QhMotion.gentle) { jumpBack = nil }
                    bring(index, proxy: proxy, anchor: 0.3)
                }
                .transition(.move(edge: .bottom).combined(with: .opacity))
            }
            if let elsewhere = player.elsewhereSurah {
                FloatingChip(icon: "headphones", label: r.playingElsewhere(surahName: model.displayName(Int(truncating: elsewhere), copy: copy))) {
                    if let dest = model.vm.routeToPlayingSurah(), let route = Route(dest: dest) { router.push(route) }
                }
                .transition(.move(edge: .bottom).combined(with: .opacity))
            }
            if showJump {
                FloatingChip(icon: pointsUp ? "arrow.up" : "arrow.down", label: r.jumpToCurrent) {
                    following = true
                    bring(current, proxy: proxy, anchor: 0.3)
                }
                .transition(.move(edge: .bottom).combined(with: .opacity))
            }
        }
        .padding(.bottom, QhSpacing.x3)
        .animation(reduced ? nil : QhMotion.snappy, value: showJump)
        .animation(reduced ? nil : QhMotion.snappy, value: player.elsewhereSurah?.intValue)
        .animation(reduced ? nil : QhMotion.snappy, value: jumpBack?.page)
        .task(id: jumpBack?.page) {
            guard jumpBack != nil else { return }
            try? await Task.sleep(nanoseconds: UInt64(SurahScrubber.shared.CHIP_SECONDS) * 1_000_000_000)
            if !Task.isCancelled { withQhAnimation(QhMotion.gentle) { jumpBack = nil } }
        }
    }

    // MARK: Toolbar

    @ToolbarContentBuilder private var toolbar: some ToolbarContent {
        if let recall, recall.active {
            ToolbarItem(placement: .topBarLeading) {
                Button { recall.requestExit() } label: {
                    Image(systemName: "xmark").font(.system(size: 16, weight: .semibold)).foregroundStyle(qh.colors.ink).frame(minWidth: 32, minHeight: 44)
                }
                .accessibilityLabel(copy.hifz.exit)
            }
            ToolbarItem(placement: .principal) { recallTitle(recall) }
        }
    }

    // MARK: Glass bar (the mockup Reader)

    /// Round glass buttons (back, «Aa», «⋯») over the text, which fades out into the page colour under them, and the surah name always
    /// in the middle with «Джуз 3 · стр. 42» under it. The bar goes away while the person reads down and comes back going up.
    private var glassBar: some View {
        ReaderGlassBar(
            title: model.title(copy: copy),
            place: model.place(at: max(reading, 0)).map { "\(copy.mushaf.juzLabel(juz: $0.juz)) \u{00B7} \(copy.mushaf.pageLabel(page: $0.page))" },
            backLabel: copy.reader.back, appearanceLabel: copy.reader.textSettings, goToHint: copy.goTo.title,
            onBack: { router.pop() }, onGoTo: { sheet = .goTo }, onAppearance: { sheet = .appearance },
            more: { moreMenu }
        )
        .offset(y: headerHidden ? -90 : 0)
        .opacity(headerHidden ? 0 : 1)
        .allowsHitTesting(!headerHidden)
        .accessibilityHidden(headerHidden)
    }

    /// «⋯»: go to an ayah, check yourself, the tafsir of the surah and the bookmark; «Следить» and the state of the surah stay here too.
    private var moreMenu: some View {
        let r = copy.reading
        let rv = copy.readerVoice
        let current = max(Int(truncating: model.currentAyah.value), 1)
        let marked = IosUi.shared.bookmarkStore.isBookmarked(surah: Int32(model.number), ayah: Int32(current))
        return Menu {
            Button { sheet = .goTo } label: { Label(r.menuGoTo, systemImage: "number") }
            Button { startRecall(at: nil) } label: { Label(r.menuCheck, systemImage: "eye") }
            Button { startReadAlong() } label: { Label(r.menuReadAlong, systemImage: "mic") }
            Button { router.push(.tafsir(surah: model.number, ayah: 1, tafsirId: nil)) } label: { Label(r.menuSurahTafsir, systemImage: "book.pages") }
            Button {
                if IosUi.shared.bookmarkStore.toggle(surah: Int32(model.number), ayah: Int32(current)) { QhHaptics.shared.perform(.success) }
            } label: { Label(r.menuBookmark, systemImage: marked ? "bookmark.fill" : "bookmark") }
            Divider()
            Button { sheet = .surah(status: true) } label: { Label(copy.reader.surahStatusTitle, systemImage: "circle.dashed") }
        } label: {
            Image(systemName: "ellipsis").qhIcon(17, weight: .medium).foregroundStyle(qh.colors.ink)
                .frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch)
                .qhGlass(in: Circle(), interactive: true)
                .contentShape(Circle())
        }
        .accessibilityLabel(copy.reader.more)
        .accessibilityHint(rv.goToAyahMenu)
    }

    /// The number (in the surah) of the ayah at the top of the screen.
    private var topAyahNumber: Int {
        let index = min(max(reading, 0), max(total - 1, 0))
        return model.ayahs.indices.contains(index) ? Int(model.ayahs[index].numberInSurah) : 1
    }

    private func startReadAlong() {
        sheet = nil
        following = true
        readAlong.request(surah: model.number, ayah: topAyahNumber)
    }

    private func nextSurahReadAlong() {
        readAlong.stop()
        router.openReader(model.number + 1, origin: "follow", readAlong: true)
    }

    private func recallTitle(_ recall: ReaderRecall) -> some View {
        let s = recall.session
        let done = s?.markedCount ?? 0, size = s?.size ?? 0
        return VStack(spacing: 0) {
            HStack(spacing: 4) {
                Text(recall.copy.modeName).qhText({ $0.title2 }).lineLimit(1)
                Text("\u{00B7}").qhText({ $0.title2 }, color: { $0.inkSecondary })
                AnimatedCounter(value: min(done + 1, max(size, 1)), style: { $0.title2 }, color: qh.colors.primary)
                Text("/ \(size)").qhText({ $0.title2 }, color: { $0.inkSecondary })
            }
            Text("\(model.title(copy: copy)) \u{00B7} \(copy.reader.ayah) \((s?.current?.inSurah) ?? (s?.items.last?.inSurah ?? 1))")
                .qhText({ $0.label }, color: { $0.inkSecondary }).lineLimit(1)
        }
    }

    private func barButton(_ icon: String, label: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Image(systemName: icon).font(.system(size: 17, weight: .medium)).foregroundStyle(qh.colors.ink).frame(minWidth: 32, minHeight: 44)
        }
        .accessibilityLabel(label)
    }

    // MARK: Sheets

    private func presentQueuedSheet() {
        if let next = sheetAfter { sheetAfter = nil; sheet = next }
    }

    @ViewBuilder private func sheetContent(_ kind: ReaderSheet) -> some View {
        switch kind {
        case .surah(let status):
            SurahSheetContent(surahName: model.title(copy: copy), status: model.status.value,
                              learnedAyahs: model.coverage.value.map { Int($0.coveredAyahs.count) } ?? 0, initialStatusPage: status,
                              onChoice: { model.vm.chooseSurah(target: $0) },
                              onGoTo: { sheet = .goTo })
        case .goTo:
            GoToSheetContent(surahs: goToSurahs(), currentSurah: model.number) { surah, ayah in goTo(surah, ayah) }
        case .ayah(let index):
            if model.ayahs.indices.contains(index) {
                AyahSheet(surah: model.number, ayah: Int(model.ayahs[index].numberInSurah), actions: AyahSheetActions(
                    listenFrom: { _, _ in following = true; model.vm.listenFrom(index: Int32(index)) },
                    scrollFrom: { surah, ayah in router.openScroll(surah: Int(surah), ayah: Int(ayah)) },
                    openTafsir: { surah, ayah in router.push(.tafsir(surah: surah, ayah: ayah, tafsirId: nil)) },
                    openSimilar: { surah, ayah in SimilarService.shared.open(surah: surah, ayah: ayah) },
                    checkFromHere: { _, _ in startRecall(at: index) }))
            }
        case .appearance:
            AppearanceSheetContent(model: model, previewIndex: max(reading, 0), onView: chooseView, onOneByOne: openOneByOne)
        }
    }

    private func goToSurahs() -> [GoToSurahRow] {
        (1...114).map { n in
            let chapter = model.chapter(n)
            return GoToSurahRow(number: n, name: model.displayName(n, copy: copy),
                                alternatives: [chapter?.transliteration, chapter?.translated].compactMap { $0 }.filter { !$0.isEmpty },
                                arabic: chapter?.arabic ?? "")
        }
    }

    private func goTo(_ surah: Int, _ ayah: Int) {
        if surah == model.number {
            let index = min(max(ayah - 1, 0), total - 1)
            offerJumpBack(from: topAyahNumber, to: index + 1)
            withQhAnimation(QhMotion.gentle) { flash = index }
            following = false
            scrollTarget = index
        } else {
            let dest = ReaderRouting.shared.goTo(surah: Int32(surah), ayah: Int32(ayah))
            if let route = Route(dest: dest) { router.replaceTop(with: route) }
        }
    }

    /// A pick in the «Aa» sheet: the text views change in place, «Страницы» leaves for the mushaf on the same ayah.
    private func chooseView(_ value: ReaderView) {
        model.vm.setView(value: value)
        if value == .pages { sheet = nil; openPages() }
    }

    /// «По одному аяту»: «Листать» opens on the ayah on the reading line (it is not a stored view).
    private func openOneByOne() {
        let ayah = max(Int(truncating: model.currentAyah.value), 1)
        sheet = nil
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.35) { router.openScroll(surah: Int(model.number), ayah: Int(ayah)) }
    }

    private func openPages() {
        let index = max(reading, 0)
        let ayah = model.ayahs.indices.contains(index) ? model.ayahs[index] : model.ayahs[0]
        router.replaceTop(with: .mushaf(page: Int(ayah.page), ayahKey: "\(model.number):\(ayah.numberInSurah)"))
    }

    private func startRecall(at index: Int?) {
        sheet = nil
        let r = recall ?? ReaderRecall(model: model, toaster: env.toaster, copy: copy)
        recall = r
        let practice = model.practice.value
        r.start(at: index ?? max(reading, 0), rangeEnd: practice.rangeEnabled ? Int(practice.endAyah) - 1 : nil)
    }

    private func recallPassageTitle(_ session: HifzSession) -> String {
        let first = session.items.first?.inSurah ?? 1, last = session.items.last?.inSurah ?? first
        let range = first == last ? "\(copy.reader.ayah) \(first)" : "\(copy.reader.ayah) \(first)\u{2013}\(last)"
        return "\(model.title(copy: copy)) \u{00B7} \(range)"
    }
}

private extension ReadingPrefs {
    /// The translation shows under the ayahs when the switch of this surah is on.
    func shows(_ model: ReaderModel) -> Bool { model.prefs.value.showTranslation }
}

private extension View {
    /// iOS 26: the text goes soft under the dock / mini player at the bottom.
    @ViewBuilder func softBottomEdge() -> some View {
        if #available(iOS 26.0, *) { scrollEdgeEffectStyle(.soft, for: .bottom) } else { self }
    }
}
