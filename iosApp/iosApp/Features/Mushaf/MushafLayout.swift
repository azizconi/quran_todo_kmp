import ComposeApp
import CoreText
import SwiftUI
import UIKit

/// An ayah by surah and number (Kotlin `AyahKey`, as a Swift value).
struct AyahRef: Hashable {
    let surah: Int
    let ayah: Int
    init(_ surah: Int, _ ayah: Int) { self.surah = surah; self.ayah = ayah }
    init(_ key: AyahKey) { surah = Int(key.surah); ayah = Int(key.ayah) }
    var kotlin: AyahKey { AyahKey(surah: Int32(surah), ayah: Int32(ayah)) }
}

/// How an ayah is drawn: as it is, dimmed (outside "Check yourself"), marked hard, or hidden (the one being recalled, the ones waiting).
enum AyahLook: Equatable { case normal, dimmed, hard, hidden, waiting }

struct PlacedWordS {
    let key: AyahRef
    let line: Int
    let x: CGFloat
    let width: CGFloat
    let text: String
    let fontName: String
    let size: CGFloat
    let isEnd: Bool
    /// The number of an ayah end drawn as a round marker (`text` is then empty); 0 for a word.
    let marker: Int
    /// The place of the word in its ayah (1-based, as the page data numbers it).
    let position: Int
    /// The word as letters, for the first-letter veil of «По памяти»: `text` itself in a reading face; on a printed page (glyphs of the
    /// page font, `text` is then a glyph code) the bundled text, drawn in the Madinah face. Empty when the text is not known.
    var reading: String = ""
    var readingFont: String = ""
}

struct AyahSpanS { let key: AyahRef; let line: Int; let left: CGFloat; let right: CGFloat }

/// Everything horizontal about a page, worked out once for a page, a block width and a glyph size (port of Kotlin `PageLayout` and
/// `buildPageLayout`): the measured glyph of every word and its x, the headers, the Bismillahs. The lines are placed by the screen when
/// it draws, so a changing height never measures a text again.
final class MushafLayout {
    let page: Int
    let lineCount: Int
    let blockWidth: CGFloat
    let glyphSize: CGFloat
    private(set) var words: [PlacedWordS] = []
    private(set) var headers: [(line: Int, surah: Int)] = []
    private(set) var bismillahs: [Int] = []
    private(set) var spans: [AyahSpanS] = []
    private var byLine: [Int: [PlacedWordS]] = [:]
    let faceFont: String
    let headerSize: CGFloat

    /// Width of the round ayah-end marker, in the text size.
    static let markerEm: CGFloat = 0.9
    static let maxLineEm: CGFloat = 15.85, fitMargin: CGFloat = 1.015, naturalGapEm: CGFloat = 0.045, centerGapEm: CGFloat = 0.2
    /// The space between two words drawn in a reading face, in glyph sizes: tight, as in a printed mushaf, so the widest line fits with
    /// bigger letters (0.22 left the words small and far apart).
    static let textGapEm: CGFloat = 0.12
    static let fullLineShare: CGFloat = 0.9, minSlot: CGFloat = 1.38, maxSlot: CGFloat = 2.3, sideMargin: CGFloat = 14, maxBlock: CGFloat = 520

    /// The compact 1421 print (`MushafFontChoice.v2Compact`): the same glyphs with a narrow margin and no spare room on the widest line, so
    /// they come out larger (`PageGeometry` of the shared module has the same numbers).
    static let compactSideMargin: CGFloat = 6, compactFitMargin: CGFloat = 1.0

