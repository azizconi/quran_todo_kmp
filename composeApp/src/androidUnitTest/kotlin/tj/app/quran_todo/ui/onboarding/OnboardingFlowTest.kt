package tj.app.quran_todo.ui.onboarding

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The step machine: four steps (five with the Android reading-mode step), forward and back. */
class OnboardingFlowTest {
    private fun forward(readingMode: Boolean = false): List<FlowPosition> {
        val seen = mutableListOf(FlowPosition.First)
        var position: FlowPosition? = FlowPosition.First
        while (position != null) {
            position = OnboardingFlow.next(position, readingMode)
            if (position != null) seen += position
            check(seen.size < 20) { "no end" }
        }
        return seen
    }

    @Test
    fun theDefaultPathWalksFourStepsWithoutReadingMode() {
        assertEquals(
            listOf(OnboardingStep.Language, OnboardingStep.Preset, OnboardingStep.Known, OnboardingStep.Ready),
            forward().map { it.step },
        )
        assertEquals(4, OnboardingFlow.segmentCount)
        assertEquals(OnboardingFlow.path, OnboardingFlow.pathFor(readingModeStep = false))
        assertFalse(OnboardingStep.ReadingMode in OnboardingFlow.path)
    }

    @Test
    fun theAndroidPathHasTheReadingModeStepRightAfterTheLanguage() {
        assertEquals(
            listOf(OnboardingStep.Language, OnboardingStep.ReadingMode, OnboardingStep.Preset, OnboardingStep.Known, OnboardingStep.Ready),
            forward(readingMode = true).map { it.step },
        )
        assertEquals(5, OnboardingFlow.pathFor(readingModeStep = true).size)
        assertEquals(listOf(0, 1, 2, 3, 4), forward(readingMode = true).map { OnboardingFlow.segmentIndex(it, readingModeStep = true) })
    }

    @Test
    fun readingModeNextAndBackOnTheAndroidPath() {
        val reading = FlowPosition(OnboardingStep.ReadingMode)
        assertEquals(FlowPosition(OnboardingStep.Preset), OnboardingFlow.next(reading, readingModeStep = true))
        assertEquals(FlowPosition(OnboardingStep.Language), OnboardingFlow.back(reading, readingModeStep = true))
        assertEquals(reading, OnboardingFlow.back(FlowPosition(OnboardingStep.Preset), readingModeStep = true))
        assertEquals(reading, OnboardingFlow.next(FlowPosition.First, readingModeStep = true))
        // Without the step, the preset follows the language and goes back to it.
        assertEquals(FlowPosition(OnboardingStep.Preset), OnboardingFlow.next(FlowPosition.First))
        assertEquals(FlowPosition.First, OnboardingFlow.back(FlowPosition(OnboardingStep.Preset)))
    }

    @Test
    fun backRetracesEveryStepOnTheAndroidPath() {
        val there = forward(readingMode = true)
        var position: FlowPosition? = there.last()
        val back = mutableListOf<FlowPosition>()
        while (position != null) {
            back += position
            position = OnboardingFlow.back(position, readingModeStep = true)
            check(back.size < 20) { "no start" }
        }
        assertEquals(there.reversed(), back)
        assertNull(OnboardingFlow.back(FlowPosition.First, readingModeStep = true))
        assertNull(OnboardingFlow.next(FlowPosition(OnboardingStep.Ready), readingModeStep = true))
    }

    @Test
    fun aSavedStepOfAnotherPathFallsBackToTheFirstStep() {
        // The reading-mode step restored on the iOS path (or a name that no longer exists) starts from the top, never crashes.
        assertEquals(OnboardingStep.Language, OnboardingFlow.restoreStep("ReadingMode", readingModeStep = false))
        assertEquals(OnboardingStep.Language, OnboardingFlow.restoreStep("Gone", readingModeStep = true))
        assertEquals(OnboardingStep.Language, OnboardingFlow.restoreStep(null, readingModeStep = true))
        // A step of the path is kept.
        assertEquals(OnboardingStep.ReadingMode, OnboardingFlow.restoreStep("ReadingMode", readingModeStep = true))
        assertEquals(OnboardingStep.Known, OnboardingFlow.restoreStep("Known", readingModeStep = false))
        assertEquals(OnboardingStep.Known, OnboardingFlow.restoreStep("Known", readingModeStep = true))
    }

    @Test
    fun theProgressBarFollowsTheSteps() {
        assertEquals(listOf(0, 1, 2, 3), forward().map { OnboardingFlow.segmentIndex(it) })
    }

    @Test
    fun theLastStepHasNoNext() {
        assertNull(OnboardingFlow.next(FlowPosition(OnboardingStep.Ready)))
    }

    @Test
    fun backRetracesEveryStep() {
        val there = forward()
        var position: FlowPosition? = there.last()
        val back = mutableListOf<FlowPosition>()
        while (position != null) {
            back += position
            position = OnboardingFlow.back(position)
            check(back.size < 20) { "no start" }
        }
        assertEquals(there.reversed(), back)
    }

    @Test
    fun backOnTheFirstStepLeavesTheApp() {
        assertNull(OnboardingFlow.back(FlowPosition.First))
    }

    @Test
    fun theKnownStepComesAfterThePreset() {
        assertEquals(FlowPosition(OnboardingStep.Known), OnboardingFlow.next(FlowPosition(OnboardingStep.Preset)))
        assertEquals(FlowPosition(OnboardingStep.Preset), OnboardingFlow.back(FlowPosition(OnboardingStep.Known)))
    }

    @Test
    fun everyPositionHasAnAnalyticsNameFromTheFixedList() {
        val names = forward().map { it.analyticsName }
        assertEquals(listOf("language", "preset", "known", "ready"), names)
        assertTrue(names.all { name -> name.all { it.isLowerCase() || it == '_' } })
        assertEquals("reading_mode", FlowPosition(OnboardingStep.ReadingMode).analyticsName)
        assertEquals("onboarding_reading_mode", FlowPosition(OnboardingStep.ReadingMode).screenName)
    }
}
