package tj.app.quran_todo.season

/** What a seasonal notification is about; the text comes from `SeasonUiCopy.notice`. */
enum class SeasonNoticeTopic(val analyticsName: String) {
    RAMADAN_EVE("ramadan_eve"),
    RAMADAN_DAY("ramadan_day"),
    ODD_NIGHT("odd_night"),
    EID_FITR("eid_fitr"),
    SHAABAN_WEEK("shaaban_week"),
    DHUL_HIJJAH("dhul_hijjah"),
    ARAFAH("arafah"),
    NEW_YEAR("new_year"),
    ASHURA("ashura"),
    FRIDAY_KAHF("friday_kahf"),
}

/** Where a tap on a seasonal notification goes (the deep links of the iOS router, the same targets on Android). */
enum class SeasonLink(val url: String) {
    RAMADAN("quranhifz://ramadan"),
    NIGHTS("quranhifz://ramadan/nights"),
    SEASON("quranhifz://season"),
}

/** One notification: on the civil day [epochDay] at [minuteOfDay]. [number] is the day of Ramadan, or the night for [SeasonNoticeTopic.ODD_NIGHT]. */
data class SeasonNotice(
    val epochDay: Int,
    val minuteOfDay: Int,
    val kind: SeasonNotifyKind,
    val topic: SeasonNoticeTopic,
    val number: Int,
    val link: SeasonLink,
) {
    /** Stable between plans, so the same notice replaces itself. */
    val id: String get() = "$epochDay.${topic.analyticsName}"
}

/**
 * The seasonal notifications of the next days, from the seasons of each day and the switches the person set. Local only, nothing
 * is sent anywhere. Ramadan (on by default): the evening before, each day at 20:00, the odd nights of the last ten at 21:00 and the
 * morning of Eid; the others are off until the person turns them on. Pure.
 */
object SeasonNotifications {
    const val EVENING = 20 * 60
    const val LATE_EVENING = 21 * 60
    const val MORNING = 9 * 60
    const val EID_MORNING = 8 * 60

    fun plan(from: Int, horizonDays: Int, enabled: Set<SeasonNotifyKind>, calendar: IslamicCalendar): List<SeasonNotice> {
        if (enabled.isEmpty()) return emptyList()
        val notices = ArrayList<SeasonNotice>()
        for (day in from until from + horizonDays) {
            val seasons = calendar.seasonsOn(day)
            fun add(kind: SeasonNotifyKind, topic: SeasonNoticeTopic, minute: Int, link: SeasonLink, number: Int = 0) {
                if (kind in enabled) notices += SeasonNotice(day, minute, kind, topic, number, link)
            }
            for (season in seasons) {
                when (season) {
                    is Season.Shaaban -> {
                        if (season.daysToRamadan == 1) add(SeasonNotifyKind.RAMADAN, SeasonNoticeTopic.RAMADAN_EVE, EVENING, SeasonLink.RAMADAN)
                        if (season.daysToRamadan == SHAABAN_WEEK_DAYS) {
                            add(SeasonNotifyKind.SHAABAN, SeasonNoticeTopic.SHAABAN_WEEK, EVENING, SeasonLink.SEASON)
                        }
                    }
                    is Season.Ramadan -> {
                        val night = season.day + 1
                        if (night in LastTenNights.FIRST_NIGHT..29 && night % 2 == 1) {
                            add(SeasonNotifyKind.RAMADAN, SeasonNoticeTopic.ODD_NIGHT, LATE_EVENING, SeasonLink.NIGHTS, night)
                        } else {
                            add(SeasonNotifyKind.RAMADAN, SeasonNoticeTopic.RAMADAN_DAY, EVENING, SeasonLink.RAMADAN, season.day)
                        }
                    }
                    is Season.Shawwal -> {
                        // Eid al-Fitr lasts three days in the calendar; the greeting comes on the first.
                        if (season.day == 1) add(SeasonNotifyKind.RAMADAN, SeasonNoticeTopic.EID_FITR, EID_MORNING, SeasonLink.SEASON)
                    }
                    is Season.DhulHijjahTen -> {
                        if (season.day == 1) add(SeasonNotifyKind.DHUL_HIJJAH, SeasonNoticeTopic.DHUL_HIJJAH, MORNING, SeasonLink.SEASON)
                    }
                    Season.Arafah -> add(SeasonNotifyKind.DHUL_HIJJAH, SeasonNoticeTopic.ARAFAH, MORNING, SeasonLink.SEASON)
                    is Season.HijriNewYear -> {
                        // The card stays until Ashura; the greeting comes on 1 Muharram only.
                        if (season.day == 1) add(SeasonNotifyKind.MUHARRAM, SeasonNoticeTopic.NEW_YEAR, MORNING, SeasonLink.SEASON)
                    }
                    Season.Ashura -> add(SeasonNotifyKind.MUHARRAM, SeasonNoticeTopic.ASHURA, MORNING, SeasonLink.SEASON)
                    Season.Friday -> add(SeasonNotifyKind.FRIDAY, SeasonNoticeTopic.FRIDAY_KAHF, MORNING, SeasonLink.SEASON)
                    else -> Unit
                }
            }
        }
        return notices
    }

    /** "Review what you know" a week before Ramadan. */
    const val SHAABAN_WEEK_DAYS = 7
}
