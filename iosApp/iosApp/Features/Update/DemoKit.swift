import ComposeApp
import SwiftUI

// MARK: - The demo framework (W2)
//
// A demo is a function of the place in its loop (`t`, 0...1) drawn on a `Canvas` in a fixed design box (`demoW` x `demoH` units). The
// clock is a `TimelineView` that runs while the page is the one on screen, the app is active and Reduce Motion is off; otherwise it
// stands on the still frame of the demo (`UpdateDemo.posterT`). The shapes use the theme colours, so dark mode needs nothing of its own.
// The Android twin is `DemoKit.kt`; both read the loops (`UpdateDemo.durationMs`) and write the same timelines.
// To reuse in a feature intro: write a `(Pen) -> Void` scene and put it into a `DemoPicture`.

typealias F = CGFloat

let demoW: F = 300
let demoH: F = 280

/// The small maths of the timelines (the twin of the Kotlin `DemoTimeline`).
enum DemoTimeline {
    static func clamp01(_ v: F) -> F { max(0, min(1, v)) }

    /// 0 before `start`, 1 after `end`, linear between.
    static func progress(_ t: F, _ start: F, _ end: F) -> F {
        end <= start ? (t >= end ? 1 : 0) : clamp01((t - start) / (end - start))
    }

    static func easeInOut(_ p: F) -> F { p * p * (3 - 2 * p) }
    static func easeOut(_ p: F) -> F { 1 - pow(1 - p, 3) }
    static func easeIn(_ p: F) -> F { p * p * p }

    /// Overshoots 1 and settles: the drop of a ribbon, the pop of a check.
    static func easeOutBack(_ p: F) -> F {
        let c1: F = 1.70158
        let c3 = c1 + 1
        let q = p - 1
        return 1 + c3 * q * q * q + c1 * q * q
    }

    static func between(_ t: F, _ start: F, _ end: F, _ from: F, _ to: F, _ ease: (F) -> F = easeInOut) -> F {
        from + (to - from) * ease(progress(t, start, end))
    }

    /// 0, up to 1 at the middle of the window, back to 0: a tap, a press, a flash.
    static func pulse(_ t: F, _ start: F, _ end: F) -> F {
        let p = progress(t, start, end)
        return (p <= 0 || p >= 1) ? 0 : sin(p * .pi)
    }

    /// 0 before the window, 1 inside it (soft edges of `edge`), 0 after.
    static func window(_ t: F, _ start: F, _ end: F, _ edge: F = 0.04) -> F {
        min(progress(t, start, start + edge), 1 - progress(t, end - edge, end))
    }

    /// The fade that hides the seam of the loop.
    static func loopAlpha(_ t: F, _ edge: F = 0.06) -> F { min(progress(t, 0, edge), 1 - progress(t, 1 - edge, 1)) }

    /// The place in the loop after `elapsed` seconds of playing.
    static func at(elapsed: TimeInterval, durationMs: Int) -> F {
        let ms = elapsed * 1000
        let cycle = ms.truncatingRemainder(dividingBy: Double(durationMs))
        return F(min(max(cycle / Double(durationMs), 0), 0.9999))
    }

    /// One value over the loop as keyframes `(time, value)`, eased between neighbours; before the first and after the last it holds.
    struct Keys {
        let frames: [(F, F)]
        init(_ frames: [(F, F)]) { self.frames = frames }

        func at(_ t: F) -> F {
            guard let first = frames.first, let last = frames.last else { return 0 }
            if t <= first.0 { return first.1 }
            if t >= last.0 { return last.1 }
            let next = frames.firstIndex { $0.0 > t } ?? (frames.count - 1)
            let a = frames[next - 1], b = frames[next]
            let span = b.0 - a.0
            let p = span <= 0 ? 1 : (t - a.0) / span
            return a.1 + (b.1 - a.1) * DemoTimeline.easeInOut(p)
        }
    }
}

func lerpF(_ a: F, _ b: F, _ f: F) -> F { a + (b - a) * f }

func lerpColor(_ a: Color, _ b: Color, _ f: F) -> Color { a.blended(with: b, by: Double(max(0, min(1, f)))) }

