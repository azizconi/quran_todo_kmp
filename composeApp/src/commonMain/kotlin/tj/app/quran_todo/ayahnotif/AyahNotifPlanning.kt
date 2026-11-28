package tj.app.quran_todo.ayahnotif

import kotlinx.datetime.TimeZone
import tj.app.quran_todo.season.IslamicCalendar
import tj.app.quran_todo.season.Season
import tj.app.quran_todo.season.SeasonNotifyKind
import tj.app.quran_todo.season.SeasonPrefs

/**
 * The [AyahNotifPlanner] of the person's settings, the same on both platforms: the prayer city and the Friday switch of the seasons, Ramadan
 * from the Islamic calendar, the time of the lesson reminder when it is on. [seasonPrefs] and [calendar] are optional: without them there
 * is no Fajr, no Ramadan and no Friday rule, the notifications still work.
 */
object AyahNotifPlanning {
    fun planner(
        settings: AyahNotifSettings,
        pool: List<Pair<AyahPick, String>>,
        seed: Long,
        seasonPrefs: SeasonPrefs?,
        calendar: IslamicCalendar?,
        lessonReminderMinute: Int?,
        zone: TimeZone = TimeZone.currentSystemDefault(),
    ): AyahNotifPlanner {
        val cityId = seasonPrefs?.cityId?.value
        return AyahNotifPlanner(
            picker = AyahNotifPicker(pool, seed),
            settings = settings,
            isRamadan = { day ->
                calendar?.let { c ->
                    runCatching { c.seasonsOn(day).any { it is Season.Ramadan || it is Season.LastTenNights } }.getOrDefault(false)
                } ?: false
            },
            seasonFridayOn = seasonPrefs?.isOn(SeasonNotifyKind.FRIDAY) == true,
            minuteFor = { day ->
                AyahNotifSchedule.minuteOfDay(settings.slot, AyahNotifSchedule.fajrMinute(cityId, day, zone), lessonReminderMinute)
            },
        )
    }

    /** True when the morning time follows Fajr (a prayer city is chosen): the settings say "Morning, after Fajr". */
    fun morningFollowsFajr(seasonPrefs: SeasonPrefs?): Boolean = seasonPrefs?.cityId?.value != null
}
