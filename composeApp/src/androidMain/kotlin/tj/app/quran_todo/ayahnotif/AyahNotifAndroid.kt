package tj.app.quran_todo.ayahnotif

import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.datetime.TimeZone
import tj.app.quran_todo.common.analytics.AppTelemetry
import org.koin.mp.KoinPlatform
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.reminder.ReminderChannel
import tj.app.quran_todo.season.IslamicCalendar
import tj.app.quran_todo.season.SeasonPrefs
import tj.app.quran_todo.ui.platform.SharedPreferencesStore
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.state.readReminder

/**
 * The Android side of the ayah notifications in one place: the one [AyahNotifPrefs] of the process (receivers run without the UI and
 * without Koin modules of their own), the language, the planner of the person's settings and whether a notification can be posted.
 */
object AyahNotifAndroid {
    /** For work that must outlive a screen (the settings, the offer): never crashes the app, an error goes to the log. */
    val appScope: CoroutineScope = CoroutineScope(
        SupervisorJob() + Dispatchers.Default + CoroutineExceptionHandler { _, error ->
            AppTelemetry.logError(throwable = error, context = "ayah_notif_scope_failed")
        },
    )

    @Volatile
    private var instance: AyahNotifPrefs? = null

    /** The prefs of the ayah notifications; the same instance for the settings screen and the receivers. */
    fun prefs(context: Context): AyahNotifPrefs = instance ?: synchronized(this) {
        instance ?: AyahNotifPrefs(SharedPreferencesStore(context.applicationContext, AyahNotifPrefs.PREFS_NAME)).also { instance = it }
    }

    internal fun language(): AppLanguage = ReminderChannel.currentLanguage()

    internal fun seasonPrefs(): SeasonPrefs? = runCatching { KoinPlatform.getKoin().get<SeasonPrefs>() }.getOrNull()

    private fun calendar(): IslamicCalendar? = runCatching { KoinPlatform.getKoin().get<IslamicCalendar>() }.getOrNull()

    /** [AyahNotifPlanning.planner] with what this phone knows; [pool] may be empty when only the times are needed. */
    internal fun planner(context: Context, pool: List<Pair<AyahPick, String>> = emptyList(), seed: Long = 0L): AyahNotifPlanner {
        val lesson = UiPrefs.readReminder(context).takeIf { it.enabled }?.minuteOfDay
        return AyahNotifPlanning.planner(
            settings = prefs(context).settings.value,
            pool = pool,
            seed = seed,
            seasonPrefs = seasonPrefs(),
            calendar = calendar(),
            lessonReminderMinute = lesson,
            zone = TimeZone.currentSystemDefault(),
        )
    }

    /** Notifications are allowed for the app and the channel "Ayahs" is not switched off. */
    fun canPost(context: Context): Boolean {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return true
        return manager.getNotificationChannel(AyahNotifNotifier.CHANNEL_ID)?.importance != NotificationManager.IMPORTANCE_NONE
    }
}
