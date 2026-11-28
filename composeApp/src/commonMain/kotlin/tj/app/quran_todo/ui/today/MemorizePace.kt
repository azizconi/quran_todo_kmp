package tj.app.quran_todo.ui.today

import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.hifz.model.AyahRange
import tj.app.quran_todo.hifz.schedule.HifzConstants

/**
 * Minutes a day to new ayahs a day (phase 4, decision 6). One function for every place that shows or saves the number: the measure
 * step of the first run, the "My goals" sheet and the plan's `dailyNewAyahs` (`TodayViewModel.applyPace`, `OnboardingViewModel.finish`).
 *
 * **Monotone by construction.** The passage a pace is judged on is always the plain prefix of the first run of uncovered ayahs
 * ([prefix]: the ayahs from the start, never past the end of the surah), not the scheduler's own passage (which takes a whole short
 * surah or a short tail and so jumps). Its estimate is counted in **seconds** (never in rounded minutes), and for a passage that
 * stops short at the end of a surah the seconds are scaled up to the asked number of ayahs. So more minutes never give fewer ayahs
 * (4 min is never "3", 5 min "6").
 *
 * What the "Lesson" ring shows is fixed in `GoalRings`: the goal minutes are the ring's target; today's real lesson estimate stays
 * on the lesson card.
 */
object MemorizePace {
    /**
     * The largest number of new ayahs a day (1..`DAILY_NEW_MAX`) whose first passage takes at most [minutes] minutes; 1 when even one
     * ayah is longer. [range] gives the passage for a number of ayahs (null when nothing is left to learn: then any pace fits and the
     * answer is the maximum); [estimateSeconds] counts its seconds (null: unknown, the default pace is returned).
     */
    suspend fun perDayFor(minutes: Int, range: (Int) -> AyahRange?, estimateSeconds: suspend (AyahRange) -> Int?): Int {
        val budget = minutes * SECONDS_IN_MINUTE
        var low = HifzConstants.DAILY_NEW_MIN
        var high = HifzConstants.DAILY_NEW_MAX
        var best = low
        while (low <= high) {
            val mid = (low + high) / 2
            val passage = range(mid)
            val needed = if (passage == null) 0 else scaled(estimateSeconds(passage) ?: return HifzConstants.DAILY_NEW_DEFAULT, passage, mid)
            if (needed <= budget) {
                best = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return best
    }

    /** The pace for a plan that begins at [surah]:[startAyah]: the prefix passages of [prefix] judged by [estimateSeconds]. */
    suspend fun perDayFrom(minutes: Int, surah: Int, startAyah: Int, estimateSeconds: suspend (AyahRange) -> Int?): Int =
        perDayFor(minutes, { n -> prefix(surah, startAyah, n) }, estimateSeconds)

    /** [ayahs] ayahs from [surah]:[startAyah], cut at the end of the surah. */
    fun prefix(surah: Int, startAyah: Int, ayahs: Int): AyahRange {
        val last = QuranFacts.ayahCount(surah)
        val start = startAyah.coerceIn(1, last)
        return AyahRange(surah, start, (start + ayahs - 1).coerceAtMost(last))
    }

    /**
     * A passage never crosses the end of a surah, so for a short surah (An-Nas has 6 ayahs) the passage stops growing and every pace
     * would "fit". The seconds are scaled to [ayahs] by the passage's own length so a short first surah does not give 20 a day.
     */
    private fun scaled(seconds: Int, passage: AyahRange, ayahs: Int): Int {
        val length = (passage.endAyah - passage.startAyah + 1).coerceAtLeast(1)
        return if (length >= ayahs) seconds else (seconds * ayahs + length - 1) / length
    }

    private const val SECONDS_IN_MINUTE = 60
}
