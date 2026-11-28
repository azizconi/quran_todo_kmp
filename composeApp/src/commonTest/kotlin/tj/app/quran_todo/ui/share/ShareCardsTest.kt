package tj.app.quran_todo.ui.share

import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.ui.i18n.shareCardCopy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ShareCardsTest {
    private fun content(translation: String?) = ShareCardContent(
        surah = 94, from = 5, to = 6,
        arabic = "فَإِنَّ مَعَ ٱلْعُسْرِ يُسْرًا",
        translation = translation,
        source = "Rowwad Translation Center",
    )

    // Real QuranEnc texts carry marks of footnotes inside the text.
    private val samples = listOf(
        "So, surely with hardship comes ease.",
        "Воистину, вслед за тягостью[1] наступает облегчение[2].",
        "[12] At the start, a mark.[2011] And at the end[3]",
        "Not a mark: [a], [12345678], [], [1 2], [١٢].",
        "Nested [[3]] and unclosed [4 and stray ] bracket",
        "",
        "Только [7]",
    )

    @Test
    fun theKeysAreThoseOfTheIosWallpaperStyles() {
        assertEquals(listOf("dark", "paper", "emerald", "arabicOnly", "blur", "minimal"), ShareTemplate.entries.map { it.key })
        assertEquals(6, ShareTemplate.entries.size)
        for (template in ShareTemplate.entries) assertEquals(template, ShareTemplate.fromKey(template.key))
        assertNull(ShareTemplate.fromKey("sepia"))
        assertNull(ShareTemplate.fromKey(null))
    }

    @Test
    fun analyticsNamesAreSnakeCase() {
        val snake = Regex("^[a-z][a-z0-9_]*$")
        for (template in ShareTemplate.entries) assertTrue(snake.matches(template.analyticsName), template.analyticsName)
        assertEquals(6, ShareTemplate.entries.map { it.analyticsName }.toSet().size)
    }

    @Test
    fun theTranslationIsCharacterForCharacterTheSource() {
        for (text in samples) {
            val card = content(text)
            assertEquals(text, card.translation, "stored as it is")
            // Cut into runs and marks, and joined again: not one character is lost or changed.
            assertEquals(text, card.translationPieces().joinToString("") { it.text }, "pieces of '$text'")
            assertEquals(text, card.translationFor(ShareTemplate.PAPER))
        }
    }

    @Test
    fun footnoteMarksAreFoundButNeverDropped() {
        val pieces = content("вслед за тягостью[1] наступает[2011]").translationPieces()
        assertEquals(listOf("вслед за тягостью", "[1]", " наступает", "[2011]"), pieces.map { it.text })
        assertEquals(listOf(false, true, false, true), pieces.map { it.isFootnoteMark })
        // Five digits at most; letters and non-ASCII digits are text, not marks.
        val text = ShareCardContent.splitFootnoteMarks("[a] [123456] [١٢] [] [12345]")
        assertEquals(listOf("[12345]"), text.filter { it.isFootnoteMark }.map { it.text })
    }

    @Test
    fun withoutATranslationThereAreNoPieces() {
        val card = content(null)
        assertEquals(emptyList(), card.translationPieces())
        assertNull(card.translationFor(ShareTemplate.DARK))
    }

    @Test
    fun theArabicOnlyLookShowsNoTranslationButTheContentKeepsIt() {
        val card = content("So, surely with hardship[1] comes ease.")
        assertNull(card.translationFor(ShareTemplate.ARABIC_ONLY))
        assertEquals("So, surely with hardship[1] comes ease.", card.translation)
        for (template in ShareTemplate.entries.filter { it != ShareTemplate.ARABIC_ONLY }) {
            assertEquals(card.translation, card.translationFor(template), template.key)
        }
    }

    @Test
    fun theReferenceIsOneAyahOrARange() {
        assertEquals("94:5–6", content("x").reference())
        assertEquals("94:5-6", content("x").reference("-"))
        val single = ShareCardContent(2, 255, 255, "x", null, null)
        assertEquals("2:255", single.reference())
    }

    @Test
    fun aCardHoldsAtMostEightAyahs() {
        assertEquals(8, ShareCardContent.MAX_AYAHS)
        assertEquals(12, ShareCardContent.clampedTo(from = 5, to = 12))
        assertEquals(12, ShareCardContent.clampedTo(from = 5, to = 40))
        assertEquals(5, ShareCardContent.clampedTo(from = 5, to = 3))
    }

    @Test
    fun theWordsExistInEveryLanguage() {
        for (language in AppLanguage.entries) {
            val copy = shareCardCopy(language)
            assertTrue(copy.title.isNotBlank() && copy.share.isNotBlank() && copy.chooserTitle.isNotBlank() && copy.failed.isNotBlank())
            val names = ShareTemplate.entries.map { copy.templateName(it) }
            assertEquals(6, names.toSet().size, "$language: six different names")
            assertTrue(copy.cardDescription("94:5").contains("94:5"))
            assertTrue(copy.source("Rowwad").contains("Rowwad"))
        }
    }
}
