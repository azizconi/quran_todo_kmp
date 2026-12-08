package tj.app.quran_todo.ayahnotif

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.koin.mp.KoinPlatform
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarIdentifierGregorian
import platform.Foundation.NSDateComponents
import platform.Foundation.NSTimeZone
import platform.Foundation.localTimeZone
import platform.Foundation.timeIntervalSinceNow
import platform.UserNotifications.UNCalendarNotificationTrigger
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotification
import platform.UserNotifications.UNNotificationAction
import platform.UserNotifications.UNNotificationActionOptionForeground
import platform.UserNotifications.UNNotificationCategory
import platform.UserNotifications.UNNotificationCategoryOptionCustomDismissAction
import platform.UserNotifications.UNNotificationCategoryOptionHiddenPreviewsShowTitle
import platform.UserNotifications.UNNotificationCategoryOptionNone
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter
import tj.app.quran_todo.common.analytics.AppTelemetry
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LanguageStorage
import tj.app.quran_todo.season.IslamicCalendar
import tj.app.quran_todo.season.SeasonPrefs
import tj.app.quran_todo.ui.platform.iosPrefs
import tj.app.quran_todo.ui.reminder.IosReminderAbsence
import tj.app.quran_todo.ui.reminder.ReminderSurahNames
import tj.app.quran_todo.ui.state.UiPrefs
import kotlin.coroutines.resume

/**
 * The ayah notifications on iOS (plan §4, §7). iOS cannot choose the place when the notification comes, so the next [HORIZON_DAYS] days
 * are planned ahead as one-off local notifications with their text, at most [MAX_ITEMS] and never more than the 64 pending requests of
 * the app leave free (the lesson reminder and the seasons are planned first). The planned places go into the history at once; a planned
 * notification that did not come yet is chosen again at the next planning ([AyahNotifHistory.past]), so the rules hold.
 *
 * Runs after the lesson reminder in `IosReminderPlanner.sync` (the start, every foreground, the background refresh, every change of a
 * switch). Since the app is open when it runs in the foreground, nothing is planned for today then ("the app was opened today").
 *
 * A tap opens `userInfo["url"]` (`quranhifz://reader/S/A?view=translation`: the reader with the translation on that visit) through
 * `NotificationRouter`; the category [CATEGORY] has "Read" and "Share".
 */
@OptIn(ExperimentalForeignApi::class)
object IosAyahNotifPlanner {
    const val HORIZON_DAYS = 28
    const val MAX_ITEMS = 20
    const val ID_PREFIX = "hifz.ayah"
    const val CATEGORY = "hifz.ayah"
    const val THREAD = "hifz.ayah"
    const val ACTION_READ = "hifz.ayah.read"
    const val ACTION_SHARE = "hifz.ayah.share"
    const val KEY_URL = "url"
    const val KEY_SHARE = "share"
    const val KEY_THEME = "ayahTheme"

    private const val PENDING_LIMIT = 64
    private const val PENDING_MARGIN = 2
    private const val MIN_LEAD_SECONDS = 5.0

    val prefs: AyahNotifPrefs by lazy { AyahNotifPrefs(iosPrefs(AyahNotifPrefs.PREFS_NAME)) }

    fun currentLanguage(): AppLanguage = language()

    private fun language(): AppLanguage = LanguageStorage.getSavedLanguage() ?: LanguageStorage.getDeviceLanguage()

