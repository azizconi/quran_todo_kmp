package tj.app.quran_todo.data.translation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The editions of more languages (scripts/translations/build_mirror.py catalog). */
class GeneratedEditionsTest {
    private val generated = GeneratedEditions.all

    @Test
    fun everyGeneratedEditionIsAQuranEncTextWithAVersionInANewLanguage() {
        assertTrue(generated.isNotEmpty())
        generated.forEach { edition ->
            assertEquals(TranslationOrigin.QURAN_ENC, edition.origin, edition.key)
            assertEquals("qe:${edition.remoteId}", edition.key)
            assertNotNull(edition.version, edition.key)
            assertNull(edition.appLanguage, "${edition.key}: the five languages of the interface are not generated")
            assertTrue(!edition.scriptDiffersFromInterface, edition.key)
            assertEquals(edition, TranslationCatalog.byKey(edition.key), "a stored key resolves")
        }
        assertEquals(TranslationCatalog.all.size, TranslationCatalog.all.map { it.key }.toSet().size, "keys are unique")
    }

    @Test
    fun everyGeneratedLanguageHasEditionsAndTheRightDirection() {
        val languages = generated.map { it.language }.toSet()
        GeneratedTextLanguages.rows.forEach { (code, _, _) ->
            assertTrue(languages.any { it.code == code }, "$code has no edition")
        }
        val rtl = setOf("ar", "ur", "fa", "prs", "ps", "ug", "ckb")
        languages.forEach { language ->
            val expected = if (language.code in rtl) WritingDirection.RTL else WritingDirection.LTR
            assertEquals(expected, language.direction, language.code)
        }
    }

    @Test
    fun theArabicEditionsAreTafsirs() {
        // No Arabic tafsir is offered since 2026-12-01 (Mukhtasar and Muyassar: Salafi reading of the attributes, owner decision).
        val arabic = generated.filter { it.language.code == "ar" }
        arabic.forEach { assertEquals(EditionKind.TAFSIR, it.kind, it.key) }
    }

    @Test
    fun anEditionWaitingForItsCheckIsNeverOffered() {
        val waiting = TranslationCatalog.all.filter { !it.approved }
        waiting.forEach { edition ->
            assertTrue(TranslationCatalog.offered().none { it.key == edition.key }, edition.key)
            assertTrue(TranslationCatalog.editionsIn(edition.language).none { it.key == edition.key }, edition.key)
        }
        // A language whose editions all wait is not a group of the picker.
        TranslationCatalog.textLanguages().forEach { language ->
            assertTrue(TranslationCatalog.editionsIn(language).isNotEmpty(), language.code)
        }
        // The editions of before are all approved.
        assertTrue((TranslationCatalog.all - generated.toSet()).all { it.approved })
    }
}
