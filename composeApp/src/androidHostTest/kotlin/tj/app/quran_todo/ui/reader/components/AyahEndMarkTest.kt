package tj.app.quran_todo.ui.reader.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AyahEndMarkTest {
    private val mark = ayahEndMark(
        number = 255,
        bracketColor = Color.Yellow,
        numberColor = Color.Black,
        weak = false,
        weakColor = Color.Red,
        fontSize = 20.sp,
    )

    @Test
    fun theSignHasEasternArabicDigitsBetweenTheBrackets() {
        assertTrue("﴿٢٥٥﴾" in mark.text)
        assertFalse("255" in mark.text)
    }

    @Test
    fun arabicIndicDigitsConvertEveryDigit() {
        assertEquals("١٢٣٤٥٦٧٨٩", arabicIndicDigits(123456789))
    }
}
