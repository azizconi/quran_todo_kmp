import ComposeApp
import Observation
import SwiftUI

// MARK: - Word clock (word by word recitation)

struct WordSpanValue: Equatable { let index: Int; let start: Int; let end: Int }

/// Follows the recitation of one ayah word by word: the timings come from the shared layer (`IosReaderBridge.wordSpans`, empty when
/// the setting is off or no timings fit the text); while audio sounds the player position is asked about 16 times a second and
/// `word` is the one of the last span that has started (`wordAt`). Only the ayah that sounds owns a clock.
@MainActor
@Observable
final class WordClock {
    private(set) var word: Int?
    private(set) var spans: [WordSpanValue] = []
    @ObservationIgnored private var loop: Task<Void, Never>?
    @ObservationIgnored private var loadedKey = ""

    func load(surah: Int, ayah: Int, wordCount: Int) async {
        let key = "\(surah)/\(ayah)/\(wordCount)/\(IosUi.shared.uiPrefs.reciter.value.recitationId)"
        guard key != loadedKey else { return }
        loadedKey = key
        let found = (try? await IosReaderBridge.shared.wordSpans(surah: Int32(surah), ayah: Int32(ayah), wordCount: Int32(wordCount))) ?? []
        spans = found.map { WordSpanValue(index: Int($0.wordIndex), start: Int($0.startMs), end: Int($0.endMs)) }
    }

    func startOf(_ word: Int) -> Int? { spans.first { $0.index == word }?.start }

    /// Runs while `playing`; when it stops the highlight stays where the recitation paused.
    func run(playing: Bool) {
        loop?.cancel()
        guard playing, !spans.isEmpty else { update(); return }
        loop = Task { [weak self] in
            while !Task.isCancelled {
                self?.update()
                try? await Task.sleep(nanoseconds: 62_000_000)
            }
        }
    }

    func stop() { loop?.cancel(); loop = nil }

    private func update() {
        guard !spans.isEmpty else { if word != nil { word = nil }; return }
        let position = Int(IosUi.shared.playback.positionMs())
        var found: Int? = nil
        if let first = spans.first, position >= first.start {
            var low = 0, high = spans.count - 1
            while low < high {
                let mid = (low + high + 1) / 2
                if spans[mid].start <= position { low = mid } else { high = mid - 1 }
            }
            found = spans[low].index
        }
        if found != word { word = found }
    }

    deinit { loop?.cancel() }
}

/// The Arabic text of the ayah that sounds, was paused halfway or was picked: the word that is recited gets a wash and the words can
/// be tapped. Everything else about it is the plain `QuranText`.
struct FollowedQuranText: View {
    let ayah: QuranAyahDisplay
    let face: QhQuranFace
    let size: CGFloat
    let tajweed: Bool
    let playing: Bool
    let tappable: Bool
    var anchoredWord: Int?
    /// The word the voice has got to in "Follow my reading"; it takes the place of the word of the audio clock.
    var voiceWord: Int?
    var endSign: AyahEndSignSpec?
    let onWordTap: (Int, Int?) -> Void
    @State private var clock = WordClock()

    var body: some View {
        QuranText(ayah: ayah, face: face, readingSize: size, showTajweed: tajweed, currentWord: voiceWord ?? clock.word, anchoredWord: anchoredWord,
                  endSign: endSign, onWordTap: tappable ? { word in onWordTap(word, clock.startOf(word)) } : nil)
            .animation(QhMotion.reduced ? nil : .easeInOut(duration: 0.12), value: voiceWord ?? clock.word)
            .task(id: ayah.id) { await clock.load(surah: ayah.surah, ayah: ayah.ayah, wordCount: ayah.wordCount); clock.run(playing: playing) }
            .onChange(of: playing) { _, now in clock.run(playing: now) }
            .onDisappear { clock.stop() }
    }
}

// MARK: - One ayah row

/// What one row draws. Equatable, so a list that re-renders for another reason does not touch rows that did not change.
struct AyahRowData: Equatable {
    var index: Int
    var number: Int
    var ayah: QuranAyahDisplay
    var translation: String?
    var footnotes: String?
    var status: QhStatus?
    var weak: Bool
    var hasNote: Bool
    var marked: Bool
    var range: RangePosition
    var markLine: [String?]?
    var markSpoken: String
    /// «Только перевод»: the Arabic of this ayah is not drawn until a tap shows it.
    var arabicHidden: Bool
    /// The one-line hint «Нажмите, чтобы показать арабский» (first hidden ayah only).
    var revealHint: Bool
    var translationMissing: Bool
    var follow: Bool
    var playing: Bool
    var meaningsOn: Bool
    var meaningWord: Int?
    var tajweed: Bool
    var face: QhQuranFace
    var size: Int
    var similar: Bool
    /// The word the voice has got to in this ayah ("Follow my reading"); nil for every other ayah.
    var voiceWord: Int?
}

