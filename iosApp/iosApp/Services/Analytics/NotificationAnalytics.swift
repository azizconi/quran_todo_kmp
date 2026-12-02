import ComposeApp
import Foundation
import UserNotifications

/// Notification analytics (ANALYTICS_FULL_PLAN.md): `notification_shown`, `notification_opened{action}`, `notification_dismissed`, each
/// with a fixed `kind` word: `lesson`, `reading` (`ReminderKind.analyticsName`), `ayah`, `trial`, `season`.
///
/// iOS does not wake the app when a local notification is delivered in the background, so "shown" is counted three ways, each at
/// most once per delivery: `willPresent` (app open), the delivered list read at every foreground, and a response (opened or
/// swiped away) for a notification that was never counted.
enum NotificationAnalytics {
    static let trialKind = "trial"
    private static let loggedKey = "analytics.notification.shownIds"
    private static let cap = 200
    private static let lock = NSLock()

    /// The fixed kind of a request: `userInfo["kind"]` when it is set, else the identifier / category prefix.
    static func kind(of request: UNNotificationRequest) -> String {
        let content = request.content
        if let raw = content.userInfo["kind"] as? String, !raw.isEmpty {
            return raw.hasPrefix("season") ? "season" : raw
        }
        let id = request.identifier
        let category = content.categoryIdentifier
        if id.hasPrefix(IosAyahNotifPlanner.shared.ID_PREFIX) || category == IosAyahNotifPlanner.shared.CATEGORY { return "ayah" }
        if id.hasPrefix("hifz.season") || category == "hifz.season" { return "season" }
        if id.hasPrefix(TrialReminder.identifier) || category == "hifz.trial" { return trialKind }
        if id.hasPrefix("hifz.reminder") || id == "daily_hifz_reminder" || category == "hifz.lesson" { return "lesson" }
        return "other"
    }

    /// Counts the notification as shown unless it already was.
    static func logShown(_ notification: UNNotification) {
        let request = notification.request
        // The date is part of the key: a snoozed reminder reuses its identifier.
        let key = "\(request.identifier)@\(Int(notification.date.timeIntervalSince1970))"
        guard markLogged(key) else { return }
        NotificationTelemetry.shared.shown(kind: kind(of: request))
    }

    static func logResponse(_ response: UNNotificationResponse) {
        logShown(response.notification)
        let kind = kind(of: response.notification.request)
        switch response.actionIdentifier {
        case UNNotificationDismissActionIdentifier:
            NotificationTelemetry.shared.dismissed(kind: kind)
        case UNNotificationDefaultActionIdentifier:
            NotificationTelemetry.shared.opened(kind: kind, action: "open")
        default:
            NotificationTelemetry.shared.opened(kind: kind, action: actionName(response.actionIdentifier))
        }
    }

    /// The notifications that came while the app was in the background (called at every foreground).
    static func countDelivered() {
        UNUserNotificationCenter.current().getDeliveredNotifications { list in
            for notification in list { logShown(notification) }
        }
    }

    /// `hifz.ayah.read` -> `read`, `hifz.reminder.snooze` -> `snooze`: a fixed word of the button.
    private static func actionName(_ id: String) -> String {
        let last = id.split(separator: ".").last.map(String.init) ?? id
        return last.isEmpty ? "action" : last
    }

    /// True the first time a key is seen; the keys are kept in `UserDefaults` (at most `cap`, the oldest dropped).
    private static func markLogged(_ key: String) -> Bool {
        lock.lock(); defer { lock.unlock() }
        let defaults = UserDefaults.standard
        var ids = defaults.stringArray(forKey: loggedKey) ?? []
        if ids.contains(key) { return false }
        ids.append(key)
        if ids.count > cap { ids.removeFirst(ids.count - cap) }
        defaults.set(ids, forKey: loggedKey)
        return true
    }
}
