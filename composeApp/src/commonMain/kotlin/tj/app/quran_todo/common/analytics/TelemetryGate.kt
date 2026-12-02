package tj.app.quran_todo.common.analytics

import tj.app.quran_todo.ui.platform.SyncLock
import tj.app.quran_todo.ui.platform.withLock

/** Where telemetry finally goes. The app uses Firebase; tests use a fake. */
internal interface TelemetrySink {
    /** Turns the collection of the underlying SDKs on or off. */
    fun setCollectionEnabled(enabled: Boolean)

    /** Called on a switch from on to off: forget what the SDK stored on the device. */
    fun clearStoredData()

    fun logEvent(name: String, params: Map<String, String>)

    fun logScreen(screenName: String, params: Map<String, String>)

    /** Sets a user property; a null [value] clears it. */
    fun setUserProperty(name: String, value: String?)

    fun recordError(throwable: Throwable, context: String?, params: Map<String, String>)
}

/**
 * The consent gate in front of the telemetry [sink]. While [enabled] is false nothing reaches the sink
 * (no events, screens, error keys or non-fatal reports); the names and parameters that do pass are
 * cleaned first, so no free text leaves the device even if shared code puts it in a parameter.
 */
internal class TelemetryGate(
    private val sink: TelemetrySink,
    initiallyEnabled: Boolean = true,
    private val now: () -> Long = monotonicMillis(),
) {
    private val lock = SyncLock()
    private var state: Boolean = initiallyEnabled

    /** The person's choice as the gate holds it now. */
    val enabled: Boolean get() = lock.withLock { state }

    // The last screen that was reported: the same screen twice in a row is one screen_view (a repeated composition, a restore).
    private var lastScreen: String? = null

    // Since when [lastScreen] is in front (monotonic ms); null while the app is in the background. Each leave sends `screen_time`.
    private var screenSince: Long? = null

    // The user properties the app wants (kept in memory only, never sent while the choice is off) and what the SDK has been given.
    // Turning the choice off clears the SDK's stored data, user properties included, so turning it on again sends them anew.
    private val wantedProps = LinkedHashMap<String, String?>()
    private val sentProps = HashMap<String, String?>()

    /** Applies the person's choice to the gate and to the SDKs behind the sink. */
    fun setEnabled(value: Boolean) {
        lock.withLock {
            val wasEnabled = state
            state = value
            sink.setCollectionEnabled(value)
            if (wasEnabled && !value) {
                sink.clearStoredData()
                sentProps.clear()
                lastScreen = null
            }
            if (!wasEnabled && value) sendWantedProps()
        }
    }

    /** Takes the stored choice at app start: applied to the SDKs, but not a change, so nothing is cleared. */
    fun restore(value: Boolean) {
        lock.withLock {
            state = value
            sink.setCollectionEnabled(value)
            if (value) sendWantedProps()
        }
    }

    fun logEvent(name: String, params: Map<String, String> = emptyMap()) {
        if (!enabled) return
        sink.logEvent(normalizeTelemetryName(name, fallback = "event"), sanitizeTelemetryParams(params))
    }

    fun logScreen(screenName: String, params: Map<String, String> = emptyMap()) {
        if (!enabled) return
        val name = normalizeTelemetryName(screenName, fallback = "screen")
        lock.withLock {
            if (name == lastScreen) {
                if (screenSince == null) screenSince = now()
                return
            }
            sendScreenTime()
            lastScreen = name
            screenSince = now()
        }
        sink.logScreen(name, sanitizeTelemetryParams(params))
    }

    /** The app went to the background: the screen in front gets its `screen_time`, and its clock stops until [appForeground]. */
    fun appBackground() {
        lock.withLock {
            sendScreenTime()
            screenSince = null
        }
    }

    /** The app is in front again: the clock of the screen that was left in front runs again (no second `screen_view`). */
    fun appForeground() {
        lock.withLock { if (lastScreen != null && screenSince == null) screenSince = now() }
    }

    // Caller holds [lock]. Under a second is a pass-through screen, not time spent on it; a forgotten app is capped.
    private fun sendScreenTime() {
        val screen = lastScreen ?: return
        val since = screenSince ?: return
        val seconds = ((now() - since) / 1000).coerceAtMost(MaxScreenTimeSeconds)
        if (!state || seconds < 1) return
        sink.logEvent(
            AnalyticsEvents.SCREEN_TIME,
            mapOf(AnalyticsParams.SCREEN_NAME to screen, AnalyticsParams.DURATION_SEC to seconds.toString()),
        )
    }

    /**
     * A user property (the app language, the reading mode ...). Same gate as the events: while the choice is off nothing reaches the
     * SDK, and what the app set meanwhile is sent when the choice turns on. Name and value are cleaned and cut to the Firebase limits
     * ([MaxUserPropertyNameLength], [MaxUserPropertyValueLength]); the same value twice is not sent twice.
     */
    fun setUserProperty(name: String, value: String?) {
        val key = normalizeTelemetryName(name, fallback = "property", maxLength = MaxUserPropertyNameLength)
        val clean = value?.trim()?.take(MaxUserPropertyValueLength)?.takeIf { it.isNotEmpty() }
        lock.withLock {
            wantedProps[key] = clean
            if (enabled) sendWantedProps()
        }
    }

    // Caller holds [lock] and the choice is on.
    private fun sendWantedProps() {
        for ((key, value) in wantedProps) {
            if (sentProps.containsKey(key) && sentProps[key] == value) continue
            sink.setUserProperty(key, value)
            sentProps[key] = value
        }
    }

    fun logError(throwable: Throwable, context: String? = null, params: Map<String, String> = emptyMap()) {
        if (!enabled) return
        sink.recordError(
            throwable = throwable,
            context = context?.let { normalizeTelemetryName(it, fallback = "unknown") },
            params = sanitizeTelemetryParams(params),
        )
    }
}

