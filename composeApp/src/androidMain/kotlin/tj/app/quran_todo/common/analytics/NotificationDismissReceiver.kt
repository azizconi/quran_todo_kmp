package tj.app.quran_todo.common.analytics

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * The delete intent of every notification of the app: a swipe away or "clear all" becomes `notification_dismissed{kind}`.
 * Not exported; only our own PendingIntents reach it.
 */
class NotificationDismissReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val kind = intent?.getStringExtra(EXTRA_KIND) ?: return
        NotificationTelemetry.dismissed(kind)
    }

    companion object {
        private const val ACTION_DISMISSED = "tj.app.quran_todo.notification.DISMISSED"
        private const val EXTRA_KIND = "tj.app.quran_todo.notification.KIND"

        /** Use as `setDeleteIntent(...)`; [request] must differ between notifications that can be on screen together. */
        fun deleteIntent(context: Context, kind: String, request: Int): PendingIntent =
            PendingIntent.getBroadcast(
                context,
                request,
                Intent(context, NotificationDismissReceiver::class.java).setAction(ACTION_DISMISSED).setPackage(context.packageName)
                    .putExtra(EXTRA_KIND, kind),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
    }
}
