package tj.app.quran_todo.ui.today

import kotlinx.coroutines.test.runTest
import tj.app.quran_todo.hifz.model.AyahRange
import tj.app.quran_todo.hifz.schedule.HifzConstants
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Minutes to new ayahs a day (phase 4, decision 6): a binary search over the seconds of the first passage, monotone on the whole scale. */
class MemorizePaceTest {
    private fun range(perDay: Int) = AyahRange(surah = 78, startAyah = 1, endAyah = perDay)

    /** 90 seconds an ayah. */
    private val estimate: suspend (AyahRange) -> Int? = { it.ayahCount * 90 }

    @Test
    fun theLargestPaceThatFitsTheMinutesIsFound() = runTest {
        assertEquals(4, MemorizePace.perDayFor(6, ::range, estimate))
        assertEquals(6, MemorizePace.perDayFor(10, ::range, estimate))
        assertEquals(2, MemorizePace.perDayFor(3, ::range, estimate))
    }

    @Test
    fun theSearchAgreesWithAStraightScanForEveryMinuteOfTheScale() = runTest {
        val seconds: suspend (AyahRange) -> Int? = { 100 + it.ayahCount * 53 }
        for (minutes in GoalMeasure.MINUTE_STEPS) {
            val scan = (HifzConstants.DAILY_NEW_MIN..HifzConstants.DAILY_NEW_MAX).lastOrNull { seconds(range(it))!! <= minutes * 60 }
                ?: HifzConstants.DAILY_NEW_MIN
            assertEquals(scan, MemorizePace.perDayFor(minutes, ::range, seconds), "$minutes min")
        }
    }

    @Test
    fun moreMinutesNeverGiveFewerAyahs() = runTest {
        val bumpy: suspend (AyahRange) -> Int? = { 40 + it.ayahCount * 47 }
        var previous = 0
        for (minutes in GoalMeasure.MINUTE_STEPS) {
            val pace = MemorizePace.perDayFor(minutes, ::range, bumpy)
            assertTrue(pace >= previous, "$minutes min gave $pace after $previous")
            previous = pace
        }
    }

    @Test
    fun theWholeScaleIsMonotoneOnTheRealPrefixOfAShortFirstSurah() = runTest {
        // An-Nas (6 ayahs): the prefix stops at the end of the surah, the seconds are scaled, the pace still grows with the minutes.
        var previous = 0
        for (minutes in GoalMeasure.MINUTE_STEPS) {
            val pace = MemorizePace.perDayFrom(minutes, surah = 114, startAyah = 1) { it.ayahCount * 70 + 25 }
            assertTrue(pace >= previous, "$minutes min gave $pace after $previous")
            previous = pace
        }
        assertEquals(HifzConstants.DAILY_NEW_MAX, previous)
    }

    @Test
    fun theSecondsAreNotRoundedToWholeMinutes() = runTest {
        // 61 seconds an ayah: 5 min (300 s) hold 4 ayahs (244 s); 6 min (360 s) hold 5 (305 s).
        val sixtyOne: suspend (AyahRange) -> Int? = { it.ayahCount * 61 }
        assertEquals(4, MemorizePace.perDayFor(5, ::range, sixtyOne))
        assertEquals(5, MemorizePace.perDayFor(6, ::range, sixtyOne))
    }

    @Test
    fun aLongAyahStillGivesOneAyahADay() = runTest {
        assertEquals(1, MemorizePace.perDayFor(3, ::range) { 2400 })
    }

    @Test
    fun plentyOfTimeStopsAtTheLimitOfThePlan() = runTest {
        assertEquals(HifzConstants.DAILY_NEW_MAX, MemorizePace.perDayFor(30, ::range) { 60 })
    }

    @Test
    fun nothingLeftToLearnFitsAnyPace() = runTest {
        assertEquals(HifzConstants.DAILY_NEW_MAX, MemorizePace.perDayFor(6, { null }) { error("no passage, no estimate") })
    }

    @Test
    fun anUnknownEstimateKeepsTheDefaultPace() = runTest {
        assertEquals(HifzConstants.DAILY_NEW_DEFAULT, MemorizePace.perDayFor(6, ::range) { null })
    }

    @Test
    fun theSearchAsksAboutFiveTimesNotTwentyTimes() = runTest {
        var asked = 0
        MemorizePace.perDayFor(8, ::range) {
            asked++
            it.ayahCount * 60
        }
        assertTrue(asked <= 5, "binary search over 1..20 needs at most 5 estimates, asked $asked")
    }

    @Test
    fun aShortFirstSurahDoesNotMakeEveryPaceFit() = runTest {
        // An-Nas has 6 ayahs: the passage stops at its end, but the pace is still counted per ayah (90 s each: 4 in 6 min).
        assertEquals(4, MemorizePace.perDayFrom(6, surah = 114, startAyah = 1, estimateSeconds = estimate))
    }

    @Test
    fun thePrefixStopsAtTheEndOfTheSurah() {
        assertEquals(AyahRange(114, 5, 6), MemorizePace.prefix(114, 5, 20))
        assertEquals(AyahRange(2, 255, 259), MemorizePace.prefix(2, 255, 5))
    }
}
