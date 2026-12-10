import ComposeApp
import SwiftUI

/// Holds the model of a screen so it is made once, on the first `body`, and not on every init of the (value type) view.
final class LazyModelBox<Model> {
    var value: Model?
    /// What the model was made for: when a screen is put in place of another of its kind (the next surah), the stack keeps the view and
    /// only its route changes; the model is then made again. (An `.id` on the screen would make the stack pop instead.)
    var key: AnyHashable?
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
    @Environment(\.qhReaderPane) private var pane

    private var model: ReaderModel {
        if let made = box.value, box.key == AnyHashable(route) { return made }
        if let old = box.value { old.vm.flushReadingPosition() }
        let made = ReaderModel(route: route)
        box.value = made
        box.key = AnyHashable(route)
        return made
    }

    var body: some View {
        let model = model
        Group {
            if !model.ready {
                ReaderLoading(model: model)
            } else {
                // Keyed by the model: the next surah in place of this one is a new list with its own state.
                ReaderContent(model: model).id(ObjectIdentifier(model))
            }
        }
        .qhReadingSurface()
        .background(qh.colors.readerBg.ignoresSafeArea())
        // In the detail pane of a wide window the tab bar stays (it is the way to the other tabs).
        .toolbar(pane == .none ? .hidden : .automatic, for: .tabBar)
        .ownsMiniPlayer()
        .toolbarBackground(qh.colors.readerBg, for: .navigationBar)
        .toolbarColorScheme(qh.isDark ? .dark : .light, for: .navigationBar)
        .navigationBarTitleDisplayMode(.inline)
        // Keyed by the route too: a reader put in place of another of its kind (same view, new model) must load its translation again.
        .task(id: "\(copy.language.name)-\(AnyHashable(route).hashValue)") { model.vm.onLanguage(language: copy.language) }
        .onChange(of: scenePhase) { _, phase in
            if phase == .active { model.vm.reloadPrefs(); model.vm.ensureTranslations() }
        }
        .onDisappear { model.vm.flushReadingPosition() }
        // The surah is here: its rows are built now, whatever the model's own task on the flow got.
        .onChange(of: model.surah == nil, initial: true) { _, missing in if !missing { model.buildDisplays() } }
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
                QhStateView(screen: .general, kind: .error, onAction: { Track.tap("reader_retry_loading"); model.vm.retryLoading() })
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
    @Environment(\.qhReaderPane) private var pane

    @State private var sheet: ReaderSheet?
    @State private var following = true
    @State private var flash: Int?
    @State private var celebration = 0
    /// The ayah on the reading line (`ReadingLine`); published only when it changes.
    @State private var reading = ReadingLine.notMeasured
    /// What the scroll view measures every frame lives here, NOT in `@State`: writing it would run the whole body on every frame.
    @State private var tracker = ReaderScrollTracker()
    /// The insets of the scroll view (the bar, the dock, the safe area); they change a few times, not while scrolling.
    @State private var insets = EdgeInsets()
    /// The ayahs in view, kept only while the chips «к текущему» need them.
    @State private var visibleRange: ClosedRange<Int>?
    @State private var footnote: FootnoteNote?
    /// Navigation that waits for the sheet to be gone (`navigateAfterSheet`).
    @State private var afterDismiss: (() -> Void)?
    @State private var enter: CGFloat = 0
    /// The hand-over to the next surah runs: the list rides up until the card is at the top, then the card dissolves (`goNextSurah`).
    @State private var leaving = false
    /// The height of this window (not the screen: Split View and Stage Manager windows are smaller).
    @State private var viewportHeight: CGFloat = 0
    @State private var cardFade: CGFloat = 1
    @State private var meaning: (ayah: Int, word: Int)?
    @State private var sheetAfter: ReaderSheet?
    @State private var recall: ReaderRecall?
    @State private var scrollTarget: Int?
    @State private var readAlong = ReadAlong()
    /// The bar goes away while the person reads downwards and comes back going up (`HeaderAutoHide`).
    @State private var headerHidden = false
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
        let wantsRange = playingHere || readAlong.state == .listening
        tracker.wantsRange = wantsRange
        return ScrollViewReader { proxy in
            ScrollView {
                LazyVStack(spacing: 0) {
                    ReaderHeaderView(model: model, celebration: celebration, enter: enter,
                                     offerVisible: offerVisible, onOffer: answerOffer)
                        .id(-1).trackRow(0, space: space, tracker: tracker, changed: refreshReading)
                    ForEach(0..<total, id: \.self) { index in
                        row(index).id(index).trackRow(index + 1, space: space, tracker: tracker, changed: refreshReading)
                    }
                    NextSurahCardView(next: model.nextSurah(copy: copy),
                                      onOpen: { Track.tap("reader_open"); goNextSurah(proxy) },
                                      onStartOver: { Track.tap("reader_start_over"); router.openReader(1, origin: "next", withTranslation: model.vm.carriesTranslation) })
                        .opacity(enter * cardFade).trackRow(total + 1, space: space, tracker: tracker, changed: refreshReading)
                        .padding(.bottom, QhSpacing.x4)
                        .id(total)
                    // Room under the card while it rides to the top (the end of a list cannot otherwise scroll past its last row).
                    if leaving { Color.clear.frame(height: viewportHeight) }
                }
                // The rows are measured in the coordinates of the content: they change when the layout does, not while scrolling.
                .coordinateSpace(name: space)
            }
            .qhListColumn(QhAdaptive.reading)
            .scrollDismissesKeyboard(.interactively)
            .onGeometryChange(for: CGFloat.self) { $0.size.height } action: { viewportHeight = $0 }
            .onScrollPhaseChange { _, phase in scrollPhaseChanged(phase) }
            .onScrollGeometryChange(for: ReadingLine.Metrics.self) { g in
                ReadingLine.Metrics(offsetY: g.contentOffset.y, contentHeight: g.contentSize.height, containerHeight: g.containerSize.height,
                                    insetTop: g.contentInsets.top, insetBottom: g.contentInsets.bottom)
            } action: { old, new in
                scrolled(from: old, to: new)
            }
            .onChange(of: wantsRange) { _, _ in refreshReading() }
            .softBottomEdge()
            .modifier(GlassBarRoom(show: recall?.active != true, bar: AnyView(glassBar)))
            .overlay(alignment: .bottom) { floaters(proxy: proxy, player: player, playingHere: playingHere) }
            .overlay(alignment: .trailing) { scrubber(proxy: proxy) }
            .safeAreaInset(edge: .bottom, spacing: 0) {
                if readAlong.state != .idle {
                    ListeningPanel(readAlong: readAlong, onNextSurah: model.number < 114 ? { nextSurahReadAlong() } : nil)
                } else if recall == nil {
                    ListenDock(surah: model.number, currentAyah: Int(truncating: model.currentAyah.value), hideIdle: headerHidden)
                }
            }
            .onAppear { start(proxy) }
            .onChange(of: followTarget(playingHere)) { old, target in
                guard let target else { return }
                // The first follow waits for the dock to finish turning into the player, so two motions do not run at once.
                if old == nil, !reduced {
                    DispatchQueue.main.asyncAfter(deadline: .now() + 0.35) { follow(target, proxy: proxy) }
                } else {
                    follow(target, proxy: proxy)
                }
            }
            .onChange(of: player.index) { _, now in
                if !player.active, player.selected { bringIfHidden(Int(now), proxy: proxy) }
            }
            .onChange(of: playingHere) { _, now in if now { following = true } }
            .onChange(of: recall?.currentIndex) { old, now in
                guard let now else { return }
                DispatchQueue.main.asyncAfter(deadline: .now() + (reduced ? 0 : 0.16)) { bring(now, proxy: proxy) }
                DispatchQueue.main.asyncAfter(deadline: .now() + (reduced ? 0 : 0.55)) { revealRow(now, proxy: proxy, force: true) }
            }
            .onChange(of: readAlong.state) { _, state in
                if state == .listening { following = true; follow(max(readAlong.ayah - 1, 0), proxy: proxy) }
            }
            .onChange(of: scrollTarget) { _, target in
                guard let target else { return }
                scrollTarget = nil
                bring(target, proxy: proxy)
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
        // One sheet for the footnotes of all the rows (a sheet per row would sit inside the lazy list).
        .sheet(item: $footnote) { note in FootnoteSheetContent(note: note, title: copy.footnote.sheetTitle(number: Int32(note.number))) }
        .navigationBarBackButtonHidden(recall?.active == true)
        .toolbarBackground(recall?.active == true ? qh.colors.goldContainer : qh.colors.readerBg, for: .navigationBar)
        .sheet(isPresented: Binding(get: { recall?.exitPrompt == true && recall?.session?.finished == false },
                                     set: { if !$0 { recall?.dismissExitPrompt() } })) {
            if let recall { RecallLeaveSheet(recall: recall) }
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
                DispatchQueue.main.asyncAfter(deadline: .now() + (reduced ? 0 : 0.48)) { recall?.finishWithSuggested() }
            }
        }
        .onChange(of: recall?.ended) { _, ended in if ended == true { withQhAnimation(QhMotion.gentle) { recall = nil } } }
        .onChange(of: recall?.active) { _, on in if on == true { meaning = nil; setHeader(hidden: false); IdleLock.set(true, owner: self.model) } }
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
            if prefs.tajweed { TajweedService.shared.prepare(surah: model.number); model.prewarmTajweed() }
        }
        .onChange(of: prefs.tajweed) { _, on in if on { TajweedService.shared.prepare(surah: model.number); model.prewarmTajweed() } }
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

    /// A row of the text reader: it builds its own data (`ReaderRowHost`), so this screen hands over a few small values and does no
    /// per-row work when it runs again for the reading line, the bar or the dock.
    private func normalRow(_ index: Int) -> some View {
        let readHere = recall == nil && readAlong.state == .listening && readAlong.ayah - 1 == index
        return ReaderRowHost(model: model, index: index, recallPresent: recall != nil, flashed: flash == index, readHere: readHere,
                             voiceWord: readHere ? readAlong.wordInAyah : nil, meaningWord: meaning?.ayah == index ? meaning?.word : nil,
                             actions: rowActions)
            .equatable()
            .opacity(enter)
            .offset(y: (1 - enter) * 24)
    }

    private var rowActions: ReaderRowActions {
        ReaderRowActions(select: { tap($0) }, more: { openSheet($0) },
                         wordTap: { index, word, startMs in wordTap(index, word, startMs) }, openNote: { footnote = $0 })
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
    private func scrolled(from old: ReadingLine.Metrics, to new: ReadingLine.Metrics) {
        tracker.metrics = new
        if abs(new.insetTop - insets.top) > 0.5 || abs(new.insetBottom - insets.bottom) > 0.5 {
            insets = EdgeInsets(top: new.insetTop, leading: 0, bottom: new.insetBottom, trailing: 0)
        }
        let delta = (new.offsetY + new.insetTop) - (old.offsetY + old.insetTop)
        if delta != 0, tracker.phase == .interacting || tracker.phase == .decelerating {
            if (delta > 0) != (tracker.scrollDy > 0) { tracker.scrollDy = 0 }
            tracker.scrollDy += delta
            let locked = reduced || voiceOver || sheet != nil || recall != nil || scrubbing
            let visible = HeaderAutoHide.shared.next(visible: !headerHidden, accumulatedDy: Float(tracker.scrollDy),
                                                     atTop: new.offsetY + new.insetTop <= 24, locked: locked)
            setHeader(hidden: !visible)
        }
        refreshReading()
    }

    private func scrollPhaseChanged(_ phase: ScrollPhase) {
        tracker.phase = phase
        if phase == .interacting {
            // The person took the list in their hand: a jump no longer decides which ayah is read, and the audio is no longer followed.
            tracker.pin = nil
            tracker.arriving = nil
            if following { following = false }
        } else if phase == .idle {
            releasePinIfAway()
        }
    }

    /// A jump that ended somewhere else (the list could not move there) no longer holds the reading.
    private func releasePinIfAway() {
        guard let pin = tracker.pin, tracker.arriving == nil else { return }
        let m = tracker.metrics
        if let f = tracker.frames[pin + 1], f.maxY > m.visibleTop, f.minY < m.visibleBottom { return }
        tracker.pin = nil
        refreshReading()
    }

    /// The ayah on the reading line, and the ayahs in view while a chip needs them; published only when they changed.
    private func refreshReading() {
        let next = tracker.reading(total: total)
        if let next, next != reading { reading = next }
        if tracker.wantsRange {
            let range = tracker.visibleRange(total: total)
            if range != visibleRange { visibleRange = range }
        }
    }

    private func setHeader(hidden: Bool) {
        guard hidden != headerHidden else { return }
        if hidden { tracker.scrollDy = 0 }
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
            SurahScrubberView(surah: model.number, ayahCount: total, current: current, topInset: max(insets.top, 0) + QhSpacing.x2,
                              bottomInset: max(insets.bottom, 0) + QhSpacing.x6,
                              onBegin: { Track.tap("reader_begin"); scrubbing = true; following = false; setHeader(hidden: false) },
                              onScrub: { ayah in Track.tap("reader_scrub");
                                  tracker.pin = ayah - 1
                                  var transaction = Transaction(); transaction.disablesAnimations = true
                                  withTransaction(transaction) { proxy.scrollTo(ayah - 1, anchor: .top) }
                                  refreshReading()
                              },
                              onEnd: { from, to in Track.tap("reader_end");
                                  scrubbing = false
                                  offerJumpBack(from: from, to: to)
                              })
        }
    }

    // MARK: Next surah

    /// «Следующая сура» as a continuing list: the end of this surah rides up until the card is at the top (where the header of the next
    /// one will stand), the card dissolves, and the next reader takes this one's place; its header rises in from below (`enter`).
    private func goNextSurah(_ proxy: ScrollViewProxy) {
        guard !leaving, model.number < 114 else { return }
        QhHaptics.shared.perform(.step)
        let next = model.number + 1
        if reduced {
            router.continueReader(next, origin: "next", withTranslation: model.vm.carriesTranslation)
            return
        }
        leaving = true
        DispatchQueue.main.async {
            withAnimation(.smooth(duration: 0.55)) { proxy.scrollTo(total, anchor: .top) }
        }
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.45) {
            withAnimation(.easeOut(duration: 0.18)) { cardFade = 0 }
        }
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.66) {
            router.continueReader(next, origin: "next", withTranslation: model.vm.carriesTranslation)
        }
        // This surah stays under the next one: once covered, its end comes back as it was (the card, no extra room), for Back.
        DispatchQueue.main.asyncAfter(deadline: .now() + 1.2) {
            leaving = false
            cardFade = 1
        }
    }

    // MARK: Geometry and scrolling

    private func start(_ proxy: ScrollViewProxy) {
        if initialIndex > 0 {
            // The place the reader opened on is the ayah that is read until the person scrolls, whatever the ayahs around it are like.
            tracker.pin = initialIndex
            tracker.arriving = initialIndex
            DispatchQueue.main.asyncAfter(deadline: .now() + 2) { if tracker.pin == initialIndex { releasePinIfAway() } }
            DispatchQueue.main.async { proxy.scrollTo(initialIndex, anchor: .top) }
            DispatchQueue.main.asyncAfter(deadline: .now() + 0.12) { settle(proxy, tries: 14) }
        }
        DispatchQueue.main.asyncAfter(deadline: .now() + (initialIndex > 0 ? 0.2 : 0.12)) {
            withAnimation(reduced ? .easeOut(duration: 0.15) : QhMotion.enter(QhMotion.long)) { enter = 1 }
        }
    }

    /// The first jump of a lazy list lands by the estimated heights of the rows above, which are not measured yet, and the list stopping
    /// released the pin before the ayah came: in a long surah the reader opened some ayahs early (2:255 on 246). Until the asked ayah
    /// stands at the top (by its measured frame), it is asked again every 0.1 s, at most `tries` times; meanwhile the pin holds
    /// (`tracker.arriving`), and a hand on the list stops it all.
    private func settle(_ proxy: ScrollViewProxy, tries: Int) {
        guard tracker.arriving == initialIndex else { return }
        let m = tracker.metrics
        if let f = tracker.frames[initialIndex + 1], abs(f.minY - m.visibleTop) <= 12 || tries <= 1 {
            tracker.arriving = nil
            tracker.pin = initialIndex
            refreshReading()
            return
        }
        proxy.scrollTo(initialIndex, anchor: .top)
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.1) { settle(proxy, tries: tries - 1) }
    }

    private func followTarget(_ playingHere: Bool) -> Int? {
        guard following, recall == nil else { return nil }
        if readAlong.state == .listening { return max(readAlong.ayah - 1, 0) }
        return playingHere ? Int(model.player.value.index) : nil
    }

    /// Scrolls to an ayah so that it crosses the reading line (the anchor is above the line, `ReadingLine.goToAnchor`) and makes it the
    /// ayah that is read until the person scrolls by hand, so a jump to 14 says 14 and not the long ayah before it.
    private func bring(_ index: Int, proxy: ScrollViewProxy, anchor: CGFloat = ReadingLine.goToAnchor) {
        guard total > 0 else { return }
        let i = min(max(index, 0), total - 1)
        tracker.pin = i
        let m = tracker.metrics
        if let f = tracker.frames[i + 1] {
            let wanted = m.visibleTop + m.visibleHeight * anchor
            if abs(f.minY - wanted) < 16 { refreshReading(); return }
        }
        withQhAnimation(.smooth(duration: 0.45)) { proxy.scrollTo(i, anchor: UnitPoint(x: 0.5, y: anchor)) }
        refreshReading()
        // A jump that never arrives (the list could not move there) must not hold the reading for ever.
        DispatchQueue.main.asyncAfter(deadline: .now() + 2) { if tracker.pin == i { releasePinIfAway() } }
    }

    /// Following the sound or the voice, page-turn style: while the ayah's top is between the top of the view and 60 % of its height the
    /// list stays still (it does not move for every ayah, nor when the start is already in view); once the ayah goes lower or out of view,
    /// one smooth scroll brings it up.
    private func follow(_ index: Int, proxy: ScrollViewProxy) {
        guard total > 0 else { return }
        let i = min(max(index, 0), total - 1)
        let m = tracker.metrics
        if let f = tracker.frames[i + 1], f.minY >= m.visibleTop - 4, f.minY <= m.visibleTop + m.visibleHeight * 0.6 {
            refreshReading()
            return
        }
        bring(i, proxy: proxy)
    }

    private func bringIfHidden(_ index: Int, proxy: ScrollViewProxy) {
        let m = tracker.metrics
        if let f = tracker.frames[index + 1], f.minY >= m.visibleTop, f.maxY <= m.visibleBottom { return }
        bring(index, proxy: proxy)
    }

    /// Once the row of actions has opened, make sure it is not hidden behind the dock.
    private func revealRow(_ index: Int, proxy: ScrollViewProxy, force: Bool = false) {
        let m = tracker.metrics
        guard force, let f = tracker.frames[index + 1] else { return }
        if f.maxY > m.visibleBottom, f.height < m.visibleHeight {
            withQhAnimation(.smooth(duration: 0.3)) { proxy.scrollTo(index, anchor: .bottom) }
        }
    }

    // MARK: Floating chips

    @ViewBuilder private func floaters(proxy: ScrollViewProxy, player: PlayerUi, playingHere: Bool) -> some View {
        let r = copy.reader
        let readingAlong = readAlong.state == .listening
        let current = readingAlong ? max(readAlong.ayah - 1, 0) : Int(player.index)
        let currentVisible = visibleRange?.contains(current) ?? false
        let showJump = !following && (playingHere || readingAlong) && !currentVisible && recall == nil
        let pointsUp = visibleRange.map { $0.lowerBound > current } ?? false
        VStack(spacing: QhSpacing.x2) {
            if let back = jumpBack {
                FloatingChip(icon: "arrow.uturn.backward", label: copy.reading.backToPage(page: Int32(back.page))) {
                    let index = min(max(Int(back.ayah) - 1, 0), max(total - 1, 0))
                    following = false
                    withQhAnimation(QhMotion.gentle) { jumpBack = nil }
                    bring(index, proxy: proxy)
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
                    bring(current, proxy: proxy)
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
                Button { Track.tap("reader_request_exit"); recall.requestExit() } label: {
                    Image(systemName: "xmark").font(.system(size: 16, weight: .semibold)).foregroundStyle(qh.colors.ink).frame(minWidth: 32, minHeight: 44)
                }
                .accessibilityLabel(copy.hifz.exit)
            }
            ToolbarItem(placement: .principal) { recallTitle(recall) }
        }
    }

    // MARK: Glass bar (the mockup Reader)

    /// Round glass buttons (back, «Aa», «⋯») over the text, which fades out into the page colour under them, and the surah name always
    /// in the middle (the place, juz and page, shows only in the scrub bubble). The bar goes away while the person reads down and comes back going up.
    private var glassBar: some View {
        ReaderGlassBar(
            title: model.title(copy: copy),
            place: nil,
            backLabel: pane == .portrait ? copy.mushaf.tabSurahs : copy.reader.back, appearanceLabel: copy.reader.textSettings, goToHint: copy.goTo.title,
            onBack: { Track.tap("reader_back"); if pane == .none { router.pop() } else { withQhAnimation(QhMotion.snappy) { router.showSurahList = true } } }, onGoTo: { Track.tap("reader_go_to"); sheet = .goTo }, onAppearance: { Track.tap("reader_appearance"); sheet = .appearance },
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
            Button { Track.tap("reader_sheet_go_to"); sheet = .goTo } label: { Label(r.menuGoTo, systemImage: "number") }
            Button { Track.tap("reader_start_recall"); startRecall(at: nil) } label: { Label(r.menuCheck, systemImage: "eye") }
            Button { Track.tap("reader_start_read_along"); startReadAlong() } label: { Label(r.menuReadAlong, systemImage: "mic") }
            Button { Track.tap("reader_open_tafsir"); router.push(.tafsir(surah: model.number, ayah: 1, tafsirId: nil)) } label: { Label(r.menuSurahTafsir, systemImage: "book.pages") }
            Button { Track.tap("reader_menu_bookmark");
                if IosUi.shared.bookmarkStore.toggle(surah: Int32(model.number), ayah: Int32(current)) { QhHaptics.shared.perform(.success) }
            } label: { Label(r.menuBookmark, systemImage: marked ? "bookmark.fill" : "bookmark") }
            if SimilarService.shared.index != nil, SimilarStudyService.shared.countSurah(model.number) > 0 {
                Button { Track.tap("reader_menu_similar"); SimilarStudyService.shared.openSurah(model.number, source: .readerMenu, language: copy.language) } label: {
                    Label(copy.similar.studyReaderMenu, systemImage: "circle.on.circle")
                }
            }
            Divider()
            Button { Track.tap("reader_sheet_surah"); sheet = .surah(status: false) } label: { Label(copy.reader.surahStatusTitle, systemImage: "circle.dashed") }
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

    // MARK: Sheets

    /// The sheet has gone: what waited for it (a navigation, a second sheet) goes now.
    private func presentQueuedSheet() {
        if let action = afterDismiss { afterDismiss = nil; action() }
        if let next = sheetAfter { sheetAfter = nil; sheet = next }
    }

    /// Closes the sheet and runs `action` when it is really gone: a push or a replace of the screen while a sheet is still leaving is lost.
    private func navigateAfterSheet(_ action: @escaping () -> Void) {
        guard sheet != nil else { action(); return }
        afterDismiss = action
        sheet = nil
        // `onDismiss` is the signal; if it never comes, do it anyway.
        DispatchQueue.main.asyncAfter(deadline: .now() + 1) { presentQueuedSheet() }
    }

    @ViewBuilder private func sheetContent(_ kind: ReaderSheet) -> some View {
        switch kind {
        case .surah(let status):
            SurahSheetContent(surahName: model.title(copy: copy), meaning: model.meaning(),
                              meta: "\(model.surah.map { copy.reader.revelationPlace(value: $0.surah.revelationType) } ?? "") \u{00B7} \(copy.reader.ayahCount(count: Int32(model.ayahs.count)))",
                              status: model.status.value,
                              learnedAyahs: model.coverage.value.map { Int($0.coveredAyahs.count) } ?? 0, initialStatusPage: status,
                              surahNumber: model.number, ayahCount: model.ayahs.count, covered: model.coverage.value?.coveredAyahs,
                              onChoice: { Track.tap("reader_choice"); model.vm.chooseSurah(target: $0) },
                              onGoTo: { Track.tap("reader_go_to_2"); sheet = .goTo })
        case .goTo:
            GoToSheetContent(surahs: goToSurahs(), currentSurah: model.number) { surah, ayah in goTo(surah, ayah) }
        case .ayah(let index):
            if model.ayahs.indices.contains(index) {
                AyahSheet(surah: model.number, ayah: Int(model.ayahs[index].numberInSurah), actions: AyahSheetActions(
                    listenFrom: { _, _ in following = true; model.vm.listenFrom(index: Int32(index)) },
                    scrollFrom: { surah, ayah in router.openScroll(surah: Int(surah), ayah: Int(ayah)) },
                    openTafsir: { surah, ayah in router.push(.tafsir(surah: surah, ayah: ayah, tafsirId: nil)) },
                    openSimilar: { surah, ayah in SimilarService.shared.open(surah: surah, ayah: ayah) },
                    checkFromHere: { _, _ in startRecall(at: index) },
                    readAloudFrom: { surah, ayah in readAlong.request(surah: surah, ayah: ayah) }))
            }
        case .appearance:
            AppearanceSheetContent(model: model, previewIndex: max(reading, 0), onView: chooseView, onOneByOne: { Track.tap("reader_one_by_one"); openOneByOne() })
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
            let dest = ReaderRouting.shared.goTo(surah: Int32(surah), ayah: Int32(ayah), withTranslation: model.vm.carriesTranslation)
            if let route = Route(dest: dest) { navigateAfterSheet { router.replaceTop(with: route) } }
        }
    }

    /// A pick in the «Aa» sheet: the text views change in place, «Страницы» leaves for the mushaf on the same ayah.
    private func chooseView(_ value: ReaderView) {
        model.vm.setView(value: value)
        if value == .pages { navigateAfterSheet { openPages() } }
    }

    /// «По одному аяту»: «Листать» opens on the ayah on the reading line (it is not a stored view).
    private func openOneByOne() {
        let ayah = max(Int(truncating: model.currentAyah.value), 1)
        navigateAfterSheet { router.openScroll(surah: Int(model.number), ayah: Int(ayah)) }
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
