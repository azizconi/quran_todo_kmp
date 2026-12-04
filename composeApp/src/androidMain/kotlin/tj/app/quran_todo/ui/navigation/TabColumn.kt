package tj.app.quran_todo.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.adaptive.AdaptiveWidths
import tj.app.quran_todo.ui.adaptive.LocalWindowLayout

/** The width the tab content gets: the window minus the side rail on wide windows. */
@Composable
fun tabContentWidth(): Dp {
    val layout = LocalWindowLayout.current
    return if (layout.wide) layout.width - AdaptiveWidths.rail else layout.width
}

/**
 * Horizontal content padding that puts a full-width scroll container's content into a centred column of
 * [AdaptiveWidths.content] on wide windows; 0 on a phone (the items keep their own side padding).
 */
@Composable
fun tabColumnSidePadding(max: Dp = AdaptiveWidths.content): Dp {
    val layout = LocalWindowLayout.current
    if (!layout.wide) return 0.dp
    return ((tabContentWidth() - max) / 2).coerceAtLeast(0.dp)
}
