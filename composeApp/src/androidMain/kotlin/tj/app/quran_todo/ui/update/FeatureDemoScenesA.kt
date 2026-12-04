package tj.app.quran_todo.ui.update

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import tj.app.quran_todo.ui.update.Pen.Companion.ScreenW

// Feature demo scenes A (see FeatureDemos.kt): tarawih, memory mode, lesson, plan, follow, reciters.
// The twin is FeatureDemoScenesA.swift: the same numbers. Phone screen units: 142 x 258. No stars anywhere: a crescent only.

private fun aGx(x: Float) = Pen.PhoneX + Pen.Bezel + x

private fun aGy(y: Float) = Pen.PhoneTop + Pen.Bezel + y

/** Real Arabic lines (Al-Fatiha) that the scenes share. */
private val ALines = listOf(
    "بِسْمِ ٱللَّهِ ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ",
    "ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَـٰلَمِينَ",
    "ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ",
    "مَـٰلِكِ يَوْمِ ٱلدِّينِ",
    "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ",
    "ٱهْدِنَا ٱلصِّرَٰطَ ٱلْمُسْتَقِيمَ",
    "صِرَٰطَ ٱلَّذِينَ أَنْعَمْتَ عَلَيْهِمْ",
)

private fun Pen.aHeader(titleWidth: Float = 54f) {
    bar(14f, 16f, titleWidth, 8f, c.ink, 0.82f)
    dot(124f, 20f, 8f, c.primaryContainer)
    dot(124f, 20f, 3f, c.primary)
}

/** A thin crescent (outer circle minus a shifted inner one), opening to the upper right. */
private fun Pen.aCrescent(cx: Float, cy: Float, r: Float, color: Color, alpha: Float = 1f) {
    val outer = Path().apply { addOval(Rect(cx - r, cy - r, cx + r, cy + r)) }
    val ri = r * 0.92f
    val ox = cx + r * 0.30f
    val oy = cy - r * 0.10f
    val inner = Path().apply { addOval(Rect(ox - ri, oy - ri, ox + ri, oy + ri)) }
    path(Path.combine(PathOperation.Difference, outer, inner), color, alpha)
}

/** A small microphone: a capsule, a cup under it and a foot. */
private fun Pen.aMic(cx: Float, cy: Float, color: Color) {
    rr(cx - 2.6f, cy - 6.5f, 5.2f, 9.5f, 2.6f, color)
    val cup = Path().apply {
        moveTo(cx - 5f, cy - 1f)
        cubicTo(cx - 5f, cy + 6f, cx + 5f, cy + 6f, cx + 5f, cy - 1f)
    }
    pathStroke(cup, color, 1.5f)
    line(cx, cy + 4.5f, cx, cy + 7f, color, 1.5f)
    line(cx - 3f, cy + 7f, cx + 3f, cy + 7f, color, 1.5f)
}

/** [n] voice bars from [x0], [step] apart, centred on [cy]; [amp] 0..1 is how loud (the phase runs an even number of turns per loop). */
private fun Pen.aWave(x0: Float, step: Float, n: Int, cy: Float, amp: Float, color: Color, alpha: Float = 0.85f) {
    for (k in 0 until n) {
        val h = 3f + amp * 12f * (0.5f + 0.5f * sin((2 * PI).toFloat() * t * 9f + k * 1.1f))
        bar(x0 + k * step - 1.5f, cy - h / 2f, 3f, h, color, alpha)
    }
}

// -- 1. Tarawih: night, a crescent, rakat dots in pairs, ayah lines lit one by one ---------------------------------------

