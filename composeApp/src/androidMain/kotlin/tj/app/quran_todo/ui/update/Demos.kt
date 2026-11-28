package tj.app.quran_todo.ui.update

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.sin
import tj.app.quran_todo.ui.update.DemoTimeline.Keys
import tj.app.quran_todo.ui.update.Pen.Companion.ScreenH
import tj.app.quran_todo.ui.update.Pen.Companion.ScreenW

// -- The demos (W2) ------------------------------------------------------------------------------------------------------
//
// Every demo is a scene of [Pen]: its moving parts are windows of the loop (`ease(start, end, from, to)`), the finger is a soft circle on
// its own track. No text inside the pictures except real Arabic, so every language shares them. Phone screen units: 142 x 258.

/** The scene of a demo for Android. */
internal fun sceneOf(demo: UpdateDemo): (Pen.() -> Unit)? = when (demo) {
    UpdateDemo.TABS -> Pen::sceneTabs
    UpdateDemo.SCROLL -> Pen::sceneScroll
    UpdateDemo.OFFLINE -> Pen::sceneOffline
    UpdateDemo.TODAY -> Pen::sceneToday
    UpdateDemo.LISTEN -> Pen::sceneListen
    UpdateDemo.BOOKMARK -> Pen::sceneBookmark
    UpdateDemo.SHARE -> Pen::sceneShare
    UpdateDemo.UNDO -> Pen::sceneUndo
    UpdateDemo.LIVE -> null
}

private fun gx(x: Float) = Pen.PhoneX + Pen.Bezel + x

private fun gy(y: Float) = Pen.PhoneTop + Pen.Bezel + y

// -- Screens shared by the demos -------------------------------------------------------------------------------------

private fun Pen.header(titleWidth: Float = 54f) {
    bar(14f, 16f, titleWidth, 8f, c.ink, 0.82f)
    dot(124f, 20f, 8f, c.primaryContainer)
    dot(124f, 20f, 3f, c.primary)
}

private fun Pen.quranScreen() {
    header()
    for (i in 0..4) surahRow(36f + i * 35f, SurahNames[i])
}

private fun Pen.todayScreen(
    rings: List<Float> = listOf(0.7f, 0.5f, 1f),
    rise: List<Float> = listOf(1f, 1f, 1f),
    pop: Float = 1f,
) {
    header(64f)
    rr(10f, 36f, ScreenW - 20f, 66f, 16f, c.surface)
    rrStroke(10f, 36f, ScreenW - 20f, 66f, 16f, c.hairline, 1f)
    val tints = listOf(c.primary, c.gold, c.learned)
    for (i in 0..2) {
        val cx = 31f + i * 40f
        val done = rings[i] >= 0.999f
        ring(cx, 62f, 15f, 5.5f, rings[i], tints[i])
        if (done && pop > 0f) {
            val s = DemoTimeline.easeOutBack(pop.coerceIn(0f, 1f))
            transformed({ scale(s, s, pivot = Offset(cx, 62f)) }) {
                dot(cx, 62f, 9f, c.learned)
                iconCheck(cx, 62f, 7f, c.onLearned, 2.2f)
            }
        }
        bar(cx - 9f, 87f, 18f, 3.5f, c.surfaceStrong)
    }
    val tones = listOf(c.primaryContainer to c.primary, c.goldContainer to c.gold, c.learnedContainer to c.learned)
    for (j in 0..2) {
        val r = rise[j]
        val y = 112f + j * 34f
        layer(r) {
            shifted(0f, (1f - r) * 22f) {
                rr(10f, y, ScreenW - 20f, 28f, 11f, c.surface)
                rrStroke(10f, y, ScreenW - 20f, 28f, 11f, c.hairline, 1f)
                dot(26f, y + 14f, 9f, tones[j].first)
                dot(26f, y + 14f, 3.5f, tones[j].second)
                bar(43f, y + 7f, 48f - j * 6f, 5f, c.ink, 0.6f)
                bar(43f, y + 17f, 30f, 3.5f, c.surfaceStrong)
                line(120f, y + 10f, 124f, y + 14f, c.inkTertiary, 1.8f)
                line(124f, y + 14f, 120f, y + 18f, c.inkTertiary, 1.8f)
            }
        }
    }
}

