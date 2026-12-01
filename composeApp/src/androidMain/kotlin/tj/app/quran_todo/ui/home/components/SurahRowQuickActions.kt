package tj.app.quran_todo.ui.home.components

import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import tj.app.quran_todo.data.database.entity.todo.SurahTodoStatus
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.haptics.LocalHaptics
import tj.app.quran_todo.ui.home.SurahRowUi
import tj.app.quran_todo.ui.home.SurahTarget
import tj.app.quran_todo.ui.i18n.HomeCopy
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * What a swipe, a long press and the sheet of a surah row all do: one set of actions, several ways to reach it
 * (the same as on iOS). A status change asks the screen, which opens the sheet when memorized ayahs would be lost.
 */
@Immutable
internal class SurahQuickActions(
    val listen: () -> Unit,
    val togglePin: () -> Unit,
    val setStatus: (SurahTarget) -> Unit,
    val openSheet: () -> Unit,
)

/** One swipe action: its icon, colour and what it does. */
private class SwipeAction(val icon: ImageVector, val color: Color, val onColor: Color, val run: () -> Unit)

private fun SurahRowUi.target(): SurahTarget = when (status) {
    null -> SurahTarget.NotStarted
    SurahTodoStatus.LEARNING -> SurahTarget.Learning
    SurahTodoStatus.LEARNED -> SurahTarget.Known
}

/**
 * The swipe of a row, as on iOS: toward the end of the line - Listen, then (farther) Learning; toward the start - Pin, then Known.
 * Past a threshold a Step is felt and, when the finger lets go, the row runs that action. The row always springs back.
 */
@Composable
internal fun SurahSwipeRow(
    row: SurahRowUi,
    actions: SurahQuickActions?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    if (actions == null) {
        Box(modifier) { content() }
        return
    }
    val colors = QhTheme.colors
    val haptics = LocalHaptics.current
    val reduced = LocalReducedMotion.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val current = row.target()
    val currentActions by rememberUpdatedState(actions)

    val toEnd = remember(row.canOpen, current, colors) {
        buildList {
            if (row.canOpen) add(SwipeAction(Icons.Rounded.Headphones, colors.primary, colors.onPrimary) { currentActions.listen() })
            if (current != SurahTarget.Learning) {
                add(SwipeAction(Icons.Rounded.Contrast, colors.learning, Color.White) { currentActions.setStatus(SurahTarget.Learning) })
            }
        }
    }
    val toStart = remember(current, colors) {
        buildList {
            add(SwipeAction(Icons.Rounded.PushPin, colors.gold, Color.White) { currentActions.togglePin() })
            if (current != SurahTarget.Known) {
                add(SwipeAction(Icons.Rounded.CheckCircle, colors.learned, colors.onLearned) { currentActions.setStatus(SurahTarget.Known) })
            }
        }
    }

    val first = with(density) { FirstThreshold.toPx() }
    val second = with(density) { SecondThreshold.toPx() }
    val limit = second + with(density) { 28.dp.toPx() }
    val offset = remember { Animatable(0f) }
    // 0 = nothing yet, 1 = the first action, 2 = the second one.
    var zone by remember { mutableIntStateOf(0) }

    fun zoneOf(value: Float): Int {
        val list = if (value > 0f) toEnd else toStart
        val distance = abs(value)
        return when {
            list.size > 1 && distance >= second -> 2
            list.isNotEmpty() && distance >= first -> 1
            else -> 0
        }
    }

    Box(modifier) {
        val shown = offset.value
        if (shown != 0f) {
            val list = if (shown > 0f) toEnd else toStart
            val active = list.getOrNull(zone - 1)
            Box(
                Modifier
                    .matchParentSize()
                    .background(active?.color ?: colors.surfaceStrong)
                    .padding(horizontal = QhSpacing.screen),
                contentAlignment = if (shown > 0f) Alignment.CenterStart else Alignment.CenterEnd,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(QhSpacing.x4), verticalAlignment = Alignment.CenterVertically) {
                    list.forEachIndexed { index, action ->
                        Icon(
                            imageVector = action.icon,
                            contentDescription = null,
                            tint = (active?.onColor ?: colors.inkSecondary).copy(alpha = if (index == zone - 1) 1f else 0.45f),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        }
        Box(
            Modifier
                .offset { IntOffset(offset.value.roundToInt(), 0) }
                .then(if (shown != 0f) Modifier.background(colors.bg) else Modifier)
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        val sign = if (rtl) -1f else 1f
                        val target = (offset.value + delta * sign).coerceIn(
                            if (toStart.isEmpty()) 0f else -limit,
                            if (toEnd.isEmpty()) 0f else limit,
                        )
                        val next = zoneOf(target)
                        if (next > zone) haptics.perform(HapticKind.Step)
                        zone = next
                        scope.launch { offset.snapTo(target) }
                    },
                    onDragStopped = {
                        val picked = zoneOf(offset.value)
                        val list = if (offset.value > 0f) toEnd else toStart
                        zone = 0
                        scope.launch {
                            if (reduced) offset.snapTo(0f) else offset.animateTo(0f, QhMotion.snappy())
                        }
                        list.getOrNull(picked - 1)?.run?.invoke()
                    },
                ),
        ) { content() }
    }
}

/** The quick menu of a surah row (a long press), anchored at the row: the Material form of the iOS context menu. */
@Composable
internal fun SurahQuickMenu(
    expanded: Boolean,
    row: SurahRowUi,
    copy: HomeCopy,
    actions: SurahQuickActions,
    onDismiss: () -> Unit,
) {
    val current = row.target()
    val colors = QhTheme.colors
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        @Composable
        fun item(icon: ImageVector, label: String, enabled: Boolean = true, run: () -> Unit) {
            DropdownMenuItem(
                text = { Text(label, style = QhTheme.type.body, color = colors.ink) },
                leadingIcon = { Icon(icon, contentDescription = null, tint = colors.inkSecondary) },
                enabled = enabled,
                onClick = tracked("item_dismiss") {
                    onDismiss()
                    run()
                },
            )
        }
        item(Icons.Rounded.Headphones, copy.listenSurah, enabled = row.canOpen) { actions.listen() }
        item(Icons.Rounded.PushPin, if (row.isPinned) copy.unpin else copy.pin) { actions.togglePin() }
        if (current != SurahTarget.Learning) item(Icons.Rounded.Contrast, copy.sheetLearning) { actions.setStatus(SurahTarget.Learning) }
        if (current != SurahTarget.Known) item(Icons.Rounded.CheckCircle, copy.sheetKnown) { actions.setStatus(SurahTarget.Known) }
        if (current != SurahTarget.NotStarted) {
            item(Icons.Rounded.RadioButtonUnchecked, copy.statusNotStarted) { actions.setStatus(SurahTarget.NotStarted) }
        }
        item(Icons.Rounded.Tune, copy.sheetStatus) { actions.openSheet() }
    }
}

private val FirstThreshold = 72.dp
private val SecondThreshold = 168.dp
