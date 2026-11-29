import ComposeApp
import SwiftUI
import UIKit

/// One page: skeleton, then the page drawn as an image (words, headers, Bismillahs) with the underlays of the picked and sounding ayah
/// under it; hidden ayahs of "Check yourself" are a second, blurred image.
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
    let top: CGFloat
    let bottom: CGFloat
    let active: Bool
    /// The zoom of this page (1 for every page but the one in view); from 1.5 on the page in view is drawn again, sharper (one page only).
    var zoom: CGFloat = 1
    let onTap: (AyahRef) -> Void
    /// A double tap at a point of the page (zoom in around it, or back to 1x).
    var zoomEnabled = false
    var onDouble: (CGPoint, CGSize) -> Void = { _, _ in }
    var onPinch: (UIGestureRecognizer.State, CGFloat, CGPoint, CGPoint, CGSize) -> Void = { _, _, _, _, _ in }
    var onPan: (UIGestureRecognizer.State, CGSize, CGSize) -> Void = { _, _, _ in }
    let onLong: (AyahRef) -> Void
    let onBlank: () -> Void
    let onOpenText: () -> Void

    private enum PageState { case loading, ready(MushafPageData), missing }
    @State private var state = PageState.loading
    @State private var layout: MushafLayout?
    @State private var image: UIImage?
    @State private var hiddenImage: UIImage?
    @State private var attempt = 0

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
                    .frame(width: size.width).offset(y: size.height - bottom + 8)
                    .accessibilityHidden(true)
            }
            .frame(width: size.width, height: size.height)
            .background(qh.colors.readerBg)
            .environment(\.layoutDirection, .leftToRight)
        }
        .accessibilityElement(children: .contain)
        .accessibilityLabel(copy.pages.pageOf(page: Int32(page)))
        .task(id: "\(page)-\(attempt)-\(active)") {
            guard active else { return }
            if case .ready = state { return }
            if let data = await MushafPageService.shared.load(page, force: attempt > 0) { state = .ready(data) } else { state = .missing }
        }
    }

    @ViewBuilder private func pageBody(size: CGSize, bodyHeight: CGFloat, data: MushafPageData) -> some View {
        let block = MushafLayout.blockWidth(screen: size.width)
        let glyph = MushafLayout.glyphSize(block: block)
        let prefs = ReadingPrefs.shared
        let looksKey = looks.map { "\($0.key.surah):\($0.key.ayah)=\($0.value)" }.sorted().joined()
        // The Quran text arrives after a cold start; the page is drawn again (in the reading face) once it is there.
        let textReady = !model.arabicNames.value.isEmpty
        let sharp = zoom >= 1.5 && looks.isEmpty
        let key = "\(page)-\(Int(size.width))-\(Int(bodyHeight))-\(prefs.style.storageValue)-\(qh.isDark)-\(textReady)-\(looksKey)-\(sharp)"
        let slot = MushafLayout.slotHeight(body: bodyHeight, glyph: layout?.glyphSize ?? glyph, lineCount: Int(data.page.lineCount))
        ZStack(alignment: .topLeading) {
            if let layout {
                let areaTop = top + MushafLayout.pageTop(height: bodyHeight, slot: slot, lineCount: layout.lineCount)
                let left = (size.width - layout.blockWidth) / 2
                underlays(layout, left: left, top: areaTop, slot: slot)
                if let image { Image(uiImage: image).resizable().frame(width: size.width, height: bodyHeight).offset(y: top) }
                if let hiddenImage {
                    Image(uiImage: hiddenImage).resizable().frame(width: size.width, height: bodyHeight).offset(y: top)
                        .blur(radius: layout.glyphSize * 0.5)
                }
                TouchCatcher(onTap: { point in
                    if let ref = hit(point, layout: layout, size: size, bodyHeight: bodyHeight, slot: slot) { onTap(ref) } else { onBlank() }
                }, onLong: { point in
                    if let ref = hit(point, layout: layout, size: size, bodyHeight: bodyHeight, slot: slot) {
                        QhHaptics.shared.perform(.longPress)
                        onLong(ref)
                    }
                }, zoomEnabled: zoomEnabled, zoomed: zoom > 1.01, onDouble: onDouble, onPinch: onPinch, onPan: onPan)
                .id(zoomEnabled)
            } else {
                skeleton(size)
            }
        }
        .task(id: key) { await render(data: data, size: size, bodyHeight: bodyHeight, block: block, glyph: glyph, sharp: sharp) }
    }

    private func render(data: MushafPageData, size: CGSize, bodyHeight: CGFloat, block: CGFloat, glyph: CGFloat, sharp: Bool) async {
        let prefs = ReadingPrefs.shared
        let ink = PageInk(qh.colors)
        // Zoomed in, the one page in view is drawn at twice the pixel density (never more); the image is scaled up on the screen, so a
        // zoom costs one page of memory (about 37 MB at 3x display scale), not a bitmap per zoom level.
        let scale = UIScreen.main.scale * (sharp ? 2 : 1)
        var texts: [AyahRef: [String]] = [:]
        // The Madinah face has no usable glyph for U+06DF: draw the sukun that stands for it, as the list reader does (ReaderModel).
        let madinah = prefs.face == .madinah
        for (k, v) in model.vm.wordTexts(page: data.page) {
            texts[AyahRef(k)] = madinah ? v.map { $0.replacingOccurrences(of: "\u{06DF}", with: "\u{0652}") } : v
        }
        let built = MushafLayout.build(data: data, glyphSize: glyph, blockWidth: block, arabicName: { model.arabic($0) },
                                       textFace: prefs.face, wordTexts: texts,
                                       maxLineHeight: bodyHeight / CGFloat(max(Int(data.page.lineCount), 1)))
        let usedSlot = MushafLayout.slotHeight(body: bodyHeight, glyph: built.glyphSize, lineCount: built.lineCount)
        let imgSize = CGSize(width: size.width, height: bodyHeight)
        let looksCopy = looks
        let result = await Task.detached(priority: .userInitiated) { () -> (UIImage, UIImage?) in
            let visible = MushafRenderer.render(built, size: imgSize, slot: usedSlot, looks: looksCopy, hidden: false, ink: ink, scale: scale)
            let anyHidden = looksCopy.values.contains { $0 == .hidden || $0 == .waiting }
            let hid = anyHidden ? MushafRenderer.render(built, size: imgSize, slot: usedSlot, looks: looksCopy, hidden: true, ink: ink, scale: scale) : nil
            return (visible, hid)
        }.value
        layout = built
        withAnimation(reduced ? nil : .easeOut(duration: 0.2)) { image = result.0; hiddenImage = result.1 }
    }

    private func hit(_ point: CGPoint, layout: MushafLayout, size: CGSize, bodyHeight: CGFloat, slot: CGFloat) -> AyahRef? {
        let x = point.x - (size.width - layout.blockWidth) / 2
        let areaTop = top + MushafLayout.pageTop(height: bodyHeight, slot: slot, lineCount: layout.lineCount)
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
        let current: AyahRef? = model.check.value?.current.map { AyahRef($0.key) }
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
        QhStateView(screen: .mushaf, kind: .error, onAction: { state = .loading; attempt += 1 }, onSecondary: QhSecondaryAction(onOpenText))
            .frame(width: size.width).padding(.top, top)
    }
}

