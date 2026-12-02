package tj.app.quran_todo.ui.today

import kotlin.test.Test
import kotlin.test.assertEquals
import tj.app.quran_todo.common.analytics.UsageLedger
import tj.app.quran_todo.ui.platform.MemoryKeyValueStore

/** The counters of the usage ledger follow the distinct pages and meanings that [DailyActivity] records, never a repeat. */
class DailyActivityUsageTest {
    private var day = 100
    private val store = MemoryKeyValueStore()
    private val ledger = UsageLedger(store, today = { day })
    private val activity = DailyActivity(TodayPrefs(store), ledger) { day }

    @Test
    fun aNewPageCountsOnceAsReading() {
        activity.recordPage(5)
        activity.recordPage(5)
        activity.recordPage(6)
        assertEquals(2 * UsageLedger.AYAHS_PER_PAGE, ledger.totals(1).reading)
    }

    @Test
    fun aNewMeaningCountsOnce() {
        activity.recordMeaningIndex(10)
        activity.recordMeaningIndex(10)
        activity.recordMeaningIndex(11)
        assertEquals(2, ledger.totals(1).meaning)
    }

    @Test
    fun theSamePageOnANewDayCountsAgain() {
        activity.recordPage(5)
        day++
        activity.recordPage(5)
        assertEquals(2 * UsageLedger.AYAHS_PER_PAGE, ledger.totals(28).reading)
    }

    @Test
    fun placesThatDoNotExistCountForNothing() {
        activity.recordPage(0)
        activity.recordPage(605)
        activity.recordMeaningIndex(-1)
        assertEquals(0, ledger.totals(1).activeDays)
    }
}
