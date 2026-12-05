import ComposeApp
import SwiftUI

extension MushafContent {
    /// Reactions to state: page settled, sound, check, sheets.
    func reacted<V: View>(_ view: V, page: Int, playing: AyahRef?, spread: Bool) -> some View {
        let check = model.check.value
        return view
            .onChange(of: page) { _, now in
                model.vm.onPageSettled(page: Int32(now))
                // The new page opens at 1x (the one left behind is put back to 1x by its scroll view).
                if zoom != 1 { zoom = 1 }
                Task { await MushafPageService.shared.prefetch([now + 1, now - 1, now + 2, now - 2] + (spread ? [now + 3, now - 3] : [])) }
            }
            .onChange(of: spread, initial: true) { old, now in
                // Turning back to one page keeps the page that was in view.
                if old, !now { current = pageInView(spread: true) }
                spreadOn = now
                if zoom != 1 { zoom = 1 }
            }
            .onChange(of: playing) { _, now in
                followSound(now)
                // «Послушать» plays that one ayah: when the sound moves on, it stops.
                if let one = listenOne {
                    if now == nil { listenOne = nil } else if now != one { listenOne = nil; IosUi.shared.playback.stop() }
                }
            }
            .onChange(of: memory.currentPage) { _, now in followMemory(now) }
            .onChange(of: sheet) { _, now in if now == nil { withQhAnimation(QhMotion.gentle) { selected = nil } } }
            .onChange(of: check?.finished) { _, finished in
                if finished == true {
                    // The grade follows from the answers (the same rule as the lesson): no sheet, the result is written at once.
                    DispatchQueue.main.asyncAfter(deadline: .now() + (QhMotion.reduced ? 0 : 0.48)) {
                        if let done = model.check.value, done.finished { model.vm.finishCheck(grade: done.suggestedGrade, hard: done.hardAyahs) }
                    }
                }
            }
            .onChange(of: model.anything.value.boolValue) { _, on in
                IdleLock.set(on || ReadingPrefs.shared.keepScreenOn, owner: model)
                // The audio and the voice never run together: sound that really starts (an ayah is playing) ends the listening. A change of
                // the state of the player around the start of the voice (it stops the player first) or a pause is not that.
                guard on, model.playing.value != nil, readAlong.state != .preparing, memory.state != .preparing else { return }
                if readAlong.isActive { readAlong.stop() }
                // The result of «По памяти» stays up while one of its ayahs with a mistake is played.
                if memory.isOn, memory.state != .done { memory.stop() }
            }
            // One voice session at a time is `VoiceExclusive`; the screen only tidies up after them.
            .onChange(of: memory.isOn) { _, on in if on { selected = nil } }
            .onChange(of: memory.isOn || readAlong.isActive) { _, on in if !on { listenExpanded = false } }
            .onChange(of: scenePhase) { _, phase in if phase == .background { readAlong.stop(); memory.stop() } }
            .onDisappear { IdleLock.set(false, owner: model); readAlong.stop(); memory.stop() }
            .readAlongHost(readAlong)
            .memoryRecitalHost(memory)
            .task {
                memory.saver = { pass, done in model.vm.saveMemory(pass: pass, onDone: { done($0) }) }
            }
            .task(id: flash) {
                guard flash != nil else { return }
                try? await Task.sleep(nanoseconds: 1_500_000_000)
                withQhAnimation(QhMotion.gentle) { flash = nil }
            }
            .task {
                model.vm.onPageSettled(page: Int32(initial))
                #if DEBUG
                // DEBUG screenshots: `-qhDemoState memory` starts «По памяти» (a frozen picture, see `MemoryRecital`) on the opened page.
                if DemoState.isOn(.memory) { try? await Task.sleep(for: .milliseconds(800)); startMemory(page: initial, from: nil, end: .page) }
                #endif
                // «По памяти» of the lesson card: the passage's range starts at once (the limit sheet comes first, as from the menu).
                if let launch = router.pendingMemory {
                    router.pendingMemory = nil
                    startMemory(from: launch.from, last: launch.last)
                }
                // The link `quranhifz://follow/S/A` opened the pages: the voice starts from that ayah.
                if let request = router.pendingReadAlong {
                    router.pendingReadAlong = nil
                    readAlong.request(surah: request.surah, ayah: request.ayah)
                }
            }
            .sheet(item: Binding(get: { sheet.map { MushafSheetKey(ref: $0) } }, set: { if $0 == nil { sheet = nil; selected = nil } })) { key in
                AyahSheet(surah: key.ref.surah, ayah: key.ref.ayah, actions: ayahActions(for: key.ref))
            }
            .sheet(isPresented: $appearanceSheet) {
                MushafAppearanceSheet(onView: chooseView, onOneByOne: { Track.tap("mushaf_one_by_one"); openOneByOne() })
            }
            .sheet(isPresented: $fontPickerSheet) {
                MushafFontPickerSheet()
            }
            .onAppear {
                if IosUi.shared.uiPrefs.mushafPickerPending() {
                    IosUi.shared.uiPrefs.markMushafPickerShown()
                    fontPickerSheet = true
                }
            }
            .sheet(isPresented: $gotoSheet) {
                GoToSheetContent(surahs: goToRows(), currentSurah: Int(MushafPages.shared.firstAyahOf(page: Int32(page)).surah)) { surah, ayah in
                    let target = Int(MushafPages.shared.pageOf(surah: Int32(surah), ayah: Int32(ayah)))
                    withQhAnimation(QhMotion.gentle) { current = target; selected = AyahRef(surah, ayah); flash = AyahRef(surah, ayah) }
                }
            }
            .sheet(isPresented: Binding(get: { model.exitPrompt.value.boolValue }, set: { if !$0 { model.vm.dismissExitPrompt() } })) {
                MushafLeaveSheet(model: model)
            }
    }

