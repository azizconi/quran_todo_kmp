package tj.app.quran_todo.ui.downloads

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import tj.app.quran_todo.ui.platform.MemoryKeyValueStore
import tj.app.quran_todo.ui.undo.UNDO_WINDOW_MS
import tj.app.quran_todo.ui.undo.UndoState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The deferred deletion of downloads and the "just finished" event of the view model (phase 5, decisions 9 and 11): the logic of
 * `DownloadsViewModel.deleteWithUndo` / `completed`, tested without the engine of downloads.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DownloadDeletionTest {
    private class Disk(val files: MutableSet<String> = mutableSetOf("ayah_78_1", "ayah_78_2", "ayah_78_3", "mushaf-page-3")) {
        val executed = mutableListOf<String>()
        fun execute(job: DownloadDeleteJob) {
            executed += job.rowId
            if (job.pages) job.pageNumbers.forEach { files -= PageKeys.of(it) } else files -= job.keys.toSet()
        }
    }

    private val surah = DownloadDeleteJob("surah-78-alafasy", "An-Naba", pages = false, keys = listOf("ayah_78_1", "ayah_78_2", "ayah_78_3"), pageNumbers = emptyList())
    private val page = DownloadDeleteJob("pages-juz-1", "Pages: juz 1", pages = true, keys = emptyList(), pageNumbers = listOf(3))

    private fun TestScope.deletion(disk: Disk, store: MemoryKeyValueStore = MemoryKeyValueStore(), windowMs: Long? = UNDO_WINDOW_MS) =
        DownloadDeletion(
            scope = this,
            store = DownloadsPrefs(store).pendingDeletes,
            executor = disk::execute,
            windowMs = windowMs,
        )

    // -- the files go only after the window ---------------------------------------------------------------------------

    @Test
    fun theRowIsHiddenAtOnceAndTheFilesStayOnTheDiskDuringTheWindow() = runTest {
        val disk = Disk()
        val d = deletion(disk)
        d.delete(surah)
        runCurrent()
        assertEquals(setOf("ayah_78_1", "ayah_78_2", "ayah_78_3"), d.hiddenKeys.value)
        assertIs<UndoState.Pending<DownloadDeleteJob>>(d.state.value)
        advanceTimeBy(9_000)
        runCurrent()
        assertTrue("ayah_78_1" in disk.files, "nothing is deleted from the disk yet")
        assertEquals(emptyList(), disk.executed)
    }

    @Test
    fun theFilesGoWhenTheWindowEnds() = runTest {
        val disk = Disk()
        val d = deletion(disk)
        d.delete(surah)
        advanceTimeBy(10_100)
        runCurrent()
        assertEquals(listOf("surah-78-alafasy"), disk.executed)
        assertFalse(disk.files.any { it.startsWith("ayah_78") })
        assertEquals(emptySet(), d.hiddenKeys.value)
        assertEquals(UndoState.Idle, d.state.value)
    }

    @Test
    fun undoKeepsTheFilesAndShowsTheRowAgain() = runTest {
        val disk = Disk()
        val store = MemoryKeyValueStore()
        val d = deletion(disk, store)
        d.delete(surah)
        advanceTimeBy(3_000)
        assertEquals("surah-78-alafasy", d.undo())
        runCurrent()
        assertEquals(emptySet(), d.hiddenKeys.value)
        advanceTimeBy(30_000)
        runCurrent()
        assertEquals(emptyList(), disk.executed)
        assertEquals(3, disk.files.count { it.startsWith("ayah_78") })
        // Nothing is left to do at the next start either.
        assertNull(DownloadsPrefs(store).pendingDeletes.read())
    }

    @Test
    fun theJobIsWrittenDownBeforeAnythingElse() = runTest {
        val store = MemoryKeyValueStore()
        val d = deletion(Disk(), store)
        d.delete(surah)
        val text = assertNotNull(DownloadsPrefs(store).pendingDeletes.read())
        assertTrue(text.contains("surah-78-alafasy") && text.contains("ayah_78_2"))
    }

    // -- a killed process ---------------------------------------------------------------------------------------------

    @Test
    fun aProcessKilledInTheWindowDeletesTheFilesAtTheNextStart() = runTest {
        val disk = Disk()
        val store = MemoryKeyValueStore()
        // The first process: the person deletes, then the process dies (the scope is simply never advanced).
        deletion(disk, store).delete(surah)
        assertEquals(emptyList(), disk.executed)
        // The next start: a new instance reads what was written down and does the deletion.
        val next = deletion(disk, store)
        next.runLeftovers()
        assertEquals(listOf("surah-78-alafasy"), disk.executed)
        assertFalse(disk.files.any { it.startsWith("ayah_78") })
        assertNull(DownloadsPrefs(store).pendingDeletes.read(), "the list is empty again")
        // A second start finds nothing and does nothing.
        deletion(disk, store).runLeftovers()
        assertEquals(1, disk.executed.size)
    }

    @Test
    fun pageDeletionsSurviveTheSameWay() = runTest {
        val disk = Disk()
        val store = MemoryKeyValueStore()
        deletion(disk, store).delete(page)
        deletion(disk, store).runLeftovers()
        assertEquals(listOf("pages-juz-1"), disk.executed)
        assertFalse("mushaf-page-3" in disk.files)
    }

    @Test
    fun theLeftoverOfTheWaitingDeletionIsNotDoneEarly() = runTest {
        val disk = Disk()
        val d = deletion(disk)
        d.delete(surah)
        d.runLeftovers()
        assertEquals(emptyList(), disk.executed, "the one in the window waits for the window")
    }

    @Test
    fun finishNowDeletesWhatWaitsWhenTheScreenIsGone() = runTest {
        val disk = Disk()
        val store = MemoryKeyValueStore()
        val d = deletion(disk, store)
        d.delete(surah)
        d.finishNow()
        assertEquals(listOf("surah-78-alafasy"), disk.executed)
        assertNull(DownloadsPrefs(store).pendingDeletes.read())
        assertEquals(emptySet(), d.hiddenKeys.value)
    }

    // -- one bar ----------------------------------------------------------------------------------------------------------

    @Test
    fun aSecondDeletionCommitsTheFirst() = runTest {
        val disk = Disk()
        val d = deletion(disk)
        d.delete(surah)
        advanceTimeBy(2_000)
        d.delete(page)
        runCurrent()
        assertEquals(listOf("surah-78-alafasy"), disk.executed)
        assertEquals(setOf("mushaf-page-3"), d.hiddenKeys.value)
        val state = d.state.value
        assertIs<UndoState.Pending<DownloadDeleteJob>>(state)
        assertEquals("pages-juz-1", state.item.rowId)
    }

    @Test
    fun withAScreenReaderTheFilesWaitForTheNextAction() = runTest {
        val disk = Disk()
        val d = deletion(disk, windowMs = null)
        d.delete(surah)
        advanceTimeBy(5 * 60_000)
        runCurrent()
        assertEquals(emptyList(), disk.executed)
        d.commitNow()
        runCurrent()
        assertEquals(listOf("surah-78-alafasy"), disk.executed)
    }

    @Test
    fun theWindowOfTheBarCanBeSwitchedForAScreenReader() = runTest {
        val d = deletion(Disk())
        d.windowMs = null
        d.delete(surah)
        val state = d.state.value
        assertIs<UndoState.Pending<DownloadDeleteJob>>(state)
        assertNull(state.windowMs)
    }

    // -- "just finished" ---------------------------------------------------------------------------------------------------

    @Test
    fun completedOnlyOnTheTransitionFromDownloadingToComplete() {
        val tracker = DownloadCompletionTracker()
        // The screen opens: one row is complete already, one is downloading.
        assertEquals(emptyList(), tracker.update(active = setOf("surah-78"), complete = setOf("surah-1")))
        // Still downloading.
        assertEquals(emptyList(), tracker.update(active = setOf("surah-78"), complete = emptySet()))
        // All the files are there but the queue still holds it: not yet.
        assertEquals(emptyList(), tracker.update(active = setOf("surah-78"), complete = setOf("surah-78", "surah-1")))
        // The queue lets go: this is the transition.
        assertEquals(listOf("surah-78"), tracker.update(active = emptySet(), complete = setOf("surah-78", "surah-1")))
        // Once only.
        assertEquals(emptyList(), tracker.update(active = emptySet(), complete = setOf("surah-78", "surah-1")))
    }

    @Test
    fun nothingForARowThatWasCompleteBeforeOrBecomesCompleteWithoutDownloading() {
        val tracker = DownloadCompletionTracker()
        assertEquals(emptyList(), tracker.update(active = emptySet(), complete = setOf("surah-1")))
        // A row that appears complete (a restored backup, a deleted-then-undone row) is not "just finished".
        assertEquals(emptyList(), tracker.update(active = emptySet(), complete = setOf("surah-1", "surah-2")))
    }

    @Test
    fun nothingForADownloadThatEndedIncomplete() {
        val tracker = DownloadCompletionTracker()
        tracker.update(active = setOf("surah-78"), complete = emptySet())
        // Cancelled or failed: the row is not active any more and not complete.
        assertEquals(emptyList(), tracker.update(active = emptySet(), complete = emptySet()))
    }

    @Test
    fun severalRowsCanFinishTogether() {
        val tracker = DownloadCompletionTracker()
        tracker.update(active = setOf("a", "b", "c"), complete = emptySet())
        assertEquals(setOf("a", "c"), tracker.update(active = setOf("b"), complete = setOf("a", "c")).toSet())
    }
}
