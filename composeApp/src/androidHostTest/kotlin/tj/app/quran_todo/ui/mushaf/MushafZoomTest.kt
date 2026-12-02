package tj.app.quran_todo.ui.mushaf

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MushafZoomTest {
    private val w = 1000f
    private val h = 1800f

    @Test
    fun theButtonsWalkTheFiveSteps() {
        var zoom = MushafZoom()
        val up = mutableListOf<Float>()
        repeat(6) {
            zoom = zoom.stepUp(w, h)
            up += zoom.scale
        }
        assertEquals(listOf(1.5f, 2f, 3f, 4f, 4f, 4f), up)
        val down = mutableListOf<Float>()
        repeat(6) {
            zoom = zoom.stepDown(w, h)
            down += zoom.scale
        }
        assertEquals(listOf(3f, 2f, 1.5f, 1f, 1f, 1f), down)
    }

    @Test
    fun theScaleStaysBetweenOneAndFour() {
        assertEquals(4f, MushafZoom().zoomBy(10f, 0f, 0f, w, h).scale)
        assertEquals(1f, MushafZoom(scale = 2f).zoomBy(0.1f, 0f, 0f, w, h).scale)
    }

    @Test
    fun backAtOneTheOffsetIsGone() {
        val zoomed = MushafZoom().zoomBy(3f, 200f, 300f, w, h)
        assertTrue(zoomed.zoomed)
        assertEquals(MushafZoom(), zoomed.zoomBy(0.2f, 0f, 0f, w, h))
    }

    @Test
    fun theDoubleTapGoesToTwoAndBack() {
        val two = MushafZoom().doubleTap(0f, 0f, w, h)
        assertEquals(2f, two.scale)
        assertEquals(MushafZoom(), two.doubleTap(0f, 0f, w, h))
        // Also after a pinch to 3: a double tap resets.
        assertEquals(MushafZoom(), MushafZoom().zoomBy(3f, 0f, 0f, w, h).doubleTap(0f, 0f, w, h))
    }

    @Test
    fun theDoubleTapKeepsThePointUnderTheFinger() {
        // A point 300 px right of the middle: after 2x it is at 600 from the middle, so the page moves 300 left to keep it where it was.
        val two = MushafZoom().doubleTap(300f, 0f, w, h)
        assertEquals(-300f, two.offsetX)
        assertEquals(0f, two.offsetY)
    }

    @Test
    fun thePageNeverLeavesTheView() {
        val zoom = MushafZoom().zoomBy(2f, 0f, 0f, w, h).panBy(5000f, -9000f, w, h)
        assertEquals(500f, zoom.offsetX)
        assertEquals(-900f, zoom.offsetY)
    }

    @Test
    fun aPanIsOnlyThePagesWhileThereIsRoomForIt() {
        val atRight = MushafZoom().zoomBy(2f, 0f, 0f, w, h).panBy(5000f, 0f, w, h)
        assertFalse(atRight.canPan(40f, 0f, w, h))
        assertTrue(atRight.canPan(-40f, 0f, w, h))
        assertFalse(MushafZoom().canPan(40f, 0f, w, h))
    }

    @Test
    fun thePagerMayTurnAtOneAndAtAnEdgeOnly() {
        assertTrue(MushafZoom().atHorizontalEdge(w))
        val middle = MushafZoom().zoomBy(2f, 0f, 0f, w, h)
        assertFalse(middle.atHorizontalEdge(w))
        assertTrue(middle.panBy(5000f, 0f, w, h).atHorizontalEdge(w))
    }
}
