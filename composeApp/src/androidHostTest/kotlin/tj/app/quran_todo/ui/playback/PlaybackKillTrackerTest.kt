package tj.app.quran_todo.ui.playback

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlaybackKillTrackerTest {
    private class MemoryStore : KillFlagStore {
        override var playingSince = 0L
        override var cardPending = false
        override var cardShown = 0
    }

    private val store = MemoryStore()
    private var clock = 1_000L

    /** A new process over the same store: the flags live on, the object does not. */
    private fun process() = PlaybackKillTracker(store, { clock })

    @Test
    fun soundSetsTheFlagWithTheTime() {
        val tracker = process()
        tracker.onSound(true)
        assertEquals(1_000L, store.playingSince)
        clock = 5_000L
        tracker.onSound(true)
        assertEquals(1_000L, store.playingSince, "the time of the start stays")
    }

    @Test
    fun aPauseAStopOrTheEndOfTheQueueClearsIt() {
        val tracker = process()
        tracker.onSound(true)
        tracker.onSound(false)
        assertEquals(0L, store.playingSince)
        assertFalse(process().onProcessStart())
        assertFalse(store.cardPending)
    }

    @Test
    fun aFlagFoundAtTheNextStartIsAKill() {
        process().onSound(true)
        // The process died here. The next one starts.
        val next = process()
        assertTrue(next.onProcessStart())
        assertTrue(store.cardPending)
        assertEquals(0L, store.playingSince)
        assertTrue(next.shouldShowCard(ignoringBatteryOptimizations = false))
    }

    @Test
    fun theSoundOfThisProcessIsNeverTakenForAKill() {
        val tracker = process()
        tracker.onProcessStart()
        tracker.onSound(true)
        // The service is created, the app is opened again: still the same process.
        assertFalse(tracker.onProcessStart())
        assertFalse(store.cardPending)
    }

    @Test
    fun noCardWhenTheAppIsAlreadyAllowedInTheBackground() {
        process().onSound(true)
        process().onProcessStart()
        assertFalse(process().shouldShowCard(ignoringBatteryOptimizations = true))
    }

    @Test
    fun theCardShowsAtMostTwiceInAll() {
        val tracker = process()
        repeat(2) {
            store.cardPending = true
            assertTrue(tracker.shouldShowCard(false))
            tracker.onCardShown()
        }
        store.cardPending = true
        assertFalse(tracker.shouldShowCard(false))
    }

    @Test
    fun anAnsweredCardWaitsForTheNextKill() {
        process().onSound(true)
        val tracker = process()
        tracker.onProcessStart()
        tracker.onCardShown()
        tracker.onCardAnswered()
        assertFalse(tracker.shouldShowCard(false))
        // Another kill later brings it back (the second of two).
        tracker.onSound(true)
        val next = process()
        assertTrue(next.onProcessStart())
        assertTrue(next.shouldShowCard(false))
    }
}
