package tj.app.quran_todo.season

import tj.app.quran_todo.ui.common.JuzIndex

/**
 * The nights of taraweeh, shared by iOS `TarawihScreen` and Android `TarawihScreen` (docs/redesign/TARAWIH_REDESIGN_PLAN.md, stage 1).
 *
 * A taraweeh night is keyed by its **evening**: the civil day on whose evening the prayer begins. From noon of day N to noon of day N + 1
 * it is the night of the evening N, so a night saved at 00:30 or in the morning still belongs to the prayer of the evening before (it used
 * to land on the next civil day and take that night's place). Noon, not sunset, because the screen plans tonight's reading in the
 * afternoon as well.
 *
 * The night of Ramadan comes before its day: night 1 is the evening before 1 Ramadan, the last night is the evening before the last day.
 * So the number of the night of evening E is the day of Ramadan of E + 1.
 */
object TarawihNights {
    /** From this minute of the civil day on, it is the night of this day's evening; before it, the night of the evening before. */
    const val EVENING_FROM_MINUTE = 12 * 60

    /** The evening (epoch day) a moment of [epochDay] at [minuteOfDay] belongs to. */
    fun eveningOf(epochDay: Int, minuteOfDay: Int): Int = if (minuteOfDay >= EVENING_FROM_MINUTE) epochDay else epochDay - 1

    /** The night of Ramadan whose next day has [seasonsOfNextDay], or null when that day is not in Ramadan. Pure. */
    fun nightFromNextDay(seasonsOfNextDay: List<Season>): Int? =
        seasonsOfNextDay.firstNotNullOfOrNull { (it as? Season.Ramadan)?.day }

    /** The night of Ramadan of [evening] (1..30), or null when that evening is not a Ramadan night. */
    fun night(calendar: IslamicCalendar, evening: Int): Int? = nightFromNextDay(calendar.seasonsOn(evening + 1))

    /** The night of Ramadan of now ([epochDay] at [minuteOfDay]), or null outside the nights of Ramadan. */
    fun nightNow(calendar: IslamicCalendar, epochDay: Int, minuteOfDay: Int): Int? = night(calendar, eveningOf(epochDay, minuteOfDay))

    /** The juz usually read on [night] when the mosque reads one juz a night (night 1 → juz 1). */
    fun juzOfNight(night: Int): Int = night.coerceIn(1, JuzIndex.COUNT)

    /**
     * Where tonight most likely ends when it starts at [fromSurah]:[fromAyah]: the end of tonight's juz ([night]) when that lies ahead,
     * otherwise the end of the juz the start is in. Never before the start, so the preset is never a one-ayah "night".
     */
    fun plannedEnd(fromSurah: Int, fromAyah: Int, night: Int?): Pair<Int, Int> {
        val own = JuzIndex.range(JuzIndex.juzOf(fromSurah, fromAyah))
        val planned = night?.let { JuzIndex.range(juzOfNight(it)) }
        val end = if (planned != null && compare(planned.endSurah, planned.endAyah, fromSurah, fromAyah) >= 0) planned else own
        return end.endSurah to end.endAyah
    }

    /** The first ayah of tonight's juz, for the preset when there is no night yet. */
    fun plannedStart(night: Int): Pair<Int, Int> = JuzIndex.range(juzOfNight(night)).let { it.startSurah to it.startAyah }

    private fun compare(surahA: Int, ayahA: Int, surahB: Int, ayahB: Int): Int =
        if (surahA != surahB) surahA.compareTo(surahB) else ayahA.compareTo(ayahB)
}
