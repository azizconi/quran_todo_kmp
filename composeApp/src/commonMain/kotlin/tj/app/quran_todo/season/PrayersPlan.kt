package tj.app.quran_todo.season

import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import tj.app.quran_todo.common.prayer.KhatmByPrayersPlanner
import tj.app.quran_todo.common.prayer.PrayerName
import tj.app.quran_todo.common.prayer.PrayerTimesService

/** One reading slot of the day as the screen draws it: the prayer, its time (minutes after midnight in the city) and the pages. */
data class PrayerSlotUi(
    val prayer: PrayerName,
    val minuteOfDay: Int,
    val startPage: Int,
    val endPage: Int,
) {
    val pageCount: Int get() = endPage - startPage + 1
}

/**
 * The khatm by prayers: the pages left spread over the prayers that are left until the end of Ramadan. Everything is worked out from
 * the pages read now, so a missed slot is not a debt: the next plan simply holds more pages per prayer ("catch up without shame").
 */
data class PrayersPlanUi(
    val cityId: String,
    /** The slots of [dayEpochDay]: the prayers of today that are still ahead, or tomorrow's when today's are all past. */
    val slots: List<PrayerSlotUi>,
    val dayEpochDay: Int,
    val isTomorrow: Boolean,
    val endEpochDay: Int,
    val pagesLeft: Int,
    val daysLeft: Int,
    /** Pages of the first slot: what "after each prayer" means now. */
    val pagesPerSlot: Int,
) {
    val next: PrayerSlotUi? get() = slots.firstOrNull()
}

object PrayersPlans {
    /**
     * @param pagesRead the pages of the mushaf read so far (the last page of the khatm).
     * @param endEpochDay the last day of the plan (the last day of Ramadan); a day before the start is taken as the start itself.
     * @return null when the whole mushaf is read.
     */
    fun build(
        city: PrayerCity,
        today: Int,
        nowMillis: Long,
        endEpochDay: Int,
        pagesRead: Int,
        prayers: List<PrayerName> = KhatmByPrayersPlanner.FIVE_PRAYERS,
    ): PrayersPlanUi? {
        val total = KhatmByPrayersPlanner.MADINAH_MUSHAF_PAGES
        if (pagesRead >= total) return null
        val zone = TimeZone.of(city.timeZone)
        val now = Instant.fromEpochMilliseconds(nowMillis)
        fun times(day: Int) = PrayerTimesService.calculate(
            city.latitude, city.longitude, LocalDate.fromEpochDays(day), zone, city.method, city.madhab,
        )

        val todayTimes = times(today)
        val order = KhatmByPrayersPlanner.FIVE_PRAYERS.filter { it in prayers }
        val nextToday = order.firstOrNull { todayTimes.instantOf(it) > now }
        val startDay = if (nextToday == null) today + 1 else today
        val endDay = maxOf(endEpochDay, startDay)
        val schedule = KhatmByPrayersPlanner.plan(
            startDate = LocalDate.fromEpochDays(startDay),
            endDate = LocalDate.fromEpochDays(endDay),
            pagesRead = pagesRead,
            totalPages = total,
            prayers = order,
            firstPrayerOnStartDate = nextToday,
        )
        if (schedule.isEmpty()) return null
        val startTimes = if (startDay == today) todayTimes else times(startDay)
        val startDate = LocalDate.fromEpochDays(startDay)
        val slots = schedule.filter { it.date == startDate }.map { slot ->
            val local = startTimes.localOf(slot.prayer)
            PrayerSlotUi(slot.prayer, local.hour * 60 + local.minute, slot.startPage, slot.endPage)
        }
        return PrayersPlanUi(
            cityId = city.id,
            slots = slots,
            dayEpochDay = startDay,
            isTomorrow = startDay != today,
            endEpochDay = endDay,
            pagesLeft = total - pagesRead,
            daysLeft = endDay - startDay + 1,
            pagesPerSlot = slots.firstOrNull()?.pageCount ?: 0,
        )
    }
}
