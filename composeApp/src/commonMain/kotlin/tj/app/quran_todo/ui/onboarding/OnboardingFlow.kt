package tj.app.quran_todo.ui.onboarding

/**
 * The steps of the first run (UX26-I): one setup step ([Language]: the app language and the comfortable text size on a live ayah), the
 * plan ([Preset], [Known]) and [Ready], which opens the first lesson. No tour and no feature slides: the lesson is the tutorial. The
 * "read and listen" exit is a link on the preset step, not a step of its own. The way of reading is chosen on the reader's own
 * "Pages / Text" switch (design rules section 3), so there is no reading-mode step any more.
 */
enum class OnboardingStep {
    Language,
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

/** The step machine, without Compose: one straight path, the same on Android and iOS. */
object OnboardingFlow {
    val path: List<OnboardingStep> = listOf(
        OnboardingStep.Language,
        OnboardingStep.Preset,
        OnboardingStep.Known,
        OnboardingStep.Ready,
    )

    /** Segments of the progress bar. */
    val segmentCount: Int get() = path.size

    fun segmentIndex(position: FlowPosition): Int = path.indexOf(position.step).coerceAtLeast(0)

    /**
     * The step to continue from after a killed process: the saved [name] when it is a step of the path, otherwise the first step
     * (a state of another build, for example the old reading-mode step, which no longer exists).
     */
    fun restoreStep(name: String?): OnboardingStep = path.firstOrNull { it.name == name } ?: OnboardingStep.Language

    /** The position after "Next"; null on the last step. */
    fun next(position: FlowPosition): FlowPosition? = path.getOrNull(segmentIndex(position) + 1)?.let { FlowPosition(it) }

    /** The position after "Back" (the arrow and the system gesture); null on the first step: back leaves the app. */
    fun back(position: FlowPosition): FlowPosition? = path.getOrNull(segmentIndex(position) - 1)?.let { FlowPosition(it) }
}
