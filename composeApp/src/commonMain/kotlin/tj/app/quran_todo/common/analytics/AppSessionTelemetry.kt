package tj.app.quran_todo.common.analytics

import tj.app.quran_todo.ui.platform.SyncLock
import tj.app.quran_todo.ui.platform.withLock

/**
 * The app in front and in the background (ANALYTICS_FULL_PLAN.md): `app_opened{kind}` each time it comes to the front (`cold` the
 * first time in a process, `warm` after that), `app_closed{duration_sec}` each time it goes to the background, and the
 * `screen_time` of the screen that was in front.
 *
 * Android calls it from the process lifecycle (ON_START / ON_STOP, so a rotation is not a close), iOS from the scene phase
 * (`.active` / `.background`). Both edges are idempotent: a second [foreground] without a [background] in between sends nothing.
 * Where the person came from is its own event (`notification_opened`, `widget_opened`, a deep link), counted against `app_opened`.
 */
object AppSessionTelemetry {
    private val lock = SyncLock()
    private var now: () -> Long = monotonicMillis()
    private var inFront = false
    private var opens = 0
    private var since = 0L

    /** Where the events go; replaced by unit tests together with the clock. */
    internal var sink: (name: String, params: Map<String, String>) -> Unit = { name, params -> AppTelemetry.logEvent(name, params) }
    internal var screens: (foreground: Boolean) -> Unit = { front ->
        if (front) AppTelemetry.appForeground() else AppTelemetry.appBackground()
    }

    internal fun resetForTest(clock: () -> Long) {
        lock.withLock {
            now = clock
            inFront = false
            opens = 0
            since = 0L
        }
    }

    fun foreground() {
        val kind = lock.withLock {
            if (inFront) return
            inFront = true
            since = now()
            opens += 1
            if (opens == 1) AnalyticsValues.APP_OPEN_COLD else AnalyticsValues.APP_OPEN_WARM
        }
        screens(true)
        sink(AnalyticsEvents.APP_OPENED, mapOf(AnalyticsParams.KIND to kind))
    }

    fun background() {
        val seconds = lock.withLock {
            if (!inFront) return
            inFront = false
            ((now() - since) / 1000).coerceIn(0L, MaxScreenTimeSeconds)
        }
        screens(false)
        sink(AnalyticsEvents.APP_CLOSED, mapOf(AnalyticsParams.DURATION_SEC to seconds.toString()))
    }
}

/**
 * Every notification of the app goes through here, so "is it shown, is it opened, is it swiped away" reads the same for all of them
 * and on both platforms. [kind] is a fixed word (a [tj.app.quran_todo.ui.reminder.ReminderKind] name, `ayah`, `trial`, `season`,
 * `download` ...), [action] the id of a notification button, or [AnalyticsValues.NOTIFICATION_ACTION_OPEN] for the notification itself.
 */
object NotificationTelemetry {
    internal var sink: (name: String, params: Map<String, String>) -> Unit = { name, params -> AppTelemetry.logEvent(name, params) }

    fun shown(kind: String) = sink(AnalyticsEvents.NOTIFICATION_SHOWN, mapOf(AnalyticsParams.KIND to kind))

    fun opened(kind: String, action: String = AnalyticsValues.NOTIFICATION_ACTION_OPEN) =
        sink(AnalyticsEvents.NOTIFICATION_OPENED, mapOf(AnalyticsParams.KIND to kind, AnalyticsParams.ACTION to action))

    fun dismissed(kind: String) = sink(AnalyticsEvents.NOTIFICATION_DISMISSED, mapOf(AnalyticsParams.KIND to kind))
}
