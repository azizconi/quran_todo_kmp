package tj.app.quran_todo.ui.update

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import tj.app.quran_todo.ui.update.DemoTimeline.Keys
import tj.app.quran_todo.ui.update.Pen.Companion.ScreenW

// Feature demo scenes B (see FeatureDemos.kt). Screen units as in Demos.kt: 142 wide; the finger lives in global coordinates
// (bGx, bGy turn a screen point into one). The Swift twin is FeatureDemoScenesB.swift: same numbers.

private fun bGx(x: Float) = Pen.PhoneX + Pen.Bezel + x
private fun bGy(y: Float) = Pen.PhoneTop + Pen.Bezel + y

/** [block] drawn [s] times bigger around the point [px], [py]. */
private fun Pen.bScaled(s: Float, px: Float, py: Float, block: Pen.() -> Unit) = transformed({ scale(s, s, pivot = Offset(px, py)) }, block)

/** A small bar header like the other screens: a title bar and a round badge. */
private fun Pen.bHeader(titleWidth: Float = 54f) {
    bar(14f, 12f, titleWidth, 8f, c.ink, 0.82f)
    dot(124f, 16f, 7f, c.primaryContainer)
}

// -- 1. Tajweed: the letters take their colours -----------------------------------------------------------------------

private class BWord(val text: String, val cx: Float, val cy: Float, val group: Int)

private val BTajweedWords = listOf(
    BWord("بِسْمِ", 98f, 60f, -1), BWord("ٱللَّهِ", 42f, 60f, 1),
    BWord("ٱلرَّحْمَـٰنِ", 98f, 104f, 0), BWord("ٱلرَّحِيمِ", 42f, 104f, 3),
    BWord("ٱلْحَمْدُ", 98f, 148f, 2), BWord("لِلَّهِ", 42f, 148f, 1),
    BWord("رَبِّ", 98f, 192f, 2), BWord("ٱلْعَـٰلَمِينَ", 42f, 192f, 0),
)

internal fun Pen.featureTajweed() {
    // Red, green, blue (fixed, soft, readable on light and dark) and gold, one after another.
    val tints = listOf(c.danger, c.learned, Color(0xFF4F86C6), c.gold)
    val starts = listOf(0.10f, 0.22f, 0.34f, 0.46f)
    phone {
        rr(8f, 30f, 126f, 206f, 14f, c.surface)
        rrStroke(8f, 30f, 126f, 206f, 14f, c.hairline, 1f)
        bar(51f, 37f, 40f, 4f, c.inkTertiary, 0.6f)
        for (w in BTajweedWords) {
            // The plain word melts into the coloured one.
            val a = if (w.group < 0) 0f else DemoTimeline.easeOut(p(starts[w.group], starts[w.group] + 0.10f))
            arabicCentered(w.text, 17f, w.cx, w.cy, c.ink, 1f - a, maxWidth = 54f)
            if (w.group >= 0) {
                arabicCentered(w.text, 17f, w.cx, w.cy, tints[w.group], a, maxWidth = 54f)
                dot(w.cx, w.cy + 15f, 2.4f, tints[w.group], a)
            }
        }
        // The legend pill pops under the tapped word.
        val pop = DemoTimeline.easeOutBack(p(0.65f, 0.76f))
        val fade = 1f - p(0.90f, 0.95f)
        layer(minOf(1f, pop) * fade) {
            bScaled(maxOf(pop, 0f), 88f, 126f) {
                rr(48f, 118f, 80f, 16f, 8f, c.surface)
                rrStroke(48f, 118f, 80f, 16f, 8f, c.hairline, 1f)
                dot(59f, 126f, 4.5f, tints[0])
                bar(69f, 123.5f, 46f, 5f, c.ink, 0.5f)
            }
        }
    }
    val fx = Keys(0.54f to 196f, 0.62f to bGx(98f), 0.92f to bGx(98f)).at(t)
    val fy = Keys(0.54f to 170f, 0.62f to bGy(106f), 0.92f to bGy(106f)).at(t)
    finger(fx, fy, DemoTimeline.window(t, 0.54f, 0.92f, 0.05f), DemoTimeline.pulse(t, 0.62f, 0.72f))
}