    /// One printed page of the pager (the zoom host around it when zoom is on and a single page is shown).
    @ViewBuilder func pageCell(_ n: Int, page: Int, playing: AyahRef?, topInset: CGFloat, reserve: CGFloat, open: Bool, spread: Bool,
                  maxBlock: CGFloat = MushafLayout.maxBlock, zoomable: Bool = true) -> some View {
        let voiceWord: FollowWord? = followWord(page: n)
        let hintedOpen: Int = n == memory.currentPage ? memory.hintedOpen : 0
        let pageView = MushafPageView(
            page: n, model: model, selected: selected, playing: playing, flash: flash,
            looks: memory.looks(page: n) ?? model.looks(page: n),
            memoryCurrent: n == memory.currentPage ? memory.current?.ref : nil, memoryProgress: memory.currentProgress,
            memoryFlagged: memory.flagged(page: n),
            memoryHinted: memory.hinted(page: n), memoryHintedOpen: hintedOpen, followWord: voiceWord, memoryVeil: memory.veil,
            top: topInset, bottom: reserve, maxBlock: maxBlock, showsNumber: !open,
            onReadingRect: n == page ? { readingSpot.rect = $0 } : nil,
            active: spread ? abs((n - 1) / 2 - (page - 1) / 2) <= 1 : abs(n - page) <= 1,
            zoom: n == page && !spread ? zoom : 1,
            onTap: { ref in Track.tap("mushaf_tap_ayah"); tapAyah(ref) },
            zoomEnabled: zoomOn && !spread && zoomable,
            onDouble: { point in Track.tap("mushaf_double"); zoomBridge.toggle(at: point) },
            onLong: { ref in Track.tap("mushaf_long"); tapAyah(ref, sheet: true) },
            onBlank: { Track.tap("mushaf_blank"); setChrome(!chrome) },
            onOpenText: { Track.tap("mushaf_open_text");
                let first = MushafPages.shared.firstAyahOf(page: Int32(n))
                router.replaceTop(with: .reader(Int(first.surah), ayah: Int(first.ayah), origin: "pages"))
            }
        )
        Group {
            if zoomOn && !spread && zoomable {
                // Hosted outside this tree: it gets the values of the environment it reads by hand.
                MushafZoomHost(content: pageView.environment(\.qh, qh).environment(copy).environment(\.dynamicTypeSize, typeSize),
                               isCurrent: n == page, bridge: zoomBridge, onZoom: { scale in
                                   if abs(scale - zoom) > 0.05 { Track.gesture(scale > zoom ? "pinch_out" : "pinch_in", "mushaf_page") }
                                   zoom = scale
                               })
            } else {
                pageView
            }
        }
        .zIndex(n == page ? 1 : 0)
    }

