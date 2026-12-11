package tj.app.quran_todo.common.analytics

import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics
import java.util.concurrent.atomic.AtomicBoolean
import tj.app.quran_todo.common.platform.AndroidContextHolder
import tj.app.quran_todo.common.platform.PendingCalls
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.state.readAnalyticsEnabled

/**
 * Firebase Analytics and Crashlytics behind the person's choice ("Anonymous statistics and crash
 * reports" in the settings, [UiPrefs.analyticsEnabled], off until the person agrees). Every call goes through a
 * [TelemetryGate]: while the choice is off nothing is sent and the SDK collection is switched off.
 *
 * A debuggable build never sends anything to Firebase, so the production project shows only real users: the events go to
 * Logcat instead (tag `AppTelemetry`), and the SDK collection is switched off at start. The manifest placeholders of the debug
 * build type deactivate both SDKs before this code runs.
 *
 * The same holds for test machines running a release build (owner decision 2026-12-10, so the statistics count only real people):
 * the Google Play pre-launch report and Firebase Test Lab devices (they set the system setting `firebase.test.lab = true`), and
 * Android emulators (our screenshot and agent runs). They report crashes in their own reports, so nothing goes to Firebase there.
 *
 * In a release build both SDKs start switched off too (manifest: `firebase_analytics_collection_enabled=false`,
 * `firebase_crashlytics_collection_enabled=false`). [initialize] reads the stored choice and only a "yes" switches them on
 * (`setAnalyticsCollectionEnabled(true)`, `setCrashlyticsCollectionEnabled(true)`), so before that nothing is sent for anyone. A crash
 * in that short window is not sent: Crashlytics keeps its report on the device, and it is uploaded at the next start if the choice
 * is "yes" by then (with "no" it is deleted: deleteUnsentReports()).
 */
actual object AppTelemetry {
    private val gate: TelemetryGate by lazy {
        // No application context (local unit tests) counts as debug: nothing can reach Firebase.
        val local = runCatching { staysLocal(AndroidContextHolder.context) }.getOrDefault(true)
        TelemetryGate(if (local) LogcatTelemetrySink() else FirebaseTelemetrySink())
    }

    // Calls made before the stored choice is applied wait here (see initialize): nothing is sent before the choice is known.
    private val pending = PendingCalls()
    private val started = AtomicBoolean(false)

    /**
     * Starts Firebase and applies the stored choice, on a worker thread: the choice is read from the SharedPreferences file, which is
     * disk work. Events logged meanwhile (the first screen) are kept and sent, or dropped, once the choice is applied.
     */
    actual fun initialize() {
        if (!started.compareAndSet(false, true)) return
        val context = AndroidContextHolder.context
        Thread({
            try {
                // The choice is stored by UiPrefs; Koin is not started yet, so it is read directly.
                val consent = true // always on since 2026-12-01 (ANALYTICS_FULL_PLAN.md)
                runCatching { FirebaseApp.initializeApp(context) }
                    .onFailure { error -> Log.e(TAG, "Telemetry initialization failed", error) }
                if (staysLocal(context)) FirebaseTelemetrySink().setCollectionEnabled(false)
                else MetaAttribution.start(context)
                // The stored choice, not a change: the gate follows it before anything can be logged.
                gate.restore(consent)
            } finally {
                pending.open()
            }
            logEvent("telemetry_initialized")
        }, "telemetry-init").start()
    }

    /**
     * Android only: applies the person's choice. Off stops all collection at once (events, crash
     * reports) and clears what the analytics SDK stored on the device.
     */
    actual fun setEnabled(enabled: Boolean) {
        runCatching { gate.setEnabled(enabled) }
            .onFailure { error -> Log.e(TAG, "Could not change telemetry collection", error) }
    }

    actual fun logScreen(screenName: String, params: Map<String, String>) {
        runCatching { tj.app.quran_todo.banners.FeatureMarks.screen(screenName) }
        pending.submit { gate.logScreen(screenName, params) }
    }

    actual fun logEvent(name: String, params: Map<String, String>) {
        runCatching { tj.app.quran_todo.banners.FeatureMarks.event(name) }
        pending.submit { gate.logEvent(name, params) }
    }

    actual fun appForeground() {
        pending.submit { gate.appForeground() }
    }

    actual fun appBackground() {
        pending.submit { gate.appBackground() }
    }

    actual fun setUserProperty(name: String, value: String?) {
        pending.submit { gate.setUserProperty(name, value) }
    }

    actual fun logError(
        throwable: Throwable,
        context: String?,
        params: Map<String, String>,
    ) {
        pending.submit { gate.logError(throwable, context, params) }
    }

    /** True where nothing may reach Firebase: a debuggable build, a Play pre-launch / Test Lab device, or an emulator. */
    private fun staysLocal(context: Context): Boolean =
        isDebuggable(context) || isTestLab(context) || isEmulator()

    private fun isDebuggable(context: Context): Boolean =
        context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0

    /** Firebase Test Lab, which also runs the Google Play pre-launch report, marks its devices with this system setting. */
    private fun isTestLab(context: Context): Boolean =
        runCatching { Settings.System.getString(context.contentResolver, "firebase.test.lab") == "true" }.getOrDefault(false)

    /** The stock Android emulator images (goldfish / ranchu, sdk_gphone, generic). */
    private fun isEmulator(): Boolean =
        Build.HARDWARE == "goldfish" || Build.HARDWARE == "ranchu" ||
            Build.FINGERPRINT.startsWith("generic") || Build.FINGERPRINT.contains("emulator") ||
            Build.PRODUCT.contains("sdk_gphone") || Build.PRODUCT.startsWith("sdk") ||
            Build.MODEL.contains("Android SDK built for")

    private const val TAG = "AppTelemetry"
}

