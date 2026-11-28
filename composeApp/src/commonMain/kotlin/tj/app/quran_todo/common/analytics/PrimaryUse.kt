package tj.app.quran_todo.common.analytics

/**
 * What the person mainly uses the app for, worked out on the device from the counters of the last 28 days ([UsageLedger]). Only the
 * word goes out (`primary_use`), and only with consent.
 *
 * The four counters have different units, so each is first turned into "seconds of attention": an ayah seen is [READING_SECONDS], a
 * meaning view [MEANING_SECONDS], a lesson step [MEMORISING_SECONDS], a second of audio is one. A use is the main one when its share of
 * the total is at least [DOMINANT_SHARE_PERCENT] percent and it is strictly the largest; otherwise the person is [MIXED]. With less than
 * [MIN_TOTAL_SECONDS] of attention in all there is nothing to say: [NONE].
 */
enum class PrimaryUse(val analyticsName: String) {
    READING("reading"),
    LISTENING("listening"),
    MEANING("meaning"),
    MEMORISING("memorising"),
    MIXED("mixed"),
    NONE("none"),
    ;

    companion object {
        const val READING_SECONDS = 15L
        const val MEANING_SECONDS = 30L
        const val MEMORISING_SECONDS = 90L

        /** Two minutes of attention in 28 days: below it the counters are noise. */
        const val MIN_TOTAL_SECONDS = 120L

        /** A use needs at least this share of the attention (integer maths, so the boundary is exact). */
        const val DOMINANT_SHARE_PERCENT = 50L

        fun classify(totals: UsageTotals): PrimaryUse {
            val weights = longArrayOf(
                totals.reading * READING_SECONDS,
                totals.listeningSeconds,
                totals.meaning * MEANING_SECONDS,
                totals.memorising * MEMORISING_SECONDS,
            )
            val total = weights.sum()
            if (total < MIN_TOTAL_SECONDS) return NONE
            val top = weights.indices.maxByOrNull { weights[it] } ?: return NONE
            val tied = weights.count { it == weights[top] } > 1
            if (tied || weights[top] * 100 < total * DOMINANT_SHARE_PERCENT) return MIXED
            return when (top) {
                0 -> READING
                1 -> LISTENING
                2 -> MEANING
                else -> MEMORISING
            }
        }
    }
}
