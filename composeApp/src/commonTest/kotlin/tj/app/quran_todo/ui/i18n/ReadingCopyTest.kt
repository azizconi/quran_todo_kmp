package tj.app.quran_todo.ui.i18n

import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.ui.reader.ReaderView
import tj.app.quran_todo.ui.reader.ScrubBubble
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class ReadingCopyTest {
    private val stars = "★☆✦✧✩✪✫✬✭✮✯✰"

    @Test
    fun everyLanguageHasEveryString() {
        for (language in AppLanguage.entries) {
            val copy = readingCopy(language)
            assertEquals(language, copy.language)
            val strings = copy.all()
            assertEquals(readingCopy(AppLanguage.EN).all().size, strings.size, language.name)
            strings.forEachIndexed { index, text -> assertTrue(text.isNotBlank(), "$language string #$index is empty") }
        }
    }

    @Test
    fun theLanguagesDoNotReuseTheEnglishText() {
        val english = readingCopy(AppLanguage.EN)
        for (language in listOf(AppLanguage.RU, AppLanguage.TG)) {
            val copy = readingCopy(language)
            assertNotEquals(english.viewTitle, copy.viewTitle)
            assertNotEquals(english.scrollHint, copy.scrollHint)
            assertNotEquals(english.bookmarksEmpty, copy.bookmarksEmpty)
        }
    }

    @Test
    fun noWordOfFreeOrNoAdsAndNoStar() {
        val forbidden = listOf("бесплатно", "без рекламы", "free", "no ads", "star", "безплатно", "ройгон", "reklamsiz", "ücretsiz", "bepul")
        for (language in AppLanguage.entries) {
            for (text in readingCopy(language).all()) {
                val lower = text.lowercase()
                for (word in forbidden) assertFalse(word in lower, "$language: «$text» has «$word»")
                assertTrue(text.none { it in stars }, "$language: «$text» has a star")
            }
        }
    }

    @Test
    fun thePatternsAreFilled() {
        for (language in AppLanguage.entries) {
            val copy = readingCopy(language)
            val bubble = copy.scrubBubble(ScrubBubble(ayah = 255, page = 42, juz = 3))
            assertTrue("255" in bubble && "42" in bubble && "3" in bubble, bubble)
            assertTrue("{" !in bubble)
            assertTrue("42" in copy.backToPage(42))
            assertTrue("7" in copy.listenFrom(7))
            assertTrue("3" in copy.repeatTimes(3))
            assertTrue("12" in copy.similar(12))
            assertTrue("Al-Imran" in copy.surahEnd("Al-Imran"))
            val progress = copy.ayahOf(255, 286, 3)
            assertTrue("255" in progress && "286" in progress && "3" in progress, progress)
            val from = copy.quranFrom("Al-Baqarah", 255)
            assertEquals("Al-Baqarah · 255", from)
        }
    }

    @Test
    fun everyViewHasItsOwnRow() {
        for (language in AppLanguage.entries) {
            val copy = readingCopy(language)
            val rows = ReaderView.entries.map { copy.view(it) }
            assertEquals(rows.size, rows.toSet().size, "$language: the rows of «Aa» differ")
            assertEquals(copy.viewPages, copy.view(ReaderView.PAGES))
        }
    }
}
