package tj.app.quran_todo.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.IntSize
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion

/**
 * Rows of a settings card that only make sense while a switch is on (the time and weekdays of the reminder, the ayah notification
 * options). They open with the gentle spring, like iOS `.animation(QhMotion.gentle, value:)`; with reduced motion they only fade.
 */
@Composable
internal fun ColumnScope.SettingsReveal(visible: Boolean, content: @Composable () -> Unit) {
    val reduced = LocalReducedMotion.current
    AnimatedVisibility(
        visible = visible,
        enter = if (reduced) fadeIn(tween(QhMotion.Short)) else expandVertically(QhMotion.gentle<IntSize>()) + fadeIn(tween(QhMotion.Medium)),
        exit = if (reduced) fadeOut(tween(QhMotion.Short)) else shrinkVertically(QhMotion.gentle<IntSize>()) + fadeOut(tween(QhMotion.Short)),
        content = { content() },
    )
}