// -- 2. Tafsir: tap an ayah, a sheet with the explanation rises -------------------------------------------------------

internal fun Pen.featureTafsir() {
    val tap = DemoTimeline.pulse(t, 0.19f, 0.29f)
    val rise = ease(0.30f, 0.46f, 0f, 1f, DemoTimeline::easeOut)
    val sheetTop = 270f + (112f - 270f) * rise
    val widths = listOf(110f, 104f, 110f, 92f, 64f)
    phone {
        bHeader()
        bScaled(1f - 0.03f * tap, 71f, 80f) {
            rr(10f, 34f, 122f, 92f, 16f, c.surface)
            rrStroke(10f, 34f, 122f, 92f, 16f, c.primary, 1.5f, tap)
            rrStroke(10f, 34f, 122f, 92f, 16f, c.hairline, 1f)
            arabicCentered("ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَـٰلَمِينَ", 17f, 71f, 62f, c.ink, 1f, maxWidth = 104f)
            bar(20f, 90f, 102f, 5f)
            bar(20f, 100f, 76f, 5f)
        }
        // The veil, then the sheet with its grabber and heading.
        rr(0f, 0f, ScreenW, 330f, 0f, Color.Black, 0.22f * rise)
        rr(0f, sheetTop, ScreenW, 300f, 18f, c.surface)
        rrStroke(0f, sheetTop, ScreenW, 300f, 18f, c.hairline, 1f)
        rr(61f, sheetTop + 7f, 20f, 3.5f, 1.75f, c.inkTertiary, 0.6f)
        bar(16f, sheetTop + 22f, 60f, 7f, c.ink, 0.8f)
        dot(124f, sheetTop + 25f, 7f, c.primaryContainer)
        for (i in 0 until 5) {
            val a = p(0.46f + 0.06f * i, 0.52f + 0.06f * i)
            layer(a) { shifted(0f, (1f - a) * 6f) { bar(16f, sheetTop + 44f + i * 14f, widths[i], 5f) } }
        }
    }
    val fx = Keys(0.08f to 190f, 0.18f to bGx(71f), 0.40f to bGx(71f)).at(t)
    val fy = Keys(0.08f to 200f, 0.18f to bGy(70f), 0.40f to bGy(70f)).at(t)
    finger(fx, fy, DemoTimeline.window(t, 0.08f, 0.40f, 0.04f), tap)
}

// -- 3. Report: the week in bars, a ring, then it is shared -----------------------------------------------------------

internal fun Pen.featureReport() {
    val heights = listOf(28f, 40f, 22f, 52f, 46f, 60f, 38f)
    val press = DemoTimeline.pulse(t, 0.60f, 0.68f)
    val lift = ease(0.64f, 0.76f, 0f, 1f)
    phone {
        bScaled(1f + 0.03f * lift, 71f, 128f) {
            rr(10f, 34f + 4f * lift, 126f, 200f, 16f, Color.Black, 0.06f * lift)
            rr(8f, 28f, 126f, 200f, 16f, c.surface)
            rrStroke(8f, 28f, 126f, 200f, 16f, c.hairline, 1f)
            bar(20f, 42f, 56f, 7f, c.ink, 0.8f)
            dot(118f, 46f, 8f, c.primaryContainer)
            dot(118f, 46f, 3f, c.primary)
            line(16f, 138f, 126f, 138f, c.hairline, 1f)
            for (i in 0 until 7) {
                val x = 18f + i * 16f
                val e = maxOf(DemoTimeline.easeOutBack(p(0.06f + 0.04f * i, 0.18f + 0.04f * i)), 0f)
                rr(x, 138f - heights[i] * e, 10f, heights[i] * e, 4f, c.primary, if (i == 5) 1f else 0.5f)
                bar(x + 2f, 144f, 6f, 3f)
            }
            ring(46f, 180f, 19f, 7f, ease(0.38f, 0.54f, 0f, 0.78f), c.learned)
            bar(38f, 178f, 16f, 4f, c.ink, 0.5f)
            bar(80f, 168f, 40f, 6f, c.ink, 0.7f)
            bar(80f, 180f, 30f, 4.5f)
            bar(80f, 189f, 36f, 4.5f)
            dot(114f, 208f, 11f + 1.5f * press, c.primaryContainer)
            iconShare(114f, 208f, 6f, c.primary)
        }
    }
    val fx = Keys(0.50f to 215f, 0.58f to bGx(114f), 0.84f to bGx(114f)).at(t)
    val fy = Keys(0.50f to 262f, 0.58f to bGy(208f), 0.84f to bGy(208f)).at(t)
    finger(fx, fy, DemoTimeline.window(t, 0.50f, 0.86f, 0.05f), press)
}

