package tj.app.quran_todo.ui.undo

import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow
import tj.app.quran_todo.common.analytics.AnalyticsEvents
import tj.app.quran_todo.common.analytics.AnalyticsParams
import tj.app.quran_todo.common.analytics.AnalyticsValues
import tj.app.quran_todo.common.analytics.AppTelemetry
import tj.app.quran_todo.ui.components.QhUndoHost
import tj.app.quran_todo.ui.i18n.StateCopy
import tj.app.quran_todo.ui.i18n.rememberStateCopy
import tj.app.quran_todo.ui.theme.QhSpacing

/** True while TalkBack (or another touch-exploration service) is on: the bar of "Undo" then stays until the next action. */
@Composable
fun rememberScreenReaderOn(): Boolean {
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

/**
 * The one bar of "Undo" of a screen (movement no. 29): a [PendingUndo] with the analytics of the removal. [offer] says an item was
 * removed from the screen ([PendingUndo.offer] commits the one that waited); "Undo" calls [undo], which writes the item back.
 */
class UndoHandle<T : Any> internal constructor(private val kind: UndoKind, internal val pending: PendingUndo<T>) {
    val state: StateFlow<UndoState<T>> get() = pending.state

    /** [item] was just removed from its place by [source] (`edit`, `menu` or `sheet`). */
    fun offer(item: T, source: String = AnalyticsValues.SOURCE_EDIT) {
        AppTelemetry.logEvent(AnalyticsEvents.ITEM_DELETED, mapOf(AnalyticsParams.KIND to kind.analyticsName, AnalyticsParams.SOURCE to source))
        pending.offer(item)
    }

    fun undo() {
        if (pending.undo() != null) {
            AppTelemetry.logEvent(
                AnalyticsEvents.ITEM_RESTORED,
                mapOf(AnalyticsParams.KIND to kind.analyticsName, AnalyticsParams.SOURCE to AnalyticsValues.SOURCE_UNDO),
            )
        }
    }

    /** The next action of the screen: whatever waits is committed now. */
    fun commitNow() = pending.commitNow()
}

/**
 * Remembers an [UndoHandle] of [kind]. [onRestore] brings an item back; [onCommit] does the real deletion after the window (leave it
 * empty when the item was already deleted and only restoring is needed). The window follows TalkBack ([windowFor]); what waits is
 * committed when the screen is left.
 */
@Composable
fun <T : Any> rememberUndoHandle(
    kind: UndoKind,
    onCommit: suspend (T) -> Unit = {},
    onRestore: suspend (T) -> Unit,
): UndoHandle<T> {
    val scope = rememberCoroutineScope()
    val commit by rememberUpdatedState(onCommit)
    val restore by rememberUpdatedState(onRestore)
    val handle = remember(kind) {
        UndoHandle(kind, PendingUndo<T>(scope, { commit(it) }, { restore(it) }, clock = System::currentTimeMillis))
    }
    val screenReader = rememberScreenReaderOn()
    SideEffect { handle.pending.windowMs = windowFor(screenReader) }
    DisposableEffect(handle) { onDispose { handle.commitNow() } }
    return handle
}

/** The bar of "Undo" of [handle]: put it at the bottom of the screen's `Box` (`Modifier.align(Alignment.BottomCenter)`). */
@Composable
fun <T : Any> UndoBar(
    handle: UndoHandle<T>,
    kind: UndoKind,
    modifier: Modifier = Modifier,
    /** What was removed, by name ("Al-Nas", "1:7"): the bar then says "Bookmark deleted: 1:7". Null: the line of the kind alone. */
    itemName: (T) -> String? = { null },
    /** The space under the bar; by default the navigation bar and a little more (pass the padding of a bottom bar when there is one). */
    bottom: androidx.compose.ui.unit.Dp? = null,
) {
    val copy = rememberStateCopy()
    val state by handle.state.collectAsStateWithLifecycle()
    val navigationBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    QhUndoHost(
        state = state,
        message = { item -> copy.undoRemoved(kind, itemName(item)) },
        undoLabel = copy.undo,
        onUndo = handle::undo,
        modifier = modifier.padding(bottom = bottom ?: (navigationBottom + QhSpacing.x4)),
    )
}

/** The line of the bar: what was removed (the line of the [kind]) and, when [name] is known, which one ("Bookmark deleted: 1:7"). */
fun StateCopy.undoRemoved(kind: UndoKind, name: String?): String =
    name?.trim()?.takeIf { it.isNotEmpty() }?.let { "${undoRemoved(kind)}: $it" } ?: undoRemoved(kind)

/**
 * The motion of a row of a lazy list that is removed or brought back (movement no. 29): the rows below slide into the gap. Under
 * reduce motion the rows do not move, they only fade.
 */
@Composable
fun androidx.compose.foundation.lazy.LazyItemScope.undoRowMotion(): Modifier =
    if (tj.app.quran_todo.ui.motion.LocalReducedMotion.current) Modifier.animateItem(placementSpec = null) else Modifier.animateItem()
