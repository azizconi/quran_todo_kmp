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
        store.select(AppLanguage.RU, edition("qc:84"))
        store.select(AppLanguage.TR, edition("ru.muntahab"))

        assertEquals("qc:84", store.editionFor(AppLanguage.RU).key)
        assertEquals("ru.muntahab", store.editionFor(AppLanguage.TR).key)
        // The others are untouched: a change of the language of the interface takes the choice of that language.
        assertEquals("qc:84", store.editionFor(AppLanguage.EN).key)
        assertEquals("qe:tajik_arifi", store.editionFor(AppLanguage.TG).key)
    }

    @Test
    fun aSavedChoiceOfALegacyDefaultShowsTheDefaultSinceTheyAreRetired() {
        // "ru" is the cache key of Kuliev: retired on 2026-12-01 together with the other old defaults, a choice that names it shows
        // the bundled edition of the language (the migration moves it once and the welcome says so). The exception since 2026-12-06 is
        // "tr", the key of Elmalili: it passed the checks and is offered as the second Turkish edition.
        stored = """{"ru":"ru","en":"en","tr":"tr","uz":"uz","tg":"tg"}"""
        AppLanguage.entries.filter { it != AppLanguage.TR }.forEach { language ->
            assertEquals(TranslationCatalog.defaultFor(language).key, store.editionFor(language).key, "$language")
        }
        assertEquals("tr", store.editionFor(AppLanguage.TR).key)
    }

    @Test
    fun aTranslationInAnotherLanguageCanBeChosen() {
        store.select(AppLanguage.RU, edition("qc:84"))
        assertEquals("qc:84", store.editionFor(AppLanguage.RU).key)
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
        assertEquals("ru.muntahab", store.editionFor(AppLanguage.RU).key)
        // The old default lives under the code of its language, never under its source id: "tr.yazir" is not a key.
        assertEquals("qe:turkish_shahin", store.editionFor(AppLanguage.TR).key)
        val broken = TranslationChoiceStore(read = { "not json" }, write = {})
        assertEquals("ru.muntahab", broken.editionFor(AppLanguage.RU).key)
    }

    @Test
    fun everyChoiceChangesTheRevision() {
        val before = store.revision.value
        store.select(AppLanguage.RU, edition("qc:84"))
        assertEquals(before + 1, store.revision.value)
        store.restore(mapOf("tr" to "qe:turkish_shahin"))
        assertEquals(before + 2, store.revision.value)
    }

    @Test
    fun restoreTakesTheValidChoicesAndKeepsTheOthers() {
        store.select(AppLanguage.EN, edition("ru.muntahab"))
        store.restore(mapOf("ru" to "qc:84", "xx" to "ru.muntahab", "tr" to "nobody", "uz" to "ru.osmanov"))

        assertEquals("qc:84", store.editionFor(AppLanguage.RU).key)
        assertEquals("ru.muntahab", store.editionFor(AppLanguage.EN).key, "a language that the file does not mention keeps its choice")
        assertEquals(mapOf("en" to "ru.muntahab", "ru" to "qc:84"), store.choices(), "a retired edition of a backup is not taken back")
    }

    @Test
    fun twoEditionsHaveTwoCacheKeys() {
        // The cache of Kuliev (under "ru") and of Al-Muntakhab (under "ru.muntahab") cannot be mixed up.
        assertTrue(edition("ru").key != edition("ru.muntahab").key)
        store.select(AppLanguage.RU, edition("ru.muntahab"))
        val chosen = store.editionFor(AppLanguage.RU)
        store.select(AppLanguage.RU, edition("qc:84"))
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
        fresh.restore(mapOf("tg" to "tg", "ru" to "qc:84"))
        assertEquals("qe:tajik_arifi", fresh.editionFor(AppLanguage.TG).key)
        assertEquals(mapOf("ru" to "qc:84"), fresh.choices())
    }

    @Test
    fun moveRetiredChoicesReplacesThemWithTheBundledEditionOfTheirLanguage() {
        stored = """{"tr":"tr.diyanet","ru":"ru.porokhova","en":"en","tg":"tr.ozturk","uz":"qc:84"}"""
        val moved = store.moveRetiredChoices()
        assertEquals(mapOf("tr" to "tr.diyanet", "ru" to "ru.porokhova", "en" to "en", "tg" to "tr.ozturk"), moved)
        assertEquals("qe:turkish_shahin", store.editionFor(AppLanguage.TR).key)
        assertEquals("ru.muntahab", store.editionFor(AppLanguage.RU).key)
        // Ozturk shown under a Tajik interface was a Turkish text: it becomes the Turkish bundled edition.
        assertEquals("qe:turkish_shahin", store.choices()["tg"])
        assertEquals("qc:84", store.choices()["en"], "the old Saheeh of Tanzil becomes Taqi Usmani")
        assertEquals("qc:84", store.choices()["uz"], "a kept edition is not touched")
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
