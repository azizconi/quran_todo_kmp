import ComposeApp
import SwiftUI

// MARK: - The demos (W2)
//
// Every demo is a scene of `Pen`: its moving parts are windows of the loop (`ease(start, end, from, to)`), the finger is a soft circle on
// its own track. No text inside the pictures except real Arabic, so every language shares them. Phone screen units: 142 x 258.
// The scenes are the twins of `Demos.kt`: the same numbers, so the two platforms show the same story.

extension Pen {
    /// The scene of a demo on iOS.
    static func scene(for demo: UpdateDemo) -> (Pen) -> Void {
        switch demo {
        case .tabs: return { $0.sceneTabs() }
        case .scroll: return { $0.sceneScroll() }
        case .offline: return { $0.sceneOffline() }
        case .today: return { $0.sceneToday() }
        case .listen: return { $0.sceneListen() }
        case .bookmark: return { $0.sceneBookmark() }
        case .share: return { $0.sceneShare() }
        case .undo: return { $0.sceneUndo() }
        }
    }

    private static func gx(_ x: F) -> F { phoneX + bezel + x }
    private static func gy(_ y: F) -> F { phoneTop + bezel + y }

    // MARK: Screens shared by the demos

    private func header(_ titleWidth: F = 54) {
        bar(14, 16, titleWidth, 8, c.ink, 0.82)
        dot(124, 20, 8, c.primaryContainer)
        dot(124, 20, 3, c.primary)
    }

    private func quranScreen() {
        header()
        for i in 0...4 { surahRow(36 + F(i) * 35, surahNames[i]) }
    }

    private func todayScreen(rings: [F] = [0.7, 0.5, 1], rise: [F] = [1, 1, 1], pop: F = 1) {
        let w = Pen.screenW
        header(64)
        rr(10, 36, w - 20, 66, 16, c.surface)
        rrStroke(10, 36, w - 20, 66, 16, c.hairline, 1)
        let tints = [c.primary, c.gold, c.learned]
        for i in 0...2 {
            let cx = 31 + F(i) * 40
            ring(cx, 62, 15, 5.5, rings[i], tints[i])
            if rings[i] >= 0.999 && pop > 0 {
                let s = DemoTimeline.easeOutBack(min(max(pop, 0), 1))
                scaled(s, around: CGPoint(x: cx, y: 62)) { k in
                    k.dot(cx, 62, 9, c.learned)
                    k.iconCheck(cx, 62, 7, c.onLearned, 2.2)
                }
            }
            bar(cx - 9, 87, 18, 3.5)
        }
        let tones = [(c.primaryContainer, c.primary), (c.goldContainer, c.gold), (c.learnedContainer, c.learned)]
        for j in 0...2 {
            let r = rise[j]
            let y = 112 + F(j) * 34
            layer(r) { l in
                l.shifted(0, (1 - r) * 22) { s in
                    s.rr(10, y, w - 20, 28, 11, c.surface)
                    s.rrStroke(10, y, w - 20, 28, 11, c.hairline, 1)
                    s.dot(26, y + 14, 9, tones[j].0)
                    s.dot(26, y + 14, 3.5, tones[j].1)
                    s.bar(43, y + 7, 48 - F(j) * 6, 5, c.ink, 0.6)
                    s.bar(43, y + 17, 30, 3.5)
                    s.line(120, y + 10, 124, y + 14, c.inkTertiary, 1.8)
                    s.line(124, y + 14, 120, y + 18, c.inkTertiary, 1.8)
                }
            }
        }
    }

    private func settingsScreen() {
        let w = Pen.screenW
        header(48)
        let on = [true, true, false, true, false]
        for i in 0...4 {
            let y = 36 + F(i) * 34
            rr(10, y, w - 20, 28, 11, c.surface)
            rrStroke(10, y, w - 20, 28, 11, c.hairline, 1)
            dot(25, y + 14, 8, c.surfaceMuted)
            dot(25, y + 14, 3, c.inkTertiary)
            bar(41, y + 12, 44 - F(i % 3) * 7, 5, c.ink, 0.6)
            rr(98, y + 7, 28, 14, 7, on[i] ? c.primary : c.surfaceStrong)
            dot(on[i] ? 119 : 105, y + 14, 5.2, on[i] ? c.onPrimary : c.surface)
        }
    }

