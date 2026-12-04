package tj.app.quran_todo.ui.update

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import tj.app.quran_todo.common.utils.getQuranFontFamily
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.theme.QhColors
import tj.app.quran_todo.ui.theme.QhTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.abs

// -- The demo framework (W2) ---------------------------------------------------------------------------------------------
//
// A demo is a function of the place in its loop (t, 0..1) drawn on a Canvas in a fixed design box ([DemoW] x [DemoH] units). The
// clock below is the only thing that moves: it runs while the page is the one on screen, the screen is on and "reduce motion" is off,
// and otherwise stands on the demo's still frame. The shapes use the theme colours, so dark mode needs nothing of its own.
// Reused by the intros of later features: write a `Pen.(…)` scene, give it a [UpdateDemo]-like duration, and call [DemoPicture].

internal const val DemoW = 300f
internal const val DemoH = 280f

/** The measured Arabic of the pictures. Measured once per text and size, at one pixel per design unit. */
internal class DemoTexts(private val measurer: TextMeasurer, private val family: FontFamily) {
    private val cache = HashMap<String, TextLayoutResult>()
    private val unit = Density(1f, 1f)

    fun arabic(text: String, size: Float): TextLayoutResult = cache.getOrPut("$size|$text") {
        measurer.measure(
            text = AnnotatedString(text),
            style = TextStyle(fontFamily = family, fontSize = size.sp, textDirection = TextDirection.Rtl),
            density = unit,
        )
    }

    /** The text at [size], or smaller so that it is at most [maxWidth] wide. */
    fun fit(text: String, size: Float, maxWidth: Float): TextLayoutResult {
        val natural = arabic(text, size)
        return if (natural.size.width <= maxWidth) natural else arabic(text, (size * maxWidth / natural.size.width).coerceAtLeast(6f))
    }
}

/** The state of the clock of one demo: the place in the loop. Read only inside a draw block, so a tick redraws and never recomposes. */
@Composable
internal fun rememberDemoTime(durationMs: Int, posterT: Float, active: Boolean): FloatState {
    val reduced = LocalReducedMotion.current
    val resumed = LocalLifecycleOwner.current.lifecycle.currentStateAsState().value.isAtLeast(Lifecycle.State.RESUMED)
    val time = remember(durationMs, posterT) { mutableFloatStateOf(posterT) }
    val running = active && resumed && !reduced
    LaunchedEffect(durationMs, posterT, running) {
        if (!running) {
            time.floatValue = posterT
            return@LaunchedEffect
        }
        val start = withFrameNanos { it }
        while (true) {
            withFrameNanos { now -> time.floatValue = DemoTimeline.at((now - start) / 1_000_000L, durationMs) }
        }
    }
    return time
}

/**
 * One demo as a picture: the soft stage, and the scene in the middle of it at the biggest size that fits ([DemoW] x [DemoH]).
 * [description] is the one short line a screen reader says; the picture is silent otherwise.
 */
@Composable
internal fun DemoPicture(
    demo: UpdateDemo,
    active: Boolean,
    description: String,
    modifier: Modifier = Modifier,
    anchorBottom: Boolean = true,
    scene: Pen.() -> Unit,
) = DemoPicture(demo.durationMs, demo.posterT, active, description, modifier, anchorBottom, scene)

