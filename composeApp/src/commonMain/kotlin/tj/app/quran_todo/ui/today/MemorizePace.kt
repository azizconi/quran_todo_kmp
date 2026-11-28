package tj.app.quran_todo.ui.today

import tj.app.quran_todo.hifz.model.AyahRange
import tj.app.quran_todo.hifz.schedule.HifzConstants

/**
 * Minutes a day to new ayahs a day (phase 4, decision 6). The estimate of a lesson grows with the number of ayahs, so a binary search
 * over 1..[HifzConstants.DAILY_NEW_MAX] finds the largest number of new ayahs whose first passage fits in the minutes.
 */
object MemorizePace {
    /**
     * The largest number of new ayahs a day (1..`DAILY_NEW_MAX`) whose estimate is at most [minutes]; 1 when even one ayah is longer.
     * [range] gives the first new passage for a number of ayahs (null when nothing is left to learn: then any pace fits and the
     * answer is the maximum); [estimate] counts its minutes (null: unknown, the default pace is returned).
     */
    suspend fun perDayFor(minutes: Int, range: (Int) -> AyahRange?, estimate: suspend (AyahRange) -> Int?): Int {
        var low = HifzConstants.DAILY_NEW_MIN
        var high = HifzConstants.DAILY_NEW_MAX
        var best = low
        while (low <= high) {
            val mid = (low + high) / 2
            val passage = range(mid)
            val needed = if (passage == null) 0 else scaled(estimate(passage) ?: return HifzConstants.DAILY_NEW_DEFAULT, passage, mid)
            if (needed <= minutes) {
                best = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return best
    }

    /**
     * A passage never crosses the end of a surah, so for a short surah (An-Nas has 6 ayahs) the first passage stops growing and every
     * pace would "fit". The minutes are scaled to [ayahs] by the passage's own length so a short first surah does not give 20 a day.
     */
    private fun scaled(minutes: Int, passage: AyahRange, ayahs: Int): Int {
        val length = (passage.endAyah - passage.startAyah + 1).coerceAtLeast(1)
        return if (length >= ayahs) minutes else (minutes * ayahs + length - 1) / length
    }
}
