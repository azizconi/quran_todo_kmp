import ComposeApp
import SwiftUI
import UIKit

/// One page: skeleton, then the page drawn as an image (words, headers, Bismillahs) with the underlays of the picked and sounding ayah
/// under it; hidden ayahs of "Check yourself" and «По памяти» are blurred and come into focus as they open.
struct MushafPageView: View {
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(Copy.self) private var copy
    let page: Int
    let model: MushafModel
    let selected: AyahRef?
    let playing: AyahRef?
    let flash: AyahRef?
    let looks: [AyahRef: AyahLook]
    /// «По памяти»: the hidden ayah being read (a strip under it fills as it is read: `memoryProgress` 0...1) and the wrong words of the
    /// opened ayahs (0-based indices, with the number of words the check knows: they are coloured only when that matches the page).
    var memoryCurrent: AyahRef?
    var memoryProgress: Double = 0
    var memoryFlagged: [AyahRef: (words: Set<Int>, count: Int)] = [:]
    /// The words opened by «Подсказка» that are not mistakes (drawn in gold), and how many words of the current ayah the hints have opened.
    var memoryHinted: [AyahRef: (words: Set<Int>, count: Int)] = [:]
    var memoryHintedOpen = 0
    /// «Текст виден»: the word the voice is on (the words before it are as they were, the word itself is in the accent colour).
    var followWord: FollowWord?
    /// How the hidden words look: blurred, only their first letter, or not at all.
    var memoryVeil: MemoryVeil = .outline
    let top: CGFloat
    let bottom: CGFloat
    /// The widest block of the page (an iPad lets one page grow with its room).
    var maxBlock: CGFloat = MushafLayout.maxBlock
    /// The page number under the last line steps aside for the listening pill.
    var showsNumber = true
    /// Reports where the sounding / read ayah is on this page (its lines, in page points = screen points), or nil.
    var onReadingRect: ((CGRect?) -> Void)?
    let active: Bool
    /// The zoom of this page (1 for every page but the one in view); from 1.5 on the page in view is drawn again, sharper (one page only).
    var zoom: CGFloat = 1
    let onTap: (AyahRef) -> Void
    /// A double tap at a point of the page (zoom in around it, or back to 1x); the pinch and the pan belong to `MushafZoomHost`.
    var zoomEnabled = false
    var onDouble: (CGPoint) -> Void = { _ in }
    let onLong: (AyahRef) -> Void
    let onBlank: () -> Void
    let onOpenText: () -> Void

    private enum PageState { case loading, ready(MushafPageData), missing }
    @State private var state = PageState.loading
    @State private var sprites: PageSprites?
    @State private var lineArt: LineArt?
    @State private var origin: CGPoint = .zero
    @State private var attempt = 0
    /// M5: the colours of the similar ayahs of this page (nil: the mode is not Colour, or nothing to colour).
    @State private var coloring: PageColoring?

    var body: some View {
        GeometryReader { geo in
            let size = geo.size
            let bodyHeight = max(size.height - top - bottom, 100)
            ZStack(alignment: .topLeading) {
                switch state {
                case .loading: skeleton(size)
                case .missing: missing(size)
                case .ready(let data): pageBody(size: size, bodyHeight: bodyHeight, data: data)
                }
                Text("\(page)").qhText({ $0.label }, color: { $0.inkTertiary }).monospacedDigit()
                    .frame(width: size.width).offset(y: numberY(size: size, bodyHeight: bodyHeight))
                    .opacity(showsNumber ? 1 : 0)
                    .animation(reduced ? nil : .easeOut(duration: 0.2), value: showsNumber)
                    .accessibilityHidden(true)
            }
            .frame(width: size.width, height: size.height)
            .background(qh.colors.readerBg)
            .environment(\.layoutDirection, .leftToRight)
        }
        .accessibilityElement(children: .contain)
        .accessibilityLabel(copy.pages.pageOf(page: Int32(page)))
        .task(id: page) {
            coloring = nil
            do { for try await v in IosUi.shared.similarColor.coloringFlow(page: Int32(page)) { coloring = v } } catch {}
        }
        .task(id: "\(page)-\(attempt)-\(active)-\(model.edition.value.key)") {
            guard active else { return }
            model.vm.ensureText(page: Int32(page))
            // Another font of the mushaf (the «Aa» sheet): the page keeps what it shows until the new font is there.
            if case .ready(let shown) = state, shown.edition == model.edition.value { return }
            if let data = await MushafPageService.shared.load(page, force: attempt > 0) {
                state = .ready(data)
            } else if case .ready = state {
                // Not reachable in the new font: the placeholder, as for any page that cannot be had.
                state = .missing
            } else {
                state = .missing
            }
        }
    }

