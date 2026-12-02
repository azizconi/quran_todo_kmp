package tj.app.quran_todo.ui.reader.components

import android.content.Context
import android.os.SystemClock
import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.haptics.LocalHaptics
import tj.app.quran_todo.ui.i18n.ReadingCopy
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.reader.ScrubTick
import tj.app.quran_todo.ui.reader.SurahScrubber
import tj.app.quran_todo.ui.theme.QhTheme
import kotlin.math.roundToInt

private val TrackWidth = 28.dp
private val ThumbHeight = 36.dp
private val ThumbWidth = 6.dp

/**
 * The scrubber along a surah (the text views): a thin track on the edge with a thumb at the ayah on the reading line. Dragging the
 * thumb carries the list with it, a bubble «Аят · стр. · джуз» follows the finger (motion №16) and each ayah ticks as a selection, a
 * juz harder; ticks come no faster than [SurahScrubber.TICK_MIN_INTERVAL_MS]. Only a touch that starts on the thumb is taken, so the
 * list still scrolls under the rest of the edge. TalkBack gets a progress bar it can adjust.
 *
 * [onSeek] moves the list to an ayah (1-based) while dragging; [onJumped] is told once, when the finger lifts, where the drag began
 * and where it ended (for the chip «Назад к стр. N»).
 */
