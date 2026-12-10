package tj.app.quran_todo.ui.i18n

import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.similar.SimilarMarksMode
import tj.app.quran_todo.common.similar.StudyKind
import tj.app.quran_todo.common.similar.StudyScopeKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SimilarCopyTest {
    private fun SimilarCopy.strings(): Map<String, String> =
        SimilarCopy::class.java.declaredFields
            .filter { it.type == String::class.java }
            .onEach { it.isAccessible = true }
            .associate { it.name to (it.get(this) as String) }

    @Test
    fun everyStringIsFilledInAllFiveLanguages() {
        AppLanguage.entries.forEach { language ->
            val strings = similarCopy(language).strings()
            assertTrue(strings.size >= 20, "copy of $language looks incomplete")
            strings.forEach { (name, value) -> assertTrue(value.isNotBlank(), "$language.$name is blank") }
        }
    }

    @Test
    fun theLanguagesDifferFromEnglish() {
        val english = similarCopy(AppLanguage.EN).strings()
        listOf(AppLanguage.RU, AppLanguage.TG, AppLanguage.UZ, AppLanguage.TR).forEach { language ->
            val other = similarCopy(language).strings()
            val same = english.filter { (name, value) -> other[name] == value }
            assertTrue(same.size < 3, "$language shares too much with English: ${same.keys}")
        }
    }

    @Test
    fun placeholdersAreFilledAndNoneIsLeft() {
        AppLanguage.entries.forEach { language ->
            val copy = similarCopy(language)
            val texts = listOf(
                copy.sheetRow(3),
                copy.repeatsInSurah(31, "Ar-Rahman"),
                copy.repeats(3),
                copy.lessonHint("Al-A'raf 19"),
                copy.place(2),
                copy.entry(4),
                copy.colorChip("2:144, 2:150"),
                copy.a11yGroup(3),
                copy.a11yAyah(149, 2),
            )
            texts.forEach { assertFalse('{' in it || '}' in it, "$language leaves a placeholder: $it") }
            assertTrue("3" in copy.sheetRow(3), "$language sheet row")
            assertTrue("Ar-Rahman" in copy.repeatsInSurah(31, "Ar-Rahman") && "31" in copy.repeatsInSurah(31, "Ar-Rahman"), "$language repeats")
            assertTrue("Al-A'raf 19" in copy.lessonHint("Al-A'raf 19"), "$language lesson hint")
            assertTrue("2" in copy.place(2), "$language place")
            assertTrue("4" in copy.entry(4), "$language entry")
            assertTrue("2:144, 2:150" in copy.colorChip("2:144, 2:150"), "$language chip")
            assertTrue("149" in copy.a11yAyah(149, 2) && "2" in copy.a11yAyah(149, 2), "$language ayah a11y")
            assertTrue("3" in copy.a11yGroup(3), "$language group a11y")
            SimilarMarksMode.entries.forEach { assertTrue(copy.modeLabel(it).isNotBlank() && copy.modeHint(it).isNotBlank()) }
            assertTrue(copy.colorLegend(true) != copy.colorLegend(false), "$language legend")
        }
    }

    @Test
    fun russianCountsInTheRightForms() {
        val ru = similarCopy(AppLanguage.RU)
        assertEquals("Повторяется 31 раз в суре Ар-Рахман", ru.repeatsInSurah(31, "Ар-Рахман"))
        assertEquals("Повторяется 3 раза", ru.repeats(3))
        assertEquals("Повторяется 10 раз", ru.repeats(10))
        assertEquals("Сравнить похожие · 1 пара", ru.entry(1))
        assertEquals("Сравнить похожие · 3 пары", ru.entry(3))
        assertEquals("Сравнить похожие · 11 пар", ru.entry(11))
        assertEquals("Похож на Аль-Аъраф 19 — сравнить", ru.lessonHint("Аль-Аъраф 19"))
    }

    @Test
    fun noStarAnywhereInTheCopy() {
        AppLanguage.entries.forEach { language ->
            similarCopy(language).strings().forEach { (name, value) ->
                assertFalse(value.any { it == '۞' || it == '★' || it == '☆' || it == '✦' || it == '*' }, "$language.$name has a star")
            }
        }
    }

    @Test
    fun theStudyTextsFillTheirNumbersAndRussianInflects() {
        AppLanguage.entries.forEach { language ->
            val copy = similarCopy(language)
            val texts = listOf(
                copy.studyEntrySubtitle(17), copy.studyTabInside(StudyScopeKind.Juz, 17), copy.studyTabInside(StudyScopeKind.Surah, 17), copy.studyTabWithQuran(66),
                copy.studyPlaces(5), copy.studyMore(3), copy.studyTimesInQuran(12), copy.studyInScope(StudyScopeKind.Juz, 2), copy.studyInScope(StudyScopeKind.Surah, 2),
                copy.studyMoreOutside(StudyScopeKind.Juz, 4), copy.studyMoreOutside(StudyScopeKind.Surah, 4), copy.studySummary(17, 38),
                copy.studyOutside(StudyScopeKind.Juz), copy.studyOutside(StudyScopeKind.Surah), copy.studyRulesSubtitle(StudyScopeKind.Juz), copy.studyRulesSubtitle(StudyScopeKind.Surah),
            ) + StudyKind.entries.map { copy.studyKind(it) }
            texts.forEach { assertFalse('{' in it || '}' in it || it.isBlank(), "$language leaves a placeholder: $it") }
            assertTrue("17" in copy.studyTabInside(StudyScopeKind.Juz, 17) && "66" in copy.studyTabWithQuran(66) && "12" in copy.studyTimesInQuran(12), "$language numbers")
            assertTrue(copy.studyKind(StudyKind.Words) != copy.studyKind(StudyKind.Continuation), "$language kinds")
        }
        val ru = similarCopy(AppLanguage.RU)
        assertEquals("1 группа, которую легко спутать", ru.studyEntrySubtitle(1))
        assertEquals("3 группы, которые легко спутать", ru.studyEntrySubtitle(3))
        assertEquals("17 групп, которые легко спутать", ru.studyEntrySubtitle(17))
        assertEquals("Ещё 1 место", ru.studyMore(1))
        assertEquals("Ещё 2 места", ru.studyMore(2))
        assertEquals("Ещё 7 мест", ru.studyMore(7))
        assertEquals("17 групп · 38 аятов", ru.studySummary(17, 38))
        assertEquals("ещё 2 места вне суры", ru.studyMoreOutside(StudyScopeKind.Surah, 2))
        assertEquals("В джузе · 17", ru.studyTabInside(StudyScopeKind.Juz, 17))
        assertEquals("×12 в Коране", ru.studyTimesInQuran(12))
    }
}