    /// The side margin of the block: none for the full width (the lines go to the edges of the screen), a narrow one for the compact print.
    static func sideMargin(compact: Bool, fullWidth: Bool) -> CGFloat { fullWidth ? 0 : (compact ? compactSideMargin : sideMargin) }
    static func glyphSize(block: CGFloat, compact: Bool = false) -> CGFloat { block / (maxLineEm * (compact ? compactFitMargin : fitMargin)) }
    static func blockWidth(screen: CGFloat, maxBlock limit: CGFloat = maxBlock, compact: Bool = false, fullWidth: Bool = false) -> CGFloat {
        min(max(screen - 2 * sideMargin(compact: compact, fullWidth: fullWidth), 1), limit)
    }
    /// How much larger the compact glyphs are than the plain ones on a phone `screen` points wide (for the samples of the picker).
    static func compactGain(screen: CGFloat = 390) -> CGFloat {
        glyphSize(block: blockWidth(screen: screen, compact: true), compact: true) / glyphSize(block: blockWidth(screen: screen))
    }
    static func slotHeight(body: CGFloat, glyph: CGFloat, lineCount: Int = 15) -> CGFloat {
        min(max(body / CGFloat(lineCount), minSlot * glyph), maxSlot * glyph)
    }

    /// Measures `data` at `glyphSize` in a block `blockWidth` wide. With `textFace` a word is the text `wordTexts` gives for it, drawn in that
    /// face (the same as the list reader), an ayah end is a round marker; the size is then fitted to the widest line and to `maxLineHeight`
    /// (the height of a line, 0 for no limit). Ayahs without texts keep the glyphs of the page font.
    static func build(data: MushafPageData, glyphSize: CGFloat, blockWidth: CGFloat, arabicName: (Int) -> String,
                      textFace: QhQuranFace?, wordTexts: [AyahRef: [String]], maxLineHeight: CGFloat = 0, fitted: Bool = false) -> MushafLayout {
        MushafLayout(data: data, glyphSize: glyphSize, blockWidth: blockWidth, arabicName: arabicName, textFace: textFace, wordTexts: wordTexts,
                     maxLineHeight: maxLineHeight, fitted: fitted)
    }

