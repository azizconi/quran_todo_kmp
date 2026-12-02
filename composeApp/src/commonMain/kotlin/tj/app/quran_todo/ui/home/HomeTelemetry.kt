package tj.app.quran_todo.ui.home

import tj.app.quran_todo.common.analytics.AnalyticsValues

/** The names that the events of the lesson tab carry. Pure, so they are unit tested. */
object HomeTelemetry {
    /** The `state` of `lesson_card_tap`: the face of the card, by the closed list of [AnalyticsValues]. */
    fun cardStateName(state: LessonCardState): String = when (state) {
        LessonCardState.Start -> AnalyticsValues.CARD_START
        LessonCardState.Continue -> AnalyticsValues.CARD_CONTINUE
        LessonCardState.Done -> AnalyticsValues.CARD_DONE
        LessonCardState.Returning -> AnalyticsValues.CARD_RETURNING
        LessonCardState.NoPlan -> AnalyticsValues.CARD_NO_PLAN
        LessonCardState.Paused -> AnalyticsValues.CARD_PAUSED
        LessonCardState.PlanFinished -> AnalyticsValues.CARD_PLAN_FINISHED
    }

    /**
     * Whether a tap that opens "My plan" is a tap on the card itself. The faces without a lesson (no plan, paused, finished plan) show a
     * card whose button or body leads to the plan; on a face with a lesson the way to the plan is the long press, which is not a tap on
     * the card and logs nothing.
     */
    fun opensPlanAsCardTap(state: LessonCardState): Boolean = when (state) {
        LessonCardState.NoPlan, LessonCardState.Paused, LessonCardState.PlanFinished -> true
        LessonCardState.Start, LessonCardState.Continue, LessonCardState.Done, LessonCardState.Returning -> false
    }
}
