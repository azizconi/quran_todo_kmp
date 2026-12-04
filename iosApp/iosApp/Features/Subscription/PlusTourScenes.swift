import ComposeApp
import SwiftUI

// MARK: - Hifz+ tour scenes (three short loops for the subscription showcase)
//
// iOS only. Written with the `Pen` kit of the feature demos: a function of `t` (0...1) on a Canvas, theme colours only.
//   plusMistakes    0.12 / 0.24 two mistakes marked; 0.40 repeat card rises; 0.62 tap; 0.66-0.78 row turns learned + check
//   plusVoiceLesson 0.08-0.55 mic listens; 0.12 / 0.26 / 0.40 lines appear; 0.58 grades; 0.72 tap on the learned one
//   plusLevels      taps at 0.10 / 0.40 / 0.70: full text, first letters, empty outlines

private let ptFatiha: [String] = [
    "بِسْمِ ٱللَّهِ ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ",
    "ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَـٰلَمِينَ",
    "ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ",
    "مَـٰلِكِ يَوْمِ ٱلدِّينِ",
    "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ"
]

private func ptGx(_ x: F) -> F { Pen.phoneX + Pen.bezel + x }
private func ptGy(_ y: F) -> F { Pen.phoneTop + Pen.bezel + y }

extension Pen {
    // MARK: Helpers

    private func ptMic(_ cx: F, _ cy: F, _ color: Color) {
        rr(cx - 2.6, cy - 6.5, 5.2, 9.5, 2.6, color)
        var cup = Path()
        cup.move(to: CGPoint(x: cx - 5, y: cy - 1))
        cup.addCurve(to: CGPoint(x: cx + 5, y: cy - 1), control1: CGPoint(x: cx - 5, y: cy + 6), control2: CGPoint(x: cx + 5, y: cy + 6))
        stroke(cup, color, 1.5)
        line(cx, cy + 4.5, cx, cy + 7, color, 1.5)
        line(cx - 3, cy + 7, cx + 3, cy + 7, color, 1.5)
    }

    private func ptWave(_ x0: F, _ step: F, _ n: Int, _ cy: F, _ amp: F, _ color: Color) {
        for k in 0..<n {
            let h: F = 3 + amp * 12 * (0.5 + 0.5 * sin(2 * F.pi * t * 9 + F(k) * 1.1))
            bar(x0 + F(k) * step - 1.5, cy - h / 2, 3, h, color, 0.85)
        }
    }

    private func ptPop(_ start: F, _ end: F) -> F {
        max(0, DemoTimeline.easeOutBack(p(start, end)))
    }

    // MARK: 1. Mistakes are visible, and you repeat them

    func plusMistakes() {
        let press: F = DemoTimeline.pulse(t, 0.58, 0.66)
        let rise: F = DemoTimeline.easeOut(p(0.40, 0.54))
        let done: F = DemoTimeline.easeInOut(p(0.66, 0.74))
        let checkPop: F = ptPop(0.66, 0.78)
        let marks: [(Int, F)] = [(1, 0.12), (3, 0.24)]
        phone { s in
            s.rr(10, 20, 122, 142, 14, s.c.surface)
            s.rrStroke(10, 20, 122, 142, 14, s.c.hairline, 1)
            for i in 0..<5 {
                let y: F = 40 + F(i) * 25
                s.arabicRight(ptFatiha[i], 13, right: 128, cy: y, s.c.ink, 0.95, maxWidth: 104)
            }
            for (line, start) in marks {
                let y: F = 40 + F(line) * 25
                let tw: F = min(s.arabicWidth(ptFatiha[line], 13), 104)
                let k: F = max(0, DemoTimeline.easeOutBack(s.p(start, start + 0.07)))
                if k > 0 {
                    let pw: F = tw * 0.42 + 4
                    let pivot = CGPoint(x: 128 - pw / 2, y: y)
                    s.scaled(k, around: pivot) { z in
                        z.rr(126 - pw, y - 9, pw + 4, 18, 7, z.c.danger, 0.2)
                        z.rr(126 - pw, y + 8, pw + 4, 2.2, 1.1, z.c.danger, 0.9)
                    }
                }
            }
            // The card of repeats rises from the bottom of the screen.
            let lift: F = (1 - rise) * 110
            s.shifted(0, lift) { c in
                c.rr(4, 166, Pen.screenW - 8, 120, 18, c.c.surface)
                c.rrStroke(4, 166, Pen.screenW - 8, 120, 18, c.c.hairline, 1)
                c.rr(61, 172, 20, 3, 1.5, c.c.surfaceStrong)
                for r in 0..<2 {
                    let y: F = 182 + F(r) * 34
                    let first = r == 0
                    let g: F = first ? done : 0
                    let tap: F = first ? press : 0
                    c.scaled(1 - 0.03 * tap, around: CGPoint(x: 71, y: y + 13)) { z in
                        z.rr(10, y, 122, 26, 13, z.c.surfaceMuted)
                        z.rr(10, y, 122, 26, 13, z.c.learned, g)
                        z.dot(23, y + 13, 4, z.c.danger, 1 - g)
                        z.bar(34, y + 10.5, first ? 56 : 44, 5, lerpColor(z.c.ink, z.c.onLearned, g), lerpF(0.55, 0.9, g))
                        // The repeat button: a round play, which turns into the check.
                        z.dot(116, y + 13, 9, lerpColor(z.c.primary, z.c.onLearned, g))
                        z.layer(1 - g) { l in l.iconPlay(116.5, y + 13, 5.5, l.c.onPrimary) }
                        if first {
                            z.scaled(checkPop, around: CGPoint(x: 116, y: y + 13)) { m in
                                m.iconCheck(116, y + 13, 6.5, m.c.learned, 2.2)
                            }
                        }
                    }
                }
            }
        }
        let fx: F = DemoTimeline.Keys([(0.50, 170), (0.58, ptGx(116)), (0.70, ptGx(116))]).at(t)
        let fy: F = DemoTimeline.Keys([(0.50, 300), (0.58, ptGy(195)), (0.66, ptGy(195)), (0.74, 300)]).at(t)
        finger(fx, fy, DemoTimeline.window(t, 0.50, 0.74, 0.04), press)
    }