    private init(data: MushafPageData, glyphSize inputGlyph: CGFloat, blockWidth: CGFloat, arabicName: (Int) -> String,
                 textFace: QhQuranFace?, wordTexts: [AyahRef: [String]], maxLineHeight: CGFloat, fitted: Bool) {
        let page = data.page
        self.page = Int(page.number)
        self.lineCount = Int(page.lineCount)
        self.blockWidth = blockWidth
        self.faceFont = (textFace ?? QhQuranFace.madinah).postScriptName
        var glyphSize = inputGlyph
        let isText = textFace != nil

        func uifont(_ name: String, _ size: CGFloat) -> UIFont { MushafFonts.uiFont(name: name, size: size) ?? UIFont.systemFont(ofSize: size) }
        func width(_ text: String, _ font: UIFont) -> CGFloat {
            let line = CTLineCreateWithAttributedString(NSAttributedString(string: text, attributes: [.font: font]))
            return CTLineGetTypographicBounds(line, nil, nil, nil).rounded(.up)
        }

        // Words as drawn: the glyph of the page font, or the text of the reading face.
        struct Raw { let word: MushafWord; let text: String; let font: String; let isText: Bool; let isMarker: Bool; var reading = "" }
        var lines: [(number: Int, raws: [Raw])] = []
        for line in page.lines {
            if case .words(let w) = onEnum(of: line) {
                let raws: [Raw] = w.words.map { word in
                    let key = AyahRef(Int(word.surah), Int(word.ayah))
                    if let face = textFace, let texts = wordTexts[key] {
                        if word.isAyahEnd { return Raw(word: word, text: "", font: face.postScriptName, isText: true, isMarker: true) }
                        if texts.indices.contains(Int(word.position) - 1) {
                            return Raw(word: word, text: texts[Int(word.position) - 1], font: face.postScriptName, isText: true, isMarker: false)
                        }
                    }
                    // The printed page: the glyph of the page font; the bundled text is kept for the first-letter veil.
                    let reading = word.isAyahEnd ? "" : (wordTexts[key].flatMap { $0.indices.contains(Int(word.position) - 1) ? $0[Int(word.position) - 1] : nil } ?? "")
                    return Raw(word: word, text: word.glyph, font: data.fontName, isText: false, isMarker: false, reading: reading)
                }
                lines.append((Int(w.number), raws))
            }
        }

        func measure(_ glyph: CGFloat) -> (widths: [[CGFloat]], naturals: [CGFloat], max: CGFloat) {
            let gap = (isText ? Self.textGapEm : Self.naturalGapEm) * glyph
            var cache: [String: CGFloat] = [:]
            var widths: [[CGFloat]] = [], naturals: [CGFloat] = []
            for line in lines {
                let ws = line.raws.map { raw -> CGFloat in
                    let size = raw.isText ? glyph * 0.8 : glyph
                    if raw.isMarker { return (Self.markerEm * size).rounded(.up) }
                    let key = "\(raw.font)|\(size)|\(raw.text)"
                    if let c = cache[key] { return c }
                    let w = width(raw.text, uifont(raw.font, size)); cache[key] = w; return w
                }
                widths.append(ws)
                naturals.append(ws.reduce(0, +) + gap * CGFloat(max(ws.count - 1, 0)))
            }
            return (widths, naturals, naturals.max() ?? 0)
        }

        var measured = measure(glyphSize)
        if isText, !fitted, measured.max > 0 {
            let fit = min(max(blockWidth / measured.max * 0.995, 0.6), 1.3)
            glyphSize *= fit
            measured = measure(glyphSize)
        } else if measured.max > blockWidth, measured.max > 0, glyphSize > 1 {
            glyphSize *= blockWidth / measured.max * 0.995
            measured = measure(glyphSize)
        }
        // Tall faces (Nastaliq, Ruqaa) must not grow out of their line.
        var headerSize = glyphSize * 0.95
        if isText, maxLineHeight > 0, let face = textFace {
            // The slot actually drawn is at most `maxSlot` glyphs high, so the cap follows the glyph size (a few rounds settle it).
            func cap(_ glyph: CGFloat) -> CGFloat { min(maxLineHeight, Self.maxSlot * glyph) }
            for _ in 0..<3 {
                let tall = uifont(face.postScriptName, glyphSize * 0.8).lineHeight
                let limit = cap(glyphSize) * 0.95
                if tall <= limit { break }
                glyphSize *= limit / tall
            }
            measured = measure(glyphSize)
            let header = uifont(face.postScriptName, glyphSize * 0.95).lineHeight
            headerSize = glyphSize * 0.95 * min(1, cap(glyphSize) * 0.7 / header)
        }
        self.glyphSize = glyphSize
        self.headerSize = headerSize

        let naturalGap = (isText ? Self.textGapEm : Self.naturalGapEm) * glyphSize
        func isFull(_ natural: CGFloat) -> Bool {
            self.page > 2 && natural >= measured.max * (isText ? 0.7 : Self.fullLineShare)
        }
        let fullGaps: [CGFloat] = zip(measured.naturals, measured.widths).filter { isFull($0.0) && $0.1.count > 1 }
            .map { (blockWidth - $0.1.reduce(0, +)) / CGFloat($0.1.count - 1) }
        let centerGap = fullGaps.isEmpty ? Self.centerGapEm * glyphSize
            : min(max(fullGaps.reduce(0, +) / CGFloat(fullGaps.count), naturalGap), Self.centerGapEm * glyphSize * 2)

        var placed: [PlacedWordS] = []
        for (index, line) in lines.enumerated() {
            let ws = measured.widths[index]
            let xs = Self.place(ws, block: blockWidth, justify: isFull(measured.naturals[index]), centerGap: centerGap)
            for (i, raw) in line.raws.enumerated() {
                placed.append(PlacedWordS(key: AyahRef(Int(raw.word.surah), Int(raw.word.ayah)), line: line.number, x: xs[i], width: ws[i],
                                          text: raw.text, fontName: raw.font, size: raw.isText ? glyphSize * 0.8 : glyphSize, isEnd: raw.word.isAyahEnd,
                                          marker: raw.isMarker ? Int(raw.word.ayah) : 0, position: Int(raw.word.position),
                                          reading: raw.isText ? raw.text : raw.reading,
                                          readingFont: raw.isText ? raw.font : QhQuranFace.madinah.postScriptName))
            }
        }
        words = placed
        byLine = Dictionary(grouping: placed, by: \.line)
        for line in page.lines {
            switch onEnum(of: line) {
            case .surahHeader(let h): headers.append((Int(h.number), Int(h.surah)))
            case .bismillah(let b): bismillahs.append(Int(b.number))
            case .words: break
            }
        }
        headerNames = headers.reduce(into: [:]) { $0[$1.surah] = arabicName($1.surah) }
        for number in byLine.keys.sorted() {
            var current: AyahRef?; var left: CGFloat = 0, right: CGFloat = 0
            for w in byLine[number]! {
                if w.key != current {
                    if let c = current { spans.append(AyahSpanS(key: c, line: number, left: left, right: right)) }
                    current = w.key; left = w.x; right = w.x + w.width
                } else { left = min(left, w.x); right = max(right, w.x + w.width) }
            }
            if let c = current { spans.append(AyahSpanS(key: c, line: number, left: left, right: right)) }
        }
    }

