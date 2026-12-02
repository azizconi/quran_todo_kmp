package tj.app.quran_todo.season

/** The card of the season on the Lesson tab. [analyticsName] is the `card` of the events. */
enum class SeasonCardKind(val analyticsName: String) {
    ARAFAH("arafah"),
    EID_ADHA("eid_adha"),
    EID_FITR("eid_fitr"),
    ASHURA("ashura"),
    NEW_YEAR("new_year"),
    LAST_TEN("last_ten"),
    RAMADAN("ramadan"),
    RAMADAN_SOON("ramadan_soon"),
    DHUL_HIJJAH("dhul_hijjah"),
    SHAWWAL("shawwal"),
    SHAABAN("shaaban"),
    FRIDAY_KAHF("friday_kahf"),
    NIGHT_MULK("night_mulk"),
}

/** What the button of a card does. */
enum class SeasonActionKind {
    /** The Ramadan hub. */
    OPEN_RAMADAN,

    /** The last ten nights. */
    OPEN_NIGHTS,

    /** The lesson of the day. */
    OPEN_LESSON,

    /** The reader at [SeasonCard.surah]:[SeasonCard.ayah]. */
    OPEN_READER,

    /** "Ramadan in review" (the greeting of Eid al-Fitr carries it). */
    OPEN_SUMMARY,

    /** A new khatm plan of [SeasonCard.days] days (KhatmViewModel.create). */
    CREATE_KHATM,

    /** A greeting: nothing to open. */
    NONE,
}

/**
 * One card. [number] is the day of Ramadan, the night, the days to Ramadan or the day of Dhul Hijjah, whichever the kind speaks of.
 * [id] identifies the card in the list of the dismissed ones.
 */
data class SeasonCard(
    val kind: SeasonCardKind,
    val number: Int = 0,
    val action: SeasonActionKind = SeasonActionKind.NONE,
    val surah: Int = 0,
    val ayah: Int = 0,
    val days: Int = 0,
) {
    val id: String get() = kind.analyticsName
}

/** Which card the Lesson tab shows now: one at a time, the most special season first, never one that was dismissed today. Pure. */
object SeasonCards {
    /** The evening (for Surah Al-Mulk) starts at 19:00. */
    const val EVENING_MINUTE = 19 * 60

    /** The khatm of a year (Hijri year of 354 days) and of the ten days of Dhul Hijjah. */
    const val YEAR_DAYS = 354
    const val TEN_DAYS = 10

    /** A night begins at sunset: from this time of the civil day on it is already the next night. */
    const val NIGHTS_FROM_EVENING = 18 * 60

    /** Within this many days of Ramadan the card says "Ramadan in N days" and opens the hub. */
    const val RAMADAN_SOON_DAYS = 7

    /** The night of the Ramadan day [day] at [minuteOfDay]: after the evening it is already the next night. */
    fun nightOf(day: Int, minuteOfDay: Int): Int = (if (minuteOfDay >= NIGHTS_FROM_EVENING) day + 1 else day).coerceIn(1, 30)

    /** Every card that fits now, in priority order. */
    fun candidates(seasons: List<Season>, minuteOfDay: Int, hasKhatm: Boolean): List<SeasonCard> = buildList {
        val ramadan = seasons.filterIsInstance<Season.Ramadan>().firstOrNull()
        val dhul = seasons.filterIsInstance<Season.DhulHijjahTen>().firstOrNull()
        val shaaban = seasons.filterIsInstance<Season.Shaaban>().firstOrNull()
        val shawwal = seasons.filterIsInstance<Season.Shawwal>().firstOrNull()
        if (Season.Arafah in seasons) add(SeasonCard(SeasonCardKind.ARAFAH))
        if (Season.EidAdha in seasons) add(SeasonCard(SeasonCardKind.EID_ADHA))
        if (Season.EidFitr in seasons) add(SeasonCard(SeasonCardKind.EID_FITR, action = SeasonActionKind.OPEN_SUMMARY))
        if (Season.Ashura in seasons) add(SeasonCard(SeasonCardKind.ASHURA, action = SeasonActionKind.OPEN_LESSON))
        if (seasons.any { it is Season.HijriNewYear } && !hasKhatm) {
            add(SeasonCard(SeasonCardKind.NEW_YEAR, action = SeasonActionKind.CREATE_KHATM, days = YEAR_DAYS))
        }
        if (ramadan != null) {
            val night = nightOf(ramadan.day, minuteOfDay)
            if (night >= 21) {
                add(SeasonCard(SeasonCardKind.LAST_TEN, number = night, action = SeasonActionKind.OPEN_NIGHTS))
            }
            add(SeasonCard(SeasonCardKind.RAMADAN, number = ramadan.day, action = SeasonActionKind.OPEN_RAMADAN))
        }
        if (dhul != null && !hasKhatm) {
            add(SeasonCard(SeasonCardKind.DHUL_HIJJAH, number = dhul.day, action = SeasonActionKind.CREATE_KHATM, days = TEN_DAYS))
        }
        if (shawwal != null) add(SeasonCard(SeasonCardKind.SHAWWAL, number = shawwal.day, action = SeasonActionKind.OPEN_LESSON))
        if (shaaban != null) {
            if (shaaban.daysToRamadan <= RAMADAN_SOON_DAYS) {
                add(SeasonCard(SeasonCardKind.RAMADAN_SOON, number = shaaban.daysToRamadan, action = SeasonActionKind.OPEN_RAMADAN))
            }
            add(SeasonCard(SeasonCardKind.SHAABAN, number = shaaban.daysToRamadan, action = SeasonActionKind.OPEN_LESSON))
        }
        if (Season.Friday in seasons) {
            add(SeasonCard(SeasonCardKind.FRIDAY_KAHF, action = SeasonActionKind.OPEN_READER, surah = 18, ayah = 1))
        }
        if (minuteOfDay >= EVENING_MINUTE) {
            add(SeasonCard(SeasonCardKind.NIGHT_MULK, action = SeasonActionKind.OPEN_READER, surah = 67, ayah = 1))
        }
    }

    /** The one card to show: the first candidate that is not in [dismissed] (the ids dismissed today). */
    fun pick(seasons: List<Season>, minuteOfDay: Int, hasKhatm: Boolean, dismissed: Set<String>): SeasonCard? =
        candidates(seasons, minuteOfDay, hasKhatm).firstOrNull { it.id !in dismissed }
}
