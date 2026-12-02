package tj.app.quran_todo.ui.reminder

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.datetime.LocalDate
import org.koin.mp.KoinPlatform
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarIdentifierGregorian
import platform.Foundation.NSDateComponents
import platform.Foundation.NSTimeZone
import platform.Foundation.localTimeZone
import platform.Foundation.timeIntervalSinceNow
import platform.UserNotifications.UNCalendarNotificationTrigger
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNUserNotificationCenter
import tj.app.quran_todo.common.analytics.AppTelemetry
import tj.app.quran_todo.common.i18n.LanguageStorage
import tj.app.quran_todo.hifz.EpochDays
import tj.app.quran_todo.season.IslamicCalendar
import tj.app.quran_todo.season.SeasonNotice
import tj.app.quran_todo.season.SeasonNotifications
import tj.app.quran_todo.season.SeasonPrefs
import tj.app.quran_todo.ui.i18n.seasonUiCopy
import kotlin.coroutines.resume

/**
 * The seasonal notifications on iOS (package J): the next [HORIZON_DAYS] days of [SeasonNotifications.plan] as one-off local
 * notifications, at most [MAX_NOTICES] (iOS keeps 64 pending requests per app and the lesson reminder uses about 15). It runs from
 * [IosReminderPlanner.sync], so the start, every foreground and every change of a switch plan it again; what was planned earlier
 * is taken down first, so the result does not depend on it. It never asks for the permission: the settings screen asks when a switch
 * is turned on, and without the permission nothing is planned.
 */
@OptIn(ExperimentalForeignApi::class)
internal object IosSeasonPlanner {
    const val HORIZON_DAYS = 60
    const val MAX_NOTICES = 40
    const val ID_PREFIX = "hifz.season"
    const val CATEGORY = "hifz.season"
    private const val THREAD = "hifz.season"
    private const val MIN_LEAD_SECONDS = 5.0

    suspend fun plan(center: UNUserNotificationCenter) {
        val koin = KoinPlatform.getKoin()
        removePlanned(center)
        if (!allowed(center)) return
        val enabled = koin.get<SeasonPrefs>().notify.value
        val today = EpochDays.now()
        val notices = SeasonNotifications.plan(today, HORIZON_DAYS, enabled, koin.get<IslamicCalendar>())
        val language = LanguageStorage.getSavedLanguage() ?: LanguageStorage.getDeviceLanguage()
        val copy = seasonUiCopy(language)
        val calendar = NSCalendar(calendarIdentifier = NSCalendarIdentifierGregorian).also { it.timeZone = NSTimeZone.localTimeZone }
        var planned = 0
        for (notice in notices) {
            if (planned >= MAX_NOTICES) break
            val components = componentsOf(calendar, notice)
            val date = calendar.dateFromComponents(components) ?: continue
            if (date.timeIntervalSinceNow < MIN_LEAD_SECONDS) continue
            val content = UNMutableNotificationContent()
            content.setTitle(copy.noticeTitle(notice.topic, notice.number))
            content.setBody(copy.noticeBody(notice.topic, notice.number))
            content.setSound(UNNotificationSound.defaultSound)
            content.setThreadIdentifier(THREAD)
            content.setCategoryIdentifier(CATEGORY)
            content.setUserInfo(mapOf<Any?, Any?>("url" to notice.link.url, "kind" to "season_${notice.topic.analyticsName}"))
            val trigger = UNCalendarNotificationTrigger.triggerWithDateMatchingComponents(components, repeats = false)
            val request = UNNotificationRequest.requestWithIdentifier("$ID_PREFIX.${notice.id}", content, trigger)
            suspendCancellableCoroutine { continuation ->
                center.addNotificationRequest(request) { _ -> if (continuation.isActive) continuation.resume(Unit) }
            }
            planned++
        }
        AppTelemetry.logEvent("season_notices_planned", mapOf("count" to planned.toString()))
    }

    private fun componentsOf(calendar: NSCalendar, notice: SeasonNotice): NSDateComponents {
        val date = LocalDate.fromEpochDays(notice.epochDay)
        return NSDateComponents().also {
            it.calendar = calendar
            it.timeZone = calendar.timeZone
            it.year = date.year.toLong()
            it.month = date.monthNumber.toLong()
            it.day = date.dayOfMonth.toLong()
            it.hour = (notice.minuteOfDay / 60).toLong()
            it.minute = (notice.minuteOfDay % 60).toLong()
        }
    }

    private suspend fun removePlanned(center: UNUserNotificationCenter) {
        val ids = suspendCancellableCoroutine<List<String>> { continuation ->
            center.getPendingNotificationRequestsWithCompletionHandler { requests ->
                val found = (requests ?: emptyList<Any?>()).mapNotNull { (it as? UNNotificationRequest)?.identifier }
                    .filter { it.startsWith(ID_PREFIX) }
                if (continuation.isActive) continuation.resume(found)
            }
        }
        if (ids.isNotEmpty()) center.removePendingNotificationRequestsWithIdentifiers(ids)
    }

    /** Authorized (2), provisional (3) or ephemeral (4); not determined and denied plan nothing. */
    private suspend fun allowed(center: UNUserNotificationCenter): Boolean {
        val status = suspendCancellableCoroutine { continuation ->
            center.getNotificationSettingsWithCompletionHandler { settings ->
                if (continuation.isActive) continuation.resume(settings?.authorizationStatus ?: 0L)
            }
        }
        return status >= 2L
    }
}
