package tj.app.quran_todo.ui.components

import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.haptics.LocalHaptics
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme
import tj.app.quran_todo.ui.undo.UndoState

/**
 * The one bar of "Undo" of a screen (phase 5, decision 10): a Material 3 snackbar at the bottom. It follows [state] (the state of a
 * [tj.app.quran_todo.ui.undo.PendingUndo]): a removal ([UndoState.Pending]) shows the line from [message] and the button [undoLabel];
 * when the state goes back to idle (the window ended, or "Undo" was tapped) the bar goes. The window itself is the business of the
 * `PendingUndo` (10 seconds, or until the next action with TalkBack), so the bar is shown without a time of its own.
 *
 * A light tick is felt when the bar appears (movement no. 29) and on the button. Put it where a `SnackbarHost` goes (the bottom of a
 * `Box`, or the `snackbarHost` of a scaffold) with the insets applied by the caller.
 */
@Composable
fun <T : Any> QhUndoHost(
    state: UndoState<T>,
    message: (T) -> String,
    undoLabel: String,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hostState = remember { SnackbarHostState() }
    val haptics = LocalHaptics.current
    val currentMessage by rememberUpdatedState(message)
    val currentOnUndo by rememberUpdatedState(onUndo)

    // One key per removal: a second removal replaces the bar instead of stacking behind it.
    val key: Any? = (state as? UndoState.Pending<T>)?.let { it.item to it.startedAtMs }
    LaunchedEffect(key) {
        val pending = state as? UndoState.Pending<T>
        if (pending == null) {
            hostState.currentSnackbarData?.dismiss()
            return@LaunchedEffect
        }
        haptics.perform(HapticKind.Tick)
        // "Undo" is done by the button itself (below), not by the result of this call: a press must never depend on this coroutine
        // still being alive when the result arrives (a new removal or a recomposition restarts the effect).
        hostState.showSnackbar(
            message = currentMessage(pending.item),
            actionLabel = undoLabel,
            withDismissAction = false,
            duration = SnackbarDuration.Indefinite,
        )
    }

    SnackbarHost(hostState, modifier.fillMaxWidth().padding(horizontal = QhSpacing.x4)) { data ->
        val colors = QhTheme.colors
        Snackbar(
            modifier = Modifier,
            action = {
                TextButton(
                    onClick = tracked("qh_undo_host_current_on_undo") {
                        haptics.perform(HapticKind.Tick)
                        currentOnUndo()
                        data.dismiss()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.bg),
                ) {
                    Text(data.visuals.actionLabel.orEmpty())
                }
            },
            containerColor = colors.ink,
            contentColor = colors.bg,
        ) {
            Text(data.visuals.message)
        }
    }
}
