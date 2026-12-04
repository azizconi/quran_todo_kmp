import ComposeApp
import SwiftUI

extension QhColors {
    /// The big «Сейчас» card of Today (TODAY_V2_PLAN): deep green by day, the dark learned container by night.
    var hero: Color { isDark ? Color(argb: 0xFF10392C) : Color(argb: 0xFF0E6B52) }
    /// Text on the hero card: the title, the quiet lines and the label.
    var onHero: Color { .white }
    var onHeroSoft: Color { Color(argb: 0xFFD5EBDF) }
    var onHeroLabel: Color { Color(argb: 0xFFBDEFD9) }
    /// The cream button of the hero.
    var heroButton: Color { Color(argb: 0xFFFAF7F1) }
}

/// The arch of the mushaf door, in the 64 x 78 box of the mockup: `M6 78 V34 Q6 12 32 4 Q58 12 58 34 V78 Z`. No stars, ever.
struct ArchShape: Shape {
    func path(in rect: CGRect) -> Path {
        let s = min(rect.width / 64, rect.height / 78)
        func p(_ x: CGFloat, _ y: CGFloat) -> CGPoint { CGPoint(x: rect.minX + x * s, y: rect.minY + y * s) }
        var path = Path()
        path.move(to: p(6, 78))
        path.addLine(to: p(6, 34))
        path.addQuadCurve(to: p(32, 4), control: p(6, 12))
        path.addQuadCurve(to: p(58, 34), control: p(58, 12))
        path.addLine(to: p(58, 78))
        path.closeSubpath()
        return path
    }
}

/// The small picture of the time of the day by the title (46 x 56 pt): dawn, day, sunset, night. It changes with a cross-fade.
struct HorizonArch: View {
    let phase: HorizonPhase

    var body: some View {
        ArchPicture(phase: phase)
            .id(phase)
            .transition(.opacity)
            .frame(width: 46, height: 56)
            .animation(.easeInOut(duration: 0.5), value: phase)
            .accessibilityHidden(true)
    }
}

private struct ArchPicture: View {
    let phase: HorizonPhase

    var body: some View {
        Canvas { ctx, size in
            let s = min(size.width / 64, size.height / 78)
            ctx.scaleBy(x: s, y: s)
            let arch = ArchShape().path(in: CGRect(x: 0, y: 0, width: 64, height: 78))
            let look = Self.look(phase)
            ctx.fill(arch, with: .color(look.fill))
            ctx.drawLayer { layer in
                layer.clip(to: arch)
                layer.fill(Path(CGRect(x: 0, y: look.ground, width: 64, height: 78 - look.ground)), with: .color(look.groundColor))
                if let moon = look.moon {
                    layer.fill(moon, with: .color(look.sun))
                } else {
                    layer.fill(Path(ellipseIn: CGRect(x: 32 - look.sunR, y: look.sunY - look.sunR, width: look.sunR * 2, height: look.sunR * 2)),
                               with: .color(look.sun))
                }
                if let line = look.line {
                    var l = Path()
                    l.move(to: CGPoint(x: 6, y: look.ground))
                    l.addLine(to: CGPoint(x: 58, y: look.ground))
                    layer.stroke(l, with: .color(line), lineWidth: 1.5)
                }
            }
            ctx.stroke(arch, with: .color(look.outline), lineWidth: 2)
        }
    }

    private struct Look {
        var fill: Color
        var sun: Color
        var sunY: CGFloat
        var sunR: CGFloat
        var ground: CGFloat
        var groundColor: Color
        var line: Color?
        var outline: Color
        var moon: Path?
    }

    private static func look(_ phase: HorizonPhase) -> Look {
        switch phase {
        case .dawn:
            return Look(fill: Color(argb: 0xFFF3E7CA), sun: Color(argb: 0xFFD9A441), sunY: 58, sunR: 13, ground: 58,
                        groundColor: Color(argb: 0xFFE9DCB8), line: Color(argb: 0xFFA97B2C), outline: Color(argb: 0xFFA97B2C))
        case .day:
            return Look(fill: Color(argb: 0xFFE6F1EC), sun: Color(argb: 0xFFD9A441), sunY: 34, sunR: 11, ground: 60,
                        groundColor: Color(argb: 0xFFD5EBDF), line: nil, outline: Color(argb: 0xFF0E6B52))
        case .sunset:
            return Look(fill: Color(argb: 0xFFF6DDD3), sun: Color(argb: 0xFFC9683F), sunY: 60, sunR: 14, ground: 60,
                        groundColor: Color(argb: 0xFFEFC9B8), line: Color(argb: 0xFFB4573A), outline: Color(argb: 0xFFB4573A))
        default:
            return Look(fill: Color(argb: 0xFF16332B), sun: Color(argb: 0xFFF3E7CA), sunY: 0, sunR: 0, ground: 62,
                        groundColor: Color(argb: 0xFF0F2620), line: nil, outline: Color(argb: 0xFF0E6B52), moon: crescent())
        }
    }

    /// `M38 30 a12 12 0 1 1 -12 -14 a9.5 9.5 0 1 0 12 14 Z`: a crescent made of two circular arcs.
    private static func crescent() -> Path {
        var path = Path()
        let a = CGPoint(x: 38, y: 30), b = CGPoint(x: 26, y: 16)
        path.move(to: a)
        addArc(&path, from: a, to: b, radius: 12, large: true, sweep: true)
        addArc(&path, from: b, to: a, radius: 9.5, large: true, sweep: false)
        path.closeSubpath()
        return path
    }

    /// An SVG circular arc (endpoint form) as a SwiftUI arc.
    private static func addArc(_ path: inout Path, from p0: CGPoint, to p1: CGPoint, radius r: CGFloat, large: Bool, sweep: Bool) {
        let dx = (p0.x - p1.x) / 2, dy = (p0.y - p1.y) / 2
        let d2 = dx * dx + dy * dy
        let k = (large != sweep ? 1.0 : -1.0) * (max(r * r - d2, 0) / d2).squareRoot()
        let c = CGPoint(x: k * dy + (p0.x + p1.x) / 2, y: -k * dx + (p0.y + p1.y) / 2)
        let start = atan2(p0.y - c.y, p0.x - c.x), end = atan2(p1.y - c.y, p1.x - c.x)
        // SVG sweep = 1 grows the angle on a y-down screen; SwiftUI's `clockwise: false` does the same.
        path.addArc(center: c, radius: r, startAngle: .radians(Double(start)), endAngle: .radians(Double(end)), clockwise: !sweep)
    }
}
