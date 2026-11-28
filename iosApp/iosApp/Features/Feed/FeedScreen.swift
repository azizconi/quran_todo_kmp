import ComposeApp
import SwiftUI

/// «Смыслы: аят за аятом» (the former translation feed): one ayah per screen, the pages go vertically.
///
/// The screen says where it is and what it can do, so it needs no explanation sheet:
/// - the title is a button with the surah name and, under it, the place («2:255 · джуз 3 · 12 %»); it opens the picker of the surah and
///   the ayah (the «Go to» sheet of the reader) and opens it at once for `request.pick`;
/// - the bar at the bottom has labelled actions: listen, the translation aloud (Hifz+), wallpaper, «in the text» (the reader);
/// - «⋯» has «mark the khatm up to page N», the Arabic text switch and «how it works» (the FeatureIntroSheet, never shown by itself);
/// - two buttons do what the swipe does.
///
/// It opens on the ayah of the request, or where the person stopped last time, or at 1:1 on a first use (`FeedViewModel.start`).
/// The translation aloud reads with the voice of the phone and goes on with the screen locked (audio session `.playback`, background
/// mode `audio`). Presented as a full screen cover (`router.feed`); `onOpenReader` closes it first.
struct FeedScreen: View {
    let request: FeedRequest
    let onClose: () -> Void
    let onOpenReader: (Int, Int) -> Void

    @Environment(\.qh) private var qh
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    @Environment(Copy.self) private var copy
    @State private var model = FeedModel()
    @State private var position: Int?
    @State private var speech = FeedSpeech()
    @State private var reading = false
    @State private var advancing = false
    @State private var readTask: Task<Void, Never>?
    @State private var showPaywall = false
    @State private var showHow = false
    @State private var wallpaper: WallpaperRequest?
    @State private var notice: String?
    private var store: HifzPlusStore { HifzPlusStore.shared }

    private var face: QhQuranFace { ReadingPrefs.shared.face }

    init(request: FeedRequest = FeedRequest(surah: nil, ayah: nil), onClose: @escaping () -> Void,
         onOpenReader: @escaping (Int, Int) -> Void) {
        self.request = request
        self.onClose = onClose
        self.onOpenReader = onOpenReader
        // The first page is known before the first frame: a link's ayah, or the saved place, or 1:1.
        let first: Int
        if let surah = request.surah {
            first = Int(FeedMath.shared.indexOf(surah: Int32(surah), ayah: Int32(request.ayah ?? 1)))
        } else {
            first = IosUi.shared.uiPrefs.feedIndex()?.intValue ?? 0
        }
        _position = State(initialValue: first)
    }