    // MARK: 1. Three tabs, the Quran first

    func sceneTabs() {
        let sel = DemoTimeline.Keys([(0, 0), (0.26, 0), (0.35, 1), (0.50, 1), (0.59, 2), (0.72, 2), (0.81, 0)]).at(t)
        let pulses = [DemoTimeline.pulse(t, 0.70, 0.80), DemoTimeline.pulse(t, 0.24, 0.33), DemoTimeline.pulse(t, 0.47, 0.56)]
        phone { s in
            for i in 0...2 {
                let w = max(0, min(1, 1 - 1.5 * abs(sel - F(i))))
                s.layer(w) { l in
                    l.shifted((F(i) - sel) * 18, 0) { k in
                        switch i {
                        case 0: k.quranScreen()
                        case 1: k.todayScreen()
                        default: k.settingsScreen()
                        }
                    }
                }
            }
            s.tabBar(sel, pulses)
        }
        let fx = DemoTimeline.Keys([(0.10, 178), (0.20, 150), (0.34, 150), (0.46, 197.3), (0.60, 197.3), (0.69, 102.7), (0.84, 102.7)]).at(t)
        let fy = DemoTimeline.Keys([(0.10, 284), (0.20, 256), (0.84, 256), (0.90, 284)]).at(t)
        finger(fx, fy, DemoTimeline.window(t, 0.10, 0.88, 0.06), pulses.max() ?? 0)
    }

    // MARK: 2. "Scroll": an ayah and its translation moving up

    private static let scrollAyahs: [(String, String)] = [
        ("بِسْمِ ٱللَّهِ", "ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ"),
        ("ٱلْحَمْدُ لِلَّهِ", "رَبِّ ٱلْعَـٰلَمِينَ"),
        ("ٱلرَّحْمَـٰنِ", "ٱلرَّحِيمِ"),
        ("مَـٰلِكِ يَوْمِ", "ٱلدِّينِ"),
    ]

    func sceneScroll() {
        let offset = ease(0.12, 0.34, 0, -118) + ease(0.50, 0.72, 0, -118)
        phone { s in
            let w = Pen.screenW
            s.shifted(0, offset) { k in
                for (i, ayah) in Pen.scrollAyahs.enumerated() {
                    let y = 34 + F(i) * 118
                    k.rr(10, y, w - 20, 104, 16, c.surface)
                    k.rrStroke(10, y, w - 20, 104, 16, c.hairline, 1)
                    k.dot(122, y + 15, 8, c.primaryContainer)
                    k.bar(118, y + 13.5, 8, 3, c.primary, 0.85)
                    for n in 0...2 { k.dot(22 + F(n) * 6, y + 15, 1.6, c.inkTertiary) }
                    k.arabicCentered(ayah.0, 18, cx: 71, cy: y + 40, c.ink, 1, maxWidth: 104)
                    k.arabicCentered(ayah.1, 18, cx: 71, cy: y + 64, c.ink, 1, maxWidth: 104)
                    k.bar(20, y + 84, 102, 5)
                    k.bar(20, y + 93.5, 72, 5)
                }
            }
            s.rr(0, 0, w, 28, 0, c.bg)
            s.bar(14, 12, 54, 8, c.ink, 0.82)
            s.dot(124, 16, 7, c.primaryContainer)
            let thumb = 40 + (-offset / 236) * 120
            s.rr(w - 4, thumb, 2.5, 40, 1.25, c.inkTertiary, 0.7)
        }
        let d1 = DemoTimeline.progress(t, 0.12, 0.34)
        let d2 = DemoTimeline.progress(t, 0.50, 0.72)
        let fy = t < 0.4 ? 232 - 118 * DemoTimeline.easeInOut(d1) : 232 - 118 * DemoTimeline.easeInOut(d2)
        let alpha = max(DemoTimeline.window(t, 0.07, 0.38, 0.05), DemoTimeline.window(t, 0.45, 0.76, 0.05))
        finger(166, fy, alpha, max(DemoTimeline.pulse(t, 0.08, 0.14), DemoTimeline.pulse(t, 0.46, 0.52)))
    }