    /// The page number sits under the last line: in the room below the body, or, when the page is squeezed and its lines run past the body
    /// (the «По памяти» summary panel), right under the last line, so it never lands on the text.
    private func numberY(size: CGSize, bodyHeight: CGFloat) -> CGFloat {
        let normal = size.height - bottom + 8
        guard case .ready(let data) = state, let layout = sprites?.layout else { return normal }
        let slot = MushafLayout.slotHeight(body: bodyHeight, glyph: layout.glyphSize, lineCount: Int(data.page.lineCount))
        let areaTop = top + MushafLayout.pageTop(height: bodyHeight, slot: slot, lineCount: layout.lineCount)
        let pageEnd = areaTop + CGFloat(layout.lineCount) * slot
        return max(normal, pageEnd + 2)
    }

    @ViewBuilder private func pageBody(size: CGSize, bodyHeight: CGFloat, data: MushafPageData) -> some View {
        let compact = model.compact.value.boolValue, wide = model.fullWidth.value.boolValue
        let block = MushafLayout.blockWidth(screen: size.width, maxBlock: maxBlock, compact: compact, fullWidth: wide)
        let glyph = MushafLayout.glyphSize(block: block, compact: compact)
        let prefs = ReadingPrefs.shared
        // The Quran text arrives after a cold start; the page is drawn again (in the reading face) once it is there.
        let textReady = !model.arabicNames.value.isEmpty && model.textPages.value.contains(KotlinInt(int: Int32(page)))
        let sharp = zoom >= 1.5 && looks.isEmpty
        // The looks of the ayahs are not in the key: hiding, opening and colouring a word are SwiftUI changes of its image.
        let key = "\(page)-\(Int(size.width))-\(Int(bodyHeight))-\(prefs.style.storageValue)-\(qh.isDark)-\(textReady)-\(sharp)-\(data.fontPath)-\(compact)-\(wide)"
        let slot = MushafLayout.slotHeight(body: bodyHeight, glyph: sprites?.layout.glyphSize ?? glyph, lineCount: Int(data.page.lineCount))
        ZStack(alignment: .topLeading) {
            if let sprites {
                let layout = sprites.layout
                let areaTop = top + MushafLayout.pageTop(height: bodyHeight, slot: slot, lineCount: layout.lineCount)
                let left = (size.width - layout.blockWidth) / 2
                underlays(layout, left: left, top: areaTop, slot: slot)
                if let lineArt {
                    ForEach(lineArt.items) { item in
                        let center = areaTop + CGFloat(item.line - 1) * slot + slot / 2
                        if item.isHeader {
                            let geo = MushafHeaderGeometry(width: layout.blockWidth, height: MushafHeaderGeometry.height(slot: slot, glyph: layout.glyphSize))
                            MushafHeaderFrame(geo: geo, name: item.image, gold: qh.colors.gold)
                                .offset(x: left, y: center - geo.height / 2)
                        } else {
                            Image(uiImage: item.image).resizable().frame(width: item.image.size.width, height: item.image.size.height)
                                .offset(y: center - item.image.size.height / 2)
                        }
                    }
                }
                if let coloring, !coloring.groups.isEmpty {
                    SimilarEndCircles(layout: layout, coloring: coloring, left: left, areaTop: areaTop, slot: slot)
                }
                words(sprites, left: left, areaTop: areaTop, slot: slot)
                    .id(sprites.version)
                    .transition(.opacity)
                    .onChange(of: readingRect(layout, left: left, areaTop: areaTop, slot: slot).map { $0.offsetBy(dx: origin.x, dy: origin.y) },
                              initial: true) { _, rect in
                        onReadingRect?(rect)
                    }
                TouchCatcher(onTap: { point in
                    if let key = colorCircle(at: point, layout: layout, left: left, areaTop: areaTop, slot: slot) {
                        Track.tap("mushaf_similar_circle")
                        IosUi.shared.similarColor.openFromColor(key: key, source: ColorSource.badge)
                    } else if let ref = hit(point, layout: layout, left: left, areaTop: areaTop, slot: slot) { onTap(ref) } else { onBlank() }
                }, onLong: { point in
                    if let ref = hit(point, layout: layout, left: left, areaTop: areaTop, slot: slot) {
                        QhHaptics.shared.perform(.longPress)
                        onLong(ref)
                    }
                }, zoomEnabled: zoomEnabled, onDouble: onDouble)
                .id(zoomEnabled)
            } else {
                skeleton(size)
            }
        }
        // Where the page sits on the screen: the reading rect is handed out in screen points (the floating mic steps off it).
        .onGeometryChange(for: CGPoint.self) { $0.frame(in: .global).origin } action: { if onReadingRect != nil { origin = $0 } }
        .task(id: key) { await render(data: data, size: size, bodyHeight: bodyHeight, block: block, glyph: glyph, sharp: sharp) }
    }

