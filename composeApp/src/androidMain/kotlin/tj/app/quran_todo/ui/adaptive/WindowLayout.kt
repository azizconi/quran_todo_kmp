package tj.app.quran_todo.ui.adaptive

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker

/**
 * Adaptive layout (docs/redesign/ADAPTIVE_PLAN.md): how wide and tall the app window is, and whether it sits on a fold.
 *
 * The classes follow the Material window size classes: compact < 600dp (a phone, a folded fold), medium 600–839dp (an unfolded book
 * fold, a small tablet upright, split screen on a tablet), expanded ≥ 840dp (a tablet in landscape, a large fold turned sideways).
 * They are measured from the window the app gets (multi-window and free-form windows included), never from the physical screen.
 */
enum class WidthClass { COMPACT, MEDIUM, EXPANDED }

enum class HeightClass { COMPACT, MEDIUM, EXPANDED }

/** A fold of the screen the content should know about: only a separating or half-opened hinge is reported. */
@Immutable
data class Hinge(
    /** A vertical hinge (book posture) splits left and right; a horizontal one (tabletop) splits top and bottom. */
    val vertical: Boolean,
    /** Half opened (the screen is bent), as opposed to flat. */
    val halfOpened: Boolean,
    /** The hinge in the coordinates of the window, px. Zero-width for a seamless fold. */
    val bounds: Rect,
)

@Immutable
data class WindowLayout(
    val width: Dp,
    val height: Dp,
    val widthClass: WidthClass,
    val heightClass: HeightClass,
    val hinge: Hinge? = null,
) {
    val compact: Boolean get() = widthClass == WidthClass.COMPACT

    /** The tabs go to a side rail and lists get a readable column: medium and expanded widths. */
    val wide: Boolean get() = widthClass != WidthClass.COMPACT

    /** Two panes side by side fit (a mushaf spread, list + detail): expanded width, or a book-posture fold of medium width. */
    val twoPane: Boolean get() = widthClass == WidthClass.EXPANDED || (hinge?.vertical == true && widthClass == WidthClass.MEDIUM)

    /** A phone turned on its side: little height, so chrome and big headers should shrink. */
    val shortHeight: Boolean get() = heightClass == HeightClass.COMPACT

    /** The fold is bent with the hinge across (tabletop): the top half shows content, the bottom half holds the controls. */
    val tabletop: Boolean get() = hinge?.let { !it.vertical && it.halfOpened } == true

    companion object {
        val Phone = WindowLayout(400.dp, 860.dp, WidthClass.COMPACT, HeightClass.EXPANDED)

        fun of(width: Dp, height: Dp, hinge: Hinge? = null) = WindowLayout(
            width = width,
            height = height,
            widthClass = when {
                width < 600.dp -> WidthClass.COMPACT
                width < 840.dp -> WidthClass.MEDIUM
                else -> WidthClass.EXPANDED
            },
            heightClass = when {
                height < 480.dp -> HeightClass.COMPACT
                height < 900.dp -> HeightClass.MEDIUM
                else -> HeightClass.EXPANDED
            },
            hinge = hinge,
        )
    }
}

val LocalWindowLayout = staticCompositionLocalOf { WindowLayout.Phone }

/** Widths of the content on wide windows: one column of text or cards never grows past these. */
object AdaptiveWidths {
    /** Lists, settings, cards, forms: the column is centred and at most this wide. */
    val content = 640.dp

    /** Running text (translation, tafsir, the reader): a comfortable line length. */
    val reading = 720.dp

    /** Sheets and dialogs on wide windows float at this width instead of spanning the window. */
    val sheet = 560.dp

    /** The side rail of the tabs. */
    val rail = 88.dp
}

/**
 * Measures the window and listens for the fold, then provides [LocalWindowLayout] to [content]. Put once at the root of the app.
 */
@Composable
fun ProvideWindowLayout(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    var hinge by remember { mutableStateOf<Hinge?>(null) }
    if (activity != null) {
        LaunchedEffect(activity) {
            WindowInfoTracker.getOrCreate(activity).windowLayoutInfo(activity).collect { info ->
                val fold = info.displayFeatures.filterIsInstance<FoldingFeature>().firstOrNull()
                hinge = fold?.takeIf { it.isSeparating || it.state == FoldingFeature.State.HALF_OPENED }?.let {
                    Hinge(
                        vertical = it.orientation == FoldingFeature.Orientation.VERTICAL,
                        halfOpened = it.state == FoldingFeature.State.HALF_OPENED,
                        bounds = Rect(
                            it.bounds.left.toFloat(),
                            it.bounds.top.toFloat(),
                            it.bounds.right.toFloat(),
                            it.bounds.bottom.toFloat(),
                        ),
                    )
                }
            }
        }
    }
    BoxWithConstraints {
        val layout = remember(maxWidth, maxHeight, hinge) { WindowLayout.of(maxWidth, maxHeight, hinge) }
        CompositionLocalProvider(LocalWindowLayout provides layout) { content() }
    }
}

/**
 * Keeps a column of content at a readable width: on a phone it does nothing; on a wide window the content is centred and at most
 * [max] wide (the background of the screen still spans the window, so put this on the content, not on the screen box).
 */
fun Modifier.readableWidth(max: Dp = AdaptiveWidths.content): Modifier =
    this.fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = max)

/** The hinge width in dp (0 for a seamless fold), for a gap between two panes. */
@Composable
fun Hinge.widthDp(): Dp = with(LocalDensity.current) {
    (if (vertical) bounds.width else bounds.height).toDp()
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