    // MARK: 3. A translation in your language, no internet

    private func pagePath() -> Path {
        var page = Path()
        page.move(to: CGPoint(x: 150, y: 114))
        page.addCurve(to: CGPoint(x: 64, y: 110), control1: CGPoint(x: 128, y: 100), control2: CGPoint(x: 92, y: 98))
        page.addLine(to: CGPoint(x: 64, y: 196))
        page.addCurve(to: CGPoint(x: 150, y: 200), control1: CGPoint(x: 92, y: 184), control2: CGPoint(x: 128, y: 186))
        page.closeSubpath()
        return page
    }

    private func translationBars(_ x: F, _ y: F, _ w: F) {
        let widths: [F] = [1, 0.92, 1, 0.78, 0.9, 0.55]
        for (i, f) in widths.enumerated() { bar(x, y + F(i) * 11, w * f, 4.5) }
    }

    func sceneOffline() {
        oval(62, 214, 176, 14, fill: .black, alpha: 0.07)
        var cover = Path()
        cover.move(to: CGPoint(x: 52, y: 112))
        cover.addCurve(to: CGPoint(x: 150, y: 116), control1: CGPoint(x: 88, y: 98), control2: CGPoint(x: 126, y: 100))
        cover.addCurve(to: CGPoint(x: 248, y: 112), control1: CGPoint(x: 174, y: 100), control2: CGPoint(x: 212, y: 98))
        cover.addLine(to: CGPoint(x: 248, y: 208))
        cover.addCurve(to: CGPoint(x: 150, y: 214), control1: CGPoint(x: 214, y: 196), control2: CGPoint(x: 176, y: 198))
        cover.addCurve(to: CGPoint(x: 52, y: 208), control1: CGPoint(x: 124, y: 198), control2: CGPoint(x: 86, y: 196))
        cover.closeSubpath()
        fill(cover, c.primary)
        let page = pagePath()
        fill(page, c.surface)
        stroke(page, c.ink, 1.6, 0.55)
        arabicCentered("ٱلْحَمْدُ لِلَّهِ", 15, cx: 106, cy: 140, c.ink, 1, maxWidth: 70)
        arabicCentered("رَبِّ ٱلْعَـٰلَمِينَ", 15, cx: 106, cy: 162, c.ink, 1, maxWidth: 70)
        bar(84, 176, 44, 4, c.gold, 0.9)
        transformed({ g in
            g.translateBy(x: 150, y: 0); g.scaleBy(x: -1, y: 1); g.translateBy(x: -150, y: 0)
        }) { m in
            m.fill(page, m.c.surface)
            m.stroke(page, m.c.ink, 1.6, 0.55)
        }
        translationBars(172, 138, 62)
        // The flipping pages: each turns over the spine from the right to the left.
        for (start, end) in [(F(0.14), F(0.34)), (F(0.48), F(0.68))] {
            let pf = DemoTimeline.progress(t, start, end)
            if pf <= 0 { continue }
            let sx = cos(DemoTimeline.easeInOut(pf) * .pi)
            let shade = (1 - abs(sx)) * 0.5
            // The left page turned over the spine: scale -sx is the right page at sx = 1 and the left page at sx = -1.
            transformed({ g in
                g.translateBy(x: 150, y: 0); g.scaleBy(x: -sx, y: 1); g.translateBy(x: -150, y: 0)
            }) { f in
                f.fill(page, lerpColor(f.c.surface, f.c.surfaceStrong, shade))
                f.stroke(page, f.c.ink, 1.6, 0.55)
                if sx >= 0 {
                    f.translationBars(66, 138, 62)
                } else {
                    // Landed on the left: the other side of the leaf is a new Arabic page.
                    f.arabicCentered(start < 0.3 ? "ٱلرَّحْمَـٰنِ" : "مَـٰلِكِ يَوْمِ", 15, cx: 106, cy: 140, f.c.ink, 1, maxWidth: 70)
                    f.arabicCentered(start < 0.3 ? "ٱلرَّحِيمِ" : "ٱلدِّينِ", 15, cx: 106, cy: 162, f.c.ink, 1, maxWidth: 70)
                    f.bar(84, 176, 44, 4, f.c.gold, 0.9)
                }
            }
        }
        // The "language" mark on the right page.
        circleStroke(205, 126, 8, c.primary, 1.8)
        line(197, 126, 213, 126, c.primary, 1.4)
        oval(201, 118, 8, 16, stroke: c.primary, width: 1.4)
        // The cloud with a soft slash: no internet needed.
        let cloudIn = DemoTimeline.easeOut(p(0.10, 0.22))
        let bob = sin(t * 2 * .pi * 2) * 1.6
        layer(cloudIn) { l in
            l.scaled(0.7 + 0.3 * cloudIn, around: CGPoint(x: 232, y: 68)) { k in
                let cloud = k.cloudPath(232, 66 + bob, 34)
                k.fill(cloud, k.c.surface)
                k.stroke(cloud, k.c.inkSecondary, 3)
            }
        }
        let slash = DemoTimeline.easeInOut(p(0.26, 0.42))
        if slash > 0 {
            let x2 = 204 + 54 * slash
            let y2 = 94 - 52 * slash
            line(204, 94, x2, y2, c.surface, 9)
            line(204, 94, x2, y2, c.inkSecondary, 3.4)
        }
        // The check: it works.
        let pop = DemoTimeline.easeOutBack(p(0.52, 0.66))
        if pop > 0.002 {
            scaled(pop, around: CGPoint(x: 214, y: 192)) { k in
                k.dot(214, 192, 15, k.c.surface)
                k.dot(214, 192, 12.5, k.c.primary)
                k.iconCheck(214, 192, 9, k.c.onPrimary, 2.6)
            }
            let glow = p(0.58, 0.80)
            circleStroke(214, 192, 14 + 14 * glow, c.primary, 2, (1 - glow) * 0.5)
        }
    }

