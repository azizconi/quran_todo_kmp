import SwiftUI

extension QhQuranFace {
    /// Line height of the Quran text as a multiple of the font size, per face (UX26-F, about 1.9-2.2). Measured on the whole Quran
    /// (19,514 distinct words shaped with HarfBuzz): the ink above the baseline plus the ink below it of the worst words, so that
    /// shadda with harakat and the pause marks do not touch the line above. Nastaliq has tall strokes and needs more than 2.2.
    var readingLineFactor: CGFloat {
        switch self {
        case .amiri: return 2.2
        case .madinah: return 1.9
        case .scheherazade: return 2.2
        case .lateef: return 1.9
        case .naskh: return 1.9
        case .nastaliq: return 2.6
        case .ruqaa: return 2.2
        }
    }
}

/// How a hidden ayah is veiled (the "Recall" step). `hidden` is the amount of the veil (1 = hidden, 0 = shown) and is meant to be
/// animated by the owner with `withAnimation`; `shown` are the words that stay sharp whatever the amount.
struct QuranVeil: Equatable {
    var hidden: CGFloat
    var shown: Set<Int>
    /// The "first letters" level: the first letter of every veiled word is drawn in its place.
    var letters = false
    /// Words a tap opened: a thin gold line under them.
    var peeked: Set<Int> = []
    /// Opacity of the veiled text at full veil (0.35 for the ayah being recalled, 0.6 for one that waits).
    var coveredAlpha: CGFloat = 0.35
}

/// The anchor of one word, for a popover over it (word meanings): set `anchoredWord` and read the preference.
struct QuranWordAnchorKey: PreferenceKey {
    static var defaultValue: Anchor<CGRect>?
    static func reduce(value: inout Anchor<CGRect>?, nextValue: () -> Anchor<CGRect>?) { value = value ?? nextValue() }
}

/// The sign at the end of an ayah in the reader, ﴿٢٥٥﴾: gold brackets and the number in `numberColor` (the status of the ayah); a weak ayah
/// gets a small dot after it. It sits at the end of the last line, as in the mushaf.
struct AyahEndSignSpec: Equatable {
    var number: Int
    var numberColor: Color
    var weak: Bool
    /// What a screen reader says for the sign: «Аят 255».
    var spoken: String
    /// M5, mode "Colour": the number in the ink of its group on the fill of the group (nil: as always).
    var tint: SimilarShade?
}

/// One ayah, word by word, right to left, in the chosen reading face and size.
///
/// - tajweed colours from `ayah.tajweed` when `showTajweed` (only the colour changes);
/// - `currentWord`: the word being recited gets a wash (the owner animates it with `withAnimation`/`.animation`);
/// - `accentWords`: words drawn in the accent colour with a faint wash (the differing words of a similar verse);
/// - `veil`: hidden words of the recall (blur + opacity per word, first letters, peek underline);
/// - `onWordTap`: a tap on a word (seek, meaning popover, peek); without it the ayah is a single static accessibility element;
/// - `endMarker`: the ayah number in a round marker after the last word.
///
/// Performance: the model is a cached value (`QuranAyahDisplay`); a word is one small `Text`; attributed strings of coloured words are
/// cached per ayah, word and theme; the layout measures each word once per pass. A row is `Equatable`, so a parent that re-renders for
/// another reason does not re-lay-out an ayah that did not change.
struct QuranText: View, Equatable {
    @Environment(\.qh) private var qh
    @Environment(\.quranTextCentered) private var centered
    @ScaledMetric(relativeTo: .body) private var fontSize: CGFloat = 28

    let ayah: QuranAyahDisplay
    let face: QhQuranFace
    let readingSize: CGFloat
    var showTajweed = false
    var currentWord: Int?
    var accentWords: Set<Int> = []
    /// M5, mode "Colour": the words that differ from the closest similar place, in the ink of the group on its fill.
    var tintWords: Set<Int> = []
    var tint: SimilarShade?
    /// Words the voice check found wrong (a word skipped or said instead of another): the "due" colour with a faint wash.
    var flaggedWords: Set<Int> = []
    var anchoredWord: Int?
    var veil: QuranVeil?
    var endMarker = false
    /// The sign ﴿٢٥٥﴾ after the last word (the reader); it takes the place of `endMarker`'s ring.
    var endSign: AyahEndSignSpec?
    var color: Color?
    var onWordTap: ((Int) -> Void)?
    /// A plain ayah (no wash, veil, accent, tap or anchored word) is drawn as ONE `Text` built once per ayah and style (the reader: a
    /// long surah has hundreds of them). Anything that needs a word of its own keeps the word-by-word layout.
    var single = false

