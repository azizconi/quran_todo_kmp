package tj.app.quran_todo.data.translation

import kotlinx.coroutines.test.runTest
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.sources.SourceProfile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TranslationMigrationV2Test {
    private var choiceJson: String? = null
    private var previousJson: String? = null
    private var done = false
    private val choices = TranslationChoiceStore(read = { choiceJson }, write = { choiceJson = it })

    private fun edition(key: String) = TranslationCatalog.byKey(key)!!

    private fun migration() = TranslationMigrationV2(choices, { previousJson }, { previousJson = it }, { done }, { done = true })

    private fun upgrade(language: AppLanguage, profile: SourceProfile = SourceProfile.Open) =
        StoredTranslationUpgrade(choices, { previousJson }, { previousJson = it }, { language }, { profile })

    /** What migration 1 leaves behind: the old default of every language pinned as a choice. */
    private fun pinOldDefaults() = AppLanguage.entries.forEach { choices.select(it, TranslationCatalog.legacyDefaultFor(it)) }

    private val ios = SourceProfile(licensed = true)

    @Test
    fun legacyChoicesBecomeTheBundledEditions() {
        pinOldDefaults()
        assertEquals(5, migration().runOnce())
        AppLanguage.entries.forEach { assertEquals(TranslationCatalog.defaultFor(it).key, choices.editionFor(it).key) }
        assertTrue(done)
        assertEquals("qe:tajik_arifi", choices.editionFor(AppLanguage.TG).key)
        assertTrue(choices.choices().values.none { edition(it).isLegacyDefault })
    }

    @Test
    fun anExplicitChoiceIsNeverTouched() {
        pinOldDefaults()
        choices.select(AppLanguage.RU, edition("qc:84"))
        choices.select(AppLanguage.TR, edition("ru.muntahab"))
        migration().runOnce()
        assertEquals("qc:84", choices.editionFor(AppLanguage.RU).key)
        assertEquals("ru.muntahab", choices.editionFor(AppLanguage.TR).key)
        assertNull(PreviousEditions.decode(previousJson)["ru"])
        assertNull(PreviousEditions.decode(previousJson)["tr"])
    }

    @Test
    fun noChoicesMeansNothingToDo() {
        assertEquals(0, migration().runOnce())
        assertTrue(done)
        assertNull(previousJson)
    }

    @Test
    fun repeatingIsSafe() {
        pinOldDefaults()
        migration().runOnce()
        val after = choiceJson
        val previous = previousJson
        assertEquals(0, migration().runOnce())
        // Even without the flag a second run finds no legacy choice and keeps the recorded previous editions.
        done = false
        assertEquals(0, migration().runOnce())
        assertEquals(after, choiceJson)
        assertEquals(previous, previousJson)
    }

    @Test
    fun tajikHasNoWayBack() = runTest {
        pinOldDefaults()
        migration().runOnce()
        val offer = assertNotNull(upgrade(AppLanguage.TG).offer())
        assertFalse(offer.canKeepPrevious)
        assertEquals("tg", offer.previousKey)
        assertEquals("qe:tajik_arifi", offer.newEditionKey)
        upgrade(AppLanguage.TG).keepPrevious(offer)
        assertEquals("qe:tajik_arifi", choices.editionFor(AppLanguage.TG).key)
    }

    @Test
    fun noOldEditionCanComeBackOnEitherPlatform() = runTest {
        pinOldDefaults()
        migration().runOnce()
        // Every old default is retired (owner decision 2026-12-01): the welcome says so, and there is no way back. Since 2026-12-06 the
        // exception is Turkish: Elmalili (key "tr") passed the checks and is offered again, so "Keep" is real there.
        listOf(SourceProfile.Open, ios).forEach { profile ->
            AppLanguage.entries.forEach { language ->
                val offer = assertNotNull(upgrade(language, profile).offer(), "$language")
                assertEquals(language == AppLanguage.TR, offer.canKeepPrevious, "$language")
                assertEquals(TranslationCatalog.defaultFor(language).key, offer.newEditionKey)
            }
        }
    }

    @Test
    fun keepPreviousChangesNothingForARetiredEdition() = runTest {
        pinOldDefaults()
        migration().runOnce()
        val source = upgrade(AppLanguage.EN)
        val offer = assertNotNull(source.offer())
        assertEquals("qc:84", offer.newEditionKey)
        assertEquals("en", offer.previousKey)
        assertNotNull(offer.previousEditionName)
        source.keepPrevious(offer)
        assertEquals("qc:84", choices.editionFor(AppLanguage.EN).key)
        // Other languages keep their own offers.
        assertNotNull(upgrade(AppLanguage.RU).offer())
    }

    @Test
    fun noOfferWhenThePersonChoseSomethingElseSince() = runTest {
        pinOldDefaults()
        migration().runOnce()
        choices.select(AppLanguage.RU, edition("qc:84"))
        assertNull(upgrade(AppLanguage.RU).offer())
    }

    @Test
    fun aHandPickedRetiredEditionIsMovedAndTheWelcomeSaysSo() = runTest {
        choices.select(AppLanguage.TR, edition("tr.diyanet"))
        val source = upgrade(AppLanguage.TR)
        val offer = assertNotNull(source.offer())
        assertEquals("tr.diyanet", offer.previousKey)
        assertEquals("qe:turkish_shahin", offer.newEditionKey)
        assertFalse(offer.canKeepPrevious, "a retired edition has no way back")
        assertEquals("qe:turkish_shahin", choices.editionFor(AppLanguage.TR).key)
        source.keepPrevious(offer)
        assertEquals("qe:turkish_shahin", choices.editionFor(AppLanguage.TR).key)
    }
}
