package tj.app.quran_todo.data.translation

import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.code
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TranslationChoiceTest {
    private var stored: String? = null
    private val store = TranslationChoiceStore(read = { stored }, write = { stored = it })

    private fun edition(key: String) = TranslationCatalog.byKey(key)!!

    @Test
    fun withoutAChoiceEveryLanguageShowsItsDefault() {
        AppLanguage.entries.forEach { language ->
            assertEquals(TranslationCatalog.defaultFor(language).key, store.editionFor(language).key)
        }
        assertTrue(store.choices().isEmpty(), "defaults are not choices")
    }

    @Test
    fun theChoiceIsKeptPerLanguageOfTheInterface() {
        store.select(AppLanguage.RU, edition("ru.abuadel"))
        store.select(AppLanguage.TR, edition("qc:210"))

        assertEquals("ru.abuadel", store.editionFor(AppLanguage.RU).key)
        assertEquals("qc:210", store.editionFor(AppLanguage.TR).key)
        // The others are untouched: a change of the language of the interface takes the choice of that language.
        assertEquals("qe:english_saheeh", store.editionFor(AppLanguage.EN).key)
        assertEquals("qe:tajik_arifi", store.editionFor(AppLanguage.TG).key)
    }

    @Test
    fun aSavedChoiceOfALegacyDefaultStillMeansTheOldEdition() {
        // "ru" is the cache key of Kuliev: a choice (or a backup) that names it keeps showing Kuliev, not the bundled edition.
        stored = """{"ru":"ru","en":"en","tr":"tr","uz":"uz"}"""
        AppLanguage.entries.filter { it != AppLanguage.TG }.forEach { language ->
            val edition = store.editionFor(language)
            assertEquals(language.code, edition.key)
            assertTrue(edition.isLegacyDefault)
            assertTrue(!edition.isDefault)
        }
    }

    @Test
    fun aTranslationInAnotherLanguageCanBeChosen() {
        store.select(AppLanguage.RU, edition("en"))
        assertEquals("en", store.editionFor(AppLanguage.RU).key)
        assertEquals(AppLanguage.EN, store.editionFor(AppLanguage.RU).appLanguage)
    }

    @Test
    fun theChoiceSurvivesARestart() {
        store.select(AppLanguage.RU, edition("ru.muntahab"))
        val reopened = TranslationChoiceStore(read = { stored }, write = { stored = it })
        assertEquals("ru.muntahab", reopened.editionFor(AppLanguage.RU).key)
    }

    @Test
    fun anUnknownOrDamagedChoiceFallsBackToTheDefault() {
        stored = """{"ru":"ru.nobody","tr":"tr.yazir"}"""
        assertEquals("qe:russian_rwwad", store.editionFor(AppLanguage.RU).key)
        // The old default lives under the code of its language, never under its source id: "tr.yazir" is not a key.
        assertEquals("qe:turkish_shahin", store.editionFor(AppLanguage.TR).key)
        val broken = TranslationChoiceStore(read = { "not json" }, write = {})
        assertEquals("qe:russian_rwwad", broken.editionFor(AppLanguage.RU).key)
    }

    @Test
    fun everyChoiceChangesTheRevision() {
        val before = store.revision.value
        store.select(AppLanguage.RU, edition("ru.abuadel"))
        assertEquals(before + 1, store.revision.value)
        store.restore(mapOf("tr" to "qc:210"))
        assertEquals(before + 2, store.revision.value)
    }

    @Test
    fun restoreTakesTheValidChoicesAndKeepsTheOthers() {
        store.select(AppLanguage.EN, edition("qc:85"))
        store.restore(mapOf("ru" to "ru.osmanov", "xx" to "ru.abuadel", "tr" to "nobody"))

        assertEquals("ru.osmanov", store.editionFor(AppLanguage.RU).key)
        assertEquals("qc:85", store.editionFor(AppLanguage.EN).key, "a language that the file does not mention keeps its choice")
        assertEquals(mapOf("en" to "qc:85", "ru" to "ru.osmanov"), store.choices())
    }

    @Test
    fun twoEditionsOfOneLanguageHaveTwoCacheKeys() {
        // The cache of Kuliev (under "ru") and of Abu Adel (under "ru.abuadel") cannot be mixed up.
        assertTrue(edition("ru").key != edition("ru.abuadel").key)
        store.select(AppLanguage.RU, edition("ru.abuadel"))
        val chosen = store.editionFor(AppLanguage.RU)
        store.select(AppLanguage.RU, edition("ru"))
        assertTrue(chosen.key != store.editionFor(AppLanguage.RU).key)
    }

    @Test
    fun aSavedOrRestoredChoiceOfARetiredEditionShowsTheDefault() {
        // Ayati ("tg") has confirmed errors: a stored choice falls back to the bundled edition, a backup does not bring it back.
        stored = """{"tg":"tg"}"""
        assertEquals("qe:tajik_arifi", store.editionFor(AppLanguage.TG).key)
        assertEquals(mapOf("tg" to "tg"), store.choices(), "the migration still sees it and records it as the previous edition")

        var backup: String? = null
        val fresh = TranslationChoiceStore(read = { backup }, write = { backup = it })
        fresh.restore(mapOf("tg" to "tg", "ru" to "ru.osmanov"))
        assertEquals("qe:tajik_arifi", fresh.editionFor(AppLanguage.TG).key)
        assertEquals(mapOf("ru" to "ru.osmanov"), fresh.choices())
    }

    @Test
    fun moveRetiredChoicesReplacesThemWithTheBundledEditionOfTheirLanguage() {
        stored = """{"tr":"tr.diyanet","ru":"ru.porokhova","en":"en","tg":"tr.ozturk"}"""
        val moved = store.moveRetiredChoices()
        assertEquals(mapOf("tr" to "tr.diyanet", "ru" to "ru.porokhova", "tg" to "tr.ozturk"), moved)
        assertEquals("qe:turkish_shahin", store.editionFor(AppLanguage.TR).key)
        assertEquals("qe:russian_rwwad", store.editionFor(AppLanguage.RU).key)
        // Ozturk shown under a Tajik interface was a Turkish text: it becomes the Turkish bundled edition.
        assertEquals("qe:turkish_shahin", store.choices()["tg"])
        assertEquals("en", store.choices()["en"])
        assertTrue(store.moveRetiredChoices().isEmpty(), "safe to repeat")
    }

    @Test
    fun rowwadChoicesAreMovedToTheBundledEditionOfTheirLanguage() {
        stored = """{"tr":"qe:turkish_rwwad","uz":"qe:uzbek_rwwad"}"""
        assertEquals("qe:turkish_shahin", store.editionFor(AppLanguage.TR).key)
        assertEquals("qe:uzbek_sadiq", store.editionFor(AppLanguage.UZ).key)
        val moved = store.moveRetiredChoices()
        assertEquals(mapOf("tr" to "qe:turkish_rwwad", "uz" to "qe:uzbek_rwwad"), moved)
        assertEquals("qe:turkish_shahin", store.choices()["tr"])
        assertEquals("qe:uzbek_sadiq", store.choices()["uz"])
    }
}
