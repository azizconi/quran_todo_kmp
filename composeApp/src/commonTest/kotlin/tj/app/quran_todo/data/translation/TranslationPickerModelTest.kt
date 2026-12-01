package tj.app.quran_todo.data.translation

import tj.app.quran_todo.common.i18n.AppLanguage
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Stage 4 of MORE_LANGUAGES_PLAN: what the sheet of editions shows first, how it is searched, and the names of the languages. */
class TranslationPickerModelTest {
    // Every language of the catalog, as if all were approved (the review mode), so that the new languages take part.
    private val languages = TextLanguage.all
    private fun editionsIn(language: TextLanguage) = TranslationCatalog.all.filter { it.language == language && !TranslationCatalog.isRetired(it) }

    private fun sections(ui: AppLanguage, tags: List<String> = emptyList(), region: String? = null, query: String = "", chosen: TranslationEdition? = null) =
        TranslationPickerModel.sections(ui, chosen, tags, region, query, languages, ::editionsIn)

    private fun codes(groups: List<PickerLanguage>) = groups.map { it.language.code }

    @AfterTest
    fun reset() {
        TranslationCatalog.reviewMode = false
    }

    @Test
    fun theInterfaceLanguageAloneIsTheUsualCase() {
        val result = sections(AppLanguage.RU)
        assertEquals(listOf("ru"), codes(result.forYou))
        assertNull(result.results)
        assertTrue("ru" !in codes(result.others))
        assertEquals(languages.size - 1, result.others.size)
    }

    @Test
    fun thePhoneAndItsRegionBringTheirLanguagesUp() {
        assertEquals(listOf("en", "fa"), codes(sections(AppLanguage.EN, tags = listOf("en-IR"), region = "IR").forYou))
        assertEquals(listOf("ru", "de"), codes(sections(AppLanguage.RU, tags = listOf("de-DE", "ru-DE")).forYou))
        assertEquals(listOf("en", "prs"), codes(sections(AppLanguage.EN, tags = listOf("fa-AF"), region = "AF").forYou))
        // At most three besides the interface.
        assertEquals(4, sections(AppLanguage.EN, tags = listOf("de-DE", "fr-FR", "pt-BR", "ja-JP")).forYou.size)
    }

    @Test
    fun theChosenEditionKeepsItsLanguageInFront() {
        val german = TranslationCatalog.byKey("qe:german_bubenheim")!!
        assertEquals(listOf("tr", "de"), codes(sections(AppLanguage.TR, chosen = german).forYou))
    }

    @Test
    fun deviceTags() {
        assertEquals("ms", TranslationPickerModel.languageOfTag("ms-MY")?.code)
        assertEquals("prs", TranslationPickerModel.languageOfTag("fa_AF")?.code)
        assertEquals("fa", TranslationPickerModel.languageOfTag("fa-IR")?.code)
        // Sorani Kurdish left the waves (its only edition has no documented reputation): the tag finds no language.
        assertNull(TranslationPickerModel.languageOfTag("ku-IQ"))
        assertEquals("uz", TranslationPickerModel.languageOfTag("uz-Latn-UZ")?.code)
        assertNull(TranslationPickerModel.languageOfTag("fi-FI"))
        assertNull(TranslationPickerModel.languageOfTag(""))
    }

    @Test
    fun theSearchFindsALanguageByAnyOfItsNames() {
        listOf("немецкий", "German", "Deutsch", "almanca").forEach { query ->
            assertEquals(listOf("de"), codes(sections(AppLanguage.RU, query = query).results!!), query)
        }
        assertTrue("tr" in codes(sections(AppLanguage.EN, query = "Turkce").results!!), "marks left out")
        assertTrue("uz" in codes(sections(AppLanguage.EN, query = "ozbek").results!!), "the ‘ left out")
        assertTrue("de" in codes(sections(AppLanguage.TG, query = "олмонӣ").results!!))
    }

    @Test
    fun theSearchFindsATranslatorAndKeepsOnlyHisEditions() {
        val found = sections(AppLanguage.EN, query = "Bubenheim").results!!
        assertEquals(listOf("de"), codes(found))
        assertEquals(listOf("qe:german_bubenheim"), found.single().editions.map { it.key })
        assertTrue(sections(AppLanguage.EN, query = "zzzz").results!!.isEmpty())
        assertTrue(sections(AppLanguage.EN, query = "   ").results == null, "blank is no search")
    }

    @Test
    fun everyTextLanguageHasItsNamesInTheFiveInterfaceLanguages() {
        TextLanguage.all.forEach { language ->
            assertTrue(LanguageNames.has(language.code), language.code)
            AppLanguage.entries.forEach { ui -> assertTrue(LanguageNames.of(language.code, ui).isNotBlank()) }
        }
        val russian = PickerLanguage(TextLanguage.RU, LanguageNames.of("ru", AppLanguage.RU), emptyList())
        assertFalse(russian.showsLocalName, "Русский is not said twice")
    }

    @Test
    fun theReviewModeOffersTheEditionsWaitingForTheirCheck() {
        // Nothing waits since 2026-12-01 (all 20 languages approved); the review mode adds an edition only when one does.
        TranslationCatalog.all.filter { !it.approved }.forEach { waiting ->
            assertTrue(TranslationCatalog.offered().none { it.key == waiting.key })
        }
        val plain = TranslationCatalog.offered().map { it.key }.toSet()
        TranslationCatalog.reviewMode = true
        assertTrue(TranslationCatalog.offered().map { it.key }.toSet().containsAll(plain))
        assertTrue(TranslationCatalog.offered().none { TranslationCatalog.isRetired(it) }, "never a retired one")
    }
}
