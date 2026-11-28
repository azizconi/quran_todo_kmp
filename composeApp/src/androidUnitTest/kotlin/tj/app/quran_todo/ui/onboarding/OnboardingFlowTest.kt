package tj.app.quran_todo.ui.onboarding

import tj.app.quran_todo.ui.today.Goal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The step machine of the first run (phase 4): Language, Goals, Measures, Known (only with Memorize), Ready. Forward and back. */
class OnboardingFlowTest {
    private val none = emptySet<Goal>()
    private val read = setOf(Goal.READ)
    private val memorize = setOf(Goal.MEMORIZE)
    private val all = Goal.entries.toSet()

    private fun forward(goals: Set<Goal>): List<FlowPosition> {
        val seen = mutableListOf(FlowPosition.First)
        var position: FlowPosition? = FlowPosition.First
        while (position != null) {
            position = OnboardingFlow.next(position, goals)
            if (position != null) seen += position
            check(seen.size < 20) { "no end" }
        }
        return seen
    }

    @Test
    fun theKnownStepIsOnThePathOnlyWithMemorize() {
        val withKnown = listOf(OnboardingStep.Language, OnboardingStep.Goals, OnboardingStep.Measures, OnboardingStep.Known, OnboardingStep.Ready)
        val without = withKnown - OnboardingStep.Known
        assertEquals(withKnown, forward(memorize).map { it.step })
        assertEquals(withKnown, forward(all).map { it.step })
        assertEquals(without, forward(read).map { it.step })
        assertEquals(without, forward(setOf(Goal.MEANING)).map { it.step })
        assertEquals(without, forward(none).map { it.step })
        assertEquals(5, OnboardingFlow.segmentCount(memorize))
        assertEquals(4, OnboardingFlow.segmentCount(read))
        assertEquals(OnboardingFlow.path(all), OnboardingStep.entries)
    }

    @Test
    fun thereIsNoPresetTourOrReadingModeStep() {
        assertFalse(OnboardingStep.entries.any { it.name in setOf("Preset", "ReadingMode", "Features", "Tour", "Story") })
        assertEquals(5, OnboardingStep.entries.size)
    }

    @Test
    fun aSavedStepThatNoLongerExistsFallsBackToTheFirstStep() {
        // The old "Preset" (a build of before phase 4), the reading-mode step and unknown names start from the top, never crash.
        assertEquals(OnboardingStep.Language, OnboardingFlow.restoreStep("Preset", memorize))
        assertEquals(OnboardingStep.Language, OnboardingFlow.restoreStep("ReadingMode", memorize))
        assertEquals(OnboardingStep.Language, OnboardingFlow.restoreStep("Gone", memorize))
        assertEquals(OnboardingStep.Language, OnboardingFlow.restoreStep(null, memorize))
        assertEquals(OnboardingStep.Known, OnboardingFlow.restoreStep("Known", memorize))
        assertEquals(OnboardingStep.Measures, OnboardingFlow.restoreStep("Measures", read))
        // A step that is not on the path of the chosen goals ("Known" without Memorize) is not restored either.
        assertEquals(OnboardingStep.Language, OnboardingFlow.restoreStep("Known", read))
    }

    @Test
    fun theProgressBarFollowsTheStepsOfThePath() {
        assertEquals(listOf(0, 1, 2, 3, 4), forward(memorize).map { OnboardingFlow.segmentIndex(it, memorize) })
        assertEquals(listOf(0, 1, 2, 3), forward(read).map { OnboardingFlow.segmentIndex(it, read) })
    }

    @Test
    fun theLastStepHasNoNext() {
        assertNull(OnboardingFlow.next(FlowPosition(OnboardingStep.Ready), all))
    }

    @Test
    fun backRetracesEveryStepForEveryCombinationOfGoals() {
        val combinations = listOf(none, read, memorize, setOf(Goal.MEANING), setOf(Goal.READ, Goal.MEANING), setOf(Goal.READ, Goal.MEMORIZE), all)
        for (goals in combinations) {
            val there = forward(goals)
            var position: FlowPosition? = there.last()
            val back = mutableListOf<FlowPosition>()
            while (position != null) {
                back += position
                position = OnboardingFlow.back(position, goals)
                check(back.size < 20) { "no start" }
            }
            assertEquals(there.reversed(), back, "goals $goals")
        }
    }

    @Test
    fun backOnTheFirstStepLeavesTheApp() {
        assertNull(OnboardingFlow.back(FlowPosition.First, all))
    }

    @Test
    fun goalsComeAfterLanguageAndMeasuresAfterGoals() {
        assertEquals(FlowPosition(OnboardingStep.Goals), OnboardingFlow.next(FlowPosition.First, none))
        assertEquals(FlowPosition(OnboardingStep.Measures), OnboardingFlow.next(FlowPosition(OnboardingStep.Goals), none))
        assertEquals(FlowPosition(OnboardingStep.Known), OnboardingFlow.next(FlowPosition(OnboardingStep.Measures), memorize))
        assertEquals(FlowPosition(OnboardingStep.Ready), OnboardingFlow.next(FlowPosition(OnboardingStep.Measures), read))
        assertEquals(FlowPosition(OnboardingStep.Measures), OnboardingFlow.back(FlowPosition(OnboardingStep.Known), memorize))
    }

    @Test
    fun everyPositionHasAnAnalyticsNameFromTheFixedList() {
        val names = forward(all).map { it.analyticsName }
        assertEquals(listOf("language", "goals", "measures", "known", "ready"), names)
        assertTrue(names.all { name -> name.all { it.isLowerCase() || it == '_' } })
        assertEquals("onboarding_language", FlowPosition.First.screenName)
        assertEquals("onboarding_goals", FlowPosition(OnboardingStep.Goals).screenName)
        assertEquals("onboarding_measures", FlowPosition(OnboardingStep.Measures).screenName)
    }
}
