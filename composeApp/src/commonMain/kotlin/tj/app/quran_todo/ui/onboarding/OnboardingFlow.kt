package tj.app.quran_todo.ui.onboarding

/**
 * The steps of the onboarding (docs/redesign/UX_PLAN.md, U1): four screens, five on Android where [ReadingMode] ("How do you want
 * to read?", docs/redesign/ANDROID_SIMPLE_PLAN.md, wave B) comes after the language. The "read and listen" exit is a link on the
 * preset step, not a step of its own. Which steps a platform walks is [OnboardingFlow.pathFor]; iOS does not walk [ReadingMode].
 */
enum class OnboardingStep {
    Language,
    ReadingMode,
    Preset,
    Known,
    Ready,
}

/** What the person wants from the app: "Memorize" is the main path, "Read" is the link under the preset cards. */
enum class GoalChoice(val analyticsName: String) {
    Memorize("memorize"),
    Read("read"),
}

/** Where the person is. */
data class FlowPosition(val step: OnboardingStep) {
    /** The name the `onboarding_step` event carries: one of the fixed list, never free text. */
    val analyticsName: String
        get() = when (step) {
            OnboardingStep.Language -> "language"
            OnboardingStep.ReadingMode -> "reading_mode"
            OnboardingStep.Preset -> "preset"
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
 * The step machine, without Compose: one straight path. Four steps by default (the iOS path, unchanged); with
 * `readingModeStep = true` (Android) the "How do you want to read?" step stands between the language and the preset.
 */
object OnboardingFlow {
    /** The default path, without the reading-mode step. */
    val path: List<OnboardingStep> = pathFor(readingModeStep = false)

    fun pathFor(readingModeStep: Boolean): List<OnboardingStep> = if (readingModeStep) {
        listOf(
            OnboardingStep.Language,
            OnboardingStep.ReadingMode,
            OnboardingStep.Preset,
            OnboardingStep.Known,
            OnboardingStep.Ready,
        )
    } else {
        listOf(
            OnboardingStep.Language,
            OnboardingStep.Preset,
            OnboardingStep.Known,
            OnboardingStep.Ready,
        )
    }

    /** Segments of the progress bar on the default path; `pathFor(...).size` for the other one. */
    val segmentCount: Int get() = path.size

    fun segmentIndex(position: FlowPosition, readingModeStep: Boolean = false): Int =
        pathFor(readingModeStep).indexOf(position.step).coerceAtLeast(0)

    /** True when [step] is walked on this path (a saved step of another path is not). */
    fun contains(step: OnboardingStep, readingModeStep: Boolean): Boolean = step in pathFor(readingModeStep)

    /**
     * The step to continue from after a killed process: the saved [name] when it is a step of this path, otherwise the first step
     * (a state of another build, or the reading-mode step restored on a path that does not walk it).
     */
    fun restoreStep(name: String?, readingModeStep: Boolean): OnboardingStep =
        pathFor(readingModeStep).firstOrNull { it.name == name } ?: OnboardingStep.Language

    /** The position after "Next"; null on the last step. */
    fun next(position: FlowPosition, readingModeStep: Boolean = false): FlowPosition? {
        val steps = pathFor(readingModeStep)
        return steps.getOrNull(segmentIndex(position, readingModeStep) + 1)?.let { FlowPosition(it) }
    }

    /** The position after "Back" (the arrow and the system gesture); null on the first step: back leaves the app. */
    fun back(position: FlowPosition, readingModeStep: Boolean = false): FlowPosition? {
        val steps = pathFor(readingModeStep)
        return steps.getOrNull(segmentIndex(position, readingModeStep) - 1)?.let { FlowPosition(it) }
    }
}
