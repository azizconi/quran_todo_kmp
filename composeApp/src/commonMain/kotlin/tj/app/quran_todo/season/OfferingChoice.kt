package tj.app.quran_todo.season

/**
 * Which RevenueCat offering the paywall loads (iOS). The "ramadan" offering is picked by the date, so nobody has to switch it by hand
 * in the RevenueCat dashboard: [IslamicCalendar.isRamadanOfferWindow] says when. Pure.
 */
object OfferingChoice {
    const val RAMADAN = "ramadan"
    const val DEFAULT = "default"

    /**
     * @param offerWindow today is inside the offer window of Ramadan.
     * @param available the identifiers of the offerings the store returned.
     * @param currentId the identifier of the offering that RevenueCat marks as current (may be null).
     * @return the identifier to use, or null when the store returned nothing to choose from.
     */
    fun choose(offerWindow: Boolean, available: List<String>, currentId: String?): String? {
        if (offerWindow && RAMADAN in available) return RAMADAN
        // Outside the window a "ramadan" offering that is still current in the dashboard is not offered.
        if (currentId != null && currentId != RAMADAN && currentId in available) return currentId
        if (DEFAULT in available) return DEFAULT
        return available.firstOrNull { it != RAMADAN }
    }
}
