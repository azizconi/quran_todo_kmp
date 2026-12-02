package tj.app.quran_todo.data.translation

import tj.app.quran_todo.common.i18n.AppLanguage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class TranslationReportTest {
    private val saheeh = TranslationCatalog.byKey("qe:english_saheeh")!!

    @Test
    fun theUrlIsThePageOfTheAyahOfTheEditionInTheLanguageOfTheSite() {
        assertEquals("https://quranenc.com/en/browse/english_saheeh/2/255", TranslationReport.urlFor(saheeh, 2, 255, AppLanguage.EN))
        assertEquals("https://quranenc.com/tr/browse/english_saheeh/2/255", TranslationReport.urlFor(saheeh, 2, 255, AppLanguage.TR))
        assertEquals("https://quranenc.com/tg/browse/english_saheeh/114/6", TranslationReport.urlFor(saheeh, 114, 6, AppLanguage.TG))
        assertEquals("https://quranenc.com/uz/browse/english_saheeh/1/1", TranslationReport.urlFor(saheeh, 1, 1, AppLanguage.UZ))
    }

    @Test
    fun russianHasNoSiteInterfaceSoItFallsBackToEnglish() {
        assertEquals("https://quranenc.com/en/browse/english_saheeh/2/255", TranslationReport.urlFor(saheeh, 2, 255, AppLanguage.RU))
    }

    @Test
    fun onlyQuranEncEditionsCanBeReported() {
        val legacyEnglish = TranslationCatalog.byKey("en")!!
        assertNull(TranslationReport.urlFor(legacyEnglish, 1, 1, AppLanguage.EN))
        assertNotNull(TranslationReport.urlFor(saheeh, 1, 1, AppLanguage.EN))
    }
}
