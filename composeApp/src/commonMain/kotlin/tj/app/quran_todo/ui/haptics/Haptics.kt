package tj.app.quran_todo.ui.haptics

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Semantic haptic effects: one grammar on both platforms (docs/redesign/PERSONAL_APP_PLAN_3.md, section 5.3).
 * Not every touch vibrates: only the rows below do, and errors are silent.
 */
enum class HapticKind {
    /** "Light": only meaningful actions (start a lesson, play/pause, enter edit mode, hide a tab, open a sheet). */
    Tick,

    /** "Selection": a tab or segment change, an ayah change. */
    Segment,

    /** "Selection": slider detents, the ayah wheel, a shift in a list. */
    Step,

    /** "Medium": long press, start of a drag. */
    LongPress,

    /** "Success": "Remembered", lesson done, saved, downloaded, daily goal. */
    Success,

    /** "Silence": "Forgot", network and audio errors. Kept in code so callers state the meaning, but plays nothing. */
    Reject,
}

/**
 * Plays [HapticKind]s. Obtain it from [LocalHaptics].
 *
 * Android: `View.performHapticFeedback` (`rememberHaptics`): Segment/Step = SEGMENT_TICK (API 34+, else CLOCK_TICK), Tick = CONTEXT_CLICK,
 * LongPress = LONG_PRESS, Success = CONFIRM (API 30+, else CONTEXT_CLICK), Reject = nothing. iOS: Segment and Step = selection generator,
 * Tick = light impact, LongPress = medium impact, Success = success notification, Reject = nothing. Nothing plays when the in-app toggle ([tj.app.quran_todo.ui.state.UiPrefs.hapticsEnabled])
 * is off.
 */
fun interface Haptics {
    fun perform(kind: HapticKind)

    companion object {
        /** Does nothing; the default outside of a theme and when the user switched haptics off. */
        val None = Haptics { }
    }
}

/** Provided by `QhTheme`; [Haptics.None] outside of it. */
val LocalHaptics = staticCompositionLocalOf { Haptics.None }