    init(ayah: QuranAyahDisplay, face: QhQuranFace, readingSize: CGFloat = 28, showTajweed: Bool = false, currentWord: Int? = nil,
         accentWords: Set<Int> = [], flaggedWords: Set<Int> = [], anchoredWord: Int? = nil, veil: QuranVeil? = nil, endMarker: Bool = false, endSign: AyahEndSignSpec? = nil, color: Color? = nil,
         onWordTap: ((Int) -> Void)? = nil, single: Bool = false, tintWords: Set<Int> = [], tint: SimilarShade? = nil) {
        self.single = single
        self.tintWords = tintWords
        self.tint = tint
        self.ayah = ayah
        self.face = face
        self.readingSize = readingSize
        self.showTajweed = showTajweed
        self.currentWord = currentWord
        self.accentWords = accentWords
        self.flaggedWords = flaggedWords
        self.anchoredWord = anchoredWord
        self.veil = veil
        self.endMarker = endMarker
        self.endSign = endSign
        self.color = color
        self.onWordTap = onWordTap
        _fontSize = ScaledMetric(wrappedValue: readingSize, relativeTo: .body)
    }

    static func == (a: QuranText, b: QuranText) -> Bool {
        a.ayah.id == b.ayah.id && a.ayah.text == b.ayah.text && a.ayah.tajweed.count == b.ayah.tajweed.count && a.face == b.face && a.readingSize == b.readingSize
            && a.showTajweed == b.showTajweed && a.currentWord == b.currentWord && a.accentWords == b.accentWords && a.tintWords == b.tintWords && a.tint == b.tint && a.flaggedWords == b.flaggedWords
            && a.anchoredWord == b.anchoredWord && a.veil == b.veil && a.endMarker == b.endMarker && a.endSign == b.endSign && a.color == b.color
            && (a.onWordTap == nil) == (b.onWordTap == nil) && a.single == b.single
    }

    private var isPlain: Bool {
        single && onWordTap == nil && currentWord == nil && accentWords.isEmpty && tintWords.isEmpty && flaggedWords.isEmpty && anchoredWord == nil
            && veil == nil && !endMarker
    }

    var body: some View {
        if isPlain {
            QuranRunText(ayah: ayah, face: face, fontSize: fontSize, ink: color ?? qh.colors.ink, tajweed: showTajweed, endSign: endSign)
        } else {
            wordByWord
        }
    }

    @ViewBuilder private var wordByWord: some View {
        let c = qh.colors
        let ink = color ?? c.ink
        let lineHeight = fontSize * face.readingLineFactor
        let font = Font.custom(face.postScriptName, fixedSize: fontSize)
        let tapping = onWordTap != nil
        WordFlowLayout(lineHeight: lineHeight, spacing: fontSize * 0.28, centered: centered) {
            ForEach(ayah.words, id: \.index) { word in
                let sharp = veil == nil || veil!.shown.contains(word.index)
                QuranWordView(
                    word: word,
                    ayahID: ayah.id,
                    font: font,
                    face: face,
                    fontSize: fontSize,
                    ink: ink,
                    inkSecondary: c.inkSecondary,
                    dark: qh.isDark,
                    tajweed: showTajweed,
                    accent: flaggedWords.contains(word.index) ? c.due : (tintWords.contains(word.index) ? tint?.ink : (accentWords.contains(word.index) ? c.primary : nil)),
                    wash: word.index == currentWord ? c.goldContainer : (flaggedWords.contains(word.index) ? c.dueContainer : (tintWords.contains(word.index) ? tint?.fill : (accentWords.contains(word.index) ? c.primaryContainer.opacity(0.5) : nil))),
                    veilAmount: veil.map { sharp ? 0 : $0.hidden } ?? 0,
                    veiled: veil != nil,
                    coveredAlpha: veil?.coveredAlpha ?? 1,
                    letters: veil?.letters == true,
                    underline: veil?.peeked.contains(word.index) == true ? c.gold : nil,
                    anchored: anchoredWord == word.index,
                    tap: tapping ? { onWordTap?(word.index) } : nil
                )
            }
            if let endSign {
                AyahEndSign(spec: endSign, face: face, fontSize: fontSize)
            } else if endMarker {
                AyahEndMarker(number: ayah.ayah, size: fontSize * 0.9)
            }
        }
        .frame(maxWidth: .infinity, alignment: .trailing)
        .environment(\.layoutDirection, .leftToRight)
        .modifier(StaticAccessibility(enabled: !tapping, label: endSign.map { "\($0.spoken). \(ayah.text)" } ?? ayah.text))
    }
}