    /// `mode` is the iPad view mode (nil: the pages as on a phone). A page that is not a spread is fitted to the room it has: one page and
    /// «Страница и смыслы» to the height, «Крупно» to the width (it scrolls). `panelBelow`: the bottom panel is not over this pager.
    func pager(page: Int, playing: AyahRef?, spread: Bool, mode: MushafViewMode? = nil, panelBelow: Bool = false) -> some View {
        GeometryReader { proxy in
            // In focus the bars, the status bar and the mini player are gone, and the page takes the freed room.
            let focused = !chrome && model.check.value == nil
            let topInset = focused ? max(proxy.safeAreaInsets.top, 24) + 4 : max(proxy.safeAreaInsets.top, 100)
            // Below the last line: the page number, and whatever panel is up (measured, so a taller panel never covers the text).
            // The listening pill fits in the room of the page number (which steps aside for it), so it does not shrink the page.
            let pill = pillListening
            let open = pill && listenExpanded
            let base: CGFloat = open ? max(focused ? max(proxy.safeAreaInsets.bottom, 12) + 22 : 64, FloatingListening.panelTop + 6)
                : focused ? max(proxy.safeAreaInsets.bottom, 12) + 22 : 64
            let reserve: CGFloat = panelHeight > 8 && !pill && !panelBelow ? max(base, panelHeight + proxy.safeAreaInsets.bottom + 30) : base
            let fullHeight = proxy.size.height + proxy.safeAreaInsets.top + proxy.safeAreaInsets.bottom
            let large = mode == .large
            let fitted = mode != nil && mode != .spread && !large
            // One page on an iPad grows with the height: a page is about 1.75 block widths tall (15 lines at 1.9 glyphs).
            let maxBlock: CGFloat = fitted ? max(MushafLayout.maxBlock, (fullHeight - topInset - reserve) / 1.75) : MushafLayout.maxBlock
            // «Крупно»: the page as wide as the window (at most 1100), as tall as that makes it.
            let compact = model.compact.value.boolValue, wide = model.fullWidth.value.boolValue
            let largeBlock = min(max(proxy.size.width - 2 * MushafLayout.sideMargin(compact: compact, fullWidth: wide), 1), 1100)
            let largeHeight = topInset + 15 * 2 * MushafLayout.glyphSize(block: largeBlock, compact: compact) + reserve
            ScrollView(.horizontal, showsIndicators: false) {
                LazyHStack(spacing: 0) {
                    if spread {
                        // Spread k: printed page 2k+1 on the right, 2k+2 on the left; the next spread comes from the left, as in the book.
                        ForEach(0..<(total / 2), id: \.self) { k in
                            HStack(spacing: 0) {
                                pageCell(2 * k + 2, page: page, playing: playing, topInset: topInset, reserve: reserve, open: open, spread: true)
                                    .containerRelativeFrame(.horizontal, count: 2, spacing: 0)
                                pageCell(2 * k + 1, page: page, playing: playing, topInset: topInset, reserve: reserve, open: open, spread: true)
                                    .containerRelativeFrame(.horizontal, count: 2, spacing: 0)
                            }
                            .environment(\.layoutDirection, .leftToRight)
                            .overlay { Rectangle().fill(qh.colors.hairline).frame(width: 0.5).padding(.vertical, topInset).allowsHitTesting(false) }
                            .containerRelativeFrame(.horizontal)
                            .id(k)
                        }
                    } else if large {
                        ForEach(1...total, id: \.self) { n in
                            ScrollView(.vertical, showsIndicators: false) {
                                pageCell(n, page: page, playing: playing, topInset: topInset, reserve: reserve, open: open, spread: false,
                                         maxBlock: 1100, zoomable: false)
                                    .frame(height: max(largeHeight, fullHeight))
                            }
                            .containerRelativeFrame(.horizontal)
                            .id(n)
                        }
                    } else {
                        ForEach(1...total, id: \.self) { n in
                            pageCell(n, page: page, playing: playing, topInset: topInset, reserve: reserve, open: open, spread: false, maxBlock: maxBlock)
                                .containerRelativeFrame(.horizontal)
                                .id(n)
                        }
                    }
                }
                .scrollTargetLayout()
            }
            .scrollTargetBehavior(.paging)
            .scrollPosition(id: spread ? spreadPosition : $current, anchor: .center)
            .environment(\.layoutDirection, .rightToLeft)
            .simultaneousGesture(DragGesture(minimumDistance: 12).onChanged { _ in lastManualTurn = Date() }.onEnded { v in
                if abs(v.translation.width) > 60, abs(v.translation.width) > abs(v.translation.height) * 1.5 {
                    Track.gesture(v.translation.width < 0 ? "swipe_left" : "swipe_right", "mushaf_page")
                }
            })
            // A zoomed page pans in its own scroll view; at its edge the swipe goes on to the next page (as in Photos).
            .mask(alignment: .top) {
                // The zoom control sits under the page; a zoomed page ends above it. The pager ignores the safe area, so the mask is the
                // whole screen tall (the reader's own height would cut the last lines of every page).
                let full = fullHeight
                Rectangle().frame(height: max(full - (zoomOn && chrome && zoom > 1.01 && model.check.value == nil ? reserve - 6 : 0), 1))
            }
            .overlay(alignment: .bottomTrailing) {
                // "More room" sits on the page-number line, so the bar keeps its title.
                if chrome && model.check.value == nil && !open {
                    Button { Track.tap("mushaf_set_chrome"); setChrome(false, hint: true) } label: {
                        Image(systemName: "arrow.up.left.and.arrow.down.right").font(.system(size: 15, weight: .medium))
                            .foregroundStyle(qh.colors.inkTertiary).frame(width: 44, height: 44)
                    }
                    .accessibilityLabel(copy.mushaf.focusAction)
                    .padding(.trailing, 12).padding(.bottom, reserve - 38)
                    .transition(.opacity)
                }
            }
            .ignoresSafeArea(edges: bleedEdges)
        }
    }