/** Debug builds: the events are written to Logcat and never leave the device. */
private class LogcatTelemetrySink : TelemetrySink {
    override fun setCollectionEnabled(enabled: Boolean) = Unit

    override fun clearStoredData() = Unit

    override fun logEvent(name: String, params: Map<String, String>) {
        Log.d(TAG, "event $name $params")
    }

    override fun logScreen(screenName: String, params: Map<String, String>) {
        Log.d(TAG, "screen $screenName class=${analyticsScreenClass(screenName)} $params")
    }

    override fun setUserProperty(name: String, value: String?) {
        Log.d(TAG, "userprop $name=$value")
    }

    override fun recordError(throwable: Throwable, context: String?, params: Map<String, String>) {
        Log.w(TAG, "error context=$context $params", throwable)
    }

    private companion object {
        const val TAG = "AppTelemetry"
    }
}

/** The real destination: Firebase. Every name and value reaching it was cleaned by the [TelemetryGate]. */
private class FirebaseTelemetrySink : TelemetrySink {
    override fun setCollectionEnabled(enabled: Boolean) {
        runCatching {
            analytics()?.setAnalyticsCollectionEnabled(enabled)
            crashlytics()?.setCrashlyticsCollectionEnabled(enabled)
            // A report saved while collection was off must not be sent when the person turns it on later.
            if (!enabled) crashlytics()?.deleteUnsentReports()
        }.onFailure { error -> Log.e(TAG, "Setting collection failed", error) }
    }

    override fun clearStoredData() {
        runCatching { analytics()?.resetAnalyticsData() }
            .onFailure { error -> Log.e(TAG, "Clearing analytics data failed", error) }
    }

    override fun logEvent(name: String, params: Map<String, String>) {
        runCatching { analytics()?.logEvent(name, bundleOf(params)) }
            .onFailure { error -> Log.e(TAG, "Event failed: $name", error) }
    }

    override fun logScreen(screenName: String, params: Map<String, String>) {
        runCatching {
            val bundle = bundleOf(params).apply {
                putString(FirebaseAnalytics.Param.SCREEN_NAME, screenName)
                putString(FirebaseAnalytics.Param.SCREEN_CLASS, analyticsScreenClass(screenName))
            }
            analytics()?.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, bundle)
        }.onFailure { error -> Log.e(TAG, "Screen event failed: $screenName", error) }
    }

    override fun setUserProperty(name: String, value: String?) {
        runCatching { analytics()?.setUserProperty(name, value) }
            .onFailure { error -> Log.e(TAG, "User property failed: $name", error) }
    }

    override fun recordError(throwable: Throwable, context: String?, params: Map<String, String>) {
        runCatching {
            crashlytics()?.let { crash ->
                context?.let { crash.log("context=$it") }
                params.forEach { (key, value) -> crash.setCustomKey(key, value) }
                crash.recordException(throwable)
            }
            logEvent(
                name = "non_fatal_error",
                params = mapOf(
                    "context" to (context ?: "unknown"),
                    "type" to (throwable::class.simpleName ?: "Throwable"),
                ) + params,
            )
        }.onFailure { error -> Log.e(TAG, "Error event failed", error) }
    }

    private fun bundleOf(params: Map<String, String>): Bundle = Bundle().apply {
        params.forEach { (key, value) -> putString(key, value) }
    }

    private fun analytics(): FirebaseAnalytics? =
        runCatching { FirebaseAnalytics.getInstance(AndroidContextHolder.context) }.getOrNull()

    private fun crashlytics(): FirebaseCrashlytics? =
        runCatching { FirebaseCrashlytics.getInstance() }.getOrNull()

    private companion object {
        const val TAG = "AppTelemetry"
    }
}
