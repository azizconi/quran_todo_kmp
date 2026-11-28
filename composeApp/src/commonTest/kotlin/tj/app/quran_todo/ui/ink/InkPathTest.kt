package tj.app.quran_todo.ui.ink

import kotlin.math.PI
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class InkPathTest {
    private fun near(expected: Float, actual: Float, tolerance: Float = 0.05f, what: String = "") {
        assertTrue(abs(expected - actual) <= tolerance, "$what expected $expected but was $actual")
    }

    @Test
    fun absoluteMoveAndLine() {
        val s = InkPath.normalize("M10 20 L30 40")
        assertContentEquals(intArrayOf(InkSegments.MOVE, InkSegments.LINE), s.commands)
        assertContentEquals(floatArrayOf(10f, 20f, 30f, 40f), s.points)
    }

    @Test
    fun relativeCommandsAreMadeAbsolute() {
        val s = InkPath.normalize("m10 10 l5 5 h10 v-5 z")
        assertContentEquals(intArrayOf(0, 1, 1, 1, 3), s.commands)
        // 10,10 -> 15,15 -> 25,15 -> 25,10
        assertContentEquals(floatArrayOf(10f, 10f, 15f, 15f, 25f, 15f, 25f, 10f), s.points)
    }

    @Test
    fun horizontalAndVerticalLinesAbsolute() {
        val s = InkPath.normalize("M5 5H20V30")
        assertContentEquals(floatArrayOf(5f, 5f, 20f, 5f, 20f, 30f), s.points)
    }

    @Test
    fun extraPairsAfterMoveAreLines() {
        val s = InkPath.normalize("M0 0 10 0 10 10")
        assertContentEquals(intArrayOf(0, 1, 1), s.commands)
        val t = InkPath.normalize("m0 0 10 0 0 10")
        assertContentEquals(floatArrayOf(0f, 0f, 10f, 0f, 10f, 10f), t.points)
    }

    @Test
    fun cubicsAbsoluteRelativeAndSmooth() {
        val a = InkPath.normalize("M0 0 C1 2 3 4 5 6")
        assertContentEquals(intArrayOf(0, 2), a.commands)
        assertContentEquals(floatArrayOf(0f, 0f, 1f, 2f, 3f, 4f, 5f, 6f), a.points)
        val r = InkPath.normalize("M10 10 c1 2 3 4 5 6")
        assertContentEquals(floatArrayOf(10f, 10f, 11f, 12f, 13f, 14f, 15f, 16f), r.points)
        // S reflects the previous control point: previous second control 3,4 about 5,6 gives 7,8.
        val s = InkPath.normalize("M0 0 C1 2 3 4 5 6 S9 10 11 12")
        assertContentEquals(intArrayOf(0, 2, 2), s.commands)
        assertContentEquals(floatArrayOf(7f, 8f, 9f, 10f, 11f, 12f), s.points.copyOfRange(8, 14))
        // Without a cubic before, the first control point of S is the current point.
        val lone = InkPath.normalize("M2 2 S9 10 11 12")
        assertContentEquals(floatArrayOf(2f, 2f, 9f, 10f, 11f, 12f), lone.points.copyOfRange(2, 8))
    }

    @Test
    fun quadraticBecomesTheSameCubic() {
        val s = InkPath.normalize("M0 0 Q 30 30 60 0")
        assertContentEquals(intArrayOf(0, 2), s.commands)
        // control points at two thirds towards the quadratic control point
        near(20f, s.points[2]); near(20f, s.points[3]); near(40f, s.points[4]); near(20f, s.points[5])
        near(60f, s.points[6]); near(0f, s.points[7])
        // T repeats the reflected control point: from 60,0 the next control is 90,-30, so the curve ends at 120,0
        val t = InkPath.normalize("M0 0 Q30 30 60 0 T120 0")
        assertEquals(3, t.commands.size)
        near(80f, t.points[8]); near(-20f, t.points[9])
        near(120f, t.points[12])
    }

    @Test
    fun closeReturnsToTheStartOfTheSubpath() {
        val s = InkPath.normalize("M0 0h10v10z")
        assertContentEquals(intArrayOf(0, 1, 1, 3), s.commands)
        near(10f + 10f + 14.1421f, InkPath.length(s), 0.01f, "length")
        // Relative commands after z start from the start of the closed subpath.
        val t = InkPath.normalize("M5 5h10v10zl3 0")
        assertContentEquals(floatArrayOf(5f, 5f, 15f, 5f, 15f, 15f, 8f, 5f), t.points)
    }

    @Test
    fun semicircleArcIsTwoCubicsWithTheRightLength() {
        val s = InkPath.normalize("M0 0 a10 10 0 0 1 20 0")
        assertContentEquals(intArrayOf(0, 2, 2), s.commands)
        near((PI * 10).toFloat(), InkPath.length(s), 0.05f, "length")
        val b = InkPath.bounds(s)
        // The sweep flag 1 goes clockwise on the screen: over the top (smaller y).
        near(-10f, b[1], 0.05f, "top"); near(0f, b[0]); near(20f, b[2]); near(0f, b[3])
        // The last point is exactly the end of the arc.
        near(20f, s.points[s.points.size - 2], 0.0001f); near(0f, s.points.last(), 0.0001f)
    }

    @Test
    fun sweepAndLargeArcFlagsChooseTheArc() {
        // From 10,0 to 0,10 about the origin, clockwise: the short way through 7.07,7.07.
        val short = InkPath.normalize("M10 0 A10 10 0 0 1 0 10")
        near((PI * 5).toFloat(), InkPath.length(short), 0.05f, "quarter")
        val b = InkPath.bounds(short)
        near(0f, b[0]); near(10f, b[2]); near(0f, b[1]); near(10f, b[3])
        // Counter-clockwise (sweep 0) with the large flag: the long way, three quarters.
        val long = InkPath.normalize("M10 0 A10 10 0 1 0 0 10")
        near((PI * 15).toFloat(), InkPath.length(long), 0.1f, "three quarters")
        val c = InkPath.bounds(long)
        near(-10f, c[0], 0.05f); near(-10f, c[1], 0.05f)
    }

    @Test
    fun arcRadiiAreScaledUpWhenTheyAreTooSmall() {
        // Radius 1 cannot span 20: it is scaled to 10 (a half circle).
        val s = InkPath.normalize("M0 0 a1 1 0 0 1 20 0")
        near((PI * 10).toFloat(), InkPath.length(s), 0.05f)
    }

    @Test
    fun arcFlagsMayBeWrittenWithoutSeparators() {
        val spaced = InkPath.normalize("M0 0a10 10 0 0 1 20 0")
        val packed = InkPath.normalize("M0 0a10 10 0 01 20 0")
        assertContentEquals(spaced.points, packed.points)
    }

    @Test
    fun zeroRadiusArcIsALine() {
        val s = InkPath.normalize("M0 0 A0 5 0 0 1 7 7")
        assertContentEquals(intArrayOf(0, 1), s.commands)
    }

    @Test
    fun numbersWithoutSeparators() {
        val s = InkPath.normalize("M0 0h-.5.5v1.5.5")
        assertContentEquals(floatArrayOf(0f, 0f, -0.5f, 0f, 0f, 0f, 0f, 1.5f, 0f, 2.0f), s.points)
        val exp = InkPath.normalize("M1e1 2E0L-1e-1 +3")
        assertContentEquals(floatArrayOf(10f, 2f, -0.1f, 3f), exp.points)
    }

    @Test
    fun lengthOfLinesAndCurves() {
        near(5f, InkPath.length(InkPath.normalize("M0 0L3 4")), 0.0001f)
        near(0f, InkPath.length(InkPath.normalize("M5 5")), 0.0001f)
        // A cubic that is a straight line has the length of the line.
        near(30f, InkPath.length(InkPath.normalize("M0 0C10 0 20 0 30 0")), 0.001f)
    }

    @Test
    fun boundsFollowTheCurveNotTheControlPoints() {
        // The control points reach y=-30 but the curve itself only gets to -22.5 (0.75 of it).
        val s = InkPath.normalize("M0 0C0 -30 40 -30 40 0")
        val b = InkPath.bounds(s)
        near(-22.5f, b[1], 0.1f)
        near(0f, b[0]); near(40f, b[2])
    }

    @Test
    fun aBrokenPathGivesWhatWasReadAndNeverFails() {
        assertTrue(InkPath.normalize("").isEmpty)
        assertTrue(InkPath.normalize("L10 10").isEmpty)
        assertTrue(InkPath.normalize("hello").isEmpty)
        assertContentEquals(intArrayOf(0, 1), InkPath.normalize("M0 0 L5 5 L7").commands)
        assertContentEquals(intArrayOf(0, 1), InkPath.normalize("M0 0 L5 5 X9 9").commands)
    }

    @Test
    fun everyStrokeOfTheLibraryParsesWithoutLosingTheEnd() {
        for (drawing in InkLibrary.all) for (stroke in drawing.strokes) {
            val s = stroke.segments
            assertTrue(!s.isEmpty, "${drawing.id}: ${stroke.d}")
            // The numbers match the commands: 2 per move and line, 6 per cubic.
            var expected = 0
            for (c in s.commands) expected += if (c == InkSegments.MOVE || c == InkSegments.LINE) 2 else if (c == InkSegments.CUBIC) 6 else 0
            assertEquals(expected, s.points.size, "${drawing.id}: ${stroke.d}")
            assertTrue(s.points.all { it.isFinite() })
        }
    }
}