internal fun Pen.featureTarawih() {
    val ivory = lerpColor(Color.White, c.gold, 0.18f)
    // A night screen even in the light theme: black tinted by the brand colour.
    phone(screenColor = lerpColor(Color.Black, c.primary, 0.22f)) {
        dot(71f, 38f, 34f, c.gold, 0.06f)
        dot(71f, 38f, 22f, c.gold, 0.07f)
        aCrescent(71f, 36f, 13f, c.gold)
        // Four pairs of rakat: each dot pops gold, the second a moment after the first.
        for (i in 0..3) {
            val cx = 71f + (i - 1.5f) * 30f
            for (k in 0..1) {
                val x = cx + if (k == 0) -6f else 6f
                val s = 0.12f + 0.14f * i + 0.04f * k
                dot(x, 72f, 3.6f, ivory, 0.22f)
                dot(x, 72f, 3.6f * DemoTimeline.easeOutBack(p(s, s + 0.05f)), c.gold)
            }
        }
        // The soft highlight walks down the lines.
        for (i in 0..4) {
            val y = 108f + i * 30f
            val a = 0.12f + 0.13f * i
            val lit = DemoTimeline.window(t, a, a + 0.16f, 0.04f)
            rr(10f, y - 13f, 122f, 26f, 10f, ivory, 0.05f)
            rr(10f, y - 13f, 122f, 26f, 10f, c.gold, 0.2f * lit)
            dot(20f, y, 2.5f, c.gold, lit)
            arabicRight(ALines[i], 14f, 124f, y, ivory, 0.5f + 0.5f * lit, maxWidth = 96f)
        }
    }
}

// -- 2. Memory mode: hidden lines open one by one as the voice reads them ------------------------------------------------

internal fun Pen.featureMemoryMode() {
    val widths = listOf(90f, 100f, 76f, 96f, 84f, 70f)
    val press = DemoTimeline.pulse(t, 0.08f, 0.16f)
    val loud = DemoTimeline.window(t, 0.16f, 0.88f, 0.05f)
    phone {
        aHeader()
        rr(10f, 34f, 122f, 158f, 14f, c.surface)
        rrStroke(10f, 34f, 122f, 158f, 14f, c.hairline, 1f)
        for (i in 0..5) {
            val y = 52f + i * 23f
            val w = widths[i]
            val r = 0.22f + 0.085f * i
            val q = DemoTimeline.easeInOut(p(r, r + 0.06f))
            // Hidden: two soft bars, one wider and fainter, so the line looks blurred.
            layer(1f - q) {
                rr(128f - w - 3f, y - 7.5f, w + 6f, 15f, 7.5f, c.surfaceStrong, 0.28f)
                rr(128f - w, y - 5f, w, 10f, 5f, c.surfaceStrong, 0.55f)
            }
            layer(q) { arabicRight(ALines[i], 13f, 128f, y, c.ink, 1f, maxWidth = w) }
        }
        // One word of line 3 goes red for a moment and settles.
        val e = DemoTimeline.pulse(t, 0.44f, 0.60f)
        if (e > 0f) {
            val tw = min(texts.arabic(ALines[2], 13f).size.width.toFloat(), widths[2])
            val y = 52f + 2 * 23f
            rr(128f - tw - 2f, y - 8f, tw * 0.45f + 2f, 16f, 6f, c.danger, 0.28f * e)
            bar(128f - tw, y + 8f, tw * 0.4f, 2f, c.danger, 0.8f * e)
        }
        // The voice: a round button with a wave on each side.
        val fr = ((t - 0.14f).coerceAtLeast(0f) * 3.2f) % 1f
        if (loud > 0f) circleStroke(71f, 224f, 13f + 7f * fr, c.primary, 1.5f, (1f - fr) * 0.5f * loud)
        dot(71f, 224f, 13f * (1f - 0.1f * press), c.primary)
        aMic(71f, 224f, c.onPrimary)
        val amp = 0.12f + 0.88f * loud
        aWave(41f, -7f, 5, 224f, amp, c.primary)
        aWave(101f, 7f, 5, 224f, amp, c.primary)
    }
    val fx = DemoTimeline.Keys(0.02f to 178f, 0.09f to aGx(71f), 0.22f to aGx(71f)).at(t)
    val fy = DemoTimeline.Keys(0.02f to 290f, 0.09f to aGy(224f), 0.16f to aGy(224f), 0.22f to 290f).at(t)
    finger(fx, fy, DemoTimeline.window(t, 0.02f, 0.22f, 0.04f), press)
}

