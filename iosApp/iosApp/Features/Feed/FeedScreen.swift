import ComposeApp
import SwiftUI

/// «Листать» (the former «Смыслы: аят за аятом»): one ayah per screen, translation first; the pages go vertically, one after the other,
/// with an end page after every surah. It reads and writes the one place of reading (the same as «Читать» and «Страницы»).
///
/// - The glass pill at the top («Аль-Бакара · 255 ▾») opens the picker of the surah and the ayah; «⋯» has the Arabic text, the text size
///   and «Открыть в чтении»; the thin scale at the right shows how far the surah is read, a tap says «Аят 255 из 286 · джуз 3».
/// - A column of three round buttons with names at the right edge, centred: «Слушать», «Сохранить», «Поделиться»; the scale of the
///   surah at the edge can be dragged to go to any ayah.
/// - Gestures: a swipe turns the page (a selection tick when it came to rest); a double tap draws the bookmark with a pen; a long press
///   shows the card of «Поделиться»; a tap hides or shows the chrome.
/// - The first time a chip says «Листайте вверх» (nothing of the next ayah looks out: a page fills the screen).
/// - «Слушать» reads from this ayah to the end of the surah and the screen turns the pages by itself, also with the screen locked.
///
/// Presented as a full screen cover (`router.feed`); `onOpenReader` closes it first.
struct FeedScreen: View {
    let request: FeedRequest
    let onClose: () -> Void
    let onOpenReader: (Int, Int) -> Void

    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(\.accessibilityVoiceOverEnabled) private var voiceOver
    @Environment(Copy.self) private var copy
    @LazyModel private var model = FeedModel()
    /// The page of the pager (0-based over `ScrollPages.COUNT`).
    @State private var position: Int?
    @State private var spot = PagerSpot()
    @State private var chromeVisible = true
    @State private var scrolling = false
    @State private var settledPage: Int?
    @State private var followSound = false
    @State private var bounceTrigger = 0
    @State private var penTrigger = 0
    @State private var sharing: ScrollShareTarget?
    @State private var wallpaper: WallpaperRequest?
    @State private var notice: String?

    private var face: QhQuranFace { ReadingPrefs.shared.face }

    init(request: FeedRequest = FeedRequest(surah: nil, ayah: nil), onClose: @escaping () -> Void,
         onOpenReader: @escaping (Int, Int) -> Void) {
        self.request = request
        self.onClose = onClose
        self.onOpenReader = onOpenReader
        // The first page is known before the first frame: a link's ayah, or the one place of reading, or 1:1.
        _position = State(initialValue: FeedModel.startPage(request))
    }

    private var pageCount: Int { Int(ScrollPages.shared.COUNT) }
    private var current: Int { position ?? Int(model.ui.value.page) }
    private var showChrome: Bool { chromeVisible || voiceOver }
    /// The air under the text and the chips at the foot (the page fills the screen; the buttons stand at the right edge).
    private var barSpace: CGFloat { 16 }

