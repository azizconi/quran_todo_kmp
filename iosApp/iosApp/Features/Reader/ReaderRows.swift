import ComposeApp
import Observation
import SwiftUI

// MARK: - Word clock (word by word recitation)

struct WordSpanValue: Equatable { let index: Int; let start: Int; let end: Int }

/// Follows the recitation of one ayah word by word: the timings come from the shared layer (`IosReaderBridge.wordSpans`, empty when
/// the setting is off or no timings fit the text); while audio sounds the player position is asked when the next word is due (not on a
/// fixed fast tick: a word lasts up to seconds, and asking 16 times a second kept the main thread awake for nothing) and `word` is the
/// one of the last span that has started (`wordAt`). Only the ayah that sounds owns a clock.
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
                guard let wait = self?.update() else { return }
                try? await Task.sleep(nanoseconds: UInt64(wait) * 1_000_000)
            }
        }
    }

    func stop() { loop?.cancel(); loop = nil }

    /// Sets `word` from the position of the player and says how many milliseconds to sleep until the next word starts. The sleep is
    /// kept within 20...400 ms: short words are not skipped, and a seek, a change of speed or a new file is noticed soon enough.
    @discardableResult
    private func update() -> Int {
        guard !spans.isEmpty else { if word != nil { word = nil }; return 400 }
        let position = Int(IosUi.shared.playback.positionMs())
        var found: Int? = nil
        var next = spans[0].start
        if position >= spans[0].start {
            var low = 0, high = spans.count - 1
            while low < high {
                let mid = (low + high + 1) / 2
                if spans[mid].start <= position { low = mid } else { high = mid - 1 }
            }
            found = spans[low].index
            next = low + 1 < spans.count ? spans[low + 1].start : Int.max
        }
        if found != word { word = found }
        guard next != Int.max else { return 400 }
        let speed = max(Double(PlayerStateModel.shared.mini.value?.speed ?? 1), 0.25)
        return min(max(Int(Double(next - position) / speed) + 4, 20), 400)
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
    var tintWords: Set<Int> = []
    var tint: SimilarShade?
    let onWordTap: (Int, Int?) -> Void
    @State private var clock = WordClock()

    var body: some View {
        QuranText(ayah: ayah, face: face, readingSize: size, showTajweed: tajweed, currentWord: voiceWord ?? clock.word, anchoredWord: anchoredWord,
                  endSign: endSign, onWordTap: tappable ? { word in onWordTap(word, clock.startOf(word)) } : nil, tintWords: tintWords, tint: tint)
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
    var translationMissing: Bool
    var follow: Bool
    var playing: Bool
    var meaningsOn: Bool
    var meaningWord: Int?
    var tajweed: Bool
    var face: QhQuranFace
    var size: Int
    var similar: Bool
    /// M5, mode "Colour": the colour of the group of this ayah (nil: not coloured, or another mode).
    var color: AyahColorInfo?
    /// The word the voice has got to in this ayah ("Follow my reading"); nil for every other ayah.
    var voiceWord: Int?
    /// The place of the ayah in plain digits («94:5») above the text, in the views that show the translation
    /// (`ReaderView.showsAyahLabel`); nil: none.
    var label: String?
}

struct AyahRowCallbacks {
    var select: (Int) -> Void
    var more: (Int) -> Void
    var retryTranslation: () -> Void
    var wordTap: (Int, Int, Int?) -> Void
    /// A mark of a footnote was tapped: the screen shows the one sheet for it.
    var openNote: (FootnoteNote) -> Void = { _ in }
}

/// The note behind a footnote mark of a translation, for the one sheet the screen owns.
struct FootnoteNote: Identifiable, Equatable {
    let number: Int
    let text: String
    var id: Int { number }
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
            if let label = data.label {
                // The weak dot belongs to the end sign; the label shows it only while no sign is drawn (the Arabic is hidden).
                AyahLabelChip(text: label, status: data.status, weak: data.weak && data.arabicHidden, tint: tint)
                    .padding(.bottom, QhSpacing.x2)
                    .accessibilityElement(children: .ignore)
                    .accessibilityLabel(data.arabicHidden ? endSign.spoken : "")
                    .accessibilityHidden(!data.arabicHidden)
            }
            arabic
            if let t = data.translation, !t.isEmpty {
                // Under the label alone («Только перевод») the gap of the label is the whole distance; under the Arabic it is one step more.
                FootnotedTextCore(text: t, footnotes: data.footnotes, onOpen: callbacks.openNote).translationAlignment(t)
                    .padding(.top, data.arabicHidden && data.label != nil ? 0 : QhSpacing.x3)
            } else if data.translationMissing {
                HStack(spacing: 0) {
                    Text("\(copy.reader.translationNotLoaded) \u{00B7} ").qhText({ $0.callout }, color: { $0.inkSecondary })
                    Button(copy.reader.retry, action: { Track.tap("reader_retry"); callbacks.retryTranslation() }).qhText({ $0.callout }, color: { $0.primary })
                        .frame(minHeight: QhSpacing.minTouch)
                }
            }
            extras
        }
        .padding(.horizontal, QhSpacing.screen + QhSpacing.x1).padding(.top, QhSpacing.x3).padding(.bottom, QhSpacing.x4)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background { AyahDecoration(marked: data.marked, range: data.range) }
        .contentShape(Rectangle())
        .onTapGesture { Track.tap("reader_select"); callbacks.select(data.index) }
        .onLongPressGesture(minimumDuration: 0.45) {
            Track.gesture("long_press", "reader_ayah")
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
        if data.hasNote || data.similar || data.color != nil || sajdaValue != nil {
            HStack(spacing: 0) {
                if data.hasNote {
                    Image(systemName: "note.text").font(.system(size: 15, weight: .semibold)).foregroundStyle(qh.colors.gold)
                        .padding(.trailing, QhSpacing.x2).accessibilityLabel(copy.reader.hasNote)
                }
                if data.similar {
                    SimilarMarkButton(surah: data.ayah.surah, ayah: data.number)
                }
                if let color = data.color { SimilarColorChip(info: color) }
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
        let tint = data.color.map { SimilarShade($0.colorIndex, dark: qh.isDark) }
        return AyahEndSignSpec(number: data.number, numberColor: color, weak: data.weak, spoken: "\(copy.reader.ayah) \(data.number)", tint: tint)
    }

    @ViewBuilder private var arabic: some View {
        if data.arabicHidden && data.label != nil {
            // «Только перевод» with the label: nothing stands in place of the Arabic, the label above already names the place.
            EmptyView()
        } else if data.arabicHidden {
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

    private var tint: SimilarShade? { data.color.map { SimilarShade($0.colorIndex, dark: qh.isDark) } }

    @ViewBuilder private var shownArabic: some View {
        if data.follow || data.voiceWord != nil {
            // Only the ayah that sounds (or is read aloud) owns a word clock.
            FollowedQuranText(ayah: data.ayah, face: data.face, size: CGFloat(data.size), tajweed: data.tajweed, playing: data.playing,
                              tappable: true, anchoredWord: data.meaningWord, voiceWord: data.voiceWord, endSign: endSign,
                              tintWords: data.color?.words ?? [], tint: tint) { word, startMs in
                callbacks.wordTap(data.index, word, startMs)
            }
        } else if data.meaningsOn {
            // Word meanings: the words can be tapped, but there is no clock (and no timings to ask for) for an ayah that is silent.
            QuranText(ayah: data.ayah, face: data.face, readingSize: CGFloat(data.size), showTajweed: data.tajweed,
                      anchoredWord: data.meaningWord, endSign: endSign,
                      onWordTap: { word in Track.tap("reader_word_tap_2"); callbacks.wordTap(data.index, word, nil) },
                      tintWords: data.color?.words ?? [], tint: tint)
                .equatable()
        } else if let color = data.color, !color.words.isEmpty {
            // M5: the differing words are tinted; a tap on one opens the sheet of similar ayahs, a tap on another word is a tap on the row.
            QuranText(ayah: data.ayah, face: data.face, readingSize: CGFloat(data.size), showTajweed: data.tajweed, endSign: endSign,
                      onWordTap: { word in
                          if color.words.contains(word) { Track.tap("reader_similar_color_word"); color.open(ColorSource.word) }
                          else { Track.tap("reader_select"); callbacks.select(data.index) }
                      }, tintWords: color.words, tint: tint)
                .equatable()
        } else {
            QuranText(ayah: data.ayah, face: data.face, readingSize: CGFloat(data.size), showTajweed: data.tajweed, endSign: endSign,
                      single: true)
                .equatable()
        }
    }
}

/// The place of an ayah, «94:5», in plain digits above its text in the views that show the translation: Arabic digits inside the end sign
/// are hard to read next to a translation, so the sign stays as the mushaf prints it and this label carries the number. The look follows
/// the outlined verse-key box of other Quran apps, in our palette: a capsule with an outline and no fill, coloured by the status of the
/// ayah (learning, learned), a weak ayah gets a small dot after it.
struct AyahLabelChip: View {
    @Environment(\.qh) private var qh
    let text: String
    let status: QhStatus?
    let weak: Bool
    /// M5, mode "Colour": the pill in the ink and the fill of the group of the ayah.
    var tint: SimilarShade?

    var body: some View {
        let c = qh.colors
        let textColor: Color
        let outline: Color
        switch status {
        case .learned: textColor = c.learned; outline = c.learned
        case .learning: textColor = c.learning; outline = c.learning
        default: textColor = c.inkSecondary; outline = c.gold.opacity(0.45)
        }
        return HStack(spacing: 6) {
            Text(text)
                .font(.custom("Manrope-Bold", fixedSize: 12))
                .monospacedDigit()
                .foregroundStyle(tint?.ink ?? textColor)
                .padding(.horizontal, 8).padding(.vertical, 3)
                .background { if let tint { Capsule().fill(tint.fill) } }
                .overlay(Capsule().strokeBorder(tint?.ink ?? outline, lineWidth: 1))
            if weak { Circle().fill(c.due).frame(width: 6, height: 6) }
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
                .onTapGesture { Track.tap("reader_open"); store.open(surah: surah, ayah: ayah) }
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
    let text: String
    let footnotes: String?
    @Environment(Copy.self) private var copy
    @State private var opened: FootnoteNote?

    var body: some View {
        FootnotedTextCore(text: text, footnotes: footnotes) { opened = $0 }
            .sheet(item: $opened) { note in FootnoteSheetContent(note: note, title: copy.footnote.sheetTitle(number: Int32(note.number))) }
    }
}

/// The text of a footnote sheet (one per screen in the reader, one per `FootnotedText` elsewhere).
struct FootnoteSheetContent: View {
    let note: FootnoteNote
    let title: String

    var body: some View {
        VStack(alignment: .leading, spacing: QhSpacing.x3) {
            Text(title).qhText({ $0.title2 }, color: { $0.primary })
            ScrollView { Text(note.text).qhText({ $0.body }, color: { $0.ink }).frame(maxWidth: .infinity, alignment: .leading) }
        }
        .padding(QhSpacing.screen)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .presentationDetents([.medium, .large])
        .trackDismiss()
    }
}

private final class FootnoteParsed {
    let notes: [Int: String]
    let text: AttributedString?
    init(notes: [Int: String], text: AttributedString?) { self.notes = notes; self.text = text }
}

private enum FootnoteCache {
    static let cache: NSCache<NSString, FootnoteParsed> = {
        let c = NSCache<NSString, FootnoteParsed>()
        c.countLimit = 1200
        return c
    }()
}

/// The translation with its marks, without a sheet of its own (`onOpen` gets the note). The split and the notes are worked out once per
/// text and size and kept, so a row that scrolls in does no Kotlin work.
struct FootnotedTextCore: View {
    let text: String
    let footnotes: String?
    let onOpen: (FootnoteNote) -> Void

    var body: some View {
        // The translator's commentary [[...]] (ru.muntahab) is a muted note under the translation, not part of it.
        WithCommentary(text: text) { FootnotedTextBody(text: $0, footnotes: footnotes, onOpen: onOpen) }
    }
}

/// The translator's commentary of a translation (`[[...]]` of ru.muntahab): the translation proper through [main], and under it the
/// commentary as a small muted block labelled "Note", folded to three lines. The split comes from the shared Kotlin
/// `TranslationCommentary`; the characters of both parts are the ones of the source.
struct WithCommentary<Main: View>: View {
    let text: String
    @ViewBuilder let main: (String) -> Main

    var body: some View {
        if text.contains("[["), case let parts = TranslationCommentary.shared.split(text: text), parts.hasCommentary {
            VStack(alignment: .leading, spacing: QhSpacing.x2) {
                if !parts.main.isEmpty { main(parts.main) }
                CommentaryBlock(commentary: parts.commentary)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        } else {
            main(text)
        }
    }
}

/// The commentary block: a small label, then the text in a smaller muted type; longer than about three lines it is folded with "more".
struct CommentaryBlock: View {
    let commentary: [String]
    @Environment(Copy.self) private var copy
    @State private var expanded = false

    var body: some View {
        let body = commentary.joined(separator: "\n\n")
        let c = copy.footnote
        VStack(alignment: .leading, spacing: 2) {
            Text(c.commentary).qhText({ $0.label }, color: { $0.inkSecondary })
            Text(body).qhText({ $0.callout }, color: { $0.inkSecondary })
                .lineLimit(expanded ? nil : 3)
                .multilineTextAlignment(.leading)
                .translationAlignment(body)
            if body.count > 150 {
                Button { withAnimation(.easeInOut(duration: 0.2)) { expanded.toggle() } } label: {
                    Text(expanded ? c.less : c.more).qhText({ $0.label }, color: { $0.primary })
                        .frame(minHeight: 44, alignment: .leading)
                }
                .buttonStyle(.plain)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

private struct FootnotedTextBody: View {
    @Environment(\.qh) private var qh
    let text: String
    let footnotes: String?
    let onOpen: (FootnoteNote) -> Void
    /// The reader's translation size (13...26, 16 is the old `body` step); the line height keeps the 1.5 ratio of `body`.
    private var size: CGFloat { CGFloat(ReadingPrefs.shared.translationSize) }

    private func parsed() -> FootnoteParsed {
        let size = self.size
        let key = "\(Int(size))|\(text.utf8.count)|\(text.hashValue)|\(footnotes?.hashValue ?? 0)" as NSString
        if let hit = FootnoteCache.cache.object(forKey: key) { return hit }
        var notes: [Int: String] = [:]
        if let footnotes, !footnotes.isEmpty {
            for (k, value) in TranslationFootnotes.shared.parse(notes: footnotes) { notes[k.intValue] = value }
        }
        var attributed: AttributedString?
        if !notes.isEmpty, text.contains("[") {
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
            attributed = out
        }
        let made = FootnoteParsed(notes: notes, text: attributed)
        FootnoteCache.cache.setObject(made, forKey: key)
        return made
    }

    var body: some View {
        let size = self.size
        Group {
            if text.contains("[") {
                let parsed = parsed()
                if let attributed = parsed.text {
                    Text(attributed)
                        .tint(qh.colors.primary)
                        .environment(\.openURL, OpenURLAction { url in
                            guard url.scheme == "footnote", let host = url.host, let number = Int(host) else { return .systemAction }
                            onOpen(FootnoteNote(number: number, text: parsed.notes[number] ?? ""))
                            return .handled
                        })
                } else {
                    Text(text)
                }
            } else {
                Text(text)
            }
        }
        .qhText({ $0.body.sized(size) }, color: { $0.inkSecondary })
    }
}

// MARK: - The row of the reader (builds its own data)

/// What a row of the reader does when it is tapped, held or a word / footnote mark of it is tapped. Not part of the comparison of a row.
struct ReaderRowActions {
    var select: (Int) -> Void
    var more: (Int) -> Void
    var wordTap: (Int, Int, Int?) -> Void
    var openNote: (FootnoteNote) -> Void
}

/// One ayah of the text reader. It builds its `AyahRowData` itself from the model, so the screen above (which re-runs whenever the
/// reading line, the bar or the dock change) hands over a few small values and does no per-row work; a row is drawn again only when
/// something it READS changes (the observable model and prefs) or one of these values does.
struct ReaderRowHost: View, Equatable {
    let model: ReaderModel
    let index: Int
    /// The check mode has an object (its rows are drawn by the screen); the row only needs to know there is one.
    let recallPresent: Bool
    let flashed: Bool
    /// The voice has got to this ayah / to this word of it ("Follow my reading").
    let readHere: Bool
    let voiceWord: Int?
    let meaningWord: Int?
    let actions: ReaderRowActions
    @Environment(Copy.self) private var copy

    static func == (a: ReaderRowHost, b: ReaderRowHost) -> Bool {
        a.model === b.model && a.index == b.index && a.recallPresent == b.recallPresent && a.flashed == b.flashed && a.readHere == b.readHere
            && a.voiceWord == b.voiceWord && a.meaningWord == b.meaningWord
    }

    var body: some View {
        let prefs = ReadingPrefs.shared
        let ayahs = model.ayahs
        if ayahs.indices.contains(index), let plain = model.display(at: index, tajweed: prefs.tajweed) {
            let ayah = ayahs[index]
            let player = model.player.value
            let marks = model.marks(at: index)
            let view = model.view.value
            let translation = view.showsTranslation ? model.translation(ayah) : nil
            let hidden = !recallPresent && view == .translation && translation != nil && !model.isRevealed(index)
            let follow = !recallPresent && Int(truncating: player.followIndex ?? -1) == index
            let marked = recallPresent ? false : (model.highlightIndex() == index || flashed || readHere)
            let markText = readerMarkLine(marks, index: index, surah: model.number, copy: copy)
            let practice = model.practice.value
            let range: ClosedRange<Int>? = practice.rangeEnabled ? (Int(practice.startAyah) - 1)...(Int(practice.endAyah) - 1) : nil
            let data = AyahRowData(
                index: index, number: Int(ayah.numberInSurah), ayah: plain, translation: translation,
                footnotes: view.showsTranslation ? model.footnotesOf(ayah) : nil,
                status: rdStatus(model.statusOf(ayah)), weak: model.isWeak(ayah), hasNote: model.hasNote(ayah),
                marked: marked, range: rangePosition(index, range),
                markLine: markText.map { [$0.start, $0.end] }, markSpoken: markText?.spoken ?? "",
                arabicHidden: hidden,
                translationMissing: index == 0 && model.translationMissing.value.boolValue,
                follow: follow, playing: player.active && player.isPlaying,
                meaningsOn: prefs.wordMeanings && !recallPresent, meaningWord: meaningWord,
                tajweed: prefs.tajweed, face: prefs.face, size: prefs.size,
                similar: prefs.similarMode == SimilarMarksMode.marks && !recallPresent && SimilarService.shared.hasSimilar(surah: model.number, ayah: Int(ayah.numberInSurah)),
                color: recallPresent ? nil : AyahColorInfo.of(surah: model.number, ayah: Int(ayah.numberInSurah)),
                voiceWord: voiceWord,
                label: view.showsAyahLabel ? ReaderView.companion.ayahLabel(surah: Int32(model.number), ayah: ayah.numberInSurah) : nil
            )
            let callbacks = AyahRowCallbacks(select: actions.select, more: actions.more, retryTranslation: { model.vm.retryTranslation() },
                                             wordTap: actions.wordTap, openNote: actions.openNote)
            AyahRowView(data: data, sajdaValue: marks?.sajda, callbacks: callbacks).equatable()
        }
    }
}

/// The quiet line «Джуз 2 · Хизб 3» above an ayah: only where a juz or a whole hizb starts inside the list (no quarters, no page). It is not
/// the first line of a surah unless a juz or hizb starts exactly at its ayah 1 and the surah is not the first.
@MainActor func readerMarkLine(_ marks: AyahMarks?, index: Int, surah: Int, copy: Copy) -> MarkLine? {
    guard let marks else { return nil }
    if index == 0 && surah == 1 { return nil }
    let quarter = marks.hizbQuarter.map { Int($0.int32Value) }
    let hizb: KotlinInt? = (quarter.map { ($0 - 1) % 4 == 0 } ?? false) ? marks.hizbQuarter : nil
    guard marks.juz != nil || hizb != nil else { return nil }
    return copy.mushaf.markLine(marks: AyahMarks(juz: marks.juz, hizbQuarter: hizb, page: nil, sajda: nil))
}
