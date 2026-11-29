package tj.app.quran_todo.common.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import tj.app.quran_todo.ayahnotif.AyahNotifNotifier
import tj.app.quran_todo.common.analytics.AppTelemetry

/**
 * Plans the reminder again after something the alarms do not survive or follow on their own:
 *
 * - `BOOT_COMPLETED`: the system forgets all alarms when the phone restarts.
 * - `MY_PACKAGE_REPLACED`: an update of the app removes its alarms.
 * - `TIME_SET` and `TIMEZONE_CHANGED`: the reminder time is a wall-clock time of the phone, so the moment is computed again.
 * - `LOCALE_CHANGED`: the name of the notification channel follows the language (the one of the app when the person never chose,
 *   otherwise the phone's).
 *
 * Declared with `exported="false"`: these are protected system broadcasts, which the system sends to the receiver whatever its
 * export flag, while no other app can address it.
 */
class ReminderSystemReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val app = context.applicationContext
        val action = intent?.action ?: return
        // Off the main thread (the sync reads settings, the calendar and the prayer times), kept alive with goAsync, cut at a timeout.
        val pending = goAsync()
        scope.launch {
            try {
                withTimeout(WORK_TIMEOUT_MILLIS) { handle(app, action) }
            } catch (_: TimeoutCancellationException) {
                AppTelemetry.logEvent("reminder_system_timeout")
            } catch (error: Exception) {
                AppTelemetry.logError(throwable = error, context = "reminder_system_failed:$action")
            } finally {
                pending.finish()
            }
        }
    }

    private fun handle(app: Context, action: String) {
        when (action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> ReminderSync.sync(app)
            Intent.ACTION_LOCALE_CHANGED -> {
                ReminderChannel.renameIfExists(app)
                AyahNotifNotifier.renameChannelIfExists(app)
            }
        }
    }

    private companion object {
        const val WORK_TIMEOUT_MILLIS = 8_000L
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }
}