/// The plain ayah as one `Text(AttributedString)`: right to left, the tajweed colours in the runs, the end sign ﴿٢٥٥﴾ at the end of the
/// last line. The attributed string is cached per ayah, face, size, tajweed and colours (`QuranRunCache`), so scrolling never builds it twice.
private struct QuranRunText: View {
    @Environment(\.qh) private var qh
    @Environment(\.quranTextCentered) private var centered
    let ayah: QuranAyahDisplay
    let face: QhQuranFace
    let fontSize: CGFloat
    let ink: Color
    let tajweed: Bool
    let endSign: AyahEndSignSpec?

    var body: some View {
        let built = QuranRunCache.built(ayah: ayah, face: face, fontSize: fontSize, ink: ink, tajweed: tajweed, endSign: endSign,
                                        dark: qh.isDark, gold: qh.colors.gold, due: qh.colors.due)
        // The line height of the word layout (`readingLineFactor`): the font's own height plus the rest as line spacing, half of it above
        // the first line and half under the last, so a row costs what it cost word by word.
        let extra = max(fontSize * face.readingLineFactor - built.naturalLineHeight, 0)
        Text(built.text)
            .environment(\.layoutDirection, .rightToLeft)
            .multilineTextAlignment(centered ? .center : .leading)
            .lineSpacing(extra)
            .padding(.vertical, extra / 2)
            .fixedSize(horizontal: false, vertical: true)
            .frame(maxWidth: .infinity, alignment: centered ? .center : .trailing)
            .environment(\.layoutDirection, .leftToRight)
            .accessibilityElement(children: .ignore)
            .accessibilityLabel(Text(endSign.map { "\($0.spoken). \(ayah.text)" } ?? ayah.text))
            .accessibilityAddTraits(.isStaticText)
    }
}

private final class RunBox {
    let text: AttributedString
    let naturalLineHeight: CGFloat
    init(_ text: AttributedString, _ height: CGFloat) { self.text = text; naturalLineHeight = height }
}

private enum QuranRunCache {
    static let cache: NSCache<NSString, RunBox> = {
        let c = NSCache<NSString, RunBox>()
        c.countLimit = 1500
        return c
    }()