/** The same picture for any loop: a feature intro's demo ([tj.app.quran_todo.ui.features.FeatureDemo]). */
@Composable
internal fun DemoPicture(
    durationMs: Int,
    posterT: Float,
    active: Boolean,
    description: String,
    modifier: Modifier = Modifier,
    /** The scene is a phone cut by the bottom of the stage: it sits on the bottom edge instead of floating in the middle. */
    anchorBottom: Boolean = true,
    scene: Pen.() -> Unit,
) {
    val time = rememberDemoTime(durationMs, posterT, active)
    val colors = QhTheme.colors
    val measurer = rememberTextMeasurer()
    val family = getQuranFontFamily()
    val texts = remember(measurer, family) { DemoTexts(measurer, family) }
    Canvas(
        modifier
            .fillMaxWidth()
            .semantics { contentDescription = description },
    ) {
        val stage = RoundRect(0f, 0f, size.width, size.height, CornerRadius(28.dp.toPx()))
        clipPath(Path().apply { addRoundRect(stage) }) {
            val topTint = colors.primaryContainer.copy(alpha = if (colors.isDark) 0.55f else 0.65f)
            val bottomAlpha = if (colors.isDark) 0.18f else 0.22f
            drawRect(Brush.verticalGradient(listOf(topTint, colors.primaryContainer.copy(alpha = bottomAlpha))))
            // A phone sits on the bottom edge as big as the stage allows: its top about 9% under the top of the stage, its sides
            // may reach the edges (the scene is clipped by the stage). Other pictures keep the whole design box in the middle.
            val k: Float
            val top: Float
            if (anchorBottom) {
                k = min(size.height * PhoneTopGap / (DemoH - Pen.PhoneTop), size.width / PhoneFitW)
                top = size.height - DemoH * k
            } else {
                k = min(size.width / DemoW, size.height / DemoH)
                top = (size.height - DemoH * k) / 2f
            }
            translate((size.width - DemoW * k) / 2f, top) {
                scale(k, k, pivot = Offset.Zero) {
                    val pen = Pen(this, colors, time.floatValue, texts)
                    pen.layer(DemoTimeline.loopAlpha(time.floatValue)) { pen.scene() }
                }
            }
            if (anchorBottom) {
                // The crop looks meant: the last tenth of the stage melts into the colour of the stage itself.
                val floor = lerpColor(colors.bg, colors.primaryContainer, bottomAlpha)
                val from = size.height * 0.9f
                drawRect(
                    Brush.verticalGradient(listOf(Color.Transparent, floor.copy(alpha = 0.96f)), startY = from, endY = size.height),
                    Offset(0f, from),
                    Size(size.width, size.height - from),
                )
            }
        }
    }
}

/** The share of the stage's height that the phone fills: its top is 9% under the top of the stage. */
private const val PhoneTopGap = 0.91f

/** The width (in design units) that the phone and a little air around it need; the phone is never wider than the stage allows. */
private const val PhoneFitW = 190f

/** The paintbrush of the scenes: the theme colours and a handful of shapes, all in design units. */
internal class Pen(scope: DrawScope, val c: QhColors, val t: Float, val texts: DemoTexts) : DrawScope by scope {
    // -- state of the timeline --------------------------------------------------------------------------------------

    fun ease(start: Float, end: Float, from: Float, to: Float, f: (Float) -> Float = DemoTimeline::easeInOut): Float =
        DemoTimeline.between(t, start, end, from, to, f)

    fun p(start: Float, end: Float): Float = DemoTimeline.progress(t, start, end)

    // -- groups -----------------------------------------------------------------------------------------------------

    /** Draws [block] as one thing at [alpha]. */
    fun layer(alpha: Float, block: Pen.() -> Unit) {
        if (alpha <= 0.002f) return
        if (alpha >= 0.998f) {
            block()
            return
        }
        val paint = Paint().apply { this.alpha = alpha }
        val canvas = drawContext.canvas
        canvas.saveLayer(Rect(-1000f, -1000f, 2000f, 2000f), paint)
        block()
        canvas.restore()
    }

    // -- shapes -----------------------------------------------------------------------------------------------------

    fun rr(x: Float, y: Float, w: Float, h: Float, r: Float, color: Color, alpha: Float = 1f) {
        if (w <= 0f || h <= 0f) return
        drawRoundRect(color.copy(alpha = color.alpha * alpha), Offset(x, y), Size(w, h), CornerRadius(r, r))
    }

    fun rrStroke(x: Float, y: Float, w: Float, h: Float, r: Float, color: Color, width: Float, alpha: Float = 1f) {
        drawRoundRect(color.copy(alpha = color.alpha * alpha), Offset(x, y), Size(w, h), CornerRadius(r, r), style = Stroke(width))
    }

    fun bar(x: Float, y: Float, w: Float, h: Float = 5f, color: Color = c.surfaceStrong, alpha: Float = 1f) = rr(x, y, w, h, h / 2f, color, alpha)

    fun dot(cx: Float, cy: Float, r: Float, color: Color, alpha: Float = 1f) {
        if (r <= 0f) return
        drawCircle(color.copy(alpha = color.alpha * alpha), r, Offset(cx, cy))
    }

    fun circleStroke(cx: Float, cy: Float, r: Float, color: Color, width: Float, alpha: Float = 1f) {
        if (r <= 0f) return
        drawCircle(color.copy(alpha = color.alpha * alpha), r, Offset(cx, cy), style = Stroke(width))
    }