    var body: some View {
        let ui = model.ui.value
        let t = copy.feed
        NavigationStack {
            ZStack {
                QhPaperBackground()
                pager(ui, t)
                pageButtons(ui, t)
                if let notice {
                    Text(notice).qhText({ $0.callout.weight("SemiBold") }, color: { $0.onPrimary })
                        .padding(.horizontal, QhSpacing.x4).padding(.vertical, QhSpacing.x3)
                        .background(qh.colors.ink.opacity(0.92), in: Capsule())
                        .frame(maxHeight: .infinity, alignment: .bottom).padding(.bottom, QhSpacing.x4).transition(.opacity)
                }
            }
            .qhReadingSurface()
            .safeAreaInset(edge: .bottom, spacing: 0) { bottomBar(ui, t) }
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button { onClose() } label: { Image(systemName: "xmark") }
                        .accessibilityLabel(t.close)
                }
                ToolbarItem(placement: .principal) { titleButton(ui, t) }
                ToolbarItem(placement: .primaryAction) { moreMenu(ui, t) }
            }
        }
        .onAppear {
            model.setLanguage(copy.language)
            model.start(request)
            store.start()
            if position == nil { position = model.startIndex(request) }
        }
        .onChange(of: copy.language) { _, language in model.setLanguage(language) }
        .onChange(of: position) { _, value in
            guard let value else { return }
            model.onPage(value)
            // A scroll by hand while reading: the voice goes on with the page that is now in front.
            if reading && !advancing { speech.stop() }
        }
        .onDisappear {
            stopReading()
            model.clear()
        }
        .sheet(isPresented: Binding(get: { ui.picking }, set: { if !$0 { model.vm.closePicker() } })) {
            GoToSheetContent(surahs: goToSurahs(ui), currentSurah: Int(ui.place.surah)) { surah, ayah in jump(surah, ayah) }
        }
        .sheet(isPresented: $showHow) {
            let features = copy.s7Features
            FeatureIntroSheet(
                icon: "text.quote",
                title: features.title(id: FeatureId.meanings),
                oneLine: features.oneLine(id: FeatureId.meanings),
                steps: features.steps(id: FeatureId.meanings),
                startLabel: features.gotIt,
                onStart: { showHow = false }
            )
        }
        .fullScreenCover(isPresented: $showPaywall) { PaywallView() }
        .fullScreenCover(item: $wallpaper) { WallpaperScreen(request: $0) }
    }

    // MARK: Pager

    private func pager(_ ui: FeedUi, _ t: FeedCopy) -> some View {
        let prefs = ReadingPrefs.shared
        return ScrollView(.vertical) {
            LazyVStack(spacing: 0) {
                ForEach(0..<Int(FeedMath.shared.TOTAL), id: \.self) { index in
                    FeedPage(
                        ayah: model.ayah(at: index),
                        showArabic: ui.showArabic,
                        arabicSize: CGFloat(prefs.size),
                        translationSize: CGFloat(prefs.translationSize),
                        face: face,
                        failed: index == Int(ui.index) && ui.translationMissing && model.ayah(at: index) == nil,
                        copy: t,
                        onToggleArabic: { model.vm.toggleArabic() },
                        onRetry: { model.vm.retry() }
                    )
                    .containerRelativeFrame(.vertical)
                    .id(index)
                }
            }
            .scrollTargetLayout()
        }
        .scrollTargetBehavior(.paging)
        .scrollPosition(id: $position)
        .scrollIndicators(.hidden)
    }

    /// What the swipe does, as buttons.
    private func pageButtons(_ ui: FeedUi, _ t: FeedCopy) -> some View {
        VStack(spacing: 0) {
            stepButton("chevron.up", t.previousAyah, disabled: current <= 0) { step(-1) }
            stepButton("chevron.down", t.nextAyah, disabled: current >= Int(FeedMath.shared.TOTAL) - 1) { step(1) }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .trailing)
        .padding(.trailing, QhSpacing.x1)
    }

    private func stepButton(_ symbol: String, _ label: String, disabled: Bool, _ run: @escaping () -> Void) -> some View {
        Button(action: run) {
            Image(systemName: symbol).qhIcon(18, weight: .semibold, relativeTo: .body)
                .foregroundStyle(disabled ? qh.colors.inkTertiary : qh.colors.inkSecondary)
                .frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch)
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .disabled(disabled)
        .accessibilityLabel(label)
    }

    private var current: Int { position ?? model.index }

    private func step(_ delta: Int) {
        let next = min(max(current + delta, 0), Int(FeedMath.shared.TOTAL) - 1)
        withQhAnimation(QhMotion.snappy) { position = next }
    }

    private func jump(_ surah: Int, _ ayah: Int) {
        model.vm.onPicked(surah: Int32(surah), ayah: Int32(ayah))
        position = Int(FeedMath.shared.indexOf(surah: Int32(surah), ayah: Int32(ayah)))
    }

    private func goToSurahs(_ ui: FeedUi) -> [GoToSurahRow] {
        if ui.surahNames.isEmpty {
            return (1...114).map { GoToSurahRow(number: $0, name: "№ \($0)", alternatives: [], arabic: "") }
        }
        return ui.surahNames.map {
            GoToSurahRow(number: Int($0.number), name: $0.name, alternatives: $0.alternatives, arabic: $0.arabic)
        }
    }

    // MARK: Bar

    private func titleButton(_ ui: FeedUi, _ t: FeedCopy) -> some View {
        let place = ui.place
        let line = t.place(reference: place.reference, juz: place.juz, percent: place.percent)
        return Button { model.vm.openPicker() } label: {
            VStack(spacing: 0) {
                HStack(spacing: 4) {
                    Text(place.surahName).qhText({ $0.callout.weight("SemiBold") })
                    Image(systemName: "chevron.down").qhIcon(11, weight: .bold, relativeTo: .caption)
                        .foregroundStyle(qh.colors.inkSecondary)
                }
                Text(line).qhText({ $0.label }, color: { $0.inkSecondary })
            }
            .multilineTextAlignment(.center)
            .frame(minHeight: QhSpacing.minTouch)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("\(place.surahName), \(line)")
        .accessibilityHint(t.choosePlace)
        .accessibilityAddTraits(.isButton)
    }

    private func moreMenu(_ ui: FeedUi, _ t: FeedCopy) -> some View {
        Menu {
            if let page = ui.khatmOfferPage {
                Button {
                    Task {
                        let ok = await model.markKhatm()
                        say(ok ? t.khatmMarked : t.khatmFailed)
                        if ok { QhHaptics.shared.perform(.success) }
                    }
                } label: { Label(t.markKhatm(page: page.int32Value), systemImage: "checkmark.circle") }
            }
            Button { model.vm.toggleArabic() } label: {
                if ui.showArabic { Label(t.arabicText, systemImage: "checkmark") } else { Text(t.arabicText) }
            }
            Button { showHow = true } label: { Label(t.howItWorks, systemImage: "questionmark.circle") }
        } label: {
            Image(systemName: "ellipsis.circle")
        }
        .accessibilityLabel(t.menu)
    }

    /// The actions with their names; they replace the column of bare icons.
    private func bottomBar(_ ui: FeedUi, _ t: FeedCopy) -> some View {
        let items: [BarItem] = [
            BarItem(symbol: "headphones", label: t.listen) { if let ayah = model.current { model.vm.listen(ayah: ayah) } },
            BarItem(symbol: reading ? "stop.fill" : "waveform", label: reading ? t.stopTranslation : t.listenTranslation,
                    active: reading, plus: !store.isPlus) { toggleReading(t) },
            BarItem(symbol: "photo", label: t.wallpaper) {
                if let ayah = model.current { wallpaper = WallpaperRequest(surah: Int(ayah.surah), ayah: Int(ayah.ayah)) }
            },
            BarItem(symbol: "book", label: t.openInReader) {
                if let ayah = model.current { onOpenReader(Int(ayah.surah), Int(ayah.ayah)) }
            },
        ]
        return QhBottomBar {
            if dynamicTypeSize.isAccessibilitySize {
                // Large text: two by two, so no name is cut.
                Grid(horizontalSpacing: 0, verticalSpacing: 0) {
                    GridRow { barAction(items[0], t); barAction(items[1], t) }
                    GridRow { barAction(items[2], t); barAction(items[3], t) }
                }
            } else {
                HStack(spacing: 0) { ForEach(items) { barAction($0, t) } }
            }
        }
    }

    private struct BarItem: Identifiable {
        let id = UUID()
        let symbol: String
        let label: String
        var active = false
        var plus = false
        let run: () -> Void

        init(symbol: String, label: String, active: Bool = false, plus: Bool = false, run: @escaping () -> Void) {
            self.symbol = symbol; self.label = label; self.active = active; self.plus = plus; self.run = run
        }
    }

    private func barAction(_ item: BarItem, _ t: FeedCopy) -> some View {
        Button(action: item.run) {
            VStack(spacing: 2) {
                Image(systemName: item.symbol).qhIcon(20, weight: .regular, relativeTo: .body)
                Text(item.label).qhText({ $0.label }, color: { _ in item.active ? qh.colors.primary : qh.colors.ink })
                    .multilineTextAlignment(.center)
                if item.plus {
                    Text("Hifz+").qhText({ $0.overline }, color: { $0.gold })
                }
            }
            .foregroundStyle(item.active ? qh.colors.primary : qh.colors.ink)
            .frame(maxWidth: .infinity, minHeight: QhSpacing.minTouch + 8)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .disabled(model.current == nil)
        .accessibilityLabel(item.label)
        .accessibilityHint(item.plus ? t.locked : "")
    }

    // MARK: Reading the translation

    private func toggleReading(_ t: FeedCopy) {
        guard store.isPlus else { showPaywall = true; return }
        if reading {
            stopReading()
        } else {
            reading = true
            readTask = Task { await readLoop(t) }
        }
    }

    private func stopReading() {
        reading = false
        readTask?.cancel()
        readTask = nil
        speech.stop()
    }

    /// Reads the translation of the ayah in front, then goes on to the next one, until it is stopped.
    private func readLoop(_ t: FeedCopy) async {
        while reading && !Task.isCancelled {
            guard let ayah = model.current else {
                try? await Task.sleep(nanoseconds: 300_000_000) // not loaded yet
                continue
            }
            guard let shown = ayah.translation else { break }
            // The voice skips the footnote marks: "[2]" is not part of what the ayah says.
            let text = TranslationFootnotes.shared.split(text: shown).compactMap { ($0 as? TranslationSegmentPlain)?.text }.joined()
            let tag = FeedSpeech.tag(of: model.ui.value.translationLanguage?.name ?? copy.language.name)
            switch await speech.speak(text, languageTag: tag) {
            case .done:
                let next = Int(ayah.index) + 1
                guard next < Int(FeedMath.shared.TOTAL) else { reading = false; return }
                advancing = true
                withAnimation { position = next }
                var waited = 0
                while model.index != next && waited < 40 && !Task.isCancelled {
                    try? await Task.sleep(nanoseconds: 50_000_000)
                    waited += 1
                }
                advancing = false
            case .stopped:
                continue // a scroll by hand: read what is now in front
            case .voiceMissing:
                say(t.voiceMissing)
                reading = false
                return
            case .failed:
                reading = false
                return
            }
        }
        reading = false
    }

    private func say(_ text: String) {
        withAnimation { notice = text }
        DispatchQueue.main.asyncAfter(deadline: .now() + 2.4) { withAnimation { notice = nil } }
    }
}

// MARK: - One page

private struct FeedPage: View {
    let ayah: FeedAyah?
    let showArabic: Bool
    let arabicSize: CGFloat
    let translationSize: CGFloat
    let face: QhQuranFace
    let failed: Bool
    let copy: FeedCopy
    let onToggleArabic: () -> Void
    let onRetry: () -> Void

    @Environment(\.qh) private var qh

    var body: some View {
        ZStack {
            if let ayah {
                // A short ayah sits in the middle of the page; one that does not fit (large text) scrolls inside its page.
                ViewThatFits(in: .vertical) {
                    content(ayah)
                    ScrollView { content(ayah).padding(.vertical, QhSpacing.x4) }
                }
            } else if failed {
                VStack(spacing: QhSpacing.x2) {
                    Text(copy.loadFailed).qhText({ $0.body }, color: { $0.inkSecondary }).multilineTextAlignment(.center)
                    Button(copy.retry, action: onRetry).qhText({ $0.callout }, color: { $0.primary }).frame(minHeight: QhSpacing.minTouch)
                }
            }
        }
        .padding(.leading, QhSpacing.screen)
        .padding(.trailing, QhSpacing.minTouch + QhSpacing.x2)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .contentShape(Rectangle())
        .onTapGesture(perform: onToggleArabic)
    }

    private func content(_ ayah: FeedAyah) -> some View {
        VStack(spacing: 0) {
            if showArabic {
                Text(QuranGlyphs.prepare(ayah.arabic, face: face))
                    .qhArabic(qh.type.quranBody(face, size: arabicSize), color: qh.colors.ink)
                    .multilineTextAlignment(.center)
                    .frame(maxWidth: .infinity)
            }
            let size = translationSize * 1.35
            Text(ayah.translation.map { Self.marked($0, size: size) } ?? AttributedString(copy.noTranslation))
                .qhText({ $0.body.sized(size) }, color: { ayah.translation != nil ? $0.ink : $0.inkTertiary })
                .lineSpacing(size * 0.3)
                .multilineTextAlignment(.center)
                .frame(maxWidth: .infinity)
                .padding(.top, showArabic ? QhSpacing.x6 : 0)
            Text(ayah.reference).qhText({ $0.label }, color: { $0.inkTertiary }).padding(.top, QhSpacing.x4)
        }
        .accessibilityElement(children: .combine)
        .accessibilityLabel(copy.ayah(reference: ayah.reference))
    }

    /// The QuranEnc footnote marks (`[2]`) drawn small and raised, as in the reader; the characters of the text stay as they are.
    static func marked(_ text: String, size: CGFloat) -> AttributedString {
        guard text.contains("[") else { return AttributedString(text) }
        let scaled = UIFontMetrics(forTextStyle: .body).scaledValue(for: size)
        var out = AttributedString()
        for segment in TranslationFootnotes.shared.split(text: text) {
            if let marker = segment as? TranslationSegmentMarker {
                var mark = AttributedString(marker.raw)
                mark.baselineOffset = scaled * 0.35
                mark.font = .system(size: scaled * 0.55, weight: .semibold)
                out += mark
            } else if let plain = segment as? TranslationSegmentPlain {
                out += AttributedString(plain.text)
            }
        }
        return out
    }
}
