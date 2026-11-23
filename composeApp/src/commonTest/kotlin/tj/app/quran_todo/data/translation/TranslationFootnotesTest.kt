package tj.app.quran_todo.data.translation

import kotlin.test.Test
import kotlin.test.assertEquals

class TranslationFootnotesTest {
    private fun joined(segments: List<TranslationSegment>) = segments.joinToString("") {
        when (it) {
            is TranslationSegment.Plain -> it.text
            is TranslationSegment.Marker -> it.raw
        }
    }

    @Test
    fun textWithoutBracketsIsOnePlainSegment() {
        assertEquals(listOf(TranslationSegment.Plain("In the name of Allah")), TranslationFootnotes.split("In the name of Allah"))
        assertEquals(listOf(TranslationSegment.Plain("")), TranslationFootnotes.split(""))
    }

    @Test
    fun marksAreSplitOutInOrder() {
        val text = "Allah[2] the Most Gracious[3], the Most Merciful[2011]."
        val segments = TranslationFootnotes.split(text)
        assertEquals(
            listOf(
                TranslationSegment.Plain("Allah"),
                TranslationSegment.Marker(2, "[2]"),
                TranslationSegment.Plain(" the Most Gracious"),
                TranslationSegment.Marker(3, "[3]"),
                TranslationSegment.Plain(", the Most Merciful"),
                TranslationSegment.Marker(2011, "[2011]"),
                TranslationSegment.Plain("."),
            ),
            segments,
        )
        assertEquals(text, joined(segments))
        assertEquals(listOf(2, 3, 2011), TranslationFootnotes.markerNumbers(text))
    }

    @Test
    fun bracketsThatAreNotANumberStayPlain() {
        for (text in listOf("[and] he said", "a [] b", "a [1x] b", "a [12345678] b", "a [ 2 ] b", "a [2 b", "a 2] b", "[-2]", "[+2]")) {
            assertEquals(listOf(TranslationSegment.Plain(text)), TranslationFootnotes.split(text), text)
        }
    }

    @Test
    fun aMarkAtTheEdgesAndTwoInARow() {
        assertEquals(
            listOf(TranslationSegment.Marker(1, "[1]"), TranslationSegment.Marker(2, "[2]")),
            TranslationFootnotes.split("[1][2]"),
        )
        assertEquals("[[3]]", joined(TranslationFootnotes.split("[[3]]")))
        assertEquals(listOf(3), TranslationFootnotes.markerNumbers("[[3]]"))
    }

    @Test
    fun splitNeverChangesTheCharacters() {
        for (text in listOf("a[1]b", "[1]", "x [and] [7] y [", "]]][[[1]", "Са́иба[103] — животное")) {
            assertEquals(text, joined(TranslationFootnotes.split(text)), text)
        }
    }

    @Test
    fun parsesNotesByNumber() {
        val notes = "[2] Allah is a proper name.\n[3] Ar-Rahman, the Merciful."
        assertEquals(mapOf(2 to "Allah is a proper name.", 3 to "Ar-Rahman, the Merciful."), TranslationFootnotes.parse(notes))
    }

    @Test
    fun aLineWithoutAMarkContinuesTheNote() {
        val notes = "[5] First line\nsecond line\n\n[6] Next"
        assertEquals(mapOf(5 to "First line\nsecond line", 6 to "Next"), TranslationFootnotes.parse(notes))
    }

    @Test
    fun emptyAndOrphanInput() {
        assertEquals(emptyMap(), TranslationFootnotes.parse(""))
        assertEquals(emptyMap(), TranslationFootnotes.parse("  \n "))
        assertEquals(mapOf(1 to "x"), TranslationFootnotes.parse("orphan line\n[1] x"))
    }

    @Test
    fun aRepeatedNumberKeepsBothParts() {
        assertEquals(mapOf(4 to "a\nb"), TranslationFootnotes.parse("[4] a\n[4] b"))
    }
}