    // MARK: 2. The lesson listens

    func plusVoiceLesson() {
        let listen: F = DemoTimeline.window(t, 0.08, 0.55, 0.05)
        let grades: F = DemoTimeline.easeOut(p(0.58, 0.66))
        let press: F = DemoTimeline.pulse(t, 0.68, 0.76)
        let checkPop: F = ptPop(0.72, 0.84)
        let widths: [F] = [96, 84, 90]
        let lineIdx: [Int] = [0, 1, 2]
        let reveal: [F] = [0.12, 0.26, 0.40]
        phone { s in
            // The lesson card with a three-part progress strip.
            s.rr(10, 20, 122, 140, 16, s.c.surface)
            s.rrStroke(10, 20, 122, 140, 16, s.c.hairline, 1)
            for k in 0..<3 {
                let x: F = 18 + F(k) * 36.5
                s.rr(x, 28, 33, 4, 2, s.c.surfaceStrong)
                if k == 0 { s.rr(x, 28, 33, 4, 2, s.c.primary, 0.55) }
                if k == 1 { s.rr(x, 28, 33 * 0.55, 4, 2, s.c.primary) }
            }
            for k in 0..<3 {
                let y: F = 58 + F(k) * 32
                let q: F = DemoTimeline.easeInOut(s.p(reveal[k], reveal[k] + 0.07))
                s.layer(1 - q) { l in
                    l.rr(128 - widths[k], y - 5, widths[k], 10, 5, l.c.surfaceStrong, 0.55)
                }
                s.layer(q) { l in
                    l.arabicRight(ptFatiha[lineIdx[k]], 14, right: 128, cy: y, l.c.ink, 1, maxWidth: widths[k])
                }
            }
            // The mic: listening, with a ring and waves on both sides.
            let micAlpha: F = 1 - DemoTimeline.easeInOut(s.p(0.55, 0.62))
            s.layer(micAlpha) { m in
                let fr: F = (max(0, m.t - 0.08) * 2.6).truncatingRemainder(dividingBy: 1)
                if listen > 0 { m.circleStroke(71, 202, 17 + 11 * fr, m.c.primary, 1.6, (1 - fr) * 0.5 * listen) }
                let beat: F = 1 + 0.05 * listen * sin(2 * F.pi * m.t * 9)
                m.scaled(beat, around: CGPoint(x: 71, y: 202)) { z in
                    z.dot(71, 202, 17, z.c.primary)
                    z.ptMic(71, 202, z.c.onPrimary)
                }
                let amp: F = 0.1 + 0.9 * listen
                m.ptWave(24, 7, 5, 202, amp, m.c.primary)
                m.ptWave(94, 7, 5, 202, amp, m.c.primary)
            }
            // Three grades, no words: red, gold, green. The green one is the suggestion.
            let tints: [(Color, Color)] = [(s.c.danger.opacity(0.2), s.c.danger), (s.c.goldContainer, s.c.gold), (s.c.learnedContainer, s.c.learned)]
            let glow: F = 0.5 + 0.5 * sin(2 * F.pi * max(0, s.t - 0.62) * 4)
            for g in 0..<3 {
                let x: F = 10 + F(g) * 43
                let y: F = 186 + (1 - grades) * 14
                let pick = g == 2
                let scale: F = pick ? 1 - 0.06 * press : 1
                s.layer(grades) { l in
                    l.scaled(scale, around: CGPoint(x: x + 18, y: y + 16)) { z in
                        z.rr(x, y, 36, 32, 14, tints[g].0)
                        if pick {
                            let done: F = DemoTimeline.easeInOut(z.p(0.72, 0.80))
                            z.rr(x, y, 36, 32, 14, z.c.learned, done)
                            z.rrStroke(x - 2, y - 2, 40, 36, 16, z.c.learned, 1.6, (0.35 + 0.5 * glow) * (1 - done))
                            z.bar(x + 9, y + 14, 18, 4, z.c.learned, 0.9 * (1 - done))
                            z.scaled(checkPop, around: CGPoint(x: x + 18, y: y + 16)) { m in
                                m.iconCheck(x + 18, y + 16, 7, m.c.onLearned, 2.4)
                            }
                        } else {
                            z.bar(x + 9, y + 14, 18, 4, tints[g].1, 0.9)
                        }
                    }
                }
            }
        }
        let fx: F = DemoTimeline.Keys([(0.62, 190), (0.68, ptGx(112)), (0.80, ptGx(112))]).at(t)
        let fy: F = DemoTimeline.Keys([(0.62, 300), (0.68, ptGy(202)), (0.76, ptGy(202)), (0.84, 300)]).at(t)
        finger(fx, fy, DemoTimeline.window(t, 0.62, 0.84, 0.04), press)
    }

