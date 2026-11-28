package tj.app.quran_todo.ui.states

/** What a loading screen shows after a given time. */
enum class LoadingPhase {
    /** Under 300 ms: nothing at all (a flash of a skeleton is worse than a short wait). */
    NOTHING,

    /** From 300 ms to 5 s: the skeleton. */
    SKELETON,

    /** Over 5 s: the skeleton and the line "Loading...". */
    SKELETON_WITH_LINE,
}

/**
 * The rule of waiting (phase 5, decision 7): nothing for the first 300 ms, then the skeleton, and after 5 seconds the skeleton and a
 * line that says the app is still loading. Pure: the screen asks for the phase of the time that has passed since it began to wait.
 */
object LoadingGate {
    const val SKELETON_AFTER_MS = 300L
    const val LINE_AFTER_MS = 5_000L

    fun phase(elapsedMs: Long): LoadingPhase = when {
        elapsedMs < SKELETON_AFTER_MS -> LoadingPhase.NOTHING
        elapsedMs < LINE_AFTER_MS -> LoadingPhase.SKELETON
        else -> LoadingPhase.SKELETON_WITH_LINE
    }

    /** How long to wait from [elapsedMs] before the phase can change; null when it will not change any more. */
    fun nextChangeInMs(elapsedMs: Long): Long? = when (phase(elapsedMs)) {
        LoadingPhase.NOTHING -> SKELETON_AFTER_MS - elapsedMs
        LoadingPhase.SKELETON -> LINE_AFTER_MS - elapsedMs
        LoadingPhase.SKELETON_WITH_LINE -> null
    }
}