let surahNames = ["الفاتحة", "البقرة", "آل عمران", "النساء", "المائدة", "الأنعام"]

// MARK: - The picture

/// One demo as a picture: the soft stage, and the scene on it at the biggest size that fits. `label` is the one short line VoiceOver says.
struct DemoPicture: View {
    /// One loop in milliseconds and the still frame (`UpdateDemo` or `FeatureDemo`).
    let durationMs: Int
    let posterT: F
    let active: Bool
    let label: String
    /// The scene is a phone cut by the bottom of the stage: it sits on the bottom edge instead of floating in the middle.
    var anchorBottom = true
    /// Only the phone's screen, filling the whole picture (no stage, no drawn phone): for a picture shown inside a real-looking
    /// phone (`ShowcasePhone`), so there is never a phone in a phone.
    var bare = false
    let scene: (Pen) -> Void

    init(demo: UpdateDemo, active: Bool, label: String, anchorBottom: Bool = true, bare: Bool = false, scene: @escaping (Pen) -> Void) {
        self.init(durationMs: Int(demo.durationMs), posterT: F(demo.posterT), active: active, label: label, anchorBottom: anchorBottom,
                  bare: bare, scene: scene)
    }

    init(durationMs: Int, posterT: F, active: Bool, label: String, anchorBottom: Bool = true, bare: Bool = false,
         scene: @escaping (Pen) -> Void) {
        self.durationMs = durationMs
        self.posterT = posterT
        self.active = active
        self.label = label
        self.anchorBottom = anchorBottom
        self.bare = bare
        self.scene = scene
    }

    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(\.scenePhase) private var scenePhase
    @State private var startedAt = Date()

    private var running: Bool { active && scenePhase == .active && !reduced }

    var body: some View {
        let colors = qh.colors
        let face = ReadingPrefs.shared.face
        TimelineView(.animation(minimumInterval: 1.0 / 60.0, paused: !running)) { timeline in
            let t: F = running
                ? DemoTimeline.at(elapsed: timeline.date.timeIntervalSince(startedAt), durationMs: durationMs)
                : posterT
            Canvas { ctx, size in
                if bare {
                    // the phone's screen (its top-left corner in design units) at the top-left of the picture, as wide as it
                    var screen = ctx
                    let k = size.width / Pen.screenW
                    screen.fill(Path(CGRect(origin: .zero, size: size)), with: .color(colors.bg))
                    screen.translateBy(x: -(Pen.phoneX + Pen.bezel) * k, y: -(Pen.phoneTop + Pen.bezel) * k)
                    screen.scaleBy(x: k, y: k)
                    let alpha = DemoTimeline.loopAlpha(t)
                    if alpha > 0.002 {
                        screen.drawLayer { layer in
                            layer.opacity = Double(alpha)
                            scene(Pen(ctx: layer, t: t, c: colors, face: face, bare: true))
                        }
                    }
                    return
                }
                let stage = Path(roundedRect: CGRect(origin: .zero, size: size), cornerRadius: 28, style: .continuous)
                var base = ctx
                base.clip(to: stage)
                let top = colors.primaryContainer.opacity(colors.isDark ? 0.55 : 0.65)
                let bottom = colors.primaryContainer.opacity(colors.isDark ? 0.18 : 0.22)
                base.fill(Path(CGRect(origin: .zero, size: size)), with: .linearGradient(
                    Gradient(colors: [top, bottom]), startPoint: .zero, endPoint: CGPoint(x: 0, y: size.height)))
                // A phone sits on the bottom edge as big as the stage allows: its top about 9% under the top of the stage, its sides may
                // reach the edges (the stage clips the scene). Other pictures keep the whole design box in the middle.
                let k: F = anchorBottom
                    ? min(size.height * 0.91 / (demoH - Pen.phoneTop), size.width / 190)
                    : min(size.width / demoW, size.height / demoH)
                base.translateBy(x: (size.width - demoW * k) / 2, y: anchorBottom ? size.height - demoH * k : (size.height - demoH * k) / 2)
                base.scaleBy(x: k, y: k)
                let alpha = DemoTimeline.loopAlpha(t)
                if alpha > 0.002 {
                    base.drawLayer { layer in
                        layer.opacity = Double(alpha)
                        scene(Pen(ctx: layer, t: t, c: colors, face: face))
                    }
                }
                if anchorBottom {
                    // The crop looks meant: the last tenth of the stage melts into the colour of the stage itself.
                    var overlay = ctx
                    overlay.clip(to: stage)
                    let floor = lerpColor(colors.bg, colors.primaryContainer, colors.isDark ? 0.18 : 0.22)
                    let from = size.height * 0.9
                    overlay.fill(Path(CGRect(x: 0, y: from, width: size.width, height: size.height - from)),
                                 with: .linearGradient(Gradient(colors: [floor.opacity(0), floor.opacity(0.96)]),
                                                       startPoint: CGPoint(x: 0, y: from), endPoint: CGPoint(x: 0, y: size.height)))
                }
            }
        }
        .onAppear { startedAt = Date() }
        .onChange(of: running) { _, now in if now { startedAt = Date() } }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(label)
    }
}