private fun Pen.settingsScreen() {
    header(48f)
    val on = listOf(true, true, false, true, false)
    for (i in 0..4) {
        val y = 36f + i * 34f
        rr(10f, y, ScreenW - 20f, 28f, 11f, c.surface)
        rrStroke(10f, y, ScreenW - 20f, 28f, 11f, c.hairline, 1f)
        dot(25f, y + 14f, 8f, c.surfaceMuted)
        dot(25f, y + 14f, 3f, c.inkTertiary)
        bar(41f, y + 12f, 44f - (i % 3) * 7f, 5f, c.ink, 0.6f)
        rr(98f, y + 7f, 28f, 14f, 7f, if (on[i]) c.primary else c.surfaceStrong)
        dot(if (on[i]) 119f else 105f, y + 14f, 5.2f, if (on[i]) c.onPrimary else c.surface)
    }
}

// -- 1. Three tabs, the Quran first ----------------------------------------------------------------------------------

internal fun Pen.sceneTabs() {
    val sel = Keys(0f to 0f, 0.26f to 0f, 0.35f to 1f, 0.50f to 1f, 0.59f to 2f, 0.72f to 2f, 0.81f to 0f).at(t)
    val pulses = listOf(DemoTimeline.pulse(t, 0.70f, 0.80f), DemoTimeline.pulse(t, 0.24f, 0.33f), DemoTimeline.pulse(t, 0.47f, 0.56f))
    phone {
        for (i in 0..2) {
            val w = (1f - abs(sel - i)).coerceIn(0f, 1f)
            layer(w) {
                shifted((i - sel) * 18f, 0f) {
                    when (i) {
                        0 -> quranScreen()
                        1 -> todayScreen()
                        else -> settingsScreen()
                    }
                }
            }
        }
        tabBar(sel, pulses[0], pulses[1], pulses[2])
    }
    val fx = Keys(0.10f to 178f, 0.20f to 150f, 0.34f to 150f, 0.46f to 197.3f, 0.60f to 197.3f, 0.69f to 102.7f, 0.84f to 102.7f).at(t)
    val fy = Keys(0.10f to 284f, 0.20f to 256f, 0.84f to 256f, 0.90f to 284f).at(t)
    finger(fx, fy, DemoTimeline.window(t, 0.10f, 0.88f, 0.06f), max(pulses[0], max(pulses[1], pulses[2])))
}

// -- 2. "Scroll": an ayah and its translation moving up -----------------------------------------------------------

private val ScrollAyahs = listOf(
    "بِسْمِ ٱللَّهِ" to "ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ",
    "ٱلْحَمْدُ لِلَّهِ" to "رَبِّ ٱلْعَـٰلَمِينَ",
    "ٱلرَّحْمَـٰنِ" to "ٱلرَّحِيمِ",
    "مَـٰلِكِ يَوْمِ" to "ٱلدِّينِ",
)

internal fun Pen.sceneScroll() {
    val first = ease(0.12f, 0.34f, 0f, -118f)
    val second = ease(0.50f, 0.72f, 0f, -118f)
    val offset = first + second
    phone {
        shifted(0f, offset) {
            ScrollAyahs.forEachIndexed { i, (a, b) ->
                val y = 34f + i * 118f
                rr(10f, y, ScreenW - 20f, 104f, 16f, c.surface)
                rrStroke(10f, y, ScreenW - 20f, 104f, 16f, c.hairline, 1f)
                dot(122f, y + 15f, 8f, c.primaryContainer)
                bar(118f, y + 13.5f, 8f, 3f, c.primary, 0.85f)
                for (k in 0..2) dot(22f + k * 6f, y + 15f, 1.6f, c.inkTertiary)
                arabicCentered(a, 18f, 71f, y + 40f, c.ink, 1f, 104f)
                arabicCentered(b, 18f, 71f, y + 64f, c.ink, 1f, 104f)
                bar(20f, y + 84f, 102f, 5f, c.surfaceStrong)
                bar(20f, y + 94f - 0.5f, 72f, 5f, c.surfaceStrong)
            }
        }
        // The fixed top bar and the scroll thumb.
        rr(0f, 0f, ScreenW, 28f, 0f, c.bg)
        bar(14f, 12f, 54f, 8f, c.ink, 0.82f)
        dot(124f, 16f, 7f, c.primaryContainer)
        val thumb = 40f + (-offset / 236f) * 120f
        rr(ScreenW - 4f, thumb, 2.5f, 40f, 1.25f, c.inkTertiary, 0.7f)
    }
    val d1 = DemoTimeline.progress(t, 0.12f, 0.34f)
    val d2 = DemoTimeline.progress(t, 0.50f, 0.72f)
    val fy = if (t < 0.4f) 232f - 118f * DemoTimeline.easeInOut(d1) else 232f - 118f * DemoTimeline.easeInOut(d2)
    val alpha = max(DemoTimeline.window(t, 0.07f, 0.38f, 0.05f), DemoTimeline.window(t, 0.45f, 0.76f, 0.05f))
    finger(166f, fy, alpha, max(DemoTimeline.pulse(t, 0.08f, 0.14f), DemoTimeline.pulse(t, 0.46f, 0.52f)))
}

