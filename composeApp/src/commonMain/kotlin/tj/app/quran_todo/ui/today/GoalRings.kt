package tj.app.quran_todo.ui.today

import androidx.compose.runtime.Immutable
import tj.app.quran_todo.hifz.schedule.LessonPlan
import tj.app.quran_todo.hifz.schedule.ReturnInfo
import tj.app.quran_todo.hifz.schedule.WelcomeBack
import tj.app.quran_todo.khatm.KhatmMath
import tj.app.quran_todo.khatm.KhatmState
import tj.app.quran_todo.khatm.KhatmToday

/** How a ring stands. [DONE], [PAUSED] and [PLAN_FINISHED] are satisfied: they do not keep the strip from "all done". */
enum class RingState {
    /** Something is left to do; [GoalRingUi.fraction] shows how far the person is. */
    ACTIVE,

    /** The measure of the day is reached (a check mark). */
    DONE,

    /** Memorize only: the plan is on pause today ("пауза"). */
    PAUSED,

    /** Memorize only: there is no plan; the ring invites to make one. */
    NO_PLAN,

    /** Memorize only: the plan is finished and nothing is left to repeat. */
    PLAN_FINISHED,
}

/**
 * One ring of the goal strip. [current] and [target] are in the unit of the goal: pages (read), ayahs (meaning), minutes of the
 * lesson that are done and in all (memorize). [minutesLeft] is the memorize ring's remaining minutes.
 */
@Immutable
data class GoalRingUi(
    val goal: Goal,
    val fraction: Float,
    val current: Int,
    val target: Int,
    val state: RingState,
    val minutesLeft: Int = 0,
) {
    val satisfied: Boolean get() = state != RingState.ACTIVE && state != RingState.NO_PLAN
}

/** The goal strip: a ring per enabled goal, whether every one is satisfied, and whether to say "welcome back" instead. */
@Immutable
data class GoalStripUi(
    val rings: List<GoalRingUi> = emptyList(),
    val allDone: Boolean = false,
    val welcomeBack: Boolean = false,
)

/** The rings of the goal strip (plan section 1). Pure. */
object GoalRings {
    /** The strip shows the rings in this order, the same as the first cards of the screen: lesson, reading, meaning. */
    val Order: List<Goal> = listOf(Goal.MEMORIZE, Goal.READ, Goal.MEANING)

    fun of(
        goals: GoalsState,
        activity: DayActivityState,
        lesson: LessonPlan?,
        khatm: KhatmState?,
        today: Int,
        returnInfo: ReturnInfo? = null,
    ): GoalStripUi {
        val day = activity.on(today)
        val rings = Order.filter { it in goals.enabled }.map { goal ->
            when (goal) {
                Goal.READ -> reading(goals.pages, day, khatm, today)
                Goal.MEANING -> meaning(goals.ayahs, day)
                Goal.MEMORIZE -> memorize(lesson)
            }
        }
        val allDone = rings.isNotEmpty() && rings.all { it.satisfied }
        val untouched = rings.all { it.fraction <= 0f || it.state == RingState.PAUSED }
        val welcomeBack = !allDone && untouched && returnInfo != null && WelcomeBack.shouldShow(returnInfo, null)
        return GoalStripUi(rings = rings, allDone = allDone, welcomeBack = welcomeBack)
    }

    private fun reading(measure: Int, day: DayActivityState, khatm: KhatmState?, today: Int): GoalRingUi {
        val pages = day.pages.size
        val khatmDone = khatm != null && KhatmMath.status(khatm, today) is KhatmToday.DoneToday
        val done = pages >= measure || khatmDone
        return GoalRingUi(
            goal = Goal.READ,
            fraction = if (done) 1f else (pages.toFloat() / measure).coerceIn(0f, 1f),
            current = pages,
            target = measure,
            state = if (done) RingState.DONE else RingState.ACTIVE,
        )
    }

    private fun meaning(measure: Int, day: DayActivityState): GoalRingUi {
        val ayahs = day.ayahs.size
        val done = ayahs >= measure
        return GoalRingUi(
            goal = Goal.MEANING,
            fraction = (ayahs.toFloat() / measure).coerceIn(0f, 1f),
            current = ayahs,
            target = measure,
            state = if (done) RingState.DONE else RingState.ACTIVE,
        )
    }

    private fun memorize(lesson: LessonPlan?): GoalRingUi {
        fun ring(state: RingState, fraction: Float, total: Int = 0, left: Int = 0) = GoalRingUi(
            goal = Goal.MEMORIZE,
            fraction = fraction,
            current = (total - left).coerceAtLeast(0),
            target = total,
            state = state,
            minutesLeft = left,
        )
        // Not loaded yet: an empty ring, not an invitation to make a plan.
        lesson ?: return ring(RingState.ACTIVE, 0f)
        if (lesson.paused != null) return ring(RingState.PAUSED, 1f)
        if (lesson.isEmpty) {
            return when {
                !lesson.hasPlan -> ring(RingState.NO_PLAN, 0f)
                lesson.planFinished -> ring(RingState.PLAN_FINISHED, 1f)
                else -> ring(RingState.DONE, 1f)
            }
        }
        val total = lesson.totalMinutes.coerceAtLeast(0)
        if (lesson.isComplete) return ring(RingState.DONE, 1f, total = total)
        val left = lesson.remainingMinutes.coerceAtLeast(0)
        val fraction = if (total <= 0) 0f else ((total - left).toFloat() / total).coerceIn(0f, 1f)
        return ring(RingState.ACTIVE, fraction, total = total, left = left)
    }
}