/// A transparent view that reports the position of a tap and of a long press (SwiftUI gestures do not say where). With the zoom option
/// on it also carries the pinch (around the fingers), the one-finger pan of a zoomed page and the double tap; with it off there is only the
/// tap, which is then not held back for a second one.
struct TouchCatcher: UIViewRepresentable {
    let onTap: (CGPoint) -> Void
    let onLong: (CGPoint) -> Void
    var zoomEnabled = false
    /// The page is zoomed: only then does the one-finger pan begin.
    var zoomed = false
    var onDouble: (CGPoint, CGSize) -> Void = { _, _ in }
    /// state, scale, the fingers at the start and now (both from the middle of the screen), the size of the screen.
    var onPinch: (UIGestureRecognizer.State, CGFloat, CGPoint, CGPoint, CGSize) -> Void = { _, _, _, _, _ in }
    /// state, translation on the screen, the size of the screen.
    var onPan: (UIGestureRecognizer.State, CGSize, CGSize) -> Void = { _, _, _ in }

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
            let pinch = UIPinchGestureRecognizer(target: c, action: #selector(Coordinator.pinched(_:)))
            let pan = UIPanGestureRecognizer(target: c, action: #selector(Coordinator.panned(_:)))
            pan.maximumNumberOfTouches = 1
            pan.delegate = c
            pinch.delegate = c
            view.addGestureRecognizer(double)
            view.addGestureRecognizer(pinch)
            view.addGestureRecognizer(pan)
        }
        return view
    }

    func updateUIView(_ uiView: UIView, context: Context) { context.coordinator.parent = self }
    func makeCoordinator() -> Coordinator { Coordinator(self) }

    final class Coordinator: NSObject, UIGestureRecognizerDelegate {
        var parent: TouchCatcher
        private var pinchStart = CGPoint.zero
        init(_ parent: TouchCatcher) { self.parent = parent }

        /// The whole screen: the page is full-bleed, and the zoom keeps it there.
        private func screen(_ g: UIGestureRecognizer) -> CGSize { g.view?.window?.bounds.size ?? UIScreen.main.bounds.size }
        private func fromMiddle(_ g: UIGestureRecognizer) -> CGPoint {
            let size = screen(g)
            let p = g.location(in: nil)
            return CGPoint(x: p.x - size.width / 2, y: p.y - size.height / 2)
        }

        @objc func tapped(_ g: UITapGestureRecognizer) { parent.onTap(g.location(in: g.view)) }
        @objc func doubleTapped(_ g: UITapGestureRecognizer) { parent.onDouble(fromMiddle(g), screen(g)) }
        @objc func longPressed(_ g: UILongPressGestureRecognizer) { if g.state == .began { parent.onLong(g.location(in: g.view)) } }
        @objc func pinched(_ g: UIPinchGestureRecognizer) {
            if g.state == .began { pinchStart = fromMiddle(g) }
            parent.onPinch(g.state, g.scale, pinchStart, fromMiddle(g), screen(g))
        }
        @objc func panned(_ g: UIPanGestureRecognizer) {
            let t = g.translation(in: nil)
            parent.onPan(g.state, CGSize(width: t.x, height: t.y), screen(g))
        }

        func gestureRecognizerShouldBegin(_ g: UIGestureRecognizer) -> Bool {
            g is UIPanGestureRecognizer ? parent.zoomed : true
        }
        func gestureRecognizer(_ a: UIGestureRecognizer, shouldRecognizeSimultaneouslyWith b: UIGestureRecognizer) -> Bool {
            a is UIPinchGestureRecognizer
        }
    }
}
