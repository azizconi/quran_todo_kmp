package tj.app.quran_todo.ayahnotif

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import org.koin.mp.KoinPlatform
import java.time.LocalTime
import tj.app.quran_todo.shared.R
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.reminder.ReminderAbsenceStore
import tj.app.quran_todo.ui.reminder.ReminderSurahNames

/**
 * Posts the ayah notification (plan §2, §3): the title "Ash-Sharh · 94:5–6", the bundled translation as the text (`BigTextStyle`: the
 * whole text when expanded, the system shortens it in the collapsed row), "Read" and "Share". A tap and "Read" open the ayah in the reader
 * through [AyahNotifOpenActivity]; "Share" opens the system share sheet with the text and its source.
 */
internal object AyahNotifNotifier {
    const val CHANNEL_ID = "ayah_notif"
    const val NOTIFICATION_ID = 9420

    private const val REQUEST_TAP = 9421
    private const val REQUEST_READ = 9422
    private const val REQUEST_SHARE = 9423
    private const val REQUEST_DISMISS = 9424

    /** An alarm that comes this much later than planned (a phone that was off) shows nothing. */
    private const val LATE_LIMIT_MINUTES = 180

    private const val ACCENT = 0xFF0E6B52.toInt()

    /**
     * Shows the ayah of [plannedDay] at [plannedMinute] when it is still due: the settings are on, it is that day, not quiet and not much
     * later than planned, the app was not opened today, notifications are allowed. The shown place goes into the history.
     */
    suspend fun showDue(context: Context, plannedDay: Int, plannedMinute: Int): Boolean {
        val prefs = AyahNotifAndroid.prefs(context)
        if (!prefs.settings.value.enabled || !AyahNotifAndroid.canPost(context)) return false
        val today = AyahNotifSync.today()
        val now = LocalTime.now().let { it.hour * 60 + it.minute }
        if (plannedDay != today || plannedMinute < 0) return false
        if (AyahNotifSchedule.isQuiet(now) || now - plannedMinute > LATE_LIMIT_MINUTES) return false
        if (ReminderAbsenceStore.daysAway(context, today) == 0) return false
        val language = AyahNotifAndroid.language()
        val history = prefs.history()
        val item = AyahNotifAndroid.planner(context, AyahNotifContent.poolForApp(language), prefs.seed())
            .pickFor(today, plannedMinute, AyahNotifHistory.past(history, today, now)) ?: return false
        post(context, item, language)
        prefs.setHistory(AyahNotifHistory.past(history, today, now) + AyahShown(today, plannedMinute, item.pick.key, item.pick.theme))
        AyahNotifAnalytics.shown(item.pick.theme)
        return true
    }

    /** "Show an example" of the settings: the next place of the person's order now, not written into the history. */
    suspend fun showSample(context: Context): Boolean {
        if (!AyahNotifAndroid.canPost(context)) return false
        val prefs = AyahNotifAndroid.prefs(context)
        val language = AyahNotifAndroid.language()
        val today = AyahNotifSync.today()
        val item = AyahNotifPicker(AyahNotifContent.poolForApp(language), prefs.seed()).pick(today, prefs.history(), emptySet())
            ?.let { PlannedAyah(today, 0, it.first, it.second) } ?: return false
        post(context, item, language)
        return true
    }

    @SuppressLint("MissingPermission") // canPost() checked the permission.
    private suspend fun post(context: Context, item: PlannedAyah, language: AppLanguage) {
        val koin = KoinPlatform.getKoin()
        val names = ReminderSurahNames(koin.get(), koin.get()).forLanguage(language)
        val notice = AyahNotifContent.notice(item.pick, item.text, names(item.pick.surah), language, AyahNotifContent.editionOfApp(language))
        val copy = ayahNotifCopy(language)
        ensureChannel(context, language)
        val theme = item.pick.theme.analyticsName
        val tap = open(context, REQUEST_TAP, notice.link, theme, AyahNotifAnalytics.ACTION_TAP)
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_quran)
            .setColor(ACCENT)
            .setContentTitle(notice.title)
            .setContentText(notice.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(notice.body))
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(tap)
            .setDeleteIntent(tj.app.quran_todo.common.analytics.NotificationDismissReceiver.deleteIntent(context, "ayah", REQUEST_DISMISS))
            .addAction(0, copy.readAction, open(context, REQUEST_READ, notice.link, theme, AyahNotifAnalytics.ACTION_READ))
            .addAction(0, copy.shareAction, share(context, notice.shareText, theme))
        if (AyahNotifAndroid.prefs(context).settings.value.hideOnLockScreen) {
            // "Hide the ayah text on the lock screen": private on a locked screen, whose public version is the title alone.
            val public = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_quran)
                .setColor(ACCENT)
                .setContentTitle(notice.title)
                .setContentText(copy.hiddenPlaceholder)
                .setContentIntent(tap)
                .setAutoCancel(true)
                .build()
            builder.setVisibility(NotificationCompat.VISIBILITY_PRIVATE).setPublicVersion(public)
        }
        val notification = builder.build()
        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            tj.app.quran_todo.common.analytics.NotificationTelemetry.shown("ayah")
        } catch (_: SecurityException) {
            // The permission was taken back between the check and the post.
        }
    }

    private fun open(context: Context, request: Int, link: String, theme: String, how: String): PendingIntent =
        PendingIntent.getActivity(
            context,
            request,
            Intent(context, AyahNotifOpenActivity::class.java)
                .setAction(AyahNotifOpenActivity.ACTION_OPEN)
                .setData(Uri.parse(link))
                .putExtra(AyahNotifOpenActivity.EXTRA_THEME, theme)
                .putExtra(AyahNotifOpenActivity.EXTRA_HOW, how)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun share(context: Context, text: String, theme: String): PendingIntent =
        PendingIntent.getActivity(
            context,
            REQUEST_SHARE,
            Intent(context, AyahNotifOpenActivity::class.java)
                .setAction(AyahNotifOpenActivity.ACTION_SHARE)
                .putExtra(AyahNotifOpenActivity.EXTRA_TEXT, text)
                .putExtra(AyahNotifOpenActivity.EXTRA_THEME, theme)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    /** Creates the channel "Ayahs" or gives it the name of [language]; the importance the person chose stays. */
    fun ensureChannel(context: Context, language: AppLanguage = AyahNotifAndroid.language()) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val copy = ayahNotifCopy(language)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, copy.channelName, NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = copy.channelDescription
            },
        )
    }

    /** The phone's language changed: rename the channel, only when it exists. */
    fun renameChannelIfExists(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) ensureChannel(context)
    }
}
