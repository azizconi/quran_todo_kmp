import ComposeApp
import SwiftUI

// Feature demo scenes B (see FeatureDemos.swift). Screen units as in Demos.swift: 142 wide; the finger lives in global coordinates
// (`bgx`, `bgy` turn a screen point into one). The Kotlin twin is FeatureDemoScenesB.kt: same numbers.

extension Pen {
    private static func bgx(_ x: F) -> F { phoneX + bezel + x }
    private static func bgy(_ y: F) -> F { phoneTop + bezel + y }

    /// A small bar header like the other screens: a title bar and a round badge.
    private func bHeader(_ titleWidth: F = 54) {
        bar(14, 12, titleWidth, 8, c.ink, 0.82)
        dot(124, 16, 7, c.primaryContainer)
    }

    // MARK: 1. Tajweed: the letters take their colours

    /// text, middle x, middle y, colour group (-1: stays plain)
    private static let bTajweedWords: [(String, F, F, Int)] = [
        ("بِسْمِ", 98, 60, -1), ("ٱللَّهِ", 42, 60, 1),
        ("ٱلرَّحْمَـٰنِ", 98, 104, 0), ("ٱلرَّحِيمِ", 42, 104, 3),
        ("ٱلْحَمْدُ", 98, 148, 2), ("لِلَّهِ", 42, 148, 1),
        ("رَبِّ", 98, 192, 2), ("ٱلْعَـٰلَمِينَ", 42, 192, 0),
    ]

    func featureTajweed() {
        // Red, green, blue (fixed, soft, readable on light and dark) and gold, one after another.
        let tints: [Color] = [c.danger, c.learned, Color(red: 0.31, green: 0.53, blue: 0.78), c.gold]
        let starts: [F] = [0.10, 0.22, 0.34, 0.46]
        phone { s in
            s.rr(8, 30, 126, 206, 14, c.surface)
            s.rrStroke(8, 30, 126, 206, 14, c.hairline, 1)
            s.bar(51, 37, 40, 4, c.inkTertiary, 0.6)
            for (text, cx, cy, group) in Pen.bTajweedWords {
                // The plain word melts into the coloured one.
                let a: F = group < 0 ? 0 : DemoTimeline.easeOut(s.p(starts[group], starts[group] + 0.10))
                s.arabicCentered(text, 17, cx: cx, cy: cy, c.ink, 1 - a, maxWidth: 54)
                if group >= 0 {
                    s.arabicCentered(text, 17, cx: cx, cy: cy, tints[group], a, maxWidth: 54)
                    s.dot(cx, cy + 15, 2.4, tints[group], a)
                }
            }
            // The legend pill pops under the tapped word.
            let pop = DemoTimeline.easeOutBack(s.p(0.65, 0.76))
            let fade = 1 - s.p(0.90, 0.95)
            s.layer(min(1, pop) * fade) { l in
                l.scaled(max(pop, 0), around: CGPoint(x: 88, y: 126)) { k in
                    k.rr(48, 118, 80, 16, 8, c.surface)
                    k.rrStroke(48, 118, 80, 16, 8, c.hairline, 1)
                    k.dot(59, 126, 4.5, tints[0])
                    k.bar(69, 123.5, 46, 5, c.ink, 0.5)
                }
            }
        }
        let fx = DemoTimeline.Keys([(0.54, 196), (0.62, Pen.bgx(98)), (0.92, Pen.bgx(98))]).at(t)
        let fy = DemoTimeline.Keys([(0.54, 170), (0.62, Pen.bgy(106)), (0.92, Pen.bgy(106))]).at(t)
        finger(fx, fy, DemoTimeline.window(t, 0.54, 0.92, 0.05), DemoTimeline.pulse(t, 0.62, 0.72))
    }

    // MARK: 2. Tafsir: tap an ayah, a sheet with the explanation rises

    func featureTafsir() {
        let tap = DemoTimeline.pulse(t, 0.19, 0.29)
        let rise = ease(0.30, 0.46, 0, 1, DemoTimeline.easeOut)
        let sheetTop = lerpF(270, 112, rise)
        phone { s in
            s.bHeader()
            s.scaled(1 - 0.03 * tap, around: CGPoint(x: 71, y: 80)) { k in
                k.rr(10, 34, 122, 92, 16, c.surface)
                k.rrStroke(10, 34, 122, 92, 16, c.primary, 1.5, tap)
                k.rrStroke(10, 34, 122, 92, 16, c.hairline, 1)
                k.arabicCentered("ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَـٰلَمِينَ", 17, cx: 71, cy: 62, c.ink, 1, maxWidth: 104)
                k.bar(20, 90, 102, 5)
                k.bar(20, 100, 76, 5)
            }
            // The veil, then the sheet with its grabber and heading.
            s.rr(0, 0, Pen.screenW, 330, 0, .black, 0.22 * rise)
            s.rr(0, sheetTop, Pen.screenW, 300, 18, c.surface)
            s.rrStroke(0, sheetTop, Pen.screenW, 300, 18, c.hairline, 1)
            s.rr(61, sheetTop + 7, 20, 3.5, 1.75, c.inkTertiary, 0.6)
            s.bar(16, sheetTop + 22, 60, 7, c.ink, 0.8)
            s.dot(124, sheetTop + 25, 7, c.primaryContainer)
            let widths: [F] = [110, 104, 110, 92, 64]
            for i in 0..<5 {
                let a = s.p(0.46 + 0.06 * F(i), 0.52 + 0.06 * F(i))
                s.layer(a) { l in
                    l.shifted(0, (1 - a) * 6) { k in k.bar(16, sheetTop + 44 + F(i) * 14, widths[i], 5) }
                }
            }
        }
        let fx = DemoTimeline.Keys([(0.08, 190), (0.18, Pen.bgx(71)), (0.40, Pen.bgx(71))]).at(t)
        let fy = DemoTimeline.Keys([(0.08, 200), (0.18, Pen.bgy(70)), (0.40, Pen.bgy(70))]).at(t)
        finger(fx, fy, DemoTimeline.window(t, 0.08, 0.40, 0.04), tap)
    }

