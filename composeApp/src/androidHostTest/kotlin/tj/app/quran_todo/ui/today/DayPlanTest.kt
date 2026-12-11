package tj.app.quran_todo.ui.today

import tj.app.quran_todo.hifz.model.PassageStage
import tj.app.quran_todo.hifz.model.PlanPause
import tj.app.quran_todo.hifz.schedule.LessonItem
import tj.app.quran_todo.hifz.schedule.LessonNew
import tj.app.quran_todo.hifz.schedule.LessonNewState
import tj.app.quran_todo.hifz.schedule.LessonPlan
import tj.app.quran_todo.hifz.schedule.LessonTomorrow
import tj.app.quran_todo.ui.platform.MemoryKeyValueStore
import tj.app.quran_todo.ui.reading.ReadingPlace
import tj.app.quran_todo.ui.reading.ReadingSurface
import tj.app.quran_todo.ui.state.LastReadPosition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DayPlanTest {
    private val today = 20_000

    private fun item(id: Long, done: Boolean, seconds: Int = 90, surah: Int = 2, start: Int = 1) = LessonItem(
        passageId = id, surah = surah, startAyah = start, endAyah = start + 4, stage = PassageStage.R1,
        hardAyahs = emptySet(), done = done, grade = null, estimateSeconds = seconds, overdueDays = 0,
    )

    private fun lesson(
        newBlock: LessonNew? = null,
        recent: List<LessonItem> = emptyList(),
        old: List<LessonItem> = emptyList(),
        hasPlan: Boolean = true,
        isEmpty: Boolean = false,
        paused: PlanPause? = null,
    ) = LessonPlan(
        today = today, hasPlan = hasPlan, planFinished = false, newBlock = newBlock, recent = recent, old = old,
        totalMinutes = 10, remainingMinutes = 5, catchingUp = false, deferredCount = 0, isComplete = false, isEmpty = isEmpty,
        tomorrow = LessonTomorrow(null, 0), paused = paused,
    )

    private fun newBlock(state: LessonNewState, seconds: Int = 200) = LessonNew(
        surah = 78, startAyah = 1, endAyah = 5, state = state, grade = null, passageId = null, estimateSeconds = seconds,
    )

    private val all = GoalsState(enabled = setOf(Goal.READ, Goal.MEANING, Goal.MEMORIZE), pages = 2, ayahs = 10)

    private fun plan(
        goals: GoalsState = all,
        lesson: LessonPlan? = null,
        activity: DayActivityState = DayActivityState(today),
        lastRead: LastReadPosition? = LastReadPosition(18, 10, null),
        place: ReadingPlace? = ReadingPlace(3, 7, ReadingSurface.TEXT),
        doneDays: Collection<Int> = emptyList(),
    ): DayPlanUi {
        val strip = GoalRings.of(goals, activity, lesson, null, today)
        return DayPlan.build(goals, strip, lesson, lastRead, place, today, doneDays)
    }

    @Test
    fun stepsFollowTheOrderAndTheGoals() {
        val full = plan(lesson = lesson(newBlock(LessonNewState.PENDING), recent = listOf(item(1, false))))
        assertEquals(
            listOf(DayStepKind.NEW, DayStepKind.REVIEW, DayStepKind.READ, DayStepKind.MEANING),
            full.steps.map { it.kind },
        )
        val readOnly = plan(goals = GoalsState(enabled = setOf(Goal.READ)), lesson = lesson(newBlock(LessonNewState.PENDING)))
        assertEquals(listOf(DayStepKind.READ), readOnly.steps.map { it.kind })
        val noMemorize = plan(goals = GoalsState(enabled = setOf(Goal.MEANING, Goal.READ)))
        assertEquals(listOf(DayStepKind.READ, DayStepKind.MEANING), noMemorize.steps.map { it.kind })
    }

    @Test
    fun lessonStatesGiveNoStepOrOne() {
        fun kinds(lesson: LessonPlan?) = plan(goals = GoalsState(enabled = setOf(Goal.MEMORIZE)), lesson = lesson).steps.map { it.kind }
        assertEquals(emptyList(), kinds(null))
        assertEquals(emptyList(), kinds(lesson(paused = PlanPause(today, today + 2), isEmpty = true)))
        assertEquals(listOf(DayStepKind.MAKE_PLAN), kinds(lesson(hasPlan = false, isEmpty = true)))
        assertEquals(emptyList(), kinds(lesson(isEmpty = true)))
        assertEquals(emptyList(), kinds(lesson(newBlock(LessonNewState.DEFERRED))))
    }

    @Test
    fun newDoneAndReviewPartial() {
        val ui = plan(
            goals = GoalsState(enabled = setOf(Goal.MEMORIZE)),
            lesson = lesson(
                newBlock(LessonNewState.DONE, seconds = 61),
                recent = listOf(item(1, true), item(2, false, seconds = 61, surah = 9, start = 3)),
                old = listOf(item(3, false, seconds = 30)),
            ),
        )
        val new = ui.steps[0]
        assertTrue(new.done)
        assertEquals(1f, new.fraction)
        assertEquals(2, new.minutes)
        assertEquals(78, new.surah)
        val review = ui.steps[1]
        assertFalse(review.done)
        assertEquals(1, review.current)
        assertEquals(3, review.target)
        assertEquals(2, review.minutes) // ceil(91 / 60)
        assertEquals(9, review.surah)
        assertEquals(3, review.startAyah)
        assertEquals(1, ui.doneCount)
        assertFalse(ui.allDone)
    }

    @Test
    fun readAndMeaningAgreeWithTheRings() {
        val activity = DayActivityState(today, pages = setOf(5), ayahs = setOf(1, 2, 3, 4, 5))
        val ui = plan(activity = activity, goals = GoalsState(enabled = setOf(Goal.READ, Goal.MEANING), pages = 2, ayahs = 10))
        val read = ui.steps[0]
        assertEquals(1, read.current)
        assertEquals(2, read.target)
        assertEquals(0.5f, read.fraction)
        assertEquals(18, read.surah)
        assertEquals(10, read.startAyah)
        assertTrue(read.page!! in 1..604)
        val meaning = ui.steps[1]
        assertEquals(0.5f, meaning.fraction)
        assertEquals(3, meaning.surah)
        assertEquals(7, meaning.startAyah)
    }

    @Test
    fun heroModes() {
        val goals = GoalsState(enabled = setOf(Goal.READ, Goal.MEANING), pages = 1, ayahs = 2)
        val first = plan(goals = goals)
        assertEquals(HeroMode.STEP, first.hero.mode)
        assertEquals(1, first.hero.index)
        assertEquals(2, first.hero.count)
        assertEquals(DayStepKind.READ, first.hero.step?.kind)

        val second = plan(goals = goals, activity = DayActivityState(today, pages = setOf(7)))
        assertEquals(2, second.hero.index)
        assertEquals(DayStepKind.MEANING, second.hero.step?.kind)
        assertEquals(DayPlan.heroPlace(second.hero), HeroPlace(3, 7))

        val done = plan(goals = goals, activity = DayActivityState(today, pages = setOf(7), ayahs = setOf(1, 2)))
        assertEquals(HeroMode.ALL_DONE, done.hero.mode)
        assertTrue(done.allDone)
        assertEquals(2, done.doneCount)
        assertEquals(18, done.hero.surah)
        assertEquals(10, done.hero.ayah)

        val none = plan(goals = GoalsState(enabled = emptySet()))
        assertEquals(HeroMode.CONTINUE, none.hero.mode)
        assertTrue(none.steps.isEmpty())
        assertFalse(none.allDone)
        assertEquals(HeroPlace(18, 10), DayPlan.heroPlace(none.hero))
    }

    @Test
    fun makePlanHeroHasNoAyah() {
        val ui = plan(goals = GoalsState(enabled = setOf(Goal.MEMORIZE)), lesson = lesson(hasPlan = false, isEmpty = true))
        assertEquals(HeroMode.STEP, ui.hero.mode)
        assertNull(DayPlan.heroPlace(ui.hero))
    }

    @Test
    fun weekIsTheCalendarWeekFromMonday() {
        val week = DayPlan.week(today, todayDone = false, todayFraction = 0.4f, doneDays = listOf(today - 2))
        assertEquals(7, week.days.size)
        assertEquals(listOf(0, 1, 2, 3, 4, 5, 6), week.days.map { it.weekday })
        assertEquals(1, week.days.count { it.isToday })
        val todayDay = week.days.single { it.isToday }
        assertEquals(today, todayDay.epochDay)
        assertEquals(0.4f, todayDay.fraction)
        assertEquals(DayPlan.weekdayOf(today), todayDay.weekday)
        assertTrue(week.days.filter { it.epochDay > today }.none { it.done })
        assertEquals(0, DayPlan.weekdayOf(19_723)) // 2024-01-01 was a Monday
    }

    @Test
    fun streakCases() {
        val days = listOf(today - 3, today - 2, today - 1)
        assertEquals(4, DayPlan.week(today, true, 1f, days).streak) // today done
        assertEquals(3, DayPlan.week(today, false, 0f, days).streak) // today not done yet: ends yesterday
        assertEquals(0, DayPlan.week(today, false, 0f, listOf(today - 2)).streak) // a gap yesterday
        assertEquals(1, DayPlan.week(today, true, 1f, listOf(today - 2)).streak)
        assertEquals(0, DayPlan.week(today, false, 0f, emptyList()).streak)
    }

    @Test
    fun planUsesTheStoredDays() {
        val goals = GoalsState(enabled = setOf(Goal.READ), pages = 1)
        val ui = plan(goals = goals, activity = DayActivityState(today, pages = setOf(1)), doneDays = listOf(today - 1))
        assertTrue(ui.allDone)
        assertEquals(2, ui.week.streak)
        assertEquals(1f, ui.week.days.single { it.isToday }.fraction)
    }

    @Test
    fun doneDaysKeepTheNewest120() {
        val prefs = TodayPrefs(MemoryKeyValueStore())
        for (day in 1..130) prefs.markPlanDone(day)
        prefs.markPlanDone(130) // again: nothing changes
        val days = prefs.settings.value.doneDays
        assertEquals(120, days.size)
        assertEquals(11, days.first())
        assertEquals(130, days.last())
    }

    @Test
    fun doneDaysSurviveARestart() {
        val store = MemoryKeyValueStore()
        TodayPrefs(store).apply {
            markPlanDone(30)
            markPlanDone(28)
        }
        assertEquals(listOf(28, 30), TodayPrefs(store).settings.value.doneDays)
    }
}