    // MARK: 3. Hide more as you grow

    func plusLevels() {
        let pos: F = DemoTimeline.Keys([(0.10, 0), (0.18, 0), (0.40, 1), (0.48, 1), (0.70, 2)]).at(t)
        let s1: F = 1 - DemoTimeline.progress(t, 0.34, 0.40)
        let s2: F = DemoTimeline.progress(t, 0.34, 0.40) * (1 - DemoTimeline.progress(t, 0.64, 0.70))
        let s3: F = DemoTimeline.progress(t, 0.64, 0.70)
        let lineIdx: [Int] = [0, 1, 2, 3]
        let tapAt: [F] = [0.10, 0.40, 0.70]
        var press: F = 0
        for a in tapAt { press = max(press, DemoTimeline.pulse(t, a - 0.03, a + 0.05)) }
        let segX: [F] = [30.3, 71, 111.7]
        phone { s in
            // The three-part control: the highlight slides under the glyphs.
            s.rr(10, 20, 122, 28, 14, s.c.surfaceMuted)
            s.rr(12 + pos * 40.7, 22, 38, 24, 12, s.c.primary)
            for k in 0..<3 {
                let cx: F = segX[k]
                let on: F = max(0, min(1, 1 - abs(pos - F(k))))
                let tint: Color = lerpColor(s.c.inkTertiary, s.c.onPrimary, on)
                switch k {
                case 0: s.bar(cx - 9, ptSegY(), 18, 3.5, tint)
                case 1: s.bar(cx - 5, ptSegY(), 10, 3.5, tint)
                default: s.rrStroke(cx - 9, ptSegY() - 1.5, 18, 6.5, 3, tint, 1.3)
                }
            }
            s.rr(10, 58, 122, 150, 14, s.c.surface)
            s.rrStroke(10, 58, 122, 150, 14, s.c.hairline, 1)
            for n in 0..<4 {
                let y: F = 86 + F(n) * 34
                let text = ptFatiha[lineIdx[n]]
                let natural: F = s.arabicWidth(text, 13)
                let size: F = 13 * min(1, 104 / natural)
                let w: F = min(natural, 104)
                s.layer(s1) { l in l.arabicRight(text, size, right: 124, cy: y, l.c.ink, 1) }
                // «Первые буквы»: in the place of every word, only its first letter (as the app's level does).
                s.layer(s2) { l in
                    var right: F = 124
                    for word in text.split(separator: " ").map(String.init) {
                        let ww: F = l.arabicWidth(word, size)
                        l.rr(right - ww, y - 7, ww, 14, 7, l.c.surfaceStrong, 0.45)
                        l.arabicCentered(ptFirstLetter(word), size, cx: right - ww / 2, cy: y, l.c.ink, 1)
                        right -= ww + size * 0.35
                    }
                }
                s.layer(s3) { l in
                    l.rrStroke(124 - w, y - 8, w, 16, 8, l.c.hairline, 1.2, 0.9)
                }
            }
        }
        let fxs: [(F, F)] = [(0.04, 170), (0.10, ptGx(segX[0])), (0.16, ptGx(segX[0])), (0.40, ptGx(segX[1])), (0.46, ptGx(segX[1])), (0.70, ptGx(segX[2])), (0.78, ptGx(segX[2]))]
        let fx: F = DemoTimeline.Keys(fxs).at(t)
        let fy: F = DemoTimeline.Keys([(0.04, 250), (0.10, ptGy(34)), (0.78, ptGy(34)), (0.88, 250)]).at(t)
        finger(fx, fy, DemoTimeline.window(t, 0.04, 0.88, 0.05), press)
    }
}

private func ptSegY() -> F { 34 }

/// The first letter of an Arabic word without its marks (ٱلْحَمْدُ → ٱ).
private func ptFirstLetter(_ word: String) -> String {
    let scalar = word.unicodeScalars.first { $0.properties.isAlphabetic && $0.properties.generalCategory != .nonspacingMark }
    return scalar.map { String(Character($0)) } ?? ""
}
