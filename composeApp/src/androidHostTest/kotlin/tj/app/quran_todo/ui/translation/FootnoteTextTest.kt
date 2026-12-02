package tj.app.quran_todo.ui.translation

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.buildAnnotatedString
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.ui.i18n.footnoteCopy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FootnoteTextTest {
    private val copy = footnoteCopy(AppLanguage.RU)
    private val text = "Аллах[2] — Милостивый[3] [ва] добрый[9]"

    @Test
    fun theCharactersAreNeverChangedAndMarksWithNotesAreLinks() {
        val opened = mutableListOf<Int>()
        val result = footnoted(text, mapOf(2 to "a", 3 to "b"), copy, Color.Red) { opened += it }

        assertEquals(text, result.text)
        val links = result.getLinkAnnotations(0, result.length)
        assertEquals(listOf("[2]", "[3]"), links.map { result.text.substring(it.start, it.end) })
        links.forEach { (it.item as LinkAnnotation.Clickable).linkInteractionListener?.onClick(it.item) }
        assertEquals(listOf(2, 3), opened)
    }

    @Test
    fun aMarkWithoutANoteAndABracketedWordStayPlain() {
        val result = footnoted(text, mapOf(2 to "a"), copy, Color.Red) {}
        assertEquals(text, result.text)
        assertEquals(1, result.getLinkAnnotations(0, result.length).size)
    }

    @Test
    fun theMarksAreSpokenAsFootnotes() {
        val result = footnoted(text, mapOf(2 to "a"), copy, Color.Red) {}
        val spoken = result.getTtsAnnotations(0, result.length)
        assertEquals(1, spoken.size)
        assertEquals("[2]", result.text.substring(spoken.single().start, spoken.single().end))
        assertTrue(spoken.single().item.toString().contains("Сноска 2"))
    }

    @Test
    fun searchStylesTheMarksInPlaceWithoutMovingTheText() {
        val styled: AnnotatedString = buildAnnotatedString {
            append(text)
            styleFootnoteMarks(text, Color.Red)
        }
        assertEquals(text, styled.text)
        assertEquals(listOf("[2]", "[3]", "[9]"), styled.spanStyles.map { styled.text.substring(it.start, it.end) })
    }
}
