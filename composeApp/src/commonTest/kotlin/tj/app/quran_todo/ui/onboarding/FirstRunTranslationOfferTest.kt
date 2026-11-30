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
        assertEquals("ur", offer(AppLanguage.EN, listOf("ur-PK"))?.language?.code)
        assertEquals("ur", offer(AppLanguage.EN, listOf("en-PK"), region = "PK")?.language?.code)
        assertEquals("ky", offer(AppLanguage.RU, listOf("ru-KG", "ky-KG"))?.language?.code)
        assertEquals(editionsIn(TextLanguage.byCode("ur")!!).first(), offer(AppLanguage.EN, listOf("ur")), "the main edition")
    }

    @Test
    fun nothingWhenThePhoneSpeaksTheInterfaceLanguageOrOneWithoutEditions() {
        assertNull(offer(AppLanguage.RU, listOf("ru-RU"), region = "RU"))
        assertNull(offer(AppLanguage.EN, listOf("fi-FI"), region = "FI"))
        assertNull(offer(AppLanguage.EN))
    }

    @Test
    fun onlyApprovedEditionsInARealBuild() {
        val waiting = TranslationCatalog.all.first { !it.approved && it.appLanguage == null }
        val tag = waiting.language.code
        val real = FirstRunTranslationOffer.edition(AppLanguage.EN, listOf(tag), null)
        assertTrue(real == null || real.approved)
    }

    @Test
    fun theTapKeepsTheChoiceWhenTheAyahComes() = runTest {
        val urdu = TranslationCatalog.byKey("qe:urdu_junagarhi")!!
        assertTrue(FirstRunTranslationOffer.take(AppLanguage.EN, urdu, store) { "text" })
        assertTrue(FirstRunTranslationOffer.isTaken(AppLanguage.EN, urdu, store))
        FirstRunTranslationOffer.undo(AppLanguage.EN, store)
        assertEquals(TranslationCatalog.defaultFor(AppLanguage.EN), store.editionFor(AppLanguage.EN))
        assertTrue(store.choices().isEmpty(), "undo leaves no choice behind")
    }

    @Test
    fun withoutNetworkTheBundledEditionStays() = runTest {
        val urdu = TranslationCatalog.byKey("qe:urdu_junagarhi")!!
        assertFalse(FirstRunTranslationOffer.take(AppLanguage.EN, urdu, store) { null })
        assertFalse(FirstRunTranslationOffer.isTaken(AppLanguage.EN, urdu, store))
        assertEquals(TranslationCatalog.defaultFor(AppLanguage.EN), store.editionFor(AppLanguage.EN))
    }
}
