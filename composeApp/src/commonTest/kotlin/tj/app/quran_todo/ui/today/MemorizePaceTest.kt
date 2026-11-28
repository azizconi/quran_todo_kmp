package tj.app.quran_todo.ui.today

import kotlinx.coroutines.test.runTest
import tj.app.quran_todo.hifz.model.AyahRange
import tj.app.quran_todo.hifz.schedule.HifzConstants
import kotlin.test.Test
import kotlin.test.assertEquals

/** Minutes to new ayahs a day (phase 4, decision 6): a binary search over the estimate of the first passage. */
class MemorizePaceTest {
    private fun range(perDay: Int) = AyahRange(surah = 78, startAyah = 1, endAyah = perDay)

    @Test
    fun theLargestPaceThatFitsTheMinutesIsFound() = runTest {
        // Every ayah takes 1.5 minutes: 6 minutes hold 4 ayahs, 10 minutes hold 6.
        val estimate: suspend (AyahRange) -> Int? = { (it.ayahCount * 3 + 1) / 2 }
        assertEquals(4, MemorizePace.perDayFor(6, ::range, estimate))
        assertEquals(6, MemorizePace.perDayFor(10, ::range, estimate))
        assertEquals(2, MemorizePace.perDayFor(3, ::range, estimate))
    }

    @Test
    fun theSearchAgreesWithAStraightScanForEveryMinuteOfTheScale() = runTest {
        val estimate: suspend (AyahRange) -> Int? = { 2 + it.ayahCount * 2 / 3 }
        for (minutes in GoalMeasure.MINUTE_STEPS) {
            val scan = (HifzConstants.DAILY_NEW_MIN..HifzConstants.DAILY_NEW_MAX).lastOrNull { estimate(range(it))!! <= minutes }
                ?: HifzConstants.DAILY_NEW_MIN
            assertEquals(scan, MemorizePace.perDayFor(minutes, ::range, estimate), "$minutes min")
        }
    }

    @Test
    fun aLongAyahStillGivesOneAyahADay() = runTest {
        assertEquals(1, MemorizePace.perDayFor(3, ::range) { 40 })
    }

    @Test
    fun plentyOfTimeStopsAtTheLimitOfThePlan() = runTest {
        assertEquals(HifzConstants.DAILY_NEW_MAX, MemorizePace.perDayFor(30, ::range) { 1 })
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
            it.ayahCount
        }
        assertEquals(true, asked <= 5, "binary search over 1..20 needs at most 5 estimates, asked $asked")
    }

    @Test
    fun aShortFirstSurahDoesNotMakeEveryPaceFit() = runTest {
        // An-Nas has 6 ayahs: the passage stops at its end, but the pace is still counted per ayah (1.5 min each → 4 in 6 min).
        val anNas: (Int) -> AyahRange = { AyahRange(surah = 114, startAyah = 1, endAyah = minOf(it, 6)) }
        val estimate: suspend (AyahRange) -> Int? = { (it.ayahCount * 3 + 1) / 2 }
        assertEquals(4, MemorizePace.perDayFor(6, anNas, estimate))
    }
}
