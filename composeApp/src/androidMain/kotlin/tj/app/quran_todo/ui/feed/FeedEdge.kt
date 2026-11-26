package tj.app.quran_todo.ui.feed

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.i18n.FeedCopy
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * The vertical khatm indicator at the right edge: a thin track, the part of the Quran that has been passed filled, a dot at the current
 * place; with a khatm plan the pages the plan has marked as read get a second, stronger fill. A press reports itself through
 * [onTouching] (the screen shows [FeedEdgeBubble]). No horizontal bar anywhere.
 */
@Composable
fun FeedEdge(ui: FeedUi, copy: FeedCopy, onTouching: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val colors = QhTheme.colors
    val label = buildString {
        append(copy.juz(ui.juz, ui.quranPercent))
        ui.planPercent?.let {
            append(", ")
            append(copy.plan(it))
        }
    }
    val track = colors.surfaceStrong
    val passed = colors.inkTertiary
    val planRead = colors.gold
    val dot = colors.primary
    val ring = colors.bg
    Canvas(
        modifier
            .width(EdgeTouchWidth)
            .fillMaxHeight()
            .semantics { contentDescription = label }
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    onTouching(true)
                    tryAwaitRelease()
                    onTouching(false)
                })
            },
    ) {
        val bar = TrackWidth.toPx()
        val x = (size.width - bar) / 2f
        val radius = CornerRadius(bar / 2f)
        val dotRadius = DotRadius.toPx()
        drawRoundRect(track, Offset(x, 0f), Size(bar, size.height), radius)
        val dotY = (size.height * ui.quranFraction).coerceIn(dotRadius, size.height - dotRadius)
        drawRoundRect(passed, Offset(x, 0f), Size(bar, dotY), radius)
        ui.planReadFraction?.let { read ->
            val height = size.height * read.coerceIn(0f, 1f)
            if (height > 0f) drawRoundRect(planRead, Offset(x, 0f), Size(bar, height.coerceAtLeast(bar)), radius)
        }
        val center = Offset(size.width / 2f, dotY)
        drawCircle(dot, dotRadius, center)
        drawCircle(ring, dotRadius, center, style = Stroke(width = 1.5.dp.toPx()))
    }
}

/** The one-line bubble of a press on [FeedEdge]: "Juz 3 · 7 %", and under it the line of the khatm plan when there is one. */
@Composable
fun FeedEdgeBubble(ui: FeedUi, copy: FeedCopy, modifier: Modifier = Modifier) {
    val colors = QhTheme.colors
    val type = QhTheme.type
    Box(
        modifier.background(colors.surface, QhTheme.shapes.sm),
        contentAlignment = Alignment.Center,
    ) {
        Column(Modifier.padding(horizontal = QhSpacing.x3, vertical = QhSpacing.x2)) {
            Text(text = copy.juz(ui.juz, ui.quranPercent), style = type.callout, color = colors.ink)
            ui.planPercent?.let { Text(text = copy.plan(it), style = type.label, color = colors.inkSecondary) }
        }
    }
}

private val EdgeTouchWidth = 28.dp
private val TrackWidth = 4.dp
private val DotRadius = 6.dp
