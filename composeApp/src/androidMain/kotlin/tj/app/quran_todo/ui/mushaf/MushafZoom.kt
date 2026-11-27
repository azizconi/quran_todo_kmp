package tj.app.quran_todo.ui.mushaf

import androidx.compose.runtime.Immutable
import kotlin.math.abs

/**
 * UX26-J: the zoom of one page of the mushaf, as a plain value (so it is tested without a screen). The page is never re-flowed: it is
 * drawn as it is and scaled by [scale] around the middle of the view, then moved by ([offsetX], [offsetY]) pixels.
 *
 * - [scale] is 1..4. The buttons walk the [Steps] (1, 1.5, 2, 3, 4); a pinch gives any value in between; a double tap goes 1 to 2 and back.
 * - The offset is always kept inside the page: a page of width W zoomed by s can move by at most (s - 1) * W / 2 to each side.
 * - Text is drawn as vectors, so it stays sharp at every scale and no bitmap of the page exists at any scale (nothing re-rendered at 2x).
 */
@Immutable
data class MushafZoom(val scale: Float = 1f, val offsetX: Float = 0f, val offsetY: Float = 0f) {
    val zoomed: Boolean get() = scale > 1.001f

    /** The page is at its left or right edge (or not zoomed): a one-finger drag past it is the pager's. */
    fun atHorizontalEdge(width: Float): Boolean {
        if (!zoomed) return true
        val max = maxOffset(width)
        return abs(offsetX) >= max - EdgeSlackPx
    }

    /** Scales by [factor] keeping the point ([focalX], [focalY]), given from the middle of the view, where it is. */
    fun zoomBy(factor: Float, focalX: Float, focalY: Float, width: Float, height: Float): MushafZoom {
        val next = (scale * factor).coerceIn(Min, Max)
        if (next <= 1.001f) return MushafZoom()
        val ratio = next / scale
        return MushafZoom(next, focalX - (focalX - offsetX) * ratio, focalY - (focalY - offsetY) * ratio).clamped(width, height)
    }

    /** Moves the page by a finger's travel; never past the edges. */
    fun panBy(dx: Float, dy: Float, width: Float, height: Float): MushafZoom =
        if (!zoomed) this else copy(offsetX = offsetX + dx, offsetY = offsetY + dy).clamped(width, height)

    /** Whether a drag of ([dx], [dy]) would move the page at all (a drag into an edge does not: the pager takes it). */
    fun canPan(dx: Float, dy: Float, width: Float, height: Float): Boolean {
        if (!zoomed) return false
        val moved = panBy(dx, dy, width, height)
        return moved.offsetX != offsetX || moved.offsetY != offsetY
    }

    /** The next step of the buttons (1, 1.5, 2, 3, 4), around the middle of the view. */
    fun stepUp(width: Float, height: Float): MushafZoom = toStep(Steps.firstOrNull { it > scale + 0.01f } ?: Max, width, height)

    fun stepDown(width: Float, height: Float): MushafZoom = toStep(Steps.lastOrNull { it < scale - 0.01f } ?: Min, width, height)

    /** A double tap at ([focalX], [focalY]) from the middle: 2x there, or back to 1x when the page is already zoomed. */
    fun doubleTap(focalX: Float, focalY: Float, width: Float, height: Float): MushafZoom =
        if (zoomed) MushafZoom() else zoomBy(DoubleTapScale, focalX, focalY, width, height)

    private fun toStep(target: Float, width: Float, height: Float): MushafZoom = zoomBy(target / scale, 0f, 0f, width, height)

    private fun maxOffset(size: Float): Float = (scale - 1f) * size / 2f

    private fun clamped(width: Float, height: Float): MushafZoom {
        val mx = maxOffset(width)
        val my = maxOffset(height)
        return copy(offsetX = offsetX.coerceIn(-mx, mx), offsetY = offsetY.coerceIn(-my, my))
    }

    companion object {
        const val Min = 1f
        const val Max = 4f
        const val DoubleTapScale = 2f
        val Steps = listOf(1f, 1.5f, 2f, 3f, 4f)

        /** The last few pixels before an edge count as the edge, so a thumb does not have to hit it exactly. */
        private const val EdgeSlackPx = 2f
    }
}
