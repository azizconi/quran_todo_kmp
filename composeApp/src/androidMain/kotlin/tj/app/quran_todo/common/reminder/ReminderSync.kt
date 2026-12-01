package tj.app.quran_todo.common.reminder

import android.content.Context
import tj.app.quran_todo.ayahnotif.AyahNotifSync
import tj.app.quran_todo.common.analytics.AppTelemetry
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.state.readReminder

/**
 * Brings the alarms in line with the stored reminder settings (`UiPrefs.reminderEnabled` / `reminderMinuteOfDay`). It is the single
 * entry point of the scheduling and can be called from anywhere and as often as needed: the app at start, the settings when the
 * person changes something, and [ReminderSystemReceiver] after a boot, an app update, or a clock, zone or language change.
 *
 * - On: the channel exists, the daily alarm is planned for the next reminder time.
 * - Off: both alarms (daily and snooze) are cancelled.
 *
 * The result does not depend on what was planned before, so a repeated call is harmless.
 */
internal object ReminderSync {
    fun sync(context: Context) {
        // The lesson part may fail (a broken store, a channel); the seasons and the ayahs below must still be planned.
        try {
            val settings = UiPrefs.readReminder(context)
            ReminderAlarms.cancelLegacy(context)
            if (settings.enabled) {
                ReminderChannel.ensure(context)
                ReminderAlarms.scheduleDaily(context, settings.minuteOfDay, days = settings.days)
            } else {
                ReminderAlarms.cancelDaily(context)
                ReminderAlarms.cancelSnooze(context)
            }
        } catch (error: Exception) {
            AppTelemetry.logError(throwable = error, context = "reminder_sync_failed")
        }
        // The seasonal notifications have their own switches and their own alarm (package J).
        SeasonSync.sync(context)
        // The ayah notifications too: their own switch and their own alarm (docs/redesign/AYAH_NOTIFICATIONS_PLAN.md).
        AyahNotifSync.sync(context)
    }
}
