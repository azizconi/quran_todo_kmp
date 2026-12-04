package tj.app.quran_todo.ui.adaptive

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch

/**
 * Keyboard of the main shell (a tablet or a fold with a keyboard): Ctrl+F asks for the search, Esc and Ctrl+[ go back.
 * A screen that has a search listens to [LocalSearchRequests] and focuses its field.
 */
val LocalSearchRequests = compositionLocalOf<SharedFlow<Unit>?> { null }

/** The source of [LocalSearchRequests] and the key handler that feeds it. Put the modifier on the root of the shell. */
class ShellKeys {
    private val searches = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val searchRequests: SharedFlow<Unit> get() = searches

    fun requestSearch() {
        searches.tryEmit(Unit)
    }
}

@Composable
fun Modifier.shellKeyboard(keys: ShellKeys): Modifier {
    val dispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    val scope = rememberCoroutineScope()
    return this.onPreviewKeyEvent { event ->
        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
        val command = event.isCtrlPressed || event.isMetaPressed
        when {
            command && event.key == Key.F -> {
                scope.launch { keys.requestSearch() }
                true
            }
            event.key == Key.Escape || (command && event.key == Key.LeftBracket) -> {
                dispatcher?.onBackPressed()
                dispatcher != null
            }
            else -> false
        }
    }
}
