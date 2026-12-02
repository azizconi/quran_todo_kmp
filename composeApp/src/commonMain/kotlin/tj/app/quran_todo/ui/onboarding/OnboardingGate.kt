package tj.app.quran_todo.ui.onboarding


/** What the start of the app does about the onboarding. */
enum class OnboardingGate {
    /** The onboarding was passed: never shown again. */
    Passed,

    /**
     * Someone who used an older version (the language and the reading font were saved by it) and has not seen the onboarding v2:
     * it is not shown, and the person is marked as having passed it.
     */
    ExistingUser,

    /** A first launch, or an onboarding that was started and not finished: show it. */
    Show,
    ;

    val showsOnboarding: Boolean get() = this == Show

    companion object {
        /**
         * Whether the onboarding is still ahead **now**: the decision of the launch ([this]) says "show", and the flag "passed" was not
         * written since. The decision is a snapshot taken at launch, so a person who has just finished the first run in this very
         * session (no process restart) is not "needing the onboarding" any more: a link or a reminder tap must open at once.
         */
        fun stillNeeded(decided: OnboardingGate, completedNow: Boolean): Boolean = decided.showsOnboarding && !completedNow

        /**
         * The decision, as a pure function (see `OnboardingGateTest`).
         *
         * - passed: do not show;
         * - not passed, but a previous version saved the language and the font, and the onboarding v2 never started: an existing
         *   user, do not show;
         * - everything else: show. A started and interrupted onboarding has saved the language (and maybe the font) too, so
         *   [v2Started] is what tells it from an old install.
         */
        fun decide(completed: Boolean, languageSaved: Boolean, fontSaved: Boolean, v2Started: Boolean): OnboardingGate = when {
            completed -> Passed
            languageSaved && fontSaved && !v2Started -> ExistingUser
            else -> Show
        }
    }
}