    // MARK: 3. Report: the week in bars, a ring, then it is shared

    func featureReport() {
        let heights: [F] = [28, 40, 22, 52, 46, 60, 38]
        let press = DemoTimeline.pulse(t, 0.60, 0.68)
        let lift = ease(0.64, 0.76, 0, 1)
        phone { s in
            s.scaled(1 + 0.03 * lift, around: CGPoint(x: 71, y: 128)) { k in
                k.rr(10, 34 + 4 * lift, 126, 200, 16, .black, 0.06 * lift)
                k.rr(8, 28, 126, 200, 16, c.surface)
                k.rrStroke(8, 28, 126, 200, 16, c.hairline, 1)
                k.bar(20, 42, 56, 7, c.ink, 0.8)
                k.dot(118, 46, 8, c.primaryContainer)
                k.dot(118, 46, 3, c.primary)
                k.line(16, 138, 126, 138, c.hairline, 1)
                for i in 0..<7 {
                    let x = 18 + F(i) * 16
                    let e = DemoTimeline.easeOutBack(k.p(0.06 + 0.04 * F(i), 0.18 + 0.04 * F(i)))
                    k.rr(x, 138 - heights[i] * max(e, 0), 10, heights[i] * max(e, 0), 4, c.primary, i == 5 ? 1 : 0.5)
                    k.bar(x + 2, 144, 6, 3)
                }
                k.ring(46, 180, 19, 7, ease(0.38, 0.54, 0, 0.78), c.learned)
                k.bar(38, 178, 16, 4, c.ink, 0.5)
                k.bar(80, 168, 40, 6, c.ink, 0.7)
                k.bar(80, 180, 30, 4.5)
                k.bar(80, 189, 36, 4.5)
                k.dot(114, 208, 11 + 1.5 * press, c.primaryContainer)
                k.iconShare(114, 208, 6, c.primary)
            }
        }
        let fx = DemoTimeline.Keys([(0.50, 215), (0.58, Pen.bgx(114)), (0.84, Pen.bgx(114))]).at(t)
        let fy = DemoTimeline.Keys([(0.50, 262), (0.58, Pen.bgy(208)), (0.84, Pen.bgy(208))]).at(t)
        finger(fx, fy, DemoTimeline.window(t, 0.50, 0.86, 0.05), press)
    }

    // MARK: 4. Wallpaper: a calligraphy card becomes the lock screen

    func featureWallpaper() {
        let g = ease(0.22, 0.48, 0, 1)
        let pop = max(0, DemoTimeline.easeOutBack(p(0.04, 0.18)))
        let w = Pen.screenW
        let x = lerpF(36, 0, g), y = lerpF(86, 0, g)
        let cw = lerpF(70, w, g), ch = lerpF(96, 330, g)
        let radius = lerpF(14, 0, g)
        let lock = p(0.54, 0.64)
        phone { s in
            s.bHeader(48)
            // What stays around the card melts away while it grows.
            s.layer((1 - g) * min(1, pop)) { l in
                l.bar(48, 196, 46, 5, c.ink, 0.5)
                l.bar(58, 206, 26, 4)
            }
            s.scaled(g > 0 ? 1 : pop, around: CGPoint(x: 71, y: 134)) { k in
                k.transformed({ gc in
                    gc.clip(to: Path(roundedRect: CGRect(x: x, y: y, width: cw, height: ch), cornerRadius: radius, style: .continuous))
                }) { r in
                    r.rr(x, y, cw, ch, 0, c.primary)
                    r.dot(x + cw * 0.85, y + ch * 0.12, cw * 0.55, c.gold, 0.20)
                    r.dot(x + cw * 0.10, y + ch * 0.95, cw * 0.60, c.primaryContainer, 0.18)
                    r.circleStroke(x + cw * 0.5, y + ch * 0.5, cw * 0.42, c.onPrimary, 1.5, 0.18)
                    r.arabicCentered("اقرأ", lerpF(30, 46, g), cx: x + cw / 2, cy: lerpF(134, 150, g), c.onPrimary, 1, maxWidth: cw - 16)
                }
            }
            // The lock screen: a thick bar for the time, a small one for the date (no digits).
            s.layer(lock) { l in
                l.shifted(0, (1 - lock) * -6) { k in
                    k.rr(31, 46, 80, 22, 11, c.onPrimary, 0.92)
                    k.bar(46, 76, 50, 6, c.onPrimary, 0.7)
                }
                l.rr(54, 244, 34, 4, 2, c.onPrimary, 0.6)
            }
        }
    }