// MARK: - The pen

/// The paintbrush of the scenes: the theme colours and a handful of shapes, all in design units (the twin of the Kotlin `Pen`).
struct Pen {
    let ctx: GraphicsContext
    let t: F
    let c: QhColors
    let face: QhQuranFace
    /// The picture is only the screen (`DemoPicture.bare`): `phone` draws its content without the body.
    var bare = false

    static let phoneX: F = 75
    static let phoneTop: F = 18
    static let phoneW: F = 150
    static let bezel: F = 4
    static let screenW: F = phoneW - 2 * bezel
    /// The height of the screen that shows on the stage (the phone is cut by its bottom edge).
    static let screenH: F = demoH - phoneTop - bezel

    private var screenW: F { Pen.screenW }
    private var screenH: F { Pen.screenH }

    // MARK: Timeline

    func ease(_ start: F, _ end: F, _ from: F, _ to: F, _ f: (F) -> F = DemoTimeline.easeInOut) -> F {
        DemoTimeline.between(t, start, end, from, to, f)
    }

    func p(_ start: F, _ end: F) -> F { DemoTimeline.progress(t, start, end) }

    // MARK: Groups and transforms

    /// Draws `block` as one thing at `alpha`.
    func layer(_ alpha: F, _ block: (Pen) -> Void) {
        if alpha <= 0.002 { return }
        if alpha >= 0.998 { block(self); return }
        ctx.drawLayer { layer in
            layer.opacity = Double(alpha)
            block(Pen(ctx: layer, t: t, c: c, face: face, bare: bare))
        }
    }

    /// `block` drawn under `transform` (a scale, a rotation, a clip).
    func transformed(_ transform: (inout GraphicsContext) -> Void, _ block: (Pen) -> Void) {
        var copy = ctx
        transform(&copy)
        block(Pen(ctx: copy, t: t, c: c, face: face, bare: bare))
    }

    func shifted(_ dx: F, _ dy: F, _ block: (Pen) -> Void) {
        transformed({ $0.translateBy(x: dx, y: dy) }, block)
    }

    func scaled(_ s: F, around pivot: CGPoint, _ block: (Pen) -> Void) {
        transformed({ g in
            g.translateBy(x: pivot.x, y: pivot.y)
            g.scaleBy(x: s, y: s)
            g.translateBy(x: -pivot.x, y: -pivot.y)
        }, block)
    }

    // MARK: Shapes

    private func shade(_ color: Color, _ alpha: F) -> GraphicsContext.Shading { .color(color.opacity(Double(alpha))) }

    func rr(_ x: F, _ y: F, _ w: F, _ h: F, _ r: F, _ color: Color, _ alpha: F = 1) {
        guard w > 0, h > 0 else { return }
        ctx.fill(Path(roundedRect: CGRect(x: x, y: y, width: w, height: h), cornerRadius: min(r, min(w, h) / 2), style: .continuous), with: shade(color, alpha))
    }

