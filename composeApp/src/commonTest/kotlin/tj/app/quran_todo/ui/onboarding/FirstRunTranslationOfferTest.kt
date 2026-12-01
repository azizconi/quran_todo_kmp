package tj.app.quran_todo.ui.onboarding

import kotlinx.coroutines.test.runTest
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.data.translation.TextLanguage
import tj.app.quran_todo.data.translation.TranslationCatalog
import tj.app.quran_todo.data.translation.TranslationChoiceStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Stage 7 of MORE_LANGUAGES_PLAN: the first run offers the translation in the language of the phone or of its country. */
class FirstRunTranslationOfferTest {
    // Every language of the catalog, as if all were approved, so that the new languages take part.
    private fun editionsIn(language: TextLanguage) = TranslationCatalog.all.filter { it.language == language && !TranslationCatalog.isRetired(it) }
    private fun offer(ui: AppLanguage, tags: List<String> = emptyList(), region: String? = null) =
        FirstRunTranslationOffer.edition(ui, tags, region, TextLanguage.all, ::editionsIn)

    private var stored: String? = null
    private val store = TranslationChoiceStore(read = { stored }, write = { stored = it })

    @Test
    fun thePhoneOrItsCountryNamesTheLanguage() {
        assertEquals("prs", offer(AppLanguage.EN, listOf("fa-AF"))?.language?.code)
        assertEquals("prs", offer(AppLanguage.EN, listOf("en-AF"), region = "AF")?.language?.code)
        assertEquals("de", offer(AppLanguage.RU, listOf("ru-DE", "de-DE"))?.language?.code)
        assertEquals(editionsIn(TextLanguage.byCode("prs")!!).first(), offer(AppLanguage.EN, listOf("fa-AF")), "the main edition")
    }

    @Test
    fun nothingWhenThePhoneSpeaksTheInterfaceLanguageOrOneWithoutEditions() {
        assertNull(offer(AppLanguage.RU, listOf("ru-RU"), region = "RU"))
        assertNull(offer(AppLanguage.EN, listOf("fi-FI"), region = "FI"))
        assertNull(offer(AppLanguage.EN))
    }

    @Test
    fun onlyApprovedEditionsInARealBuild() {
        // Since 2026-12-01 every edition of the waves is approved: a real build offers the German one to a German phone.
        TranslationCatalog.all.filter { it.appLanguage == null }.map { it.language.code }.distinct().forEach { tag ->
            val real = FirstRunTranslationOffer.edition(AppLanguage.EN, listOf(tag), null)
            assertTrue(real == null || real.approved, tag)
        }
        assertEquals("qe:german_bubenheim", FirstRunTranslationOffer.edition(AppLanguage.EN, listOf("de-DE"), null)?.key)
    }

    @Test
    fun theTapKeepsTheChoiceWhenTheAyahComes() = runTest {
        val dari = TranslationCatalog.byKey("qe:dari_badkhashani")!!
        assertTrue(FirstRunTranslationOffer.take(AppLanguage.EN, dari, store) { "text" })
        assertTrue(FirstRunTranslationOffer.isTaken(AppLanguage.EN, dari, store))
        FirstRunTranslationOffer.undo(AppLanguage.EN, store)
        assertEquals(TranslationCatalog.defaultFor(AppLanguage.EN), store.editionFor(AppLanguage.EN))
        assertTrue(store.choices().isEmpty(), "undo leaves no choice behind")
    }

    @Test
    fun withoutNetworkTheBundledEditionStays() = runTest {
        val dari = TranslationCatalog.byKey("qe:dari_badkhashani")!!
        assertFalse(FirstRunTranslationOffer.take(AppLanguage.EN, dari, store) { null })
        assertFalse(FirstRunTranslationOffer.isTaken(AppLanguage.EN, dari, store))
        assertEquals(TranslationCatalog.defaultFor(AppLanguage.EN), store.editionFor(AppLanguage.EN))
    }
}
