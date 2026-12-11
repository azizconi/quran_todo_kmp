package tj.app.quran_todo.data.translation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TranslationCommentaryTest {
    @Test
    fun aTextWithoutBlocksIsReturnedAsItIs() {
        val text = "Хвала Аллаху [2] , Господу миров"
        val parts = TranslationCommentary.split(text)
        assertEquals(TranslationParts(text, emptyList()), parts)
        assertFalse(parts.hasCommentary)
        assertFalse(TranslationCommentary.has(text))
    }

    @Test
    fun aBlockAtTheEndIsTakenOutWordForWord() {
        val note = "Во имя Аллаха! Эта сура \"Открывающая\" (аль-Фатиха)."
        val parts = TranslationCommentary.split("Сура начинается именем Аллаха. [[$note]]")
        assertEquals("Сура начинается именем Аллаха.", parts.main)
        assertEquals(listOf(note), parts.commentary)
    }

    @Test
    fun aBlockInTheMiddleJoinsTheTwoPartsWithOneSpace() {
        val parts = TranslationCommentary.split("Если вы больны [[пояснение один]] и не можете, то откупитесь.")
        assertEquals("Если вы больны и не можете, то откупитесь.", parts.main)
        assertEquals(listOf("пояснение один"), parts.commentary)
    }

    @Test
    fun punctuationAfterABlockGetsNoSpaceBeforeIt() {
        val parts = TranslationCommentary.split("Ради мира [[нота]].")
        assertEquals("Ради мира.", parts.main)
        assertEquals(listOf("нота"), parts.commentary)
    }

    @Test
    fun severalBlocksKeepTheirOrder() {
        val parts = TranslationCommentary.split("A [[one]] b [[two]] c")
        assertEquals("A b c", parts.main)
        assertEquals(listOf("one", "two"), parts.commentary)
    }

    @Test
    fun footnoteMarksAndSingleBracketsAreNotCommentary() {
        val parts = TranslationCommentary.split("Слово [2] и [ва] ещё [[нота]]")
        assertEquals("Слово [2] и [ва] ещё", parts.main)
        assertEquals(listOf("нота"), parts.commentary)
    }

    @Test
    fun anUnclosedOpeningIsPlainText() {
        val text = "Текст [[без конца"
        assertFalse(TranslationCommentary.has(text))
        assertEquals(TranslationParts(text, emptyList()), TranslationCommentary.split(text))
    }

    @Test
    fun theCommentaryKeepsItsOwnCharactersIncludingLineBreaks() {
        val parts = TranslationCommentary.split("один  [[два\nтри]] четыре")
        assertEquals("два\nтри", parts.commentary.single())
        assertEquals("один четыре", parts.main)
        assertTrue(TranslationCommentary.has("один  [[два\nтри]] четыре"))
    }
}
