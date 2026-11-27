import ComposeApp
import SwiftUI

/// The translation feed (task L): one ayah per screen, the pages go vertically. The translation is the big text in the middle, the Arabic
/// above it is smaller and quiet (a tap on the page shows or hides it), "2:153" is under it, only the name of the surah is on top. At the
/// right edge: the vertical khatm indicator and up to four icons (listen, listen to the translation, wallpaper, open in the reader).
/// "Listen to the translation" is part of Hifz+ (a tap without it opens the paywall); it reads with the voice of the phone and goes on to
/// the next ayah by itself. There are no hints on the screen. Where the person stopped is saved and the feed goes on from there.
///
/// Presented as a full screen cover from the Quran tab (no route: the router belongs to another package); `onOpenReader` closes it first.
struct FeedScreen: View {
    let onClose: () -> Void
    let onOpenReader: (Int, Int) -> Void

    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    @State private var model = FeedModel()
    @State private var position: Int?
    @State private var speech = FeedSpeech()
    @State private var reading = false
    @State private var advancing = false
    @State private var readTask: Task<Void, Never>?
    @State private var touchingEdge = false
    @State private var showPaywall = false
    @State private var wallpaper: WallpaperRequest?
    @State private var notice: String?
    private var store: HifzPlusStore { HifzPlusStore.shared }

    private var face: QhQuranFace { ReadingPrefs.shared.face }

    var body: some View {
        let ui = model.ui.value
        let t = copy.feed
        ZStack {
            QhPaperBackground()
            pager(ui, t)
            topBar(ui, t)
            edge(ui, t)
            if touchingEdge { bubble(ui, t) }
            if ui.khatmOfferPage != nil { khatmOffer(ui, t) }
            if let notice {
                Text(notice).qhText({ $0.callout.weight("SemiBold") }, color: { $0.onPrimary })
                    .padding(.horizontal, QhSpacing.x4).padding(.vertical, QhSpacing.x3)
                    .background(qh.colors.ink.opacity(0.92), in: Capsule())
                    .frame(maxHeight: .infinity, alignment: .bottom).padding(.bottom, 90).transition(.opacity)
            }
        }
        .qhReadingSurface()
        .onAppear {
            model.setLanguage(copy.language)
            store.start()
            if position == nil { position = Int(ui.index) }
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
        .fullScreenCover(isPresented: $showPaywall) { PaywallView() }
        .fullScreenCover(item: $wallpaper) { WallpaperScreen(request: $0) }
    }

    // MARK: Pager

    private func pager(_ ui: FeedUi, _ t: FeedCopy) -> some View {
        ScrollView(.vertical) {
            LazyVStack(spacing: 0) {
                ForEach(0..<Int(FeedMath.shared.TOTAL), id: \.self) { index in
                    FeedPage(
                        ayah: model.ayah(at: index),
                        showArabic: ui.showArabic,
                        textSize: CGFloat(ui.textSize),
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
        .contentMargins(.bottom, 72, for: .scrollContent)
        .padding(.top, 52)
        .ignoresSafeArea(edges: .bottom)
    }

    // MARK: Top bar

    private func topBar(_ ui: FeedUi, _ t: FeedCopy) -> some View {
        VStack {
            HStack {
                Button { onClose() } label: {
                    Image(systemName: "chevron.backward").font(.system(size: 17, weight: .semibold))
                        .foregroundStyle(qh.colors.inkSecondary).frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch)
                }
                .accessibilityLabel(t.back)
                Spacer()
                Text(model.current?.surahName ?? "").qhText({ $0.callout }, color: { $0.inkSecondary }).lineLimit(1)
                Spacer()
                Color.clear.frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch)
            }
            .padding(.horizontal, QhSpacing.x2)
            Spacer()
        }
    }

    // MARK: Edge: the actions and the khatm indicator

    private func edge(_ ui: FeedUi, _ t: FeedCopy) -> some View {
        HStack(spacing: 0) {
            Spacer()
            VStack(spacing: 0) {
                action("headphones", t.listen) { if let ayah = model.current { model.vm.listen(ayah: ayah) } }
                action(reading ? "stop.fill" : "waveform", reading ? t.stopTranslation : t.listenTranslation, active: reading, plus: !store.isPlus) {
                    toggleReading(t)
                }
                action("photo", t.wallpaper) {
                    if let ayah = model.current { wallpaper = WallpaperRequest(surah: Int(ayah.surah), ayah: Int(ayah.ayah)) }
                }
                action("book", t.openInReader) {
                    if let ayah = model.current { onOpenReader(Int(ayah.surah), Int(ayah.ayah)) }
                }
            }
            .disabled(model.current == nil)
            FeedEdge(ui: ui, onTouching: { touchingEdge = $0 })
                .frame(width: 28)
        }
        .frame(maxHeight: .infinity)
        .padding(.vertical, 120)
        .padding(.trailing, QhSpacing.x1)
    }

    private func action(_ symbol: String, _ label: String, active: Bool = false, plus: Bool = false, _ run: @escaping () -> Void) -> some View {
        Button(action: run) {
            ZStack(alignment: .topTrailing) {
                Image(systemName: symbol).font(.system(size: 19, weight: .regular))
                    .foregroundStyle(active ? qh.colors.primary : qh.colors.inkSecondary)
                    .frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch)
                if plus {
                    Text("+").font(.system(size: 12, weight: .bold)).foregroundStyle(qh.colors.gold).padding(.top, 8).padding(.trailing, 8)
                }
            }
        }
        .accessibilityLabel(label)
    }

    private func bubble(_ ui: FeedUi, _ t: FeedCopy) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(t.juz(juz: ui.juz, percent: ui.quranPercent)).qhText({ $0.callout })
            if let plan = ui.planPercent {
                Text(t.plan(percent: plan.int32Value)).qhText({ $0.label }, color: { $0.inkSecondary })
            }
        }
        .padding(.horizontal, QhSpacing.x3).padding(.vertical, QhSpacing.x2)
        .background(qh.colors.surface, in: RoundedRectangle(cornerRadius: 12))
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .trailing)
        .padding(.trailing, QhSpacing.x1 + 28 + QhSpacing.minTouch + QhSpacing.x2)
        .allowsHitTesting(false)
    }

    private func khatmOffer(_ ui: FeedUi, _ t: FeedCopy) -> some View {
        VStack {
            Spacer()
            Button {
                Task {
                    let ok = await model.markKhatm()
                    say(ok ? t.khatmMarked : t.khatmFailed)
                    if ok { QhHaptics.shared.perform(.success) }
                }
            } label: {
                Text(t.markKhatm(page: ui.khatmOfferPage?.int32Value ?? 0))
                    .qhText({ $0.callout }, color: { $0.onPrimaryContainer })
                    .padding(.horizontal, QhSpacing.x4).padding(.vertical, QhSpacing.x3)
                    .background(qh.colors.primaryContainer, in: Capsule())
            }
            .padding(.bottom, QhSpacing.x4)
        }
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
    let textSize: CGFloat
    let face: QhQuranFace
    let failed: Bool
    let copy: FeedCopy
    let onToggleArabic: () -> Void
    let onRetry: () -> Void

    @Environment(\.qh) private var qh

    var body: some View {
        ZStack {
            if let ayah {
                VStack(spacing: 0) {
                    if showArabic {
                        Text(ayah.arabic)
                            .qhArabic(qh.type.quranBody(face, size: 26), color: qh.colors.ink)
                            .multilineTextAlignment(.center)
                            .frame(maxWidth: .infinity)
                    }
                    Text(ayah.translation.map { Self.marked($0, size: textSize * 1.35) } ?? AttributedString(copy.noTranslation))
                        .font(.system(size: textSize * 1.35, weight: .regular))
                        .lineSpacing(textSize * 0.45)
                        .foregroundStyle(ayah.translation != nil ? qh.colors.ink : qh.colors.inkTertiary)
                        .multilineTextAlignment(.center)
                        .frame(maxWidth: .infinity)
                        .padding(.top, showArabic ? QhSpacing.x6 : 0)
                    Text(ayah.reference).qhText({ $0.label }, color: { $0.inkTertiary }).padding(.top, QhSpacing.x4)
                }
                .accessibilityElement(children: .combine)
                .accessibilityLabel(copy.ayah(reference: ayah.reference))
            } else if failed {
                VStack(spacing: QhSpacing.x2) {
                    Text(copy.loadFailed).qhText({ $0.body }, color: { $0.inkSecondary }).multilineTextAlignment(.center)
                    Button(copy.retry, action: onRetry).qhText({ $0.callout }, color: { $0.primary })
                }
            }
        }
        .padding(.leading, QhSpacing.screen)
        .padding(.trailing, 84)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .contentShape(Rectangle())
        .onTapGesture(perform: onToggleArabic)
    }

    /// The QuranEnc footnote marks (`[2]`) drawn small and raised, as in the reader; the characters of the text stay as they are.
    static func marked(_ text: String, size: CGFloat) -> AttributedString {
        guard text.contains("[") else { return AttributedString(text) }
        var out = AttributedString()
        for segment in TranslationFootnotes.shared.split(text: text) {
            if let marker = segment as? TranslationSegmentMarker {
                var mark = AttributedString(marker.raw)
                mark.baselineOffset = size * 0.35
                mark.font = .system(size: size * 0.55, weight: .semibold)
                out += mark
            } else if let plain = segment as? TranslationSegmentPlain {
                out += AttributedString(plain.text)
            }
        }
        return out
    }
}