    // MARK: 4. Today: your day at a glance

    func sceneToday() {
        let targets: [F] = [0.75, 0.55, 1]
        let rings = targets.enumerated().map { i, goal in goal * DemoTimeline.easeOut(p(0.10 + F(i) * 0.06, 0.40 + F(i) * 0.06)) }
        let rise = (0...2).map { j in DemoTimeline.easeOut(p(0.44 + F(j) * 0.06, 0.62 + F(j) * 0.06)) }
        phone { s in
            s.todayScreen(rings: rings, rise: rise, pop: p(0.52, 0.66))
            s.tabBar(1)
        }
    }

    // MARK: 5. Listen: play, the highlight walks from word to word

    private static let listenWords = ["بِسْمِ", "ٱللَّهِ", "ٱلرَّحْمَـٰنِ", "ٱلرَّحِيمِ"]

    func sceneListen() {
        let size: F = 22
        let gap: F = 9
        let words = Pen.listenWords
        let widths = words.map { arabicWidth($0, size) }
        let lineY: [F] = [66, 106]
        // Two lines of two words, read from the right: each rect is (left edge, middle, width).
        let rects: [(F, F, F)] = words.indices.map { i in
            let line = i / 2
            let first = line * 2
            let total = widths[first] + widths[first + 1] + gap
            let right = Pen.screenW / 2 + total / 2
            let x = i == first ? right - widths[i] : right - widths[first] - gap - widths[i]
            return (x, lineY[line], widths[i])
        }
        let playing = DemoTimeline.window(t, 0.26, 0.88, 0.02)
        let morph = DemoTimeline.easeInOut(p(0.26, 0.32)) * (1 - DemoTimeline.easeInOut(p(0.88, 0.94)))
        let pressP = DemoTimeline.pulse(t, 0.19, 0.27)
        phone { s in
            let w = Pen.screenW
            s.rr(10, 30, w - 20, 144, 18, c.surface)
            s.rrStroke(10, 30, w - 20, 144, 18, c.hairline, 1)
            // The highlight.
            let u = max(0, min(3.999, (t - 0.30) / 0.12))
            let i = Int(u.rounded(.down))
            let blend = DemoTimeline.easeInOut(max(0, min(1, (u - F(i)) / 0.3)))
            let from = rects[max(i - 1, 0)]
            let to = rects[i]
            let hx = from.0 + (to.0 - from.0) * blend
            let hy = from.1 + (to.1 - from.1) * blend
            let hw = from.2 + (to.2 - from.2) * blend
            let hl = DemoTimeline.window(t, 0.29, 0.90, 0.03)
            if hl > 0 { s.rr(hx - 6, hy - 17, hw + 12, 34, 12, c.primaryContainer, hl) }
            for (k, word) in words.enumerated() {
                let active = hl > 0.5 && k == i
                s.arabicLeft(word, size, x: rects[k].0, cy: rects[k].1, active ? c.onPrimaryContainer : c.ink)
            }
            s.bar(26, 140, 90, 5)
            s.bar(26, 151, 62, 5)
            // The player.
            s.rr(8, 190, w - 16, 52, 18, c.surface)
            s.rrStroke(8, 190, w - 16, 52, 18, c.hairline, 1)
            let bx: F = 34
            let by: F = 216
            if playing > 0 {
                for n in 0...1 {
                    let phase = ((t - 0.26) * 3.2 + F(n) * 0.5).truncatingRemainder(dividingBy: 1)
                    s.circleStroke(bx, by, 17 + 17 * phase, c.primary, 2, (1 - phase) * 0.38 * playing)
                }
            }
            s.scaled(1 - 0.12 * pressP, around: CGPoint(x: bx, y: by)) { k in
                k.dot(bx, by, 17, c.primary)
                k.layer(1 - morph) { $0.iconPlay(bx, by, 9, c.onPrimary) }
                k.layer(morph) { $0.iconPause(bx, by, 9, c.onPrimary) }
            }
            s.rr(60, 211, 64, 4, 2, c.surfaceStrong)
            s.rr(60, 211, 64 * p(0.26, 0.90), 4, 2, c.primary)
            s.bar(60, 224, 14, 3)
            s.bar(110, 224, 14, 3)
            for e in 0...4 {
                let h = 3 + 8 * (playing > 0 ? abs(sin(t * 52 + F(e) * 1.7)) : 0.2)
                s.rr(60 + F(e) * 5, 236 - h, 3, h, 1.5, c.primary, 0.75)
            }
        }
        let fx = DemoTimeline.Keys([(0.06, 168), (0.17, Pen.gx(34))]).at(t)
        let fy = DemoTimeline.Keys([(0.06, 284), (0.17, Pen.gy(218))]).at(t)
        finger(fx, fy, DemoTimeline.window(t, 0.06, 0.33, 0.05), pressP)
    }

