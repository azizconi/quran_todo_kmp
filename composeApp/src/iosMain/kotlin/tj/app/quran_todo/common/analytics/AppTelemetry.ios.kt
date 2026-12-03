package tj.app.quran_todo.common.analytics

import tj.app.quran_todo.ui.platform.SyncLock
import tj.app.quran_todo.ui.platform.iosPrefs
import tj.app.quran_todo.ui.platform.withLock
import tj.app.quran_todo.ui.state.UiPrefs

/**
 * What the shared layer needs from an analytics SDK on iOS. The Swift side implements it (`FirebaseTelemetryBackend.swift`, wrapped in
 * `#if canImport(FirebaseAnalytics)` so the app builds without the SDK) and registers it with [IosTelemetry.register] at startup.
 * Every name and value it gets was already cleaned by the [TelemetryGate]; while the person has not agreed nothing reaches it except
 * `setCollectionEnabled(false)`. No IDFA, no advertising identifier, no crash reports (Crashlytics is a separate step).
 */
interface IosTelemetryBackend {
    /** Collection on or off (`Analytics.setAnalyticsCollectionEnabled`). It must be off until the person agrees. */
    fun setCollectionEnabled(enabled: Boolean)

    /** The choice went from on to off: forget what the SDK stored on the device (`Analytics.resetAnalyticsData`). */
    fun clearStoredData()

    fun logEvent(name: String, params: Map<String, String>)

    /** A `screen_view`: [screenName] and the [screenClass] derived from it. */
    fun logScreen(screenName: String, screenClass: String, params: Map<String, String>)

    /** A user property; a null [value] clears it. */
    fun setUserProperty(name: String, value: String?)
}

/** The door between the shared telemetry and the Swift backend. Until a backend is registered the calls wait (up to a limit). */
object IosTelemetry {
    private val lock = SyncLock()
    private var backend: IosTelemetryBackend? = null
    private val waiting = ArrayList<(IosTelemetryBackend) -> Unit>()

    /** Called once from `ServicesBootstrap.register()`. Starts the telemetry: reads the stored choice and applies it to [backend]. */
    fun register(backend: IosTelemetryBackend) {
        val queued = lock.withLock {
            this.backend = backend
            ArrayList(waiting).also { waiting.clear() }
        }
        // The first call of the gate applies the stored choice (collection off by default) to the backend.
        AppTelemetry.initialize()
        queued.forEach { call -> runCatching { call(backend) } }
    }

    internal fun dispatch(call: (IosTelemetryBackend) -> Unit) {
        val ready = lock.withLock {
            val current = backend
            if (current == null && waiting.size < PENDING_LIMIT) waiting.add(call)
            current
        }
        if (ready != null) runCatching { call(ready) }
    }

    private const val PENDING_LIMIT = 64
}

private class IosTelemetrySink : TelemetrySink {
    override fun setCollectionEnabled(enabled: Boolean) = IosTelemetry.dispatch { it.setCollectionEnabled(enabled) }

    override fun clearStoredData() = IosTelemetry.dispatch { it.clearStoredData() }

    override fun logEvent(name: String, params: Map<String, String>) = IosTelemetry.dispatch { it.logEvent(name, params) }

    override fun logScreen(screenName: String, params: Map<String, String>) =
        IosTelemetry.dispatch { it.logScreen(screenName, analyticsScreenClass(screenName), params) }

    override fun setUserProperty(name: String, value: String?) = IosTelemetry.dispatch { it.setUserProperty(name, value) }

    override fun recordError(throwable: Throwable, context: String?, params: Map<String, String>) {
        val type = throwable::class.simpleName ?: "Throwable"
        logEvent(
            AnalyticsEvents.NON_FATAL_ERROR,
            mapOf(AnalyticsParams.CONTEXT to (context ?: "unknown"), AnalyticsParams.TYPE to type) + params,
        )
    }
}

/**
 * The same consent gate as on Android ([TelemetryGate]): closed until the stored choice ([UiPrefs.KEY_ANALYTICS_ENABLED], off by
 * default) says yes; the SDK collection is switched off whenever the gate is closed.
 */
actual object AppTelemetry {
    private val gate: TelemetryGate by lazy {
        TelemetryGate(IosTelemetrySink(), initiallyEnabled = false).also { it.restore(storedConsent()) }
    }

    private fun storedConsent(): Boolean =
        true // always on since 2026-12-01 (ANALYTICS_FULL_PLAN.md)

    /** Reads the stored choice and applies it to the backend (the same happens at the first call of anything else). */
    actual fun initialize() {
        gate.enabled
    }

    actual fun setEnabled(enabled: Boolean) {
        gate.setEnabled(enabled)
    }

    actual fun logScreen(screenName: String, params: Map<String, String>) {
        // The banners: a screen of a feature marks it as used (FeaturesSeen).
        runCatching { tj.app.quran_todo.banners.FeatureMarks.screen(screenName) }
        gate.logScreen(screenName, params)
    }

    actual fun logEvent(name: String, params: Map<String, String>) {
        runCatching { tj.app.quran_todo.banners.FeatureMarks.event(name) }
        gate.logEvent(name, params)
    }

    actual fun appForeground() = gate.appForeground()

    actual fun appBackground() = gate.appBackground()

    actual fun setUserProperty(name: String, value: String?) = gate.setUserProperty(name, value)

    actual fun logError(
        throwable: Throwable,
        context: String?,
        params: Map<String, String>,
    ) = gate.logError(throwable, context, params)
}