    static func built(ayah: QuranAyahDisplay, face: QhQuranFace, fontSize: CGFloat, ink: Color, tajweed: Bool, endSign: AyahEndSignSpec?,
                      dark: Bool, gold: Color, due: Color) -> RunBox {
        let useTajweed = tajweed && !ayah.tajweed.isEmpty
        var key = "\(ayah.id)|\(ayah.text.utf16.count)|\(face.postScriptName)|\(fontSize)|\(useTajweed ? 1 : 0)|\(dark ? 1 : 0)|\(ink)"
        if let endSign { key += "|\(endSign.number)|\(endSign.weak ? 1 : 0)|\(endSign.numberColor)|t\(endSign.tint?.index ?? -1)" }
        if let hit = cache.object(forKey: key as NSString) { return hit }

        var out = AttributedString()
        for (i, word) in ayah.words.enumerated() {
            if i > 0 { out += AttributedString(" ") }
            var part = AttributedString(QuranGlyphs.prepare(word.text, face: face))
            part.foregroundColor = ink
            if useTajweed {
                for run in word.tajweed {
                    let range = NSRange(location: run.start, length: run.end - run.start)
                    if let r = Range(range, in: part) { part[r].foregroundColor = TajweedPalette.color(run.rule, dark: dark) }
                }
            }
            out += part
        }
        out.font = Font.custom(face.postScriptName, fixedSize: fontSize)
        if let endSign {
            // Isolated left to right, so the sign reads as it did in its own view: ﴿ number ﴾.
            var signed = AttributedString("\u{00A0}\u{2066}")
            signed.foregroundColor = ink
            var open = AttributedString("\u{FD3F}")
            open.foregroundColor = gold
            var number = AttributedString(AyahEndSign.arabicIndic(endSign.number))
            number.foregroundColor = endSign.tint?.ink ?? endSign.numberColor
            if let tint = endSign.tint { number.backgroundColor = tint.fill }
            number.inlinePresentationIntent = .stronglyEmphasized
            var close = AttributedString("\u{FD3E}")
            close.foregroundColor = gold
            signed += open + number + close
            if endSign.weak {
                var dot = AttributedString("\u{00A0}\u{25CF}")
                dot.foregroundColor = due
                signed += dot
            }
            var end = AttributedString("\u{2069}")
            end.foregroundColor = ink
            signed += end
            signed.font = Font.custom(face.postScriptName, fixedSize: fontSize * 0.72)
            out += signed
        }
        let height = UIFont(name: face.postScriptName, size: fontSize)?.lineHeight ?? fontSize * 1.6
        let box = RunBox(out, height)
        cache.setObject(box, forKey: key as NSString)
        return box
    }
}

private struct StaticAccessibility: ViewModifier {
    let enabled: Bool
    let label: String
    func body(content: Content) -> some View {
        if enabled {
            content.accessibilityElement(children: .ignore).accessibilityLabel(Text(label)).accessibilityAddTraits(.isStaticText)
        } else {
            content
        }
    }
}

// MARK: - A word

private final class AttributedBox {
    let value: AttributedString
    init(_ value: AttributedString) { self.value = value }
}

private enum AttributedCache {
    static let cache: NSCache<NSString, AttributedBox> = {
        let c = NSCache<NSString, AttributedBox>()
        c.countLimit = 6000
        return c
    }()
}

private struct QuranWordView: View, Equatable {
    let word: QuranWordDisplay
    let ayahID: Int
    let font: Font
    let face: QhQuranFace
    let fontSize: CGFloat
    let ink: Color
    let inkSecondary: Color
    let dark: Bool
    let tajweed: Bool
    let accent: Color?
    let wash: Color?
    let veilAmount: CGFloat
    let veiled: Bool
    let coveredAlpha: CGFloat
    let letters: Bool
    let underline: Color?
    let anchored: Bool
    let tap: (() -> Void)?

    static func == (a: QuranWordView, b: QuranWordView) -> Bool {
        a.ayahID == b.ayahID && a.word == b.word && a.face == b.face && a.fontSize == b.fontSize && a.ink == b.ink && a.dark == b.dark
            && a.tajweed == b.tajweed && a.accent == b.accent && a.wash == b.wash && a.veilAmount == b.veilAmount
            && a.veiled == b.veiled && a.coveredAlpha == b.coveredAlpha && a.letters == b.letters && a.underline == b.underline
            && a.anchored == b.anchored && (a.tap == nil) == (b.tap == nil)
    }

    private var content: Text {
        let shown = QuranGlyphs.prepare(word.text, face: face)
        guard tajweed, !word.tajweed.isEmpty else { return Text(verbatim: shown) }
        let key = "\(ayahID)-\(word.index)-\(dark ? 1 : 0)-\(face == .madinah ? 1 : 0)" as NSString
        if let hit = AttributedCache.cache.object(forKey: key) { return Text(hit.value) }
        var attributed = AttributedString(shown)
        for run in word.tajweed {
            let range = NSRange(location: run.start, length: run.end - run.start)
            if let r = Range(range, in: attributed) {
                attributed[r].foregroundColor = TajweedPalette.color(run.rule, dark: dark)
            }
        }
        AttributedCache.cache.setObject(AttributedBox(attributed), forKey: key)
        return Text(attributed)
    }