    func rrStroke(_ x: F, _ y: F, _ w: F, _ h: F, _ r: F, _ color: Color, _ width: F, _ alpha: F = 1) {
        ctx.stroke(Path(roundedRect: CGRect(x: x, y: y, width: w, height: h), cornerRadius: min(r, min(w, h) / 2), style: .continuous),
                   with: shade(color, alpha), lineWidth: width)
    }

    func bar(_ x: F, _ y: F, _ w: F, _ h: F = 5, _ color: Color? = nil, _ alpha: F = 1) {
        rr(x, y, w, h, h / 2, color ?? c.surfaceStrong, alpha)
    }

    func dot(_ cx: F, _ cy: F, _ r: F, _ color: Color, _ alpha: F = 1) {
        guard r > 0 else { return }
        ctx.fill(Path(ellipseIn: CGRect(x: cx - r, y: cy - r, width: 2 * r, height: 2 * r)), with: shade(color, alpha))
    }

    func circleStroke(_ cx: F, _ cy: F, _ r: F, _ color: Color, _ width: F, _ alpha: F = 1) {
        guard r > 0 else { return }
        ctx.stroke(Path(ellipseIn: CGRect(x: cx - r, y: cy - r, width: 2 * r, height: 2 * r)), with: shade(color, alpha), lineWidth: width)
    }

    func oval(_ x: F, _ y: F, _ w: F, _ h: F, fill: Color? = nil, alpha: F = 1, stroke: Color? = nil, width: F = 1) {
        let path = Path(ellipseIn: CGRect(x: x, y: y, width: w, height: h))
        if let fill { ctx.fill(path, with: shade(fill, alpha)) }
        if let stroke { ctx.stroke(path, with: shade(stroke, alpha), lineWidth: width) }
    }

    /// A ring that fills clockwise from the top to `progress`.
    func ring(_ cx: F, _ cy: F, _ r: F, _ width: F, _ progress: F, _ color: Color, track: Color? = nil) {
        circleStroke(cx, cy, r, track ?? c.surfaceStrong, width)
        if progress > 0.001 {
            var arc = Path()
            arc.addArc(center: CGPoint(x: cx, y: cy), radius: r, startAngle: .degrees(-90), endAngle: .degrees(-90 + 360 * Double(min(max(progress, 0), 1))), clockwise: false)
            ctx.stroke(arc, with: shade(color, 1), style: StrokeStyle(lineWidth: width, lineCap: .round))
        }
    }

    func line(_ x1: F, _ y1: F, _ x2: F, _ y2: F, _ color: Color, _ width: F, _ alpha: F = 1) {
        var path = Path()
        path.move(to: CGPoint(x: x1, y: y1))
        path.addLine(to: CGPoint(x: x2, y: y2))
        ctx.stroke(path, with: shade(color, alpha), style: StrokeStyle(lineWidth: width, lineCap: .round))
    }

    func fill(_ path: Path, _ color: Color, _ alpha: F = 1) { ctx.fill(path, with: shade(color, alpha)) }

    func stroke(_ path: Path, _ color: Color, _ width: F, _ alpha: F = 1) {
        ctx.stroke(path, with: shade(color, alpha), style: StrokeStyle(lineWidth: width, lineCap: .round, lineJoin: .round))
    }

    // MARK: Arabic

    private func resolved(_ text: String, _ size: F, _ color: Color, _ alpha: F) -> GraphicsContext.ResolvedText {
        ctx.resolve(Text(QuranGlyphs.prepare(text, face: face)).font(.custom(face.postScriptName, fixedSize: size)).foregroundColor(color.opacity(Double(alpha))))
    }

    func arabicWidth(_ text: String, _ size: F) -> F {
        resolved(text, size, c.ink, 1).measure(in: CGSize(width: 2000, height: 2000)).width
    }

    private func fitted(_ text: String, _ size: F, _ maxWidth: F, _ color: Color, _ alpha: F) -> GraphicsContext.ResolvedText {
        let natural = resolved(text, size, color, alpha)
        let width = natural.measure(in: CGSize(width: 2000, height: 2000)).width
        if width <= maxWidth { return natural }
        return resolved(text, max(6, size * maxWidth / width), color, alpha)
    }