    /// Every word at its place on its line. A hidden ayah is blurred (its shape stays, its words cannot be read) and comes into focus
    /// when it opens; in «По памяти» the words open one by one as they are read.
    private func words(_ sprites: PageSprites, left: CGFloat, areaTop: CGFloat, slot: CGFloat) -> some View {
        let c = qh.colors
        let layout = sprites.layout
        let blur = layout.glyphSize * 0.32
        var read: [AyahRef: Int] = [:]
        if let ref = memoryCurrent {
            // + 1e-6: k / n * n may come out as k - 0.0000001 and then a word would open one step late.
            read[ref] = max(Int((memoryProgress * Double(layout.wordCount(of: ref)) + 1e-6).rounded(.down)), memoryHintedOpen)
        }
        var gilded: [AyahRef: Set<Int>] = [:]
        for (ref, hinted) in memoryHinted where layout.wordCount(of: ref) == hinted.count {
            gilded[ref] = Set(hinted.words.map { $0 + 1 })
        }
        let veil = memoryVeil
        // The word index of the voice, scaled to the words the page draws for the ayah (they are the same count in practice).
        var voiceAt: (ref: AyahRef, position: Int)?
        if let f = followWord {
            let count = max(layout.wordCount(of: f.ref), 1)
            let index = f.of == count ? f.index : Int((Double(f.index) / Double(max(f.of, 1)) * Double(count)).rounded(.down))
            voiceAt = (f.ref, min(max(index, 0), count - 1) + 1)
        }
        var wrong: [AyahRef: Set<Int>] = [:]
        for (ref, flagged) in memoryFlagged where layout.wordCount(of: ref) == flagged.count {
            wrong[ref] = Set(flagged.words.map { $0 + 1 })
        }
        return ZStack(alignment: .topLeading) {
            ForEach(Array(layout.words.enumerated()), id: \.offset) { i, w in
                let sprite = sprites.words[i]
                let look: AyahLook = {
                    let given = looks[w.key] ?? .normal
                    if given == .hidden, !w.isEnd, let n = read[w.key], w.position <= n { return .normal }
                    return given
                }()
                let veiled = look == .hidden || look == .waiting
                let isWrong = !w.isEnd && wrong[w.key]?.contains(w.position) == true
                let isHinted = !w.isEnd && !isWrong && gilded[w.key]?.contains(w.position) == true
                let isVoice = !w.isEnd && voiceAt.map { $0.ref == w.key && $0.position == w.position } == true
                let color: Color = w.isEnd || isVoice ? c.primary : (look == .hard || isWrong ? c.due : isHinted ? c.gold : c.ink)
                // The first letters and the blank take the place of the blur (the ayah-end markers stay as they are).
                let letters = veiled && !w.isEnd && veil == .firstLetters
                let blank = veiled && !w.isEnd && veil == .blank
                let alpha: Double = look == .dimmed ? 0.4 : (look == .hidden ? 0.55 : (look == .waiting ? 0.4 : 1))
                let spriteAlpha: Double = letters || blank ? 0 : alpha
                let center = areaTop + CGFloat(w.line - 1) * slot + slot * 0.5
                ZStack(alignment: .topLeading) {
                    Image(uiImage: sprite.image)
                        .renderingMode(sprite.isMarker || (sprite.isColored && !(look == .hard || isWrong || isHinted || isVoice)) ? .original : .template)
                        .resizable()
                        .foregroundStyle(color)
                        .frame(width: sprite.image.size.width, height: sprite.image.size.height)
                        .blur(radius: veiled && !letters && !blank ? blur : 0)
                        .opacity(spriteAlpha)
                        // A word opens right after it is said: a short ease-out (0.2 s, was 0.55 s ease-in-out whose first half is barely visible).
                        .animation(reduced ? nil : .easeOut(duration: 0.12), value: veiled)
                        .animation(reduced ? nil : .easeOut(duration: 0.3), value: spriteAlpha)
                        .animation(reduced ? nil : .easeOut(duration: 0.3), value: isWrong || isHinted || look == .hard)
                        .offset(x: left + w.x - sprite.pad, y: center - sprite.image.size.height / 2)
                    if letters {
                        // Only the first letter, in ink, at the size and face of the page, at the right edge of the word's place.
                        // A printed page draws glyph codes: the letter comes from the bundled text, in the Madinah face, at the reading size.
                        let size = w.readingFont == w.fontName ? w.size : w.size * 0.8
                        let font = UIFont(name: w.readingFont, size: size) ?? .systemFont(ofSize: size)
                        Text(MemoryVeils.shared.firstLetter(word: w.reading))
                            .font(Font(font as CTFont))
                            .foregroundStyle(c.ink)
                            .frame(width: w.width, height: font.lineHeight, alignment: .trailing)
                            .opacity(look == .waiting ? 0.45 : 1)
                            .offset(x: left + w.x, y: center - font.lineHeight / 2)
                            .transition(.opacity)
                    }
                }
            }
        }
        .allowsHitTesting(false)
    }

