package tj.app.quran_todo.ui.today

import tj.app.quran_todo.ui.platform.MemoryKeyValueStore
import tj.app.quran_todo.ui.state.OnboardingGoal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GoalsTest {
    private fun resolve(
        stored: Set<Goal>? = null,
        onboarding: Set<String> = emptySet(),
        hasPlan: Boolean = false,
        hasKhatm: Boolean = false,
    ) = GoalsResolver.resolve(stored, onboarding, hasPlan, hasKhatm)

    @Test
    fun storedGoalsAlwaysWin() {
        assertEquals(setOf(Goal.MEANING), resolve(stored = setOf(Goal.MEANING), onboarding = setOf(OnboardingGoal.MEMORIZE), hasPlan = true, hasKhatm = true))
        assertEquals(emptySet(), resolve(stored = emptySet(), hasPlan = true))
    }

    @Test
    fun onboardingGoalsMapToGoals() {
        assertEquals(setOf(Goal.MEMORIZE), resolve(onboarding = setOf(OnboardingGoal.MEMORIZE)))
        assertEquals(setOf(Goal.READ), resolve(onboarding = setOf(OnboardingGoal.READ)))
        assertEquals(setOf(Goal.READ), resolve(onboarding = setOf(OnboardingGoal.LISTEN)))
        assertEquals(setOf(Goal.READ), resolve(onboarding = setOf(OnboardingGoal.READ, OnboardingGoal.LISTEN)))
    }

    @Test
    fun anExistingPlanOrKhatmGivesItsGoal() {
        assertEquals(setOf(Goal.MEMORIZE), resolve(hasPlan = true))
        assertEquals(setOf(Goal.READ), resolve(hasKhatm = true))
        assertEquals(setOf(Goal.MEMORIZE, Goal.READ), resolve(hasPlan = true, hasKhatm = true))
    }

    @Test
    fun signalsAreAddedTogether() {
        assertEquals(setOf(Goal.MEMORIZE, Goal.READ), resolve(onboarding = setOf(OnboardingGoal.MEMORIZE), hasKhatm = true))
        assertEquals(setOf(Goal.READ, Goal.MEMORIZE), resolve(onboarding = setOf(OnboardingGoal.READ), hasPlan = true))
    }

    @Test
    fun nothingAtAllGivesReadAndMeaning() {
        assertEquals(setOf(Goal.READ, Goal.MEANING), resolve())
        assertEquals(setOf(Goal.READ, Goal.MEANING), resolve(onboarding = setOf("unknown")))
    }

    @Test
    fun measuresAreClampedAndHaveDefaults() {
        assertEquals(2, GoalMeasure.PAGES_DEFAULT)
        assertEquals(5, GoalMeasure.AYAHS_DEFAULT)
        assertEquals(6, GoalMeasure.MINUTES_DEFAULT)
        assertEquals(1, GoalMeasure.pages(0))
        assertEquals(20, GoalMeasure.pages(99))
        assertEquals(1, GoalMeasure.ayahs(-3))
        assertEquals(50, GoalMeasure.ayahs(51))
        assertEquals(3, GoalMeasure.minutes(1))
        assertEquals(30, GoalMeasure.minutes(31))
        assertEquals(7, GoalMeasure.pages(7))
    }

    @Test
    fun goalsEncodeInTheOrderOfTheEnumAndDropUnknownNames() {
        assertEquals("read,meaning,memorize", Goal.encode(setOf(Goal.MEMORIZE, Goal.READ, Goal.MEANING)))
        assertEquals(setOf(Goal.READ, Goal.MEMORIZE), Goal.decode("memorize, nonsense ,read"))
        assertEquals(emptySet(), Goal.decode(""))
        assertEquals(emptySet(), Goal.decode(null))
    }

    @Test
    fun prefsReadDefaultsAndKeepWhatIsSaved() {
        val store = MemoryKeyValueStore()
        val prefs = TodayPrefs(store)
        val fresh = prefs.settings.value
        assertNull(fresh.storedGoals)
        assertNull(fresh.storedCards)
        assertTrue(fresh.todayVisible)
        assertTrue(fresh.todayFirst)
        assertEquals(GoalMeasure.PAGES_DEFAULT, fresh.pages)

        prefs.saveGoals(setOf(Goal.MEMORIZE))
        prefs.setPages(99)
        prefs.setAyahs(0)
        prefs.setMinutes(10)
        prefs.saveCards(listOf(TodayCardId.PLAN, TodayCardId.LESSON, TodayCardId.PLAN))
        prefs.setTodayVisible(false)
        prefs.setTodayFirst(false)

        val again = TodayPrefs(store).settings.value
        assertEquals(setOf(Goal.MEMORIZE), again.storedGoals)
        assertEquals(20, again.pages)
        assertEquals(1, again.ayahs)
        assertEquals(10, again.minutes)
        assertEquals(listOf(TodayCardId.PLAN, TodayCardId.LESSON), again.storedCards)
        assertFalse(again.todayVisible)
        assertFalse(again.todayFirst)
        assertEquals(prefs.settings.value, again)

        prefs.resetCards()
        assertNull(TodayPrefs(store).settings.value.storedCards)
    }

    @Test
    fun resolverStateIsExplicitOnlyOnceSaved() {
        val prefs = TodayPrefs(MemoryKeyValueStore())
        val derived = GoalsResolver.state(prefs.settings.value, emptySet(), hasPlan = true, hasKhatm = false)
        assertFalse(derived.explicit)
        assertEquals(setOf(Goal.MEMORIZE), derived.enabled)
        prefs.saveGoals(setOf(Goal.READ))
        val saved = GoalsResolver.state(prefs.settings.value, emptySet(), hasPlan = true, hasKhatm = false)
        assertTrue(saved.explicit)
        assertEquals(setOf(Goal.READ), saved.enabled)
    }

    @Test
    fun theTipComesOnTheThirdDistinctDay() {
        assertEquals(1, TodayTip.countUse(0, 0, 100))
        assertEquals(1, TodayTip.countUse(1, 100, 100))
        assertEquals(2, TodayTip.countUse(1, 100, 101))
        assertEquals(3, TodayTip.countUse(2, 101, 105))
        assertFalse(TodayTip.visible(2, dismissed = false))
        assertTrue(TodayTip.visible(3, dismissed = false))
        assertFalse(TodayTip.visible(9, dismissed = true))

        val prefs = TodayPrefs(MemoryKeyValueStore())
        prefs.recordUseDay(10)
        prefs.recordUseDay(10)
        prefs.recordUseDay(11)
        assertEquals(2, prefs.settings.value.useDays)
        prefs.recordUseDay(15)
        assertEquals(3, prefs.settings.value.useDays)
        assertTrue(TodayTip.visible(prefs.settings.value.useDays, prefs.settings.value.tipDismissed))
        prefs.dismissTip()
        assertFalse(TodayTip.visible(prefs.settings.value.useDays, prefs.settings.value.tipDismissed))
    }

    @Test
    fun allDoneDayIsRemembered() {
        val prefs = TodayPrefs(MemoryKeyValueStore())
        assertEquals(0, prefs.settings.value.allDoneDay)
        prefs.markAllDone(20500)
        assertEquals(20500, prefs.settings.value.allDoneDay)
    }
}
