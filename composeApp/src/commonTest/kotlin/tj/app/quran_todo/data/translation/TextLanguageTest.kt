package tj.app.quran_todo.data.translation

import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.code
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TextLanguageTest {
    @Test
    fun everyInterfaceLanguageIsATextLanguageWithTheSameCode() {
        AppLanguage.entries.forEach { language ->
            val text = TextLanguage.of(language)
            assertEquals(language.code, text.code)
            assertEquals(language, text.appLanguage)
            assertEquals(text, TextLanguage.byCode(language.code))
            assertEquals(WritingDirection.LTR, text.direction)
        }
        assertEquals(TextLanguage.all.size, TextLanguage.all.map { it.code }.toSet().size, "codes are unique")
        assertEquals(AppLanguage.entries.toSet(), TextLanguage.all.take(AppLanguage.entries.size).mapNotNull { it.appLanguage }.toSet())
        assertNull(TextLanguage.byCode("xx"))
    }

    @Test
    fun everyEditionIsInAKnownTextLanguage() {
        TranslationCatalog.all.forEach { edition ->
            assertEquals(edition.language, TextLanguage.byCode(edition.language.code), edition.key)
            assertEquals(edition.language.appLanguage, edition.appLanguage, edition.key)
        }
    }

    @Test
    fun theTextLanguagesOfThePickerAreTheOnesWithEditions() {
        val languages = TranslationCatalog.textLanguages()
        assertTrue(languages.isNotEmpty())
        languages.forEach { assertTrue(TranslationCatalog.editionsIn(it).isNotEmpty(), it.code) }
        // Every edition on offer is in one of the groups, and in exactly one.
        assertEquals(TranslationCatalog.offered().size, languages.sumOf { TranslationCatalog.editionsIn(it).size })
        AppLanguage.entries.forEach { language ->
            assertEquals(TranslationCatalog.editionsOf(language).map { it.key }, TranslationCatalog.editionsIn(TextLanguage.of(language)).map { it.key })
        }
    }

    @Test
    fun theDirectionOfATextIsItsFirstLetter() {
        assertEquals(WritingDirection.RTL, TextDirectionOf.of("اللہ کے نام سے"))
        assertEquals(WritingDirection.RTL, TextDirectionOf.of("(1) بِسْمِ اللَّهِ"), "brackets and digits first")
        assertEquals(WritingDirection.RTL, TextDirectionOf.of("ئۇيغۇرچە"))
        assertEquals(WritingDirection.LTR, TextDirectionOf.of("In the name of Allah (اللہ)"))
        assertEquals(WritingDirection.LTR, TextDirectionOf.of("Во имя Аллаха"))
        assertEquals(WritingDirection.LTR, TextDirectionOf.of("अल्लाह के नाम से"))
        assertEquals(WritingDirection.LTR, TextDirectionOf.of(""))
    }
}
