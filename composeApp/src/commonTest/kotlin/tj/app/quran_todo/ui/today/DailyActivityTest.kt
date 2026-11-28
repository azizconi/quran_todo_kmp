package tj.app.quran_todo.ui.today

import tj.app.quran_todo.ui.platform.MemoryKeyValueStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DailyActivityTest {
    private var day = 100
    private val store = MemoryKeyValueStore()
    private val prefs = TodayPrefs(store)
    private val activity = DailyActivity(prefs) { day }

    @Test
    fun pagesAreDistinct() {
        activity.recordPage(5)
        activity.recordPage(5)
        activity.recordPage(6)
        assertEquals(setOf(5, 6), activity.state.value.pages)
        assertEquals(100, activity.state.value.day)
    }

    @Test
    fun placesThatDoNotExistAreIgnored() {
        activity.recordPage(0)
        activity.recordPage(605)
        activity.recordMeaningIndex(-1)
        activity.recordMeaningIndex(6236)
        activity.recordMeaning(115, 1)
        activity.recordMeaning(2, 287)
        assertTrue(activity.state.value.pages.isEmpty())
        assertTrue(activity.state.value.ayahs.isEmpty())
    }

    @Test
    fun ayahsAreDistinctAndOpenedPlacesMapToTheFeedIndex() {
        activity.recordMeaningIndex(0)
        activity.recordMeaningIndex(0)
        activity.recordMeaning(1, 1)
        activity.recordMeaning(1, 2)
        activity.recordMeaning(2, 1)
        assertEquals(setOf(0, 1, 7), activity.state.value.ayahs)
    }

    @Test
    fun theDayRollsOverLazily() {
        activity.recordPage(1)
        activity.recordMeaningIndex(3)
        day = 101
        // nothing was recorded yet: reading through `on` shows an empty day
        assertEquals(DayActivityState(day = 101), activity.state.value.on(101))
        activity.recordPage(2)
        assertEquals(DayActivityState(day = 101, pages = setOf(2)), activity.state.value)
    }

    @Test
    fun activityIsStoredAndComesBackOnTheSameDayOnly() {
        activity.recordPage(10)
        activity.recordMeaningIndex(42)
        val same = DailyActivity(TodayPrefs(store)) { 100 }
        assertEquals(setOf(10), same.state.value.pages)
        assertEquals(setOf(42), same.state.value.ayahs)
        val nextDay = DailyActivity(TodayPrefs(store)) { 101 }
        assertTrue(nextDay.state.value.pages.isEmpty())
        assertEquals(101, nextDay.state.value.day)
    }

    @Test
    fun listsAreCapped() {
        for (page in 1..DailyActivity.MAX_PAGES) activity.recordPage(page)
        assertEquals(604, activity.state.value.pages.size)
        activity.recordPage(1)
        assertEquals(604, activity.state.value.pages.size)
        for (index in 0 until DailyActivity.MAX_AYAHS) activity.recordMeaningIndex(index)
        assertEquals(6236, activity.state.value.ayahs.size)
    }
}
