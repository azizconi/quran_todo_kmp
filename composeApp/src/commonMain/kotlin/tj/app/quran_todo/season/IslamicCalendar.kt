package tj.app.quran_todo.season

import tj.app.quran_todo.khatm.HijriConverter
import tj.app.quran_todo.khatm.HijriDate

/**
 * Month starts of one country group from the calendar file, as epoch days of the first day of a Hijri month.
 * The key is `year * 12 + (month - 1)`, see [keyOf].
 */
class CalendarOverrides(val monthStarts: Map<Int, Int>) {
    private val sortedStarts: List<Pair<Int, Int>> = monthStarts.entries.map { it.key to it.value }.sortedBy { it.second }

    /** The latest known month start on or before [epochDay] as (key, startEpochDay), or null when none is known. */
    fun monthStartOnOrBefore(epochDay: Int): Pair<Int, Int>? = sortedStarts.lastOrNull { it.second <= epochDay }

    val isEmpty: Boolean get() = monthStarts.isEmpty()

    companion object {
        fun keyOf(year: Int, month: Int): Int = year * 12 + (month - 1)
    }
}

/** What is special about a day. [Friday] and [Night] are the weekly and daily flags; the rest follow the Hijri date. */
sealed interface Season {
    /** Hijri Ramadan, [day] 1..30. */
    data class Ramadan(val day: Int) : Season

    /** The last ten nights of Ramadan from the 21st on; [night] is the number of the night in the month (21..30). */
    data class LastTenNights(val night: Int) : Season

    /** The first three days of Shawwal. */
    data object EidFitr : Season

    /** The month of Shawwal, [day] 1..30 (the six fasts). */
    data class Shawwal(val day: Int) : Season

    /** 1..10 Dhul Hijjah, [day] 1..10. */
    data class DhulHijjahTen(val day: Int) : Season

    /** 9 Dhul Hijjah. */
    data object Arafah : Season

    /** 10..13 Dhul Hijjah. */
    data object EidAdha : Season

    /** The start of the Hijri year: 1..9 Muharram, [day] 1..9 (the 10th is [Ashura]). */
    data class HijriNewYear(val day: Int) : Season

    /** 10 Muharram. */
    data object Ashura : Season

    /** The month of Shaaban; [daysToRamadan] is 1 on the eve of 1 Ramadan. */
    data class Shaaban(val daysToRamadan: Int) : Season

    /** Friday (Al-Kahf). Not a Hijri season. */
    data object Friday : Season

    /** The evening (Al-Mulk). Only reported when a local time is passed. */
    data object Night : Season
}

/** The local time of day, to tell the evening (the [Season.Night] flag). */
data class LocalTime(val hour: Int, val minute: Int = 0)

/**
 * The Islamic calendar the whole app uses. The Hijri date of an epoch day is
 * Umm al-Qura ([hijri]), replaced by the month starts of the country group from the calendar file ([overrides]), shifted by the
 * person's own correction ([userOffsetDays], -2..2). All three are read on every call, so a new file or a changed correction
 * applies at once. Pure: no clock, no platform.
 */
