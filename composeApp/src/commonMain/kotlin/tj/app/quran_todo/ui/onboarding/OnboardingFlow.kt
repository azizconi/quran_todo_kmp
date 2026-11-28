package tj.app.quran_todo.ui.onboarding

import tj.app.quran_todo.ui.today.Goal

/**
 * The steps of the first run (phase 4): [Language] (the app language and the comfortable text size on a live ayah), [Goals] (what the
 * person came for, one or more), [Measures] (the measure of each chosen goal), [Known] (the surahs already known, only for the goal
 * Memorize) and [Ready] (the screen the person gets, and the one button of the first action). No tour and no feature slides: the
 * first action is the tutorial.
 */
enum class OnboardingStep {
    Language,
    Goals,
    Measures,
    Known,
    Ready,
}

/** Where the person is. */
data class FlowPosition(val step: OnboardingStep) {
    /** The name the `onboarding_step` event carries: one of the fixed list, never free text. */
    val analyticsName: String
        get() = when (step) {
            OnboardingStep.Language -> "language"
            OnboardingStep.Goals -> "goals"
            OnboardingStep.Measures -> "measures"
            OnboardingStep.Known -> "known"
            OnboardingStep.Ready -> "ready"
        }

    /** The `screen_name` of the step's `screen_view`: `onboarding_` and the step name (all of them are listed in `AnalyticsScreens`). */
    val screenName: String
        get() = "onboarding_$analyticsName"

    companion object {
        val First = FlowPosition(OnboardingStep.Language)
    }
}

/**
 * The step machine, without Compose: one straight path, the same on Android and iOS. The path depends on the goals: the step
 * [OnboardingStep.Known] is there only for [Goal.MEMORIZE], so the bar has 4 or 5 segments.
 */
object OnboardingFlow {
    /** The steps of the path for [goals]: Language, Goals, Measures, then Known (only with Memorize), then Ready. */
    fun path(goals: Set<Goal>): List<OnboardingStep> = buildList {
        add(OnboardingStep.Language)
        add(OnboardingStep.Goals)
        add(OnboardingStep.Measures)
        if (Goal.MEMORIZE in goals) add(OnboardingStep.Known)
        add(OnboardingStep.Ready)
    }

    /** Segments of the progress bar. */
    fun segmentCount(goals: Set<Goal>): Int = path(goals).size

    fun segmentIndex(position: FlowPosition, goals: Set<Goal>): Int = path(goals).indexOf(position.step).coerceAtLeast(0)

    /**
     * The step to continue from after a killed process: the saved [name] when it is a step of the path for [goals], otherwise the
     * first step (a state of another build: the old "Preset" step, the reading-mode step).
     */
    fun restoreStep(name: String?, goals: Set<Goal>): OnboardingStep =
        path(goals).firstOrNull { it.name == name } ?: OnboardingStep.Language

    /** The position after "Next"; null on the last step. */
    fun next(position: FlowPosition, goals: Set<Goal>): FlowPosition? =
        path(goals).let { path -> path.getOrNull(path.indexOf(position.step) + 1) }?.let { FlowPosition(it) }

    /** The position after "Back" (the arrow and the system gesture); null on the first step: back leaves the app. */
    fun back(position: FlowPosition, goals: Set<Goal>): FlowPosition? =
        path(goals).let { path -> path.getOrNull(path.indexOf(position.step) - 1) }?.let { FlowPosition(it) }
}
