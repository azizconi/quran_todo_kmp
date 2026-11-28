package tj.app.quran_todo.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.ink.InkDrawing
import tj.app.quran_todo.ui.ink.InkId
import tj.app.quran_todo.ui.ink.InkLibrary
import tj.app.quran_todo.ui.ink.InkMotion
import tj.app.quran_todo.ui.ink.InkRole
import tj.app.quran_todo.ui.ink.InkSchedule
import tj.app.quran_todo.ui.ink.InkSegments
import tj.app.quran_todo.ui.ink.InkSize
import tj.app.quran_todo.ui.ink.InkStroke
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.theme.QhColors
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * One of the nine line drawings of the app (phase 5, decision 2): the lines are drawn one after another in 0.8 s, the gold one last,
 * then the pale green fills appear in 0.2 s (movement no. 28), once per appearance. Under "reduce motion" the picture fades in over
 * 150 ms instead. The colours are the role tokens of [QhTheme.colors], so the dark theme needs nothing of its own.
 *
 * The size follows the text size ([InkMotion.sizeFor] with the font scale): 160 dp on the long side, 64 dp from a scale of 1.5, and
 * nothing at 2.0 and above, so the text and the button get the room. The drawing is decoration unless [contentDescription] is given.
 *
 * @param animate false draws the finished picture at once (a catalogue, a preview, a state that stays on screen while the list is redrawn).
 * @param size forces a size instead of following the font scale.
 */
@Composable
fun InkIllustration(
    id: InkId,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    animate: Boolean = true,
    size: InkSize? = null,
) {
    val fontScale = LocalDensity.current.fontScale
    val resolved = size ?: InkMotion.sizeFor(fontScale)
    if (resolved == InkSize.HIDDEN) return

    val drawing = remember(id) { InkLibrary.drawing(id) }
    val extent = remember(id, resolved) { InkMotion.extent(drawing, resolved) }
    val schedule = remember(id) { InkMotion.schedule(drawing) }
    val reduced = LocalReducedMotion.current
    val colors = QhTheme.colors

    // Milliseconds of the drawing (0..total) when it is drawn; the alpha of the whole picture when it only fades in.
    val progress = remember(id, animate, reduced) { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(id, animate, reduced) {
        if (!animate) return@LaunchedEffect
        if (reduced) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(InkMotion.REDUCED_FADE_MS, easing = LinearEasing))
        } else {
            progress.snapTo(0f)
            progress.animateTo(schedule.totalMs.toFloat(), tween(schedule.totalMs, easing = LinearEasing))
        }
    }

    val semantics = if (contentDescription != null) {
        Modifier.semantics { this.contentDescription = contentDescription }
    } else {
        Modifier.clearAndSetSemantics { }
    }
    Canvas(modifier.size(extent.width.dp, extent.height.dp).then(semantics)) {
        val scale = this.size.width / drawing.width
        val geometry = InkPaths.scaled(id, scale)
        val frame = when {
            !animate -> Frame(timeMs = schedule.totalMs.toFloat(), alpha = 1f)
            reduced -> Frame(timeMs = schedule.totalMs.toFloat(), alpha = progress.value)
            else -> Frame(timeMs = progress.value, alpha = 1f)
        }
        drawInk(drawing, schedule, geometry, frame, colors, widthScale = 1f)
    }
}

private class Frame(val timeMs: Float, val alpha: Float)

private fun roleColor(role: InkRole, colors: QhColors): Color = when (role) {
    InkRole.INK -> colors.ink
    InkRole.INK_SOFT -> colors.inkSecondary
    InkRole.GOLD -> colors.gold
    InkRole.GREEN_FILL -> colors.primaryContainer
    InkRole.PAPER -> colors.bg
}