    /** A ring that fills clockwise from the top to [progress]. */
    fun ring(cx: Float, cy: Float, r: Float, width: Float, progress: Float, color: Color, track: Color = c.surfaceStrong) {
        circleStroke(cx, cy, r, track, width)
        if (progress > 0.001f) {
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(cx - r, cy - r),
                size = Size(r * 2, r * 2),
                style = Stroke(width, cap = StrokeCap.Round),
            )
        }
    }

    fun line(x1: Float, y1: Float, x2: Float, y2: Float, color: Color, width: Float, alpha: Float = 1f) {
        drawLine(color.copy(alpha = color.alpha * alpha), Offset(x1, y1), Offset(x2, y2), width, StrokeCap.Round)
    }

    fun path(path: Path, color: Color, alpha: Float = 1f) = drawPath(path, color.copy(alpha = color.alpha * alpha))

    fun pathStroke(path: Path, color: Color, width: Float, alpha: Float = 1f) =
        drawPath(path, color.copy(alpha = color.alpha * alpha), style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))

    /** Arabic text with its right edge at [right] (the way it is read) and its middle at [cy]. */
    fun arabicRight(text: String, size: Float, right: Float, cy: Float, color: Color, alpha: Float = 1f, maxWidth: Float = 1000f) {
        val layout = texts.fit(text, size, maxWidth)
        drawText(layout, color = color, topLeft = Offset(right - layout.size.width, cy - layout.size.height / 2f), alpha = alpha)
    }

    /** A measured text with its top-left corner at [x], [y]. */
    fun rawText(layout: TextLayoutResult, x: Float, y: Float, color: Color, alpha: Float = 1f) {
        drawText(layout, color = color, topLeft = Offset(x, y), alpha = alpha)
    }

    /** Arabic text centred on [cx]. */
    fun arabicCentered(text: String, size: Float, cx: Float, cy: Float, color: Color, alpha: Float = 1f, maxWidth: Float = 1000f) {
        val layout = texts.fit(text, size, maxWidth)
        drawText(layout, color = color, topLeft = Offset(cx - layout.size.width / 2f, cy - layout.size.height / 2f), alpha = alpha)
    }

    /** [block] drawn [dx], [dy] further. */
    fun shifted(dx: Float, dy: Float, block: Pen.() -> Unit) {
        val pen = this
        withTransform({ translate(dx, dy) }) { pen.block() }
    }

    /** [block] drawn under [transform] (a scale, a rotation, a clip). The blocks of the scenes get the pen, never the bare scope. */
    fun transformed(transform: androidx.compose.ui.graphics.drawscope.DrawTransform.() -> Unit, block: Pen.() -> Unit) {
        val pen = this
        withTransform(transform) { pen.block() }
    }

    // -- the finger -------------------------------------------------------------------------------------------------

    /** A soft circle that shows where a finger touches; [press] 0..1 squeezes it while it taps. */
    fun finger(x: Float, y: Float, alpha: Float, press: Float = 0f) {
        if (alpha <= 0.01f) return
        val squeeze = 1f - 0.22f * press
        val tint = if (c.isDark) Color.White else c.ink
        dot(x, y, 20f * squeeze, tint, 0.10f * alpha)
        dot(x, y, 13f * squeeze, tint, (0.20f + 0.14f * press) * alpha)
        circleStroke(x, y, 13f * squeeze, tint, 1.5f, 0.34f * alpha)
    }

    // -- the phone --------------------------------------------------------------------------------------------------

    /**
     * A phone with its top at [top], cut by the bottom of the stage; [content] is drawn on its screen in screen units: 142 wide and
     * [ScreenH] high, the origin at the top-left corner of the screen. [dim] is a veil over the screen (0..1).
     */
    fun phone(top: Float = PhoneTop, screenColor: Color = c.bg, content: Pen.() -> Unit) {
        val x = PhoneX
        val bezel = if (c.isDark) c.inkTertiary.copy(alpha = 0.7f) else c.ink.copy(alpha = 0.92f)
        // A soft shadow under the phone.
        for (i in 1..4) rr(x - i * 2f, top - i * 1.5f + 6f, PhoneW + i * 4f, 340f, 28f + i * 2f, Color.Black, 0.022f)
        rr(x, top, PhoneW, 340f, 26f, bezel)
        val sx = x + Bezel
        val sy = top + Bezel
        val pen = this
        withTransform({
            translate(sx, sy)
            clipPath(Path().apply { addRoundRect(RoundRect(0f, 0f, ScreenW, 330f, CornerRadius(21f))) })
        }) {
            pen.rr(0f, 0f, ScreenW, 330f, 0f, screenColor)
            pen.content()
        }
        // The camera pill over the screen.
        rr(x + PhoneW / 2f - 15f, sy + 4f, 30f, 8f, 4f, bezel)
    }

    /** The bar of the three tabs at the bottom of a phone screen; [selected] runs 0 (Quran) to 2 (Settings) and may be between. */
    fun tabBar(selected: Float, p0: Float = 0f, p1: Float = 0f, p2: Float = 0f) {
        val top = ScreenH - 44f
        rr(0f, top, ScreenW, 140f, 0f, c.surface)
        line(0f, top, ScreenW, top, c.hairline, 1f)
        val slot = ScreenW / 3f
        val pillX = slot * selected + slot / 2f
        rr(pillX - 20f, top + 7f, 40f, 24f, 12f, c.primaryContainer)
        for (i in 0..2) {
            val cx = slot * i + slot / 2f
            val near = (1f - abs(selected - i)).coerceIn(0f, 1f)
            val tint = lerpColor(c.inkTertiary, c.primary, near)
            val grow = 1f + 0.18f * (when (i) { 0 -> p0; 1 -> p1; else -> p2 })
            transformed({ scale(grow, grow, pivot = Offset(cx, top + 19f)) }) {
                when (i) {
                    0 -> iconBook(cx, top + 19f, 7.5f, tint)
                    1 -> iconCalendar(cx, top + 19f, 7f, tint)
                    else -> iconGear(cx, top + 19f, 7f, tint)
                }
            }
            bar(cx - 8f, top + 35f, 16f, 3f, tint, 0.55f + 0.3f * near)
        }
    }

    // -- little icons -----------------------------------------------------------------------------------------------

    fun iconBook(cx: Float, cy: Float, s: Float, color: Color) {
        val left = Path().apply {
            moveTo(cx - 0.6f, cy - s * 0.7f)
            cubicTo(cx - s * 0.5f, cy - s * 1.05f, cx - s * 1.0f, cy - s * 1.0f, cx - s * 1.35f, cy - s * 0.8f)
            lineTo(cx - s * 1.35f, cy + s * 0.75f)
            cubicTo(cx - s * 1.0f, cy + s * 0.55f, cx - s * 0.5f, cy + s * 0.6f, cx - 0.6f, cy + s * 0.95f)
            close()
        }
        val right = Path().apply {
            moveTo(cx + 0.6f, cy - s * 0.7f)
            cubicTo(cx + s * 0.5f, cy - s * 1.05f, cx + s * 1.0f, cy - s * 1.0f, cx + s * 1.35f, cy - s * 0.8f)
            lineTo(cx + s * 1.35f, cy + s * 0.75f)
            cubicTo(cx + s * 1.0f, cy + s * 0.55f, cx + s * 0.5f, cy + s * 0.6f, cx + 0.6f, cy + s * 0.95f)
            close()
        }
        pathStroke(left, color, 1.8f)
        pathStroke(right, color, 1.8f)
    }

    /** The calendar of the Today tab (the Material "Today" icon): a page with two rings, a header line and a day marked. */
    fun iconCalendar(cx: Float, cy: Float, s: Float, color: Color) {
        rrStroke(cx - s, cy - s * 0.78f, s * 2f, s * 1.78f, s * 0.28f, color, 1.8f)
        line(cx - s, cy - s * 0.25f, cx + s, cy - s * 0.25f, color, 1.8f)
        line(cx - s * 0.5f, cy - s * 1.1f, cx - s * 0.5f, cy - s * 0.5f, color, 1.8f)
        line(cx + s * 0.5f, cy - s * 1.1f, cx + s * 0.5f, cy - s * 0.5f, color, 1.8f)
        rr(cx - s * 0.62f, cy + s * 0.15f, s * 0.62f, s * 0.5f, s * 0.12f, color)
    }

    /** The gear of the Settings tab: a ring with eight teeth. */
    fun iconGear(cx: Float, cy: Float, s: Float, color: Color) {
        circleStroke(cx, cy, s * 0.55f, color, 1.8f)
        for (k in 0 until 8) {
            val a = k * PI.toFloat() / 4f
            line(cx + cos(a) * s * 0.82f, cy + sin(a) * s * 0.82f, cx + cos(a) * s * 1.12f, cy + sin(a) * s * 1.12f, color, 2.6f)
        }
    }

    fun iconPlay(cx: Float, cy: Float, s: Float, color: Color) {
        val tri = Path().apply {
            moveTo(cx - s * 0.5f, cy - s * 0.7f)
            lineTo(cx + s * 0.75f, cy)
            lineTo(cx - s * 0.5f, cy + s * 0.7f)
            close()
        }
        drawPath(tri, color)
    }

    fun iconPause(cx: Float, cy: Float, s: Float, color: Color) {
        rr(cx - s * 0.62f, cy - s * 0.65f, s * 0.42f, s * 1.3f, s * 0.12f, color)
        rr(cx + s * 0.2f, cy - s * 0.65f, s * 0.42f, s * 1.3f, s * 0.12f, color)
    }

    fun iconCheck(cx: Float, cy: Float, s: Float, color: Color, width: Float = 2.4f) {
        val check = Path().apply {
            moveTo(cx - s * 0.55f, cy + s * 0.02f)
            lineTo(cx - s * 0.12f, cy + s * 0.45f)
            lineTo(cx + s * 0.6f, cy - s * 0.4f)
        }
        pathStroke(check, color, width)
    }

    /** A ribbon bookmark hanging from [x], its top at [y]: [w] wide, [h] long, notched at the foot. */
    fun ribbon(x: Float, y: Float, w: Float, h: Float, color: Color, alpha: Float = 1f) {
        val shape = Path().apply {
            moveTo(x, y)
            lineTo(x + w, y)
            lineTo(x + w, y + h)
            lineTo(x + w / 2f, y + h - w * 0.45f)
            lineTo(x, y + h)
            close()
        }
        path(shape, color, alpha)
    }

    fun iconShare(cx: Float, cy: Float, s: Float, color: Color) {
        val box = Path().apply {
            moveTo(cx - s * 0.7f, cy - s * 0.1f)
            lineTo(cx - s * 0.7f, cy + s * 0.75f)
            lineTo(cx + s * 0.7f, cy + s * 0.75f)
            lineTo(cx + s * 0.7f, cy - s * 0.1f)
        }
        pathStroke(box, color, 1.8f)
        line(cx, cy + s * 0.25f, cx, cy - s * 0.85f, color, 1.8f)
        val head = Path().apply {
            moveTo(cx - s * 0.38f, cy - s * 0.5f)
            lineTo(cx, cy - s * 0.88f)
            lineTo(cx + s * 0.38f, cy - s * 0.5f)
        }
        pathStroke(head, color, 1.8f)
    }

    fun cloudPath(cx: Float, cy: Float, s: Float): Path = Path().apply {
        // A flat-bottomed cloud of three arcs.
        moveTo(cx - s * 0.62f, cy + s * 0.32f)
        cubicTo(cx - s * 1.05f, cy + s * 0.32f, cx - s * 1.05f, cy - s * 0.28f, cx - s * 0.58f, cy - s * 0.26f)
        cubicTo(cx - s * 0.52f, cy - s * 0.78f, cx + s * 0.2f, cy - s * 0.86f, cx + s * 0.3f, cy - s * 0.3f)
        cubicTo(cx + s * 0.85f, cy - s * 0.4f, cx + s * 1.0f, cy + s * 0.32f, cx + s * 0.55f, cy + s * 0.32f)
        close()
    }

    // -- screens that several demos share ---------------------------------------------------------------------------

    /** One row of the list of surahs: a number badge, a title bar and the Arabic name on the right. */
    fun surahRow(y: Float, name: String, alpha: Float = 1f, highlight: Float = 0f) {
        layer(alpha) {
            rr(10f, y, ScreenW - 20f, 30f, 11f, c.surface)
            rrStroke(10f, y, ScreenW - 20f, 30f, 11f, if (highlight > 0f) c.primary else c.hairline, if (highlight > 0f) 1.5f else 1f, if (highlight > 0f) highlight else 1f)
            dot(25f, y + 15f, 8f, c.primaryContainer)
            bar(21f, y + 13f, 8f, 3f, c.primary, 0.85f)
            bar(39f, y + 10f, 40f, 5f, c.ink, 0.62f)
            bar(39f, y + 19f, 24f, 3.5f, c.surfaceStrong)
            arabicRight(name, 13f, ScreenW - 20f, y + 15f, c.ink, 0.9f, maxWidth = 44f)
        }
    }

    companion object {
        const val PhoneX = 75f
        const val PhoneTop = 18f
        const val PhoneW = 150f
        const val Bezel = 4f
        const val ScreenW = PhoneW - 2 * Bezel
        /** The height of the screen that shows on the stage (the phone is cut by its bottom edge). */
        const val ScreenH = DemoH - PhoneTop - Bezel
    }
}

internal fun lerpColor(a: Color, b: Color, f: Float): Color = androidx.compose.ui.graphics.lerp(a, b, f.coerceIn(0f, 1f))

internal val SurahNames = listOf("الفاتحة", "البقرة", "آل عمران", "النساء", "المائدة", "الأنعام")