    /// The pager of spreads reads and writes the page in view as the index of its spread (a swipe lands on the right page of the new one).
    var spreadPosition: Binding<Int?> {
        Binding(
            get: { ((current ?? initial) - 1) / 2 },
            set: { k in
                guard let k, ((current ?? initial) - 1) / 2 != k else { return }
                current = 2 * k + 1
            })
    }

    /// Shows or hides the bars; hiding them is focus, remembered for the next visit.
    func setChrome(_ on: Bool, hint: Bool = false) {
        withQhAnimation(QhMotion.gentle) { chrome = on }
        focusHint = hint && !on
        IosUi.shared.uiPrefs.setMushafFocus(value: !on)
    }

    /// A tap picks the ayah. With a pane beside the page the pane shows its meaning, so the sheet opens only on a long press (`sheet`).
    func tapAyah(_ ref: AyahRef, sheet openSheet: Bool = false) {
        // The result of «По памяти»: an ayah with a mistake is played (never while the microphone listens).
        if memory.isOn, memory.state == .done, !memory.mistakes(ref).isEmpty { listenMistake(ref); return }
        QhHaptics.shared.perform(.step)
        selected = ref
        if viewMode?.hasPane != true || openSheet { sheet = ref }
    }

    /// The page follows the sound or the voice; not within five seconds of a manual turn: when that time is not over, the turn is tried
    /// again when it is (the sound or the voice may well have stayed on that ayah).
    func followSound(_ playing: AyahRef?) {
        guard let playing, model.check.value == nil else { return }
        let waited = Date().timeIntervalSince(lastManualTurn)
        guard waited > 5 else {
            let wait = 5.05 - waited
            Task {
                try? await Task.sleep(nanoseconds: UInt64(wait * 1_000_000_000))
                if playingRef == playing { followSound(playing) }
            }
            return
        }
        let target = Int(MushafPages.shared.pageOf(surah: Int32(playing.surah), ayah: Int32(playing.ayah)))
        if target != (current ?? initial) { withQhAnimation(.smooth(duration: 0.4)) { current = target } }
    }

