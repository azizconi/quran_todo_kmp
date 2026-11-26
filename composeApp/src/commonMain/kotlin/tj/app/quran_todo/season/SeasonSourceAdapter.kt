package tj.app.quran_todo.season

import tj.app.quran_todo.khatm.HijriConverter

/*
 * TEMPORARY: the whole file is swapped at the merge with package S.
 *  - [Season] repeats the names S promised (S's own `Season.kt` replaces it, delete the type here);
 *  - [HijriSeasonSource] is replaced by a SeasonSource over S's IslamicCalendar (the class and its test stay as the reference).
 */

/** A time of the Islamic year (or of the week and the day) that the app has something to say about. */
sealed interface Season {
    /** [day] of Ramadan, 1..30. */
    data class Ramadan(val day: Int) : Season

    /** The last ten nights, [night] 21..30 (counted by the Hijri day of the civil date). */
    data class LastTenNights(val night: Int) : Season
    data object EidFitr : Season
    data class Shawwal(val day: Int) : Season
    data class DhulHijjahTen(val day: Int) : Season
    data object Arafah : Season
    data object EidAdha : Season
    data object HijriNewYear : Season
    data object Ashura : Season

    /** Shaaban; Ramadan begins in [daysToRamadan] days (1..30). */
    data class Shaaban(val daysToRamadan: Int) : Season
    data object Friday : Season
    data object Night : Season
}

/** [SeasonSource] over the plain Umm al-Qura [HijriConverter] (no country correction, no offset). */
class HijriSeasonSource(private val hijri: HijriConverter) : SeasonSource {
    override fun seasonsOn(epochDay: Int): List<Season> {
        val date = hijri.toHijri(epochDay)
        return buildList {
            when (date.month) {
                1 -> {
                    if (date.day == 1) add(Season.HijriNewYear)
                    if (date.day == 10) add(Season.Ashura)
                }
                8 -> add(Season.Shaaban(daysUntilRamadan(epochDay)))
                9 -> {
                    add(Season.Ramadan(date.day))
                    if (date.day >= 21) add(Season.LastTenNights(date.day))
                }
                10 -> {
                    if (date.day == 1) add(Season.EidFitr)
                    add(Season.Shawwal(date.day))
                }
                12 -> {
                    if (date.day <= 10) add(Season.DhulHijjahTen(date.day))
                    if (date.day == 9) add(Season.Arafah)
                    if (date.day == 10) add(Season.EidAdha)
                }
            }
            if (isFriday(epochDay)) add(Season.Friday)
        }
    }

    override fun isRamadanOfferWindow(epochDay: Int): Boolean {
        val date = hijri.toHijri(epochDay)
        if (date.month == 9) return true
        if (date.month == 10 && date.day <= 4) return true
        if (date.month == 8) return daysUntilRamadan(epochDay) <= OFFER_LEAD_DAYS
        return false
    }

    private fun daysUntilRamadan(epochDay: Int): Int {
        for (ahead in 1..MAX_AHEAD) {
            if (hijri.toHijri(epochDay + ahead).let { it.month == 9 && it.day == 1 }) return ahead
        }
        return MAX_AHEAD
    }

    companion object {
        const val OFFER_LEAD_DAYS = 7
        private const val MAX_AHEAD = 31

        /** 1970-01-01 (epoch day 0) was a Thursday, so Friday is 1, 8, 15... */
        fun isFriday(epochDay: Int): Boolean = weekday(epochDay) == 4

        /** 0 Monday .. 6 Sunday. */
        fun weekday(epochDay: Int): Int = ((epochDay + 3) % 7 + 7) % 7
    }
}
