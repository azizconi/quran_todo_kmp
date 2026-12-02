package tj.app.quran_todo.ui.today

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The scales of the steppers of the measure (phase 4, decision 5). */
class GoalMeasureStepsTest {
    @Test
    fun theScalesAreTheOnesOfTheDecision() {
        assertEquals(listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 12, 15, 20), GoalMeasure.steps(Goal.READ))
        assertEquals(listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 15, 20, 25, 30, 40, 50), GoalMeasure.steps(Goal.MEANING))
        assertEquals(listOf(3, 4, 5, 6, 7, 8, 9, 10, 12, 15, 20, 25, 30), GoalMeasure.steps(Goal.MEMORIZE))
    }

    @Test
    fun theScalesFillTheLimitsAndContainTheDefaults() {
        for (goal in Goal.entries) {
            val steps = GoalMeasure.steps(goal)
            assertEquals(steps.sorted(), steps)
            assertEquals(steps.toSet().size, steps.size)
            assertTrue(GoalMeasure.default(goal) in steps)
        }
        assertEquals(GoalMeasure.PAGES_MIN to GoalMeasure.PAGES_MAX, GoalMeasure.steps(Goal.READ).let { it.first() to it.last() })
        assertEquals(GoalMeasure.AYAHS_MIN to GoalMeasure.AYAHS_MAX, GoalMeasure.steps(Goal.MEANING).let { it.first() to it.last() })
        assertEquals(GoalMeasure.MINUTES_MIN to GoalMeasure.MINUTES_MAX, GoalMeasure.steps(Goal.MEMORIZE).let { it.first() to it.last() })
        assertEquals(listOf(2, 5, 6), listOf(Goal.READ, Goal.MEANING, Goal.MEMORIZE).map { GoalMeasure.default(it) })
    }

    @Test
    fun stepUpAndDownWalkTheScale() {
        assertEquals(3, GoalMeasure.stepUp(Goal.READ, 2))
        assertEquals(12, GoalMeasure.stepUp(Goal.READ, 10))
        assertEquals(15, GoalMeasure.stepUp(Goal.READ, 12))
        assertEquals(10, GoalMeasure.stepDown(Goal.READ, 12))
        assertEquals(15, GoalMeasure.stepUp(Goal.MEANING, 10))
        assertEquals(40, GoalMeasure.stepUp(Goal.MEANING, 30))
        assertEquals(30, GoalMeasure.stepDown(Goal.MEANING, 40))
        assertEquals(7, GoalMeasure.stepUp(Goal.MEMORIZE, 6))
        assertEquals(12, GoalMeasure.stepUp(Goal.MEMORIZE, 10))
        assertEquals(10, GoalMeasure.stepDown(Goal.MEMORIZE, 12))
    }

    @Test
    fun theEndsOfTheScaleDoNotMove() {
        assertEquals(20, GoalMeasure.stepUp(Goal.READ, 20))
        assertEquals(1, GoalMeasure.stepDown(Goal.READ, 1))
        assertEquals(50, GoalMeasure.stepUp(Goal.MEANING, 50))
        assertEquals(1, GoalMeasure.stepDown(Goal.MEANING, 1))
        assertEquals(30, GoalMeasure.stepUp(Goal.MEMORIZE, 30))
        assertEquals(3, GoalMeasure.stepDown(Goal.MEMORIZE, 3))
        assertTrue(GoalMeasure.atTop(Goal.READ, 20) && !GoalMeasure.atTop(Goal.READ, 15))
        assertTrue(GoalMeasure.atBottom(Goal.MEMORIZE, 3) && !GoalMeasure.atBottom(Goal.MEMORIZE, 4))
    }

    @Test
    fun aValueThatIsNotAStepMovesToTheNearestStepInTheDirection() {
        // 13 pages (an old or edited value) goes to 15 up and to 12 down.
        assertEquals(15, GoalMeasure.stepUp(Goal.READ, 13))
        assertEquals(12, GoalMeasure.stepDown(Goal.READ, 13))
        assertEquals(40, GoalMeasure.stepUp(Goal.MEANING, 34))
        assertEquals(30, GoalMeasure.stepDown(Goal.MEANING, 34))
        assertEquals(20, GoalMeasure.stepUp(Goal.READ, 19))
        // Values outside the range never leave it.
        assertEquals(20, GoalMeasure.stepUp(Goal.READ, 99))
        assertEquals(20, GoalMeasure.stepDown(Goal.READ, 99))
        assertEquals(3, GoalMeasure.stepDown(Goal.MEMORIZE, 0))
        assertEquals(3, GoalMeasure.stepUp(Goal.MEMORIZE, 0))
    }
}
