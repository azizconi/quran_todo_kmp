package tj.app.quran_todo.ui.undo

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The window for "Undo": 10 seconds (phase 5, decision 8). */
const val UNDO_WINDOW_MS = 10_000L

/**
 * The time a bar of "Undo" stays: [UNDO_WINDOW_MS], or null when a screen reader (VoiceOver, TalkBack) is on: the bar then stays
 * until the next action, because a screen reader cannot be expected to reach the button in 10 seconds.
 */
fun windowFor(screenReaderOn: Boolean): Long? = if (screenReaderOn) null else UNDO_WINDOW_MS

/** What was removed; each kind has a line of its own in [tj.app.quran_todo.ui.i18n.StateCopy.undoRemoved]. Also the `kind` of `item_deleted`. */
enum class UndoKind(val analyticsName: String) {
    BOOKMARK("bookmark"),
    NOTE("note"),
    CARD("card"),
    PLAN_SURAH("plan_surah"),
    DOWNLOAD("download"),
    TARAWIH_NIGHT("tarawih_night"),

    /** Bulk "I know it" (`hifz/known`): the bar says how many ayahs were marked (`KnownCopy.marked`), "Undo" calls `HifzRepository.restore`. */
    KNOWN_ADDED("known_added"),
}

/** What the bar of "Undo" shows. */
sealed interface UndoState<out T> {
    /** Nothing is waiting: no bar. */
    data object Idle : UndoState<Nothing>

    /**
     * [item] was removed [startedAtMs] (by the clock of the [PendingUndo]) and is still there to be brought back. [windowMs] is the time
     * the bar stays (null: until the next action).
     */
    data class Pending<T>(val item: T, val startedAtMs: Long, val windowMs: Long?) : UndoState<T>
}

/**
 * One removal that can still be taken back (movement no. 29): the row is gone from the screen at once; [onCommit] does the real
 * deletion after the window, and [onRestore] brings the row back when the person taps "Undo". A new removal commits the one that was
 * waiting (one bar per screen). [commitNow] is for "the next action" and for leaving the screen.
 *
 * [scope] runs the timer and the callbacks; [clock] is read only to stamp the state (both are injected so a test needs no real time).
 */
class PendingUndo<T : Any>(
    private val scope: CoroutineScope,
    private val onCommit: suspend (T) -> Unit,
    private val onRestore: suspend (T) -> Unit,
    /** The time the bar stays; null: until the next action (a screen reader is on). May be changed between removals. */
    var windowMs: Long? = UNDO_WINDOW_MS,
    private val clock: () -> Long = { 0L },
) {
    private val _state = MutableStateFlow<UndoState<T>>(UndoState.Idle)
    val state: StateFlow<UndoState<T>> = _state.asStateFlow()

    private var timer: Job? = null

    /** [item] was removed from the screen. The one that was waiting (if any) is committed now. */
    fun offer(item: T) {
        commitNow()
        val window = windowMs
        _state.value = UndoState.Pending(item, clock(), window)
        if (window != null) {
            timer = scope.launch {
                delay(window)
                commitPending()
            }
        }
    }

    /** The person tapped "Undo": the item is brought back and nothing is deleted. Returns it, or null when nothing was waiting. */
    fun undo(): T? {
        val pending = _state.value as? UndoState.Pending<T> ?: return null
        timer?.cancel()
        timer = null
        _state.value = UndoState.Idle
        scope.launch(start = CoroutineStart.UNDISPATCHED) { onRestore(pending.item) }
        return pending.item
    }

    /** The window is over for the one that waits (the next action, the screen is left): it is committed at once. */
    fun commitNow() {
        timer?.cancel()
        timer = null
        scope.launch(start = CoroutineStart.UNDISPATCHED) { commitPending() }
    }

    private suspend fun commitPending() {
        val pending = _state.value as? UndoState.Pending<T> ?: return
        // Idle first: a second call (the timer and a screen that is left) commits once.
        _state.value = UndoState.Idle
        try {
            // A deletion that has begun is finished: the next removal (commitNow cancels the timer that runs this) or a screen that is
            // left (its scope is cancelled) must not stop it half way, with the row back on the screen and the files gone or kept.
            withContext(NonCancellable) { onCommit(pending.item) }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // The deletion failed: the item stays removed from the screen and the owner of the data decides what remains.
        }
    }
}