struct AyahRowCallbacks {
    var select: (Int) -> Void
    var more: (Int) -> Void
    var retryTranslation: () -> Void
    var wordTap: (Int, Int, Int?) -> Void
}

struct AyahRowView: View, Equatable {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    @Environment(\.qhReduceMotion) private var reduced
    let data: AyahRowData
    let sajdaValue: Sajda?
    let callbacks: AyahRowCallbacks

    static func == (a: AyahRowView, b: AyahRowView) -> Bool { a.data == b.data }

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            if let line = data.markLine {
                MushafMarkLineView(start: line[0], end: line[1], spoken: data.markSpoken).padding(.bottom, 2)
            }
            arabic
            if let t = data.translation, !t.isEmpty {
                FootnotedText(text: t, footnotes: data.footnotes).frame(maxWidth: .infinity, alignment: .leading).padding(.top, QhSpacing.x3)
            } else if data.translationMissing {
                HStack(spacing: 0) {
                    Text("\(copy.reader.translationNotLoaded) \u{00B7} ").qhText({ $0.callout }, color: { $0.inkSecondary })
                    Button(copy.reader.retry, action: callbacks.retryTranslation).qhText({ $0.callout }, color: { $0.primary })
                        .frame(minHeight: QhSpacing.minTouch)
                }
            }
            if data.revealHint && data.arabicHidden {
                // «Только перевод»: the Arabic is veiled; the number of the ayah stays so the place is known.
                Text(copy.reading.tapToShowArabic)
                    .qhText({ $0.label }, color: { $0.inkTertiary }).padding(.top, QhSpacing.x2)
            }
            extras
        }
        .padding(.horizontal, QhSpacing.screen + QhSpacing.x1).padding(.top, QhSpacing.x3).padding(.bottom, QhSpacing.x4)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background { AyahDecoration(marked: data.marked, range: data.range) }
        .contentShape(Rectangle())
        .onTapGesture { callbacks.select(data.index) }
        .onLongPressGesture(minimumDuration: 0.45) {
            QhHaptics.shared.perform(.longPress)
            callbacks.more(data.index)
        }
        .accessibilityElement(children: .contain)
        .accessibilityAddTraits(data.marked ? .isSelected : [])
        .accessibilityAction(named: Text(copy.reader.ayahActions)) { callbacks.more(data.index) }
        .accessibilityHint(data.arabicHidden ? copy.reading.tapToShowArabic : "")
        .animation(reduced ? nil : QhMotion.gentle, value: data.arabicHidden)
        .overlayPreferenceValue(QuranWordAnchorKey.self) { anchor in
            if let word = data.meaningWord, let anchor {
                WordMeaningHost(surah: data.ayah.surah, ayah: data.number, word: word, wordCount: data.ayah.wordCount, anchor: anchor)
            }
        }
        .zIndex(data.meaningWord != nil ? 2 : 0)
    }

    /// A note mark, the sajda sign and the «Similar» rings under the ayah; no height at all when it has none of them.
    @ViewBuilder private var extras: some View {
        if data.hasNote || data.similar || sajdaValue != nil {
            HStack(spacing: 0) {
                if data.hasNote {
                    Image(systemName: "note.text").font(.system(size: 15, weight: .semibold)).foregroundStyle(qh.colors.gold)
                        .padding(.trailing, QhSpacing.x2).accessibilityLabel(copy.reader.hasNote)
                }
                if data.similar {
                    SimilarMarkButton(surah: data.ayah.surah, ayah: data.number)
                }
                if let sajdaValue { SajdaSign(sajda: sajdaValue) }
                Spacer(minLength: 0)
            }
        }
    }

    /// ﴿٢٥٥﴾: the number takes the colour of the status (learned, learning), a weak ayah gets a dot.
    private var endSign: AyahEndSignSpec {
        let c = qh.colors
        let color: Color
        switch data.status {
        case .learned: color = c.learned
        case .learning: color = c.learning
        default: color = c.primary
        }
        return AyahEndSignSpec(number: data.number, numberColor: color, weak: data.weak, spoken: "\(copy.reader.ayah) \(data.number)")
    }

    @ViewBuilder private var arabic: some View {
        if data.arabicHidden {
            // «Только перевод»: only the sign with the number stays where the Arabic would be, so the place in the surah is known.
            HStack(spacing: 0) {
                AyahEndSign(spec: endSign, face: data.face, fontSize: 28)
                Spacer(minLength: 0)
            }
            .accessibilityElement(children: .ignore)
            .accessibilityLabel(endSign.spoken)
        } else {
            shownArabic.transition(.opacity)
        }
    }

    @ViewBuilder private var shownArabic: some View {
        let tappable = data.follow || data.meaningsOn
        if data.follow || data.meaningsOn || data.voiceWord != nil {
            FollowedQuranText(ayah: data.ayah, face: data.face, size: CGFloat(data.size), tajweed: data.tajweed, playing: data.playing,
                              tappable: tappable, anchoredWord: data.meaningWord, voiceWord: data.voiceWord, endSign: endSign) { word, startMs in
                callbacks.wordTap(data.index, word, startMs)
            }
        } else {
            QuranText(ayah: data.ayah, face: data.face, readingSize: CGFloat(data.size), showTajweed: data.tajweed, endSign: endSign)
                .equatable()
        }
    }
}

