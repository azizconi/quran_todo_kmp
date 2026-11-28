package tj.app.quran_todo.ui.haptics

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

/**
 * Haptics backed by [View.performHapticFeedback], which respects the system "touch feedback" setting.
 * Newer constants fall back to older ones on older Android versions. Returns [Haptics.None] when
 * [enabled] is false (the in-app toggle).
 */
@Composable
fun rememberHaptics(enabled: Boolean): Haptics {
    val view = LocalView.current
    return remember(view, enabled) { if (enabled) ViewHaptics(view) else Haptics.None }
}

private class ViewHaptics(private val view: View) : Haptics {
    override fun perform(kind: HapticKind) {
        val constant = hapticConstantFor(kind, Build.VERSION.SDK_INT) ?: return
        view.performHapticFeedback(constant)
    }
}

/**
 * The grammar of plan 3, section 5.3: Segment/Step are "selection" (SEGMENT_TICK on API 34+, else CLOCK_TICK),
 * Tick is "light" (CONTEXT_CLICK), LongPress is "medium", Success is CONFIRM on API 30+ (else CONTEXT_CLICK),
 * Reject is silent (null).
 */
internal fun hapticConstantFor(kind: HapticKind, sdk: Int): Int? = when (kind) {
    HapticKind.Segment, HapticKind.Step ->
        if (sdk >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) HapticFeedbackConstants.SEGMENT_TICK else HapticFeedbackConstants.CLOCK_TICK
    HapticKind.Tick -> HapticFeedbackConstants.CONTEXT_CLICK
    HapticKind.LongPress -> HapticFeedbackConstants.LONG_PRESS
    HapticKind.Success ->
        if (sdk >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.CONTEXT_CLICK
    HapticKind.Reject -> null
}