// -- 3. A translation in your language, no internet --------------------------------------------------------------------

private fun Pen.pagePath(): Path = Path().apply {
    moveTo(150f, 114f)
    cubicTo(128f, 100f, 92f, 98f, 64f, 110f)
    lineTo(64f, 196f)
    cubicTo(92f, 184f, 128f, 186f, 150f, 200f)
    close()
}

private fun Pen.translationBars(x: Float, y: Float, w: Float, alpha: Float = 1f) {
    val widths = listOf(1f, 0.92f, 1f, 0.78f, 0.9f, 0.55f)
    widths.forEachIndexed { i, f -> bar(x, y + i * 11f, w * f, 4.5f, c.surfaceStrong, alpha) }
}

internal fun Pen.sceneOffline() {
    // The ground shadow and the cover.
    drawOval(Color.Black.copy(alpha = 0.07f), Offset(62f, 214f), Size(176f, 14f))
    val cover = Path().apply {
        moveTo(52f, 112f)
        cubicTo(88f, 98f, 126f, 100f, 150f, 116f)
        cubicTo(174f, 100f, 212f, 98f, 248f, 112f)
        lineTo(248f, 208f)
        cubicTo(214f, 196f, 176f, 198f, 150f, 214f)
        cubicTo(124f, 198f, 86f, 196f, 52f, 208f)
        close()
    }
    path(cover, c.primary)
    val page = pagePath()
    // Left page: the Arabic; right page: the translation in your language.
    path(page, c.surface)
    pathStroke(page, c.ink, 1.6f, 0.55f)
    arabicCentered("ٱلْحَمْدُ لِلَّهِ", 15f, 106f, 140f, c.ink, 1f, 70f)
    arabicCentered("رَبِّ ٱلْعَـٰلَمِينَ", 15f, 106f, 162f, c.ink, 1f, 70f)
    bar(84f, 176f, 44f, 4f, c.gold, 0.9f)
    transformed({ scale(-1f, 1f, pivot = Offset(150f, 0f)) }) {
        path(page, c.surface)
        pathStroke(page, c.ink, 1.6f, 0.55f)
    }
    translationBars(172f, 138f, 62f)
    // The flipping pages: each turns over the spine from the right to the left.
    for ((start, end) in listOf(0.14f to 0.34f, 0.48f to 0.68f)) {
        val pf = DemoTimeline.progress(t, start, end)
        if (pf <= 0f) continue
        val sx = kotlin.math.cos(DemoTimeline.easeInOut(pf) * PI.toFloat())
        val shade = (1f - abs(sx)) * 0.5f
        // The left page turned over the spine: scale -sx is the right page at sx = 1 and the left page at sx = -1.
        transformed({ scale(-sx, 1f, pivot = Offset(150f, 0f)) }) {
            path(page, lerpColor(c.surface, c.surfaceStrong, shade))
            pathStroke(page, c.ink, 1.6f, 0.55f)
            if (sx >= 0f) {
                translationBars(66f, 138f, 62f)
            } else {
                // Landed on the left: the other side of the leaf is a new Arabic page.
                arabicCentered(if (start < 0.3f) "ٱلرَّحْمَـٰنِ" else "مَـٰلِكِ يَوْمِ", 15f, 106f, 140f, c.ink, 1f, 70f)
                arabicCentered(if (start < 0.3f) "ٱلرَّحِيمِ" else "ٱلدِّينِ", 15f, 106f, 162f, c.ink, 1f, 70f)
                bar(84f, 176f, 44f, 4f, c.gold, 0.9f)
            }
        }
    }
    // The "language" mark on the right page.
    circleStroke(205f, 126f, 8f, c.primary, 1.8f)
    line(197f, 126f, 213f, 126f, c.primary, 1.4f)
    drawOval(c.primary.copy(alpha = 1f), Offset(201f, 118f), Size(8f, 16f), style = Stroke(1.4f))
    // The cloud with a soft slash: no internet needed.
    val cloudIn = DemoTimeline.easeOut(p(0.10f, 0.22f))
    val bob = sin(t * 2f * PI.toFloat() * 2f) * 1.6f
    layer(cloudIn) {
        transformed({ scale(0.7f + 0.3f * cloudIn, 0.7f + 0.3f * cloudIn, pivot = Offset(232f, 68f)) }) {
            val cloud = cloudPath(232f, 66f + bob, 34f)
            path(cloud, c.surface)
            pathStroke(cloud, c.inkSecondary, 3f)
        }
    }
    val slash = DemoTimeline.easeInOut(p(0.26f, 0.42f))
    if (slash > 0f) {
        val x2 = 204f + 54f * slash
        val y2 = 94f - 52f * slash
        line(204f, 94f, x2, y2, c.surface, 9f)
        line(204f, 94f, x2, y2, c.inkSecondary, 3.4f)
    }
    // The check: it works.
    val pop = DemoTimeline.easeOutBack(p(0.52f, 0.66f))
    if (pop > 0f) {
        transformed({ scale(pop, pop, pivot = Offset(214f, 192f)) }) {
            dot(214f, 192f, 15f, c.surface)
            dot(214f, 192f, 12.5f, c.primary)
            iconCheck(214f, 192f, 9f, c.onPrimary, 2.6f)
        }
        val glow = p(0.58f, 0.80f)
        circleStroke(214f, 192f, 14f + 14f * glow, c.primary, 2f, (1f - glow) * 0.5f)
    }
}

