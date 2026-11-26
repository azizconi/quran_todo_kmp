package tj.app.quran_todo.season

/**
 * What the season screens need from the Islamic calendar (package J). Package S builds the real calendar (`IslamicCalendar` with the
 * country correction and the user's offset); until it is merged [HijriSeasonSource] (SeasonSourceAdapter.kt) answers from the Umm al-Qura
 * converter. At the merge only the binding in `seasonModule` changes.
 */
interface SeasonSource {
    /** Every season that [epochDay] belongs to (a Friday in Ramadan: Ramadan and Friday). Empty on an ordinary day. */
    fun seasonsOn(epochDay: Int): List<Season>

    /** From 7 days before Ramadan to 3 days after Eid al-Fitr: the days the "ramadan" offering of RevenueCat is shown. */
    fun isRamadanOfferWindow(epochDay: Int): Boolean
}
