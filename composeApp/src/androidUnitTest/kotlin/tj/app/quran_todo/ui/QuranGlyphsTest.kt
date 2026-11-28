package tj.app.quran_todo.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import tj.app.quran_todo.common.theme.ReadingFontStyle
import tj.app.quran_todo.ui.quran.displayQuranText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class QuranGlyphsTest {
    private val text = "ب۟ا"
    private val fixed = "بْا"

    @Test
    fun madinahDrawsTheRoundZeroAsSukun() {
        assertEquals(fixed, displayQuranText(text, ReadingFontStyle.MADINAH_MUSHAF))
    }

    @Test
    fun otherFacesKeepTheText() {
        assertSame(text, displayQuranText(text, ReadingFontStyle.AMIRI_QURAN))
    }

    @Test
    fun spansSurviveAndLengthStays() {
        val styled = buildAnnotatedString { withStyle(SpanStyle(color = Color.Red)) { append(text) } }
        val out = displayQuranText(styled, ReadingFontStyle.MADINAH_MUSHAF)
        assertEquals(fixed, out.text)
        assertEquals(1, out.spanStyles.size)
        assertEquals(0, out.spanStyles[0].start)
        assertEquals(3, out.spanStyles[0].end)
    }
}
