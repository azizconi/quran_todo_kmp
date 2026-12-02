package tj.app.quran_todo.common.analytics

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class AppSessionTelemetryTest {
    private val sent = mutableListOf<Pair<String, Map<String, String>>>()
    private val edges = mutableListOf<Boolean>()

    @AfterTest
    fun restore() {
        AppSessionTelemetry.sink = { name, params -> AppTelemetry.logEvent(name, params) }
        AppSessionTelemetry.screens = { front -> if (front) AppTelemetry.appForeground() else AppTelemetry.appBackground() }
        NotificationTelemetry.sink = { name, params -> AppTelemetry.logEvent(name, params) }
    }

    @Test
    fun opensAreColdThenWarmAndEachCloseSendsItsSeconds() {
        var ms = 0L
        AppSessionTelemetry.resetForTest { ms }
        AppSessionTelemetry.sink = { name, params -> sent += name to params }
        AppSessionTelemetry.screens = { edges += it }

        AppSessionTelemetry.foreground()
        AppSessionTelemetry.foreground() // a second start without a stop (two activities) is the same visit
        ms = 95_000
        AppSessionTelemetry.background()
        AppSessionTelemetry.background()
        ms = 200_000
        AppSessionTelemetry.foreground()
        ms = 207_900
        AppSessionTelemetry.background()

        assertEquals(
            listOf(
                "app_opened" to mapOf("kind" to "cold"),
                "app_closed" to mapOf("duration_sec" to "95"),
                "app_opened" to mapOf("kind" to "warm"),
                "app_closed" to mapOf("duration_sec" to "7"),
            ),
            sent,
        )
        assertEquals(listOf(true, false, true, false), edges)
    }

    @Test
    fun notificationsSayTheirKindAndHowTheyWereOpened() {
        NotificationTelemetry.sink = { name, params -> sent += name to params }
        NotificationTelemetry.shown("ayah")
        NotificationTelemetry.opened("ayah")
        NotificationTelemetry.opened("lesson", action = "snooze")
        NotificationTelemetry.dismissed("ayah")
        assertEquals(
            listOf(
                "notification_shown" to mapOf("kind" to "ayah"),
                "notification_opened" to mapOf("kind" to "ayah", "action" to "open"),
                "notification_opened" to mapOf("kind" to "lesson", "action" to "snooze"),
                "notification_dismissed" to mapOf("kind" to "ayah"),
            ),
            sent,
        )
    }
}