// MARK: - The khatm indicator

/// The vertical strip: a thin track, the passed part filled, a dot at the current place; with a khatm plan the pages the plan marked as
/// read get a second, stronger fill. A press reports itself (the screen shows the bubble). No horizontal bar anywhere.
private struct FeedEdge: View {
    let ui: FeedUi
    let onTouching: (Bool) -> Void
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy

    var body: some View {
        GeometryReader { proxy in
            let height = proxy.size.height
            let dot: CGFloat = 12
            let y = min(max(height * CGFloat(ui.quranFraction), dot / 2), height - dot / 2)
            ZStack(alignment: .top) {
                Capsule().fill(qh.colors.surfaceStrong).frame(width: 4)
                Capsule().fill(qh.colors.inkTertiary).frame(width: 4, height: max(y, 4))
                if let read = ui.planReadFraction?.floatValue, read > 0 {
                    Capsule().fill(qh.colors.gold).frame(width: 4, height: max(height * CGFloat(read), 4))
                }
                Circle().fill(qh.colors.primary).overlay(Circle().stroke(qh.colors.bg, lineWidth: 1.5))
                    .frame(width: dot, height: dot).offset(y: y - dot / 2)
            }
            .frame(maxWidth: .infinity)
            .contentShape(Rectangle())
            .gesture(
                DragGesture(minimumDistance: 0)
                    .onChanged { _ in onTouching(true) }
                    .onEnded { _ in onTouching(false) }
            )
        }
        .accessibilityElement()
        .accessibilityLabel(copy.feed.juz(juz: ui.juz, percent: ui.quranPercent))
    }
}