    /// Arabic text with its right edge at `right` (the way it is read) and its middle at `cy`.
    func arabicRight(_ text: String, _ size: F, right: F, cy: F, _ color: Color, _ alpha: F = 1, maxWidth: F = 1000) {
        ctx.draw(fitted(text, size, maxWidth, color, alpha), at: CGPoint(x: right, y: cy), anchor: .trailing)
    }

    /// Arabic text centred on `cx`.
    func arabicCentered(_ text: String, _ size: F, cx: F, cy: F, _ color: Color, _ alpha: F = 1, maxWidth: F = 1000) {
        ctx.draw(fitted(text, size, maxWidth, color, alpha), at: CGPoint(x: cx, y: cy), anchor: .center)
    }

    /// A word with its left edge at `x`, middle at `cy`.
    func arabicLeft(_ text: String, _ size: F, x: F, cy: F, _ color: Color, _ alpha: F = 1) {
        ctx.draw(resolved(text, size, color, alpha), at: CGPoint(x: x, y: cy), anchor: .leading)
    }

    // MARK: The finger

    /// A soft circle that shows where a finger touches; `press` 0...1 squeezes it while it taps.
    func finger(_ x: F, _ y: F, _ alpha: F, _ press: F = 0) {
        guard alpha > 0.01 else { return }
        let squeeze = 1 - 0.22 * press
        let tint: Color = c.isDark ? .white : c.ink
        dot(x, y, 20 * squeeze, tint, 0.10 * alpha)
        dot(x, y, 13 * squeeze, tint, (0.20 + 0.14 * press) * alpha)
        circleStroke(x, y, 13 * squeeze, tint, 1.5, 0.34 * alpha)
    }

    // MARK: The phone

    /// A phone with its top at `top`, cut by the bottom of the stage; `content` is drawn on its screen in screen units: 142 wide and
    /// `screenH` high, the origin at the top-left corner of the screen.
    func phone(top: F = Pen.phoneTop, screen: Color? = nil, _ content: (Pen) -> Void) {
        let x = Pen.phoneX
        if bare {
            // only the screen, and it goes on down (the real phone around it is taller than the drawn one)
            shifted(x + Pen.bezel, top + Pen.bezel) { inner in
                inner.rr(0, 0, Pen.screenW, 1000, 0, screen ?? c.bg)
                content(inner)
            }
            return
        }
        let bezel: Color = c.isDark ? c.inkTertiary.opacity(0.7) : c.ink.opacity(0.92)
        for i in 1...4 {
            let f = F(i)
            rr(x - f * 2, top - f * 1.5 + 6, Pen.phoneW + f * 4, 340, 28 + f * 2, .black, 0.022)
        }
        rr(x, top, Pen.phoneW, 340, 26, bezel)
        let sx = x + Pen.bezel
        let sy = top + Pen.bezel
        transformed({ g in
            g.translateBy(x: sx, y: sy)
            g.clip(to: Path(roundedRect: CGRect(x: 0, y: 0, width: Pen.screenW, height: 330), cornerRadius: 21, style: .continuous))
        }) { inner in
            inner.rr(0, 0, Pen.screenW, 330, 0, screen ?? c.bg)
            content(inner)
        }
        rr(x + Pen.phoneW / 2 - 15, sy + 4, 30, 8, 4, bezel)
    }

    /// The bar of the three tabs at the bottom of a phone screen; `selected` runs 0 (Quran) to 2 (Settings) and may be between.
    func tabBar(_ selected: F, _ pulses: [F] = [0, 0, 0]) {
        let top = screenH - 44
        rr(0, top, screenW, 140, 0, c.surface)
        line(0, top, screenW, top, c.hairline, 1)
        let slot = screenW / 3
        rr(slot * selected + slot / 2 - 20, top + 7, 40, 24, 12, c.primaryContainer)
        for i in 0..<3 {
            let cx = slot * F(i) + slot / 2
            let near = max(0, min(1, 1 - abs(selected - F(i))))
            let tint = lerpColor(c.inkTertiary, c.primary, near)
            let grow = 1 + 0.18 * pulses[i]
            scaled(grow, around: CGPoint(x: cx, y: top + 19)) { s in
                switch i {
                case 0: s.iconBook(cx, top + 19, 7.5, tint)
                case 1: s.iconCalendar(cx, top + 19, 7, tint)
                default: s.iconGear(cx, top + 19, 7, tint)
                }
            }
            bar(cx - 8, top + 35, 16, 3, tint, 0.55 + 0.3 * near)
        }
    }