    /// The word the voice is on in the ayah being read along (for the highlight on `page`): the word index scaled to the words the page
    /// draws for that ayah (the same count in practice).
    func followWord(page n: Int) -> FollowWord? {
        guard readAlong.state == .listening, !readAlong.locating, model.playing.value == nil, readAlong.ayahWords > 0 else { return nil }
        let ref = AyahRef(readAlong.surah, readAlong.ayah)
        // An ayah starts on its page and may run on to the next one.
        let start = Int(MushafPages.shared.pageOf(surah: Int32(ref.surah), ayah: Int32(ref.ayah)))
        guard start == n || start == n - 1 else { return nil }
        return FollowWord(ref: ref, index: readAlong.wordInAyah, of: readAlong.ayahWords)
    }

    /// «По памяти»: the pager turns to the page that shows the ayah being read; not within five seconds of a manual turn.
    func followMemory(_ page: Int?) {
        guard let page, memory.isOn, Date().timeIntervalSince(lastManualTurn) > 5 else { return }
        if page != (current ?? initial) { withQhAnimation(.smooth(duration: 0.4)) { current = page } }
    }

    /// «Послушать»: that one ayah with the current reciter, the page turns to it. Only when the session is done.
    func listenMistake(_ ref: AyahRef) {
        guard memory.state == .done else { return }
        Track.tap("memory_listen")
        QhHaptics.shared.perform(.step)
        lastManualTurn = .distantPast
        listenOne = ref
        // One ayah once, nothing saved (shared with Android).
        model.vm.listenOnce(key: ref.kotlin)
    }

    /// «Повторить трудные»: Hifz+ starts a session over only those ayahs (the pager goes to the first), a free user sees the paywall.
    func repeatHard(_ refs: [AyahRef]) {
        guard let hard = memory.hardRequest(), let first = hard.first else { return }
        IosUi.shared.playback.stop()
        lastManualTurn = .distantPast
        memory.loader = { p in await memoryWords(page: p) }
        let page = MemoryRecital.page(of: first)
        withQhAnimation(.smooth(duration: 0.4)) { current = page }
        Task {
            let texts = await memoryWords(page: page)
            memory.request(.init(page: page, from: nil, end: memory.end, texts: texts, only: hard))
        }
    }

    func startCheck(from ref: AyahRef?) {
        let page = pageInView(spread: spreadOn)
        Task {
            guard let data = await MushafPageService.shared.load(page) else { return }
            sheet = nil
            model.vm.startCheck(page: data.page, from: (ref ?? selected)?.kotlin)
        }
    }

    func listen(page: Int) {
        Task {
            let data = await MushafPageService.shared.load(page)
            model.vm.playPage(page: data?.page, from: selected?.kotlin)
        }
    }

    /// What the one ayah sheet asks of the pages: the sound from that ayah, «Листать», the tafsir, the similar ayahs, the check of the page.
    func ayahActions(for ref: AyahRef) -> AyahSheetActions {
        AyahSheetActions(
            listenFrom: { _, _ in model.vm.listenFrom(key: ref.kotlin) },
            scrollFrom: { surah, ayah in router.openScroll(surah: Int(surah), ayah: Int(ayah)) },
            openTafsir: { surah, ayah in router.push(.tafsir(surah: surah, ayah: ayah, tafsirId: nil)) },
            openSimilar: { surah, ayah in SimilarService.shared.open(surah: surah, ayah: ayah) },
            checkFromHere: { _, _ in
                // One mode: with the voice offered, «отсюда» is «По памяти» to the end of the surah; else the tap check.
                if memory.isOffered { startMemory(page: MemoryRecital.page(of: ref), from: ref, end: .surah) } else { startCheck(from: ref) }
            },
            checkFromHereIsMemory: memory.isOffered,
            // The ayah chosen by hand is where the session starts; the person picks how far it goes (page, surah, juz).
            memoryFromHere: memory.isOffered ? { surah, ayah, end in
                startMemory(page: MemoryRecital.page(of: ref), from: AyahRef(surah, ayah), end: end)
            } : nil,
            readAloudFrom: { surah, ayah in readAlong.request(surah: surah, ayah: ayah) })
    }

