import ComposeApp
import SwiftUI

extension View {
    /// The colonnade splash above the app (one line at the root). The app composes underneath from frame 1; the overlay leaves the tree when done.
    func qhSplash() -> some View { modifier(SplashModifier()) }
}

private struct SplashModifier: ViewModifier {
    @State private var variant: SplashVariant? = SplashPlan.take()

    func body(content: Content) -> some View {
        content.overlay {
            if let variant {
                SplashOverlay(variant: variant) { self.variant = nil }
            }
        }
    }
}

/// Geometry and timeline of SPLASH_COLONNADE.md (design frame 300 x 640).
private enum Colonnade {
    static let scales: [CGFloat] = [1, 0.64, 0.41, 0.26]

    static func prog(_ t: Double, _ a: Double, _ b: Double) -> Double { min(max((t - a) / (b - a), 0), 1) }
    static func inOut(_ x: Double) -> Double { x < 0.5 ? 4 * x * x * x : 1 - pow(-2 * x + 2, 3) / 2 }
    static func outCubic(_ x: Double) -> Double { 1 - pow(1 - x, 3) }
    static func inCubic(_ x: Double) -> Double { x * x * x }

    /// The arch at `scale` about the vanishing point; `closed` adds the base line.
    static func arch(vp: CGPoint, u: CGFloat, scale s: CGFloat, closed: Bool) -> Path {
        let hw: CGFloat = 110 * u * s, base = vp.y + 120 * u * s, sh = vp.y - 100 * u * s, apex = vp.y - 210 * u * s
        let cx = vp.x, k = sh - apex
        var p = Path()
        p.move(to: CGPoint(x: cx - hw, y: base))
        p.addLine(to: CGPoint(x: cx - hw, y: sh))
        p.addCurve(to: CGPoint(x: cx, y: apex), control1: CGPoint(x: cx - hw, y: sh - 0.62 * k), control2: CGPoint(x: cx - 0.22 * hw, y: apex + 0.22 * k))
        p.addCurve(to: CGPoint(x: cx + hw, y: sh), control1: CGPoint(x: cx + 0.22 * hw, y: apex + 0.22 * k), control2: CGPoint(x: cx + hw, y: sh - 0.62 * k))
        p.addLine(to: CGPoint(x: cx + hw, y: base))
        if closed { p.closeSubpath() }
        return p
    }
}

private struct SplashOverlay: View {
    let variant: SplashVariant
    let onDone: () -> Void

    @Environment(\.colorScheme) private var scheme
    @State private var start: Date?
    @State private var shift: Double = 0 // ms added by a tap-skip
    @State private var finished = false
    @State private var haptics = SplashHaptics()

    private var line: Color { scheme == .dark ? Color(splashHex: 0xDDB76A) : Color(splashHex: 0xA97B2C) }
    private var glow: Color { scheme == .dark ? Color(splashHex: 0xF3D99A) : Color(splashHex: 0xFFE2A0) }
    private var total: Double { variant == .full ? 1750 : variant == .short ? 750 : 950 }

    var body: some View {
        TimelineView(.animation) { timeline in
            let elapsed = start.map { timeline.date.timeIntervalSince($0) * 1000 } ?? 0
            frame(elapsed: elapsed, ms: elapsed + shift)
        }
        .ignoresSafeArea()
        .contentShape(Rectangle())
        .onTapGesture { skip() }
        .onOpenURL { _ in finish() } // a link or a widget on a cold start: content first
        .onAppear {
            guard start == nil else { return }
            start = Date()
            AppTelemetry.shared.logEvent(name: "splash_shown", params: ["variant": variant.rawValue])
            // Haptics after the first frame, never before.
            DispatchQueue.main.async { haptics.start(variant: variant) }
        }
        .task {
            while !finished {
                try? await Task.sleep(for: .milliseconds(16))
                if let start, Date().timeIntervalSince(start) * 1000 + shift >= total { finish() }
            }
        }
        .onDisappear { haptics.cancel() }
        .accessibilityHidden(true)
    }

    private func skip() {
        guard variant == .full, let start else { return }
        let ms = Date().timeIntervalSince(start) * 1000 + shift
        guard ms < 1000 else { return }
        shift += 1000 - ms
        AppTelemetry.shared.logEvent(name: "splash_skipped", params: ["at_ms": String(Int(ms))])
        haptics.cancel()
        haptics.start(variant: .full, fromMs: 1000)
    }

    private func finish() {
        guard !finished else { return }
        finished = true
        haptics.cancel()
        onDone()
    }