private fun DrawScope.drawInk(
    drawing: InkDrawing,
    schedule: InkSchedule,
    geometry: List<InkPaths.Geometry>,
    frame: Frame,
    colors: QhColors,
    widthScale: Float,
) {
    for ((index, stroke) in drawing.strokes.withIndex()) {
        val color = roleColor(stroke.role, colors).let { it.copy(alpha = it.alpha * stroke.alpha * frame.alpha) }
        val shape = geometry[index]
        when (stroke.role) {
            InkRole.PAPER -> drawPath(shape.fill, color = color, style = Fill)
            InkRole.GREEN_FILL -> {
                // The green area comes after the lines: it fades in during the last 200 ms.
                val t = ((frame.timeMs - schedule.fillStartMs) / schedule.fillMs).coerceIn(0f, 1f)
                if (t > 0f) drawPath(shape.fill, color = color.copy(alpha = color.alpha * t), style = Fill)
            }
            else -> {
                val timing = schedule.timingOf(index) ?: continue
                val fraction = ((frame.timeMs - timing.startMs) / timing.durationMs).coerceIn(0f, 1f)
                if (fraction <= 0f) continue
                val style = Stroke(width = stroke.widthPt.dp.toPx() * widthScale, cap = StrokeCap.Round, join = StrokeJoin.Round)
                if (fraction >= 1f) {
                    for (contour in shape.contours) drawPath(contour.path, color = color, style = style)
                } else {
                    drawPartial(shape, fraction, color, style)
                }
            }
        }
    }
}

/** Draws the first [fraction] of the contours of [shape] (their lengths added up), the last one only as far as it is reached. */
private fun DrawScope.drawPartial(shape: InkPaths.Geometry, fraction: Float, color: Color, style: Stroke) {
    var remaining = shape.totalLength * fraction
    val piece = Path()
    for (contour in shape.contours) {
        if (remaining <= 0f) break
        if (remaining >= contour.length) {
            drawPath(contour.path, color = color, style = style)
            remaining -= contour.length
        } else {
            piece.reset()
            contour.measure.getSegment(0f, remaining, piece, startWithMoveTo = true)
            drawPath(piece, color = color, style = style)
            remaining = 0f
        }
    }
}

/**
 * The paths of the drawings. The segments of a drawing are turned into a Compose [Path] once per [InkId] (the unit-scale paths); a
 * scaled copy with its [PathMeasure] is made once per scale, so drawing a frame allocates nothing but one partial path.
 */
internal object InkPaths {
    class Contour(val path: Path, val measure: PathMeasure, val length: Float)

    /** The pieces of one stroke: its contours (a stroke with several `M` has several), and the whole path for a fill. */
    class Geometry(val contours: List<Contour>, val fill: Path, val totalLength: Float)

    private val unit = HashMap<InkId, List<List<Path>>>()
    private val scaledCache = HashMap<Pair<InkId, Int>, List<Geometry>>()

    /** For each stroke, one [Path] per contour at the scale of the drawing's own units. */
    private fun unitPaths(id: InkId): List<List<Path>> = unit.getOrPut(id) {
        InkLibrary.drawing(id).strokes.map { stroke -> contoursOf(stroke.segments) }
    }

    fun scaled(id: InkId, scale: Float): List<Geometry> {
        val key = id to (scale * 1000f).toInt()
        return scaledCache.getOrPut(key) {
            val matrix = Matrix().apply { scale(scale, scale) }
            val drawing = InkLibrary.drawing(id)
            unitPaths(id).mapIndexed { index, contours ->
                val scaledContours = contours.map { source ->
                    val path = Path().apply { addPath(source); transform(matrix) }
                    val measure = PathMeasure().apply { setPath(path, false) }
                    Contour(path, measure, measure.length)
                }
                val fill = Path()
                if (drawing.strokes[index].role.isFill) scaledContours.forEach { fill.addPath(it.path) }
                Geometry(scaledContours, fill, scaledContours.sumOf { it.length.toDouble() }.toFloat())
            }
        }
    }

    /** Splits the segments at each move: a `PathMeasure` measures one contour at a time. */
    private fun contoursOf(segments: InkSegments): List<Path> {
        val result = ArrayList<Path>()
        var path: Path? = null
        var at = 0
        val p = segments.points
        for (command in segments.commands) {
            when (command) {
                InkSegments.MOVE -> {
                    path = Path().also { result.add(it) }
                    path.moveTo(p[at], p[at + 1]); at += 2
                }
                InkSegments.LINE -> { path?.lineTo(p[at], p[at + 1]); at += 2 }
                InkSegments.CUBIC -> { path?.cubicTo(p[at], p[at + 1], p[at + 2], p[at + 3], p[at + 4], p[at + 5]); at += 6 }
                InkSegments.CLOSE -> path?.close()
            }
        }
        return result
    }
}
