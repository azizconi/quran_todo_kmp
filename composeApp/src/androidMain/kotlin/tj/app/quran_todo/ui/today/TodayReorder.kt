package tj.app.quran_todo.ui.today

import tj.app.quran_todo.common.analytics.AnalyticsScreens
import tj.app.quran_todo.common.analytics.UiTelemetry
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import kotlinx.coroutines.delay
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.haptics.Haptics
import tj.app.quran_todo.ui.haptics.LocalHaptics
import tj.app.quran_todo.ui.motion.LocalReducedMotion

/**
 * The drag-to-reorder of the Today cards (motion 8). The order is changed on a local copy while a finger is down (each swap plays the
 * segment tick); the one move is written through the view model on drop. The dragged card is lifted by the caller (scale 1.03 and a
 * shadow) and follows the finger; the other cards slide with `animateItem()`.
 */
@Stable
internal class TodayReorderState(
    val listState: LazyListState,
    private val haptics: () -> Haptics,
    private val onCommit: (from: Int, to: Int) -> Unit,
) {
    /** The local order during and right after a drag, until the view model has caught up. */
    var working by mutableStateOf<List<TodayCardId>?>(null)
        private set

    var dragged by mutableStateOf<TodayCardId?>(null)
        private set

    private var startOffset = 0f
    private var accumulated by mutableFloatStateOf(0f)
    private var startIndex = -1

    fun order(cards: List<TodayCardId>): List<TodayCardId> = working ?: cards

    /** The view model published a new order: the local copy is done. */
    fun synced() {
        if (dragged == null) working = null
    }

    private fun info(id: TodayCardId) = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == id.key }

    fun begin(id: TodayCardId, cards: List<TodayCardId>) {
        val item = info(id) ?: return
        working = cards
        dragged = id
        startOffset = item.offset.toFloat()
        accumulated = 0f
        startIndex = cards.indexOf(id)
        haptics().perform(HapticKind.LongPress)
    }

    fun dragBy(delta: Float) {
        val id = dragged ?: return
        val order = working ?: return
        accumulated += delta
        val current = info(id) ?: return
        val center = startOffset + accumulated + current.size / 2f
        val target = listState.layoutInfo.visibleItemsInfo.firstOrNull { item ->
            item.key != id.key && order.any { it.key == item.key } && center >= item.offset && center <= item.offset + item.size
        } ?: return
        val from = order.indexOfFirst { it == id }
        val to = order.indexOfFirst { it.key == target.key }
        if (from < 0 || to < 0 || from == to) return
        working = TodayLayout.move(order, from, to)
        haptics().perform(HapticKind.Segment)
    }

    /** The finger left: writes the move. */
    fun end() {
        val id = dragged
        val order = working
        dragged = null
        accumulated = 0f
        if (id != null && order != null) {
            val to = order.indexOf(id)
            if (startIndex >= 0 && to >= 0 && to != startIndex) onCommit(startIndex, to) else working = null
        } else {
            working = null
        }
    }

    /** How far the dragged card is from the place the list gave it, so that it stays under the finger. */
    fun translationOf(id: TodayCardId): Float {
        if (dragged != id) return 0f
        val current = info(id) ?: return 0f
        return startOffset + accumulated - current.offset
    }

    /** While a card is held near an edge the list scrolls. */
    suspend fun autoScroll(topInsetPx: Float) {
        while (true) {
            val id = dragged
            val current = id?.let { info(it) }
            if (current != null) {
                val layout = listState.layoutInfo
                val center = startOffset + accumulated + current.size / 2f
                val top = layout.viewportStartOffset + topInsetPx + 24f
                val bottom = layout.viewportEndOffset - 120f
                when {
                    center < top -> listState.scrollBy(-16f)
                    center > bottom -> listState.scrollBy(16f)
                }
            }
            delay(16)
        }
    }
}

@Composable
internal fun rememberTodayReorder(
    listState: LazyListState,
    cards: List<TodayCardId>,
    onCommit: (from: Int, to: Int) -> Unit,
): TodayReorderState {
    val haptics = LocalHaptics.current
    val currentHaptics = rememberUpdatedState(haptics)
    val currentCommit = rememberUpdatedState(onCommit)
    val state = remember(listState) {
        TodayReorderState(listState, { currentHaptics.value }, { from, to -> currentCommit.value(from, to) })
    }
    LaunchedEffect(cards) { state.synced() }
    return state
}

/** A long press then a drag on this node (or, with [immediate], a plain drag: the visible handle) moves [id] in the list. Put it on the overlay of a card in the edit mode. */
internal fun Modifier.reorderHandle(
    state: TodayReorderState,
    id: TodayCardId,
    immediate: Boolean = false,
    cards: () -> List<TodayCardId>,
): Modifier =
    pointerInput(state, id, immediate) {
        val onDragStart: (Offset) -> Unit = {
            UiTelemetry.gesture(AnalyticsScreens.TAB_TODAY, UiTelemetry.Gestures.DRAG, "today_card_reorder")
            state.begin(id, cards())
        }
        val onDrag: (androidx.compose.ui.input.pointer.PointerInputChange, Offset) -> Unit = { change, amount ->
            change.consume()
            state.dragBy(amount.y)
        }
        if (immediate) {
            // The visible drag handle: a drag starts at once, no long press needed.
            detectDragGestures(onDragStart = onDragStart, onDrag = onDrag, onDragEnd = { state.end() }, onDragCancel = { state.end() })
        } else {
            detectDragGesturesAfterLongPress(onDragStart = onDragStart, onDrag = onDrag, onDragEnd = { state.end() }, onDragCancel = { state.end() })
        }
    }

/** The card wiggles by +-0.6 degrees (motion 7), each with its own phase. Nothing under reduced motion (the caller draws an outline). */
@Composable
internal fun Modifier.wiggle(enabled: Boolean, phase: Int): Modifier {
    if (!enabled || LocalReducedMotion.current) return this
    val transition = rememberInfiniteTransition(label = "wiggle")
    val angle by transition.animateFloat(
        initialValue = -0.6f,
        targetValue = 0.6f,
        animationSpec = infiniteRepeatable(
            // The mockup: two alternating periods (0.26 s and 0.30 s), each card with its own start.
            animation = tween(durationMillis = if (phase % 2 == 0) 260 else 300, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
            initialStartOffset = StartOffset((phase * 60) % 260),
        ),
        label = "wiggle-angle",
    )
    return graphicsLayer { rotationZ = angle }
}

/**
 * A long press (without a drag) calls [onLongPress] and takes the rest of the gesture so the card under it does not also get a tap. It
 * watches the initial pass and never consumes a gesture that turns into a scroll or a tap.
 */
internal fun Modifier.onLongPressMenu(enabled: Boolean, onLongPress: () -> Unit): Modifier =
    if (!enabled) this else pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val slop = viewConfiguration.touchSlop
            val fired = try {
                withTimeout(viewConfiguration.longPressTimeoutMillis) {
                    var ok = true
                    while (ok) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || change.changedToUp() || (change.position - down.position).getDistance() > slop) ok = false
                    }
                }
                false
            } catch (_: PointerEventTimeoutCancellationException) {
                true
            }
            if (fired) {
                UiTelemetry.gesture(AnalyticsScreens.TAB_TODAY, UiTelemetry.Gestures.LONG_PRESS, "today_card")
                onLongPress()
                // Take the rest of this touch so the card does not read it as a tap.
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    event.changes.forEach { it.consume() }
                    if (event.changes.all { it.changedToUp() || !it.pressed }) break
                }
            }
        }
    }