    // MARK: Little icons

    func iconBook(_ cx: F, _ cy: F, _ s: F, _ color: Color) {
        var left = Path()
        left.move(to: CGPoint(x: cx - 0.6, y: cy - s * 0.7))
        left.addCurve(to: CGPoint(x: cx - s * 1.35, y: cy - s * 0.8), control1: CGPoint(x: cx - s * 0.5, y: cy - s * 1.05), control2: CGPoint(x: cx - s * 1.0, y: cy - s * 1.0))
        left.addLine(to: CGPoint(x: cx - s * 1.35, y: cy + s * 0.75))
        left.addCurve(to: CGPoint(x: cx - 0.6, y: cy + s * 0.95), control1: CGPoint(x: cx - s * 1.0, y: cy + s * 0.55), control2: CGPoint(x: cx - s * 0.5, y: cy + s * 0.6))
        left.closeSubpath()
        var right = Path()
        right.move(to: CGPoint(x: cx + 0.6, y: cy - s * 0.7))
        right.addCurve(to: CGPoint(x: cx + s * 1.35, y: cy - s * 0.8), control1: CGPoint(x: cx + s * 0.5, y: cy - s * 1.05), control2: CGPoint(x: cx + s * 1.0, y: cy - s * 1.0))
        right.addLine(to: CGPoint(x: cx + s * 1.35, y: cy + s * 0.75))
        right.addCurve(to: CGPoint(x: cx + 0.6, y: cy + s * 0.95), control1: CGPoint(x: cx + s * 1.0, y: cy + s * 0.55), control2: CGPoint(x: cx + s * 0.5, y: cy + s * 0.6))
        right.closeSubpath()
        stroke(left, color, 1.8)
        stroke(right, color, 1.8)
    }

    /// The calendar of the Today tab (the SF Symbol `calendar`): a page with two rings, a header line and a day marked.
    func iconCalendar(_ cx: F, _ cy: F, _ s: F, _ color: Color) {
        rrStroke(cx - s, cy - s * 0.78, s * 2, s * 1.78, s * 0.28, color, 1.8)
        line(cx - s, cy - s * 0.25, cx + s, cy - s * 0.25, color, 1.8)
        line(cx - s * 0.5, cy - s * 1.1, cx - s * 0.5, cy - s * 0.5, color, 1.8)
        line(cx + s * 0.5, cy - s * 1.1, cx + s * 0.5, cy - s * 0.5, color, 1.8)
        rr(cx - s * 0.62, cy + s * 0.15, s * 0.62, s * 0.5, s * 0.12, color)
    }

    /// The gear of the Settings tab (the SF Symbol `gearshape`): a ring with eight teeth.
    func iconGear(_ cx: F, _ cy: F, _ s: F, _ color: Color) {
        circleStroke(cx, cy, s * 0.55, color, 1.8)
        for k in 0..<8 {
            let a = F(k) * .pi / 4
            line(cx + cos(a) * s * 0.82, cy + sin(a) * s * 0.82, cx + cos(a) * s * 1.12, cy + sin(a) * s * 1.12, color, 2.6)
        }
    }

    func iconPlay(_ cx: F, _ cy: F, _ s: F, _ color: Color) {
        var tri = Path()
        tri.move(to: CGPoint(x: cx - s * 0.5, y: cy - s * 0.7))
        tri.addLine(to: CGPoint(x: cx + s * 0.75, y: cy))
        tri.addLine(to: CGPoint(x: cx - s * 0.5, y: cy + s * 0.7))
        tri.closeSubpath()
        fill(tri, color)
    }

    func iconPause(_ cx: F, _ cy: F, _ s: F, _ color: Color) {
        rr(cx - s * 0.62, cy - s * 0.65, s * 0.42, s * 1.3, s * 0.12, color)
        rr(cx + s * 0.2, cy - s * 0.65, s * 0.42, s * 1.3, s * 0.12, color)
    }

