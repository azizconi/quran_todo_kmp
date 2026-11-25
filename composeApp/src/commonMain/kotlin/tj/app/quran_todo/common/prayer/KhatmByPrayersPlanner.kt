package tj.app.quran_todo.common.prayer

import kotlinx.datetime.LocalDate

/** One reading slot: pages [startPage]..[endPage] (1-based, inclusive) after [prayer] on [date]. */
data class KhatmSlot(
    val date: LocalDate,
    val prayer: PrayerName,
    val startPage: Int,
    val endPage: Int,
) {
    val pageCount: Int get() = endPage - startPage + 1
}

/** Where the reader stands against the plan; see [KhatmByPrayersPlanner.progress]. */
data class KhatmProgress(
    /** The next slot to read (the first slot after the last passed prayer), or null when the plan is over. */
    val nextSlot: KhatmSlot?,
    /** The last page the plan expects to be read by now (the pages already read when no slot is due yet). */
    val expectedPagesRead: Int,
    /** Expected minus actual: positive = pages behind, negative = pages ahead, 0 = on track. */
    val pagesBehind: Int,
)

/**
 * "Khatm by prayers": spreads the pages left over the days between a start date and an end date (e.g. Eid al-Fitr),
 * one slot after each chosen prayer. Pure Kotlin, no platform code.
 */
object KhatmByPrayersPlanner {
    const val MADINAH_MUSHAF_PAGES = 604

    /** Fajr, Dhuhr, Asr, Maghrib, Isha: the order of a day. Sunrise is not a prayer and cannot be chosen. */
    val FIVE_PRAYERS: List<PrayerName> =
        listOf(PrayerName.FAJR, PrayerName.DHUHR, PrayerName.ASR, PrayerName.MAGHRIB, PrayerName.ISHA)

    /**
     * Builds the schedule for the pages left, [totalPages] - [pagesRead], over every slot from [startDate] to [endDate]
     * (both inclusive). The remainder goes to the earliest slots: 10 pages over 3 slots is 4, 3, 3.
     *
     * @param pagesRead pages already read; the plan starts at page pagesRead + 1.
     * @param prayers prayers the user reads after (default all five); order and duplicates are ignored.
     * @param firstPrayerOnStartDate when starting mid-day: the first prayer of [startDate] that is still ahead; earlier
     * ones on that day are skipped. Defaults to the first chosen prayer (the whole day counts).
     * @return the slots in time order, empty when nothing is left to read or no slot remains.
     */
    fun plan(
        startDate: LocalDate,
        endDate: LocalDate,
        pagesRead: Int = 0,
        totalPages: Int = MADINAH_MUSHAF_PAGES,
        prayers: Collection<PrayerName> = FIVE_PRAYERS,
        firstPrayerOnStartDate: PrayerName? = null,
    ): List<KhatmSlot> {
        require(totalPages > 0) { "totalPages must be positive" }
        require(PrayerName.SUNRISE !in prayers) { "Sunrise is not a prayer" }
        val order = FIVE_PRAYERS.filter { it in prayers }
        require(order.isNotEmpty()) { "Choose at least one prayer" }
        if (endDate < startDate) return emptyList()

        val remaining = totalPages - pagesRead.coerceIn(0, totalPages)
        val slotKeys = ArrayList<Pair<LocalDate, PrayerName>>()
        var day = startDate
        while (day <= endDate) {
            for (prayer in order) {
                val skipped = day == startDate && firstPrayerOnStartDate != null &&
                    FIVE_PRAYERS.indexOf(prayer) < FIVE_PRAYERS.indexOf(firstPrayerOnStartDate)
                if (!skipped) slotKeys += day to prayer
            }
            day = LocalDate.fromEpochDays(day.toEpochDays() + 1)
        }
        if (remaining == 0 || slotKeys.isEmpty()) return emptyList()

        val base = remaining / slotKeys.size
        val extra = remaining % slotKeys.size
        var next = totalPages - remaining + 1
        return slotKeys.mapIndexedNotNull { index, (date, prayer) ->
            val count = base + if (index < extra) 1 else 0
            if (count == 0) return@mapIndexedNotNull null
            KhatmSlot(date, prayer, next, next + count - 1).also { next += count }
        }
    }

    /**
     * Compares the reader's actual progress with the plan.
     *
     * @param schedule the plan from [plan].
     * @param initialPagesRead pages read when the plan was made (used while no slot is due yet).
     * @param date today.
     * @param lastPassedPrayer the latest prayer of [date] whose time has come, or null before Fajr; slots up to and
     * including it are due.
     * @param pagesRead the page the reader is really at now.
     */
    fun progress(
        schedule: List<KhatmSlot>,
        initialPagesRead: Int,
        date: LocalDate,
        lastPassedPrayer: PrayerName?,
        pagesRead: Int,
    ): KhatmProgress {
        val limit = lastPassedPrayer?.let { FIVE_PRAYERS.indexOf(it) } ?: -1
        fun due(slot: KhatmSlot): Boolean =
            slot.date < date || (slot.date == date && FIVE_PRAYERS.indexOf(slot.prayer) <= limit)

        val expected = schedule.lastOrNull { due(it) }?.endPage ?: initialPagesRead
        return KhatmProgress(
            nextSlot = schedule.firstOrNull { !due(it) },
            expectedPagesRead = expected,
            pagesBehind = expected - pagesRead,
        )
    }
}
