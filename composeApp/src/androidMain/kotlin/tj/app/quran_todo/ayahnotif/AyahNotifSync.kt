package tj.app.quran_todo.ayahnotif

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import tj.app.quran_todo.common.analytics.AppTelemetry
import tj.app.quran_todo.common.reminder.ReminderAbsenceStore
import tj.app.quran_todo.hifz.EpochDays

/**
 * The alarm of the next ayah notification (plan §4, §7). One alarm at a time, for the first slot of [AyahNotifPlanner.dueSlots]; the place
 * is chosen only when it fires ([AyahNotifReceiver]), from the history of that moment. Set twice like the lesson reminder
 * (`ReminderAlarms`): `setWindow` (on time while the phone is awake) and `setAndAllowWhileIdle` (comes in Doze), no exact-alarm permission;
 * the first copy to arrive is taken ([claim]).
 *
 * [sync] is the single entry point: `ReminderSync.sync` calls it, so the app start, a reboot, an update and a clock, zone or language
 * change plan it again, and the settings call it when the person changes something. The result does not depend on what was planned
 * before. Never throws: the lesson reminder must not depend on it.
 */
internal object AyahNotifSync {
    const val ACTION_FIRE = "tj.app.quran_todo.ayahnotif.FIRE"
    const val EXTRA_PLANNED_AT = "tj.app.quran_todo.ayahnotif.PLANNED_AT"
    const val EXTRA_DAY = "tj.app.quran_todo.ayahnotif.DAY"
    const val EXTRA_MINUTE = "tj.app.quran_todo.ayahnotif.MINUTE"

    const val HORIZON_DAYS = 14
    private const val WINDOW_MILLIS = 10L * 60L * 1000L
    private const val REQUEST_IDLE = 9401
    private const val REQUEST_WINDOW = 9402
    private const val STATE_PREFS = "ayah_notif_alarm"
    private const val KEY_LAST_CLAIMED = "last_claimed_planned_at"

    fun sync(context: Context, nowMillis: Long = System.currentTimeMillis(), zone: ZoneId = ZoneId.systemDefault()) {
        try {
            val app = context.applicationContext
            if (!AyahNotifAndroid.prefs(app).settings.value.enabled) {
                cancel(app)
                return
            }
            val now = Instant.ofEpochMilli(nowMillis).atZone(zone)
            val today = now.toLocalDate().toEpochDay().toInt()
            val nowMinute = now.hour * 60 + now.minute
            val opened = ReminderAbsenceStore.daysAway(app, today) == 0
            val slot = AyahNotifAndroid.planner(app).dueSlots(today, nowMinute, opened, HORIZON_DAYS, maxItems = 1).firstOrNull()
            if (slot == null) cancel(app) else schedule(app, slot.first, slot.second, millisOf(slot.first, slot.second, zone))
        } catch (error: Exception) {
            AppTelemetry.logError(throwable = error, context = "ayah_notif_sync_failed")
        }
    }

    /** The wall-clock time in [zone] (like `ReminderTime`), not "midnight plus minutes": on a day the clocks change it is still the right hour. */
    fun millisOf(epochDay: Int, minuteOfDay: Int, zone: ZoneId): Long {
        val minute = minuteOfDay.coerceIn(0, 24 * 60 - 1)
        return LocalDate.ofEpochDay(epochDay.toLong()).atTime(minute / 60, minute % 60).atZone(zone).toInstant().toEpochMilli()
    }

    /** True for the first of the two copies of an alarm; written at once (`commit`), the process may end right after. */
    fun claim(context: Context, intent: Intent): Boolean {
        val planned = intent.getLongExtra(EXTRA_PLANNED_AT, 0L)
        val prefs = context.getSharedPreferences(STATE_PREFS, Context.MODE_PRIVATE)
        if (planned != 0L && planned == prefs.getLong(KEY_LAST_CLAIMED, 0L)) return false
        if (planned != 0L) prefs.edit().putLong(KEY_LAST_CLAIMED, planned).commit()
        return true
    }

    private fun intentFor(context: Context) = Intent(context, AyahNotifReceiver::class.java).setAction(ACTION_FIRE)

    private fun schedule(context: Context, day: Int, minute: Int, atMillis: Long) {
        val alarms = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        fun pending(request: Int) = PendingIntent.getBroadcast(
            context,
            request,
            intentFor(context).putExtra(EXTRA_PLANNED_AT, atMillis).putExtra(EXTRA_DAY, day).putExtra(EXTRA_MINUTE, minute),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarms.setWindow(AlarmManager.RTC_WAKEUP, atMillis, WINDOW_MILLIS, pending(REQUEST_WINDOW))
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pending(REQUEST_IDLE))
    }

    fun cancel(context: Context) {
        val alarms = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        listOf(REQUEST_IDLE, REQUEST_WINDOW).forEach { request ->
            PendingIntent.getBroadcast(context, request, intentFor(context), PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
                ?.let {
                    alarms.cancel(it)
                    it.cancel()
                }
        }
    }

    /** Today as the epoch day of the phone (the one the history uses). */
    fun today(): Int = EpochDays.now()
}