    private func render(data: MushafPageData, size: CGSize, bodyHeight: CGFloat, block: CGFloat, glyph: CGFloat, sharp: Bool) async {
        let ink = PageInk(qh.colors)
        let dark = qh.isDark
        // A colour font (the tajweed one) in the palette of the theme.
        let colored = data.edition.colored
        let data = data.with(fontName: data.fontName(dark: dark))
        // Zoomed in, the one page in view is drawn at twice the pixel density (never more); the images are scaled up on the screen.
        let scale = UIScreen.main.scale * (sharp ? 2 : 1)
        var texts: [AyahRef: [String]] = [:]
        // The page is printed: the glyphs of its own KFGQPC font, as on paper (owner 2026-12-03: the reading face left wide gaps on the
        // mushaf lines and small letters; the font of the settings is for the list reader only). The bundled text only feeds the
        // first-letter veil, drawn in the Madinah face, which has no usable glyph for U+06DF: the sukun that stands for it (ReaderModel).
        for (k, v) in model.vm.wordTexts(page: data.page) {
            texts[AyahRef(k)] = v.map { $0.replacingOccurrences(of: "\u{06DF}", with: "\u{0652}") }
        }
        let names = model.arabicNames.value
        let face: QhQuranFace? = nil
        let old = sprites
        let oldArt = lineArt
        // Measured and drawn off the main thread, so turning focus on or off never stalls the animation of the lines.
        let result = await Task.detached(priority: .userInitiated) { () -> (PageSprites, LineArt, Bool) in
            let built = MushafLayout.build(data: data, glyphSize: glyph, blockWidth: block,
                                           arabicName: { names[KotlinInt(int: Int32($0))] ?? "" },
                                           textFace: face, wordTexts: texts,
                                           maxLineHeight: bodyHeight / CGFloat(max(Int(data.page.lineCount), 1)))
            // Only the height changed (focus): the same words at the same size, so the images stay and the lines just move.
            if let old, old.scale == scale, old.isDark == dark, old.layout.blockWidth == built.blockWidth,
               abs(old.layout.glyphSize - built.glyphSize) < 0.01, old.layout.words.count == built.words.count,
               old.layout.headerNames == built.headerNames, old.layout.headerSize == built.headerSize,
               zip(old.layout.words, built.words).allSatisfy({ $0.text == $1.text && $0.fontName == $1.fontName && $0.x == $1.x }) {
                // The same images too: a new image in the same place would cross-fade and show the line twice while it moves.
                let art = oldArt ?? MushafRenderer.lineArt(built, width: size.width, ink: ink, scale: scale)
                return (PageSprites(layout: built, words: old.words, scale: scale, isDark: dark, version: old.version), art, true)
            }
            let words = MushafRenderer.sprites(built, ink: ink, scale: scale, colored: colored)
            let art = MushafRenderer.lineArt(built, width: size.width, ink: ink, scale: scale)
            return (PageSprites(layout: built, words: words, scale: scale, isDark: dark, version: (old?.version ?? 0) + 1), art, false)
        }.value
        guard !Task.isCancelled else { return }
        if result.2 {
            // Only the layout object is new (same numbers): no animation of its own, the lines are already moving.
            sprites = result.0
            lineArt = result.1
        } else {
            withAnimation(reduced ? nil : .easeOut(duration: 0.25)) {
                sprites = result.0
                lineArt = result.1
            }
        }
    }

