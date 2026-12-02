package tj.app.quran_todo.season

import tj.app.quran_todo.khatm.HijriConverter

/** The days of one Ramadan, the first and the last included. */
data class RamadanSpan(val firstEpochDay: Int, val lastEpochDay: Int) {
    val length: Int get() = lastEpochDay - firstEpochDay + 1
}

/** Which Ramadan a day relates to. Pure over a [HijriConverter]. */
object RamadanSpans {
    const val RAMADAN = 9
    const val BEFORE_DAYS = 7
    const val AFTER_DAYS = 14

    /**
     * The windows of the Ramadan screens (UX26-I): the hub says "Ramadan in N days" through the month of Shaaban, and the summary of the
     * last Ramadan stays through Shawwal, the month the Lesson tab points to it.
     */
    const val SCREEN_BEFORE_DAYS = 45
    const val SCREEN_AFTER_DAYS = 35
    private const val MAX_LENGTH = 31

    /** The Ramadan the day is in, the one that ended up to [AFTER_DAYS] days ago, or the one that begins within [BEFORE_DAYS] days. */
    fun around(day: Int, hijri: HijriConverter, beforeDays: Int = BEFORE_DAYS, afterDays: Int = AFTER_DAYS): RamadanSpan? {
        for (offset in 0..beforeDays) {
            if (hijri.toHijri(day + offset).month == RAMADAN) return spanThrough(day + offset, hijri)
        }
        for (offset in 1..afterDays) {
            if (hijri.toHijri(day - offset).month == RAMADAN) return spanThrough(day - offset, hijri)
        }
        return null
    }

    private fun spanThrough(day: Int, hijri: HijriConverter): RamadanSpan {
        var first = day
        while (day - first < MAX_LENGTH && hijri.toHijri(first - 1).month == RAMADAN) first--
        var last = day
        while (last - day < MAX_LENGTH && hijri.toHijri(last + 1).month == RAMADAN) last++
        return RamadanSpan(first, last)
    }
}
