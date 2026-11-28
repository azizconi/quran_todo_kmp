package tj.app.quran_todo.hifz.backup

import tj.app.quran_todo.ui.bookmarks.Bookmark
import tj.app.quran_todo.ui.bookmarks.BookmarkStore
import tj.app.quran_todo.ui.platform.MemoryKeyValueStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class BackupBookmarksTest {
    private fun fileWith(settings: BackupSettings) = BackupFile(
        format = BackupFormat.NAME,
        formatVersion = BackupFormat.VERSION,
        appVersion = "2.0.1 (9)",
        exportedAt = 1_773_312_000_000,
        dbVersion = BackupFormat.DB_VERSION,
        hifz = BackupHifz(passages = emptyList(), hard = emptyList(), reviewLog = emptyList(), meta = emptyMap()),
        notes = emptyList(),
        settings = settings,
    )

    @Test
    fun bookmarksGoThroughTheFileAndComeBack() {
        val settings = BackupSettings(bookmarks = listOf(BackupBookmark(2, 255, 3_000L), BackupBookmark(36, 1, 2_000L)))
        val parse = BackupCodec.decode(BackupCodec.encode(fileWith(settings)))
        assertIs<BackupParse.Ok>(parse)
        assertEquals(settings.bookmarks, parse.backup.file.settings.bookmarks)
    }

    @Test
    fun anOldFileWithoutBookmarksStillLoads() {
        val old = """{"format":"quran-hifz-backup","formatVersion":1,"appVersion":"1.0.1 (6)","exportedAt":1773312000000,"dbVersion":11,
            |"hifz":{"passages":[],"hard":[],"reviewLog":[],"meta":{}},"notes":[],"settings":{"language":"ru"}}""".trimMargin()
        val parse = BackupCodec.decode(old)
        assertIs<BackupParse.Ok>(parse)
        assertTrue(parse.backup.file.settings.bookmarks.isEmpty())
        assertEquals("ru", parse.backup.file.settings.language)
    }

    @Test
    fun sanitizingDropsPlacesThatDoNotExistAndDoubles() {
        val settings = BackupSettings(
            bookmarks = listOf(BackupBookmark(2, 255, 1L), BackupBookmark(2, 255, 2L), BackupBookmark(115, 1, 3L), BackupBookmark(1, 8, 4L)),
        ).sanitized()
        assertEquals(listOf(BackupBookmark(2, 255, 1L)), settings.bookmarks)
    }

    @Test
    fun mergeKeepsBothListsOnceNewestFirstAndTheNewerDateOfAPlace() {
        val store = BookmarkStore(MemoryKeyValueStore(), nowMs = { 500L })
        store.toggle(2, 255)
        store.merge(listOf(Bookmark(2, 255, 900L), Bookmark(36, 1, 700L), Bookmark(999, 1, 1L)))
        assertEquals(listOf(Bookmark(2, 255, 900L), Bookmark(36, 1, 700L)), store.bookmarks.value)
    }

    @Test
    fun mergingNothingChangesNothing() {
        val store = BookmarkStore(MemoryKeyValueStore(), nowMs = { 500L })
        store.toggle(2, 255)
        store.merge(emptyList())
        assertEquals(listOf(Bookmark(2, 255, 500L)), store.bookmarks.value)
    }
}