    private func readingRect(_ layout: MushafLayout, left: CGFloat, areaTop: CGFloat, slot: CGFloat) -> CGRect? {
        guard onReadingRect != nil, let ref = playing else { return nil }
        let rects = layout.spans(of: ref).map {
            CGRect(x: left + $0.left, y: areaTop + CGFloat($0.line - 1) * slot, width: $0.right - $0.left, height: slot)
        }
        guard let first = rects.first else { return nil }
        return rects.dropFirst().reduce(first) { $0.union($1) }
    }

    /// The coloured circle of an ayah end under the finger (a 44 pt target at least), or nil: a tap on it opens the sheet of similar ayahs.
    private func colorCircle(at point: CGPoint, layout: MushafLayout, left: CGFloat, areaTop: CGFloat, slot: CGFloat) -> AyahKey? {
        guard let coloring, !coloring.groups.isEmpty else { return nil }
        var best: (key: AyahKey, distance: CGFloat)?
        for w in layout.words where w.isEnd {
            let key = AyahKey(surah: Int32(w.key.surah), ayah: Int32(w.key.ayah))
            guard coloring.get(key: key) != nil else { continue }
            let cx = left + w.x + w.width / 2, cy = areaTop + CGFloat(w.line - 1) * slot + slot * 0.5
            let distance = hypot(point.x - cx, point.y - cy)
            if distance <= max(22, SimilarEndCircles.diameter(w, slot: slot) / 2), distance < (best?.distance ?? .greatestFiniteMagnitude) { best = (key, distance) }
        }
        return best?.key
    }

    private func hit(_ point: CGPoint, layout: MushafLayout, left: CGFloat, areaTop: CGFloat, slot: CGFloat) -> AyahRef? {
        let x = point.x - left
        let y = point.y - areaTop
        guard y >= 0 else { return nil }
        let line = Int(y / slot) + 1
        guard (1...layout.lineCount).contains(line) else { return nil }
        return layout.ayah(atX: x, line: line)
    }

    private func underlays(_ layout: MushafLayout, left: CGFloat, top: CGFloat, slot: CGFloat) -> some View {
        let c = qh.colors
        let pad = layout.glyphSize * 0.12
        let gold = c.gold.opacity(c.isDark ? 0.30 : 0.24)
        // The picked ayah: the same wash as a picked row of the text reader (primary at 8 %, radius 16).
        let pick = c.primary.opacity(c.isDark ? 0.16 : 0.08)
        let current: AyahRef? = model.check.value?.current.map { AyahRef($0.key) } ?? memoryCurrent
        let entries: [(AyahRef?, Color, CGFloat)] = [
            (selected, pick, 16), (flash, gold, layout.glyphSize * 0.28), (current, gold, layout.glyphSize * 0.28),
            (playing, c.primary.opacity(c.isDark ? 0.30 : 0.18), layout.glyphSize * 0.28)]
        return ZStack(alignment: .topLeading) {
            ForEach(Array(entries.enumerated()), id: \.offset) { _, entry in
                if let ref = entry.0 {
                    ForEach(Array(layout.spans(of: ref).enumerated()), id: \.offset) { _, span in
                        RoundedRectangle(cornerRadius: entry.2, style: .continuous).fill(entry.1)
                            .frame(width: span.right - span.left + 2 * pad, height: slot * 0.8)
                            .offset(x: left + span.left - pad, y: top + CGFloat(span.line - 1) * slot + slot * 0.1)
                    }
                }
            }
        }
        .allowsHitTesting(false)
        .animation(reduced ? nil : .easeOut(duration: 0.2), value: selected)
        .animation(reduced ? nil : .easeOut(duration: 0.2), value: playing)
    }

    private func skeleton(_ size: CGSize) -> some View {
        // The rule of waiting: nothing for 300 ms, then the lines, "Loading…" after 5 s.
        QhLoadingGate(loading: true, skeleton: {
            VStack(spacing: 14) {
                ForEach(0..<15, id: \.self) { i in
                    Skeleton(shape: Capsule()).frame(width: size.width * (i % 5 == 4 ? 0.55 : 0.82), height: 16)
                }
            }
        }) { EmptyView() }
        .frame(width: size.width).padding(.top, top + 24)
    }

