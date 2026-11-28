package tj.app.quran_todo.ui.feed

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.theme.QhTheme

/** Time the pen needs to draw the ribbon (motion №14). */
private const val DrawMillis = 450

/**
 * The bookmark ribbon (not a star: a flat ribbon with a notched end) drawn by a pen when it is set (motion №14): the outline is cut out of
 * the path with `PathMeasure.getSegment` while a value runs 0..1 in 450 ms, then the ribbon fills. Taking the bookmark off hides it at
 * once, without effect. Under «reduce motion» the finished ribbon fades in.
 *
 * Put it under `key(index)`: a ribbon that is already set when the ayah comes on screen stands there finished; only a change of
 * [bookmarked] inside one ayah draws.
 */
@Composable
internal fun BookmarkPen(
    bookmarked: Boolean,
    label: String,
    modifier: Modifier = Modifier,
    width: Dp = 26.dp,
    height: Dp = 38.dp,
    /** Raised by one to draw the ribbon again (a double tap on an ayah that is already saved). */
    replay: Int = 0,
) {
    val reduced = LocalReducedMotion.current
    val color = QhTheme.colors.primary
    val progress = remember { Animatable(if (bookmarked) 1f else 0f) }
    var seenReplay by remember { mutableIntStateOf(replay) }
    LaunchedEffect(bookmarked, reduced, replay) {
        val again = replay != seenReplay
        seenReplay = replay
        if (!bookmarked) {
            progress.snapTo(0f)
        } else if (progress.value < 1f || again) {
            if (reduced) {
                progress.animateTo(1f, tween(150))
            } else {
                progress.snapTo(0f)
                progress.animateTo(1f, tween(DrawMillis, easing = LinearOutSlowInEasing))
            }
        }
    }
    Canvas(modifier.size(width, height).semantics { contentDescription = if (bookmarked) label else "" }) {
        val t = progress.value
        if (t <= 0f) return@Canvas
        val inset = 2.dp.toPx()
        val w = size.width - 2 * inset
        val h = size.height - 2 * inset
        // The ribbon: the left edge down, the notch, the right edge up and the top back (the pen goes round once).
        val ribbon = Path().apply {
            moveTo(inset, inset)
            lineTo(inset, inset + h)
            lineTo(inset + w / 2f, inset + h * 0.74f)
            lineTo(inset + w, inset + h)
            lineTo(inset + w, inset)
            close()
        }
        val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        if (reduced) {
            drawPath(ribbon, color.copy(alpha = t))
            return@Canvas
        }
        val measure = PathMeasure().apply { setPath(ribbon, false) }
        val segment = Path()
        measure.getSegment(0f, measure.length * t, segment, true)
        drawPath(segment, color, style = stroke)
        val fill = ((t - 0.75f) / 0.25f).coerceIn(0f, 1f)
        if (fill > 0f) drawPath(ribbon, color.copy(alpha = fill))
    }
}
