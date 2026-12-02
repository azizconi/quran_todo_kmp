package tj.app.quran_todo.ui.home

import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.ui.i18n.homeCopy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LessonStripTest {
    private val copy = homeCopy(AppLanguage.EN)

    private fun line(kind: LessonLineKind, done: Boolean = false) = LessonLineUi(
        kind = kind, surah = 2, surahName = "Al-Baqarah", startAyah = 1, endAyah = 5,
        count = 1, doneCount = if (done) 1 else 0,
    )

    private val threeLines = listOf(line(LessonLineKind.New), line(LessonLineKind.Recent), line(LessonLineKind.Old))

    @Test
    fun startShowsTheStepsAndTheMinutes() {
        val strip = assertNotNull(LessonStrip.of(LessonCardUi(LessonCardState.Start, lines = threeLines, minutes = 15), copy))
        assertEquals("Today’s lesson · 3 steps · ≈15 min", strip.text)
        assertFalse(strip.done)
    }

    @Test
    fun russianStepsAgree() {
        val ru = homeCopy(AppLanguage.RU)
        val strip = assertNotNull(LessonStrip.of(LessonCardUi(LessonCardState.Start, lines = threeLines, minutes = 15), ru))
        assertEquals("Урок дня · 3 шага · ≈15 мин", strip.text)
    }

    @Test
    fun continueNamesTheNextBlock() {
        val lines = listOf(line(LessonLineKind.New, done = true), line(LessonLineKind.Recent), line(LessonLineKind.Old))
        val strip = assertNotNull(LessonStrip.of(LessonCardUi(LessonCardState.Continue, lines = lines, minutes = 9), copy))
        assertEquals("Today’s lesson · Continue: Recent", strip.text)
    }

    @Test
    fun doneSaysAllDoneForToday() {
        val strip = assertNotNull(LessonStrip.of(LessonCardUi(LessonCardState.Done), copy))
        assertEquals(copy.lessonStripAllDone, strip.text)
        assertTrue(strip.done)
    }

    @Test
    fun noLessonNoStrip() {
        assertNull(LessonStrip.of(null, copy))
        assertNull(LessonStrip.of(LessonCardUi(LessonCardState.NoPlan), copy))
        assertNull(LessonStrip.of(LessonCardUi(LessonCardState.Paused), copy))
        assertNull(LessonStrip.of(LessonCardUi(LessonCardState.PlanFinished), copy))
    }
}
