package tj.app.quran_todo.ui.home

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import tj.app.quran_todo.common.analytics.AnalyticsValues

class HomeTelemetryTest {
    @Test
    fun everyFaceOfTheLessonCardHasItsName() {
        val names = LessonCardState.entries.associateWith { HomeTelemetry.cardStateName(it) }
        assertEquals("start", names.getValue(LessonCardState.Start))
        assertEquals("continue", names.getValue(LessonCardState.Continue))
        assertEquals("done", names.getValue(LessonCardState.Done))
        assertEquals("returning", names.getValue(LessonCardState.Returning))
        assertEquals("no_plan", names.getValue(LessonCardState.NoPlan))
        assertEquals("paused", names.getValue(LessonCardState.Paused))
        assertEquals("plan_finished", names.getValue(LessonCardState.PlanFinished))
        // One name per face, all of them in the closed list of the catalog.
        assertEquals(LessonCardState.entries.size, names.values.toSet().size)
        assertTrue(names.values.all { it in AnalyticsValues.all })
    }

    @Test
    fun onlyTheFacesWithoutALessonCountAPlanTapAsACardTap() {
        // The faces with a lesson open the plan by a long press: that is not a tap on the card.
        for (state in listOf(LessonCardState.Start, LessonCardState.Continue, LessonCardState.Done, LessonCardState.Returning)) {
            assertFalse(HomeTelemetry.opensPlanAsCardTap(state), "$state")
        }
        for (state in listOf(LessonCardState.NoPlan, LessonCardState.Paused, LessonCardState.PlanFinished)) {
            assertTrue(HomeTelemetry.opensPlanAsCardTap(state), "$state")
        }
    }
}
