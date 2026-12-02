package tj.app.quran_todo.common.analytics

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier

/**
 * Taps of every control (docs/redesign/ANALYTICS_FULL_PLAN.md): `ui_tap{screen_name, element}`. The screen comes from
 * [LocalTrackScreen] (set once around the NavHost, so sheets and dialogs of a screen carry its name); [element] is a fixed
 * snake_case word, never user text.
 */
val LocalTrackScreen = compositionLocalOf { AnalyticsScreens.TAB_TODAY }

/** Wraps an `onClick`: logs the tap, then runs [onClick]. */
@Composable
fun tracked(element: String, onClick: () -> Unit): () -> Unit {
    val screen = LocalTrackScreen.current
    return { UiTelemetry.tap(screen, element); onClick() }
}

/** Same for a callback with a value (switch, chip, picker). */
@Composable
fun <T> trackedValue(element: String, onChange: (T) -> Unit): (T) -> Unit {
    val screen = LocalTrackScreen.current
    return { value -> UiTelemetry.tap(screen, element); onChange(value) }
}

/** Wraps a long press: logs `ui_gesture long_press`. */
@Composable
fun trackedLongPress(element: String, onLongClick: () -> Unit): () -> Unit {
    val screen = LocalTrackScreen.current
    return { UiTelemetry.gesture(screen, UiTelemetry.Gestures.LONG_PRESS, element); onLongClick() }
}

@Composable
fun Modifier.trackedClickable(element: String, enabled: Boolean = true, onClick: () -> Unit): Modifier =
    clickable(enabled = enabled, onClick = tracked(element, onClick))

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.trackedCombinedClickable(
    element: String,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
): Modifier = combinedClickable(
    enabled = enabled,
    onLongClick = onLongClick?.let { trackedLongPress(element, it) },
    onClick = tracked(element, onClick),
)

/** Wraps `onDismissRequest` of a dialog or sheet (swipe, scrim tap, system back): logs `ui_gesture dismiss`, then runs [onDismiss]. */
@Composable
fun trackedDismiss(element: String, onDismiss: () -> Unit): () -> Unit {
    val screen = LocalTrackScreen.current
    return { UiTelemetry.gesture(screen, UiTelemetry.Gestures.DISMISS, element); onDismiss() }
}
