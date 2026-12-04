import ComposeApp
import SwiftUI

// Feature demo scenes A (see FeatureDemos.swift): tarawih, memory mode, lesson, plan, follow, reciters.
// The twin is FeatureDemoScenesA.kt: the same numbers. Phone screen units: 142 x 258. No stars anywhere: a crescent only.

/// Real Arabic lines (Al-Fatiha) that the scenes share.
private let aLines = [
    "بِسْمِ ٱللَّهِ ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ",
    "ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَـٰلَمِينَ",
    "ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ",
    "مَـٰلِكِ يَوْمِ ٱلدِّينِ",
    "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ",
    "ٱهْدِنَا ٱلصِّرَٰطَ ٱلْمُسْتَقِيمَ",
    "صِرَٰطَ ٱلَّذِينَ أَنْعَمْتَ عَلَيْهِمْ",
]

private func aGx(_ x: F) -> F { Pen.phoneX + Pen.bezel + x }

private func aGy(_ y: F) -> F { Pen.phoneTop + Pen.bezel + y }

extension Pen {
    private func aHeader(_ titleWidth: F = 54) {
        bar(14, 16, titleWidth, 8, c.ink, 0.82)
        dot(124, 20, 8, c.primaryContainer)
        dot(124, 20, 3, c.primary)
    }

    /// A thin crescent (outer circle minus a shifted inner one), opening to the upper right.
    private func aCrescent(_ cx: F, _ cy: F, _ r: F, _ color: Color, _ alpha: F = 1) {
        let outer = Path(ellipseIn: CGRect(x: cx - r, y: cy - r, width: 2 * r, height: 2 * r))
        let ri = r * 0.92
        let ox = cx + r * 0.30
        let oy = cy - r * 0.10
        let inner = Path(ellipseIn: CGRect(x: ox - ri, y: oy - ri, width: 2 * ri, height: 2 * ri))
        fill(outer.subtracting(inner), color, alpha)
    }

    /// A small microphone: a capsule, a cup under it and a foot.
    private func aMic(_ cx: F, _ cy: F, _ color: Color) {
        rr(cx - 2.6, cy - 6.5, 5.2, 9.5, 2.6, color)
        var cup = Path()
        cup.move(to: CGPoint(x: cx - 5, y: cy - 1))
        cup.addCurve(to: CGPoint(x: cx + 5, y: cy - 1), control1: CGPoint(x: cx - 5, y: cy + 6), control2: CGPoint(x: cx + 5, y: cy + 6))
        stroke(cup, color, 1.5)
        line(cx, cy + 4.5, cx, cy + 7, color, 1.5)
        line(cx - 3, cy + 7, cx + 3, cy + 7, color, 1.5)
    }

    /// `n` voice bars from `x0`, `step` apart, centred on `cy`; `amp` 0...1 is how loud (the phase runs an even number of turns per loop).
    private func aWave(_ x0: F, _ step: F, _ n: Int, _ cy: F, _ amp: F, _ color: Color, _ alpha: F = 0.85) {
        for k in 0..<n {
            let h = 3 + amp * 12 * (0.5 + 0.5 * sin(2 * F.pi * t * 9 + F(k) * 1.1))
            bar(x0 + F(k) * step - 1.5, cy - h / 2, 3, h, color, alpha)
        }
    }

    // MARK: 1. Tarawih: night, a crescent, rakat dots in pairs, ayah lines lit one by one