/// The two rings by the number of an ayah that has similar verses; a tap opens the sheet "Similar verses".
struct SimilarMarkButton: View {
    @Environment(Copy.self) private var copy
    let surah: Int
    let ayah: Int

    var body: some View {
        let store = SimilarService.shared
        if store.hasSimilar(surah: surah, ayah: ayah) {
            SimilarRings(size: 22)
                .frame(width: QhSpacing.minTouch - 8, height: QhSpacing.minTouch)
                .contentShape(Rectangle())
                .onTapGesture { store.open(surah: surah, ayah: ayah) }
                .accessibilityElement(children: .ignore)
                .accessibilityLabel(copy.similar.markDescription)
                .accessibilityAddTraits(.isButton)
        }
    }
}

// MARK: - Footnote marks (task F4b)

/// A QuranEnc translation with its marks `[2]` drawn small and raised; a tap on a mark opens a sheet with the note. The characters of
/// the text are never changed, only styled. Text without notes, and a mark without a note, stay as they are.
/// The split and the notes come from the shared Kotlin code (`TranslationFootnotes`), so both platforms read the marks by one rule.
/// Known gap: VoiceOver reads a mark as its characters ("[2]"); a per-run spoken label needs a UIKit text view.
struct FootnotedText: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    let text: String
    let footnotes: String?
    @State private var opened: Int?
    /// The reader's translation size (13...26, 16 is the old `body` step); the line height keeps the 1.5 ratio of `body`.
    private var size: CGFloat { CGFloat(ReadingPrefs.shared.translationSize) }

    private var notes: [Int: String] {
        guard let footnotes, !footnotes.isEmpty else { return [:] }
        var out: [Int: String] = [:]
        for (key, value) in TranslationFootnotes.shared.parse(notes: footnotes) { out[key.intValue] = value }
        return out
    }

    private func attributed(_ notes: [Int: String]) -> AttributedString {
        var out = AttributedString()
        for segment in TranslationFootnotes.shared.split(text: text) {
            if let marker = segment as? TranslationSegmentMarker {
                var mark = AttributedString(marker.raw)
                if notes[Int(marker.number)] != nil {
                    mark.baselineOffset = 6
                    mark.font = .custom("Manrope-SemiBold", size: size * 0.7, relativeTo: .caption2)
                    mark.link = URL(string: "footnote://\(marker.number)")
                }
                out += mark
            } else if let plain = segment as? TranslationSegmentPlain {
                out += AttributedString(plain.text)
            }
        }
        return out
    }

    var body: some View {
        let notes = self.notes
        let sheetShown = Binding(get: { opened != nil }, set: { if !$0 { opened = nil } })
        Group {
            if notes.isEmpty || !text.contains("[") {
                Text(text)
            } else {
                Text(attributed(notes))
                    .tint(qh.colors.primary)
                    .environment(\.openURL, OpenURLAction { url in
                        guard url.scheme == "footnote", let host = url.host, let number = Int(host) else { return .systemAction }
                        opened = number
                        return .handled
                    })
            }
        }
        .qhText({ $0.body.sized(size) }, color: { $0.inkSecondary })
        .sheet(isPresented: sheetShown) {
            VStack(alignment: .leading, spacing: QhSpacing.x3) {
                if let number = opened {
                    Text(copy.footnote.sheetTitle(number: Int32(number))).qhText({ $0.title2 }, color: { $0.primary })
                    ScrollView { Text(notes[number] ?? "").qhText({ $0.body }, color: { $0.ink }).frame(maxWidth: .infinity, alignment: .leading) }
                }
            }
            .padding(QhSpacing.screen)
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
            .presentationDetents([.medium, .large])
        }
    }
}
