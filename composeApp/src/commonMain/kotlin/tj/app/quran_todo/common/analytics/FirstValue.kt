package tj.app.quran_todo.common.analytics

import tj.app.quran_todo.ui.platform.KeyValueStore

/**
 * `first_value_reached`: the first moment the app gave the person something, logged once per install with the way it happened
 * ([AnalyticsValues.FIRST_VALUE_LESSON], `_PAGES` or `_FEED`). The ways: a lesson finished (any day), two pages read, five ayahs seen in
 * "Scroll" (both on the day the counters first ran, the day of install). The flag is kept in [store]; the event goes through the
 * consent gate of [AppTelemetry] like every other, so without consent nothing leaves the device (the flag is still set).
 */
class FirstValue(
    private val store: KeyValueStore,
    private val today: () -> Int,
    private val log: (source: String) -> Unit = { source ->
        AppTelemetry.logEvent(AnalyticsEvents.FIRST_VALUE_REACHED, mapOf(AnalyticsParams.SOURCE to source))
    },
) {
    /** The day the counters first ran: the "day of install" of the reading rules. Written once. */
    private val installDay: Int = store.getInt(KEY_DAY, 0).takeIf { it > 0 } ?: today().also { store.putInt(KEY_DAY, it) }

    val reached: Boolean get() = store.getBoolean(KEY_REACHED, false)

    /** A lesson was finished. */
    fun lessonCompleted() = reach(AnalyticsValues.FIRST_VALUE_LESSON)

    /** [ayahsInFeed] ayahs were seen in "Scroll" today (a running total of the day, not a delta). */
    fun feedAyahs(ayahsInFeed: Int) {
        if (ayahsInFeed >= FEED_AYAHS && today() == installDay) reach(AnalyticsValues.FIRST_VALUE_FEED)
    }

    /** The ledger's reading of today, in ayahs (a page counts as [UsageLedger.AYAHS_PER_PAGE]): two pages are enough. */
    internal fun readingToday(ayahs: Long) {
        if (ayahs >= PAGES * UsageLedger.AYAHS_PER_PAGE && today() == installDay) reach(AnalyticsValues.FIRST_VALUE_PAGES)
    }

    private fun reach(source: String) {
        if (reached) return
        store.putBoolean(KEY_REACHED, true)
        log(source)
    }

    private companion object {
        const val KEY_REACHED = "first_value_reached_v1"
        const val KEY_DAY = "first_value_install_day_v1"
        const val PAGES = 2
        const val FEED_AYAHS = 5
    }
}
