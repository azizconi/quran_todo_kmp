package tj.app.quran_todo.common.reminder

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import org.koin.mp.KoinPlatform
import tj.app.quran_todo.shared.R
import tj.app.quran_todo.common.analytics.AppTelemetry
import tj.app.quran_todo.hifz.EpochDays
import tj.app.quran_todo.season.SeasonLink
import tj.app.quran_todo.season.SeasonNotice
import tj.app.quran_todo.season.SeasonNoticeTopic
import tj.app.quran_todo.season.SeasonNotifications
import tj.app.quran_todo.season.SeasonPrefs
import tj.app.quran_todo.season.IslamicCalendar
import tj.app.quran_todo.ui.i18n.seasonUiCopy
import tj.app.quran_todo.ui.reminder.ReminderLink
import tj.app.quran_todo.ui.reminder.ReminderTarget
import java.time.LocalDate
import java.time.ZoneId

/**
 * The seasonal notifications of Android (package J): Ramadan, Dhul Hijjah, Muharram, Fridays. They are local only. One alarm at a time:
 * [sync] plans the next notice of [SeasonNotifications.plan] (at most [HORIZON_DAYS] days ahead); when it fires [SeasonReceiver] posts it and
 * calls [sync] again for the next one. [ReminderSync.sync] calls this too, so the app start, a reboot, an update and a clock or zone change
 * plan it again. The result does not depend on what was planned before.
 */
internal object SeasonSync {
    const val ACTION_FIRE = "tj.app.quran_todo.season.FIRE"
    const val EXTRA_TOPIC = "tj.app.quran_todo.season.TOPIC"
    const val EXTRA_NUMBER = "tj.app.quran_todo.season.NUMBER"
    const val EXTRA_LINK = "tj.app.quran_todo.season.LINK"
    const val HORIZON_DAYS = 60
    private const val REQUEST_FIRE = 9301
    private const val REQUEST_FIRE_WINDOW = 9302
    const val EXTRA_PLANNED_AT = "tj.app.quran_todo.season.PLANNED_AT"
    private const val WINDOW_MILLIS = 10L * 60L * 1000L
    private const val STATE_PREFS = "season_alarm_state"
    private const val KEY_LAST_CLAIMED = "last_claimed_planned_at"
    private const val NOTIFICATION_BASE = 9310
    private const val CHANNEL_ID = "season_reminder"
    private const val MIN_LEAD_MILLIS = 5_000L
    private const val ACCENT = 0xFF0E6B52.toInt()

    /** Plans the next notice, or cancels the alarm when none is due. Never throws: the reminder of the lesson must not depend on it. */
    fun sync(context: Context, nowMillis: Long = System.currentTimeMillis(), zone: ZoneId = ZoneId.systemDefault()) {
        try {
            val koin = KoinPlatform.getKoin()
            val enabled = koin.get<SeasonPrefs>().notify.value
            val today = EpochDays.ofMillis(nowMillis, kotlinx.datetime.TimeZone.of(zone.id))
            val next = SeasonNotifications.plan(today, HORIZON_DAYS, enabled, koin.get<IslamicCalendar>())
                .map { it to triggerMillis(it, zone) }
                .filter { it.second > nowMillis + MIN_LEAD_MILLIS }
                .minByOrNull { it.second }
            if (next == null) cancel(context) else schedule(context, next.first, next.second)
        } catch (error: Exception) {
            AppTelemetry.logError(throwable = error, context = "season_sync_failed")
        }
    }

    /** The wall-clock time of the notice in [zone] (like `ReminderTime`): on a day the clocks change the notice still comes at its hour. */
    fun triggerMillis(notice: SeasonNotice, zone: ZoneId): Long {
        val minute = notice.minuteOfDay.coerceIn(0, 24 * 60 - 1)
        return LocalDate.ofEpochDay(notice.epochDay.toLong()).atTime(minute / 60, minute % 60).atZone(zone).toInstant().toEpochMilli()
    }

    private fun pending(context: Context, request: Int, notice: SeasonNotice?, plannedAt: Long?, flags: Int): PendingIntent? {
        val intent = Intent(context, SeasonReceiver::class.java).setAction(ACTION_FIRE)
        if (notice != null) {
            intent.putExtra(EXTRA_TOPIC, notice.topic.name).putExtra(EXTRA_NUMBER, notice.number).putExtra(EXTRA_LINK, notice.link.name)
        }
        if (plannedAt != null) intent.putExtra(EXTRA_PLANNED_AT, plannedAt)
        return PendingIntent.getBroadcast(context, request, intent, flags or PendingIntent.FLAG_IMMUTABLE)
    }

    /** Two copies of the same moment, the first to arrive is taken ([claim]), like the lesson reminder (`ReminderAlarms`). */
    private fun schedule(context: Context, notice: SeasonNotice, atMillis: Long) {
        val alarms = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val window = pending(context, REQUEST_FIRE_WINDOW, notice, atMillis, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
        val idle = pending(context, REQUEST_FIRE, notice, atMillis, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
        alarms.setWindow(AlarmManager.RTC_WAKEUP, atMillis, WINDOW_MILLIS, window)
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, idle)
    }

    private fun cancel(context: Context) {
        val alarms = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        listOf(REQUEST_FIRE, REQUEST_FIRE_WINDOW).forEach { request ->
            val intent = pending(context, request, null, null, PendingIntent.FLAG_NO_CREATE) ?: return@forEach
            alarms.cancel(intent)
            intent.cancel()
        }
    }

    /** True for the first of the two copies of an alarm; written at once (`commit`), the process may end right after. */
    fun claim(context: Context, intent: Intent): Boolean {
        val planned = intent.getLongExtra(EXTRA_PLANNED_AT, 0L)
        if (planned == 0L) return true
        val prefs = context.getSharedPreferences(STATE_PREFS, Context.MODE_PRIVATE)
        if (planned == prefs.getLong(KEY_LAST_CLAIMED, 0L)) return false
        prefs.edit().putLong(KEY_LAST_CLAIMED, planned).commit()
        return true
    }

    /** Posts the notice of a fired alarm, when notifications are allowed. */
    fun show(context: Context, topic: SeasonNoticeTopic, number: Int, link: SeasonLink) {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return
        val copy = seasonUiCopy(ReminderChannel.currentLanguage())
        ensureChannel(context, copy.channelName, copy.channelDescription)
        val target = when (link) {
            SeasonLink.RAMADAN -> ReminderTarget.Ramadan
            SeasonLink.NIGHTS -> ReminderTarget.RamadanNights
            SeasonLink.SEASON -> ReminderTarget.Season
        }
        val open = PendingIntent.getActivity(
            context, REQUEST_FIRE, ReminderLink.intentFor(context, target, notificationKind = "season"), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val body = copy.noticeBody(topic, number)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_quran)
            .setColor(ACCENT)
            .setContentTitle(copy.noticeTitle(topic, number))
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(open)
            .setDeleteIntent(tj.app.quran_todo.common.analytics.NotificationDismissReceiver.deleteIntent(context, "season", NOTIFICATION_BASE + 50))
            .build()
        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_BASE + topic.ordinal, notification)
            tj.app.quran_todo.common.analytics.NotificationTelemetry.shown("season")
            AppTelemetry.logEvent("season_notice_shown", mapOf("topic" to topic.analyticsName))
        } catch (_: SecurityException) {
            // The permission was taken back between the check and the post.
        }
    }

    private fun ensureChannel(context: Context, name: String, description: String) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, name, NotificationManager.IMPORTANCE_DEFAULT).apply { this.description = description },
        )
    }
}
