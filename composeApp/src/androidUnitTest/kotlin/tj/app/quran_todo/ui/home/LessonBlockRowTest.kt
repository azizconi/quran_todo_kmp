package tj.app.quran_todo.ui.home

import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.ui.home.components.blockDetail
import tj.app.quran_todo.ui.i18n.lessonCardCopy
import tj.app.quran_todo.ui.lesson.LessonBlock
import tj.app.quran_todo.ui.lesson.LessonDayBlock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The line of a block of the day on the Lesson tab (UX26-K): "Al-Mulk 1–5 · ≈6 min", never a rule or a scheduler count. */
class LessonBlockRowTest {
    private fun block(
        kind: LessonBlock,
        surah: String = "Аль-Мульк",
        start: Int = 1,
        end: Int = 5,
        more: Int = 0,
        minutes: Int = 6,
    ) = LessonDayBlock(
        block = kind,
        surah = 67,
        surahName = surah,
        startAyah = start,
        endAyah = end,
        moreSurahs = more,
        passages = 1,
        doneCount = 0,
        minutes = minutes,
    )

    private val copy = lessonCardCopy(AppLanguage.RU)

    @Test
    fun newBlockSaysTheRangeAndTheMinutes() {
        assertEquals("Аль-Мульк 1–5 · ≈6 мин", blockDetail(block(LessonBlock.New), copy.minutes(6)))
    }

    @Test
    fun oldBlockSaysOnlyTheNameOfTheSurah() {
        val line = blockDetail(block(LessonBlock.Old, surah = "Ан-Наба", start = 1, end = 40, minutes = 5), copy.minutes(5))
        assertEquals("Ан-Наба · ≈5 мин", line)
    }

    @Test
    fun moreSurahsAreCountedNotListed() {
        val line = blockDetail(block(LessonBlock.Recent, start = 1, end = 15, more = 2, minutes = 4), copy.minutes(4))
        assertEquals("Аль-Мульк 1–15 +2 · ≈4 мин", line)
    }

    @Test
    fun aSingleAyahHasNoRange() {
        assertEquals("Аль-Мульк 3 · ≈1 мин", blockDetail(block(LessonBlock.New, start = 3, end = 3, minutes = 1), copy.minutes(1)))
    }

    @Test
    fun theHeaderCountsStepsAndMinutes() {
        assertEquals("3 шага · ≈15 мин", copy.header(3, 15))
        assertTrue(copy.startLesson.isNotBlank())
        assertFalse(copy.continueBlock("Недавнее").contains("{"))
    }
}
