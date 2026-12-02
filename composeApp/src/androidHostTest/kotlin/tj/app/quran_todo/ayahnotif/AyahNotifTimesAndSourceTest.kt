package tj.app.quran_todo.ayahnotif

import kotlinx.coroutines.runBlocking
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.reminder.SeasonSync
import tj.app.quran_todo.data.BundledFiles
import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.data.translation.BundledTranslations
import tj.app.quran_todo.data.translation.TranslationCatalog
import tj.app.quran_todo.season.SeasonLink
import tj.app.quran_todo.season.SeasonNotice
import tj.app.quran_todo.season.SeasonNoticeTopic
import tj.app.quran_todo.season.SeasonNotifyKind
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** The wall-clock time of the ayah and season alarms on the days the clocks change, and the source of the text of the notification. */
class AyahNotifTimesAndSourceTest {
    private val berlin = ZoneId.of("Europe/Berlin")
    private val newYork = ZoneId.of("America/New_York")

    private fun expected(zone: ZoneId, date: LocalDate, hour: Int, minute: Int): Long =
        ZonedDateTime.of(date, LocalTime.of(hour, minute), zone).toInstant().toEpochMilli()

    // -- DST ------------------------------------------------------------------------------------------------------------------

    @Test
    fun theAyahAlarmKeepsTheHourOnTheDayTheClocksGoForwardAndBack() {
        // Berlin, 2026-03-29: 02:00 -> 03:00, the day has 23 hours. 07:30 must stay 07:30 on the wall clock.
        val spring = LocalDate.of(2026, 3, 29)
        assertEquals(expected(berlin, spring, 7, 30), AyahNotifSync.millisOf(spring.toEpochDay().toInt(), 7 * 60 + 30, berlin))
        // 2026-10-25: 03:00 -> 02:00, the day has 25 hours; 20:30 must stay 20:30.
        val autumn = LocalDate.of(2026, 10, 25)
        assertEquals(expected(berlin, autumn, 20, 30), AyahNotifSync.millisOf(autumn.toEpochDay().toInt(), 20 * 60 + 30, berlin))
        // New York, 2026-03-08.
        val ny = LocalDate.of(2026, 3, 8)
        assertEquals(expected(newYork, ny, 7, 30), AyahNotifSync.millisOf(ny.toEpochDay().toInt(), 7 * 60 + 30, newYork))
    }

    @Test
    fun theSeasonAlarmKeepsTheHourOnTheDayTheClocksChange() {
        fun notice(date: LocalDate, minute: Int) =
            SeasonNotice(date.toEpochDay().toInt(), minute, SeasonNotifyKind.FRIDAY, SeasonNoticeTopic.FRIDAY_KAHF, 0, SeasonLink.SEASON)
        val spring = LocalDate.of(2026, 3, 29)
        assertEquals(expected(berlin, spring, 8, 0), SeasonSync.triggerMillis(notice(spring, 8 * 60), berlin))
        val autumn = LocalDate.of(2026, 10, 25)
        assertEquals(expected(berlin, autumn, 18, 15), SeasonSync.triggerMillis(notice(autumn, 18 * 60 + 15), berlin))
        val plain = LocalDate.of(2026, 6, 1)
        assertEquals(expected(berlin, plain, 12, 0), SeasonSync.triggerMillis(notice(plain, 12 * 60), berlin))
    }

    // -- the source of the text ---------------------------------------------------------------------------------------------

    private val dir: File = BundledFiles.translationsDir()
    private val bundled = BundledTranslations(readBytes = { path ->
        File(dir, path.removePrefix(BundledTranslations.PATH_PREFIX)).readBytes()
    })

    /** A fake of Room: global ayah number -> text of a downloaded edition. */
    private class FakeStored(var rows: Map<Int, String>) : AyahNotifContent.StoredTexts {
        override suspend fun count(editionKey: String) = rows.size
        override suspend fun load(editionKey: String) = rows
    }

    @Test
    fun theDownloadedVersionWinsAndANewVersionDropsTheCache() = runBlocking {
        val language = AppLanguage.RU
        val edition = TranslationCatalog.defaultFor(language)
        val global = QuranFacts.firstAyahNumber(94) + 5 - 1 // 94:5
        val bundledPool = AyahNotifContent.pool(language, bundled, edition, versionTag = "1.0", stored = null)
        val bundledText = bundledPool.first { it.first.key == "94:5" }.second

        val stored = FakeStored(mapOf(global to "DOWNLOADED 94:5", global + 1 to "DOWNLOADED 94:6"))
        val downloaded = AyahNotifContent.pool(language, bundled, edition, versionTag = "1.0", stored = stored)
        assertEquals("DOWNLOADED 94:5 DOWNLOADED 94:6", downloaded.first { it.first.key == "94:5" }.second)
        assertNotEquals(bundledText, downloaded.first { it.first.key == "94:5" }.second)
        // Another place stays bundled.
        assertEquals(bundledPool.first { it.first.key == "94:7" }.second, downloaded.first { it.first.key == "94:7" }.second)

        // The same version and count: the cache answers (the same list).
        assertTrue(downloaded === AyahNotifContent.pool(language, bundled, edition, versionTag = "1.0", stored = stored))
        // A new download (other version, other count) is read again.
        stored.rows = mapOf(global to "NEWER 94:5", global + 1 to "NEWER 94:6", global + 2 to "x")
        val newer = AyahNotifContent.pool(language, bundled, edition, versionTag = "1.1", stored = stored)
        assertEquals("NEWER 94:5 NEWER 94:6", newer.first { it.first.key == "94:5" }.second)
        // Nothing stored: back to the bundled file.
        stored.rows = emptyMap()
        val back = AyahNotifContent.pool(language, bundled, edition, versionTag = "1.1", stored = stored)
        assertEquals(bundledText, back.first { it.first.key == "94:5" }.second)
    }

    @Test
    fun mergeTakesTheDownloadedTextOverTheBundledOne() {
        assertEquals(mapOf(1 to "b", 2 to "s"), AyahNotifContent.mergeTexts(mapOf(1 to "b", 2 to "b2"), mapOf(2 to "s")))
        assertEquals(mapOf(1 to "b"), AyahNotifContent.mergeTexts(mapOf(1 to "b"), mapOf(1 to " ")))
    }
}
