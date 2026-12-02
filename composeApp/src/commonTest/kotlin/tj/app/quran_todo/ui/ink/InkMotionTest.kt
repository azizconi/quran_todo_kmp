package tj.app.quran_todo.ui.ink

import kotlin.math.abs
import kotlin.math.max
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class InkMotionTest {
    @Test
    fun theConstantsAreThoseOfTheMovement() {
        assertEquals(800, InkMotion.DRAW_MS)
        assertEquals(200, InkMotion.FILL_MS)
        assertEquals(150, InkMotion.REDUCED_FADE_MS)
    }

    @Test
    fun linesAreDrawnOneAfterAnotherInEightHundredMilliseconds() {
        for (drawing in InkLibrary.all) {
            val schedule = InkMotion.schedule(drawing)
            val lines = drawing.strokes.indices.filter { !drawing.strokes[it].role.isFill }
            assertEquals(lines.toSet(), schedule.lines.map { it.strokeIndex }.toSet(), "${drawing.id}: every line, no fill")
            assertEquals(lines.size, schedule.lines.size)
            // One after another, with no gap and no overlap, ending exactly at DRAW_MS.
            var at = 0
            for (timing in schedule.lines) {
                assertEquals(at, timing.startMs, "${drawing.id}: a gap or an overlap")
                assertTrue(timing.durationMs >= 1)
                at = timing.endMs
            }
            assertEquals(InkMotion.DRAW_MS, at, "${drawing.id}")
        }
    }

    @Test
    fun theGoldLineIsDrawnLast() {
        for (drawing in InkLibrary.all) {
            val schedule = InkMotion.schedule(drawing)
            val goldIndex = drawing.strokes.indexOfFirst { it.role == InkRole.GOLD }
            assertEquals(goldIndex, schedule.lines.last().strokeIndex, "${drawing.id}")
        }
    }

    @Test
    fun theFillsComeAfterTheLinesForTwoHundredMilliseconds() {
        val schedule = InkMotion.schedule(InkLibrary.drawing(InkId.LANTERN))
        assertEquals(800, schedule.fillStartMs)
        assertEquals(200, schedule.fillMs)
        assertEquals(1000, schedule.totalMs)
    }

    @Test
    fun aLongerLineTakesLonger() {
        val drawing = InkLibrary.drawing(InkId.REHAL_ARCH)
        val schedule = InkMotion.schedule(drawing)
        val longest = drawing.strokes.indices.filter { !drawing.strokes[it].role.isFill }.maxBy { drawing.strokes[it].length }
        val shortest = drawing.strokes.indices.filter { !drawing.strokes[it].role.isFill }.minBy { drawing.strokes[it].length }
        val longestTime = schedule.timingOf(longest)!!.durationMs
        val shortestTime = schedule.timingOf(shortest)!!.durationMs
        assertTrue(longestTime > shortestTime)
        assertEquals(null, schedule.timingOf(drawing.strokes.indexOfFirst { it.role == InkRole.GREEN_FILL }))
    }

    @Test
    fun sizeFollowsTheTextScale() {
        assertEquals(InkSize.FULL, InkMotion.sizeFor(1.0f))
        assertEquals(InkSize.FULL, InkMotion.sizeFor(1.3f))
        assertEquals(InkSize.FULL, InkMotion.sizeFor(1.49f))
        assertEquals(InkSize.COMPACT_64, InkMotion.sizeFor(1.5f))
        assertEquals(InkSize.COMPACT_64, InkMotion.sizeFor(1.99f))
        assertEquals(InkSize.HIDDEN, InkMotion.sizeFor(2.0f))
        assertEquals(InkSize.HIDDEN, InkMotion.sizeFor(3.1f))
    }

    @Test
    fun sizeFollowsTheIosAccessibilityLevel() {
        for (level in 0..2) assertEquals(InkSize.FULL, InkMotion.sizeForAccessibilityLevel(level), "AX$level")
        assertEquals(InkSize.COMPACT_64, InkMotion.sizeForAccessibilityLevel(3))
        assertEquals(InkSize.COMPACT_64, InkMotion.sizeForAccessibilityLevel(4))
        assertEquals(InkSize.HIDDEN, InkMotion.sizeForAccessibilityLevel(5))
    }

    @Test
    fun theBoxKeepsTheProportionsAndTheLongSide() {
        for (drawing in InkLibrary.all) {
            val full = InkMotion.extent(drawing, InkSize.FULL)
            assertTrue(abs(max(full.width, full.height) - 160f) < 0.01f, "${drawing.id}")
            assertTrue(abs(full.width / full.height - drawing.width / drawing.height) < 0.001f)
            val small = InkMotion.extent(drawing, InkSize.COMPACT_64)
            assertTrue(abs(max(small.width, small.height) - 64f) < 0.01f)
            val hidden = InkMotion.extent(drawing, InkSize.HIDDEN)
            assertEquals(0f, hidden.width)
            assertEquals(0f, hidden.height)
        }
    }
}