// -- 4. Today: your day at a glance ---------------------------------------------------------------------------------

internal fun Pen.sceneToday() {
    val targets = listOf(0.75f, 0.55f, 1f)
    val rings = targets.mapIndexed { i, goal -> goal * DemoTimeline.easeOut(p(0.10f + i * 0.06f, 0.40f + i * 0.06f)) }
    val rise = List(3) { j -> DemoTimeline.easeOut(p(0.44f + j * 0.06f, 0.62f + j * 0.06f)) }
    phone {
        todayScreen(rings, rise, p(0.52f, 0.66f))
        tabBar(1f)
    }
}

// -- 5. Listen: play, the highlight walks from word to word ---------------------------------------------------------

private val ListenWords = listOf("بِسْمِ", "ٱللَّهِ", "ٱلرَّحْمَـٰنِ", "ٱلرَّحِيمِ")

internal fun Pen.sceneListen() {
    val size = 22f
    val gap = 9f
    // Two lines of two words, read from the right.
    val widths = ListenWords.map { texts.arabic(it, size).size.width.toFloat() }
    val lineY = listOf(66f, 106f)
    val rects = ListenWords.indices.map { i ->
        val line = i / 2
        val first = line * 2
        val total = widths[first] + widths[first + 1] + gap
        val right = ScreenW / 2f + total / 2f
        val x = if (i == first) right - widths[i] else right - widths[first] - gap - widths[i]
        floatArrayOf(x, lineY[line], widths[i])
    }
    val playing = DemoTimeline.window(t, 0.26f, 0.88f, 0.02f)
    val morph = DemoTimeline.easeInOut(p(0.26f, 0.32f)) * (1f - DemoTimeline.easeInOut(p(0.88f, 0.94f)))
    val pressP = DemoTimeline.pulse(t, 0.19f, 0.27f)
    phone {
        rr(10f, 30f, ScreenW - 20f, 144f, 18f, c.surface)
        rrStroke(10f, 30f, ScreenW - 20f, 144f, 18f, c.hairline, 1f)
        // The highlight.
        val u = ((t - 0.30f) / 0.12f).coerceIn(0f, 3.999f)
        val i = floor(u).toInt()
        val blend = DemoTimeline.easeInOut(((u - i) / 0.3f).coerceIn(0f, 1f))
        val from = rects[max(i - 1, 0)]
        val to = rects[i]
        val hx = from[0] + (to[0] - from[0]) * blend
        val hy = from[1] + (to[1] - from[1]) * blend
        val hw = from[2] + (to[2] - from[2]) * blend
        val hl = DemoTimeline.window(t, 0.29f, 0.90f, 0.03f)
        if (hl > 0f) rr(hx - 6f, hy - 17f, hw + 12f, 34f, 12f, c.primaryContainer, hl)
        ListenWords.forEachIndexed { k, word ->
            val active = hl > 0.5f && k == i
            val layout = texts.arabic(word, size)
            rawText(layout, rects[k][0], rects[k][1] - layout.size.height / 2f, if (active) c.onPrimaryContainer else c.ink)
        }
        bar(26f, 140f, 90f, 5f, c.surfaceStrong)
        bar(26f, 151f, 62f, 5f, c.surfaceStrong)
        // The player.
        rr(8f, 190f, ScreenW - 16f, 52f, 18f, c.surface)
        rrStroke(8f, 190f, ScreenW - 16f, 52f, 18f, c.hairline, 1f)
        val bx = 34f
        val by = 216f
        // Sound waves around the button while it plays.
        if (playing > 0f) {
            for (w in 0..1) {
                val phase = ((t - 0.26f) * 3.2f + w * 0.5f) % 1f
                circleStroke(bx, by, 17f + 17f * phase, c.primary, 2f, (1f - phase) * 0.38f * playing)
            }
        }
        val squeeze = 1f - 0.12f * pressP
        transformed({ scale(squeeze, squeeze, pivot = Offset(bx, by)) }) {
            dot(bx, by, 17f, c.primary)
            layer(1f - morph) { iconPlay(bx, by, 9f, c.onPrimary) }
            layer(morph) { iconPause(bx, by, 9f, c.onPrimary) }
        }
        rr(60f, 211f, 64f, 4f, 2f, c.surfaceStrong)
        rr(60f, 211f, 64f * p(0.26f, 0.90f), 4f, 2f, c.primary)
        bar(60f, 224f, 14f, 3f, c.surfaceStrong)
        bar(110f, 224f, 14f, 3f, c.surfaceStrong)
        // A tiny equaliser.
        for (e in 0..4) {
            val h = 3f + 8f * (if (playing > 0f) abs(sin(t * 52f + e * 1.7f)) else 0.2f)
            rr(60f + e * 5f, 236f - h, 3f, h, 1.5f, c.primary, 0.75f)
        }
    }
    val fx = Keys(0.06f to 168f, 0.17f to gx(34f)).at(t)
    val fy = Keys(0.06f to 284f, 0.17f to gy(218f)).at(t)
    finger(fx, fy, DemoTimeline.window(t, 0.06f, 0.33f, 0.05f), pressP)
}