@Composable
fun SurahScrubberBar(
    surah: Int,
    ayahCount: Int,
    currentAyah: () -> Int,
    copy: ReadingCopy,
    onSeek: (Int) -> Unit,
    onJumped: (from: Int, to: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (ayahCount < 2) return
    val colors = QhTheme.colors
    val haptics = LocalHaptics.current
    val reduced = LocalReducedMotion.current
    val density = LocalDensity.current
    val thumbHeightPx = with(density) { ThumbHeight.toPx() }
    val grabPx = with(density) { 28.dp.toPx() }
    var heightPx by remember { mutableIntStateOf(0) }
    var dragging by remember { mutableStateOf(false) }
    var dragAyah by remember { mutableIntStateOf(1) }
    var lastTickAt by remember { mutableFloatStateOf(0f) }
    val latestCurrent by rememberUpdatedState(currentAyah)
    val latestSeek by rememberUpdatedState(onSeek)
    val latestJumped by rememberUpdatedState(onJumped)
    val marks = remember(surah) { SurahScrubber.juzMarks(surah) }

    val shownAyah = if (dragging) dragAyah else currentAyah().coerceIn(1, ayahCount)
    val fraction = SurahScrubber.fractionOf(shownAyah, ayahCount)
    val travel = (heightPx - thumbHeightPx).coerceAtLeast(1f)
    val targetY = fraction * travel
    val thumbY by animateFloatAsState(
        targetValue = targetY,
        animationSpec = if (reduced || dragging) tween(0) else QhMotion.snappy(),
        label = "scrubber-thumb",
    )
    val idleAlpha by animateFloatAsState(if (dragging) 1f else 0.55f, tween(QhMotion.Short), label = "scrubber-alpha")

    Box(modifier.fillMaxHeight()) {
    Box(
        Modifier
            .align(Alignment.CenterEnd)
            .width(TrackWidth)
            .fillMaxHeight()
            .onSizeChanged { heightPx = it.height }
            .semantics {
                contentDescription = copy.scrubBubble(SurahScrubber.bubble(surah, shownAyah))
                progressBarRangeInfo = ProgressBarRangeInfo(shownAyah.toFloat(), 1f..ayahCount.toFloat(), ayahCount - 2)
                setProgress { target ->
                    val ayah = target.roundToInt().coerceIn(1, ayahCount)
                    latestSeek(ayah)
                    true
                }
            }
            .pointerInput(surah, ayahCount, heightPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val usable = (size.height - thumbHeightPx).coerceAtLeast(1f)
                    val currentY = SurahScrubber.fractionOf(latestCurrent().coerceIn(1, ayahCount), ayahCount) * usable + thumbHeightPx / 2f
                    if (kotlin.math.abs(down.position.y - currentY) > grabPx) return@awaitEachGesture
                    down.consume()
                    val from = latestCurrent().coerceIn(1, ayahCount)
                    var previous = from
                    dragging = true
                    dragAyah = from
                    lastTickAt = 0f
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: break
                            val y = ((change.position.y - thumbHeightPx / 2f) / usable).coerceIn(0f, 1f)
                            val ayah = SurahScrubber.ayahAt(y, ayahCount)
                            if (ayah != previous) {
                                val now = SystemClock.uptimeMillis().toFloat()
                                val tick = SurahScrubber.tick(surah, previous, ayah)
                                if (now - lastTickAt >= SurahScrubber.TICK_MIN_INTERVAL_MS || tick == ScrubTick.JUZ) {
                                    lastTickAt = now
                                    when (tick) {
                                        ScrubTick.JUZ -> haptics.perform(HapticKind.Tick)
                                        ScrubTick.AYAH -> haptics.perform(HapticKind.Segment)
                                        ScrubTick.NONE -> Unit
                                    }
                                }
                                previous = ayah
                                dragAyah = ayah
                                latestSeek(ayah)
                            }
                            change.consume()
                            if (!change.pressed) break
                        }
                    } finally {
                        dragging = false
                        if (previous != from) latestJumped(from, previous)
                    }
                }
            },
    ) {
        Canvas(Modifier.fillMaxHeight().width(TrackWidth)) {
            val trackX = size.width - 5.dp.toPx()
            drawLine(
                color = colors.hairline,
                start = Offset(trackX, thumbHeightPx / 2f),
                end = Offset(trackX, size.height - thumbHeightPx / 2f),
                strokeWidth = 2.dp.toPx(),
            )
            val usable = (size.height - thumbHeightPx).coerceAtLeast(1f)
            for (mark in marks) {
                val y = mark * usable + thumbHeightPx / 2f
                drawLine(
                    color = colors.inkTertiary,
                    start = Offset(trackX - 5.dp.toPx(), y),
                    end = Offset(trackX + 1.dp.toPx(), y),
                    strokeWidth = 1.5.dp.toPx(),
                )
            }
            drawRoundRect(
                color = colors.primary.copy(alpha = idleAlpha),
                topLeft = Offset(trackX - ThumbWidth.toPx() / 2f + 1.dp.toPx(), thumbY),
                size = Size(ThumbWidth.toPx(), thumbHeightPx),
                cornerRadius = CornerRadius(ThumbWidth.toPx() / 2f),
            )
        }
    }
        // The bubble sits to the left of the thumb and follows it with the same spring (without it under reduced motion).
        AnimatedVisibility(
            visible = dragging,
            modifier = Modifier.align(Alignment.TopEnd).offset { IntOffset(-with(density) { (TrackWidth + 8.dp).roundToPx() }, (thumbY - with(density) { 2.dp.toPx() }).roundToInt()) },
            enter = if (reduced) fadeIn(tween(150)) else fadeIn(tween(120)) + scaleIn(QhMotion.snappy(), initialScale = 0.9f),
            exit = if (reduced) fadeOut(tween(150)) else fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.9f),
        ) {
            ScrubBubbleView(text = copy.scrubBubble(SurahScrubber.bubble(surah, dragAyah)))
        }
    }
}

@Composable
private fun ScrubBubbleView(text: String) {
    val colors = QhTheme.colors
    Box(
        Modifier
            .background(colors.ink, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(text = text, style = QhTheme.type.label, color = colors.bg, maxLines = 1, softWrap = false)
    }
}

/** True while TalkBack (or another screen reader that explores by touch) is on; the header of the reader then stays on screen. */
@Composable
fun rememberTouchExploration(): Boolean {
    val context = LocalContext.current
    val manager = remember(context) { context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager }
    var on by remember(manager) { mutableStateOf(manager?.isTouchExplorationEnabled == true) }
    DisposableEffect(manager) {
        val listener = AccessibilityManager.TouchExplorationStateChangeListener { on = it }
        manager?.addTouchExplorationStateChangeListener(listener)
        onDispose { manager?.removeTouchExplorationStateChangeListener(listener) }
    }
    return on
}