// -- 4. Wallpaper: a calligraphy card becomes the lock screen ---------------------------------------------------------

internal fun Pen.featureWallpaper() {
    val g = ease(0.22f, 0.48f, 0f, 1f)
    val pop = maxOf(0f, DemoTimeline.easeOutBack(p(0.04f, 0.18f)))
    val x = 36f * (1f - g)
    val y = 86f * (1f - g)
    val cw = 70f + (ScreenW - 70f) * g
    val ch = 96f + (330f - 96f) * g
    val radius = 14f * (1f - g)
    val lock = p(0.54f, 0.64f)
    phone {
        bHeader(48f)
        // What stays around the card melts away while it grows.
        layer((1f - g) * minOf(1f, pop)) {
            bar(48f, 196f, 46f, 5f, c.ink, 0.5f)
            bar(58f, 206f, 26f, 4f)
        }
        bScaled(if (g > 0f) 1f else pop, 71f, 134f) {
            val clip = Path().apply { addRoundRect(RoundRect(x, y, x + cw, y + ch, CornerRadius(radius))) }
            transformed({ clipPath(clip) }) {
                rr(x, y, cw, ch, 0f, c.primary)
                dot(x + cw * 0.85f, y + ch * 0.12f, cw * 0.55f, c.gold, 0.20f)
                dot(x + cw * 0.10f, y + ch * 0.95f, cw * 0.60f, c.primaryContainer, 0.18f)
                circleStroke(x + cw * 0.5f, y + ch * 0.5f, cw * 0.42f, c.onPrimary, 1.5f, 0.18f)
                arabicCentered("اقرأ", 30f + 16f * g, x + cw / 2f, 134f + 16f * g, c.onPrimary, 1f, maxWidth = cw - 16f)
            }
        }
        // The lock screen: a thick bar for the time, a small one for the date (no digits).
        layer(lock) {
            shifted(0f, (1f - lock) * -6f) {
                rr(31f, 46f, 80f, 22f, 11f, c.onPrimary, 0.92f)
                bar(46f, 76f, 50f, 6f, c.onPrimary, 0.7f)
            }
            rr(54f, 244f, 34f, 4f, 2f, c.onPrimary, 0.6f)
        }
    }
}

// -- 5. Meanings: a vertical feed of ayah cards -----------------------------------------------------------------------

