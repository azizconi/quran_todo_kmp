package tj.app.quran_todo.ui.update

import tj.app.quran_todo.ui.onboarding.OnboardingGate
import tj.app.quran_todo.ui.state.OnboardingFlags
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class UpdateWelcomeGateTest {
    private fun pending(
        completed: Boolean = true,
        goalsExplicit: Boolean = false,
        shown: Boolean = false,
        gate: OnboardingGate = OnboardingGate.Passed,
    ) = UpdateWelcomeGate.pending(completed, goalsExplicit, shown, gate)

    @Test
    fun anUpdatedUserSeesItOnce() {
        assertTrue(pending())
        assertTrue(pending(gate = OnboardingGate.ExistingUser))
        // Once shown (or closed), never again.
        assertFalse(pending(shown = true))
    }

    @Test
    fun aNewInstallNeverSeesIt() {
        // The first run: the onboarding is next, and the onboarding writes the goals.
        assertFalse(pending(completed = false, gate = OnboardingGate.Show))
        assertFalse(pending(gate = OnboardingGate.Show))
        assertFalse(pending(completed = true, goalsExplicit = true))
    }

    @Test
    fun savedGoalsMeanTheScreenIsAlreadyTheirs() {
        assertFalse(pending(goalsExplicit = true))
        assertFalse(pending(goalsExplicit = true, gate = OnboardingGate.ExistingUser))
    }

    @Test
    fun withoutAPassedOnboardingNothingIsShown() {
        assertFalse(pending(completed = false, gate = OnboardingGate.ExistingUser))
        assertFalse(pending(completed = false, gate = OnboardingGate.Passed))
    }

    @Test
    fun theFlagsFormRoutesToTheSameRule() {
        val flags = OnboardingFlags(completed = true, v2Started = true, whatsNewShown = false, updateWelcomeShown = false)
        assertTrue(UpdateWelcomeGate.pending(flags, goalsExplicit = false, launchGate = OnboardingGate.Passed))
        assertFalse(UpdateWelcomeGate.pending(flags.copy(updateWelcomeShown = true), goalsExplicit = false, launchGate = OnboardingGate.Passed))
        assertFalse(UpdateWelcomeGate.pending(flags, goalsExplicit = true, launchGate = OnboardingGate.Passed))
        // The old flag of "What's new" does not decide anything here.
        assertTrue(UpdateWelcomeGate.pending(flags.copy(whatsNewShown = true), goalsExplicit = false, launchGate = OnboardingGate.Passed))
    }

    @Test
    fun theStepsAreThreeInOrder() {
        assertEquals(listOf(UpdateStep.Changes, UpdateStep.Goals, UpdateStep.Ready), UpdateWelcomeFlow.path)
        assertEquals(UpdateStep.Goals, UpdateWelcomeFlow.next(UpdateStep.Changes))
        assertEquals(null, UpdateWelcomeFlow.next(UpdateStep.Ready))
        assertEquals(null, UpdateWelcomeFlow.back(UpdateStep.Changes))
        assertEquals(UpdateStep.Goals, UpdateWelcomeFlow.back(UpdateStep.Ready))
        assertEquals(3, UpdateWelcomeFlow.count)
        // Every step has its own screen name in the catalogue.
        val names = UpdateStep.entries.map { it.screenName }
        assertEquals(UpdateStep.entries.size, names.toSet().size)
        assertTrue(names.all { it.startsWith("update_welcome_") })
    }
}
