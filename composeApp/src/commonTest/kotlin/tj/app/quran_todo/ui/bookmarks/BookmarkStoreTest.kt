package tj.app.quran_todo.ui.bookmarks

import tj.app.quran_todo.ui.platform.MemoryKeyValueStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BookmarkStoreTest {
    private class Clock(var now: Long = 1_000L) {
        fun tick(): Long = now.also { now += 10 }
    }

    private fun store(prefs: MemoryKeyValueStore = MemoryKeyValueStore(), clock: Clock = Clock()) = BookmarkStore(prefs, nowMs = clock::tick)

    @Test
    fun toggleSetsAndRemovesAndSaysWhichHappened() {
        val store = store()
        assertFalse(store.isBookmarked(2, 255))
        assertTrue(store.toggle(2, 255))
        assertTrue(store.isBookmarked(2, 255))
        assertFalse(store.toggle(2, 255))
        assertFalse(store.isBookmarked(2, 255))
        assertTrue(store.bookmarks.value.isEmpty())
    }

    @Test
    fun theNewestComesFirstAndItSurvivesARestart() {
        val prefs = MemoryKeyValueStore()
        val store = store(prefs)
        store.toggle(1, 1)
        store.toggle(2, 255)
        store.toggle(36, 1)
        assertEquals(listOf(36 to 1, 2 to 255, 1 to 1), store.bookmarks.value.map { it.surah to it.ayah })
        val again = store(prefs)
        assertEquals(store.bookmarks.value, again.bookmarks.value)
        assertEquals("36:1:1020,2:255:1010,1:1:1000", prefs.getString(BookmarkStore.KEY, null))
    }

    @Test
    fun theListStopsAtTwoThousand() {
        val prefs = MemoryKeyValueStore()
        val store = store(prefs)
        var added = 0
        outer@ for (surah in 1..114) {
            for (ayah in 1..tj.app.quran_todo.data.bundled.QuranFacts.ayahCount(surah)) {
                store.toggle(surah, ayah)
                if (++added == BookmarkStore.MAX + 5) break@outer
            }
        }
        assertEquals(BookmarkStore.MAX, store.bookmarks.value.size)
        // The oldest ones went; the last one added is on top.
        assertFalse(store.isBookmarked(1, 1))
        assertEquals(BookmarkStore.MAX, store(prefs).bookmarks.value.size)
    }

    @Test
    fun removeGivesTheBookmarkBackAndRestoreKeepsTheOrderByDate() {
        val store = store()
        store.toggle(1, 1)
        store.toggle(2, 2)
        store.toggle(3, 3)
        val removed = store.remove(2, 2)
        assertEquals(Bookmark(2, 2, 1010L), removed)
        assertEquals(listOf(3 to 3, 1 to 1), store.bookmarks.value.map { it.surah to it.ayah })
        assertNull(store.remove(2, 2))
        store.restore(removed!!)
        assertEquals(listOf(3 to 3, 2 to 2, 1 to 1), store.bookmarks.value.map { it.surah to it.ayah })
        // Restoring a bookmark that is there does not double it.
        store.restore(removed)
        assertEquals(3, store.bookmarks.value.size)
    }

    @Test
    fun aBrokenStringKeepsTheGoodPartsOnly() {
        val prefs = MemoryKeyValueStore()
        prefs.putString(BookmarkStore.KEY, "2:255:500,junk,3:x:1,:::,2:255:400,200:1:5,1:8:9,114:6:7,,5:1")
        val store = store(prefs)
        assertEquals(listOf(Bookmark(2, 255, 500L), Bookmark(114, 6, 7L)), store.bookmarks.value)
        assertTrue(store(MemoryKeyValueStore().apply { putString(BookmarkStore.KEY, "") }).bookmarks.value.isEmpty())
    }

    @Test
    fun aPlaceThatDoesNotExistIsNotBookmarked() {
        val store = store()
        assertFalse(store.toggle(115, 1))
        assertFalse(store.toggle(1, 8))
        assertTrue(store.bookmarks.value.isEmpty())
    }
}
