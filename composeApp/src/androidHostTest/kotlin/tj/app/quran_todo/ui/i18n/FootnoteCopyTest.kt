package tj.app.quran_todo.ui.i18n

import tj.app.quran_todo.common.i18n.AppLanguage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FootnoteCopyTest {
    private fun FootnoteCopy.strings(): Map<String, String> =
        FootnoteCopy::class.java.declaredFields
            .filter { it.type == String::class.java }
            .onEach { it.isAccessible = true }
            .associate { it.name to (it.get(this) as String) }

    @Test
    fun everyStringIsFilledInAllFiveLanguages() {
        AppLanguage.entries.forEach { language ->
            val strings = footnoteCopy(language).strings()
            assertEquals(6, strings.size, "copy of $language: ${strings.keys}")
            strings.forEach { (name, value) -> assertTrue(value.isNotBlank(), "$language.$name is blank") }
        }
    }

    @Test
    fun theLanguagesDifferFromEnglish() {
        val english = footnoteCopy(AppLanguage.EN).strings()
        listOf(AppLanguage.RU, AppLanguage.TG, AppLanguage.UZ, AppLanguage.TR).forEach { language ->
            val other = footnoteCopy(language).strings()
            assertTrue(english.none { (name, value) -> other[name] == value }, "$language shares a string with English")
        }
    }

    @Test
    fun theNumberIsFilledAndNoPlaceholderRemains() {
        AppLanguage.entries.forEach { language ->
            val copy = footnoteCopy(language)
            listOf(copy.mark(2011), copy.sheetTitle(2011)).forEach { text ->
                assertTrue("2011" in text, "$language: $text")
                assertFalse('{' in text || '}' in text, "$language leaves a placeholder: $text")
            }
        }
        assertEquals("Сноска 2", footnoteCopy(AppLanguage.RU).mark(2))
    }
}