    // MARK: 6. The bookmark

    func sceneBookmark() {
        let anchor: F = 88
        let scroll = DemoTimeline.Keys([(0, 0), (0.30, 0), (0.46, -150), (0.72, -150), (0.86, 0)]).at(t)
        let drop = DemoTimeline.easeOutBack(p(0.08, 0.22))
        let dropAlpha = p(0.08, 0.12)
        let placed = p(0.16, 0.26)
        let flash = p(0.84, 0.96)
        let pill = DemoTimeline.easeOut(p(0.50, 0.58)) * (1 - DemoTimeline.easeIn(p(0.84, 0.90)))
        let pillPress = DemoTimeline.pulse(t, 0.66, 0.72)
        phone { s in
            let w = Pen.screenW
            s.shifted(0, scroll) { k in
                // The text of the page: lines of ink with the mark of an ayah at the ends of some.
                for i in 0...20 {
                    let y = 40 + F(i) * 16
                    let lw = 104 + F((i * 37) % 11) * 1.2
                    if i == 3 { k.rr(8, y - 6, w - 16, 18, 8, c.primaryContainer, placed * (0.8 - 0.25 * flash)) }
                    k.bar(14 + (118 - lw) / 2, y, lw - 16, 7, c.ink, 0.5)
                    if i % 3 == 1 { k.dot(14 + (118 - lw) / 2 + lw - 6, y + 3.5, 4.5, c.primaryContainer) }
                }
                let ry = anchor - 80 + 70 * drop
                k.layer(dropAlpha) { $0.ribbon(116, ry, 14, 28, c.gold) }
                if flash > 0 && flash < 1 { k.circleStroke(123, anchor - 3, 8 + 22 * flash, c.gold, 2.2, (1 - flash) * 0.6) }
            }
            // The top bar with the bookmark mark that fills in.
            s.rr(0, 0, w, 30, 0, c.bg)
            s.bar(14, 12, 54, 8, c.ink, 0.82)
            var outline = Path()
            outline.move(to: CGPoint(x: 114, y: 8)); outline.addLine(to: CGPoint(x: 126, y: 8)); outline.addLine(to: CGPoint(x: 126, y: 24))
            outline.addLine(to: CGPoint(x: 120, y: 19)); outline.addLine(to: CGPoint(x: 114, y: 24)); outline.closeSubpath()
            s.stroke(outline, c.inkSecondary, 1.6)
            s.fill(outline, c.gold, DemoTimeline.progress(t, 0.14, 0.24))
            // "Continue": a pill that brings you back.
            if pill > 0 {
                s.layer(pill) { l in
                    l.shifted(0, (1 - pill) * 26) { m in
                        m.scaled(1 - 0.06 * pillPress, around: CGPoint(x: 71, y: 219)) { n in
                            n.rr(18, 204, 106, 30, 15, .black, 0.1)
                            n.rr(18, 202, 106, 30, 15, c.primary)
                            n.ribbon(32, 210, 9, 15, c.onPrimary, 0.95)
                            n.bar(50, 214, 40, 5, c.onPrimary, 0.9)
                            n.line(100, 217, 108, 217, c.onPrimary, 2)
                            n.line(104, 213, 108, 217, c.onPrimary, 2)
                            n.line(104, 221, 108, 217, c.onPrimary, 2)
                        }
                    }
                }
            }
        }
        // Two gestures: a drag up, then a tap on "continue".
        finger(166, ease(0.26, 0.46, 232, 90), DemoTimeline.window(t, 0.22, 0.49, 0.04), DemoTimeline.pulse(t, 0.22, 0.28))
        let ty = DemoTimeline.Keys([(0.54, 288), (0.63, Pen.gy(219)), (0.80, Pen.gy(219))]).at(t)
        finger(Pen.gx(71), ty, DemoTimeline.window(t, 0.54, 0.80, 0.04), pillPress)
    }

