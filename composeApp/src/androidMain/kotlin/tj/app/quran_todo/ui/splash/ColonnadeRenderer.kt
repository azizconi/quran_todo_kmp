package tj.app.quran_todo.ui.splash

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.RadialGradientShader
import androidx.compose.ui.graphics.StrokeCap
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Draws the colonnade splash (spec docs/redesign/splash/SPLASH_COLONNADE.md). All paths, measures and paints are built once per
 * size/theme in [ensure]; [draw] allocates nothing.
 */
internal class ColonnadeRenderer {
    private val scales = floatArrayOf(1f, 0.64f, 0.41f, 0.26f)

    private val arches = Array(4) { Path() }
    private val archMeasures = Array(4) { PathMeasure() }
    private val archLengths = FloatArray(4)
    private val farClosed = Path()
    private val floorL = Path()
    private val floorR = Path()
    private val floorMeasureL = PathMeasure()
    private val floorMeasureR = PathMeasure()
    private val segment = Path()

    private val linePaint = Paint().apply { style = PaintingStyle.Stroke; strokeCap = StrokeCap.Round; isAntiAlias = true }
    private val fillPaint = Paint().apply { style = PaintingStyle.Fill; isAntiAlias = true }
    private val glowPaint = Paint().apply { style = PaintingStyle.Fill; isAntiAlias = true }
    private val clearPaint = Paint().apply { style = PaintingStyle.Fill; isAntiAlias = true; blendMode = BlendMode.Clear }
    private val layerPaint = Paint()
    private var bounds = Rect(0f, 0f, 1f, 1f)

    private var w = 0f
    private var h = 0f
    private var density = 0f
    private var dark: Boolean? = null
    private var u = 1f
    private var vx = 0f
    private var vy = 0f
    private var bg = Color.Black
    private var line = Color.Black
    private var noor = Color.Black
    private var noorClear = Color.Black
    private var glowRect = Rect(0f, 0f, 1f, 1f)

    fun ensure(width: Float, height: Float, dens: Float, isDark: Boolean) {
        if (width == w && height == h && dens == density && isDark == dark) return
        w = width; h = height; density = dens; dark = isDark
        u = min(width / 300f, height / 640f)
        vx = width / 2f
        vy = height * 0.625f
        bg = if (isDark) Color(0xFF0D1311) else Color(0xFFFAF7F1)
        line = if (isDark) Color(0xFFDDB76A) else Color(0xFFA97B2C)
        noor = if (isDark) Color(0xFFF3D99A) else Color(0xFFFFE2A0)
        noorClear = noor.copy(alpha = 0f)
        bounds = Rect(0f, 0f, width, height)
        glowRect = bounds
        for (i in 0..3) {
            archPath(arches[i], scales[i], closed = false)
            archMeasures[i].setPath(arches[i], false)
            archLengths[i] = archMeasures[i].length
        }
        archPath(farClosed, scales[3], closed = true)
        val footY = vy + 120f * u
        val farY = vy + 120f * u * scales[3]
        val footDx = 110f * u
        val farDx = 110f * u * scales[3]
        floorL.rewind(); floorL.moveTo(vx - footDx, footY); floorL.lineTo(vx - farDx, farY)
        floorR.rewind(); floorR.moveTo(vx + footDx, footY); floorR.lineTo(vx + farDx, farY)
        floorMeasureL.setPath(floorL, false)
        floorMeasureR.setPath(floorR, false)
        glowPaint.shader = RadialGradientShader(
            center = Offset(vx, vy - 20f * u),
            radius = 80f * u,
            colors = listOf(noor, noorClear),
        )
    }

    private fun archPath(p: Path, s: Float, closed: Boolean) {
        val hw = 110f * u * s
        val base = vy + 120f * u * s
        val sh = vy - 100f * u * s
        val apex = vy - 210f * u * s
        val k = sh - apex
        val l = vx - hw
        val r = vx + hw
        p.rewind()
        p.moveTo(l, base)
        p.lineTo(l, sh)
        p.cubicTo(l, sh - 0.62f * k, vx - 0.22f * hw, apex + 0.22f * k, vx, apex)
        p.cubicTo(vx + 0.22f * hw, apex + 0.22f * k, r, sh - 0.62f * k, r, sh)
        p.lineTo(r, base)
        if (closed) p.close()
    }