    // MARK: 5. Meanings: a vertical feed of ayah cards

    func featureMeanings() {
        let g = p(0.30, 0.52)
        let off = 112 * DemoTimeline.easeInOut(g)
        let ayahs = ["ٱلْحَمْدُ لِلَّهِ", "رَبِّ ٱلْعَـٰلَمِينَ", "ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ"]
        phone { s in
            let w = Pen.screenW
            for i in 0..<3 {
                let y = 34 + F(i) * 112 - off
                // The first card leaves, the second grows into its place.
                let a: F = i == 0 ? 1 - DemoTimeline.easeIn(g) : 1
                let sc: F = i == 1 ? 0.95 + 0.05 * DemoTimeline.easeInOut(g) : 1
                s.layer(a) { l in
                    l.scaled(sc, around: CGPoint(x: 71, y: y + 50)) { k in
                        k.rr(10, y, w - 20, 100, 16, c.surface)
                        k.rrStroke(10, y, w - 20, 100, 16, c.hairline, 1)
                        k.dot(122, y + 15, 8, c.primaryContainer)
                        k.bar(118, y + 13.5, 8, 3, c.primary, 0.85)
                        k.arabicCentered(ayahs[i], 18, cx: 71, cy: y + 40, c.ink, 1, maxWidth: 104)
                        k.bar(20, y + 66, 102, 5)
                        k.bar(20, y + 76, 72, 5)
                    }
                }
            }
            s.rr(0, 0, w, 28, 0, c.bg)
            s.bHeader()
        }
        let fy = 226 - 96 * DemoTimeline.easeInOut(p(0.30, 0.52))
        finger(Pen.bgx(71), fy, DemoTimeline.window(t, 0.20, 0.58, 0.05), DemoTimeline.window(t, 0.26, 0.52, 0.03))
    }

    // MARK: 6. Quiz: which word is different? Tap the right answer

    func featureQuiz() {
        let hint = DemoTimeline.easeInOut(p(0.06, 0.20))
        let done = DemoTimeline.easeInOut(p(0.50, 0.60))
        let press = DemoTimeline.pulse(t, 0.46, 0.56)
        let checkPop = max(0, DemoTimeline.easeOutBack(p(0.54, 0.66)))
        let lines: [[String]] = [["وَلَهُمْ", "عَذَابٌ", "عَظِيمٌ"], ["وَلَهُمْ", "عَذَابٌ", "أَلِيمٌ"]]
        let slots: [F] = [108, 74, 38]
        phone { s in
            s.bHeader(48)
            for (n, words) in lines.enumerated() {
                let y = 30 + F(n) * 60
                s.rr(10, y, 122, 52, 14, c.surface)
                s.rrStroke(10, y, 122, 52, 14, c.hairline, 1)
                // The word that differs is marked softly in both lines.
                s.rr(slots[2] - 20, y + 12, 40, 28, 8, c.gold, 0.28 * hint)
                for (k, word) in words.enumerated() {
                    s.arabicCentered(word, 15, cx: slots[k], cy: y + 26, c.ink, 1, maxWidth: 34)
                }
            }
            // Two answers: the first is right; it turns learned with a check, the other dims.
            s.layer(1 - 0.6 * done) { l in
                l.rr(10, 204, 122, 26, 13, c.surface)
                l.rrStroke(10, 204, 122, 26, 13, c.hairline, 1)
                l.dot(24, 217, 5, c.primaryContainer)
                l.bar(36, 214.5, 44, 5, c.ink, 0.5)
            }
            s.scaled(1 - 0.03 * press, around: CGPoint(x: 71, y: 181)) { k in
                k.rr(10, 168, 122, 26, 13, c.surface)
                k.rr(10, 168, 122, 26, 13, c.learned, done)
                k.rrStroke(10, 168, 122, 26, 13, c.hairline, 1, 1 - done)
                k.dot(24, 181, 5, lerpColor(c.primaryContainer, c.onLearned, done))
                k.bar(36, 178.5, 50, 5, lerpColor(c.ink, c.onLearned, done), lerpF(0.5, 0.9, done))
                k.scaled(checkPop, around: CGPoint(x: 116, y: 181)) { m in
                    m.dot(116, 181, 9, c.onLearned)
                    m.iconCheck(116, 181, 7, c.learned, 2.2)
                }
            }
        }
        let fx = DemoTimeline.Keys([(0.32, 190), (0.44, Pen.bgx(71)), (0.62, Pen.bgx(71))]).at(t)
        let fy = DemoTimeline.Keys([(0.32, 262), (0.44, Pen.bgy(181)), (0.62, Pen.bgy(181))]).at(t)
        finger(fx, fy, DemoTimeline.window(t, 0.32, 0.64, 0.05), press)
    }
}