    /// A pick in «Aa»: a text view goes to the text reader on the ayah in view; «Страницы» is the view that is already open.
    func chooseView(_ value: ReaderView) {
        let page = pageInView(spread: spreadOn)
        let first = MushafPages.shared.firstAyahOf(page: Int32(page))
        let ref = selected ?? AyahRef(Int(first.surah), Int(first.ayah))
        IosUi.shared.uiPrefs.setReaderView(value: value, source: AnalyticsValues.shared.SOURCE_READER)
        appearanceSheet = false
        guard value != .pages else { return }
        router.replaceTop(with: .reader(ref.surah, ayah: ref.ayah, origin: "pages"))
    }

    /// «По одному аяту»: «Листать» opens on the ayah that is selected or the first one of the page.
    func openOneByOne() {
        let page = pageInView(spread: spreadOn)
        let first = MushafPages.shared.firstAyahOf(page: Int32(page))
        let ref = selected ?? AyahRef(Int(first.surah), Int(first.ayah))
        appearanceSheet = false
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.35) { router.openScroll(surah: Int(ref.surah), ayah: Int(ref.ayah)) }
    }

    func goToRows() -> [GoToSurahRow] {
        (1...114).map { n in GoToSurahRow(number: n, name: model.name(n), alternatives: [], arabic: model.arabic(n)) }
    }

}

// MARK: - Zoom

extension MushafContent {
    static let zoomSteps: [CGFloat] = [1, 1.5, 2, 3, 4]

    /// Sets the zoom of the page in view (1...4).
    func setZoom(_ value: CGFloat, animated: Bool = false) {
        let next = min(max(value, 1), 4)
        zoomBridge.set(next, animated: animated)
        zoom = next
    }

    /// The «Масштаб» switch of the «...» menu; off puts the page back to 1x.
    func setZoomOn(_ on: Bool) {
        if !on { setZoom(1) }
        zoomOn = on
        IosUi.shared.uiPrefs.setMushafZoomOn(value: on)
    }

    /// The «+» and «−» buttons: the next step of 1, 1.5, 2, 3, 4 up or down.
    func stepZoom(_ direction: Int) {
        let steps = Self.zoomSteps
        let next: CGFloat
        if direction > 0 { next = steps.first { $0 > zoom + 0.01 } ?? steps.last! } else { next = steps.last { $0 < zoom - 0.01 } ?? steps.first! }
        setZoom(next, animated: true)
    }

    /// «По памяти» from `from` (or the first ayah of `page`) to the chosen end. The Arabic words of the start page name the wrong ones;
    /// those of the other pages of the passage come in the background (`MemoryRecital`).
    func startMemory(page: Int, from: AyahRef?, end: MemoryEnd) {
        // The start is the selected ayah when it is on this page, else the first ayah of the page.
        let start = from.flatMap { MemoryRecital.page(of: $0) == page ? $0 : nil }
        memory.loader = { p in await memoryWords(page: p) }
        Task {
            let texts = await memoryWords(page: page)
            memory.request(.init(page: page, from: start, end: end, texts: texts))
        }
    }

    /// «По памяти» on an exact passage `from`...`last` (the lesson's): the pager is on the page of `from`.
    func startMemory(from: AyahRef, last: AyahRef) {
        let page = MemoryRecital.page(of: from)
        memory.loader = { p in await memoryWords(page: p) }
        Task {
            let texts = await memoryWords(page: page)
            memory.request(.init(page: page, from: from, end: .page, texts: texts, last: last))
        }
    }

    /// The Arabic words of the ayahs that start on `page`, by ayah.
    func memoryWords(page: Int) async -> [AyahRef: [String]] {
        var texts: [AyahRef: [String]] = [:]
        if let data = await MushafPageService.shared.load(page) {
            for (k, v) in model.vm.wordTexts(page: data.page) { texts[AyahRef(k)] = v }
        }
        return texts
    }

    /// «Дальше» of the result: the next passage of the same end type, from the ayah after this one (the pager follows by itself).
    func continueMemory() {
        guard let from = memory.next else { return }
        lastManualTurn = .distantPast
        startMemory(page: MemoryRecital.page(of: from), from: from, end: memory.end)
    }

    func nextSurahReadAlong() {
        let next = readAlong.surah + 1
        readAlong.stop()
        router.openReader(next, origin: "follow", readAlong: true)
    }
}