    private(set) var headerNames: [Int: String] = [:]

    /// `PageGeometry.place`: the left edges of the words of one line, in reading order (the first word is at the right).
    static func place(_ widths: [CGFloat], block: CGFloat, justify: Bool, centerGap: CGFloat) -> [CGFloat] {
        let n = widths.count
        guard n > 0 else { return [] }
        let sum = widths.reduce(0, +)
        let gap: CGFloat
        var right: CGFloat
        if justify, n > 1 { gap = max((block - sum) / CGFloat(n - 1), 0); right = block }
        else { gap = centerGap; let total = sum + gap * CGFloat(n - 1); right = block - (block - total) / 2 }
        var xs = [CGFloat](repeating: 0, count: n)
        for i in 0..<n { xs[i] = right - widths[i]; right = xs[i] - gap }
        return xs
    }

    func spans(of key: AyahRef) -> [AyahSpanS] { spans.filter { $0.key == key } }

    /// The words of `key` on this page (ayah ends left out).
    func wordCount(of key: AyahRef) -> Int { words.filter { $0.key == key && !$0.isEnd }.count }

    /// Per line, the stretch of the first `count` words of `key` on this page, in reading order (the «По памяти» strip).
    func spans(of key: AyahRef, firstWords count: Int) -> [AyahSpanS] {
        guard count > 0 else { return [] }
        let mine = words.filter { $0.key == key && !$0.isEnd }.sorted { $0.position < $1.position }.prefix(count)
        return Dictionary(grouping: mine, by: \.line).keys.sorted().map { line in
            let ws = mine.filter { $0.line == line }
            return AyahSpanS(key: key, line: line, left: ws.map(\.x).min() ?? 0, right: ws.map { $0.x + $0.width }.max() ?? 0)
        }
    }

    /// The ayah under the point (`x` in block coordinates) on line `line`; a tap between two words takes the nearer one.
    func ayah(atX x: CGFloat, line: Int) -> AyahRef? {
        guard let ws = byLine[line] else { return nil }
        var best: PlacedWordS?; var bestD = CGFloat.greatestFiniteMagnitude
        for w in ws {
            let d: CGFloat = x < w.x ? w.x - x : (x > w.x + w.width ? x - (w.x + w.width) : 0)
            if d < bestD { best = w; bestD = d }
        }
        return bestD <= glyphSize * 0.6 ? best?.key : nil
    }

    static func pageTop(height: CGFloat, slot: CGFloat, lineCount: Int) -> CGFloat { max((height - CGFloat(lineCount) * slot) / 2, 0) }
}

// MARK: - Drawing

