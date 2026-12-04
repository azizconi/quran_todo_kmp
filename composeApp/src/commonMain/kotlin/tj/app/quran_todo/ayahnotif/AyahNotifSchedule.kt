package tj.app.quran_todo.ayahnotif

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.toLocalDateTime
import tj.app.quran_todo.common.prayer.PrayerName
import tj.app.quran_todo.common.prayer.PrayerTimesService
import tj.app.quran_todo.season.PrayerCities

/** How often: three times a week (Monday, Wednesday, Friday; the default) or every day. */
enum class AyahFrequency(val analyticsName: String) {
    THREE_A_WEEK("three_week"),
    DAILY("daily"),
}

/** When in the day: in the morning (the default; after Fajr when the city of the prayer times is known) or in the evening. */
enum class AyahSlot(val analyticsName: String) {
    MORNING("morning"),
    EVENING("evening"),
}

/** The settings of the ayah notifications. The stored default is on (`AyahNotifPrefs`, owner 2026-12-02). */
data class AyahNotifSettings(
    val enabled: Boolean = false,
    val frequency: AyahFrequency = AyahFrequency.THREE_A_WEEK,
    val slot: AyahSlot = AyahSlot.MORNING,
    /** Hide the text of the ayah on the lock screen (the title stays). Off by default. */
    val hideOnLockScreen: Boolean = false,
)

/**
 * The days and the time of the ayah notifications (plan §4). Pure: the epoch days are the person's calendar days, the minutes are minutes of
 * that day.
 */
object AyahNotifSchedule {
    /** Never between 22:00 and 06:00. */
    const val QUIET_FROM = 22 * 60
    const val QUIET_UNTIL = 6 * 60

    const val MORNING_MINUTE = 7 * 60 + 30
    const val EVENING_MINUTE = 20 * 60 + 30

    /** The morning that follows Fajr: 30 minutes after it, kept inside [MORNING_EARLIEST]..[MORNING_LATEST]. */
    const val AFTER_FAJR_MINUTES = 30
    const val MORNING_EARLIEST = 6 * 60
    const val MORNING_LATEST = 9 * 60

    /** Closer than this to the lesson reminder, the ayah moves an hour away. */
    const val LESSON_GAP_MINUTES = 60

    /** The days of [AyahFrequency.THREE_A_WEEK]: Monday, Wednesday, Friday (ISO numbers). */
    private val threeDays = setOf(1, 3, 5)

    fun isoDayOfWeek(epochDay: Int): Int = LocalDate.fromEpochDays(epochDay).dayOfWeek.isoDayNumber

    fun isFriday(epochDay: Int): Boolean = isoDayOfWeek(epochDay) == 5

    fun isDayOn(frequency: AyahFrequency, epochDay: Int): Boolean = when (frequency) {
        AyahFrequency.DAILY -> true
        AyahFrequency.THREE_A_WEEK -> isoDayOfWeek(epochDay) in threeDays
    }

    fun isQuiet(minuteOfDay: Int): Boolean = minuteOfDay >= QUIET_FROM || minuteOfDay < QUIET_UNTIL

    /**
     * The minute of the notification. [fajrMinute]: the Fajr of that day when the city is known. [lessonReminderMinute]: the time of the lesson
     * reminder when it is on; an ayah closer than [LESSON_GAP_MINUTES] moves an hour earlier, or an hour later when earlier is quiet.
     */
    fun minuteOfDay(slot: AyahSlot, fajrMinute: Int? = null, lessonReminderMinute: Int? = null): Int {
        // The morning ayah never comes before Fajr: with a prayer city the floor is that day's Fajr (and never before 06:00, the end of the
        // quiet hours); without a city (no prayer-time source) the fixed morning minute 07:30 is used, which is after 06:00 and is moved
        // later, never earlier, by the lesson reminder.
        val floor = if (slot == AyahSlot.MORNING) maxOf(QUIET_UNTIL, fajrMinute ?: 0) else 0
        val base = when (slot) {
            AyahSlot.MORNING -> fajrMinute?.let { (it + AFTER_FAJR_MINUTES).coerceIn(MORNING_EARLIEST, MORNING_LATEST) } ?: MORNING_MINUTE
            AyahSlot.EVENING -> EVENING_MINUTE
        }.coerceAtLeast(floor)
        val lesson = lessonReminderMinute ?: return base
        if (kotlin.math.abs(base - lesson) >= LESSON_GAP_MINUTES) return base
        val earlier = lesson - LESSON_GAP_MINUTES
        val later = lesson + LESSON_GAP_MINUTES
        return when {
            earlier >= floor && !isQuiet(earlier) -> earlier
            later < 24 * 60 && !isQuiet(later) -> later
            else -> base
        }
    }

    /** The minute of Fajr on [epochDay] for the prayer city [cityId] (`SeasonPrefs.cityId`), in [zone]; null when no city is chosen. */
    fun fajrMinute(cityId: String?, epochDay: Int, zone: TimeZone): Int? {
        val city = PrayerCities.byId(cityId) ?: return null
        return runCatching {
            val times = PrayerTimesService.calculate(
                latitude = city.latitude,
                longitude = city.longitude,
                date = LocalDate.fromEpochDays(epochDay),
                timeZone = zone,
                method = city.method,
                madhab = city.madhab,
            )
            val local = times.instantOf(PrayerName.FAJR).toLocalDateTime(zone)
            local.hour * 60 + local.minute
        }.getOrNull()
    }
}