    /** The category with "Read" and "Share"; both open the app (the share sheet needs it). */
    fun category(language: AppLanguage = language()): UNNotificationCategory {
        val copy = ayahNotifCopy(language)
        val read = UNNotificationAction.actionWithIdentifier(ACTION_READ, copy.readAction, UNNotificationActionOptionForeground)
        val share = UNNotificationAction.actionWithIdentifier(ACTION_SHARE, copy.shareAction, UNNotificationActionOptionForeground)
        // "Hide the ayah text on the lock screen": the preview body is replaced by a short placeholder and the title stays. The system applies
        // this where previews are hidden (the lock screen, per the person's "Show Previews" setting); the category is read when the
        // notification is shown, so the setting also covers the ones already planned.
        if (prefs.settings.value.hideOnLockScreen) {
            return UNNotificationCategory.categoryWithIdentifier(
                CATEGORY, listOf(read, share), emptyList<String>(), copy.hiddenPlaceholder,
                UNNotificationCategoryOptionHiddenPreviewsShowTitle or UNNotificationCategoryOptionCustomDismissAction,
            )
        }
        return UNNotificationCategory.categoryWithIdentifier(CATEGORY, listOf(read, share), emptyList<String>(), UNNotificationCategoryOptionCustomDismissAction)
    }

    suspend fun plan(center: UNUserNotificationCenter, absence: IosReminderAbsence = IosReminderAbsence()) {
        countDelivered(center)
        val pending = pendingIds(center)
        val mine = pending.filter { it.startsWith(ID_PREFIX) }
        if (mine.isNotEmpty()) center.removePendingNotificationRequestsWithIdentifiers(mine)
        val settings = prefs.settings.value
        if (!settings.enabled || !allowed(center)) return

        val zone = TimeZone.currentSystemDefault()
        val now = Clock.System.now().toLocalDateTime(zone)
        val today = now.date.toEpochDays()
        val nowMinute = now.hour * 60 + now.minute
        val language = language()
        val pool = AyahNotifContent.poolForApp(language)
        val koin = KoinPlatform.getKoin()
        val uiPrefs = koin.get<UiPrefs>()
        val planner = AyahNotifPlanning.planner(
            settings = settings,
            pool = pool,
            seed = prefs.seed(),
            seasonPrefs = runCatching { koin.get<SeasonPrefs>() }.getOrNull(),
            calendar = runCatching { koin.get<IslamicCalendar>() }.getOrNull(),
            lessonReminderMinute = uiPrefs.reminderMinuteOfDay.value.takeIf { uiPrefs.reminderEnabled.value },
            zone = zone,
        )
        val free = PENDING_LIMIT - PENDING_MARGIN - (pending.size - mine.size)
        val history = prefs.history()
        val planned = planner.plan(
            today = today,
            nowMinute = nowMinute,
            openedToday = absence.daysAway(today) == 0,
            history = history,
            horizonDays = HORIZON_DAYS,
            maxItems = minOf(MAX_ITEMS, free),
        )
        val names = ReminderSurahNames(koin.get(), koin.get()).forLanguage(language)
        val calendar = NSCalendar(calendarIdentifier = NSCalendarIdentifierGregorian).also { it.timeZone = NSTimeZone.localTimeZone }
        val added = ArrayList<AyahShown>()
        for (item in planned) {
            val components = componentsOf(calendar, item.epochDay, item.minuteOfDay)
            val date = calendar.dateFromComponents(components) ?: continue
            if (date.timeIntervalSinceNow < MIN_LEAD_SECONDS) continue
            val notice = AyahNotifContent.notice(item.pick, item.text, names(item.pick.surah), language, AyahNotifContent.editionOfApp(language))
            add(center, idOf(item.epochDay), notice, UNCalendarNotificationTrigger.triggerWithDateMatchingComponents(components, repeats = false))
            added += AyahShown(item.epochDay, item.minuteOfDay, item.pick.key, item.pick.theme)
        }
        prefs.setHistory(AyahNotifHistory.past(history, today, nowMinute) + added)
        AppTelemetry.logEvent("ayah_notif_planned", mapOf("count" to added.size.toString()))
    }

    /** "Show an example" of the settings: the next place of the person's order in [seconds], not written into the history. */
    suspend fun scheduleSample(seconds: Int = 3): Boolean {
        val center = UNUserNotificationCenter.currentNotificationCenter()
        if (!allowed(center)) return false
        val language = language()
        val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date.toEpochDays()
        val (pick, text) = AyahNotifPicker(AyahNotifContent.poolForApp(language), prefs.seed()).pick(today, prefs.history(), emptySet()) ?: return false
        val koin = KoinPlatform.getKoin()
        val names = ReminderSurahNames(koin.get(), koin.get()).forLanguage(language)
        val notice = AyahNotifContent.notice(pick, text, names(pick.surah), language, AyahNotifContent.editionOfApp(language))
        add(center, "$ID_PREFIX-sample", notice, UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(seconds.toDouble(), repeats = false))
        return true
    }

