package tj.app.quran_todo.ui.reading

import tj.app.quran_todo.ui.feed.FeedMath
import tj.app.quran_todo.ui.feed.UiFeedPrefs
import tj.app.quran_todo.ui.platform.MemoryKeyValueStore
import tj.app.quran_todo.ui.state.FakeLegacyReaderSettings
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.state.testUiPrefs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReadingPlaceTest {
    @Test
    fun lastReadWinsOverTheFeedIndex() {
        val place = ReadingPlaces.migrate(lastSurah = 2, lastAyah = 255, lastSurface = "pages", feedIndex = 10)
        assertEquals(ReadingPlace(2, 255, ReadingSurface.PAGES), place)
        // The old key had no surface: it was the text reader.
        assertEquals(ReadingSurface.TEXT, ReadingPlaces.migrate(2, 255, null, null)?.surface)
        assertEquals(ReadingSurface.TEXT, ReadingPlaces.migrate(2, 255, "nonsense", null)?.surface)
    }

    @Test
    fun theFeedIndexIsMigratedWhenThereIsNoLastRead() {
        val place = ReadingPlaces.migrate(null, null, null, FeedMath.indexOf(36, 1))
        assertEquals(ReadingPlace(36, 1, ReadingSurface.SCROLL), place)
        assertEquals(FeedMath.indexOf(36, 1), place?.feedIndex)
        // Half a pair of last_read is no place.
        assertEquals(ReadingSurface.SCROLL, ReadingPlaces.migrate(2, null, null, 5)?.surface)
    }

    @Test
    fun nothingStoredIsNoPlace() {
        assertNull(ReadingPlaces.migrate(null, null, null, null))
    }

    @Test
    fun aPlaceThatDoesNotExistIsClamped() {
        assertEquals(ReadingPlace(114, 6, ReadingSurface.TEXT), ReadingPlaces.clamp(500, 99, ReadingSurface.TEXT))
        assertEquals(ReadingPlace(1, 1, ReadingSurface.PAGES), ReadingPlaces.clamp(0, 0, ReadingSurface.PAGES))
        assertEquals(ReadingPlace(1, 7, ReadingSurface.SCROLL), ReadingPlaces.clamp(1, 8, ReadingSurface.SCROLL))
        assertEquals(ReadingPlace(2, 286, ReadingSurface.SCROLL), ReadingPlaces.clamp(2, 286, ReadingSurface.SCROLL))
    }

    @Test
    fun surfaceKeysRoundTrip() {
        ReadingSurface.entries.forEach { assertEquals(it, ReadingSurface.fromKey(it.key)) }
        assertNull(ReadingSurface.fromKey("book"))
        assertNull(ReadingSurface.fromKey(null))
    }

    @Test
    fun theThreeWaysToReadWriteOnePlace() {
        val prefs = testUiPrefs()
        val feed = UiFeedPrefs(prefs)
        assertNull(prefs.readingPlace.value)
        assertNull(feed.place())

        prefs.saveLastRead(2, 255) // the text reader
        assertEquals(ReadingPlace(2, 255, ReadingSurface.TEXT), prefs.readingPlace.value)
        assertEquals(255, prefs.lastReadPosition.value?.ayahInSurah)
        assertEquals(FeedMath.indexOf(2, 255), feed.place()?.feedIndex)

        prefs.saveReadingPlace(18, 10, ReadingSurface.PAGES) // the pages
        assertEquals(18 to 10, prefs.lastRead())
        assertEquals(ReadingPlace(18, 10, ReadingSurface.PAGES), feed.place())

        feed.savePlace(FeedMath.indexOf(36, 12)) // the feed
        assertEquals(ReadingPlace(36, 12, ReadingSurface.SCROLL), prefs.readingPlace.value)
        assertEquals(36, prefs.lastReadPosition.value?.surah)
        assertEquals(12, prefs.lastReadPosition.value?.ayahInSurah)
        assertEquals(36 to 12, prefs.lastRead())
    }

    @Test
    fun theFeedIndexOfAnOldInstallIsMigratedOnceAndNoLongerWritten() {
        val store = MemoryKeyValueStore()
        store.putInt(UiPrefs.KEY_FEED_INDEX, FeedMath.indexOf(2, 260))
        val first = testUiPrefs(store)
        assertEquals(ReadingPlace(2, 260, ReadingSurface.SCROLL), first.readingPlace.value)
        assertEquals(2 to 260, first.lastRead())

        // Another place is written by the text reader; the feed_index that is left behind does not come back.
        first.saveLastRead(3, 1)
        store.putInt(UiPrefs.KEY_FEED_INDEX, 0)
        val second = testUiPrefs(store)
        assertEquals(ReadingPlace(3, 1, ReadingSurface.TEXT), second.readingPlace.value)
        // Writing the place does not touch the old key.
        second.saveReadingPlace(9, 9, ReadingSurface.SCROLL)
        assertEquals(0, store.getInt(UiPrefs.KEY_FEED_INDEX, -1))
    }

    @Test
    fun onlyTheLegacyPlaybackLeavesTheReadingPlaceEmpty() {
        val prefs = testUiPrefs(legacy = FakeLegacyReaderSettings(playbackSurah = 18, playbackAyah = 77))
        assertNull(prefs.readingPlace.value)
        assertNull(prefs.lastRead())
        assertEquals(18, prefs.lastReadPosition.value?.surah)
        assertEquals(77, prefs.lastReadPosition.value?.legacyGlobalAyah)
        assertTrue(prefs.lastReadPosition.value?.ayahInSurah == null)
    }
}
