package tj.app.quran_todo.ui.player

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.lerp
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.haptics.LocalHaptics
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.theme.QhTheme

enum class PlayerSheetValue { Collapsed, Expanded }

/** The expanded sheet takes this share of the height of the window. */
private const val ExpandedFraction = 0.86f

/** Share of the way the sheet has to travel before a release lets it settle on the other side. */
private const val SettleThreshold = 0.35f

/** Gap around the floating bar (and above the navigation bar). */
internal val PlayerBarMargin = 12.dp

private val SheetCorner = 28.dp

/**
 * Where the player sheet is: one `AnchoredDraggable` surface (motion №18, the mini player grows into the sheet in the window, not in a
 * `ModalBottomSheet`: a shared element cannot fly into another window). [progress] is read in layout, draw and graphics-layer blocks only,
 * never in composition, so a drag does not recompose the screen.
 */
@OptIn(ExperimentalFoundationApi::class)
@Stable
class PlayerSheetState internal constructor() {
    internal val draggable = AnchoredDraggableState(initialValue = PlayerSheetValue.Collapsed)

    /** Height of what shows when collapsed: the bar and its margin below. */
    var collapsedHeightPx by mutableFloatStateOf(0f)
        internal set

    var containerHeightPx by mutableFloatStateOf(0f)
        internal set

    val collapsedOffsetPx: Float get() = (containerHeightPx - collapsedHeightPx).coerceAtLeast(0f)

    val offsetPx: Float
        get() {
            val offset = draggable.offset
            return if (offset.isNaN()) collapsedOffsetPx else offset
        }

    /** 0 = collapsed, 1 = expanded. */
    val progress: Float
        get() {
            val distance = collapsedOffsetPx
            if (distance <= 0f) return 0f
            return (1f - offsetPx / distance).coerceIn(0f, 1f)
        }

    val isExpanding: Boolean get() = draggable.targetValue == PlayerSheetValue.Expanded

    suspend fun expand() = draggable.animateTo(PlayerSheetValue.Expanded)

    suspend fun collapse() = draggable.animateTo(PlayerSheetValue.Collapsed)

    /** Swiping the content up first pulls the sheet up; at the top of the content a swipe down brings it down. */
    internal fun nestedScrollConnection(flingBehavior: FlingBehavior): NestedScrollConnection =
        object : NestedScrollConnection {
            private val sheetScrollScope = object : ScrollScope {
                override fun scrollBy(pixels: Float): Float = draggable.dispatchRawDelta(pixels)
            }

            private suspend fun fling(velocity: Float): Velocity {
                val remaining = with(flingBehavior) { sheetScrollScope.performFling(velocity) }
                return Velocity(0f, velocity - remaining)
            }

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val delta = available.y
                return if (delta < 0f && source == NestedScrollSource.UserInput) Offset(0f, draggable.dispatchRawDelta(delta)) else Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
                if (source == NestedScrollSource.UserInput) Offset(0f, draggable.dispatchRawDelta(available.y)) else Offset.Zero

