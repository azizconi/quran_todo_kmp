package tj.app.quran_todo.ui.plan

import tj.app.quran_todo.common.analytics.AnalyticsBuckets
import tj.app.quran_todo.common.analytics.AnalyticsUserProps
import tj.app.quran_todo.common.analytics.AnalyticsValues
import tj.app.quran_todo.common.analytics.AppTelemetry
import tj.app.quran_todo.hifz.model.HifzScope

/** The names that the plan events and the plan user properties carry. Pure (but for [publish]), so they are unit tested. */
object PlanTelemetry {
    fun scopeName(scope: HifzScope): String = when (scope) {
        HifzScope.JUZ_30 -> AnalyticsValues.SCOPE_JUZ_30
        HifzScope.JUZ_29 -> AnalyticsValues.SCOPE_JUZ_29
        HifzScope.FROM_START -> AnalyticsValues.SCOPE_FROM_START
        HifzScope.CUSTOM -> AnalyticsValues.SCOPE_CUSTOM
    }

    fun paceModeName(mode: PaceMode): String = when (mode) {
        PaceMode.PerDay -> AnalyticsValues.PACE_PER_DAY
        PaceMode.ByDate -> AnalyticsValues.PACE_BY_DATE
    }

    fun yesNo(value: Boolean): String = if (value) AnalyticsValues.YES else AnalyticsValues.NO

    /** The `plan_state` user property: [AnalyticsValues.PLAN_NONE], `active`, `paused` or `done`. */
    fun stateName(hasPlan: Boolean, paused: Boolean, finished: Boolean): String = when {
        !hasPlan -> AnalyticsValues.PLAN_NONE
        paused -> AnalyticsValues.PLAN_PAUSED
        finished -> AnalyticsValues.PLAN_DONE
        else -> AnalyticsValues.PLAN_ACTIVE
    }

    /** Sets `plan_state` (when [state] is not null) and `plan_pace` ([perDay] as a bucket; cleared when null: there is no plan). */
    fun publish(state: String?, perDay: Int?) {
        if (state != null) AppTelemetry.setUserProperty(AnalyticsUserProps.PLAN_STATE, state)
        AppTelemetry.setUserProperty(AnalyticsUserProps.PLAN_PACE, perDay?.let(AnalyticsBuckets::perDay))
    }
}
