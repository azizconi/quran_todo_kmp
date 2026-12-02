package tj.app.quran_todo.common.analytics

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import tj.app.quran_todo.common.audio.RepeatMode
import tj.app.quran_todo.common.mushaf.MushafPages
import tj.app.quran_todo.ui.playback.SleepTimer
import tj.app.quran_todo.ui.reader.telemetryValue

class ReadingTelemetryTest {
    private class Clock(var ms: Long = 0L) {
        val now: () -> Long = { ms }
    }

    private fun tracker(clock: Clock, mode: String = AnalyticsValues.MODE_SCROLL) = ReadingSessionTracker(mode, clock.now)

    // -- Buckets ------------------------------------------------------------------------------------------------

    @Test
    fun durationBucketsHaveTheirBoundaries() {
        assertEquals("le1m", ReadingTelemetry.durationBucket(3))
        assertEquals("le1m", ReadingTelemetry.durationBucket(60))
        assertEquals("le5m", ReadingTelemetry.durationBucket(61))
        assertEquals("le5m", ReadingTelemetry.durationBucket(300))
        assertEquals("le15m", ReadingTelemetry.durationBucket(301))
        assertEquals("le15m", ReadingTelemetry.durationBucket(900))
        assertEquals("gt15m", ReadingTelemetry.durationBucket(901))
        assertEquals("gt15m", ReadingTelemetry.durationBucket(3 * 3600))
    }

    @Test
    fun ayahBucketsHaveTheirBoundaries() {
        assertEquals("le5", ReadingTelemetry.ayahsBucket(1))
        assertEquals("le5", ReadingTelemetry.ayahsBucket(5))
        assertEquals("le20", ReadingTelemetry.ayahsBucket(6))
        assertEquals("le20", ReadingTelemetry.ayahsBucket(20))
        assertEquals("le50", ReadingTelemetry.ayahsBucket(21))
        assertEquals("le50", ReadingTelemetry.ayahsBucket(50))
        assertEquals("gt50", ReadingTelemetry.ayahsBucket(51))
    }

    @Test
    fun everyBucketIsInTheClosedList() {
        val known = AnalyticsValues.all.toSet()
        for (seconds in listOf(3L, 61L, 301L, 901L)) assertTrue(ReadingTelemetry.durationBucket(seconds) in known)
        for (count in listOf(1, 6, 21, 51)) assertTrue(ReadingTelemetry.ayahsBucket(count) in known)
    }

    // -- Values of options --------------------------------------------------------------------------------------

    @Test
    fun speedIsWrittenWithoutTrailingZeros() {
        assertEquals("0.75", ReadingTelemetry.speedValue(0.75f))
        assertEquals("1", ReadingTelemetry.speedValue(1f))
        assertEquals("1.25", ReadingTelemetry.speedValue(1.25f))
        assertEquals("1.5", ReadingTelemetry.speedValue(1.5f))
        assertEquals("2", ReadingTelemetry.speedValue(2f))
        assertEquals("0.5", ReadingTelemetry.speedValue(0.5f))
    }

    @Test
    fun repeatCountEchoSleepAndSwitchesUseSmallValues() {
        assertEquals("3", ReadingTelemetry.repeatCountValue(3))
        assertEquals("forever", ReadingTelemetry.repeatCountValue(-1))
        assertEquals("off", ReadingTelemetry.echoValue(0))
        assertEquals("2", ReadingTelemetry.echoValue(2))
        assertEquals("on", ReadingTelemetry.onOff(true))
        assertEquals("off", ReadingTelemetry.onOff(false))
        assertEquals("off", ReadingTelemetry.sleepValue(minutes = null, endOfSurah = false))
        assertEquals("end_of_surah", ReadingTelemetry.sleepValue(minutes = null, endOfSurah = true))
        assertEquals("15", ReadingTelemetry.sleepValue(minutes = 15, endOfSurah = false))
        assertEquals("off", ReadingTelemetry.sleepValue(minutes = 0, endOfSurah = false))
    }

    @Test
    fun theTypesOfThePlayerMapToTheirValues() {
        assertEquals("none", RepeatMode.None.telemetryValue())
        assertEquals("ayah", RepeatMode.Ayah.telemetryValue())
        assertEquals("passage", RepeatMode.Passage.telemetryValue())
        assertEquals("off", SleepTimer.Off.telemetryValue())
        assertEquals("end_of_surah", SleepTimer.EndOfSurah.telemetryValue())
        assertEquals("30", SleepTimer.Minutes(30).telemetryValue())
        val known = AnalyticsValues.all.toSet()
        for (mode in RepeatMode.entries) assertTrue(mode.telemetryValue() in known)
    }

    @Test
    fun gotoKindIsSurahForAnotherSurahFromItsStartAndAyahForTheRest() {
        assertEquals("surah", ReadingTelemetry.gotoKind(currentSurah = 2, targetSurah = 67, targetAyah = 1))
        assertEquals("ayah", ReadingTelemetry.gotoKind(currentSurah = 2, targetSurah = 2, targetAyah = 255))
        assertEquals("ayah", ReadingTelemetry.gotoKind(currentSurah = 2, targetSurah = 2, targetAyah = 1))
        assertEquals("ayah", ReadingTelemetry.gotoKind(currentSurah = 2, targetSurah = 3, targetAyah = 14))
    }

