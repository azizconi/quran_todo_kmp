package tj.app.quran_todo.ui.ink

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

class InkLibraryTest {
    private val forbiddenWords = listOf("star", "rosette", "crescent", "moon", "medallion", "hand", "face", "person", "bird", "animal")

    private fun strings(drawing: InkDrawing): List<String> =
        listOf(drawing.id.name, drawing.id.catalogCode) + drawing.strokes.flatMap { listOf(it.d, it.role.name) }

    @Test
    fun nineDrawingsOneForEveryId() {
        assertEquals(9, InkLibrary.all.size)
        assertEquals(InkId.entries, InkLibrary.all.map { it.id })
        for (id in InkId.entries) assertSame(InkLibrary.all.single { it.id == id }, InkLibrary.drawing(id))
        assertEquals(InkId.entries.size, InkId.entries.map { it.catalogCode }.toSet().size)
    }

    @Test
    fun catalogCodesFollowThePlan() {
        assertEquals("I-01", InkId.REHAL_ARCH.catalogCode)
        assertEquals("I-10", InkId.BOOK_RIBBON.catalogCode)
        assertEquals("I-11", InkId.BOOK_QALAM.catalogCode)
        assertEquals("I-12", InkId.OPEN_BOOK.catalogCode)
        assertEquals("I-20", InkId.ARCH_GOLD.catalogCode)
        assertEquals("I-21", InkId.SHELF.catalogCode)
        assertEquals("I-40", InkId.LANTERN.catalogCode)
        assertEquals("I-41", InkId.CHEST.catalogCode)
    }

    @Test
    fun exactlyOneGoldLineInEveryDrawing() {
        for (drawing in InkLibrary.all) {
            val gold = drawing.strokes.filter { it.role == InkRole.GOLD }
            assertEquals(1, gold.size, "${drawing.id} has ${gold.size} gold strokes")
            assertTrue(!gold.single().role.isFill)
        }
    }

    @Test
    fun fiveToNineStrokesEach() {
        for (drawing in InkLibrary.all) {
            assertTrue(drawing.strokes.size in 5..9, "${drawing.id} has ${drawing.strokes.size} strokes")
        }
    }

    @Test
    fun theGreenFillIsAtMostFifteenPercentOfTheArea() {
        for (drawing in InkLibrary.all) {
            val area = drawing.width * drawing.height
            val green = drawing.strokes.filter { it.role == InkRole.GREEN_FILL }.sumOf { stroke ->
                val b = InkPath.bounds(stroke.segments)
                ((b[2] - b[0]) * (b[3] - b[1])).toDouble()
            }
            assertTrue(green <= 0.15 * area, "${drawing.id}: green ${green / area}")
        }
    }

    @Test
    fun everyStrokeLiesInsideTheViewBox() {
        for (drawing in InkLibrary.all) for (stroke in drawing.strokes) {
            val b = InkPath.bounds(stroke.segments)
            val margin = 0.01f
            assertTrue(b[0] >= -margin && b[1] >= -margin, "${drawing.id}: ${stroke.d} starts outside")
            assertTrue(b[2] <= drawing.width + margin && b[3] <= drawing.height + margin, "${drawing.id}: ${stroke.d} ends outside")
        }
    }

    @Test
    fun linesAreInkWidthAndFillsAreAreas() {
        for (drawing in InkLibrary.all) for (stroke in drawing.strokes) {
            if (stroke.role.isFill) {
                assertTrue(stroke.closedFill, "${drawing.id}: a fill must be closedFill")
                assertTrue(stroke.d.contains('z', ignoreCase = true), "${drawing.id}: a fill is a closed shape")
                assertEquals(0f, stroke.length)
            } else {
                assertTrue(!stroke.closedFill)
                assertTrue(stroke.length > 0f, "${drawing.id}: ${stroke.d} has no length")
                val expected = if (stroke.role == InkRole.GOLD) 2f else 1.4f
                assertEquals(expected, stroke.widthPt, "${drawing.id}: ${stroke.d}")
            }
            assertTrue(stroke.alpha in 0.2f..1f)
        }
    }

    @Test
    fun noArabicLettersInAnyString() {
        val arabic = listOf(0x0600..0x06FF, 0x0750..0x077F, 0x08A0..0x08FF, 0xFB50..0xFDFF, 0xFE70..0xFEFF)
        for (drawing in InkLibrary.all) for (text in strings(drawing)) {
            for (ch in text) {
                assertTrue(arabic.none { ch.code in it }, "${drawing.id}: Arabic letter in '$text'")
            }
        }
    }

    @Test
    fun pathsUseOnlyPathCharacters() {
        val allowed = "MmLlHhVvCcSsQqTtAaZz0123456789.,- +"
        for (drawing in InkLibrary.all) for (stroke in drawing.strokes) {
            assertTrue(stroke.d.all { it in allowed }, "${drawing.id}: odd character in ${stroke.d}")
        }
    }

    @Test
    fun noStarRosetteOrCrescentAnywhereInTheNames() {
        for (drawing in InkLibrary.all) for (text in strings(drawing)) {
            val lower = text.lowercase()
            for (word in forbiddenWords) assertTrue(!lower.contains(word), "${drawing.id}: '$word' in '$text'")
        }
        for (role in InkRole.entries) for (word in forbiddenWords) assertTrue(!role.name.lowercase().contains(word))
    }

    @Test
    fun drawingsHaveARealSize() {
        for (drawing in InkLibrary.all) {
            assertTrue(drawing.width in 80f..300f && drawing.height in 30f..250f, "${drawing.id}: ${drawing.width} x ${drawing.height}")
        }
    }

    @Test
    fun everyDrawingFillsItsBox() {
        for (drawing in InkLibrary.all) {
            var minX = Float.MAX_VALUE
            var minY = Float.MAX_VALUE
            var maxX = -Float.MAX_VALUE
            var maxY = -Float.MAX_VALUE
            for (stroke in drawing.strokes) {
                val b = InkPath.bounds(stroke.segments)
                minX = minOf(minX, b[0]); minY = minOf(minY, b[1]); maxX = maxOf(maxX, b[2]); maxY = maxOf(maxY, b[3])
            }
            val w = (maxX - minX) / drawing.width
            val h = (maxY - minY) / drawing.height
            assertTrue(minOf(w, h) >= 0.6f, "${drawing.id}: fills only $w x $h of its box")
            assertTrue(maxOf(w, h) >= 0.85f, "${drawing.id}: long side fills only ${maxOf(w, h)}")
            val extent = InkMotion.extent(drawing, InkSize.FULL)
            assertEquals(InkMotion.FULL_LONG_SIDE_PT, maxOf(extent.width, extent.height), 0.01f)
        }
    }
}
