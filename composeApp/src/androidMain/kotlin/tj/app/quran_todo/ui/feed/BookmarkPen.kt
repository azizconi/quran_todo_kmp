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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.theme.QhTheme

/** Time the pen needs to draw the ribbon (motion №14). */
private const val DrawMillis = 450

/**
 * The answer to saving an ayah (motion №14): the bookmark ribbon (not a star: a flat ribbon with a notched end) is drawn by a pen —
 * the outline is cut out of the path with `PathMeasure.getSegment` while a value runs 0..1 in 450 ms — fills, stays a moment and fades.
 * It is only that answer: whether the ayah is saved is shown in one place, the «Сохранить» button of the bar. Taking the bookmark off
 * hides it at once. Under «reduce motion» the finished ribbon fades in and out.
 *
 * Put it under `key(index)`: an ayah that is already saved when it comes on screen shows nothing; only a save inside one ayah (or
 * [replay]) draws.
 */
@Composable
internal fun BookmarkPen(
    bookmarked: Boolean,
    @Suppress("UNUSED_PARAMETER") label: String,
    modifier: Modifier = Modifier,
    width: Dp = 26.dp,
    height: Dp = 38.dp,
    /** Raised by one to draw the ribbon again (a double tap on an ayah that is already saved). */
    replay: Int = 0,
) {
    val reduced = LocalReducedMotion.current
    val color = QhTheme.colors.primary
    val progress = remember { Animatable(0f) }
    val shown = remember { Animatable(0f) }
    var seenBookmarked by remember { mutableStateOf(bookmarked) }
    var seenReplay by remember { mutableIntStateOf(replay) }
    LaunchedEffect(bookmarked, replay) {
        val saved = bookmarked && !seenBookmarked
        val again = replay != seenReplay
        seenBookmarked = bookmarked
        seenReplay = replay
        if (!bookmarked) {
            shown.animateTo(0f, tween(150))
            progress.snapTo(0f)
            return@LaunchedEffect
        }
        if (!saved && !again) return@LaunchedEffect
        shown.snapTo(1f)
        if (reduced) {
            progress.snapTo(1f)
        } else {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(DrawMillis, easing = LinearOutSlowInEasing))
        }
        delay(if (reduced) 800L else 750L)
        shown.animateTo(0f, tween(350))
    }
    Canvas(modifier.size(width, height).graphicsLayer { alpha = shown.value }) {
        val t = progress.value
        if (t <= 0f || shown.value <= 0f) return@Canvas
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