    fun idOf(epochDay: Int) = "$ID_PREFIX.$epochDay"

    private fun componentsOf(calendar: NSCalendar, day: Int, minuteOfDay: Int): NSDateComponents {
        val date = LocalDate.fromEpochDays(day)
        return NSDateComponents().also {
            it.calendar = calendar
            it.timeZone = calendar.timeZone
            it.year = date.year.toLong()
            it.month = date.monthNumber.toLong()
            it.day = date.dayOfMonth.toLong()
            it.hour = (minuteOfDay / 60).toLong()
            it.minute = (minuteOfDay % 60).toLong()
        }
    }

    private suspend fun add(
        center: UNUserNotificationCenter,
        id: String,
        notice: AyahNotice,
        trigger: platform.UserNotifications.UNNotificationTrigger,
    ) {
        val content = UNMutableNotificationContent()
        content.setTitle(notice.title)
        content.setBody(notice.body)
        content.setSound(UNNotificationSound.defaultSound)
        content.setThreadIdentifier(THREAD)
        content.setCategoryIdentifier(CATEGORY)
        content.setUserInfo(
            mapOf<Any?, Any?>(KEY_URL to notice.link, KEY_SHARE to notice.shareText, KEY_THEME to notice.pick.theme.analyticsName),
        )
        val request = UNNotificationRequest.requestWithIdentifier(id, content, trigger)
        suspendCancellableCoroutine { continuation ->
            center.addNotificationRequest(request) { _ -> if (continuation.isActive) continuation.resume(Unit) }
        }
    }

    private suspend fun pendingIds(center: UNUserNotificationCenter): List<String> = suspendCancellableCoroutine { continuation ->
        center.getPendingNotificationRequestsWithCompletionHandler { requests ->
            val ids = (requests ?: emptyList<Any?>()).mapNotNull { (it as? UNNotificationRequest)?.identifier }
            if (continuation.isActive) continuation.resume(ids)
        }
    }

    /** Analytics "shown": iOS does not wake the app when a local notification comes, so the delivered ones are counted at the next planning. */
    private suspend fun countDelivered(center: UNUserNotificationCenter) {
        val delivered = suspendCancellableCoroutine<List<Pair<Int, String?>>> { continuation ->
            center.getDeliveredNotificationsWithCompletionHandler { list ->
                val found = (list ?: emptyList<Any?>()).mapNotNull { it as? UNNotification }.mapNotNull { notification ->
                    val request = notification.request
                    val day = request.identifier.removePrefix("$ID_PREFIX.").takeIf { request.identifier.startsWith("$ID_PREFIX.") }
                        ?.toIntOrNull() ?: return@mapNotNull null
                    day to (request.content.userInfo[KEY_THEME] as? String)
                }
                if (continuation.isActive) continuation.resume(found)
            }
        }
        val since = prefs.deliveredCountedUntil
        val fresh = delivered.filter { it.first > since }
        fresh.forEach { (_, theme) -> AyahNotifAnalytics.themeOf(theme)?.let(AyahNotifAnalytics::shown) }
        fresh.maxOfOrNull { it.first }?.let { prefs.deliveredCountedUntil = it }
    }

    /** Authorized (2), provisional (3) or ephemeral (4). The settings ask for the permission when the switch is turned on. */
    private suspend fun allowed(center: UNUserNotificationCenter): Boolean {
        val status = suspendCancellableCoroutine { continuation ->
            center.getNotificationSettingsWithCompletionHandler { settings ->
                if (continuation.isActive) continuation.resume(settings?.authorizationStatus ?: 0L)
            }
        }
        return status >= 2L
    }
}