struct PageInk {
    let ink: UIColor, inkSecondary: UIColor, primary: UIColor, due: UIColor, gold: UIColor
    init(_ c: QhColors) { ink = UIColor(c.ink); inkSecondary = UIColor(c.inkSecondary); primary = UIColor(c.primary); due = UIColor(c.due); gold = UIColor(c.gold) }
}

/// The drawing of the parts of a page (word sprites, markers, Bismillahs, header names); pure CoreText/UIKit, safe on any thread.
enum MushafRenderer {
    /// The ayah end as in the list (`AyahEndMarker`): two gold rings and the number, a plain circle `w.width` wide.
    private static func drawMarker(_ w: PlacedWordS, cx: CGFloat, cy: CGFloat, alpha: CGFloat, ink: PageInk, ctx: CGContext) {
        let d = w.width
        let ring = CGRect(x: cx - d / 2, y: cy - d / 2, width: d, height: d)
        ctx.setLineWidth(max(d * 0.046, 0.8)); ctx.setStrokeColor(ink.gold.withAlphaComponent(0.8 * alpha).cgColor)
        ctx.strokeEllipse(in: ring.insetBy(dx: d * 0.023, dy: d * 0.023))
        ctx.setLineWidth(max(d * 0.03, 0.6)); ctx.setStrokeColor(ink.gold.withAlphaComponent(0.35 * alpha).cgColor)
        ctx.strokeEllipse(in: ring.insetBy(dx: d * 0.096, dy: d * 0.096))
        let size = d * (w.marker >= 100 ? 0.32 : 0.4)
        let font = UIFont(name: "Manrope-Bold", size: size) ?? .boldSystemFont(ofSize: size)
        let text = NSAttributedString(string: "\(w.marker)", attributes: [.font: font, .foregroundColor: ink.inkSecondary.withAlphaComponent(alpha)])
        let s = text.size()
        text.draw(at: CGPoint(x: cx - s.width / 2, y: cy - s.height / 2))
    }
}

// MARK: - Sprites (one image per word)

/// The words of a page drawn one by one, so the screen can move a line (focus on and off), blur an ayah and open it again
/// (check yourself, «По памяти») and recolour a word with SwiftUI animations, without drawing the page again.
/// Words are alpha masks (drawn black, shown as templates tinted by the screen); ayah-end markers keep their own colours.
struct WordSprite {
    let image: UIImage
    /// The word's left edge inside the image (glyphs overhang their advance) and the image height (centred on the line).
    let pad: CGFloat
    let isMarker: Bool
    /// Drawn in the colours of a colour font: shown as it is unless the word is tinted (a mistake, a hint, a hard ayah).
    var isColored = false
}

struct PageSprites {
    let layout: MushafLayout
    let words: [WordSprite]
    let scale: CGFloat
    let isDark: Bool
    /// Changes whenever the word images were drawn again (another size, face or sharpness): the screen cross-fades then.
    let version: Int
}

/// The decorated lines: the Bismillahs and the surah names of the headers, as images that do not depend on the line height (the
/// header frame is drawn by SwiftUI, so it follows the line height smoothly when focus changes it).
struct LineArt {
    struct Item: Identifiable { let line: Int; let image: UIImage; let isHeader: Bool; var id: Int { line } }
    let items: [Item]
}