// -- 3. Lesson: new, recent, review fill one after another and get their checks ------------------------------------------

internal fun Pen.featureLesson() {
    val tones = listOf(c.primaryContainer to c.primary, c.goldContainer to c.gold, c.learnedContainer to c.learned)
    val press = DemoTimeline.pulse(t, 0.08f, 0.15f)
    phone {
        aHeader(64f)
        for (j in 0..2) {
            val y = 38f + j * 56f
            val s = 0.16f + 0.20f * j
            val e = s + 0.16f
            val f = DemoTimeline.easeInOut(p(s, e))
            rr(10f, y, ScreenW - 20f, 50f, 13f, c.surface)
            rrStroke(10f, y, ScreenW - 20f, 50f, 13f, c.hairline, 1f)
            dot(26f, y + 16f, 9f, tones[j].first)
            dot(26f, y + 16f, 3.5f, tones[j].second)
            bar(43f, y + 10f, 50f - j * 6f, 5f, c.ink, 0.6f)
            bar(43f, y + 20f, 32f, 3.5f)
            rr(18f, y + 34f, 106f, 7f, 3.5f, c.surfaceStrong)
            rr(18f, y + 34f, 106f * f, 7f, 3.5f, tones[j].second)
            val pop = p(e, e + 0.06f)
            if (pop > 0f) {
                val k = DemoTimeline.easeOutBack(pop)
                transformed({ scale(k, k, pivot = Offset(116f, y + 16f)) }) {
                    dot(116f, y + 16f, 8.5f, c.learned)
                    iconCheck(116f, y + 16f, 6.5f, c.onLearned, 2.2f)
                }
            }
        }
        // The start button: pressed at the start, it dims once the lesson runs.
        layer(1f - 0.45f * p(0.16f, 0.24f)) {
            val k = 1f - 0.05f * press
            transformed({ scale(k, k, pivot = Offset(71f, 229f)) }) {
                rr(16f, 214f, 110f, 30f, 15f, c.primary)
                iconPlay(46f, 229f, 8f, c.onPrimary)
                bar(60f, 226f, 44f, 6f, c.onPrimary, 0.85f)
            }
        }
    }
    val fx = DemoTimeline.Keys(0.02f to 178f, 0.09f to aGx(71f), 0.22f to aGx(71f)).at(t)
    val fy = DemoTimeline.Keys(0.02f to 290f, 0.09f to aGy(229f), 0.16f to aGy(229f), 0.22f to 290f).at(t)
    finger(fx, fy, DemoTimeline.window(t, 0.02f, 0.22f, 0.04f), press)
}

// -- 4. Plan: an open arc of days, a finish flag that the slider moves along it -------------------------------------------

