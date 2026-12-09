package tj.app.quran_todo.hifz.known

import tj.app.quran_todo.common.analytics.AnalyticsValues
import tj.app.quran_todo.data.bundled.QuranFacts

/**
 * Small pure helpers of the quick entries (the ayah sheet "from the start of the surah to this ayah", the surah sheet "Only a part"):
 * what the label of the button says before anything is written.
 */
object KnownQuick {
    /**
     * How many ayahs 1..[lastAyah] of a surah a mark would add: the ones that are not in [coveredAyahs] (the covered ayahs of the surah,
     * `SurahCoverage.coveredAyahs`). 0 means "Already marked". [lastAyah] is clamped to the length of [surah].
     */
    fun newAyahsUpTo(surah: Int, lastAyah: Int, coveredAyahs: Set<Int>): Int {
        val last = lastAyah.coerceAtMost(QuranFacts.ayahCount(surah))
        return (1..last).count { it !in coveredAyahs }
    }

    /** How many of the ayahs 1..[lastAyah] are covered already (they stay as they are). */
    fun alreadyUpTo(surah: Int, lastAyah: Int, coveredAyahs: Set<Int>): Int {
        val last = lastAyah.coerceAtMost(QuranFacts.ayahCount(surah))
        return (1..last).count { it in coveredAyahs }
    }

    /**
     * The `mode` of `known_added` for [spans] marked from a quick entry (`AnalyticsValues.KNOWN_MODE_*`): a whole surah, one ayah,
     * the start of a surah up to an ayah, a part in the middle of a surah, or several spans (`range`). A juz is `KNOWN_MODE_JUZ`, which
     * the caller knows; this function cannot tell it from a range.
     */
    fun modeOf(spans: List<AyahSpan>): String {
        val clean = KnownSpans.normalize(spans)
        if (clean.size != 1) return if (clean.isEmpty()) AnalyticsValues.KNOWN_MODE_MIXED else AnalyticsValues.KNOWN_MODE_RANGE
        val only = clean.single()
        return when {
            only.startAyah == 1 && only.endAyah == QuranFacts.ayahCount(only.surah) -> AnalyticsValues.KNOWN_MODE_SURAH
            only.ayahCount == 1 -> AnalyticsValues.KNOWN_MODE_AYAH
            only.startAyah == 1 -> AnalyticsValues.KNOWN_MODE_UP_TO_AYAH
            else -> AnalyticsValues.KNOWN_MODE_SURAH_PART
        }
    }
}