    var body: some View {
        let base = content
            .font(font)
            .foregroundStyle(accent ?? ink)
            .padding(.horizontal, 1)
            .background {
                if let wash { RoundedRectangle(cornerRadius: 6, style: .continuous).fill(wash).padding(.vertical, 2) }
            }
        Group {
            if veiled {
                base
                    .opacity(1 - (1 - coveredAlpha) * veilAmount)
                    .blur(radius: 14 * veilAmount)
                    .overlay(alignment: .trailing) {
                        if letters, let letter = word.firstLetter {
                            // The first letter in its joined (initial) form: a zero width joiner after it, as the word itself starts.
                            Text(verbatim: letter + "\u{200D}").font(font).foregroundStyle(inkSecondary).opacity(veilAmount)
                                .padding(.horizontal, 1).allowsHitTesting(false)
                        }
                    }
                    .overlay(alignment: .bottom) {
                        if let underline {
                            Capsule().fill(underline).frame(height: 1.5).padding(.horizontal, 2).offset(y: -fontSize * 0.28)
                        }
                    }
            } else {
                base
            }
        }
        .anchorPreference(key: QuranWordAnchorKey.self, value: .bounds) { anchored ? $0 : nil }
        .modifier(WordTap(tap: tap))
    }
}

private struct WordTap: ViewModifier {
    let tap: (() -> Void)?
    func body(content: Content) -> some View {
        if let tap {
            content.contentShape(Rectangle().inset(by: -4)).onTapGesture(perform: tap).accessibilityAddTraits(.isButton)
        } else {
            content
        }
    }
}

/// The ayah number in a round marker (gold ring), at the end of the last line.
struct AyahEndMarker: View {
    @Environment(\.qh) private var qh
    let number: Int
    var size: CGFloat = 26

    var body: some View {
        ZStack {
            Circle().strokeBorder(qh.colors.gold.opacity(0.8), lineWidth: 1.2)
            Circle().strokeBorder(qh.colors.gold.opacity(0.35), lineWidth: 0.8).padding(2.5)
            Text("\(number)")
                .font(.custom("Manrope-Bold", fixedSize: size * (number >= 100 ? 0.32 : 0.4)))
                .monospacedDigit()
                .foregroundStyle(qh.colors.inkSecondary)
        }
        .frame(width: size, height: size)
        .accessibilityHidden(true)
    }
}

/// ﴿٢٥٥﴾ in the face of the text: the brackets gold, the number bold in the colour of the status of the ayah.
struct AyahEndSign: View {
    @Environment(\.qh) private var qh
    let spec: AyahEndSignSpec
    let face: QhQuranFace
    let fontSize: CGFloat

    private var attributed: AttributedString {
        var open = AttributedString("\u{FD3F}")
        open.foregroundColor = qh.colors.gold
        var number = AttributedString(Self.arabicIndic(spec.number))
        number.foregroundColor = spec.tint?.ink ?? spec.numberColor
        if let tint = spec.tint { number.backgroundColor = tint.fill }
        number.inlinePresentationIntent = .stronglyEmphasized
        var close = AttributedString("\u{FD3E}")
        close.foregroundColor = qh.colors.gold
        var out = open + number + close
        if spec.weak {
            var dot = AttributedString("\u{00A0}\u{25CF}")
            dot.foregroundColor = qh.colors.due
            out += dot
        }
        return out
    }

    var body: some View {
        Text(attributed)
            .font(Font.custom(face.postScriptName, fixedSize: fontSize * 0.72))
            .fixedSize()
            .padding(.trailing, fontSize * 0.1)
            .environment(\.layoutDirection, .leftToRight)
            .accessibilityHidden(true)
    }

    /// 255 -> ٢٥٥ (Eastern Arabic digits, as the mushaf prints it).
    static func arabicIndic(_ n: Int) -> String {
        String(String(n).unicodeScalars.map { Character(UnicodeScalar(0x0660 + ($0.value - 48))!) })
    }
}

extension EnvironmentValues {
    /// The Arabic of `QuranText` in the middle of its width instead of at the right edge (the big ayah of the lesson on a wide window).
    @Entry var quranTextCentered = false
}