    // MARK: 7. An ayah as a picture (iOS: a wallpaper)

    func sceneShare() {
        let tapShare = DemoTimeline.pulse(t, 0.12, 0.19)
        let out = 1 - DemoTimeline.easeIn(p(0.86, 0.93))
        phone { s in
            let w = Pen.screenW
            s.header()
            s.rr(10, 36, w - 20, 104, 16, c.surface)
            s.rrStroke(10, 36, w - 20, 104, 16, c.hairline, 1)
            s.dot(26, 52, 8, c.primaryContainer)
            s.bar(22, 50.5, 8, 3, c.primary, 0.85)
            s.scaled(1 + 0.18 * tapShare, around: CGPoint(x: 120, y: 52)) { k in
                k.dot(120, 52, 10, lerpColor(c.surfaceMuted, c.primaryContainer, tapShare))
                k.iconShare(120, 52, 6, lerpColor(c.inkSecondary, c.primary, tapShare))
            }
            s.arabicCentered("بِسْمِ ٱللَّهِ", 18, cx: 71, cy: 82, c.ink, 1, maxWidth: 104)
            s.arabicCentered("ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ", 18, cx: 71, cy: 106, c.ink, 1, maxWidth: 104)
            s.bar(22, 124, 98, 4.5)
            s.rr(10, 152, w - 20, 90, 16, c.surface)
            s.rrStroke(10, 152, w - 20, 90, 16, c.hairline, 1)
            s.bar(22, 168, 98, 5)
        }
        layer(out) { l in
            // The veil, and the wallpaper that grows out of the ayah and settles in the middle: tall, like a lock screen.
            l.rr(-600, -600, 1500, 1500, 0, c.bg, DemoTimeline.easeInOut(p(0.18, 0.30)) * 0.45)
            let g = DemoTimeline.easeOut(p(0.19, 0.38))
            if g > 0 {
                let x = lerpF(Pen.gx(10), 100, g)
                let y = lerpF(Pen.gy(36), 18, g)
                let w = lerpF(Pen.screenW - 20, 100, g)
                let h = lerpF(104, 188, g)
                for k in 1...4 { l.rr(x - F(k), y + 4 + F(k) * 1.4, w + 2 * F(k), h, 18 + F(k), .black, 0.035 * g) }
                l.rr(x, y, w, h, 18, c.primary)
                l.rrStroke(x + 7, y + 7, w - 14, h - 14, 13, c.gold, 1.4, 0.9)
                // The clock of the lock screen, then the ayah.
                l.bar(x + w / 2 - 22, y + h * 0.13, 44, 9, c.onPrimary, 0.55)
                l.arabicCentered("بِسْمِ ٱللَّهِ", 22 * (w / 120), cx: x + w / 2, cy: y + h * 0.42, c.onPrimary, 1, maxWidth: w - 28)
                l.arabicCentered("ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ", 22 * (w / 120), cx: x + w / 2, cy: y + h * 0.58, c.onPrimary, 1, maxWidth: w - 28)
                l.bar(x + w / 2 - 20, y + h * 0.74, 40, 3.5, c.gold, 0.9)
                l.bar(x + w / 2 - 13, y + h * 0.82, 26, 3, c.onPrimary, 0.5)
            }
            // Where to send it.
            let tones = [c.primary, c.gold, c.learned]
            for k in 0...2 {
                let pop = DemoTimeline.easeOutBack(p(0.40 + F(k) * 0.04, 0.52 + F(k) * 0.04))
                let cx = 100 + F(k) * 50
                let cy: F = 236
                guard pop > 0.002 else { continue }
                let press = k == 0 ? DemoTimeline.pulse(t, 0.66, 0.72) : 0
                l.scaled(pop * (1 - 0.12 * press), around: CGPoint(x: cx, y: cy)) { m in
                    m.dot(cx, cy, 17, m.c.surface)
                    m.dot(cx, cy, 14.5, tones[k], 0.18)
                    switch k {
                    case 0:
                        m.rr(cx - 7, cy - 6, 14, 10, 4, tones[k])
                        var tail = Path()
                        tail.move(to: CGPoint(x: cx - 3, y: cy + 3)); tail.addLine(to: CGPoint(x: cx - 5, y: cy + 8)); tail.addLine(to: CGPoint(x: cx + 1, y: cy + 4)); tail.closeSubpath()
                        m.fill(tail, tones[k])
                    case 1:
                        m.iconShare(cx, cy, 7, tones[k])
                    default:
                        m.line(cx, cy - 7, cx, cy + 4, tones[k], 2.2)
                        m.line(cx - 4.5, cy, cx, cy + 4.5, tones[k], 2.2)
                        m.line(cx + 4.5, cy, cx, cy + 4.5, tones[k], 2.2)
                        m.line(cx - 7, cy + 8, cx + 7, cy + 8, tones[k], 2.2)
                    }
                }
            }
            let sent = p(0.70, 0.82)
            if sent > 0 {
                l.scaled(DemoTimeline.easeOutBack(sent), around: CGPoint(x: 118, y: 219)) { m in
                    m.dot(118, 219, 8, m.c.learned)
                    m.iconCheck(118, 219, 5.5, m.c.onLearned, 2)
                }
            }
        }
        finger(DemoTimeline.Keys([(0.04, 220), (0.11, Pen.gx(120))]).at(t), DemoTimeline.Keys([(0.04, 110), (0.11, Pen.gy(52))]).at(t),
               DemoTimeline.window(t, 0.04, 0.22, 0.04), tapShare)
        finger(DemoTimeline.Keys([(0.52, 150), (0.62, 100)]).at(t), DemoTimeline.Keys([(0.52, 284), (0.62, 240)]).at(t),
               DemoTimeline.window(t, 0.52, 0.80, 0.04), DemoTimeline.pulse(t, 0.66, 0.72))
    }

