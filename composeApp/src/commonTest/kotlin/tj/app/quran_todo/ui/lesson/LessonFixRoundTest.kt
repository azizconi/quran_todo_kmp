package tj.app.quran_todo.ui.lesson

import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.hifz.model.AyahRange
import tj.app.quran_todo.hifz.model.ReviewGrade
import tj.app.quran_todo.ui.hifz.AyahMark
import tj.app.quran_todo.ui.hifz.HifzItem
import tj.app.quran_todo.ui.hifz.HifzSession
import tj.app.quran_todo.ui.hifz.RecallResult
import tj.app.quran_todo.ui.i18n.lessonCopy
import tj.app.quran_todo.ui.i18n.lessonListenCopy
import tj.app.quran_todo.ui.i18n.summaryExtrasCopy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Phase 6 fix round: the shared texts and rules both platforms draw as they are. */
class LessonFixRoundTest {
    private fun answered(total: Int, mistakes: Int): HifzSession {
        val items = (1..total).map { HifzItem(100 + it, it, if (it <= mistakes) AyahMark.HARD else AyahMark.REMEMBERED) }
        return HifzSession(78, items, index = total)
    }

    @Test
    fun hardStartsOnOnlyWhenHalfOfTheAyahsOrMoreHadAMistake() {
        assertFalse(PassageResults.hardByDefault(answered(6, 0)))
        assertFalse(PassageResults.hardByDefault(answered(6, 2)))
        assertTrue(PassageResults.hardByDefault(answered(6, 3)))
        assertTrue(PassageResults.hardByDefault(answered(4, 4)))
        assertFalse(PassageResults.hardByDefault(HifzSession(78, listOf(HifzItem(101, 1)))))
    }

    @Test
    fun theResultRowUsesTheWordsOfTheTwoAnswers() {
        val ru = lessonListenCopy(AppLanguage.RU)
        assertEquals("Все аяты помните", ru.resultLine(RecallResult(ReviewGrade.GOOD, emptySet()), 6))
        assertEquals("С ошибкой: 2 из 6", ru.resultLine(RecallResult(ReviewGrade.HARD, setOf(1, 4)), 6))
        assertEquals("Было трудно", ru.resultLine(RecallResult(ReviewGrade.HARD, emptySet()), 6))
        assertEquals("Повторим завтра", ru.returnLine(1))
        assertEquals("Повторим через 3 дн.", ru.returnLine(3))
        assertEquals("Подсказок: 2. Можно отметить «С ошибкой»", ru.hintsTaken(2))
        assertEquals("Аят 2 из 6", ru.ayahOf(2, 6))
    }

    @Test
    fun theResultTextsAreFilledInEveryLanguage() {
        for (language in AppLanguage.entries) {
            val c = lessonListenCopy(language)
            val texts = listOf(
                c.resultLine(RecallResult(ReviewGrade.FORGOT, setOf(1, 2, 3)), 5), c.resultLine(RecallResult(ReviewGrade.GOOD, emptySet()), 5),
                c.returnLine(1), c.returnLine(7), c.hintsTaken(3), c.ayahOf(1, 3), c.partRange("x", 2, 3),
            )
            texts.forEach { assertTrue(it.isNotBlank() && '{' !in it && '}' !in it, "$language: $it") }
        }
    }

    @Test
    fun theHeaderNamesTheTimeAndTheNextBlockWithoutStepNumbers() {
        val ru = lessonCopy(AppLanguage.RU)
        assertEquals("≈4 мин · потом Повторение", ru.barSubtitle(4, LessonBlock.Old))
        assertEquals("≈2 мин", ru.barSubtitle(2, null))
        val steps = listOf(LessonStep(LessonBlock.New, 0, 1), LessonStep(LessonBlock.Recent, 0, 2), LessonStep(LessonBlock.Old, 0, 3))
        assertEquals(LessonBlock.Recent, LessonDays.nextBlock(steps, LessonBlock.New))
        assertNull(LessonDays.nextBlock(steps, LessonBlock.Old))
    }

    @Test
    fun theCardRangeNamesThePartOnlyWhileAPartIsOn() {
        val ru = lessonCopy(AppLanguage.RU)
        val listen = lessonListenCopy(AppLanguage.RU)
        val range = AyahRange(114, 1, 6)
        val chunks = listOf(NewChunk(1, 3), NewChunk(4, 6))
        assertEquals("Аяты 4–6 · часть 2 из 2", LessonDays.rangeLine(ru, listen, range, chunks, 1, onWhole = false))
        assertEquals("Аяты 1–3 · часть 1 из 2", LessonDays.rangeLine(ru, listen, range, chunks, 0, onWhole = false))
        assertEquals("Аяты 1–6", LessonDays.rangeLine(ru, listen, range, chunks, 1, onWhole = true))
        assertEquals("Аяты 1–6", LessonDays.rangeLine(ru, listen, range, listOf(NewChunk(1, 3)), 0, onWhole = false))
        assertEquals("Аяты 1–6", LessonDays.rangeLine(ru, listen, range, emptyList(), 0, onWhole = false))
    }

    @Test
    fun theMinutesLabelHasTheRightPluralInRussian() {
        val ru = summaryExtrasCopy(AppLanguage.RU)
        assertEquals("минута", ru.minutesLabel(1))
        assertEquals("минуты", ru.minutesLabel(2))
        assertEquals("минут", ru.minutesLabel(5))
        assertEquals("минут", ru.minutesLabel(11))
        assertEquals("минута", ru.minutesLabel(21))
        assertEquals("minute", summaryExtrasCopy(AppLanguage.EN).minutesLabel(1))
        assertEquals("minutes", summaryExtrasCopy(AppLanguage.EN).minutesLabel(7))
    }

    @Test
    fun theFocusedAyahIsAQuarterLargerAndNeverPastTheLargestReadingSize() {
        assertEquals(1.25f, RecallFocus.scaleFor(32))
        assertEquals(70f / 60f, RecallFocus.scaleFor(60))
        assertEquals(1f, RecallFocus.scaleFor(70))
    }
}
