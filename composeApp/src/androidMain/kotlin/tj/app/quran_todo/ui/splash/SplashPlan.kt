package tj.app.quran_todo.ui.splash

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.provider.Settings
import androidx.core.content.pm.PackageInfoCompat
import tj.app.quran_todo.ui.reminder.ReminderLink

/** Which splash «Колоннада» plays on this launch (docs/redesign/splash/SPLASH_COLONNADE.md, "When it shows"). */
enum class SplashVariant(val analyticsName: String, val totalMs: Float) {
    FULL("full", 1750f),
    SHORT("short", 750f),
    STATIC("static", 950f),
}

/**
 * The decision, taken once per process in `MainActivity.onCreate` before the intent's links are consumed:
 * full on the first cold start after install or update, short on any other cold start, nothing on a warm start
 * or when the app was opened from a notification, widget, deep link or shortcut. Reduce Motion gives the static frame.
 */
object SplashPlan {
    private const val PREFS = "qh_splash"
    private const val KEY_FULL_SEEN = "full_seen_version"
    private const val EXTRA_FORCE = "splash"

    private var decided = false
    private var variant: SplashVariant? = null

    fun decide(context: Context, intent: Intent?, coldStart: Boolean) {
        if (decided) return
        decided = true
        if (!coldStart) return
        val debuggable = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        // Debug builds only: `adb shell am start -n tj.app.quran_todo/.MainActivity --es splash full|short`.
        val forced = if (debuggable) intent?.getStringExtra(EXTRA_FORCE) else null
        val reducedMotion = runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
        if (forced == "full" || forced == "short") {
            variant = if (reducedMotion) SplashVariant.STATIC else if (forced == "full") SplashVariant.FULL else SplashVariant.SHORT
            return
        }
        if (openedFromElsewhere(intent)) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val version = runCatching {
            PackageInfoCompat.getLongVersionCode(context.packageManager.getPackageInfo(context.packageName, 0))
        }.getOrDefault(0L)
        val full = prefs.getLong(KEY_FULL_SEEN, -1L) != version
        if (full) prefs.edit().putLong(KEY_FULL_SEEN, version).apply()
        variant = when {
            reducedMotion -> SplashVariant.STATIC
            full -> SplashVariant.FULL
            else -> SplashVariant.SHORT
        }
    }

    /** Takes the decision (once): the overlay calls this when it first composes. */
    fun take(): SplashVariant? = variant.also { variant = null }

    private fun openedFromElsewhere(intent: Intent?): Boolean {
        if (intent == null) return false
        if (intent.data != null) return true
        if (intent.action != null && intent.action != Intent.ACTION_MAIN) return true
        return ReminderLink.targetFrom(intent) != null ||
            ReminderLink.sourceFrom(intent) != null ||
            ReminderLink.notificationKindFrom(intent) != null
    }
}
