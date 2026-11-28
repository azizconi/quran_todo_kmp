package tj.app.quran_todo.ayahnotif

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.core.app.NotificationManagerCompat
import tj.app.quran_todo.MainActivity

/**
 * The invisible step between the ayah notification and the app (no window, finishes at once): counts the tap, then opens
 * `quranhifz://reader/S/A` in [MainActivity] (its `handleDeepLink`) or the system share sheet. An activity, not a receiver: Android 12+
 * does not let a receiver start an activity from a notification.
 */
class AyahNotifOpenActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) handle(intent)
        finish()
    }

    private fun handle(intent: Intent?) {
        intent ?: return
        NotificationManagerCompat.from(this).cancel(AyahNotifNotifier.NOTIFICATION_ID)
        val theme = AyahNotifAnalytics.themeOf(intent.getStringExtra(EXTRA_THEME))
        when (intent.action) {
            ACTION_OPEN -> {
                val link = intent.data ?: return
                AyahNotifAnalytics.opened(theme, intent.getStringExtra(EXTRA_HOW) ?: AyahNotifAnalytics.ACTION_TAP)
                startActivity(
                    Intent(Intent.ACTION_VIEW, link, this, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                )
            }
            ACTION_SHARE -> {
                val text = intent.getStringExtra(EXTRA_TEXT) ?: return
                AyahNotifAnalytics.opened(theme, AyahNotifAnalytics.ACTION_SHARE)
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
                startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }

    companion object {
        const val ACTION_OPEN = "tj.app.quran_todo.ayahnotif.OPEN"
        const val ACTION_SHARE = "tj.app.quran_todo.ayahnotif.SHARE"
        const val EXTRA_THEME = "tj.app.quran_todo.ayahnotif.THEME"
        const val EXTRA_HOW = "tj.app.quran_todo.ayahnotif.HOW"
        const val EXTRA_TEXT = "tj.app.quran_todo.ayahnotif.TEXT"
    }
}