    /// The timeline time, the fade of the drawing and the fade of the whole overlay for this moment.
    private func moment(elapsed: Double, ms: Double) -> (t: Double, content: Double, overlay: Double) {
        typealias C = Colonnade
        switch variant {
        case .full:
            return (ms, 1, 1)
        case .short:
            if elapsed < 300 { return (980, C.prog(elapsed, 0, 200), 1) }
            return (1000 + C.prog(elapsed, 300, 750) * 750, 1, 1)
        case .still:
            let a = elapsed < 250 ? C.prog(elapsed, 0, 250) : 1 - C.prog(elapsed, 700, 950)
            return (980, 1, max(a, 0.0001))
        }
    }

    private func frame(elapsed: Double, ms: Double) -> some View {
        let m = moment(elapsed: elapsed, ms: ms)
        return Canvas { ctx, size in
            draw(&ctx, size: size, t: m.t, contentAlpha: m.content)
        }
        .opacity(m.overlay)
    }

    private func draw(_ ctx: inout GraphicsContext, size: CGSize, t: Double, contentAlpha: Double) {
        typealias C = Colonnade
        let u = min(size.width / 300, size.height / 640)
        let vp = CGPoint(x: size.width / 2, y: size.height * 0.625)
        let e = t >= 1000 ? C.inCubic(C.prog(t, 1000, 1700)) : 0
        let k = CGFloat(pow(1 / 0.26 * 1.8, e))
        let scales = C.scales
        let bg = Color("LaunchBackground")
        let rect = CGRect(origin: .zero, size: size)

        // The window: opaque background (the launch colour) with a hole where the far arch is, so the app shows through.
        ctx.drawLayer { layer in
            layer.fill(Path(rect), with: .color(bg))
            if t >= 1000 {
                layer.blendMode = .destinationOut
                layer.fill(C.arch(vp: vp, u: u, scale: scales[3] * k, closed: true), with: .color(.black))
            }
        }

        ctx.opacity = contentAlpha

        // Floor.
        let floorTrim = C.inOut(C.prog(t, 200, 800))
        let floorAlpha = 0.6 * (1 - C.prog(t, 1000, 1300))
        if floorAlpha > 0 {
            for sign: CGFloat in [-1, 1] {
                var p = Path()
                p.move(to: CGPoint(x: vp.x + sign * 110 * u * k, y: vp.y + 120 * u * k))
                p.addLine(to: CGPoint(x: vp.x + sign * 110 * u * 0.26 * k, y: vp.y + 120 * u * 0.26 * k))
                ctx.stroke(p.trimmedPath(from: 0, to: floorTrim), with: .color(line.opacity(floorAlpha)), lineWidth: 0.8)
            }
        }

        // The far arch interior (background colour, fading) and the light in it.
        let farClosed = C.arch(vp: vp, u: u, scale: scales[3] * k, closed: true)
        let fill = t < 1000 ? 1 : 1 - C.prog(t, 1000, 1250)
        let light = 0.9 * C.outCubic(C.prog(t, 500, 1000)) * (1 - C.prog(t, 1300, 1600))
        if fill > 0 || light > 0 {
            ctx.drawLayer { layer in
                layer.clip(to: farClosed)
                if fill > 0 { layer.fill(farClosed, with: .color(bg.opacity(fill))) }
                if light > 0 {
                    let centre = CGPoint(x: vp.x, y: vp.y - 20 * u * k)
                    layer.fill(Path(rect), with: .radialGradient(Gradient(colors: [glow.opacity(light), glow.opacity(0)]),
                                                                 center: centre, startRadius: 0, endRadius: 80 * u * k))
                }
            }
        }

        // The arches, nearest first.
        for i in 0..<4 {
            let s = scales[i] * k
            let alpha = 1 - C.prog(Double(s), 1.5, 3.0)
            let trim = C.inOut(C.prog(t, 150 * Double(i), 150 * Double(i) + 450))
            guard alpha > 0, trim > 0 else { continue }
            let path = C.arch(vp: vp, u: u, scale: s, closed: false).trimmedPath(from: 0, to: trim)
            ctx.stroke(path, with: .color(line.opacity(alpha)), style: StrokeStyle(lineWidth: 1.2 + 0.8 * scales[i], lineCap: .round, lineJoin: .round))
        }
    }
}

private extension Color {
    init(splashHex hex: UInt32) {
        self.init(red: Double((hex >> 16) & 0xFF) / 255, green: Double((hex >> 8) & 0xFF) / 255, blue: Double(hex & 0xFF) / 255)
    }
}