    private func missing(_ size: CGSize) -> some View {
        // A symbol with "Try again" and "Read as text" (a drawing never goes over the text of the Quran).
        QhStateView(screen: .mushaf, kind: .error, onAction: { Track.tap("mushaf_state_loading"); state = .loading; attempt += 1 }, onSecondary: QhSecondaryAction(onOpenText))
            .frame(width: size.width).padding(.top, top)
    }
}

/// A transparent view that reports the position of a tap and of a long press (SwiftUI gestures do not say where), in the coordinates of
/// the page (a zoomed page is scaled by its scroll view, so the point is still the word under the finger). With the zoom option on it also
/// carries the double tap; with it off the tap is not held back for a second one.
struct TouchCatcher: UIViewRepresentable {
    let onTap: (CGPoint) -> Void
    let onLong: (CGPoint) -> Void
    var zoomEnabled = false
    var onDouble: (CGPoint) -> Void = { _ in }

    func makeUIView(context: Context) -> UIView {
        let view = UIView()
        view.backgroundColor = .clear
        let c = context.coordinator
        let tap = UITapGestureRecognizer(target: c, action: #selector(Coordinator.tapped(_:)))
        let long = UILongPressGestureRecognizer(target: c, action: #selector(Coordinator.longPressed(_:)))
        long.minimumPressDuration = 0.45
        tap.require(toFail: long)
        view.addGestureRecognizer(tap)
        view.addGestureRecognizer(long)
        if zoomEnabled {
            let double = UITapGestureRecognizer(target: c, action: #selector(Coordinator.doubleTapped(_:)))
            double.numberOfTapsRequired = 2
            tap.require(toFail: double)
            view.addGestureRecognizer(double)
        }
        return view
    }

    func updateUIView(_ uiView: UIView, context: Context) { context.coordinator.parent = self }
    func makeCoordinator() -> Coordinator { Coordinator(self) }

    final class Coordinator: NSObject {
        var parent: TouchCatcher
        init(_ parent: TouchCatcher) { self.parent = parent }

        @objc func tapped(_ g: UITapGestureRecognizer) { parent.onTap(g.location(in: g.view)) }
        @objc func doubleTapped(_ g: UITapGestureRecognizer) { parent.onDouble(g.location(in: g.view)) }
        @objc func longPressed(_ g: UILongPressGestureRecognizer) { if g.state == .began { Track.gesture("long_press", "mushaf_ayah"); parent.onLong(g.location(in: g.view)) } }
    }
}

/// A surah header: two gold rounded frames, a diamond and two dots at each end, the name in the middle. Drawn by SwiftUI, so its
/// height follows the line height with the same animation as the lines.
struct MushafHeaderFrame: View {
    let geo: MushafHeaderGeometry
    let name: UIImage
    let gold: Color

    var body: some View {
        let h = geo.height, w = geo.width
        ZStack {
            RoundedRectangle(cornerRadius: geo.corner, style: .circular).inset(by: 0.75).stroke(gold, lineWidth: 1.5)
            RoundedRectangle(cornerRadius: max(geo.corner - 4, 0), style: .circular).inset(by: 4).stroke(gold.opacity(0.55), lineWidth: 1)
            ForEach([-1.0, 1.0], id: \.self) { side in
                let cx = side < 0 ? geo.inset : w - geo.inset
                Diamond().fill(gold).frame(width: geo.half * 2, height: geo.half * 2).position(x: cx, y: h / 2)
                ForEach([-1.0, 1.0], id: \.self) { d in
                    Circle().fill(gold.opacity(0.8)).frame(width: 3.2, height: 3.2).position(x: cx + d * geo.half * 2.2, y: h / 2)
                }
            }
            Image(uiImage: name).resizable().scaledToFit()
                .frame(maxWidth: max(geo.room, 1), maxHeight: min(name.size.height, h * 0.9))
        }
        .frame(width: w, height: h)
    }
}

private struct Diamond: Shape {
    func path(in r: CGRect) -> Path {
        Path { p in
            p.move(to: CGPoint(x: r.midX, y: r.minY)); p.addLine(to: CGPoint(x: r.maxX, y: r.midY))
            p.addLine(to: CGPoint(x: r.midX, y: r.maxY)); p.addLine(to: CGPoint(x: r.minX, y: r.midY)); p.closeSubpath()
        }
    }
}
