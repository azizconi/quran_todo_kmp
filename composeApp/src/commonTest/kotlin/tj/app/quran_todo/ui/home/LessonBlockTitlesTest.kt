package tj.app.quran_todo.ui.home

import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.ui.i18n.lessonCardCopy
import tj.app.quran_todo.ui.lesson.LessonBlock
import tj.app.quran_todo.ui.lesson.LessonDayBlock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LessonBlockTitlesTest {
    private val ru = lessonCardCopy(AppLanguage.RU)
    private val en = lessonCardCopy(AppLanguage.EN)

    private fun range(name: String, start: Int, end: Int) = "$name $start–$end"

    private fun block(kind: LessonBlock, yesterday: Boolean = false, pages: List<Int> = emptyList(), cycle: Int = 0) = LessonDayBlock(
        block = kind, surah = 67, surahName = "Аль-Мульк", startAyah = 1, endAyah = 15, moreSurahs = 0, passages = 1, doneCount = 0,
        minutes = 4, yesterday = yesterday, pages = pages, cycleDays = cycle,
    )

    @Test
    fun recentIsNamedByItsRangeAndMinutesAndYesterdaysHasItsOwnName() {
        assertEquals("Недавнее · Аль-Мульк 1–15 · ≈4 мин", LessonBlockTitles.of(block(LessonBlock.Recent), "Недавнее", ru, ::range))
        assertEquals("Вчерашнее · Аль-Мульк 1–15 · ≈4 мин", LessonBlockTitles.of(block(LessonBlock.Recent, yesterday = true), "Недавнее", ru, ::range))
    }

    @Test
    fun oldIsNamedByItsPagesAndTheCycleLineSaysHowLongTheCircleIs() {
        val old = block(LessonBlock.Old, pages = listOf(562, 563), cycle = 7)
        assertEquals("Повторение · стр. 562–563 · ≈4 мин", LessonBlockTitles.of(old, "Повторение", ru, ::range))
        assertEquals("Весь выученный текст за 7 дней", LessonBlockTitles.cycleLine(old, ru))
        assertEquals("Review · p. 562–563 · ≈4 min", LessonBlockTitles.of(old, "Review", en, ::range))
        assertEquals("All you have learned in 1 day", LessonBlockTitles.cycleLine(block(LessonBlock.Old, cycle = 1), en))
        assertNull(LessonBlockTitles.cycleLine(block(LessonBlock.Recent, cycle = 7), ru))
        assertNull(LessonBlockTitles.cycleLine(block(LessonBlock.Old), ru))
    }

    @Test
    fun pagesThatDoNotFollowEachOtherAreListed() {
        assertEquals("стр. 562–563, 600", ru.pages(listOf(600, 563, 562)))
        assertEquals("стр. 7", ru.pages(listOf(7, 7)))
        assertEquals("p. 1–3, 5, 8–9", en.pages(listOf(1, 2, 3, 5, 8, 9)))
    }

    @Test
    fun theOldBlockWithoutPagesIsNamedBySurah() {
        assertEquals("Повторение · Аль-Мульк · ≈4 мин", LessonBlockTitles.of(block(LessonBlock.Old), "Повторение", ru, ::range))
    }
}