extension MushafRenderer {
    static func sprites(_ layout: MushafLayout, ink: PageInk, scale: CGFloat, colored: Bool = false) -> [WordSprite] {
        let format = UIGraphicsImageRendererFormat(); format.scale = scale; format.opaque = false
        let pad = (layout.glyphSize * 0.45).rounded(.up)
        return layout.words.map { w in
            if w.marker > 0 {
                let side = w.width + 2 * pad
                let image = UIGraphicsImageRenderer(size: CGSize(width: side, height: side), format: format).image { ctx in
                    drawMarker(w, cx: side / 2, cy: side / 2, alpha: 1, ink: ink, ctx: ctx.cgContext)
                }
                return WordSprite(image: image, pad: pad, isMarker: true)
            }
            let font = MushafFonts.uiFont(name: w.fontName, size: w.size) ?? .systemFont(ofSize: w.size)
            let height = (font.lineHeight + 2 * pad).rounded(.up)
            let image = UIGraphicsImageRenderer(size: CGSize(width: w.width + 2 * pad, height: height), format: format).image { _ in
                let text = NSAttributedString(string: w.text, attributes: [.font: font, .foregroundColor: UIColor.black])
                text.draw(at: CGPoint(x: pad, y: (height - font.lineHeight) / 2))
            }
            // A colour font (the tajweed one) keeps its colours: the screen tints the image only for a mistake or a hint.
            return WordSprite(image: colored ? image : image.withRenderingMode(.alwaysTemplate), pad: pad, isMarker: false, isColored: colored)
        }
    }

    /// The name of every header (fitted to the widest room a header can give) and every Bismillah.
    static func lineArt(_ layout: MushafLayout, width: CGFloat, ink: PageInk, scale: CGFloat) -> LineArt {
        let format = UIGraphicsImageRendererFormat(); format.scale = scale; format.opaque = false
        var items: [LineArt.Item] = layout.headers.map { h in
            let height = MushafHeaderGeometry(width: layout.blockWidth, height: layout.glyphSize * 1.9)
            let name = layout.headerNames[h.surah] ?? ""
            var font = UIFont(name: layout.faceFont, size: layout.headerSize) ?? .systemFont(ofSize: layout.headerSize)
            var text = NSAttributedString(string: name, attributes: [.font: font, .foregroundColor: ink.ink])
            var s = text.size()
            if s.width > height.room, height.room > 0 {
                let fit = layout.headerSize * height.room / s.width
                font = UIFont(name: layout.faceFont, size: fit) ?? .systemFont(ofSize: fit)
                text = NSAttributedString(string: name, attributes: [.font: font, .foregroundColor: ink.ink])
                s = text.size()
            }
            let size = CGSize(width: max(s.width.rounded(.up), 1), height: max(s.height.rounded(.up), 1))
            let image = UIGraphicsImageRenderer(size: size, format: format).image { _ in text.draw(at: .zero) }
            return LineArt.Item(line: h.line, image: image, isHeader: true)
        }
        let left = (width - layout.blockWidth) / 2
        for line in layout.bismillahs {
            var font = UIFont(name: layout.faceFont, size: layout.headerSize) ?? .systemFont(ofSize: layout.headerSize)
            var text = NSAttributedString(string: QuranDisplay.bismillahText, attributes: [.font: font, .foregroundColor: ink.ink])
            var s = text.size()
            if s.width > layout.blockWidth * 0.95 {
                let fit = layout.headerSize * layout.blockWidth * 0.95 / s.width
                font = UIFont(name: layout.faceFont, size: fit) ?? .systemFont(ofSize: fit)
                text = NSAttributedString(string: QuranDisplay.bismillahText, attributes: [.font: font, .foregroundColor: ink.ink])
                s = text.size()
            }
            let height = (s.height + layout.glyphSize).rounded(.up)
            let image = UIGraphicsImageRenderer(size: CGSize(width: width, height: height), format: format).image { _ in
                text.draw(at: CGPoint(x: left + (layout.blockWidth - s.width) / 2, y: (height - s.height) / 2))
            }
            items.append(LineArt.Item(line: line, image: image, isHeader: false))
        }
        return LineArt(items: items)
    }
}

/// The sizes of a surah header frame of a given height (the same numbers the drawn frame used).
struct MushafHeaderGeometry {
    let width: CGFloat, height: CGFloat
    var corner: CGFloat { height * 0.42 }
    var half: CGFloat { height * 0.17 }
    var inset: CGFloat { corner * 0.95 + half }
    var room: CGFloat { width - 2 * (inset + half * 2.2 + 6) }
    static func height(slot: CGFloat, glyph: CGFloat) -> CGFloat { min(slot * 0.84, glyph * 1.9) }
}
