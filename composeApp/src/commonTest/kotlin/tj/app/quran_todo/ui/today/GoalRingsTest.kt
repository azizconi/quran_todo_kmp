package tj.app.quran_todo.ui.today

import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.hifz.model.PlanPause
import tj.app.quran_todo.ui.i18n.todayCopy
import tj.app.quran_todo.hifz.schedule.LessonPlan
import tj.app.quran_todo.hifz.schedule.LessonTomorrow
import tj.app.quran_todo.hifz.schedule.ReturnInfo
import tj.app.quran_todo.khatm.KhatmPlan
import tj.app.quran_todo.khatm.KhatmProgress
import tj.app.quran_todo.khatm.KhatmState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GoalRingsTest {
    private val today = 20_000

    private fun lesson(
        hasPlan: Boolean = true,
        planFinished: Boolean = false,
        isEmpty: Boolean = false,
        isComplete: Boolean = false,
        total: Int = 10,
        remaining: Int = 10,
        paused: PlanPause? = null,
    ) = LessonPlan(
        today = today,
        hasPlan = hasPlan,
        planFinished = planFinished,
        newBlock = null,
        recent = emptyList(),
        old = emptyList(),
        totalMinutes = total,
        remainingMinutes = remaining,
        catchingUp = false,
        deferredCount = 0,
        isComplete = isComplete,
        isEmpty = isEmpty,
        tomorrow = LessonTomorrow(newPassage = null, dueCount = 0),
        paused = paused,
    )

    private fun strip(
        goals: Set<Goal>,
        activity: DayActivityState = DayActivityState(today),
        lesson: LessonPlan? = null,
        khatm: KhatmState? = null,
        returnInfo: ReturnInfo? = null,
    ) = GoalRings.of(GoalsState(enabled = goals), activity, lesson, khatm, today, returnInfo)

    private fun ring(strip: GoalStripUi, goal: Goal) = strip.rings.single { it.goal == goal }

    private fun pages(count: Int) = DayActivityState(today, pages = (1..count).toSet())

    // -- reading ---------------------------------------------------------------------------------------------------------

    @Test
    fun readingCountsDistinctPagesAgainstTheMeasure() {
        val none = ring(strip(setOf(Goal.READ)), Goal.READ)
        assertEquals(RingState.ACTIVE, none.state)
        assertEquals(0f, none.fraction)
        assertEquals(2, none.target)

        val half = ring(strip(setOf(Goal.READ), pages(1)), Goal.READ)
        assertEquals(RingState.ACTIVE, half.state)
        assertEquals(0.5f, half.fraction)
        assertEquals(1, half.current)

        val done = ring(strip(setOf(Goal.READ), pages(2)), Goal.READ)
        assertEquals(RingState.DONE, done.state)
        assertEquals(1f, done.fraction)
    }

    @Test
    fun theKhatmReadTodayCompletesReading() {
        val khatm = KhatmState(KhatmPlan(startEpochDay = today - 1, targetEpochDay = today + 10), KhatmProgress(lastPage = 3, readDays = setOf(today)))
        val ring = ring(strip(setOf(Goal.READ), khatm = khatm), Goal.READ)
        assertEquals(RingState.DONE, ring.state)
        assertEquals(1f, ring.fraction)
        assertEquals(0, ring.current)
    }

    @Test
    fun aKhatmNotReadTodayDoesNotComplete() {
        val khatm = KhatmState(KhatmPlan(startEpochDay = today - 1, targetEpochDay = today + 10), KhatmProgress(lastPage = 3, readDays = setOf(today - 1)))
        assertEquals(RingState.ACTIVE, ring(strip(setOf(Goal.READ), khatm = khatm), Goal.READ).state)
    }

    @Test
    fun yesterdaysActivityDoesNotCount() {
        val old = DayActivityState(today - 1, pages = (1..5).toSet())
        assertEquals(RingState.ACTIVE, ring(strip(setOf(Goal.READ), old), Goal.READ).state)
    }

    // -- meaning ---------------------------------------------------------------------------------------------------------

    @Test
    fun meaningCountsDistinctAyahs() {
        val three = DayActivityState(today, ayahs = setOf(1, 2, 3))
        val ring = ring(strip(setOf(Goal.MEANING), three), Goal.MEANING)
        assertEquals(RingState.ACTIVE, ring.state)
        assertEquals(3, ring.current)
        assertEquals(5, ring.target)
        assertEquals(0.6f, ring.fraction)
        val five = DayActivityState(today, ayahs = (0..4).toSet())
        assertEquals(RingState.DONE, ring(strip(setOf(Goal.MEANING), five), Goal.MEANING).state)
    }

    // -- memorize: every state of the lesson card -----------------------------------------------------------------------------

    @Test
    fun startAndContinueShowTheShareOfTheLessonDone() {
        val start = ring(strip(setOf(Goal.MEMORIZE), lesson = lesson(total = 10, remaining = 10)), Goal.MEMORIZE)
        assertEquals(RingState.ACTIVE, start.state)
        assertEquals(0f, start.fraction)
        // The ring counts toward the goal (6 minutes), not the estimate of the lesson (10).
        assertEquals(0, start.current)
        assertEquals(6, start.target)
        assertEquals(6, start.minutesLeft)

        val partway = ring(strip(setOf(Goal.MEMORIZE), lesson = lesson(total = 10, remaining = 4)), Goal.MEMORIZE)
        assertEquals(RingState.ACTIVE, partway.state)
        assertEquals(0.6f, partway.fraction)
        assertEquals(4, partway.current)
        assertEquals(6, partway.target)
        assertEquals(2, partway.minutesLeft)
    }

    @Test
    fun theLessonRingFollowsTheGoalMinutesTheStepperSets() {
        val goals = GoalsState(enabled = setOf(Goal.MEMORIZE))
        val lesson = lesson(total = 7, remaining = 7)
        val six = GoalRings.of(goals, DayActivityState(today), lesson, null, today, null, memorizeMinutes = 6).rings.single()
        val eight = GoalRings.of(goals, DayActivityState(today), lesson, null, today, null, memorizeMinutes = 8).rings.single()
        assertEquals(6, six.target)
        assertEquals(8, eight.target)
        assertEquals("0 из 6 мин", todayCopy(AppLanguage.RU).ringValue(six))
    }

    @Test
    fun aRingNeverLooksFinishedBeforeTheLessonIs() {
        val almost = ring(strip(setOf(Goal.MEMORIZE), lesson = lesson(total = 100, remaining = 1)), Goal.MEMORIZE)
        assertEquals(RingState.ACTIVE, almost.state)
        assertEquals(5, almost.current)
        assertEquals(1, almost.minutesLeft)
    }

    @Test
    fun returningIsAnOrdinaryActiveRingAndAsksWelcomeBack() {
        val info = ReturnInfo(missedDays = 3, lastStudyDay = today - 4, startedToday = false, bestStreak = 5)
        val strip = strip(setOf(Goal.MEMORIZE), lesson = lesson(), returnInfo = info)
        assertEquals(RingState.ACTIVE, ring(strip, Goal.MEMORIZE).state)
        assertTrue(strip.welcomeBack)
        assertFalse(strip.allDone)
    }

    @Test
    fun welcomeBackNeedsMissedDaysAndAnUntouchedDay() {
        val info = ReturnInfo(missedDays = 3, lastStudyDay = today - 4, startedToday = false, bestStreak = 5)
        assertTrue(strip(setOf(Goal.READ), returnInfo = info).welcomeBack)
        assertFalse(strip(setOf(Goal.READ), pages(1), returnInfo = info).welcomeBack)
        assertFalse(strip(setOf(Goal.READ), returnInfo = info.copy(missedDays = 1)).welcomeBack)
        assertFalse(strip(setOf(Goal.READ), returnInfo = info.copy(startedToday = true)).welcomeBack)
        assertFalse(strip(setOf(Goal.READ), returnInfo = null).welcomeBack)
    }

    @Test
    fun aCompleteLessonIsDone() {
        val ring = ring(strip(setOf(Goal.MEMORIZE), lesson = lesson(isComplete = true, remaining = 0)), Goal.MEMORIZE)
        assertEquals(RingState.DONE, ring.state)
        assertEquals(1f, ring.fraction)
        assertTrue(ring.satisfied)
    }

    @Test
    fun aPausedPlanIsSatisfied() {
        val paused = lesson(isEmpty = true, total = 0, remaining = 0, paused = PlanPause(today - 1, today + 2))
        val strip = strip(setOf(Goal.MEMORIZE), lesson = paused)
        assertEquals(RingState.PAUSED, ring(strip, Goal.MEMORIZE).state)
        assertTrue(strip.allDone)
    }

    @Test
    fun noPlanInvitesToMakeOneAndIsNotSatisfied() {
        val none = lesson(hasPlan = false, isEmpty = true, total = 0, remaining = 0)
        val strip = strip(setOf(Goal.MEMORIZE), lesson = none)
        assertEquals(RingState.NO_PLAN, ring(strip, Goal.MEMORIZE).state)
        assertFalse(ring(strip, Goal.MEMORIZE).satisfied)
        assertFalse(strip.allDone)
    }

    @Test
    fun aFinishedPlanWithNothingToRepeatIsSatisfied() {
        val finished = lesson(planFinished = true, isEmpty = true, total = 0, remaining = 0)
        val ring = ring(strip(setOf(Goal.MEMORIZE), lesson = finished), Goal.MEMORIZE)
        assertEquals(RingState.PLAN_FINISHED, ring.state)
        assertTrue(ring.satisfied)
    }

    @Test
    fun aPlanWithNothingToDoTodayIsDone() {
        val quiet = lesson(isEmpty = true, total = 0, remaining = 0)
        assertEquals(RingState.DONE, ring(strip(setOf(Goal.MEMORIZE), lesson = quiet), Goal.MEMORIZE).state)
    }

    @Test
    fun aLessonThatIsNotLoadedYetIsAnEmptyActiveRing() {
        val ring = ring(strip(setOf(Goal.MEMORIZE), lesson = null), Goal.MEMORIZE)
        assertEquals(RingState.ACTIVE, ring.state)
        assertEquals(0f, ring.fraction)
    }

    // -- the strip -------------------------------------------------------------------------------------------------------

    @Test
    fun ringsFollowTheEnabledGoalsInTheOrderReadingMeaningLesson() {
        val all = strip(setOf(Goal.READ, Goal.MEANING, Goal.MEMORIZE), lesson = lesson())
        assertEquals(listOf(Goal.READ, Goal.MEANING, Goal.MEMORIZE), all.rings.map { it.goal })
        assertTrue(strip(emptySet()).rings.isEmpty())
        assertFalse(strip(emptySet()).allDone)
    }

    @Test
    fun allDoneNeedsEveryEnabledRingSatisfied() {
        val goals = setOf(Goal.READ, Goal.MEANING, Goal.MEMORIZE)
        val done = DayActivityState(today, pages = setOf(1, 2), ayahs = (0..4).toSet())
        assertTrue(strip(goals, done, lesson(isComplete = true, remaining = 0)).allDone)
        assertFalse(strip(goals, done, lesson(remaining = 5)).allDone)
        assertFalse(strip(goals, DayActivityState(today, pages = setOf(1, 2)), lesson(isComplete = true, remaining = 0)).allDone)
    }

    @Test
    fun aDisabledGoalDoesNotKeepTheStripFromAllDone() {
        val done = DayActivityState(today, pages = setOf(1, 2))
        assertTrue(strip(setOf(Goal.READ), done).allDone)
    }
}
