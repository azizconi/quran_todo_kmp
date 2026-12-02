package tj.app.quran_todo.ui.today

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TabConfigTest {
    private val todayFirst = TabConfig(todayVisible = true, todayFirst = true)
    private val todaySecond = TabConfig(todayVisible = true, todayFirst = false)
    private val hidden = TabConfig(todayVisible = false, todayFirst = true)

    @Test
    fun orderFollowsTheSettings() {
        assertEquals(listOf(TabId.TODAY, TabId.QURAN, TabId.SETTINGS), todayFirst.order())
        assertEquals(listOf(TabId.QURAN, TabId.TODAY, TabId.SETTINGS), todaySecond.order())
        assertEquals(listOf(TabId.QURAN, TabId.SETTINGS), hidden.order())
        assertEquals(listOf(TabId.QURAN, TabId.SETTINGS), hidden.copy(todayFirst = false).order())
        assertEquals(TabConfig(), TabConfig.Default)
        assertEquals(todayFirst.order(), TabConfig.Default.order())
    }

    @Test
    fun settingsAreAlwaysLastAndQuranAlwaysThere() {
        for (config in listOf(todayFirst, todaySecond, hidden)) {
            assertEquals(TabId.SETTINGS, config.order().last())
            assertEquals(true, TabId.QURAN in config.order())
        }
    }

    @Test
    fun theLaunchTabIsTheFirstOnTheBar() {
        assertEquals(TabId.TODAY, todayFirst.launchTab())
        assertEquals(TabId.QURAN, todaySecond.launchTab())
        assertEquals(TabId.QURAN, hidden.launchTab())
    }

    @Test
    fun backLeadsToTheLaunchTabAndTheLaunchTabLeavesTheApp() {
        assertEquals(TabId.TODAY, todayFirst.backTarget(TabId.QURAN))
        assertEquals(TabId.TODAY, todayFirst.backTarget(TabId.SETTINGS))
        assertNull(todayFirst.backTarget(TabId.TODAY))
        assertEquals(TabId.QURAN, todaySecond.backTarget(TabId.TODAY))
        assertNull(todaySecond.backTarget(TabId.QURAN))
        assertEquals(TabId.QURAN, hidden.backTarget(TabId.SETTINGS))
        assertNull(hidden.backTarget(TabId.QURAN))
    }

    @Test
    fun aHiddenTodayResolvesToTheQuran() {
        assertEquals(TabId.TODAY, todayFirst.resolve(TabId.TODAY))
        assertEquals(TabId.QURAN, hidden.resolve(TabId.TODAY))
        assertEquals(TabId.SETTINGS, hidden.resolve(TabId.SETTINGS))
    }

    @Test
    fun aSavedTabIsRestoredByKeyNotByPosition() {
        assertEquals(TabId.SETTINGS, todayFirst.restore("settings"))
        assertEquals(TabId.QURAN, hidden.restore("today"))
        assertEquals(TabId.TODAY, todayFirst.restore(null))
        assertEquals(TabId.QURAN, hidden.restore("garbage"))
        assertEquals(TabId.TODAY, TabId.fromKey("today"))
        assertNull(TabId.fromKey("lesson"))
    }

    @Test
    fun tabsKeepTheirReportNames() {
        assertEquals(listOf("today", "quran", "tab_settings"), TabId.entries.map { it.screenName })
    }
}
