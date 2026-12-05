package tj.app.quran_todo.ui.ayah

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.data.translation.CompareDescriptions
import tj.app.quran_todo.data.translation.CompareTranslationsModel
import tj.app.quran_todo.data.translation.TranslationCatalog
import tj.app.quran_todo.data.translation.TranslationChoiceStore
import tj.app.quran_todo.ui.i18n.ayahActionsCopy
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CompareTranslationsTest {
    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val bundled = TranslationCatalog.bundledKeys

    private suspend fun rows(ui: AppLanguage, available: Set<String> = bundled) = CompareTranslationsModel.rows(
        ui = ui,
        current = TranslationCatalog.defaultFor(ui),
        editions = TranslationCatalog.all,
        textOf = { edition -> if (edition.key in available) "text ${edition.key}" else null },
    )

    @Test
    fun currentFirstThenOwnLanguageThenOthers() = runTest {
        val rows = rows(AppLanguage.RU)
        assertEquals("ru.muntahab", rows.first().key)
        assertTrue(rows.first().current)
        assertEquals(bundled, rows.map { it.key }.toSet())
        assertEquals(1, rows.count { it.current })
    }

    @Test
    fun retiredAndMissingEditionsAreNeverListed() = runTest {
        val everything = TranslationCatalog.all.map { it.key }.toSet()
        val rows = rows(AppLanguage.EN, everything)
        assertTrue(rows.none { it.key in TranslationCatalog.retiredKeys })
        assertEquals("qc:84", rows.first().key)
        // an edition without text on the phone is left out
        assertFalse(rows(AppLanguage.TR, setOf("qe:turkish_shahin")).any { it.key == "qe:tajik_arifi" })
        assertEquals(listOf("qe:turkish_shahin"), rows(AppLanguage.TR, setOf("qe:turkish_shahin")).map { it.key })
    }

    @Test
    fun sameLanguageEditionsComeRightAfterTheCurrentOne() {
        val current = TranslationCatalog.defaultFor(AppLanguage.TG)
        val ordered = CompareTranslationsModel.order(current, TranslationCatalog.all, AppLanguage.RU)
        assertEquals(current.key, ordered.first().key)
        val firstOther = ordered.indexOfFirst { it.language != current.language }
        assertTrue(ordered.drop(firstOther).none { it.language == current.language })
        assertTrue(ordered.none { TranslationCatalog.isRetired(it) })
    }

    @Test
    fun descriptionsExistInAllLanguages() {
        val muntahab = TranslationCatalog.byKey("ru.muntahab")!!
        val shahin = TranslationCatalog.byKey("qe:turkish_shahin")!!
        AppLanguage.entries.forEach { language ->
            assertTrue(CompareDescriptions.of(muntahab, language).isNotBlank())
            assertTrue(CompareDescriptions.of(muntahab, language) != CompareDescriptions.of(shahin, language))
            assertTrue(ayahActionsCopy(language).compareTranslations.isNotBlank())
            assertTrue(ayahActionsCopy(language).readWithThis.isNotBlank())
        }
        assertEquals("with short explanations", CompareDescriptions.of(muntahab, AppLanguage.EN).lowercase())
    }

    @Test
    fun useEditionSavesTheChoice() {
        var saved: String? = null
        val store = TranslationChoiceStore(read = { saved }, write = { saved = it })
        val logged = mutableListOf<String>()
        val vm = CompareTranslationsViewModel(
            language = { AppLanguage.RU },
            store = store,
            textOf = { null },
            editions = { emptyList() },
            log = { logged += it },
        )
        assertTrue(vm.useEdition("qe:tajik_arifi"))
        assertEquals("qe:tajik_arifi", store.editionFor(AppLanguage.RU).key)
        // a retired edition is refused
        assertFalse(vm.useEdition("ru.kuliev"))
        assertFalse(vm.useEdition("ru"))
        assertEquals("qe:tajik_arifi", store.editionFor(AppLanguage.RU).key)
        assertEquals(2, logged.size) // opened + switched
    }

    @Test
    fun readingNowFollowsTheNewChoice() = runTest {
        var saved: String? = null
        val store = TranslationChoiceStore(read = { saved }, write = { saved = it })
        val vm = CompareTranslationsViewModel(
            language = { AppLanguage.RU },
            store = store,
            textOf = { "text" },
            editions = { TranslationCatalog.offered() },
            log = {},
        )
        testScheduler.advanceUntilIdle()
        assertEquals("ru.muntahab", vm.ui.value.rows.first { it.current }.key)
        vm.useEdition("qe:tajik_arifi")
        testScheduler.advanceUntilIdle()
        assertEquals("qe:tajik_arifi", vm.ui.value.rows.first { it.current }.key)
    }
}