internal fun Pen.featurePlan() {
    val cx = 71f
    val cy = 108f
    // The finish marker, as a tick index: more days to the right, fewer to the left, then it holds.
    val m = DemoTimeline.Keys(0f to 7f, 0.26f to 7f, 0.42f to 11f, 0.50f to 11f, 0.68f to 5f, 1f to 5f).at(t)
    val knob = 22f + 98f * (m - 3f) / 8f
    val filled = ease(0.04f, 0.30f, -0.5f, 6.5f)
    fun angle(i: Float) = (120f + i * 300f / 11f) * PI.toFloat() / 180f
    phone {
        aHeader()
        for (i in 0..11) {
            val a = angle(i.toFloat())
            val inside = i <= m + 0.5f
            val color = when {
                !inside -> c.hairline
                i <= filled -> c.primary
                else -> c.surfaceStrong
            }
            val grow = if (inside && i <= filled) 1f else 0.82f
            val r1 = 47f
            val r2 = 47f + 10f * grow
            line(cx + cos(a) * r1, cy + sin(a) * r1, cx + cos(a) * r2, cy + sin(a) * r2, color, 4f, if (inside) 1f else 0.6f)
        }
        // The finish: a flag on the arc at the marker (between two ticks while it slides).
        val am = angle(m)
        val fx0 = cx + cos(am) * 62f
        val fy0 = cy + sin(am) * 62f
        dot(cx + cos(am) * 52f, cy + sin(am) * 52f, 6.5f, c.gold)
        line(fx0, fy0, fx0, fy0 - 14f, c.ink, 1.6f, 0.85f)
        val flag = Path().apply {
            moveTo(fx0, fy0 - 14f)
            lineTo(fx0 + 9f, fy0 - 10.5f)
            lineTo(fx0, fy0 - 7f)
            close()
        }
        path(flag, c.gold)
        // Inside the arc: a calendar and two quiet bars.
        iconCalendar(cx, cy - 6f, 10f, c.inkTertiary)
        bar(cx - 16f, cy + 14f, 32f, 5f, c.ink, 0.55f)
        bar(cx - 11f, cy + 24f, 22f, 4f)
        bar(30f, 176f, 82f, 5f)
        bar(44f, 188f, 54f, 4f)
        // The slider.
        rr(22f, 210f, 98f, 6f, 3f, c.surfaceStrong)
        rr(22f, 210f, knob - 22f, 6f, 3f, c.primary)
        dot(knob, 213f, 9f, c.surface)
        circleStroke(knob, 213f, 9f, c.primary, 2f)
        dot(knob, 213f, 4f, c.primary)
    }
    val fx = aGx(knob)
    val fy = DemoTimeline.Keys(0.20f to 290f, 0.27f to aGy(213f), 0.64f to aGy(213f), 0.72f to 290f).at(t)
    finger(fx, fy, DemoTimeline.window(t, 0.20f, 0.72f, 0.05f), DemoTimeline.window(t, 0.26f, 0.68f, 0.02f))
}

// -- 5. Follow: the lit line moves down the page with the reading ------------------------------------------------------------

internal fun Pen.featureFollow() {
    val frames = (0..4).flatMap { listOf((0.10f + 0.15f * it) to it.toFloat(), (0.20f + 0.15f * it) to it.toFloat()) }
    val hl = DemoTimeline.Keys(*frames.toTypedArray()).at(t)
    val scroll = -(hl - 2.4f).coerceAtLeast(0f) * 34f
    val loud = DemoTimeline.window(t, 0.06f, 0.90f, 0.05f)
    phone {
        shifted(0f, scroll) {
            for (i in 0..6) {
                val y = 50f + i * 32f
                val l = (1f - abs(hl - i) * 1.6f).coerceIn(0f, 1f)
                // A line that scrolls up under the header fades out: nothing may show above the screen.
                val v = ((y + scroll - 40f) / 16f).coerceIn(0f, 1f)
                if (v <= 0f) continue
                rr(8f, y - 14f, 126f, 28f, 10f, c.primary, 0.12f * l * v)
                rr(130f, y - 9f, 2.5f, 18f, 1.25f, c.primary, l * v)
                arabicRight(ALines[i], 15f, 126f, y, c.ink, (0.5f + 0.5f * l) * v, maxWidth = 112f)
            }
        }
        rr(0f, 0f, ScreenW, 30f, 0f, c.bg)
        aHeader()
        // The reading strip: a round mic and the wave of the voice.
        rr(0f, 212f, ScreenW, 80f, 0f, c.surface)
        line(0f, 212f, ScreenW, 212f, c.hairline, 1f)
        dot(24f, 235f, 11f, c.primary)
        aMic(24f, 235f, c.onPrimary)
        aWave(48f, 8f, 11, 235f, 0.12f + 0.88f * loud, c.primary)
    }
}

// -- 6. Reciters: the finger picks the second one, play, the word highlight walks ----------------------------------------------

