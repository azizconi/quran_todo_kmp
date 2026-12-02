package tj.app.quran_todo.ui.today

import tj.app.quran_todo.hifz.schedule.PlanForecast
import tj.app.quran_todo.khatm.KhatmPlan
import tj.app.quran_todo.khatm.KhatmProgress
import tj.app.quran_todo.khatm.KhatmState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/** The path of each goal (phase 4, decision 11). */
class GoalPathsTest {
    private val today = 20_000

    private fun forecast(total: Int = 564, remaining: Int = 523, finish: Int? = today + 100, target: Int? = null) = PlanForecast(
        totalAyahs = total,
        remainingAyahs = remaining,
        dailyNewAyahs = 5,
        finished = remaining == 0,
        finishEpochDay = finish,
        targetEpochDay = target,
        requiredPerDay = null,
        behindAyahs = 0,
    )

    @Test
    fun readWithAKhatmCountsThePagesAndDaysLeft() {
        val khatm = KhatmState(KhatmPlan(startEpochDay = today - 10, targetEpochDay = today + 50), KhatmProgress(lastPage = 100))
        assertEquals(GoalPathUi.Khatm(pagesLeft = 504, daysLeft = 50), GoalPaths.read(2, khatm, today))
    }

    @Test
    fun aKhatmPastItsEndDateHasZeroDaysLeftNotANegativeNumber() {
        val khatm = KhatmState(KhatmPlan(startEpochDay = today - 100, targetEpochDay = today - 5), KhatmProgress(lastPage = 300))
        assertEquals(GoalPathUi.Khatm(pagesLeft = 304, daysLeft = 0), GoalPaths.read(2, khatm, today))
    }

    @Test
    fun readWithoutAKhatmIsTheWholeQuranAtThePace() {
        assertEquals(GoalPathUi.WholeQuran(daysAtPace = 302), GoalPaths.read(2, null, today))
        assertEquals(GoalPathUi.WholeQuran(daysAtPace = 604), GoalPaths.read(1, null, today))
        // 604 / 7 = 86.3: rounded up, a day more than a whole number of days is still a day.
        assertEquals(GoalPathUi.WholeQuran(daysAtPace = 87), GoalPaths.read(7, null, today))
        assertEquals(GoalPathUi.WholeQuran(daysAtPace = 31), GoalPaths.read(20, null, today))
    }

    @Test
    fun aFinishedKhatmFallsBackToTheWholeQuran() {
        val done = KhatmState(KhatmPlan(startEpochDay = today - 100, targetEpochDay = today - 1), KhatmProgress(lastPage = 604))
        assertIs<GoalPathUi.WholeQuran>(GoalPaths.read(2, done, today))
    }

    @Test
    fun meaningIsAPercentOfTheWholeQuranRoundedDown() {
        assertEquals(GoalPathUi.Meaning(seen = 0, total = 6236, percent = 0), GoalPaths.meaning(0))
        assertEquals(GoalPathUi.Meaning(seen = 62, total = 6236, percent = 0), GoalPaths.meaning(62))
        assertEquals(GoalPathUi.Meaning(seen = 63, total = 6236, percent = 1), GoalPaths.meaning(63))
        assertEquals(GoalPathUi.Meaning(seen = 3118, total = 6236, percent = 50), GoalPaths.meaning(3118))
        assertEquals(99, (GoalPaths.meaning(6235) as GoalPathUi.Meaning).percent, "100 % only when every ayah was met")
        assertEquals(100, (GoalPaths.meaning(6236) as GoalPathUi.Meaning).percent)
        assertEquals(GoalPathUi.Meaning(seen = 6236, total = 6236, percent = 100), GoalPaths.meaning(99_999))
        assertEquals(0, (GoalPaths.meaning(-4) as GoalPathUi.Meaning).seen)
    }

    @Test
    fun memorizeCountsCoveredAyahsAndKeepsTheDates() {
        assertEquals(
            GoalPathUi.Memorize(covered = 41, total = 564, finishEpochDay = today + 100, targetEpochDay = null),
            GoalPaths.memorize(forecast()),
        )
        assertEquals(
            GoalPathUi.Memorize(covered = 41, total = 564, finishEpochDay = null, targetEpochDay = today + 90),
            GoalPaths.memorize(forecast(finish = null, target = today + 90)),
        )
        assertEquals(GoalPathUi.Memorize(564, 564, null, null), GoalPaths.memorize(forecast(remaining = 0, finish = null)))
    }

    @Test
    fun memorizeWithoutAPlanInvitesToMakeOne() {
        assertEquals(GoalPathUi.NoPlan, GoalPaths.memorize(null))
    }

    @Test
    fun ofGivesAPathForEveryEnabledGoalOnly() {
        val goals = GoalsState(enabled = setOf(Goal.READ, Goal.MEMORIZE), pages = 4)
        val paths = GoalPaths.of(goals, khatm = null, forecast = forecast(), meaningSeen = 500, today = today)
        assertEquals(setOf(Goal.READ, Goal.MEMORIZE), paths.keys)
        assertEquals(GoalPathUi.WholeQuran(151), paths[Goal.READ])
        assertIs<GoalPathUi.Memorize>(paths[Goal.MEMORIZE])
        assertNull(paths[Goal.MEANING])
        val meaning = GoalPaths.of(GoalsState(enabled = setOf(Goal.MEANING)), null, null, 1559, today)
        assertEquals(25, (meaning.getValue(Goal.MEANING) as GoalPathUi.Meaning).percent)
    }
}
