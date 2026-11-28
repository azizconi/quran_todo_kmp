package tj.app.quran_todo.ayahnotif

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import tj.app.quran_todo.common.analytics.AppTelemetry

/**
 * The alarm of an ayah notification ([AyahNotifSync]): shows the ayah when it is still due, then plans the next one. Not exported, no
 * intent filter: only our own `PendingIntent` reaches it.
 */
class AyahNotifReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != AyahNotifSync.ACTION_FIRE) return
        val app = context.applicationContext
        if (!AyahNotifSync.claim(app, intent)) return
        val day = intent.getIntExtra(AyahNotifSync.EXTRA_DAY, Int.MIN_VALUE)
        val minute = intent.getIntExtra(AyahNotifSync.EXTRA_MINUTE, -1)
        val pending = goAsync()
        scope.launch {
            try {
                withTimeout(SHOW_TIMEOUT_MILLIS) { AyahNotifNotifier.showDue(app, day, minute) }
            } catch (error: Exception) {
                AppTelemetry.logError(throwable = error, context = "ayah_notif_failed")
            } finally {
                AyahNotifSync.sync(app)
                pending.finish()
            }
        }
    }

    private companion object {
        const val SHOW_TIMEOUT_MILLIS = 8_000L
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }
}
