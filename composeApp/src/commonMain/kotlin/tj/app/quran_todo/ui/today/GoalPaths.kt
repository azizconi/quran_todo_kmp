package tj.app.quran_todo.ui.today

import androidx.compose.runtime.Immutable
import tj.app.quran_todo.common.mushaf.MushafPages
import tj.app.quran_todo.hifz.schedule.PlanForecast
import tj.app.quran_todo.khatm.KhatmState
import tj.app.quran_todo.ui.feed.FeedMath

/** The way of one goal to its end ("the path"): what is left and when it ends, in numbers the screen turns into a line. */
sealed interface GoalPathUi {
    /** Read, with a reading plan (khatm): [pagesLeft] pages to go, about [daysLeft] days to the end date of the plan. */
    @Immutable
    data class Khatm(val pagesLeft: Int, val daysLeft: Int) : GoalPathUi

    /** Read, without a plan: the whole Quran (604 pages) takes [daysAtPace] days at the pages a day of the measure. */
    @Immutable
    data class WholeQuran(val daysAtPace: Int) : GoalPathUi

    /** Understand: [seen] of [total] ayahs were met with their meaning ([percent] 0..100); counted from phase 4. */
    @Immutable
    data class Meaning(val seen: Int, val total: Int = FeedMath.TOTAL, val percent: Int) : GoalPathUi

    /**
     * Memorize with a plan: [covered] of [total] ayahs are learned; [finishEpochDay] is when the pace reaches the end (null when it
     * does not), [targetEpochDay] the date the person asked for (null when there is none).
     */
    @Immutable
    data class Memorize(val covered: Int, val total: Int, val finishEpochDay: Int?, val targetEpochDay: Int?) : GoalPathUi

    /** Memorize without a plan: the line invites to make one. */
    data object NoPlan : GoalPathUi
}

/** The paths of the goals (phase 4, decision 11). Pure. */
object GoalPaths {
    fun read(pagesPerDay: Int, khatm: KhatmState?, today: Int): GoalPathUi {
        if (khatm != null) {
            val left = (khatm.plan.endPage - khatm.progress.lastPage).coerceAtLeast(0)
            if (left > 0) {
                return GoalPathUi.Khatm(pagesLeft = left, daysLeft = (khatm.plan.targetEpochDay - today).coerceAtLeast(0))
            }
        }
        val pace = GoalMeasure.pages(pagesPerDay)
        return GoalPathUi.WholeQuran(daysAtPace = (MushafPages.COUNT + pace - 1) / pace)
    }

    fun meaning(seen: Int): GoalPathUi {
        val count = seen.coerceIn(0, FeedMath.TOTAL)
        // Rounded down: 100 % means every ayah, never a rounding of 6200 of 6236.
        return GoalPathUi.Meaning(seen = count, percent = (count * 100L / FeedMath.TOTAL).toInt())
    }

    fun memorize(forecast: PlanForecast?): GoalPathUi {
        forecast ?: return GoalPathUi.NoPlan
        return GoalPathUi.Memorize(
            covered = (forecast.totalAyahs - forecast.remainingAyahs).coerceAtLeast(0),
            total = forecast.totalAyahs,
            finishEpochDay = forecast.finishEpochDay,
            targetEpochDay = forecast.targetEpochDay,
        )
    }

    /** The path of every enabled goal. */
    fun of(goals: GoalsState, khatm: KhatmState?, forecast: PlanForecast?, meaningSeen: Int, today: Int): Map<Goal, GoalPathUi> =
        goals.ordered.associateWith { goal ->
            when (goal) {
                Goal.READ -> read(goals.pages, khatm, today)
                Goal.MEANING -> meaning(meaningSeen)
                Goal.MEMORIZE -> memorize(forecast)
            }
        }
}