// -- 6. The bookmark --------------------------------------------------------------------------------------------------

internal fun Pen.sceneBookmark() {
    val anchor = 88f
    val scroll = Keys(0f to 0f, 0.30f to 0f, 0.46f to -150f, 0.72f to -150f, 0.86f to 0f).at(t)
    val drop = DemoTimeline.easeOutBack(p(0.08f, 0.22f))
    val dropAlpha = p(0.08f, 0.12f)
    val placed = p(0.16f, 0.26f)
    val flash = p(0.84f, 0.96f)
    val pill = DemoTimeline.easeOut(p(0.50f, 0.58f)) * (1f - DemoTimeline.easeIn(p(0.84f, 0.90f)))
    val pillPress = DemoTimeline.pulse(t, 0.66f, 0.72f)
    phone {
        shifted(0f, scroll) {
            // The text of the page: lines of ink with the mark of an ayah at the ends of some.
            for (i in 0..20) {
                val y = 40f + i * 16f
                val w = 104f + ((i * 37) % 11) * 1.2f
                if (i == 3) rr(8f, y - 6f, ScreenW - 16f, 18f, 8f, c.primaryContainer, placed * (0.8f - 0.25f * flash))
                bar(14f + (118f - w) / 2f, y, w - 16f, 7f, c.ink, 0.5f)
                if (i % 3 == 1) dot(14f + (118f - w) / 2f + w - 6f, y + 3.5f, 4.5f, c.primaryContainer)
            }
            val ry = anchor - 80f + 70f * drop
            layer(dropAlpha) { ribbon(116f, ry, 14f, 28f, c.gold) }
            if (flash > 0f && flash < 1f) circleStroke(123f, anchor - 3f, 8f + 22f * flash, c.gold, 2.2f, (1f - flash) * 0.6f)
        }
        // The top bar with the bookmark mark that fills in.
        rr(0f, 0f, ScreenW, 30f, 0f, c.bg)
        bar(14f, 12f, 54f, 8f, c.ink, 0.82f)
        val outline = Path().apply {
            moveTo(114f, 8f); lineTo(126f, 8f); lineTo(126f, 24f); lineTo(120f, 19f); lineTo(114f, 24f); close()
        }
        pathStroke(outline, c.inkSecondary, 1.6f)
        path(outline, c.gold, DemoTimeline.progress(t, 0.14f, 0.24f))
        // "Continue": a pill that brings you back.
        if (pill > 0f) {
            layer(pill) {
                shifted(0f, (1f - pill) * 26f) {
                    val s = 1f - 0.06f * pillPress
                    transformed({ scale(s, s, pivot = Offset(71f, 219f)) }) {
                        rr(18f, 204f, 106f, 30f, 15f, Color.Black, 0.1f)
                        rr(18f, 202f, 106f, 30f, 15f, c.primary)
                        ribbon(32f, 210f, 9f, 15f, c.onPrimary, 0.95f)
                        bar(50f, 214f, 40f, 5f, c.onPrimary, 0.9f)
                        line(100f, 217f, 108f, 217f, c.onPrimary, 2f)
                        line(104f, 213f, 108f, 217f, c.onPrimary, 2f)
                        line(104f, 221f, 108f, 217f, c.onPrimary, 2f)
                    }
                }
            }
        }
    }
    // Two gestures: a drag up, then a tap on "continue".
    val dy = ease(0.26f, 0.46f, 232f, 90f)
    val a1 = DemoTimeline.window(t, 0.22f, 0.49f, 0.04f)
    finger(166f, dy, a1, DemoTimeline.pulse(t, 0.22f, 0.28f))
    val tx = gx(71f)
    val ty = Keys(0.54f to 288f, 0.63f to gy(219f), 0.80f to gy(219f)).at(t)
    finger(tx, ty, DemoTimeline.window(t, 0.54f, 0.80f, 0.04f), pillPress)
}

