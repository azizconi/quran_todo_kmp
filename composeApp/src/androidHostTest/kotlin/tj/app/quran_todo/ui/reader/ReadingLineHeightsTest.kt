package tj.app.quran_todo.ui.reader

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import tj.app.quran_todo.common.theme.ReadingFontStyle

class ReadingLineHeightsTest {
    @Test
    fun everyFaceIsBetweenOnePointNineAndTwoPointSix() {
        ReadingFontStyle.entries.forEach { assertTrue(ReadingLineHeights.factor(it) in 1.9f..2.6f, "$it") }
    }

    @Test
    fun theNumbersAreTheOnesOfIos() {
        assertEquals(2.2f, ReadingLineHeights.factor(ReadingFontStyle.AMIRI_QURAN))
        assertEquals(1.9f, ReadingLineHeights.factor(ReadingFontStyle.MADINAH_MUSHAF))
        assertEquals(2.6f, ReadingLineHeights.factor(ReadingFontStyle.NOTO_NASTALIQ_URDU))
    }
}