    func iconCheck(_ cx: F, _ cy: F, _ s: F, _ color: Color, _ width: F = 2.4) {
        var check = Path()
        check.move(to: CGPoint(x: cx - s * 0.55, y: cy + s * 0.02))
        check.addLine(to: CGPoint(x: cx - s * 0.12, y: cy + s * 0.45))
        check.addLine(to: CGPoint(x: cx + s * 0.6, y: cy - s * 0.4))
        stroke(check, color, width)
    }

    /// A ribbon bookmark hanging from `x`, its top at `y`: `w` wide, `h` long, notched at the foot.
    func ribbon(_ x: F, _ y: F, _ w: F, _ h: F, _ color: Color, _ alpha: F = 1) {
        var shape = Path()
        shape.move(to: CGPoint(x: x, y: y))
        shape.addLine(to: CGPoint(x: x + w, y: y))
        shape.addLine(to: CGPoint(x: x + w, y: y + h))
        shape.addLine(to: CGPoint(x: x + w / 2, y: y + h - w * 0.45))
        shape.addLine(to: CGPoint(x: x, y: y + h))
        shape.closeSubpath()
        fill(shape, color, alpha)
    }

    func iconShare(_ cx: F, _ cy: F, _ s: F, _ color: Color) {
        var box = Path()
        box.move(to: CGPoint(x: cx - s * 0.7, y: cy - s * 0.1))
        box.addLine(to: CGPoint(x: cx - s * 0.7, y: cy + s * 0.75))
        box.addLine(to: CGPoint(x: cx + s * 0.7, y: cy + s * 0.75))
        box.addLine(to: CGPoint(x: cx + s * 0.7, y: cy - s * 0.1))
        stroke(box, color, 1.8)
        line(cx, cy + s * 0.25, cx, cy - s * 0.85, color, 1.8)
        var head = Path()
        head.move(to: CGPoint(x: cx - s * 0.38, y: cy - s * 0.5))
        head.addLine(to: CGPoint(x: cx, y: cy - s * 0.88))
        head.addLine(to: CGPoint(x: cx + s * 0.38, y: cy - s * 0.5))
        stroke(head, color, 1.8)
    }

    func cloudPath(_ cx: F, _ cy: F, _ s: F) -> Path {
        var path = Path()
        path.move(to: CGPoint(x: cx - s * 0.62, y: cy + s * 0.32))
        path.addCurve(to: CGPoint(x: cx - s * 0.58, y: cy - s * 0.26), control1: CGPoint(x: cx - s * 1.05, y: cy + s * 0.32), control2: CGPoint(x: cx - s * 1.05, y: cy - s * 0.28))
        path.addCurve(to: CGPoint(x: cx + s * 0.3, y: cy - s * 0.3), control1: CGPoint(x: cx - s * 0.52, y: cy - s * 0.78), control2: CGPoint(x: cx + s * 0.2, y: cy - s * 0.86))
        path.addCurve(to: CGPoint(x: cx + s * 0.55, y: cy + s * 0.32), control1: CGPoint(x: cx + s * 0.85, y: cy - s * 0.4), control2: CGPoint(x: cx + s * 1.0, y: cy + s * 0.32))
        path.closeSubpath()
        return path
    }

    // MARK: Screens that several demos share

    /// One row of the list of surahs: a number badge, a title bar and the Arabic name on the right.
    func surahRow(_ y: F, _ name: String, _ alpha: F = 1) {
        layer(alpha) { s in
            s.rr(10, y, screenW - 20, 30, 11, c.surface)
            s.rrStroke(10, y, screenW - 20, 30, 11, c.hairline, 1)
            s.dot(25, y + 15, 8, c.primaryContainer)
            s.bar(21, y + 13, 8, 3, c.primary, 0.85)
            s.bar(39, y + 10, 40, 5, c.ink, 0.62)
            s.bar(39, y + 19, 24, 3.5)
            s.arabicRight(name, 13, right: screenW - 20, cy: y + 15, c.ink, 0.9, maxWidth: 44)
        }
    }
}
