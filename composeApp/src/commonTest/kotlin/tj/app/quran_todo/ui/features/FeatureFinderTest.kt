package tj.app.quran_todo.ui.features

import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.ui.i18n.featuresCopy
import tj.app.quran_todo.ui.i18n.searchMatches
import tj.app.quran_todo.ui.i18n.settingsFormCopy
import tj.app.quran_todo.ui.settings.TextPresetId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FeatureFinderTest {
    @Test
    fun everyFeatureHasAWhereLineAndSynonymsInEveryLanguage() {
        AppLanguage.entries.forEach { language ->
            val finder = settingsFormCopy(language).finder
            assertEquals(emptyList(), finder.missing(), language.name)
            FeatureId.entries.forEach { id ->
                assertTrue(finder.whereToFind(id).isNotBlank(), "$language $id where")
                assertTrue(finder.synonymsOf(id).isNotBlank(), "$language $id synonyms")
            }
        }
    }

    @Test
    fun noStarGlyphsInTheCatalogWords() {
        val stars = listOf('★', '☆', '✶', '✷', '✸', '✹', '۞', '⭐', '✪', '✦', '✧', '⚝', '✡')
        AppLanguage.entries.forEach { language ->
            val form = settingsFormCopy(language)
            val text = buildString {
                FeatureId.entries.forEach { append(form.finder.whereToFind(it)).append(form.finder.synonymsOf(it)) }
                append(form.finder.textOneLine).append(form.finder.textWhere).append(form.searchPrompt)
            }
            stars.forEach { assertFalse(it in text, "$language has a star glyph") }
        }
    }

    @Test
    fun theRussianSearchFindsByWordsOfTheirOwn() {
        val ru = featuresCopy(AppLanguage.RU)
        val finder = settingsFormCopy(AppLanguage.RU).finder
        fun hits(query: String) = FeatureId.entries.filter {
            searchMatches(query, ru.title(it) + " " + ru.oneLine(it) + " " + finder.synonymsOf(it))
        }
        assertTrue(FeatureId.KHATM in hits("хатм"))
        assertTrue(FeatureId.KHATM in hits("ХАТМ"))
        assertTrue(FeatureId.REMINDERS in hits("уведомление"))
        assertTrue(FeatureId.TAFSIR in hits("толкование"))
        assertEquals(FeatureId.entries.size, hits("").size)
        assertTrue(hits("такого слова нет нигде").isEmpty())
    }

    @Test
    fun theTextAndFontRowIsFoundByFontAndSize() {
        AppLanguage.entries.forEach { language ->
            val form = settingsFormCopy(language)
            val haystack = form.textAndFont + " " + form.finder.textOneLine + " " + form.finder.textSynonyms()
            val word = when (language) {
                AppLanguage.RU -> "шрифт"
                AppLanguage.EN -> "font"
                AppLanguage.TG -> "хат"
                AppLanguage.UZ -> "shrift"
                AppLanguage.TR -> "yazı"
            }
            assertTrue(searchMatches(word, haystack), language.name)
            assertTrue(searchMatches(if (language == AppLanguage.RU) "размер текста" else "size", haystack) || language != AppLanguage.RU && language != AppLanguage.EN, language.name)
        }
    }

    @Test
    fun theSummaryAndStepLabelsReadWell() {
        val ru = settingsFormCopy(AppLanguage.RU)
        assertEquals("Арабский 32 · Перевод 18 · Текст: как в системе", ru.summary(32, 18, 0))
        assertEquals("Арабский 40 · Перевод 22 · Текст: крупнее 2", ru.summary(40, 22, 2))
        assertEquals("Крупнее 5", ru.stepLabel(5))
        assertEquals("Обычный", ru.presetName(TextPresetId.NORMAL))
        assertEquals("Очень крупный", ru.presetName(TextPresetId.EXTRA_LARGE))
        AppLanguage.entries.forEach { language ->
            TextPresetId.entries.forEach { assertTrue(settingsFormCopy(language).presetName(it).isNotBlank()) }
        }
    }
}