    func featureTarawih() {
        let ivory = lerpColor(.white, c.gold, 0.18)
        // A night screen even in the light theme: black tinted by the brand colour.
        phone(screen: lerpColor(.black, c.primary, 0.22)) { s in
            s.dot(71, 38, 34, c.gold, 0.06)
            s.dot(71, 38, 22, c.gold, 0.07)
            s.aCrescent(71, 36, 13, c.gold)
            // Four pairs of rakat: each dot pops gold, the second a moment after the first.
            for i in 0...3 {
                let cx: F = 71 + (F(i) - 1.5) * 30
                for k in 0...1 {
                    let x: F = cx + (k == 0 ? -6 : 6)
                    let st: F = 0.12 + 0.14 * F(i) + 0.04 * F(k)
                    s.dot(x, 72, 3.6, ivory, 0.22)
                    s.dot(x, 72, 3.6 * DemoTimeline.easeOutBack(s.p(st, st + 0.05)), c.gold)
                }
            }
            // The soft highlight walks down the lines.
            for i in 0...4 {
                let y: F = 108 + F(i) * 30
                let a: F = 0.12 + 0.13 * F(i)
                let lit = DemoTimeline.window(s.t, a, a + 0.16, 0.04)
                s.rr(10, y - 13, 122, 26, 10, ivory, 0.05)
                s.rr(10, y - 13, 122, 26, 10, s.c.gold, 0.2 * lit)
                s.dot(20, y, 2.5, s.c.gold, lit)
                s.arabicRight(aLines[i], 14, right: 124, cy: y, ivory, 0.5 + 0.5 * lit, maxWidth: 96)
            }
        }
    }

    // MARK: 2. Memory mode: hidden lines open one by one as the voice reads them

    func featureMemoryMode() {
        let widths: [F] = [90, 100, 76, 96, 84, 70]
        let press = DemoTimeline.pulse(t, 0.08, 0.16)
        let loud = DemoTimeline.window(t, 0.16, 0.88, 0.05)
        phone { s in
            s.aHeader()
            s.rr(10, 34, 122, 158, 14, c.surface)
            s.rrStroke(10, 34, 122, 158, 14, c.hairline, 1)
            for i in 0...5 {
                let y: F = 52 + F(i) * 23
                let w = widths[i]
                let r: F = 0.22 + 0.085 * F(i)
                let q = DemoTimeline.easeInOut(s.p(r, r + 0.06))
                // Hidden: two soft bars, one wider and fainter, so the line looks blurred.
                s.layer(1 - q) { l in
                    l.rr(128 - w - 3, y - 7.5, w + 6, 15, 7.5, l.c.surfaceStrong, 0.28)
                    l.rr(128 - w, y - 5, w, 10, 5, l.c.surfaceStrong, 0.55)
                }
                s.layer(q) { l in l.arabicRight(aLines[i], 13, right: 128, cy: y, l.c.ink, 1, maxWidth: w) }
            }
            // One word of line 3 goes red for a moment and settles.
            let e = DemoTimeline.pulse(s.t, 0.44, 0.60)
            if e > 0 {
                let tw = min(s.arabicWidth(aLines[2], 13), widths[2])
                let y: F = 52 + 2 * 23
                s.rr(128 - tw - 2, y - 8, tw * 0.45 + 2, 16, 6, s.c.danger, 0.28 * e)
                s.bar(128 - tw, y + 8, tw * 0.4, 2, s.c.danger, 0.8 * e)
            }
            // The voice: a round button with a wave on each side.
            let fr = (max(0, s.t - 0.14) * 3.2).truncatingRemainder(dividingBy: 1)
            if loud > 0 { s.circleStroke(71, 224, 13 + 7 * fr, s.c.primary, 1.5, (1 - fr) * 0.5 * loud) }
            s.dot(71, 224, 13 * (1 - 0.1 * press), s.c.primary)
            s.aMic(71, 224, s.c.onPrimary)
            let amp = 0.12 + 0.88 * loud
            s.aWave(41, -7, 5, 224, amp, s.c.primary)
            s.aWave(101, 7, 5, 224, amp, s.c.primary)
        }
        let fx = DemoTimeline.Keys([(0.02, 178), (0.09, aGx(71)), (0.22, aGx(71))]).at(t)
        let fy = DemoTimeline.Keys([(0.02, 290), (0.09, aGy(224)), (0.16, aGy(224)), (0.22, 290)]).at(t)
        finger(fx, fy, DemoTimeline.window(t, 0.02, 0.22, 0.04), press)
    }

