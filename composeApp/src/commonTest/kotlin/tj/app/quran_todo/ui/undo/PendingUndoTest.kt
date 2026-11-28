package tj.app.quran_todo.ui.undo

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class PendingUndoTest {
    private class Log {
        val committed = mutableListOf<String>()
        val restored = mutableListOf<String>()
    }

    private fun TestScope.undoWindow(log: Log, windowMs: Long? = UNDO_WINDOW_MS, fail: Boolean = false) = PendingUndo<String>(
        scope = this,
        onCommit = { item ->
            if (fail) error("disk full")
            log.committed += item
        },
        onRestore = { item -> log.restored += item },
        windowMs = windowMs,
        clock = { currentTime },
    )

    @Test
    fun theWindowIsTenSecondsAndShorterWithoutAScreenReader() {
        assertEquals(10_000L, UNDO_WINDOW_MS)
        assertEquals(10_000L, windowFor(screenReaderOn = false))
        assertNull(windowFor(screenReaderOn = true))
    }

    @Test
    fun offerShowsTheBarAndNothingIsCommittedYet() = runTest {
        val log = Log()
        val undo = undoWindow(log)
        undo.offer("bookmark 2:255")
        runCurrent()
        val state = undo.state.value
        assertIs<UndoState.Pending<String>>(state)
        assertEquals("bookmark 2:255", state.item)
        assertEquals(0L, state.startedAtMs)
        assertEquals(10_000L, state.windowMs)
        assertEquals(emptyList(), log.committed)
    }

    @Test
    fun theItemIsCommittedWhenTheWindowEnds() = runTest {
        val log = Log()
        val undo = undoWindow(log)
        undo.offer("a")
        advanceTimeBy(9_999)
        runCurrent()
        assertEquals(emptyList(), log.committed)
        advanceTimeBy(2)
        runCurrent()
        assertEquals(listOf("a"), log.committed)
        assertEquals(UndoState.Idle, undo.state.value)
        assertEquals(emptyList(), log.restored)
    }

    @Test
    fun undoBringsItBackAndNeverCommits() = runTest {
        val log = Log()
        val undo = undoWindow(log)
        undo.offer("a")
        advanceTimeBy(4_000)
        assertEquals("a", undo.undo())
        runCurrent()
        assertEquals(UndoState.Idle, undo.state.value)
        assertEquals(listOf("a"), log.restored)
        advanceTimeBy(20_000)
        runCurrent()
        assertEquals(emptyList(), log.committed)
    }

    @Test
    fun undoWithNothingWaitingDoesNothing() = runTest {
        val log = Log()
        val undo = undoWindow(log)
        assertNull(undo.undo())
        runCurrent()
        assertEquals(emptyList(), log.restored)
    }

    @Test
    fun aSecondRemovalCommitsTheFirstAtOnce() = runTest {
        val log = Log()
        val undo = undoWindow(log)
        undo.offer("a")
        advanceTimeBy(3_000)
        undo.offer("b")
        runCurrent()
        assertEquals(listOf("a"), log.committed)
        val state = undo.state.value
        assertIs<UndoState.Pending<String>>(state)
        assertEquals("b", state.item)
        assertEquals(3_000L, state.startedAtMs)
        // The old timer is gone: "b" gets its own full window.
        advanceTimeBy(9_000)
        runCurrent()
        assertEquals(listOf("a"), log.committed)
        advanceTimeBy(1_100)
        runCurrent()
        assertEquals(listOf("a", "b"), log.committed)
    }

    @Test
    fun commitNowIsTheNextActionOrLeavingTheScreen() = runTest {
        val log = Log()
        val undo = undoWindow(log)
        undo.offer("a")
        undo.commitNow()
        runCurrent()
        assertEquals(listOf("a"), log.committed)
        assertEquals(UndoState.Idle, undo.state.value)
        // Twice (and the timer after it) commits once.
        undo.commitNow()
        advanceTimeBy(20_000)
        runCurrent()
        assertEquals(listOf("a"), log.committed)
    }

    @Test
    fun withAScreenReaderTheBarStaysUntilTheNextAction() = runTest {
        val log = Log()
        val undo = undoWindow(log, windowMs = windowFor(screenReaderOn = true))
        undo.offer("a")
        advanceTimeBy(10 * 60_000)
        runCurrent()
        val state = undo.state.value
        assertIs<UndoState.Pending<String>>(state)
        assertNull(state.windowMs)
        assertEquals(emptyList(), log.committed)
        // The next removal (the next action) commits it.
        undo.offer("b")
        runCurrent()
        assertEquals(listOf("a"), log.committed)
    }

    @Test
    fun theWindowCanChangeBetweenRemovals() = runTest {
        val log = Log()
        val undo = undoWindow(log)
        undo.windowMs = 2_000
        undo.offer("a")
        advanceTimeBy(2_100)
        runCurrent()
        assertEquals(listOf("a"), log.committed)
    }

    @Test
    fun aFailedCommitIsNotAnExceptionOfTheScreen() = runTest {
        val log = Log()
        val undo = undoWindow(log, fail = true)
        undo.offer("a")
        advanceTimeBy(11_000)
        runCurrent()
        assertEquals(UndoState.Idle, undo.state.value)
        assertEquals(emptyList(), log.committed)
    }
}
