package tj.app.quran_todo.ui.adaptive

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.motion.LocalNavAnimatedVisibilityScope

/**
 * Stage 2 (docs/redesign/ADAPTIVE_PLAN.md, package G): list and detail side by side.
 *
 * Landscape: a wide window wider than it is tall. A book-posture fold (vertical hinge) always counts, so the two panes sit on the two
 * halves of the screen whatever the turn of the device.
 */
val WindowLayout.landscape: Boolean get() = wide && (width > height || hinge?.vertical == true)

/** A wide window that is taller than wide (a tablet upright): one pane at a time, the list slides in over it. */
val WindowLayout.portraitWide: Boolean get() = wide && !landscape

/** True inside a pane of a list-detail screen: a screen shows no back arrow of its own, and no shared element flies in or out of it. */
val LocalPaneEmbedded = compositionLocalOf { false }

/**
 * Portrait wide: set inside the detail pane so its top bar can show «Суры» (opens the list) in place of a back arrow; null elsewhere.
 * Landscape: the detail has no back at all (the list is always there).
 */
val LocalPaneListButton = compositionLocalOf<(() -> Unit)?> { null }

/** The surah that is open in the detail pane (0 = none): its row in the list is marked. */
val LocalSelectedSurah = compositionLocalOf { 0 }

/** The default width of the list pane. */
val ListPaneWidth = 360.dp

/** The two panes of a list-detail screen: [start] is the list (the start side), [gap] the hinge between them (0 without one). */
data class PaneSplit(val start: Dp, val gap: Dp)

/**
 * Where the list ends and the detail begins, in a screen of the width [available] that begins [offset] from the start edge of the
 * window (the side rail). With a vertical hinge the split is exactly at the hinge and nothing is drawn under it.
 */
@Composable
fun rememberPaneSplit(available: Dp, offset: Dp = AdaptiveWidths.rail, preferred: Dp = ListPaneWidth): PaneSplit {
    val layout = LocalWindowLayout.current
    val density = LocalDensity.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val hinge = layout.hinge
    return remember(layout, density, rtl, available, offset, preferred) {
        if (hinge != null && hinge.vertical) {
            with(density) {
                val left = hinge.bounds.left.toDp()
                val right = hinge.bounds.right.toDp()
                // The start pane is on the left in LTR and on the right in RTL; the rail takes [offset] from the start side.
                val start = if (rtl) layout.width - right - offset else left - offset
                val end = if (rtl) left else layout.width - right
                if (start >= 200.dp && end >= 200.dp) PaneSplit(start, right - left) else PaneSplit(preferred, 0.dp)
            }
        } else {
            PaneSplit(preferred.coerceAtMost(available * 0.7f), 0.dp)
        }
    }
}

/**
 * Runs [content] as one pane of [width]: [LocalWindowLayout] is the pane (so a pane of 360dp lays out like a phone and a wide one like
 * a tablet, whatever the window), the fold is not its business, and no shared element flies in or out of it.
 */
@Composable
fun PaneScope(width: Dp, content: @Composable () -> Unit) {
    val window = LocalWindowLayout.current
    val pane = remember(window.width, window.height, window.hinge, width) { WindowLayout.of(width, window.height, window.hinge?.takeIf { !it.vertical }) }
    CompositionLocalProvider(
        LocalWindowLayout provides pane,
        LocalPaneEmbedded provides true,
        LocalNavAnimatedVisibilityScope provides null,
        content = content,
    )
}

fun Modifier.paneWidth(width: Dp): Modifier = this.width(width).fillMaxHeight()

/**
 * A [ViewModelStoreOwner] for the screen shown in a pane: a screen made for a navigation entry (the reader, the pages) keeps its view
 * model in the store of the entry; in a pane the store is this one, new for every [key] and cleared when the key changes or the pane goes.
 */
@Composable
fun KeyedViewModelOwner(key: Any, content: @Composable () -> Unit) {
    val owner = remember(key) {
        object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
    }
    DisposableEffect(owner) { onDispose { owner.viewModelStore.clear() } }
    CompositionLocalProvider(LocalViewModelStoreOwner provides owner, content = content)
}