// -- 7. An ayah as a picture ---------------------------------------------------------------------------------------

internal fun Pen.sceneShare() {
    val tapShare = DemoTimeline.pulse(t, 0.12f, 0.19f)
    val out = 1f - DemoTimeline.easeIn(p(0.86f, 0.93f))
    phone {
        header()
        rr(10f, 36f, ScreenW - 20f, 104f, 16f, c.surface)
        rrStroke(10f, 36f, ScreenW - 20f, 104f, 16f, c.hairline, 1f)
        dot(26f, 52f, 8f, c.primaryContainer)
        bar(22f, 50.5f, 8f, 3f, c.primary, 0.85f)
        val s = 1f + 0.18f * tapShare
        transformed({ scale(s, s, pivot = Offset(120f, 52f)) }) {
            dot(120f, 52f, 10f, lerpColor(c.surfaceMuted, c.primaryContainer, tapShare))
            iconShare(120f, 52f, 6f, lerpColor(c.inkSecondary, c.primary, tapShare))
        }
        arabicCentered("بِسْمِ ٱللَّهِ", 18f, 71f, 82f, c.ink, 1f, 104f)
        arabicCentered("ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ", 18f, 71f, 106f, c.ink, 1f, 104f)
        bar(22f, 124f, 98f, 4.5f, c.surfaceStrong)
        rr(10f, 152f, ScreenW - 20f, 90f, 16f, c.surface)
        rrStroke(10f, 152f, ScreenW - 20f, 90f, 16f, c.hairline, 1f)
        bar(22f, 168f, 98f, 5f, c.surfaceStrong)
    }
    layer(out) {
        // The veil, and the picture that grows out of the ayah and settles in the middle.
        val veil = DemoTimeline.easeInOut(p(0.18f, 0.30f)) * 0.55f
        rr(-600f, -600f, 1500f, 1500f, 0f, c.bg, veil)
        val g = DemoTimeline.easeOut(p(0.19f, 0.38f))
        if (g > 0f) {
            val x = lerp(gx(10f), 75f, g)
            val y = lerp(gy(36f), 30f, g)
            val w = lerp(ScreenW - 20f, 150f, g)
            val h = lerp(104f, 150f, g)
            transformed({ rotate(-3f * g, pivot = Offset(x + w / 2f, y + h / 2f)) }) {
                for (k in 1..4) rr(x - k, y + 4f + k * 1.4f, w + 2f * k, h, 18f + k, Color.Black, 0.035f * g)
                rr(x, y, w, h, 18f, c.primary)
                rrStroke(x + 7f, y + 7f, w - 14f, h - 14f, 13f, c.gold, 1.4f, 0.9f)
                arabicCentered("بِسْمِ ٱللَّهِ", 22f * (w / 150f), x + w / 2f, y + h * 0.36f, c.onPrimary, 1f, w - 36f)
                arabicCentered("ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ", 22f * (w / 150f), x + w / 2f, y + h * 0.58f, c.onPrimary, 1f, w - 36f)
                bar(x + w / 2f - 22f, y + h * 0.77f, 44f, 3.5f, c.gold, 0.9f)
                bar(x + w / 2f - 14f, y + h * 0.86f, 28f, 3f, c.onPrimary, 0.5f)
            }
        }
        // Where to send it.
        val tones = listOf(c.primary, c.gold, c.learned)
        for (k in 0..2) {
            val pop = DemoTimeline.easeOutBack(p(0.40f + k * 0.04f, 0.52f + k * 0.04f))
            val cx = 100f + k * 50f
            val cy = 236f
            if (pop > 0f) {
                val press = if (k == 0) DemoTimeline.pulse(t, 0.66f, 0.72f) else 0f
                val sc = pop * (1f - 0.12f * press)
                transformed({ scale(sc, sc, pivot = Offset(cx, cy)) }) {
                    dot(cx, cy, 17f, c.surface)
                    dot(cx, cy, 14.5f, tones[k], 0.18f)
                    when (k) {
                        0 -> { rr(cx - 7f, cy - 6f, 14f, 10f, 4f, tones[k]); path(Path().apply { moveTo(cx - 3f, cy + 3f); lineTo(cx - 5f, cy + 8f); lineTo(cx + 1f, cy + 4f); close() }, tones[k]) }
                        1 -> iconShare(cx, cy, 7f, tones[k])
                        else -> { line(cx, cy - 7f, cx, cy + 4f, tones[k], 2.2f); line(cx - 4.5f, cy, cx, cy + 4.5f, tones[k], 2.2f); line(cx + 4.5f, cy, cx, cy + 4.5f, tones[k], 2.2f); line(cx - 7f, cy + 8f, cx + 7f, cy + 8f, tones[k], 2.2f) }
                    }
                }
            }
        }
        val sent = p(0.70f, 0.82f)
        if (sent > 0f) {
            val s2 = DemoTimeline.easeOutBack(sent)
            transformed({ scale(s2, s2, pivot = Offset(118f, 219f)) }) {
                dot(118f, 219f, 8f, c.learned)
                iconCheck(118f, 219f, 5.5f, c.onLearned, 2f)
            }
        }
    }
    val ix = Keys(0.04f to 220f, 0.11f to gx(120f)).at(t)
    val iy = Keys(0.04f to 110f, 0.11f to gy(52f)).at(t)
    finger(ix, iy, DemoTimeline.window(t, 0.04f, 0.22f, 0.04f), tapShare)
    val tx = Keys(0.52f to 150f, 0.62f to 100f).at(t)
    val ty = Keys(0.52f to 284f, 0.62f to 240f).at(t)
    finger(tx, ty, DemoTimeline.window(t, 0.52f, 0.80f, 0.04f), DemoTimeline.pulse(t, 0.66f, 0.72f))
}

