package tj.app.quran_todo.ui.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.data.translation.TranslationUpgradeOffer
import tj.app.quran_todo.data.translation.TranslationUpgradeSource
import tj.app.quran_todo.ui.onboarding.FinishResult
import tj.app.quran_todo.ui.platform.MemoryKeyValueStore
import tj.app.quran_todo.ui.state.OnboardingGoal
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.state.testUiPrefs
import tj.app.quran_todo.ui.today.Goal
import tj.app.quran_todo.ui.today.GoalMeasure
import tj.app.quran_todo.ui.today.TabId
import tj.app.quran_todo.ui.today.TodayCardId
import tj.app.quran_todo.ui.today.TodayLayout
import tj.app.quran_todo.ui.today.TodayPrefs
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class UpdateWelcomeViewModelTest {
    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private class FakeTranslation(var offer: TranslationUpgradeOffer? = null, var failKeep: Boolean = false) : TranslationUpgradeSource {
        val kept = mutableListOf<TranslationUpgradeOffer>()
        override suspend fun offer(): TranslationUpgradeOffer? = offer
        override suspend fun keepPrevious(offer: TranslationUpgradeOffer) {
            if (failKeep) error("settings are locked")
            kept += offer
        }
    }

    private class Fixture(
        val store: MemoryKeyValueStore = MemoryKeyValueStore(),
        hasPlan: Boolean = false,
        hasKhatm: Boolean = false,
        val translation: FakeTranslation = FakeTranslation(),
    ) {
        val uiPrefs = testUiPrefs(store)
        val todayPrefs = TodayPrefs(store)
        val plan = MutableStateFlow(hasPlan)
        val khatm = MutableStateFlow(hasKhatm)
        val vm = UpdateWelcomeViewModel(uiPrefs, todayPrefs, plan, khatm, MutableStateFlow(null), translation)
    }

    private val offer = TranslationUpgradeOffer(AppLanguage.TG, "tg.tajik_arifi", "Ориф Арифи", "tg.ayati", canKeepPrevious = true, previousEditionName = "Аяти")

    // -- the values the welcome starts with ---------------------------------------------------------------------------

    @Test
    fun startsFromTheGoalsTheOlderVersionImplies() {
        val f = Fixture(hasPlan = true)
        val ui = f.vm.ui.value
        assertTrue(ui.loaded)
        assertEquals(setOf(Goal.MEMORIZE), ui.goals)
        assertEquals(UpdateStep.Changes, ui.step)
        assertFalse(ui.analytics, "the statistics are off until the person turns them on")
    }

    @Test
    fun anOnboardingGoalAndAReadingPlanAreAddedTogether() {
        val store = MemoryKeyValueStore()
        testUiPrefs(store).setOnboardingGoals(setOf(OnboardingGoal.MEMORIZE))
        val f = Fixture(store = store, hasKhatm = true)
        assertEquals(setOf(Goal.MEMORIZE, Goal.READ), f.vm.ui.value.goals)
    }

    @Test
    fun nothingKnownGivesReadingAndMeaning() {
        val f = Fixture()
        assertEquals(setOf(Goal.READ, Goal.MEANING), f.vm.ui.value.goals)
    }

    @Test
    fun startsFromTheSavedMeasuresAndTabs() {
        val store = MemoryKeyValueStore()
        val today = TodayPrefs(store)
        today.setPages(7)
        today.setAyahs(12)
        today.setMinutes(15)
        today.setTodayVisible(false)
        today.setTodayFirst(false)
        val ui = Fixture(store = store).vm.ui.value
        assertEquals(7, ui.pages)
        assertEquals(12, ui.ayahs)
        assertEquals(15, ui.minutes)
        assertFalse(ui.todayVisible)
        assertFalse(ui.todayFirst)
    }

    @Test
    fun theSavedStateFollowsThePlanUntilTheGoalsAreSaved() {
        val f = Fixture()
        assertEquals(setOf(Goal.READ, Goal.MEANING), f.vm.ui.value.goals)
        f.plan.value = true
        assertEquals(setOf(Goal.MEMORIZE), f.vm.ui.value.goals)
        // An edit of the person wins over what is derived.
        f.vm.toggleGoal(Goal.READ)
        assertEquals(setOf(Goal.MEMORIZE, Goal.READ), f.vm.ui.value.goals)
    }

    @Test
    fun theMinutesAreTheLessonEstimateUntilTheyAreSavedLikeOnToday() = runTest {
        val store = MemoryKeyValueStore()
        val estimate = MutableStateFlow<Int?>(5)
        val vm = UpdateWelcomeViewModel(testUiPrefs(store), TodayPrefs(store), MutableStateFlow(true), MutableStateFlow(false), MutableStateFlow(null), FakeTranslation(), estimate)
        assertEquals(5, vm.ui.value.minutes, "Today shows the estimate, so the picture does too")
        assertEquals(5, vm.ui.value.preview.rings.first { it.goal == Goal.MEMORIZE }.target)
        vm.setMinutes(10)
        assertEquals(10, vm.ui.value.minutes, "an edit of the person wins")
        // Untouched minutes are not written as if the person had chosen them.
        val untouched = UpdateWelcomeViewModel(testUiPrefs(store), TodayPrefs(store), MutableStateFlow(true), MutableStateFlow(false), MutableStateFlow(null), FakeTranslation(), estimate)
        untouched.finish()
        assertFalse(TodayPrefs(store).settings.value.minutesSaved)
    }

    @Test
    fun savedMinutesWinOverTheLessonEstimate() {
        val store = MemoryKeyValueStore()
        TodayPrefs(store).setMinutes(12)
        val vm = UpdateWelcomeViewModel(testUiPrefs(store), TodayPrefs(store), MutableStateFlow(true), MutableStateFlow(false), MutableStateFlow(null), FakeTranslation(), MutableStateFlow(5))
        assertEquals(12, vm.ui.value.minutes)
    }

    // -- keep as it is ------------------------------------------------------------------------------------------------

    @Test
    fun skipWritesOnlyTheTwoFlags() {
        val f = Fixture(hasPlan = true)
        f.vm.toggleGoal(Goal.READ)
        f.vm.setPages(9)
        f.vm.setTodayVisible(false)
        f.vm.skip()
        // Nothing of the edits is written.
        assertNull(f.todayPrefs.settings.value.storedGoals)
        assertEquals(GoalMeasure.PAGES_DEFAULT, f.todayPrefs.settings.value.pages)
        assertTrue(f.todayPrefs.settings.value.todayVisible)
        assertNull(f.todayPrefs.settings.value.storedCards)
        // The welcome and the older sheet it replaces count as seen.
        assertTrue(f.uiPrefs.updateWelcomeShown())
        assertTrue(f.store.getBoolean(UiPrefs.KEY_WHATS_NEW_SHOWN, false))
        assertTrue(f.store.getBoolean(UiPrefs.KEY_UPDATE_WELCOME_SHOWN, false))
        assertEquals("update_welcome_v3_shown", UiPrefs.KEY_UPDATE_WELCOME_SHOWN)
    }

    // -- the Quran is first for people who updated ---------------------------------------------------------------------

    @Test
    fun theQuranIsFirstUntilThePersonChoosesTheTabs() {
        val ui = Fixture().vm.ui.value
        assertFalse(ui.todayFirst, "people who update come to read")
        assertTrue(ui.todayVisible, "Today stays on the bar, second")
        assertEquals(listOf(TabId.QURAN, TabId.TODAY, TabId.SETTINGS), ui.preview.tabs.order())
    }

    @Test
    fun aStoredChoiceOfTheTabsIsNotOverridden() {
        val store = MemoryKeyValueStore()
        TodayPrefs(store).setTodayFirst(true)
        assertTrue(Fixture(store = store).vm.ui.value.todayFirst)
    }

    @Test
    fun skipWritesTheQuranFirstDefaultWhenNothingWasStored() {
        val f = Fixture()
        assertFalse(f.todayPrefs.settings.value.todayFirstStored)
        f.vm.skip()
        assertTrue(f.todayPrefs.settings.value.todayFirstStored)
        assertFalse(f.todayPrefs.settings.value.todayFirst)
        // The older stored value of the tabs is read back the same way after a restart.
        assertFalse(TodayPrefs(f.store).settings.value.todayFirst)
    }

    @Test
    fun skipLeavesAStoredTodayFirstAlone() {
        val store = MemoryKeyValueStore()
        TodayPrefs(store).setTodayFirst(true)
        val f = Fixture(store = store)
        f.vm.skip()
        assertTrue(f.todayPrefs.settings.value.todayFirst)
    }

    @Test
    fun finishWithoutEditsAlsoWritesTheQuranFirstDefault() = runTest {
        val f = Fixture()
        assertEquals(FinishResult.Done, f.vm.finish())
        assertTrue(f.todayPrefs.settings.value.todayFirstStored)
        assertFalse(f.todayPrefs.settings.value.todayFirst)
        assertTrue(f.todayPrefs.settings.value.todayVisible)
    }

    @Test
    fun theUpdaterGetsTheQuranFirstAsSoonAsTheWelcomeIsPending() {
        val store = MemoryKeyValueStore()
        val today = TodayPrefs(store)
        today.defaultQuranFirst()
        assertFalse(today.settings.value.todayFirst)
        assertTrue(today.settings.value.todayFirstStored)
        // Once the person chose Today first, the default never takes it back.
        today.setTodayFirst(true)
        today.defaultQuranFirst()
        assertTrue(today.settings.value.todayFirst)
    }

    @Test
    fun theFirstTabRuleOfTheGate() {
        assertFalse(UpdateWelcomeGate.startsTodayFirst(stored = false, value = true))
        assertTrue(UpdateWelcomeGate.startsTodayFirst(stored = true, value = true))
        assertFalse(UpdateWelcomeGate.startsTodayFirst(stored = true, value = false))
    }

    @Test
    fun finishWithoutEditsSavesTheFilledInGoalsAndLeavesTheCards() = runTest {
        val f = Fixture(hasPlan = true)
        assertEquals(FinishResult.Done, f.vm.finish())
        assertEquals(setOf(Goal.MEMORIZE), f.todayPrefs.settings.value.storedGoals)
        // The goals did not change, so the cards are not touched (still derived).
        assertNull(f.todayPrefs.settings.value.storedCards)
        // The minutes were never saved: the lesson's own estimate stays the measure.
        assertFalse(f.todayPrefs.settings.value.minutesSaved)
        assertTrue(f.uiPrefs.updateWelcomeShown())
    }

    // -- finish ---------------------------------------------------------------------------------------------------------

    @Test
    fun finishWritesGoalsMeasuresTabsAndCards() = runTest {
        val store = MemoryKeyValueStore()
        val today = TodayPrefs(store)
        today.saveCards(listOf(TodayCardId.LESSON, TodayCardId.NOTES, TodayCardId.MY_SURAHS, TodayCardId.CONTINUE))
        val f = Fixture(store = store, hasPlan = true)
        f.vm.toggleGoal(Goal.MEMORIZE)
        f.vm.toggleGoal(Goal.READ)
        f.vm.setPages(6)
        f.vm.setTodayVisible(false)
        f.vm.setTodayFirst(false)
        assertEquals(FinishResult.Done, f.vm.finish())
        val settings = f.todayPrefs.settings.value
        assertEquals(setOf(Goal.READ), settings.storedGoals)
        assertEquals(6, settings.pages)
        assertFalse(settings.todayVisible)
        assertFalse(settings.todayFirst)
        // The new default cards, and the card the person added themselves (NOTES) stays; the memorization cards go.
        assertEquals(TodayLayout.default(setOf(Goal.READ)) + TodayCardId.NOTES, settings.storedCards)
        assertEquals(listOf(TabId.QURAN, TabId.SETTINGS), settings.tabs.order())
    }

    @Test
    fun theMeasuresOfGoalsThatAreOffAreNotWritten() = runTest {
        val f = Fixture()
        f.vm.setMinutes(20)
        f.vm.setPages(5)
        f.vm.finish()
        // Goals are read and meaning: the minutes of the lesson are not written.
        assertFalse(f.todayPrefs.settings.value.minutesSaved)
        assertEquals(5, f.todayPrefs.settings.value.pages)
    }

    @Test
    fun finishIsIdempotent() = runTest {
        val f = Fixture(hasPlan = true)
        f.vm.setTodayVisible(false)
        assertEquals(FinishResult.Done, f.vm.finish())
        // Something else changes the screen afterwards; a second press (a double tap, a second call) writes nothing.
        f.todayPrefs.setTodayVisible(true)
        f.todayPrefs.saveGoals(setOf(Goal.READ))
        assertEquals(FinishResult.Done, f.vm.finish())
        assertTrue(f.todayPrefs.settings.value.todayVisible)
        assertEquals(setOf(Goal.READ), f.todayPrefs.settings.value.storedGoals)
    }

    @Test
    fun turningMemorizeOffRemovesItsCardsAndNeverTouchesThePlan() = runTest {
        val f = Fixture(hasPlan = true)
        val ui = f.vm.ui
        assertFalse(ui.value.showKeepPlanNote)
        f.vm.toggleGoal(Goal.MEMORIZE)
        f.vm.toggleGoal(Goal.READ)
        assertTrue(ui.value.showKeepPlanNote, "the note that the plan stays")
        f.vm.finish()
        // The memorization cards are gone from the visible list...
        val visible = TodayLayout.visible(f.todayPrefs.settings.value.storedCards, f.todayPrefs.settings.value.storedGoals.orEmpty())
        assertTrue(visible.none { it.goal == Goal.MEMORIZE })
        // ...and the plan is still there: the welcome has no way to write to it (it only reads the flag).
        assertTrue(f.plan.value)
        assertTrue(f.vm.ui.value.showKeepPlanNote)
    }

    @Test
    fun theStatisticsAreOnlyTurnedOnByTheSwitch() = runTest {
        val a = Fixture()
        a.vm.finish()
        assertFalse(a.uiPrefs.analyticsEnabled.value)
        val b = Fixture()
        b.vm.setAnalytics(true)
        assertTrue(b.vm.ui.value.analytics)
        b.vm.finish()
        assertTrue(b.uiPrefs.analyticsEnabled.value)
        // Skipping never turns it on.
        val c = Fixture()
        c.vm.setAnalytics(true)
        c.vm.skip()
        assertFalse(c.uiPrefs.analyticsEnabled.value)
    }

    // -- the translation ----------------------------------------------------------------------------------------------

    @Test
    fun theStubOffersNothing() {
        assertNull(Fixture().vm.ui.value.translation)
    }

    @Test
    fun keepingThePreviousTranslationGoesThroughTheSource() = runTest {
        val source = FakeTranslation(offer)
        val f = Fixture(translation = source)
        assertEquals(offer, f.vm.ui.value.translation)
        f.vm.keepPreviousTranslation(true)
        assertTrue(f.vm.ui.value.keepPreviousTranslation)
        f.vm.finish()
        assertEquals(listOf(offer), source.kept)
    }

    @Test
    fun withoutTheChoiceThePreviousTranslationIsNotRestored() = runTest {
        val source = FakeTranslation(offer)
        Fixture(translation = source).also { it.vm.finish() }
        assertEquals(emptyList(), source.kept)
    }

    @Test
    fun anEditionThePlatformDoesNotAllowCannotBeKept() = runTest {
        val denied = TranslationUpgradeOffer(AppLanguage.EN, "en.new", "New", "en.tanzil", canKeepPrevious = false)
        val source = FakeTranslation(denied)
        val f = Fixture(translation = source)
        f.vm.keepPreviousTranslation(true)
        assertFalse(f.vm.ui.value.keepPreviousTranslation)
        f.vm.finish()
        assertEquals(emptyList(), source.kept)
    }

    @Test
    fun aFailureLeavesTheFlagsOffAndTheButtonWorksAgain() = runTest {
        val source = FakeTranslation(offer, failKeep = true)
        val f = Fixture(hasPlan = true, translation = source)
        f.vm.keepPreviousTranslation(true)
        assertIs<FinishResult.Failed>(f.vm.finish())
        assertFalse(f.uiPrefs.updateWelcomeShown(), "the welcome is not marked as seen after a failure")
        assertFalse(f.vm.ui.value.finishing)
        source.failKeep = false
        assertEquals(FinishResult.Done, f.vm.finish())
        assertTrue(f.uiPrefs.updateWelcomeShown())
        assertEquals(1, source.kept.size)
    }

    // -- moving ---------------------------------------------------------------------------------------------------------

    @Test
    fun theStepsGoForwardAndBack() {
        val f = Fixture()
        assertFalse(f.vm.back(), "back on the first step is the caller's")
        f.vm.next()
        assertEquals(UpdateStep.Goals, f.vm.ui.value.step)
        f.vm.next()
        assertEquals(UpdateStep.Ready, f.vm.ui.value.step)
        f.vm.next()
        assertEquals(UpdateStep.Ready, f.vm.ui.value.step)
        assertTrue(f.vm.back())
        assertEquals(UpdateStep.Goals, f.vm.ui.value.step)
        assertEquals(1, f.vm.ui.value.stepIndex)
        assertEquals(3, f.vm.ui.value.stepCount)
    }

    @Test
    fun noStepForwardWithoutAGoal() {
        val f = Fixture()
        f.vm.next()
        f.vm.toggleGoal(Goal.READ)
        f.vm.toggleGoal(Goal.MEANING)
        assertTrue(f.vm.ui.value.goals.isEmpty())
        assertFalse(f.vm.ui.value.canContinue)
        f.vm.next()
        assertEquals(UpdateStep.Goals, f.vm.ui.value.step)
        f.vm.toggleGoal(Goal.MEANING)
        f.vm.next()
        assertEquals(UpdateStep.Ready, f.vm.ui.value.step)
    }

    @Test
    fun thePreviewFollowsTheEdits() {
        val f = Fixture(hasPlan = true)
        assertEquals(listOf(Goal.MEMORIZE), f.vm.ui.value.preview.rings.map { it.goal })
        f.vm.toggleGoal(Goal.READ)
        f.vm.setPages(4)
        assertEquals(setOf(Goal.MEMORIZE, Goal.READ), f.vm.ui.value.preview.rings.map { it.goal }.toSet())
        assertEquals(4, f.vm.ui.value.preview.rings.single { it.goal == Goal.READ }.target)
        f.vm.setTodayVisible(false)
        assertEquals(listOf(TabId.QURAN, TabId.SETTINGS), f.vm.ui.value.preview.tabs.order())
        f.vm.setTodayVisible(true)
        f.vm.setTodayFirst(false)
        assertEquals(listOf(TabId.QURAN, TabId.TODAY, TabId.SETTINGS), f.vm.ui.value.preview.tabs.order())
    }

    // -- the cards -------------------------------------------------------------------------------------------------------

    @Test
    fun cardsAreLeftAloneWhenTheGoalsDidNotChange() {
        val goals = setOf(Goal.READ, Goal.MEANING)
        assertNull(UpdateWelcomeViewModel.cardsAfter(goals, goals, listOf(TodayCardId.CONTINUE)))
    }

    @Test
    fun cardsStayDerivedForSomeoneWhoNeverArrangedThem() {
        assertNull(UpdateWelcomeViewModel.cardsAfter(setOf(Goal.READ), setOf(Goal.READ, Goal.MEMORIZE), stored = null))
    }

    @Test
    fun changedGoalsGiveTheDefaultCardsAndKeepTheOnesTheyAdded() {
        val after = setOf(Goal.READ, Goal.MEANING)
        val stored = listOf(TodayCardId.LESSON, TodayCardId.NOTES, TodayCardId.MY_SURAHS, TodayCardId.LISTEN)
        val result = UpdateWelcomeViewModel.cardsAfter(setOf(Goal.MEMORIZE), after, stored)
        // NOTES and LISTEN belong to no goal and are in no default: kept. MY_SURAHS needs Memorize: gone. LESSON is a default card: not "pinned".
        assertEquals(TodayLayout.default(after) + listOf(TodayCardId.NOTES, TodayCardId.LISTEN), result)
    }

    @Test
    fun theOldFullDefaultStaysUnwrittenWhenGoalsChange() {
        val before = setOf(Goal.MEMORIZE)
        val stored = TodayLayout.legacyDefault(before)
        assertNull(UpdateWelcomeViewModel.cardsAfter(before, setOf(Goal.READ, Goal.MEANING), stored))
    }
}