    // MARK: 3. Lesson: new, recent, review fill one after another and get their checks

    func featureLesson() {
        let tones = [(c.primaryContainer, c.primary), (c.goldContainer, c.gold), (c.learnedContainer, c.learned)]
        let press = DemoTimeline.pulse(t, 0.08, 0.15)
        phone { s in
            s.aHeader(64)
            for j in 0...2 {
                let y: F = 38 + F(j) * 56
                let st: F = 0.16 + 0.20 * F(j)
                let en = st + 0.16
                let f = DemoTimeline.easeInOut(s.p(st, en))
                s.rr(10, y, Pen.screenW - 20, 50, 13, s.c.surface)
                s.rrStroke(10, y, Pen.screenW - 20, 50, 13, s.c.hairline, 1)
                s.dot(26, y + 16, 9, tones[j].0)
                s.dot(26, y + 16, 3.5, tones[j].1)
                s.bar(43, y + 10, 50 - F(j) * 6, 5, s.c.ink, 0.6)
                s.bar(43, y + 20, 32, 3.5)
                s.rr(18, y + 34, 106, 7, 3.5, s.c.surfaceStrong)
                s.rr(18, y + 34, 106 * f, 7, 3.5, tones[j].1)
                let pop = s.p(en, en + 0.06)
                if pop > 0 {
                    let k = DemoTimeline.easeOutBack(pop)
                    s.scaled(k, around: CGPoint(x: 116, y: y + 16)) { z in
                        z.dot(116, y + 16, 8.5, z.c.learned)
                        z.iconCheck(116, y + 16, 6.5, z.c.onLearned, 2.2)
                    }
                }
            }
            // The start button: pressed at the start, it dims once the lesson runs.
            s.layer(1 - 0.45 * s.p(0.16, 0.24)) { l in
                let k = 1 - 0.05 * press
                l.scaled(k, around: CGPoint(x: 71, y: 229)) { z in
                    z.rr(16, 214, 110, 30, 15, z.c.primary)
                    z.iconPlay(46, 229, 8, z.c.onPrimary)
                    z.bar(60, 226, 44, 6, z.c.onPrimary, 0.85)
                }
            }
        }
        let fx = DemoTimeline.Keys([(0.02, 178), (0.09, aGx(71)), (0.22, aGx(71))]).at(t)
        let fy = DemoTimeline.Keys([(0.02, 290), (0.09, aGy(229)), (0.16, aGy(229)), (0.22, 290)]).at(t)
        finger(fx, fy, DemoTimeline.window(t, 0.02, 0.22, 0.04), press)
    }

    // MARK: 4. Plan: an open arc of days, a finish flag that the slider moves along it