private fun lerp(a: Float, b: Float, f: Float) = a + (b - a) * f

// -- 9. Undo -----------------------------------------------------------------------------------------------------------

internal fun Pen.sceneUndo() {
    val rowDx = Keys(0.16f to 0f, 0.30f to -164f, 0.72f to -164f, 0.88f to 0f, ease = DemoTimeline::easeInOut).at(t)
    val back = DemoTimeline.easeOutBack(p(0.74f, 0.90f))
    val dx = if (t < 0.7f) rowDx else -164f * (1f - back)
    val shift = Keys(0.30f to 0f, 0.42f to -38f, 0.72f to -38f, 0.82f to 0f).at(t)
    val barIn = DemoTimeline.easeOut(p(0.32f, 0.42f)) * (1f - DemoTimeline.easeIn(p(0.72f, 0.78f)))
    val press = DemoTimeline.pulse(t, 0.64f, 0.70f)
    phone {
        header(60f)
        for (i in 0..3) {
            val y = 36f + i * 38f
            if (i == 1) {
                // What the swipe uncovers.
                val reveal = DemoTimeline.progress(t, 0.14f, 0.20f) * (1f - DemoTimeline.progress(t, 0.72f, 0.8f))
                rr(10f, y, ScreenW - 20f, 30f, 11f, c.danger, 0.9f * reveal)
                if (reveal > 0f) {
                    rr(112f, y + 11f, 12f, 11f, 2.5f, c.onDanger, reveal)
                    rr(110f, y + 8f, 16f, 3f, 1.5f, c.onDanger, reveal)
                }
                shifted(dx, 0f) { surahRow(y, SurahNames[i]) }
            } else {
                val moves = if (i > 1) shift else 0f
                shifted(0f, moves) { surahRow(y, SurahNames[i]) }
            }
        }
        // The bar: "Deleted. Undo", with a thin timer under it.
        if (barIn > 0f) {
            layer(barIn) {
                shifted(0f, (1f - barIn) * 24f) {
                    val s = 1f - 0.05f * press
                    transformed({ scale(s, s, pivot = Offset(71f, 196f)) }) {
                        rr(12f, 182f, 118f, 28f, 14f, c.ink)
                        bar(26f, 193f, 38f, 5f, c.bg, 0.8f)
                        // The undo arrow.
                        val arrow = Path().apply {
                            moveTo(106f, 190f)
                            cubicTo(116f, 186f, 122f, 196f, 114f, 200f)
                        }
                        pathStroke(arrow, c.primaryContainer, 2f)
                        line(104f, 190f, 109f, 186f, c.primaryContainer, 2f)
                        line(104f, 190f, 109f, 194f, c.primaryContainer, 2f)
                        rr(20f, 206f, 102f * (1f - p(0.42f, 0.62f)), 2f, 1f, c.primary)
                    }
                }
            }
        }
        tabBar(0f)
    }
    val fxRow = Keys(0.10f to gx(112f), 0.16f to gx(112f), 0.30f to gx(30f)).at(t)
    finger(fxRow, gy(36f + 38f + 15f), DemoTimeline.window(t, 0.10f, 0.33f, 0.04f), DemoTimeline.pulse(t, 0.10f, 0.16f))
    val bx = Keys(0.54f to gx(100f), 0.63f to gx(100f)).at(t)
    val by = Keys(0.54f to 288f, 0.63f to gy(196f)).at(t)
    finger(bx, by, DemoTimeline.window(t, 0.54f, 0.74f, 0.04f), press)
}
