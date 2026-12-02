package tj.app.quran_todo.ui.plan

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import tj.app.quran_todo.common.analytics.AnalyticsValues
import tj.app.quran_todo.hifz.model.HifzScope

class PlanTelemetryTest {
    @Test
    fun everyScopeAndPaceModeHasAClosedName() {
        assertEquals(listOf("juz_30", "juz_29", "from_start", "custom"), HifzScope.entries.map(PlanTelemetry::scopeName))
        assertEquals(listOf("per_day", "by_date"), PaceMode.entries.map(PlanTelemetry::paceModeName))
        val all = HifzScope.entries.map(PlanTelemetry::scopeName) + PaceMode.entries.map(PlanTelemetry::paceModeName)
        assertTrue(all.all { it in AnalyticsValues.all })
        assertEquals("yes", PlanTelemetry.yesNo(true))
        assertEquals("no", PlanTelemetry.yesNo(false))
    }

    @Test
    fun thePlanStateFollowsPlanPauseAndFinish() {
        assertEquals("none", PlanTelemetry.stateName(hasPlan = false, paused = false, finished = false))
        assertEquals("active", PlanTelemetry.stateName(hasPlan = true, paused = false, finished = false))
        assertEquals("paused", PlanTelemetry.stateName(hasPlan = true, paused = true, finished = false))
        assertEquals("done", PlanTelemetry.stateName(hasPlan = true, paused = false, finished = true))
        // A pause wins over a finished plan (the card of a paused day says "paused"); no plan wins over everything.
        assertEquals("paused", PlanTelemetry.stateName(hasPlan = true, paused = true, finished = true))
        assertEquals("none", PlanTelemetry.stateName(hasPlan = false, paused = true, finished = true))
        val states = listOf("none", "active", "paused", "done")
        assertTrue(states.all { it in AnalyticsValues.all })
    }
}
