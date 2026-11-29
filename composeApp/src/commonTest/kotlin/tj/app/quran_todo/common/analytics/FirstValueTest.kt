package tj.app.quran_todo.common.analytics

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import tj.app.quran_todo.ui.platform.MemoryKeyValueStore

class FirstValueTest {
    private var day = 20_000
    private val store = MemoryKeyValueStore()
    private val logged = mutableListOf<String>()
    private fun firstValue() = FirstValue(store, { day }, { logged += it })

    @Test
    fun aLessonFiresOnceForTheInstall() {
        val value = firstValue()
        value.lessonCompleted()
        value.lessonCompleted()
        value.feedAyahs(9)
        assertEquals(listOf(AnalyticsValues.FIRST_VALUE_LESSON), logged)
        assertTrue(value.reached)
        // A new start of the app does not fire it again.
        firstValue().lessonCompleted()
        assertEquals(1, logged.size)
    }

    @Test
    fun twoPagesOnTheDayOfInstallFire() {
        val value = firstValue()
        value.readingToday(10)
        assertTrue(logged.isEmpty())
        value.readingToday(20)
        assertEquals(listOf(AnalyticsValues.FIRST_VALUE_PAGES), logged)
    }

    @Test
    fun fiveFeedAyahsCountOnlyOnTheDayOfInstall() {
        val value = firstValue()
        value.feedAyahs(4)
        assertFalse(value.reached)
        day += 1
        value.feedAyahs(5)
        assertTrue(logged.isEmpty(), "a later day is not the day of install")
        day -= 1
        value.feedAyahs(5)
        assertEquals(listOf(AnalyticsValues.FIRST_VALUE_FEED), logged)
    }

    @Test
    fun theLedgerReportsReadingToIt() {
        val ledger = UsageLedger(store, today = { day })
        ledger.add(UsageKind.READING, 25)
        assertTrue(ledger.firstValue.reached)
    }

    @Test
    fun theEventsAreInTheCatalog() {
        val names = AnalyticsEvents.all.map { it.name }
        listOf("goal_day_completed", "first_value_reached", "share_link_opened").forEach { assertTrue(it in names, it) }
        assertTrue(AnalyticsValues.FIRST_VALUE_PAGES in AnalyticsValues.all)
    }
}
