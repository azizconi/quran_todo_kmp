package tj.app.quran_todo.ui.update

import tj.app.quran_todo.common.analytics.AnalyticsScreens
import tj.app.quran_todo.ui.onboarding.OnboardingGate
import tj.app.quran_todo.ui.state.OnboardingFlags

/**
 * Who sees the welcome for people who updated (phase 5, decision 18), as a pure rule: someone who has passed the onboarding, has never
 * saved their goals (`goalsExplicit` false: the goals of the screen are still derived), has not seen the welcome, and is not about to see
 * the first-run onboarding in this very launch. It is shown once. A new install never sees it: the onboarding writes the goals.
 */
object UpdateWelcomeGate {
    fun pending(completed: Boolean, goalsExplicit: Boolean, updateWelcomeShown: Boolean, launchGate: OnboardingGate): Boolean =
        completed && !goalsExplicit && !updateWelcomeShown && launchGate != OnboardingGate.Show

    /** The same from the stored [flags]. */
    fun pending(flags: OnboardingFlags, goalsExplicit: Boolean, launchGate: OnboardingGate): Boolean =
        pending(flags.completed, goalsExplicit, flags.updateWelcomeShown, launchGate)

    /** The first tab the welcome starts from: a stored choice stays; otherwise people who update get the Quran first (Today is information). */
    fun startsTodayFirst(stored: Boolean, value: Boolean): Boolean = if (stored) value else false
}

/** The four steps of the welcome. Each has a screen of its own in the analytics. */
enum class UpdateStep(
    /** The word of `update_welcome_step_skipped.step`. */
    val analyticsName: String,
    /** The `screen_view` name of the step. */
    val screenName: String,
) {
    /** "What changed": three lines. */
    Changes("changes", AnalyticsScreens.UPDATE_WELCOME_CHANGES),

    /** The goals (filled in from what the person did) and their measures. */
    Goals("goals", AnalyticsScreens.UPDATE_WELCOME_GOALS),

    /** The main tab and "Show Today". */
    Screen("screen", AnalyticsScreens.UPDATE_WELCOME_SCREEN),

    /** The preview, the line about the translation, the line about the statistics, one button. */
    Ready("ready", AnalyticsScreens.UPDATE_WELCOME_READY),
}

/** The order of the steps. */
object UpdateWelcomeFlow {
    /** The steps of the welcome. «What to open first» ([UpdateStep.Screen]) is not asked: the Quran tab is first by default, Today is a switch on the last page. */
    val path: List<UpdateStep> = listOf(UpdateStep.Changes, UpdateStep.Goals, UpdateStep.Ready)

    val count: Int get() = path.size

    fun index(step: UpdateStep): Int = path.indexOf(step)

    /** The step after [step]; null after the last one. */
    fun next(step: UpdateStep): UpdateStep? = path.getOrNull(index(step) + 1)

    /** The step before [step]; null before the first one. */
    fun back(step: UpdateStep): UpdateStep? = path.getOrNull(index(step) - 1)
}