    // -- The visit ----------------------------------------------------------------------------------------------

    @Test
    fun aVisitUnderThreeSecondsSendsNothing() {
        val clock = Clock()
        val visit = tracker(clock)
        visit.markAyah(1)
        clock.ms = 2_999
        assertNull(visit.finish())
    }

    @Test
    fun aVisitOfThreeSecondsOrMoreSendsTheFourParameters() {
        val clock = Clock()
        val visit = tracker(clock, AnalyticsValues.MODE_BOOK)
        for (ayah in 1..7) visit.markAyah(ayah)
        visit.onAudioPlayed()
        clock.ms = 125_000
        val params = assertNotNull(visit.finish())
        assertEquals(
            mapOf(
                "reading_mode" to "book", "duration_bucket" to "le5m", "ayahs_bucket" to "le20", "played_audio" to "yes",
                "duration_sec" to "125", "surah" to "1",
            ),
            params,
        )
    }

    @Test
    fun theSurahsOfAVisitAreCountedMostAyahsFirst() {
        val clock = Clock()
        val visit = tracker(clock)
        visit.markAyahs(1, 7) // Al-Fatiha, 7 ayahs
        visit.markAyahs(8, 30) // Al-Baqara 1..23
        assertEquals(listOf(2 to 23, 1 to 7), visit.topSurahs())
        assertEquals(114, ReadingSessionTracker.surahOfGlobal(6236))
        assertEquals(2, ReadingSessionTracker.surahOfGlobal(8))
    }

    @Test
    fun theTimeOfAScreenInTheBackgroundDoesNotCount() {
        val clock = Clock()
        val visit = tracker(clock)
        visit.markAyah(1)
        clock.ms = 10_000
        visit.onBackground()
        // Under another screen (or the app in the background) for an hour.
        clock.ms = 10_000 + 3_600_000
        visit.onForeground()
        clock.ms += 20_000
        val params = assertNotNull(visit.finish())
        assertEquals("le1m", params.getValue("duration_bucket"))
        assertEquals(30L, visit.shownSeconds())
    }

    @Test
    fun aRotationDoesNotEndOrDoubleTheVisit() {
        val clock = Clock()
        val visit = tracker(clock)
        visit.markAyah(1)
        clock.ms = 5_000
        // The activity is recreated: pause, resume (twice resume is harmless), the view model and its tracker stay.
        visit.onBackground()
        visit.onForeground()
        visit.onForeground()
        clock.ms = 9_000
        assertEquals(9L, visit.shownSeconds())
        assertNotNull(visit.finish())
    }

    @Test
    fun theEventIsSentOnceNoMatterHowOftenTheExitIsReported() {
        val clock = Clock()
        val visit = tracker(clock)
        clock.ms = 30_000
        assertNotNull(visit.finish())
        assertNull(visit.finish())
        // Coming back after the exit does not start a second visit.
        visit.onForeground()
        clock.ms = 90_000
        assertNull(visit.finish())
    }

    @Test
    fun ayahsAreCountedOnceEachAndOnlyRealOnes() {
        val clock = Clock()
        val visit = tracker(clock)
        visit.markAyah(1)
        visit.markAyah(1)
        visit.markAyah(0)
        visit.markAyah(ReadingSessionTracker.TotalAyahs + 1)
        visit.markAyah(ReadingSessionTracker.TotalAyahs)
        assertEquals(2, visit.ayahsSeen)
        visit.markAyahs(10, 14)
        assertEquals(7, visit.ayahsSeen)
        visit.markAyahs(12, 16)
        assertEquals(9, visit.ayahsSeen)
    }

    @Test
    fun withoutAnAyahTheParameterIsLeftOutAndAudioIsNo() {
        val clock = Clock()
        val visit = tracker(clock)
        clock.ms = 61_000
        val params = assertNotNull(visit.finish())
        assertFalse("ayahs_bucket" in params)
        assertEquals("no", params.getValue("played_audio"))
        assertEquals("scroll", params.getValue("reading_mode"))
    }

    @Test
    fun theParametersOfTheEventAreTheOnesTheCatalogDeclares() {
        val clock = Clock()
        val visit = tracker(clock)
        visit.markAyah(5)
        clock.ms = 4_000
        val sent = assertNotNull(visit.finish()).keys
        val declared = AnalyticsEvents.all.first { it.name == "reader_closed" }.params.toSet()
        assertEquals(declared, sent)
    }

    @Test
    fun aPageOfTheMushafCountsItsAyahs() {
        val first = MushafPages.ayahNumbersOf(1)
        assertEquals(1..7, first)
        assertEquals(8..12, MushafPages.ayahNumbersOf(2))
        assertEquals(6222..6236, MushafPages.ayahNumbersOf(MushafPages.COUNT))
        // The 604 pages tile the 6236 ayahs without a gap or an overlap.
        var total = 0
        for (page in 1..MushafPages.COUNT) total += MushafPages.ayahNumbersOf(page).count()
        assertEquals(6236, total)
        val clock = Clock()
        val visit = tracker(clock, AnalyticsValues.MODE_BOOK)
        for (page in listOf(1, 2, 2, 1)) visit.markAyahs(MushafPages.ayahNumbersOf(page).first, MushafPages.ayahNumbersOf(page).last)
        assertEquals(12, visit.ayahsSeen)
    }
}