    var body: some View {
        let ui = model.ui.value
        let t = copy.feed
        let r = copy.reading
        ZStack {
            QhPaperBackground()
            GeometryReader { geo in
                pager(ui, t, insets: geo.safeAreaInsets)
                    .ignoresSafeArea()
            }
            if showChrome {
                chrome(ui, t, r)
            }
            BookmarkPen(bookmarked: ui.bookmarked, drawTrigger: penTrigger)
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topTrailing)
                .padding(.top, showChrome ? 76 : 12).padding(.trailing, QhSpacing.x6)
            if let notice {
                Text(notice).qhText({ $0.callout.weight("SemiBold") }, color: { $0.onPrimary })
                    .padding(.horizontal, QhSpacing.x4).padding(.vertical, QhSpacing.x3)
                    .background(qh.colors.ink.opacity(0.92), in: Capsule())
                    .frame(maxHeight: .infinity, alignment: .bottom).padding(.bottom, barSpace + QhSpacing.x4).transition(.opacity)
            }
        }
        .qhReadingSurface()
        .modifier(FeedZoomCover())
        .onAppear {
            model.setLanguage(copy.language)
            model.start(request)
            QhHaptics.shared.prepare()
        }
        .onChange(of: copy.language) { _, language in model.setLanguage(language) }
        .onChange(of: position) { _, page in
            guard let page else { return }
            model.onPagerPage(page)
        }
        // A jump (the picker, a far link) or a first page does not go through the scroll phases: once it stands still the page arrives.
        .task(id: position) {
            try? await Task.sleep(nanoseconds: settledPage == nil ? 350_000_000 : 450_000_000)
            guard !Task.isCancelled, !scrolling, let page = position, settledPage != page else { return }
            settledPage = page
        }
        // The sound turns the pages (the view model moves the page of the screen; a swipe by hand takes the lead back).
        .onChange(of: ui.page) { _, page in
            guard followSound, !scrolling, position != Int(page) else { return }
            withQhAnimation(QhMotion.arrive(0.6)) { position = Int(page) }
        }
        .onChange(of: ui.listening) { _, on in if on { followSound = true } }
        .task(id: ui.hintVisible) {
            // The first time only: the peek of the next ayah jumps once (motion 15).
            guard ui.hintVisible, !reduced else { return }
            try? await Task.sleep(nanoseconds: 800_000_000)
            if !Task.isCancelled { bounceTrigger += 1 }
        }
        .onDisappear { model.clear() }
        .sheet(isPresented: Binding(get: { ui.picking }, set: { if !$0 { model.vm.closePicker() } })) {
            ScrollPickerSheet(
                surahNames: ui.surahNames, currentSurah: Int(ui.place.surah), currentAyah: Int(ui.place.ayah),
                resumeIndex: ui.resumeIndex.map { $0.intValue }
            ) { surah, ayah in jump(surah, ayah) }
        }
        .sheet(item: $sharing) { target in
            ScrollShareSheet(target: target) { wallpaper = WallpaperRequest(surah: target.surah, ayah: target.ayah) }
        }
        .fullScreenCover(item: $wallpaper) { WallpaperScreen(request: $0) }
    }

    // MARK: Pager

    private func pager(_ ui: FeedUi, _ t: FeedCopy, insets: EdgeInsets) -> some View {
        let prefs = ReadingPrefs.shared
        let arabicSize = CGFloat(max(prefs.size, ReadingPrefs.minSize)) * 0.7
        let translationSize = CGFloat(prefs.translationSize) * 1.35
        return ScrollViewReader { proxy in ScrollView(.vertical) {
            LazyVStack(spacing: 0) {
                ForEach(0..<pageCount, id: \.self) { page in
                    pageView(page, ui, t, insets: insets, arabicSize: arabicSize, translationSize: translationSize)
                        .containerRelativeFrame(.vertical)
                        .id(page)
                }
            }
            .scrollTargetLayout()
        }
        .scrollTargetBehavior(.paging)
        .scrollPosition(id: $position, anchor: .top)
        .scrollIndicators(.hidden)
        .onScrollGeometryChange(for: CGFloat.self) { g in
            g.containerSize.height > 0 ? (g.contentOffset.y + g.contentInsets.top) / g.containerSize.height : 0
        } action: { _, page in spot.page = page }
        .onScrollPhaseChange { _, phase in
            let moving = phase != .idle
            if moving && !scrolling {
                // The person took the pages: the sound no longer drags the screen, the hint has done its job.
                followSound = false
                model.vm.hintDone()
            }
            if !moving, scrolling, let now = position, now != settledPage {
                // «Выбор» when the page came to rest, not during the gesture.
                QhHaptics.shared.perform(.segment)
            }
            if !moving { settledPage = position }
            scrolling = moving
        }
        .task {
            // A far jump into the lazy stack lands between two pages while the full screen cover is still sliding in (the pages
            // are measured against a frame that is not final yet). Snap to the page again once the cover is in place.
            for delay in [0.05, 0.4] {
                try? await Task.sleep(nanoseconds: UInt64(delay * 1_000_000_000))
                guard !Task.isCancelled, !scrolling, let page = position else { return }
                var tx = Transaction()
                tx.disablesAnimations = true
                withTransaction(tx) { proxy.scrollTo(page, anchor: .top) }
            }
        }
        }
    }

    @ViewBuilder
    private func pageView(_ page: Int, _ ui: FeedUi, _ t: FeedCopy, insets safeInsets: EdgeInsets, arabicSize: CGFloat, translationSize: CGFloat) -> some View {
        // The pager fills the whole screen (paging measures against the full height), so the bars of the system come on top.
        let top: CGFloat = 76 + safeInsets.top
        let bottom = safeInsets.bottom
        Group {
            switch onEnum(of: ScrollPages.shared.itemAt(page: Int32(page))) {
            case .ayah(let item):
                let index = Int(item.index)
                let ayah = model.ayah(at: index)
                ScrollAyahPage(
                    ayah: ayah,
                    showArabic: ui.showArabic,
                    arabicSize: arabicSize,
                    translationSize: translationSize,
                    face: face,
                    failed: index == Int(ui.index) && ui.translationMissing && ayah == nil,
                    copy: t,
                    topInset: top,
                    bottomInset: barSpace + ScrollActionRow.size + 16 + (ui.hintVisible ? 48 : 0) + bottom,
                    onRetry: { Track.tap("feed_retry"); model.vm.retry() },
                    continuesLabel: copy.reading.ayahContinues,
                    onStepNext: { Track.tap("feed_step_next"); step(1) },
                    onStepPrevious: { Track.tap("feed_step_previous"); step(-1) }
                )
                .accessibilityAdjustableAction { direction in
                    switch direction {
                    case .increment: step(1)
                    case .decrement: step(-1)
                    @unknown default: break
                    }
                }
            case .surahEnd(let end):
                let surah = Int(end.surah)
                let names = ui.surahNames
                let name = names.first { Int($0.number) == surah }?.name ?? "\u{2116} \(surah)"
                let next = end.next.map { Int(truncating: $0) }
                let nextInfo = next.flatMap { n in names.first { Int($0.number) == n } }
                let nextName = nextInfo?.name ?? next.map { "\u{2116} \($0)" }
                ScrollSurahEndPage(
                    readLine: t.endRead(name: name),
                    nextArabic: nextInfo?.arabic,
                    nextLine: next.flatMap { n in nextName.map { t.endNextLine(name: $0, count: HomeCopyKt.ayahCountLabel(n: QuranFacts.shared.ayahCount(surah: Int32(n)), language: copy.language)) } },
                    nextLabel: t.endNext,
                    khatmTitle: ui.khatmOfferPage.map { t.markKhatm(page: $0.int32Value) },
                    onKhatm: { Track.tap("feed_khatm"); markKhatm(t) },
                    onNext: { Track.tap("feed_next"); if let next { jump(next, 1) } },
                    topInset: top,
                    bottomInset: barSpace + ScrollActionRow.size + 16 + bottom
                )
                .accessibilityAdjustableAction { direction in
                    switch direction {
                    case .increment: step(1)
                    case .decrement: step(-1)
                    @unknown default: break
                    }
                }
            }
        }
        // A calm page change: the page that goes fades a little and gets a touch smaller, the one that comes fades in. No blur, no
        // parts rising one by one. Reduced motion: the fade only.
        .scrollTransition(.interactive, axis: .vertical) { view, phase in
            let a = abs(phase.value)
            return view
                .opacity(1 - a * 0.7)
                .scaleEffect(reduced ? 1 : 1 - 0.03 * a)
        }
        .contentShape(Rectangle())
        .onTapGesture(count: 2) { Track.gesture("double_tap", "feed_double_tap"); doubleTap() }
        .onTapGesture { Track.tap("feed_toggle_chrome"); toggleChrome() }
        .onLongPressGesture(minimumDuration: 0.5) { Track.gesture("long_press", "feed_page"); longPress() }
    }

    // MARK: Chrome

    @ViewBuilder
    private func chrome(_ ui: FeedUi, _ t: FeedCopy, _ r: ReadingCopy) -> some View {
        let place = ui.place
        VStack(spacing: 0) {
            ScrollTopBar(
                surahName: place.surahName, surah: Int(place.surah), ayah: Int(place.ayah), closeLabel: t.backToQuran, menuLabel: t.menu, pickHint: t.choosePlace,
                onClose: onClose, onPick: { Track.tap("feed_pick"); model.vm.openPicker() }
            ) { moreMenu(ui, r) }
            .padding(.top, QhSpacing.x2)
            Spacer(minLength: 0)
        }
        .transition(reduced ? .opacity : .opacity.combined(with: .offset(y: -12)))
        ScrollScale(
            surah: Int(place.surah),
            ayah: Int(ui.surahProgress.ayah),
            total: Int(ui.surahProgress.total),
            namedPage: Int(ScrollPages.shared.pageOfIndex(index: FeedMath.shared.indexOf(surah: place.surah, ayah: ui.surahProgress.ayah))),
            spot: spot,
            tip: r.ayahOf(ayah: ui.surahProgress.ayah, total: ui.surahProgress.total, juz: ui.surahProgress.juz),
            onStart: { Track.tap("feed_start"); QhHaptics.shared.perform(.longPress) },
            onTick: { Track.tap("feed_tick"); QhHaptics.shared.perform(.step) },
            onEnd: { target in Track.tap("feed_end"); if target != Int(ui.surahProgress.ayah) { jump(Int(place.surah), target) } }
        )
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .trailing)
        .padding(.top, 72).padding(.bottom, barSpace)
        .transition(.opacity)
        if ui.hintVisible {
            // The first time only (mockup ScrollFirst): a green chip «↑ Листайте вверх» at the foot of the page.
            HStack(spacing: 6) {
                Image(systemName: "arrow.up").qhIcon(13, weight: .bold)
                Text(r.scrollHint).qhText({ $0.callout.weight("SemiBold") }, color: { $0.onPrimaryContainer })
            }
            .foregroundStyle(qh.colors.onPrimaryContainer)
            .padding(.horizontal, QhSpacing.x3).padding(.vertical, QhSpacing.x2)
            .background(qh.colors.primaryContainer, in: Capsule())
            .frame(maxHeight: .infinity, alignment: .bottom)
            // Just above the row of actions.
            .padding(.bottom, barSpace + ScrollActionRow.size + 12)
            .transition(.opacity)
            .accessibilityHidden(true)
        }
        ScrollActionRow(
            listening: ui.listening, bookmarked: ui.bookmarked,
            listenLabel: ui.listening ? copy.reader.pause : r.scrollListen, saveLabel: ui.bookmarked ? ReaderText.saved(copy.language) : ReaderText.save(copy.language),
            shareLabel: r.scrollShare, enabled: true,
            onListen: { Track.tap("feed_listen"); listen(ui) }, onSave: { Track.tap("feed_save"); toggleBookmark(draw: true) }, onShare: { Track.tap("feed_share"); share() }
        )
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottom)
        .padding(.bottom, barSpace)
        // From below, a small slide with the fade (the top bar comes from above); reduced motion: fade only.
        .transition(reduced ? .opacity : .opacity.combined(with: .offset(y: 12)))
    }

    private func moreMenu(_ ui: FeedUi, _ r: ReadingCopy) -> some View {
        let prefs = ReadingPrefs.shared
        return Group {
            Button { Track.tap("feed_toggle_arabic"); model.vm.toggleArabic() } label: {
                if ui.showArabic { Label(r.scrollArabic, systemImage: "checkmark") } else { Text(r.scrollArabic) }
            }
            Menu(r.scrollTextSize) {
                Picker(r.scrollTextSize, selection: Track.bind(Binding(
                    get: { prefs.translationSize },
                    set: { IosUi.shared.uiPrefs.setTranslationTextSize(value: Int32($0)) }
                ), "feed_scroll_text_size")) {
                    ForEach(textSizes(including: prefs.translationSize), id: \.self) { Text("\($0)").tag($0) }
                }
            }
            Button {
                let place = ui.place
                onOpenReader(Int(place.surah), Int(place.ayah))
            } label: { Label(r.openInReader, systemImage: "book") }
        }
    }

    private func textSizes(including value: Int) -> [Int] {
        var sizes = Array(stride(from: ReadingPrefs.minTranslationSize, through: ReadingPrefs.maxTranslationSize, by: 3))
        if !sizes.contains(value) { sizes.append(value); sizes.sort() }
        return sizes
    }

    // MARK: Actions

    private func toggleChrome() {
        guard !voiceOver else { return }
        withQhAnimation(QhMotion.snappy) { chromeVisible.toggle() }
    }

    /// The double tap only ever adds: on a saved ayah the pen and «Успех» play again and nothing is removed (the bar button toggles).
    private func doubleTap() {
        guard model.current != nil else { return }
        if model.ui.value.bookmarked {
            QhHaptics.shared.perform(.success)
            penTrigger += 1
        } else {
            toggleBookmark(draw: true)
        }
    }

    private func toggleBookmark(draw: Bool) {
        guard model.current != nil else { return }
        if model.toggleBookmark() {
            QhHaptics.shared.perform(.success)
            if draw { penTrigger += 1 }
        }
    }

    private func longPress() {
        guard let ayah = model.current else { return }
        QhHaptics.shared.perform(.longPress)
        sharing = ScrollShareTarget(surah: Int(ayah.surah), ayah: Int(ayah.ayah))
    }

    private func share() {
        guard let ayah = model.current else { return }
        sharing = ScrollShareTarget(surah: Int(ayah.surah), ayah: Int(ayah.ayah))
    }

    private func listen(_ ui: FeedUi) {
        if ui.listening {
            model.vm.stopListening()
        } else {
            followSound = true
            model.vm.listenFromCurrent()
        }
    }

    private func step(_ delta: Int) {
        let next = min(max(current + delta, 0), pageCount - 1)
        withQhAnimation(QhMotion.arrive(0.6)) { position = next }
    }

    private func jump(_ surah: Int, _ ayah: Int) {
        model.vm.onPicked(surah: Int32(surah), ayah: Int32(ayah))
        let index = FeedMath.shared.indexOf(surah: Int32(surah), ayah: Int32(ayah))
        let page = Int(ScrollPages.shared.pageOfIndex(index: index))
        // A near page is scrolled to; a far one would fly through the whole lazy stack, so it is set at once and arrives on settle.
        if abs(page - current) <= 2 { withQhAnimation(QhMotion.arrive(0.6)) { position = page } } else { position = page }
    }

    private func markKhatm(_ t: FeedCopy) {
        Task {
            let ok = await model.markKhatm()
            say(ok ? t.khatmMarked : t.khatmFailed)
            if ok { QhHaptics.shared.perform(.success) }
        }
    }

    private func say(_ text: String) {
        withAnimation { notice = text }
        DispatchQueue.main.asyncAfter(deadline: .now() + 2.4) { withAnimation { notice = nil } }
    }
}


/// The zoom of the «Листать» cover out of its card on the Quran tab (mockup MotionZoom); nothing when motion is reduced.
private struct FeedZoomCover: ViewModifier {
    @Environment(\.qhZoomNamespace) private var namespace
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(Router.self) private var router

    @ViewBuilder func body(content: Content) -> some View {
        // Only a cover opened from the card has a source; from the reader, a link or the player it is the plain cover.
        if !reduced, let namespace, let id = router.feedZoomSource {
            content.navigationTransition(.zoom(sourceID: id, in: namespace))
        } else {
            content
        }
    }
}