internal fun Pen.featureMeanings() {
    val g = p(0.30f, 0.52f)
    val off = 112f * DemoTimeline.easeInOut(g)
    val ayahs = listOf("ٱلْحَمْدُ لِلَّهِ", "رَبِّ ٱلْعَـٰلَمِينَ", "ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ")
    phone {
        for (i in 0 until 3) {
            val y = 34f + i * 112f - off
            // The first card leaves, the second grows into its place.
            val a = if (i == 0) 1f - DemoTimeline.easeIn(g) else 1f
            val sc = if (i == 1) 0.95f + 0.05f * DemoTimeline.easeInOut(g) else 1f
            layer(a) {
                bScaled(sc, 71f, y + 50f) {
                    rr(10f, y, ScreenW - 20f, 100f, 16f, c.surface)
                    rrStroke(10f, y, ScreenW - 20f, 100f, 16f, c.hairline, 1f)
                    dot(122f, y + 15f, 8f, c.primaryContainer)
                    bar(118f, y + 13.5f, 8f, 3f, c.primary, 0.85f)
                    arabicCentered(ayahs[i], 18f, 71f, y + 40f, c.ink, 1f, maxWidth = 104f)
                    bar(20f, y + 66f, 102f, 5f)
                    bar(20f, y + 76f, 72f, 5f)
                }
            }
        }
        rr(0f, 0f, ScreenW, 28f, 0f, c.bg)
        bHeader()
    }
    val fy = 226f - 96f * DemoTimeline.easeInOut(p(0.30f, 0.52f))
    finger(bGx(71f), fy, DemoTimeline.window(t, 0.20f, 0.58f, 0.05f), DemoTimeline.window(t, 0.26f, 0.52f, 0.03f))
}

// -- 6. Quiz: which word is different? Tap the right answer -----------------------------------------------------------

internal fun Pen.featureQuiz() {
    val hint = DemoTimeline.easeInOut(p(0.06f, 0.20f))
    val done = DemoTimeline.easeInOut(p(0.50f, 0.60f))
    val press = DemoTimeline.pulse(t, 0.46f, 0.56f)
    val checkPop = maxOf(0f, DemoTimeline.easeOutBack(p(0.54f, 0.66f)))
    val lines = listOf(listOf("وَلَهُمْ", "عَذَابٌ", "عَظِيمٌ"), listOf("وَلَهُمْ", "عَذَابٌ", "أَلِيمٌ"))
    val slots = listOf(108f, 74f, 38f)
    phone {
        bHeader(48f)
        for ((n, words) in lines.withIndex()) {
            val y = 30f + n * 60f
            rr(10f, y, 122f, 52f, 14f, c.surface)
            rrStroke(10f, y, 122f, 52f, 14f, c.hairline, 1f)
            // The word that differs is marked softly in both lines.
            rr(slots[2] - 20f, y + 12f, 40f, 28f, 8f, c.gold, 0.28f * hint)
            for ((k, word) in words.withIndex()) arabicCentered(word, 15f, slots[k], y + 26f, c.ink, 1f, maxWidth = 34f)
        }
        // Two answers: the first is right; it turns learned with a check, the other dims.
        layer(1f - 0.6f * done) {
            rr(10f, 204f, 122f, 26f, 13f, c.surface)
            rrStroke(10f, 204f, 122f, 26f, 13f, c.hairline, 1f)
            dot(24f, 217f, 5f, c.primaryContainer)
            bar(36f, 214.5f, 44f, 5f, c.ink, 0.5f)
        }
        bScaled(1f - 0.03f * press, 71f, 181f) {
            rr(10f, 168f, 122f, 26f, 13f, c.surface)
            rr(10f, 168f, 122f, 26f, 13f, c.learned, done)
            rrStroke(10f, 168f, 122f, 26f, 13f, c.hairline, 1f, 1f - done)
            dot(24f, 181f, 5f, lerpColor(c.primaryContainer, c.onLearned, done))
            bar(36f, 178.5f, 50f, 5f, lerpColor(c.ink, c.onLearned, done), 0.5f + 0.4f * done)
            bScaled(checkPop, 116f, 181f) {
                dot(116f, 181f, 9f, c.onLearned)
                iconCheck(116f, 181f, 7f, c.learned, 2.2f)
            }
        }
    }
    val fx = Keys(0.32f to 190f, 0.44f to bGx(71f), 0.62f to bGx(71f)).at(t)
    val fy = Keys(0.32f to 262f, 0.44f to bGy(181f), 0.62f to bGy(181f)).at(t)
    finger(fx, fy, DemoTimeline.window(t, 0.32f, 0.64f, 0.05f), press)
}