class IslamicCalendar(
    private val hijri: HijriConverter,
    private val overrides: () -> CalendarOverrides? = { null },
    private val userOffsetDays: () -> Int = { 0 },
) {
    private val offset: Int get() = userOffsetDays().coerceIn(MIN_OFFSET, MAX_OFFSET)

    /** The effective Hijri date of the civil day [epochDay]. A correction of +1 means the Hijri date is one day ahead. */
    fun hijriDate(epochDay: Int): HijriDate {
        val shifted = epochDay + offset
        val file = overrides()
        if (file != null && !file.isEmpty) {
            val found = file.monthStartOnOrBefore(shifted)
            if (found != null) {
                val (key, start) = found
                val day = shifted - start + 1
                // A file that stops short of the day (no next month start) is not trusted beyond 30 days.
                if (day in 1..MAX_MONTH_DAYS) return HijriDate(key / 12, key % 12 + 1, day)
            }
        }
        return hijri.toHijri(shifted)
    }

    /** [hijriDate] as a [HijriConverter], for code that takes a converter (the Khatm screens). */
    fun asConverter(): HijriConverter = HijriConverter { hijriDate(it) }

    /** The seasons on [epochDay]. [localTime] null skips [Season.Night]. */
    fun seasonsOn(epochDay: Int, localTime: LocalTime? = null): List<Season> {
        val date = hijriDate(epochDay)
        val result = ArrayList<Season>()
        when (date.month) {
            MUHARRAM -> {
                if (date.day <= NEW_YEAR_DAYS) result += Season.HijriNewYear(date.day)
                if (date.day == 10) result += Season.Ashura
            }
            SHAABAN -> result += Season.Shaaban(daysToRamadan = daysUntilRamadan(epochDay))
            RAMADAN -> {
                result += Season.Ramadan(date.day)
                if (date.day >= 21) result += Season.LastTenNights(date.day)
            }
            SHAWWAL -> {
                result += Season.Shawwal(date.day)
                if (date.day <= 3) result += Season.EidFitr
            }
            DHUL_HIJJAH -> {
                if (date.day <= 10) result += Season.DhulHijjahTen(date.day)
                if (date.day == 9) result += Season.Arafah
                if (date.day in 10..13) result += Season.EidAdha
            }
        }
        if (isFriday(epochDay)) result += Season.Friday
        if (localTime != null && isEvening(localTime)) result += Season.Night
        return result
    }

    /** The one season to show on the home screen: the Hijri ones by importance (never [Season.Friday] or [Season.Night]), or null. */
    fun primarySeason(epochDay: Int): Season? {
        val all = seasonsOn(epochDay)
        fun <T : Season> pick(kind: kotlin.reflect.KClass<T>): Season? = all.firstOrNull { kind.isInstance(it) }
        return pick(Season.Arafah::class) ?: pick(Season.EidAdha::class) ?: pick(Season.EidFitr::class)
            ?: pick(Season.LastTenNights::class) ?: pick(Season.Ramadan::class) ?: pick(Season.Ashura::class)
            ?: pick(Season.HijriNewYear::class) ?: pick(Season.DhulHijjahTen::class) ?: pick(Season.Shawwal::class)
            ?: pick(Season.Shaaban::class)
    }

    /**
     * The first epoch day on or after [fromEpochDay] on which a season of the same kind as [season] begins (the day number inside
     * the given season does not matter), or null when there is none within about 13 months. Friday gives the next Friday; Night
     * has no start day.
     */
    fun nextStart(season: Season, fromEpochDay: Int): Int? {
        if (season is Season.Night) return null
        for (ahead in 0..SEARCH_DAYS) {
            val day = fromEpochDay + ahead
            if (season is Season.Friday) {
                if (isFriday(day)) return day
                continue
            }
            val date = hijriDate(day)
            val starts = seasonsOn(day).any { it::class == season::class && startsOn(it, date) }
            if (starts) return day
        }
        return null
    }

    private fun startsOn(season: Season, date: HijriDate): Boolean = when (season) {
        is Season.LastTenNights -> date.day == 21
        is Season.EidAdha -> date.day == 10
        else -> date.day == 1 || season is Season.Arafah || season is Season.Ashura
    }

    /** From 7 days before 1 Ramadan through 3 days after Eid al-Fitr (1 Shawwal): the days of the "ramadan" offering. */
    fun isRamadanOfferWindow(epochDay: Int): Boolean {
        val date = hijriDate(epochDay)
        return when (date.month) {
            RAMADAN -> true
            SHAWWAL -> date.day <= 1 + EID_TAIL_DAYS
            SHAABAN -> daysUntilRamadan(epochDay) <= OFFER_LEAD_DAYS
            else -> false
        }
    }

    /** Days from [epochDay] to the next 1 Ramadan (1 on the eve). */
    private fun daysUntilRamadan(epochDay: Int): Int {
        for (ahead in 1..MAX_MONTH_DAYS + 1) {
            val date = hijriDate(epochDay + ahead)
            if (date.month == RAMADAN) return ahead
        }
        return MAX_MONTH_DAYS + 1
    }

    fun isFriday(epochDay: Int): Boolean = ((epochDay + 3) % 7 + 7) % 7 == FRIDAY

    /** True when the local time is in the evening (from 18:00). */
    fun isEvening(time: LocalTime): Boolean = time.hour >= EVENING_HOUR

    companion object {
        const val MIN_OFFSET = -2
        const val MAX_OFFSET = 2
        const val MUHARRAM = 1
        const val SHAABAN = 8
        const val RAMADAN = 9
        const val SHAWWAL = 10
        const val DHUL_HIJJAH = 12
        const val OFFER_LEAD_DAYS = 7
        const val EID_TAIL_DAYS = 3
        const val EVENING_HOUR = 18

        /** The New Year card stays until Ashura: 1..9 Muharram. */
        const val NEW_YEAR_DAYS = 9
        private const val MAX_MONTH_DAYS = 30
        private const val SEARCH_DAYS = 400

        /** Monday is 0, so Friday is 4 (epoch day 0 is Thursday). */
        private const val FRIDAY = 4
    }
}
