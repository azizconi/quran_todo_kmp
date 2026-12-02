import ComposeApp
import Foundation
import UserNotifications

/// Text of the reminder that comes two days before the free trial of Hifz+ ends, in the five app languages (the same table pattern
/// as `HifzPlusCopy`). The paywall promises it ("we will remind you 2 days before the end").
struct TrialReminderCopy: Equatable {
    let title: String
    let body: String

    @MainActor
    static func of(_ language: AppLanguage) -> TrialReminderCopy {
        switch language {
        case .ru: return ru
        case .tg: return tg
        case .uz: return uz
        case .tr: return tr
        default: return en
        }
    }

    static let en = TrialReminderCopy(
        title: "Hifz+",
        body: "Your free trial ends in 2 days. You can cancel anytime in your Apple ID settings.")
    static let ru = TrialReminderCopy(
        title: "Hifz+",
        body: "Пробный период закончится через 2 дня. Подписку можно отменить в настройках Apple ID.")
    static let tg = TrialReminderCopy(
        title: "Hifz+",
        body: "Давраи санҷиш баъд аз 2 рӯз тамом мешавад. Обунаро дар танзимоти Apple ID бекор кардан мумкин аст.")
    static let uz = TrialReminderCopy(
        title: "Hifz+",
        body: "Sinov davri 2 kundan keyin tugaydi. Obunani Apple ID sozlamalarida bekor qilish mumkin.")
    static let tr = TrialReminderCopy(
        title: "Hifz+",
        body: "Deneme süreniz 2 gün sonra bitiyor. Aboneliği Apple Kimliği ayarlarından iptal edebilirsiniz.")
}

/// The part of `UNUserNotificationCenter` the reminder uses, so tests can use a fake.
protocol TrialNotificationCenter {
    func authorization() async -> NotificationPermission.Status
    func requestAuthorization() async -> Bool
    func schedule(id: String, title: String, body: String, at date: Date) async
    func cancel(id: String) async
}

struct SystemTrialNotificationCenter: TrialNotificationCenter {
    func authorization() async -> NotificationPermission.Status { await NotificationPermission.status() }
    func requestAuthorization() async -> Bool { await NotificationPermission.request() }

    func schedule(id: String, title: String, body: String, at date: Date) async {
        let content = UNMutableNotificationContent()
        content.title = title
        content.body = body
        content.sound = .default
        // `NotificationAnalytics` reads the kind and the category (registered with `IosReminderPlanner`, which keeps the dismiss callback).
        content.userInfo = ["kind": NotificationAnalytics.trialKind]
        content.categoryIdentifier = "hifz.trial"
        let parts = Calendar.current.dateComponents([.year, .month, .day, .hour, .minute], from: date)
        let trigger = UNCalendarNotificationTrigger(dateMatching: parts, repeats: false)
        // The same identifier replaces an earlier request, so scheduling twice never doubles the reminder.
        try? await UNUserNotificationCenter.current().add(UNNotificationRequest(identifier: id, content: content, trigger: trigger))
    }

    func cancel(id: String) async {
        let center = UNUserNotificationCenter.current()
        center.removePendingNotificationRequests(withIdentifiers: [id])
        center.removeDeliveredNotifications(withIdentifiers: [id])
    }
}

/// A local notification two days before a free trial of Hifz+ ends. Scheduled once the trial is confirmed by StoreKit (the end date
/// comes from the transaction), cancelled when the person cancels the subscription, when it ends, or when there is no trial.
enum TrialReminder {
    static let identifier = "tj.app.quran-todo.hifz-plus.trial-ending"
    /// Notifications are switched off for the app: the paywall then asks to turn them on instead of promising a reminder.
    static func remindersDenied(center: TrialNotificationCenter = SystemTrialNotificationCenter()) async -> Bool {
        await center.authorization() == .denied
    }

    /// How long before the end of the trial the reminder comes.
    static let leadTime: TimeInterval = 2 * 86_400

    /// When to remind for a trial that ends at `trialEnd`: two days before, moved into the daytime (09:00-20:00 local) on the same
    /// day so it does not wake anyone. Nil when that moment has already passed (a trial that is almost over gets none).
    static func fireDate(trialEnd: Date, now: Date, calendar: Calendar = .current) -> Date? {
        let target = trialEnd.addingTimeInterval(-leadTime)
        var date = target
        let hour = calendar.component(.hour, from: target)
        if hour < 9 {
            date = calendar.date(bySettingHour: 9, minute: 0, second: 0, of: target) ?? target
        } else if hour >= 20 {
            date = calendar.date(bySettingHour: 20, minute: 0, second: 0, of: target) ?? target
        }
        return date > now.addingTimeInterval(60) ? date : nil
    }

    /// Brings the pending reminder in line with what StoreKit says. Returns the date it scheduled, nil when there is none.
    @discardableResult
    static func reconcile(
        _ snapshot: StoreKitEntitlementSnapshot,
        copy: TrialReminderCopy,
        center: TrialNotificationCenter = SystemTrialNotificationCenter(),
        now: Date = Date(),
        calendar: Calendar = .current
    ) async -> Date? {
        guard let trial = snapshot.trial, trial.willRenew, let date = fireDate(trialEnd: trial.end, now: now, calendar: calendar) else {
            await center.cancel(id: identifier)
            return nil
        }
        switch await center.authorization() {
        case .granted: break
        case .undetermined:
            // The paywall promised the reminder, so asking right after the purchase is in context.
            if !(await center.requestAuthorization()) { return nil }
        case .denied: return nil
        }
        await center.schedule(id: identifier, title: copy.title, body: copy.body, at: date)
        return date
    }
}