    // MARK: 8. Undo

    func sceneUndo() {
        let rowDx = DemoTimeline.Keys([(0.16, 0), (0.30, -164), (0.72, -164), (0.88, 0)]).at(t)
        let back = DemoTimeline.easeOutBack(p(0.74, 0.90))
        let dx = t < 0.7 ? rowDx : -164 * (1 - back)
        let shift = DemoTimeline.Keys([(0.30, 0), (0.42, -38), (0.72, -38), (0.82, 0)]).at(t)
        let barIn = DemoTimeline.easeOut(p(0.32, 0.42)) * (1 - DemoTimeline.easeIn(p(0.72, 0.78)))
        let press = DemoTimeline.pulse(t, 0.64, 0.70)
        phone { s in
            let w = Pen.screenW
            s.header(60)
            for i in 0...3 {
                let y = 36 + F(i) * 38
                if i == 1 {
                    // What the swipe uncovers.
                    let reveal = DemoTimeline.progress(t, 0.14, 0.20) * (1 - DemoTimeline.progress(t, 0.72, 0.8))
                    s.rr(10, y, w - 20, 30, 11, c.danger, 0.9 * reveal)
                    if reveal > 0 {
                        s.rr(112, y + 11, 12, 11, 2.5, c.onDanger, reveal)
                        s.rr(110, y + 8, 16, 3, 1.5, c.onDanger, reveal)
                    }
                    s.shifted(dx, 0) { $0.surahRow(y, surahNames[i]) }
                } else {
                    s.shifted(0, i > 1 ? shift : 0) { $0.surahRow(y, surahNames[i]) }
                }
            }
            // The bar: "Deleted. Undo", with a thin timer under it.
            if barIn > 0 {
                s.layer(barIn) { l in
                    l.shifted(0, (1 - barIn) * 24) { m in
                        m.scaled(1 - 0.05 * press, around: CGPoint(x: 71, y: 196)) { n in
                            n.rr(12, 182, 118, 28, 14, c.ink)
                            n.bar(26, 193, 38, 5, c.bg, 0.8)
                            var arrow = Path()
                            arrow.move(to: CGPoint(x: 106, y: 190))
                            arrow.addCurve(to: CGPoint(x: 114, y: 200), control1: CGPoint(x: 116, y: 186), control2: CGPoint(x: 122, y: 196))
                            n.stroke(arrow, c.primaryContainer, 2)
                            n.line(104, 190, 109, 186, c.primaryContainer, 2)
                            n.line(104, 190, 109, 194, c.primaryContainer, 2)
                            n.rr(20, 206, 102 * (1 - p(0.42, 0.62)), 2, 1, c.primary)
                        }
                    }
                }
            }
            s.tabBar(0)
        }
        let fxRow = DemoTimeline.Keys([(0.10, Pen.gx(112)), (0.16, Pen.gx(112)), (0.30, Pen.gx(30))]).at(t)
        finger(fxRow, Pen.gy(36 + 38 + 15), DemoTimeline.window(t, 0.10, 0.33, 0.04), DemoTimeline.pulse(t, 0.10, 0.16))
        let by = DemoTimeline.Keys([(0.54, 288), (0.63, Pen.gy(196))]).at(t)
        finger(Pen.gx(100), by, DemoTimeline.window(t, 0.54, 0.74, 0.04), press)
    }
}
