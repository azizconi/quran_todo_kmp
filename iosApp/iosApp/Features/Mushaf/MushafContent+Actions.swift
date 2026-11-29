import ComposeApp
import SwiftUI

extension MushafContent {
    /// Reactions to state: page settled, sound, check, sheets.
    func reacted<V: View>(_ view: V, page: Int, playing: AyahRef?) -> some View {
        let check = model.check.value
        return view
            .onChange(of: current) { _, now in
                guard let now else { return }
                model.vm.onPageSettled(page: Int32(now))
                Task { await MushafPageService.shared.prefetch([now + 1, now - 1, now + 2, now - 2]) }
            }
            .onChange(of: playing) { _, now in followSound(now) }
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
                // The audio and the voice never run together: sound that starts ends the listening.
                if on, readAlong.isActive { readAlong.stop() }
            }
            .onChange(of: scenePhase) { _, phase in if phase == .background { readAlong.stop() } }
            .onDisappear { IdleLock.set(false, owner: model); readAlong.stop() }
            .readAlongHost(readAlong)
            .task(id: flash) {
                guard flash != nil else { return }
                try? await Task.sleep(nanoseconds: 1_500_000_000)
                withQhAnimation(QhMotion.gentle) { flash = nil }
            }
            .task {
                model.vm.onPageSettled(page: Int32(initial))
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
                MushafAppearanceSheet(onView: chooseView, onOneByOne: openOneByOne)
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

    func pager(page: Int, playing: AyahRef?) -> some View {
        GeometryReader { proxy in
            // In focus the bars, the status bar and the mini player are gone, and the page takes the freed room.
            let focused = !chrome && model.check.value == nil
            let topInset = focused ? max(proxy.safeAreaInsets.top, 24) + 4 : max(proxy.safeAreaInsets.top, 100)
            let reserve: CGFloat = focused ? max(proxy.safeAreaInsets.bottom, 12) + 22
                : 64 + (model.check.value != nil || model.player.mini.value != nil ? 88 : 0) + (readAlong.state != .idle ? 130 : 0)
            ScrollView(.horizontal, showsIndicators: false) {
                LazyHStack(spacing: 0) {
                    ForEach(1...total, id: \.self) { n in
                        MushafPageView(
                            page: n, model: model, selected: selected, playing: playing, flash: flash,
                            looks: model.looks(page: n), top: topInset, bottom: reserve,
                            active: abs(n - page) <= 1, zoom: n == page ? zoom : 1,
                            onTap: { ref in tapAyah(ref) },
                            zoomEnabled: zoomOn,
                            onDouble: { point, size in doubleTap(at: point, size: size) },
                            onPinch: { state, scale, start, now, size in pinch(state, scale: scale, start: start, now: now, size: size) },
                            onPan: { state, move, size in pan(state, translation: move, size: size, page: n) },
                            onLong: { ref in tapAyah(ref) },
                            onBlank: { setChrome(!chrome) },
                            onOpenText: {
                                let first = MushafPages.shared.firstAyahOf(page: Int32(n))
                                router.replaceTop(with: .reader(Int(first.surah), ayah: Int(first.ayah), origin: "pages"))
                            }
                        )
                        .containerRelativeFrame(.horizontal)
                        .scaleEffect(n == page && zoomOn ? zoom : 1)
                        .offset(n == page && zoomOn ? pan : .zero)
                        .zIndex(n == page ? 1 : 0)
                        .id(n)
                    }
                }
                .scrollTargetLayout()
            }
            .scrollTargetBehavior(.paging)
            .scrollPosition(id: $current, anchor: .center)
            // A zoomed page is moved by one finger; the pages turn again at 1x, or by pulling past the edge of the page.
            .scrollDisabled(zoom > 1)
            .onAppear { pageSize = proxy.size }
            .onChange(of: proxy.size) { _, size in pageSize = size }
            .environment(\.layoutDirection, .rightToLeft)
            .simultaneousGesture(DragGesture(minimumDistance: 12).onChanged { _ in lastManualTurn = Date() })
            // A zoomed page is panned by the page itself (TouchCatcher); the pages turn at 1x, or by pulling past the edge.
            .mask(alignment: .top) {
                // The zoom control sits under the page; a zoomed page ends above it.
                Rectangle().frame(height: max(proxy.size.height - (zoomOn && chrome && zoom > 1.01 && model.check.value == nil ? reserve - 6 : 0), 1))
            }
            .overlay(alignment: .bottomTrailing) {
                // "More room" sits on the page-number line, so the bar keeps its title.
                if chrome && model.check.value == nil {
                    Button { setChrome(false, hint: true) } label: {
                        Image(systemName: "arrow.up.left.and.arrow.down.right").font(.system(size: 15, weight: .medium))
                            .foregroundStyle(qh.colors.inkTertiary).frame(width: 44, height: 44)
                    }
                    .accessibilityLabel(copy.mushaf.focusAction)
                    .padding(.trailing, 12).padding(.bottom, reserve - 38)
                    .transition(.opacity)
                }
            }
            .ignoresSafeArea()
        }
    }

    /// Shows or hides the bars; hiding them is focus, remembered for the next visit.
    func setChrome(_ on: Bool, hint: Bool = false) {
        withQhAnimation(QhMotion.gentle) { chrome = on }
        focusHint = hint && !on
        IosUi.shared.uiPrefs.setMushafFocus(value: !on)
    }

    func tapAyah(_ ref: AyahRef) {
        QhHaptics.shared.perform(.step)
        selected = ref
        sheet = ref
    }

    /// The page follows the sound; not within five seconds of a manual turn.
    func followSound(_ playing: AyahRef?) {
        guard let playing, model.check.value == nil, Date().timeIntervalSince(lastManualTurn) > 5 else { return }
        let target = Int(MushafPages.shared.pageOf(surah: Int32(playing.surah), ayah: Int32(playing.ayah)))
        if target != (current ?? initial) { withQhAnimation(.smooth(duration: 0.4)) { current = target } }
    }

    func startCheck(from ref: AyahRef?) {
        let page = current ?? initial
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
            checkFromHere: { _, _ in startCheck(from: ref) },
            readAloudFrom: { surah, ayah in readAlong.request(surah: surah, ayah: ayah) })
    }