    func featurePlan() {
        let cx: F = 71
        let cy: F = 108
        // The finish marker, as a tick index: more days to the right, fewer to the left, then it holds.
        let m = DemoTimeline.Keys([(0, 7), (0.26, 7), (0.42, 11), (0.50, 11), (0.68, 5), (1, 5)]).at(t)
        let knob: F = 22 + 98 * (m - 3) / 8
        let filled = ease(0.04, 0.30, -0.5, 6.5)
        func angle(_ i: F) -> F { (120 + i * 300 / 11) * .pi / 180 }
        phone { s in
            s.aHeader()
            for i in 0...11 {
                let a = angle(F(i))
                let inside = F(i) <= m + 0.5
                let color: Color = !inside ? s.c.hairline : (F(i) <= filled ? s.c.primary : s.c.surfaceStrong)
                let grow: F = (inside && F(i) <= filled) ? 1 : 0.82
                let r1: F = 47
                let r2: F = 47 + 10 * grow
                s.line(cx + cos(a) * r1, cy + sin(a) * r1, cx + cos(a) * r2, cy + sin(a) * r2, color, 4, inside ? 1 : 0.6)
            }
            // The finish: a flag on the arc at the marker (between two ticks while it slides).
            let am = angle(m)
            let fx0 = cx + cos(am) * 62
            let fy0 = cy + sin(am) * 62
            s.dot(cx + cos(am) * 52, cy + sin(am) * 52, 6.5, s.c.gold)
            s.line(fx0, fy0, fx0, fy0 - 14, s.c.ink, 1.6, 0.85)
            var flag = Path()
            flag.move(to: CGPoint(x: fx0, y: fy0 - 14))
            flag.addLine(to: CGPoint(x: fx0 + 9, y: fy0 - 10.5))
            flag.addLine(to: CGPoint(x: fx0, y: fy0 - 7))
            flag.closeSubpath()
            s.fill(flag, s.c.gold)
            // Inside the arc: a calendar and two quiet bars.
            s.iconCalendar(cx, cy - 6, 10, s.c.inkTertiary)
            s.bar(cx - 16, cy + 14, 32, 5, s.c.ink, 0.55)
            s.bar(cx - 11, cy + 24, 22, 4)
            s.bar(30, 176, 82, 5)
            s.bar(44, 188, 54, 4)
            // The slider.
            s.rr(22, 210, 98, 6, 3, s.c.surfaceStrong)
            s.rr(22, 210, knob - 22, 6, 3, s.c.primary)
            s.dot(knob, 213, 9, s.c.surface)
            s.circleStroke(knob, 213, 9, s.c.primary, 2)
            s.dot(knob, 213, 4, s.c.primary)
        }
        let fy = DemoTimeline.Keys([(0.20, 290), (0.27, aGy(213)), (0.64, aGy(213)), (0.72, 290)]).at(t)
        finger(aGx(knob), fy, DemoTimeline.window(t, 0.20, 0.72, 0.05), DemoTimeline.window(t, 0.26, 0.68, 0.02))
    }

    // MARK: 5. Follow: the lit line moves down the page with the reading

    func featureFollow() {
        let frames: [(F, F)] = (0...4).flatMap { (i: Int) -> [(F, F)] in
            [(0.10 + 0.15 * F(i), F(i)), (0.20 + 0.15 * F(i), F(i))]
        }
        let hl = DemoTimeline.Keys(frames).at(t)
        let scroll = -max(0, hl - 2.4) * 34
        let loud = DemoTimeline.window(t, 0.06, 0.90, 0.05)
        phone { s in
            s.shifted(0, scroll) { page in
                for i in 0...6 {
                    let y: F = 50 + F(i) * 32
                    let l = max(0, min(1, 1 - abs(hl - F(i)) * 1.6))
                    // A line that scrolls up under the header fades out: nothing may show above the screen.
                    let v = max(0, min(1, (y + scroll - 40) / 16))
                    if v <= 0 { continue }
                    page.rr(8, y - 14, 126, 28, 10, page.c.primary, 0.12 * l * v)
                    page.rr(130, y - 9, 2.5, 18, 1.25, page.c.primary, l * v)
                    page.arabicRight(aLines[i], 15, right: 126, cy: y, page.c.ink, (0.5 + 0.5 * l) * v, maxWidth: 112)
                }
            }
            s.rr(0, 0, Pen.screenW, 30, 0, s.c.bg)
            s.aHeader()
            // The reading strip: a round mic and the wave of the voice.
            s.rr(0, 212, Pen.screenW, 80, 0, s.c.surface)
            s.line(0, 212, Pen.screenW, 212, s.c.hairline, 1)
            s.dot(24, 235, 11, s.c.primary)
            s.aMic(24, 235, s.c.onPrimary)
            s.aWave(48, 8, 11, 235, 0.12 + 0.88 * loud, s.c.primary)
        }
    }

    // MARK: 6. Reciters: the finger picks the second one, play, the word highlight walks