    /**
     * One frame. [t] is the timeline of the full version in ms, [contentAlpha] scales everything drawn on the background,
     * [bgAlpha] the background itself (only the static version lowers it).
     */
    fun draw(canvas: Canvas, t: Float, contentAlpha: Float, bgAlpha: Float) {
        val exiting = t >= 1000f
        val e = inCubic(prog(t, 1000f, 1700f))
        val k = (1f / scales[3] * 1.8f).pow(e)

        // The background; from the start of the exit it has a hole in the shape of the far arch.
        fillPaint.color = bg
        fillPaint.alpha = bgAlpha
        if (exiting) {
            canvas.saveLayer(bounds, layerPaint)
            canvas.drawRect(0f, 0f, w, h, fillPaint)
            canvas.save()
            canvas.translate(vx, vy); canvas.scale(k, k); canvas.translate(-vx, -vy)
            canvas.drawPath(farClosed, clearPaint)
            canvas.restore()
            canvas.restore()
        } else {
            canvas.drawRect(0f, 0f, w, h, fillPaint)
        }
        if (contentAlpha <= 0f) return

        canvas.save()
        canvas.translate(vx, vy); canvas.scale(k, k); canvas.translate(-vx, -vy)

        // Inside the far arch: background colour (opens softly) and the light.
        canvas.save()
        canvas.clipPath(farClosed)
        val farIn = (1f - prog(t, 1000f, 1250f)) * contentAlpha
        if (farIn > 0f) {
            fillPaint.color = bg
            fillPaint.alpha = farIn
            canvas.drawRect(0f, 0f, w, h, fillPaint)
        }
        val glow = 0.9f * outCubic(prog(t, 500f, 1000f)) * (1f - prog(t, 1300f, 1600f)) * contentAlpha
        if (glow > 0f) {
            glowPaint.alpha = glow
            canvas.drawRect(0f, 0f, w, h, glowPaint)
        }
        canvas.restore()

        // Floor lines.
        val floorP = inOutCubic(prog(t, 200f, 800f))
        val floorAlpha = 0.6f * (1f - prog(t, 1000f, 1300f)) * contentAlpha
        if (floorP > 0f && floorAlpha > 0f) {
            linePaint.color = line
            linePaint.alpha = floorAlpha
            linePaint.strokeWidth = 0.8f * density / k
            trimmed(canvas, floorMeasureL, floorMeasureL.length, floorP)
            trimmed(canvas, floorMeasureR, floorMeasureR.length, floorP)
        }

        // Arches, nearest first.
        for (i in 0..3) {
            val p = inOutCubic(prog(t, 150f * i, 150f * i + 450f))
            val a = (1f - prog(scales[i] * k, 1.5f, 3f)) * contentAlpha
            if (p <= 0f || a <= 0f) continue
            linePaint.color = line
            linePaint.alpha = a
            linePaint.strokeWidth = (1.2f + 0.8f * scales[i]) * density / k
            trimmed(canvas, archMeasures[i], archLengths[i], p)
        }
        canvas.restore()
    }

    private fun trimmed(canvas: Canvas, measure: PathMeasure, length: Float, p: Float) {
        segment.rewind()
        measure.getSegment(0f, length * min(p, 1f), segment, true)
        canvas.drawPath(segment, linePaint)
    }

    private fun prog(t: Float, a: Float, b: Float): Float = max(0f, min(1f, (t - a) / (b - a)))
    private fun inCubic(x: Float): Float = x * x * x
    private fun outCubic(x: Float): Float { val y = 1f - x; return 1f - y * y * y }
    private fun inOutCubic(x: Float): Float = if (x < 0.5f) 4f * x * x * x else { val y = -2f * x + 2f; 1f - y * y * y / 2f }
}