            override suspend fun onPreFling(available: Velocity): Velocity {
                val offset = draggable.offset
                return if (available.y < 0f && !offset.isNaN() && offset > 0f) fling(available.y) else Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity = fling(available.y)
        }
}

@Composable
fun rememberPlayerSheetState(): PlayerSheetState = remember { PlayerSheetState() }

/**
 * The bar that grows into the sheet. [header] is the collapsed bar (mini player); the body is the sheet of the player
 * ([PlayerSheetBody]). The surface is as tall as the sheet and sits low by the drag offset, so put it in a `Box` over the screen with
 * `Modifier.align(Alignment.BottomCenter)`. [bottomInset] is the navigation bar (or the bar below) under the surface.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun PlayerSurface(
    state: PlayerSheetState,
    viewModel: PlayerViewModel,
    bottomInset: Dp,
    onOpenReader: () -> Unit,
    modifier: Modifier = Modifier,
    header: @Composable (Modifier) -> Unit,
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val reduced = LocalReducedMotion.current
    val colors = QhTheme.colors
    val containerHeight = tj.app.quran_todo.ui.adaptive.LocalWindowLayout.current.height * ExpandedFraction
    val marginPx = with(density) { (PlayerBarMargin + bottomInset).roundToPx() }
    val sidePx = with(density) { PlayerBarMargin.roundToPx() }
    var headerPx by remember { mutableIntStateOf(with(density) { 64.dp.roundToPx() }) }
    val collapsedPx = headerPx + marginPx
    val containerPx = with(density) { containerHeight.roundToPx() }

    SideEffect {
        state.containerHeightPx = containerPx.toFloat()
        state.collapsedHeightPx = collapsedPx.toFloat()
    }
    val anchors = remember(containerPx, collapsedPx) {
        DraggableAnchors {
            PlayerSheetValue.Collapsed at (containerPx - collapsedPx).coerceAtLeast(0).toFloat()
            PlayerSheetValue.Expanded at 0f
        }
    }
    SideEffect { state.draggable.updateAnchors(anchors) }

    val flingBehavior = AnchoredDraggableDefaults.flingBehavior(
        state = state.draggable,
        positionalThreshold = { distance -> distance * SettleThreshold },
        animationSpec = if (reduced) androidx.compose.animation.core.snap() else QhMotion.snappy(),
    )
    val connection = remember(state, flingBehavior) { state.nestedScrollConnection(flingBehavior) }

    BackHandler(enabled = state.isExpanding) { scope.launch { state.collapse() } }

    // «Light» when the sheet comes open (the plan, §4); the telemetry knows it opened.
    val haptics = LocalHaptics.current
    LaunchedEffect(state) {
        snapshotFlow { state.draggable.settledValue }
            .drop(1)
            .collect { value ->
                if (value == PlayerSheetValue.Expanded) {
                    haptics.perform(HapticKind.Tick)
                    viewModel.onSheetOpened()
                }
            }
    }
    // The body is built a moment after the bar so that the first drag upwards does not have to build it.
    var warm by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(700)
        warm = true
    }
    val bodyVisible by remember { derivedStateOf { warm || state.progress > 0.001f } }
    val hairline = colors.hairline
    val surface = colors.surface

    Column(
        modifier
            .fillMaxWidth()
            .widthIn(max = tj.app.quran_todo.ui.adaptive.AdaptiveWidths.sheet)
            .height(containerHeight)
            .offset {
                val offset = state.draggable.offset
                val px = if (offset.isNaN()) (containerPx - collapsedPx).coerceAtLeast(0).toFloat() else offset
                IntOffset(0, px.roundToInt())
            }
            .nestedScroll(connection)
            .anchoredDraggable(state = state.draggable, orientation = Orientation.Vertical, flingBehavior = flingBehavior),
    ) {
        // The bar: a floating glass pill that squares off and loses its margins as the sheet opens.
        Box(
            Modifier
                .layout { measurable, constraints ->
                    val side = (sidePx * (1f - state.progress)).roundToInt()
                    val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = (constraints.maxWidth - 2 * side).coerceAtLeast(0)))
                    layout(constraints.maxWidth, placeable.height) { placeable.place(side, 0) }
                }
                .onSizeChanged { headerPx = it.height }
                .graphicsLayer {
                    val bottom = SheetCorner * (1f - state.progress)
                    shape = RoundedCornerShape(topStart = SheetCorner, topEnd = SheetCorner, bottomStart = bottom, bottomEnd = bottom)
                    clip = true
                }
                .drawWithContent {
                    // Glass: the surface a little see-through while it floats, solid when it is the sheet.
                    drawRect(surface.copy(alpha = 0.94f + 0.06f * state.progress))
                    drawContent()
                    val inset = 0.5.dp.toPx()
                    drawRoundRect(
                        color = hairline.copy(alpha = hairline.alpha * (1f - 0.7f * state.progress)),
                        topLeft = Offset(inset, inset),
                        size = androidx.compose.ui.geometry.Size(size.width - 2 * inset, size.height - 2 * inset),
                        cornerRadius = CornerRadius(SheetCorner.toPx()),
                        style = Stroke(1.dp.toPx()),
                    )
                },
        ) {
            header(Modifier)
        }
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .graphicsLayer { alpha = ((state.progress - 0.15f) / 0.85f).coerceIn(0f, 1f) }
                .background(colors.surface),
        ) {
            if (bodyVisible) {
                PlayerSheetBody(
                    viewModel = viewModel,
                    bottomInset = bottomInset,
                    onOpenReader = onOpenReader,
                    onCollapse = { scope.launch { state.collapse() } },
                )
            }
        }
    }
}
