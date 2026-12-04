package tj.app.quran_todo.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import tj.app.quran_todo.ui.adaptive.AdaptiveWidths
import tj.app.quran_todo.ui.adaptive.LocalWindowLayout
import tj.app.quran_todo.ui.theme.QhSpacing

/**
 * The side padding of a full-width scroll container (a `LazyColumn`) that keeps its content in a column of at most [max]:
 * the screen inset on a phone, more on a wide window. Use it as `contentPadding` horizontally (ADAPTIVE_PLAN rule 2).
 */
@Composable
fun readableSidePadding(max: Dp = AdaptiveWidths.content, inset: Dp = QhSpacing.screen): Dp {
    val side = (LocalWindowLayout.current.width - max) / 2 + inset
    return if (side > inset) side else inset
}