    /// A pick in «Aa»: a text view goes to the text reader on the ayah in view; «Страницы» is the view that is already open.
    func chooseView(_ value: ReaderView) {
        let page = current ?? initial
        let first = MushafPages.shared.firstAyahOf(page: Int32(page))
        let ref = selected ?? AyahRef(Int(first.surah), Int(first.ayah))
        IosUi.shared.uiPrefs.setReaderView(value: value, source: AnalyticsValues.shared.SOURCE_READER)
        appearanceSheet = false
        guard value != .pages else { return }
        router.replaceTop(with: .reader(ref.surah, ayah: ref.ayah, origin: "pages"))
    }

    /// «По одному аяту»: «Листать» opens on the ayah that is selected or the first one of the page.
    func openOneByOne() {
        let page = current ?? initial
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

    /// How far a page of `size` zoomed by `zoom` may be moved from the middle (so its edge never goes past the edge of the screen).
    func maxPan(_ size: CGSize, zoom: CGFloat) -> CGSize {
        CGSize(width: size.width * (zoom - 1) / 2, height: size.height * (zoom - 1) / 2)
    }

    func clampedPan(_ value: CGSize, size: CGSize, zoom: CGFloat) -> CGSize {
        let limit = maxPan(size, zoom: zoom)
        return CGSize(width: min(max(value.width, -limit.width), limit.width), height: min(max(value.height, -limit.height), limit.height))
    }

    /// Sets the zoom (1...4); the page keeps inside the screen (`size` is the screen, the last measured one when left out).
    func setZoom(_ value: CGFloat, size: CGSize? = nil, animated: Bool = false) {
        let next = min(max(value, 1), 4)
        let known = size ?? (pageSize == .zero ? nil : pageSize)
        let apply = {
            zoom = next
            pan = next == 1 ? .zero : (known.map { clampedPan(pan, size: $0, zoom: next) } ?? pan)
            panBase = pan
        }
        if animated { withQhAnimation(QhMotion.snappy) { apply() } } else { apply() }
        if animated || next == 1 { zoomBase = next }
    }

    /// The «Масштаб» switch of the «...» menu; off puts the page back to 1x.
    func setZoomOn(_ on: Bool) {
        zoomOn = on
        IosUi.shared.uiPrefs.setMushafZoomOn(value: on)
        if !on { setZoom(1, animated: true) }
    }

    /// The «+» and «−» buttons: the next step of 1, 1.5, 2, 3, 4 up or down.
    func stepZoom(_ direction: Int) {
        let steps = Self.zoomSteps
        let next: CGFloat
        if direction > 0 { next = steps.first { $0 > zoom + 0.01 } ?? steps.last! } else { next = steps.last { $0 < zoom - 0.01 } ?? steps.first! }
        setZoom(next, animated: true)
    }

    /// A double tap: 2x around the tap, and back to 1x when it was already zoomed. `point` is from the middle of the screen.
    func doubleTap(at point: CGPoint, size: CGSize) {
        if zoom > 1 {
            setZoom(1, animated: true)
            return
        }
        let next: CGFloat = 2
        withQhAnimation(QhMotion.snappy) {
            zoom = next
            pan = clampedPan(CGSize(width: -point.x * (next - 1), height: -point.y * (next - 1)), size: size, zoom: next)
            panBase = pan
            zoomBase = next
        }
    }

    /// A pinch: the page stays under the fingers (`start` and `now` are from the middle of the screen).
    func pinch(_ state: UIGestureRecognizer.State, scale: CGFloat, start: CGPoint, now: CGPoint, size: CGSize) {
        switch state {
        case .began:
            zoomBase = zoom
            panBase = pan
        case .changed, .ended:
            let next = min(max(zoomBase * scale, 1), 4)
            let ratio = next / zoomBase
            let moved = CGSize(width: now.x - ratio * (start.x - panBase.width), height: now.y - ratio * (start.y - panBase.height))
            zoom = next
            pan = next == 1 ? .zero : clampedPan(moved, size: size, zoom: next)
            if state == .ended {
                if zoom < 1.08 { setZoom(1, animated: true) }
                zoomBase = zoom
                panBase = pan
            }
        case .cancelled, .failed:
            zoomBase = zoom
            panBase = pan
        default: break
        }
    }

    /// One finger on a zoomed page: it moves; pulled well past the edge it turns the page and keeps the zoom.
    func pan(_ state: UIGestureRecognizer.State, translation: CGSize, size: CGSize, page: Int) {
        let raw = CGSize(width: panBase.width + translation.width, height: panBase.height + translation.height)
        switch state {
        case .changed:
            lastManualTurn = Date()
            pan = clampedPan(raw, size: size, zoom: zoom)
        case .ended:
            let limit = maxPan(size, zoom: zoom)
            let over = raw.width - (raw.width > 0 ? limit.width : -limit.width)
            if abs(raw.width) > limit.width, abs(over) > 70 {
                // The pages run right to left: pulling the page to the right shows the next one on its left.
                let target = page + (raw.width > 0 ? 1 : -1)
                if (1...total).contains(target) {
                    withQhAnimation(QhMotion.gentle) {
                        current = target
                        pan = CGSize(width: raw.width > 0 ? -limit.width : limit.width, height: pan.height)
                    }
                }
            }
            pan = clampedPan(pan, size: size, zoom: zoom)
            panBase = pan
        case .cancelled, .failed:
            panBase = pan
        default: break
        }
    }

    func nextSurahReadAlong() {
        let next = readAlong.surah + 1
        readAlong.stop()
        router.openReader(next, origin: "follow", readAlong: true)
    }
}