/** A screen left in front for hours is counted as at most 3 hours. */
internal const val MaxScreenTimeSeconds = 3L * 3600

/** Milliseconds of a monotonic clock (not the wall clock: a change of the time or the zone does not bend durations). */
internal fun monotonicMillis(): () -> Long {
    val origin = kotlin.time.TimeSource.Monotonic.markNow()
    return { origin.elapsedNow().inWholeMilliseconds }
}

internal const val MaxTelemetryNameLength = 40
internal const val MaxTelemetryParamValueLength = 100
internal const val MaxTelemetryParams = 25

/** Firebase: a user property name is at most 24 characters, a value at most 36. */
internal const val MaxUserPropertyNameLength = 24
internal const val MaxUserPropertyValueLength = 36

/**
 * Parameter keys that carry free text: error messages, notes, search input. Their values never leave
 * the device, whatever the shared code passes (it sends an error message with `home_quran_refresh_failed`).
 */
internal val FreeTextTelemetryKeys = setOf(
    "message", "error", "error_message", "exception",
    "note", "notes", "comment", "text", "body", "title",
    "query", "search", "search_query",
)

internal fun sanitizeTelemetryParams(params: Map<String, String>): Map<String, String> {
    val clean = LinkedHashMap<String, String>()
    for ((rawKey, value) in params) {
        if (clean.size >= MaxTelemetryParams) break
        val key = normalizeTelemetryName(rawKey, fallback = "param")
        if (key in FreeTextTelemetryKeys) continue
        clean[key] = value.take(MaxTelemetryParamValueLength)
    }
    return clean
}

private val InvalidNameRegex = Regex("[^a-zA-Z0-9_]")
private val RepeatedUnderscoreRegex = Regex("_+")

/** Firebase names: letters, digits and underscores, not starting with a digit, at most 40 characters. */
internal fun normalizeTelemetryName(raw: String, fallback: String, maxLength: Int = MaxTelemetryNameLength): String {
    val cleaned = raw
        .trim()
        .lowercase()
        .replace(InvalidNameRegex, "_")
        .replace(RepeatedUnderscoreRegex, "_")
        .trim('_')
        .ifBlank { fallback }
    val withPrefix = if (cleaned.first().isDigit()) "e_$cleaned" else cleaned
    return withPrefix.take(maxLength)
}