internal fun Pen.featureReciters() {
    val words = listOf("بِسْمِ", "ٱللَّهِ", "ٱلرَّحْمَـٰنِ", "ٱلرَّحِيمِ")
    val tones = listOf(c.primaryContainer to c.primary, c.goldContainer to c.gold, c.learnedContainer to c.learned, c.surfaceMuted to c.inkTertiary)
    val sel = DemoTimeline.easeInOut(p(0.26f, 0.34f))
    val rise = DemoTimeline.easeOut(p(0.38f, 0.46f))
    val pause = p(0.50f, 0.54f)
    val loud = DemoTimeline.window(t, 0.52f, 0.90f, 0.04f)
    phone {
        aHeader()
        // The line that is read, word by word.
        rr(10f, 34f, 122f, 40f, 13f, c.surface)
        rrStroke(10f, 34f, 122f, 40f, 13f, c.hairline, 1f)
        for (k in 0..3) {
            val cxw = 114f - k * 29f
            val s = 0.52f + k * 0.09f
            val lit = DemoTimeline.window(t, s, s + 0.11f, 0.02f)
            rr(cxw - 14f, 44f, 28f, 20f, 8f, c.primaryContainer, lit)
            arabicCentered(words[k], 13f, cxw, 54f, c.ink, 0.6f + 0.4f * lit, maxWidth = 25f)
        }
        // The list of reciters.
        for (i in 0..3) {
            val y = 84f + i * 34f
            val on = if (i == 1) sel else 0f
            rr(10f, y, ScreenW - 20f, 30f, 11f, c.surface)
            rr(10f, y, ScreenW - 20f, 30f, 11f, c.primaryContainer, 0.6f * on)
            rrStroke(10f, y, ScreenW - 20f, 30f, 11f, if (on > 0f) c.primary else c.hairline, if (on > 0f) 1.5f else 1f, if (on > 0f) on else 1f)
            dot(27f, y + 15f, 10f, tones[i].first)
            dot(27f, y + 15f, 4f, tones[i].second)
            bar(45f, y + 9f, 44f - (i % 2) * 8f, 5f, c.ink, 0.62f)
            bar(45f, y + 18f, 28f, 3.5f)
            if (i == 1) {
                val pop = p(0.30f, 0.38f)
                if (pop > 0f) {
                    val k = DemoTimeline.easeOutBack(pop)
                    transformed({ scale(k, k, pivot = Offset(116f, y + 15f)) }) {
                        dot(116f, y + 15f, 8f, c.primary)
                        iconCheck(116f, y + 15f, 6f, c.onPrimary, 2.2f)
                    }
                }
            }
        }
        // The mini player rises from the bottom: play turns into pause, the sound moves.
        layer(rise) {
            shifted(0f, (1f - rise) * 30f) {
                rr(8f, 222f, 126f, 32f, 14f, c.surface)
                rrStroke(8f, 222f, 126f, 32f, 14f, c.hairline, 1f)
                dot(26f, 238f, 11f, c.primary)
                layer(1f - pause) { iconPlay(26f, 238f, 9f, c.onPrimary) }
                layer(pause) { iconPause(26f, 238f, 9f, c.onPrimary) }
                aWave(52f, 8.5f, 9, 238f, 0.1f + 0.9f * loud, c.primary)
            }
        }
    }
    val fx = DemoTimeline.Keys(0.14f to 178f, 0.24f to aGx(100f), 0.34f to aGx(100f), 0.44f to aGx(26f), 0.60f to aGx(26f)).at(t)
    val fy = DemoTimeline.Keys(0.14f to 290f, 0.24f to aGy(135f), 0.34f to aGy(135f), 0.44f to aGy(238f), 0.60f to aGy(238f), 0.66f to 290f).at(t)
    finger(fx, fy, DemoTimeline.window(t, 0.14f, 0.66f, 0.04f), max(DemoTimeline.pulse(t, 0.22f, 0.30f), DemoTimeline.pulse(t, 0.46f, 0.54f)))
}
