package tj.app.quran_todo.ui.mushaf

import tj.app.quran_todo.common.analytics.UiTelemetry
import tj.app.quran_todo.common.analytics.LocalTrackScreen
import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.clipToBounds
import kotlinx.coroutines.launch
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.components.QhIconButton
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * UX26-J: the view of one page with the zoom of [MushafZoom]: it scales and moves its content by a graphics layer (the page is drawn as
 * vectors, so it stays sharp and no bitmap is made), and listens for the pinch and the pan before the page does
 * ([PointerEventPass.Initial]):
 * - two fingers always zoom and pan the page;
 * - one finger pans only when the page is zoomed and has room to move that way; a drag into an edge is left alone, so the pager turns the
 *   page there (the pager is also off while the page is zoomed and not at an edge, see `MushafScreen`);
 * - a tap or a long press are not touched: a travel under the touch slop is not a pan.
 *
 * [content] gets the double-tap handler: it takes the point of the tap from the middle of the page.
 */
@Composable
internal fun ZoomLayer(
    zoom: MushafZoom,
    onZoom: (MushafZoom) -> Unit,
    modifier: Modifier = Modifier,
    /** Off: no pinch, no pan, no double tap (a tap is then instant); the page stays at 1x. */
    enabled: Boolean = true,
    content: @Composable (onDoubleTap: ((Offset) -> Unit)?) -> Unit,
) {
    val current by rememberUpdatedState(zoom)
    val setZoom by rememberUpdatedState(onZoom)
    val slop = LocalViewConfiguration.current.touchSlop
    val screen = LocalTrackScreen.current
    // The size of the view in pixels, kept by the gesture block (read again at every gesture).
    val sizeBox = remember { FloatArray(2) }
    // What is drawn follows [zoom]: at once while a finger moves the page, on a spring for the buttons and the double tap (at once with
    // reduced motion).
    val reduced = LocalReducedMotion.current
    val shownScale = remember { Animatable(zoom.scale) }
    val shownX = remember { Animatable(zoom.offsetX) }
    val shownY = remember { Animatable(zoom.offsetY) }
    val moving = remember { BooleanArray(1) }
    LaunchedEffect(zoom) {
        if (moving[0] || reduced) {
            shownScale.snapTo(zoom.scale)
            shownX.snapTo(zoom.offsetX)
            shownY.snapTo(zoom.offsetY)
        } else {
            val spec = QhMotion.snappy<Float>()
            launch { shownScale.animateTo(zoom.scale, spec) }
            launch { shownX.animateTo(zoom.offsetX, spec) }
            launch { shownY.animateTo(zoom.offsetY, spec) }
        }
    }
    Box(
        modifier
            .fillMaxSize()
            .clipToBounds()
            .then(if (!enabled) Modifier else Modifier.pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    sizeBox[0] = size.width.toFloat()
                    sizeBox[1] = size.height.toFloat()
                    var travel = Offset.Zero
                    var engaged = false
                    var pinchFactor = 1f
                    var pinched = false
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val w = sizeBox[0]
                        val h = sizeBox[1]
                        val fingers = event.changes.count { it.pressed }
                        val pan = event.calculatePan()
                        if (fingers >= 2) {
                            engaged = true
                            pinched = true
                            moving[0] = true
                            pinchFactor *= event.calculateZoom()
                            val centroid = event.calculateCentroid(useCurrent = true)
                            if (centroid != Offset.Unspecified) {
                                val next = current
                                    .zoomBy(event.calculateZoom(), centroid.x - w / 2f, centroid.y - h / 2f, w, h)
                                    .panBy(pan.x, pan.y, w, h)
                                if (next != current) setZoom(next)
                            }
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        } else if (current.zoomed) {
                            travel += pan
                            if (!engaged && travel.getDistance() > slop) engaged = true
                            if (engaged) moving[0] = true
                            if (engaged && current.canPan(pan.x, pan.y, w, h)) {
                                setZoom(current.panBy(pan.x, pan.y, w, h))
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                    moving[0] = false
                    if (pinched && pinchFactor != 1f) {
                        UiTelemetry.gesture(
                            screen,
                            if (pinchFactor > 1f) UiTelemetry.Gestures.PINCH_OUT else UiTelemetry.Gestures.PINCH_IN,
                            "page",
                        )
                    }
                }
            }),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = shownScale.value
                    scaleY = shownScale.value
                    translationX = shownX.value
                    translationY = shownY.value
                },
        ) {
            content(
                if (!enabled) null else { focal ->
                    UiTelemetry.gesture(screen, UiTelemetry.Gestures.DOUBLE_TAP, "page_zoom")
                    setZoom(current.doubleTap(focal.x, focal.y, sizeBox[0].coerceAtLeast(1f), sizeBox[1].coerceAtLeast(1f)))
                },
            )
        }
    }
}

/**
 * The control at the bottom edge: «−», the scale (a tap on it goes back to 1x), «+». The buttons are 48dp targets with a word for a screen
 * reader; they are the visible twin of the pinch and the double tap.
 */
@Composable
internal fun ZoomControl(
    zoom: MushafZoom,
    zoomOutLabel: String,
    zoomInLabel: String,
    resetLabel: String,
    onZoomOut: () -> Unit,
    onZoomIn: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = QhTheme.colors
    val shape = RoundedCornerShape(24.dp)
    Row(
        modifier
            .background(colors.surface, shape)
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        QhIconButton(
            icon = Icons.Rounded.Remove,
            contentDescription = zoomOutLabel,
            onClick = tracked("zoom_control_zoom_out", onZoomOut),
            enabled = zoom.zoomed,
            filled = false,
        )
        Box(
            Modifier
                .heightIn(min = QhSpacing.minTouch)
                .widthIn(min = 52.dp)
                .pressable(onClick = tracked("zoom_control_reset", onReset), enabled = zoom.zoomed, shape = shape)
                .semantics { contentDescription = resetLabel },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = zoomText(zoom.scale),
                style = QhTheme.type.label,
                color = if (zoom.zoomed) colors.ink else colors.inkSecondary,
            )
        }
        QhIconButton(
            icon = Icons.Rounded.Add,
            contentDescription = zoomInLabel,
            onClick = tracked("zoom_control_zoom_in", onZoomIn),
            enabled = zoom.scale < MushafZoom.Max - 0.01f,
            filled = false,
        )
    }
}

/** "1×", "1.5×", "2×": the scale as the buttons walk it, and "2.37×" is "2.4×" after a pinch. */
internal fun zoomText(scale: Float): String {
    val tenths = Math.round(scale * 10f)
    return if (tenths % 10 == 0) "${tenths / 10}×" else "${tenths / 10}.${tenths % 10}×"
}