    func featureReciters() {
        let words = ["بِسْمِ", "ٱللَّهِ", "ٱلرَّحْمَـٰنِ", "ٱلرَّحِيمِ"]
        let tones = [(c.primaryContainer, c.primary), (c.goldContainer, c.gold), (c.learnedContainer, c.learned), (c.surfaceMuted, c.inkTertiary)]
        let sel = DemoTimeline.easeInOut(p(0.26, 0.34))
        let rise = DemoTimeline.easeOut(p(0.38, 0.46))
        let pause = p(0.50, 0.54)
        let loud = DemoTimeline.window(t, 0.52, 0.90, 0.04)
        phone { s in
            s.aHeader()
            // The line that is read, word by word.
            s.rr(10, 34, 122, 40, 13, s.c.surface)
            s.rrStroke(10, 34, 122, 40, 13, s.c.hairline, 1)
            for k in 0...3 {
                let cxw: F = 114 - F(k) * 29
                let st: F = 0.52 + F(k) * 0.09
                let lit = DemoTimeline.window(s.t, st, st + 0.11, 0.02)
                s.rr(cxw - 14, 44, 28, 20, 8, s.c.primaryContainer, lit)
                s.arabicCentered(words[k], 13, cx: cxw, cy: 54, s.c.ink, 0.6 + 0.4 * lit, maxWidth: 25)
            }
            // The list of reciters.
            for i in 0...3 {
                let y: F = 84 + F(i) * 34
                let on: F = i == 1 ? sel : 0
                s.rr(10, y, Pen.screenW - 20, 30, 11, s.c.surface)
                s.rr(10, y, Pen.screenW - 20, 30, 11, s.c.primaryContainer, 0.6 * on)
                s.rrStroke(10, y, Pen.screenW - 20, 30, 11, on > 0 ? s.c.primary : s.c.hairline, on > 0 ? 1.5 : 1, on > 0 ? on : 1)
                s.dot(27, y + 15, 10, tones[i].0)
                s.dot(27, y + 15, 4, tones[i].1)
                s.bar(45, y + 9, 44 - F(i % 2) * 8, 5, s.c.ink, 0.62)
                s.bar(45, y + 18, 28, 3.5)
                if i == 1 {
                    let pop = s.p(0.30, 0.38)
                    if pop > 0 {
                        let k = DemoTimeline.easeOutBack(pop)
                        s.scaled(k, around: CGPoint(x: 116, y: y + 15)) { z in
                            z.dot(116, y + 15, 8, z.c.primary)
                            z.iconCheck(116, y + 15, 6, z.c.onPrimary, 2.2)
                        }
                    }
                }
            }
            // The mini player rises from the bottom: play turns into pause, the sound moves.
            s.layer(rise) { l in
                l.shifted(0, (1 - rise) * 30) { z in
                    z.rr(8, 222, 126, 32, 14, z.c.surface)
                    z.rrStroke(8, 222, 126, 32, 14, z.c.hairline, 1)
                    z.dot(26, 238, 11, z.c.primary)
                    z.layer(1 - pause) { y in y.iconPlay(26, 238, 9, y.c.onPrimary) }
                    z.layer(pause) { y in y.iconPause(26, 238, 9, y.c.onPrimary) }
                    z.aWave(52, 8.5, 9, 238, 0.1 + 0.9 * loud, z.c.primary)
                }
            }
        }
        let fx = DemoTimeline.Keys([(0.14, 178), (0.24, aGx(100)), (0.34, aGx(100)), (0.44, aGx(26)), (0.60, aGx(26))]).at(t)
        let fy = DemoTimeline.Keys([(0.14, 290), (0.24, aGy(135)), (0.34, aGy(135)), (0.44, aGy(238)), (0.60, aGy(238)), (0.66, 290)]).at(t)
        finger(fx, fy, DemoTimeline.window(t, 0.14, 0.66, 0.04), max(DemoTimeline.pulse(t, 0.22, 0.30), DemoTimeline.pulse(t, 0.46, 0.54)))
    }
}
