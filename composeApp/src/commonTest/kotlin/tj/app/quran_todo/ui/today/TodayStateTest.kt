package tj.app.quran_todo.ui.today

import tj.app.quran_todo.ui.home.ContinueUi
import tj.app.quran_todo.ui.home.LessonCardState
import tj.app.quran_todo.ui.home.LessonCardUi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TodayStateTest {
    @Test
    fun horizonFollowsTheMinuteOfTheDay() {
        assertEquals(HorizonPhase.NIGHT, HorizonPhase.of(0))
        assertEquals(HorizonPhase.NIGHT, HorizonPhase.of(299))
        assertEquals(HorizonPhase.DAWN, HorizonPhase.of(300))
        assertEquals(HorizonPhase.DAWN, HorizonPhase.of(449))
        assertEquals(HorizonPhase.DAY, HorizonPhase.of(450))
        assertEquals(HorizonPhase.DAY, HorizonPhase.of(12 * 60))
        assertEquals(HorizonPhase.SUNSET, HorizonPhase.of(1020))
        assertEquals(HorizonPhase.SUNSET, HorizonPhase.of(1169))
        assertEquals(HorizonPhase.NIGHT, HorizonPhase.of(1170))
        assertEquals(HorizonPhase.NIGHT, HorizonPhase.of(1439))
        assertEquals(HorizonPhase.NIGHT, HorizonPhase.of(1440))
    }

    private val continueItem = ContinueUi(
        surah = 2, name = "Al-Baqarah", arabicName = "البقرة", translatedName = "", ayah = 255, ayahCount = 286,
        isFresh = false, canOpen = true, page = 42,
    )

    private fun card(state: LessonCardState, minutes: Int = 6) = LessonCardUi(state = state, minutes = minutes)

    @Test
    fun theQuranStripIsEmptyWhileTodayIsVisible() {
        assertTrue(QuranStrip.of(continueItem, card(LessonCardState.Start), setOf(Goal.MEMORIZE), todayVisible = true).isEmpty())
    }

    @Test
    fun theStripHasContinueAndForMemorizeTheLesson() {
        val rows = QuranStrip.of(continueItem, card(LessonCardState.Start), setOf(Goal.MEMORIZE, Goal.READ), todayVisible = false)
        assertEquals(listOf(QuranStripRow.Continue(continueItem), QuranStripRow.Lesson(minutes = 6, done = false)), rows)
        assertEquals(
            listOf(QuranStripRow.Continue(continueItem)),
            QuranStrip.of(continueItem, card(LessonCardState.Start), setOf(Goal.READ), todayVisible = false),
        )
    }

    @Test
    fun aDoneLessonOpensMemorizeAndStatesWithoutALessonHaveNoRow() {
        assertEquals(
            listOf(QuranStripRow.Lesson(minutes = 0, done = true)),
            QuranStrip.of(null, card(LessonCardState.Done, minutes = 0), setOf(Goal.MEMORIZE), todayVisible = false),
        )
        for (state in listOf(LessonCardState.NoPlan, LessonCardState.Paused, LessonCardState.PlanFinished)) {
            assertTrue(QuranStrip.of(null, card(state), setOf(Goal.MEMORIZE), todayVisible = false).isEmpty(), state.name)
        }
        for (state in listOf(LessonCardState.Continue, LessonCardState.Returning)) {
            assertEquals(1, QuranStrip.of(null, card(state), setOf(Goal.MEMORIZE), todayVisible = false).size, state.name)
        }
    }

    @Test
    fun aPlaceThatCannotBeOpenedGivesNoContinueRow() {
        assertTrue(QuranStrip.of(continueItem.copy(canOpen = false), null, setOf(Goal.READ), todayVisible = false).isEmpty())
        assertTrue(QuranStrip.of(null, null, setOf(Goal.MEMORIZE), todayVisible = false).isEmpty())
    }
}
