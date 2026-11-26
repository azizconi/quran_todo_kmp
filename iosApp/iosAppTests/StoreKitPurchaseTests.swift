import StoreKit
import StoreKitTest
import XCTest
@testable import Quran_Hifz

/// Purchase, restore and "lifetime while subscribed" against the local StoreKit Configuration file (`iosApp/QuranHifz.storekit`),
/// through `SKTestSession`: no network, no App Store account, no RevenueCat key.
@MainActor
final class StoreKitPurchaseTests: XCTestCase {
    private var session: SKTestSession!

    private static let configURL = URL(fileURLWithPath: #filePath)
        .deletingLastPathComponent().deletingLastPathComponent().appendingPathComponent("QuranHifz.storekit")

    override func setUp() async throws {
        // A writable copy: the session saves into the configuration it was given.
        let copy = FileManager.default.temporaryDirectory.appendingPathComponent("QuranHifz-\(UUID().uuidString).storekit")
        try FileManager.default.copyItem(at: Self.configURL, to: copy)
        session = try SKTestSession(contentsOf: copy)
        session.resetToDefaultState()
        session.clearTransactions()
        session.disableDialogs = true
        session.askToBuyEnabled = false
        // `xcodebuild` on a headless simulator can lack the StoreKit test server (SKTestSession then logs SKInternalErrorDomain 3 and
        // the catalogue stays empty). In Xcode (Cmd+U) it is there. Say so instead of failing on an environment problem.
        let probe = try await Product.products(for: [HifzPlusIDs.annual])
        try XCTSkipIf(probe.isEmpty, "StoreKit test server is not available in this environment; run the tests from Xcode")
    }

    override func tearDown() async throws {
        session?.clearTransactions()
        session = nil
    }

    private func buy(_ id: String) async throws {
        let products = try await Product.products(for: [id])
        let product = try XCTUnwrap(products.first, "\(id) is not in the StoreKit configuration")
        let result = try await product.purchase()
        guard case let .success(verification) = result, case let .verified(transaction) = verification else {
            return XCTFail("\(id): purchase did not succeed: \(result)")
        }
        await transaction.finish()
    }

    /// What a restore does on the device: the entitlements are read again from the store. (`AppStore.sync()` itself asks the App
    /// Store over the network and can wait for a sign-in, so it is not called in an offline test; RevenueCat's restore is a call to it.)
    private func restore() async {
        await Task.yield()
    }

    // MARK: Catalogue

    func testConfigurationHasTheFourProductsWithTheAgreedPrices() async throws {
        let ids = [HifzPlusIDs.annual, HifzPlusIDs.monthly, HifzPlusIDs.annualRamadan, HifzPlusIDs.lifetime]
        let products = try await Product.products(for: ids)
        XCTAssertEqual(Set(products.map(\.id)), Set(ids))
        let byID = Dictionary(uniqueKeysWithValues: products.map { ($0.id, $0) })
        XCTAssertEqual(byID[HifzPlusIDs.annual]?.price, 59.99)
        XCTAssertEqual(byID[HifzPlusIDs.monthly]?.price, 9.99)
        XCTAssertEqual(byID[HifzPlusIDs.annualRamadan]?.price, 59.99)
        XCTAssertEqual(byID[HifzPlusIDs.lifetime]?.price, 149.99)
        XCTAssertEqual(byID[HifzPlusIDs.lifetime]?.isFamilyShareable, true)
        XCTAssertEqual(byID[HifzPlusIDs.annual]?.isFamilyShareable, false)

        let trial = try XCTUnwrap(byID[HifzPlusIDs.annual]?.subscription?.introductoryOffer)
        XCTAssertEqual(trial.paymentMode, .freeTrial)
        XCTAssertEqual(PaywallPricing.days(value: trial.period.value, unit: Self.unit(trial.period.unit)), 7)

        let ramadan = try XCTUnwrap(byID[HifzPlusIDs.annualRamadan]?.subscription?.introductoryOffer)
        XCTAssertEqual(ramadan.paymentMode, .payUpFront)
        XCTAssertEqual(ramadan.price, 35.99)
        XCTAssertEqual(ramadan.period.unit, .year)
        XCTAssertNil(byID[HifzPlusIDs.monthly]?.subscription?.introductoryOffer)
    }

    private static func unit(_ unit: Product.SubscriptionPeriod.Unit) -> PaywallPricing.PeriodUnit {
        switch unit {
        case .day: return .day
        case .week: return .week
        case .month: return .month
        case .year: return .year
        @unknown default: return .day
        }
    }

    // MARK: Purchase

    func testNothingOwnedAtTheStart() async {
        let snapshot = await StoreKitEntitlements.snapshot()
        XCTAssertFalse(snapshot.isPlus)
        XCTAssertNil(snapshot.trial)
    }

    func testBuyingTheYearStartsAWeekLongTrial() async throws {
        try await buy(HifzPlusIDs.annual)
        let snapshot = await StoreKitEntitlements.snapshot()
        XCTAssertTrue(snapshot.isPlus)
        XCTAssertTrue(snapshot.hasActiveSubscription)
        XCTAssertFalse(snapshot.ownsLifetime)
        let trial = try XCTUnwrap(snapshot.trial, "a year with an intro free trial must be a trial")
        XCTAssertTrue(trial.willRenew)
        XCTAssertEqual(trial.end.timeIntervalSinceNow, 7 * 86_400, accuracy: 120)
    }

    func testBuyingTheMonthIsNotATrial() async throws {
        try await buy(HifzPlusIDs.monthly)
        let snapshot = await StoreKitEntitlements.snapshot()
        XCTAssertEqual(snapshot.activeSubscriptions, [HifzPlusIDs.monthly])
        XCTAssertNil(snapshot.trial)
    }

    func testTheRamadanYearPaidUpFrontIsNotATrial() async throws {
        try await buy(HifzPlusIDs.annualRamadan)
        let snapshot = await StoreKitEntitlements.snapshot()
        XCTAssertTrue(snapshot.hasActiveSubscription)
        XCTAssertNil(snapshot.trial, "a pay-up-front first year is a paid year, no trial reminder for it")
    }

    func testBuyingLifetimeIsNotASubscription() async throws {
        try await buy(HifzPlusIDs.lifetime)
        let snapshot = await StoreKitEntitlements.snapshot()
        XCTAssertTrue(snapshot.ownsLifetime)
        XCTAssertTrue(snapshot.isPlus)
        XCTAssertFalse(snapshot.hasActiveSubscription)
    }

    // MARK: Restore

    func testRestoreBringsBackWhatWasBought() async throws {
        try await buy(HifzPlusIDs.lifetime)
        try await buy(HifzPlusIDs.monthly)
        // A fresh install asks the App Store to sync; the entitlements are read again from the store.
        await restore()
        let snapshot = await StoreKitEntitlements.snapshot()
        XCTAssertTrue(snapshot.ownsLifetime)
        XCTAssertEqual(snapshot.activeSubscriptions, [HifzPlusIDs.monthly])
    }

    func testRestoreWithNothingBoughtFindsNothing() async throws {
        await restore()
        let snapshot = await StoreKitEntitlements.snapshot()
        XCTAssertFalse(snapshot.isPlus)
    }

    // MARK: Lifetime while subscribed (App Store guideline 3.1.2(b))

    func testLifetimeWhileSubscribedWarnsFirst() async throws {
        try await buy(HifzPlusIDs.monthly)
        let snapshot = await StoreKitEntitlements.snapshot()
        // RevenueCat has not answered yet (offline): the device's own entitlements are enough to warn.
        XCTAssertTrue(LifetimeGuard.shouldWarn(revenueCatSubscribed: false, storeKit: snapshot, forced: false))
        // "Buy anyway" goes through.
        XCTAssertFalse(LifetimeGuard.shouldWarn(revenueCatSubscribed: false, storeKit: snapshot, forced: true))
    }

    func testLifetimeWithoutASubscriptionDoesNotWarn() async {
        let snapshot = await StoreKitEntitlements.snapshot()
        XCTAssertFalse(LifetimeGuard.shouldWarn(revenueCatSubscribed: false, storeKit: snapshot, forced: false))
        // RevenueCat alone can also say "subscribed".
        XCTAssertTrue(LifetimeGuard.shouldWarn(revenueCatSubscribed: true, storeKit: snapshot, forced: false))
    }

    func testLifetimeDoesNotWarnAfterTheSubscriptionExpired() async throws {
        try await buy(HifzPlusIDs.monthly)
        try session.expireSubscription(productIdentifier: HifzPlusIDs.monthly)
        // Let StoreKit publish the expiry.
        try await Task.sleep(nanoseconds: 500_000_000)
        let snapshot = await StoreKitEntitlements.snapshot()
        XCTAssertFalse(snapshot.hasActiveSubscription)
        XCTAssertFalse(LifetimeGuard.shouldWarn(revenueCatSubscribed: false, storeKit: snapshot, forced: false))
    }

    func testBuyingLifetimeAfterConfirmingKeepsBoth() async throws {
        try await buy(HifzPlusIDs.monthly)
        try await buy(HifzPlusIDs.lifetime)
        let snapshot = await StoreKitEntitlements.snapshot()
        XCTAssertTrue(snapshot.ownsLifetime)
        XCTAssertTrue(snapshot.hasActiveSubscription)
    }

    // MARK: Trial reminder

    func testTrialReminderIsScheduledTwoDaysBeforeTheEnd() async throws {
        try await buy(HifzPlusIDs.annual)
        let snapshot = await StoreKitEntitlements.snapshot()
        let center = FakeCenter(status: .granted)
        let date = await TrialReminder.reconcile(snapshot, copy: .en, center: center)
        let fire = try XCTUnwrap(date)
        let end = try XCTUnwrap(snapshot.trial?.end)
        // Two days before the end, moved at most into the daytime of the same day.
        XCTAssertEqual(end.timeIntervalSince(fire), 2 * 86_400, accuracy: 15 * 3600)
        XCTAssertGreaterThan(fire, Date())
        XCTAssertLessThan(fire, end)
        XCTAssertEqual(center.scheduled.map(\.id), [TrialReminder.identifier])
        XCTAssertEqual(center.scheduled.first?.body, TrialReminderCopy.en.body)
        XCTAssertEqual(center.cancelled, [])
    }

    func testTrialReminderIsCancelledWhenTheSubscriptionIsCancelled() async throws {
        try await buy(HifzPlusIDs.annual)
        let transactions = session.allTransactions()
        let id = try XCTUnwrap(transactions.first { $0.productIdentifier == HifzPlusIDs.annual }?.identifier)
        try session.disableAutoRenewForTransaction(identifier: id)
        let snapshot = await StoreKitEntitlements.snapshot()
        XCTAssertEqual(snapshot.trial?.willRenew, false)
        let center = FakeCenter(status: .granted)
        let date = await TrialReminder.reconcile(snapshot, copy: .en, center: center)
        XCTAssertNil(date)
        XCTAssertTrue(center.scheduled.isEmpty)
        XCTAssertEqual(center.cancelled, [TrialReminder.identifier])
    }

    func testTrialReminderIsCancelledWhenTheTrialHasEnded() async throws {
        try await buy(HifzPlusIDs.annual)
        try session.expireSubscription(productIdentifier: HifzPlusIDs.annual)
        try await Task.sleep(nanoseconds: 500_000_000)
        let snapshot = await StoreKitEntitlements.snapshot()
        let center = FakeCenter(status: .granted)
        let date = await TrialReminder.reconcile(snapshot, copy: .en, center: center)
        XCTAssertNil(date)
        XCTAssertEqual(center.cancelled, [TrialReminder.identifier])
    }

    func testNoReminderWithoutATrialOrWithoutPermission() async throws {
        try await buy(HifzPlusIDs.monthly)
        let center = FakeCenter(status: .granted)
        let none = await TrialReminder.reconcile(await StoreKitEntitlements.snapshot(), copy: .en, center: center)
        XCTAssertNil(none)
        XCTAssertTrue(center.scheduled.isEmpty)

        session.clearTransactions()
        try await buy(HifzPlusIDs.annual)
        let denied = FakeCenter(status: .denied)
        let skipped = await TrialReminder.reconcile(await StoreKitEntitlements.snapshot(), copy: .en, center: denied)
        XCTAssertNil(skipped)
        XCTAssertTrue(denied.scheduled.isEmpty)
    }
}

/// Pure rules of the reminder, no StoreKit session needed.
@MainActor
final class TrialReminderTests: XCTestCase {
    private var calendar: Calendar {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: "UTC")!
        return calendar
    }

    private func date(_ day: Int, _ hour: Int) -> Date {
        calendar.date(from: DateComponents(year: 2027, month: 2, day: day, hour: hour))!
    }

    func testTwoDaysBeforeKeepsTheClockWhenItIsDaytime() {
        let fire = TrialReminder.fireDate(trialEnd: date(10, 15), now: date(3, 15), calendar: calendar)
        XCTAssertEqual(fire, date(8, 15))
    }

    func testNightMovesIntoTheDaytimeOfTheSameDay() {
        XCTAssertEqual(TrialReminder.fireDate(trialEnd: date(10, 3), now: date(3, 3), calendar: calendar), date(8, 9))
        XCTAssertEqual(TrialReminder.fireDate(trialEnd: date(10, 23), now: date(3, 23), calendar: calendar), date(8, 20))
    }

    func testNoReminderWhenTheMomentHasPassed() {
        XCTAssertNil(TrialReminder.fireDate(trialEnd: date(10, 15), now: date(9, 12), calendar: calendar))
    }

    func testFiveLanguagesHaveTheirOwnText() {
        let texts = [TrialReminderCopy.en, .ru, .tg, .uz, .tr].map(\.body)
        XCTAssertEqual(Set(texts).count, 5)
        texts.forEach { XCTAssertTrue($0.contains("2")) }
        XCTAssertFalse(texts.joined().lowercased().contains("бесплатно"))
    }
}

private final class FakeCenter: TrialNotificationCenter {
    struct Scheduled { let id: String; let title: String; let body: String; let date: Date }
    var status: NotificationPermission.Status
    var scheduled: [Scheduled] = []
    var cancelled: [String] = []

    init(status: NotificationPermission.Status) { self.status = status }

    func authorization() async -> NotificationPermission.Status { status }
    func requestAuthorization() async -> Bool { status == .granted }
    func schedule(id: String, title: String, body: String, at date: Date) async {
        scheduled.append(.init(id: id, title: title, body: body, date: date))
    }
    func cancel(id: String) async { cancelled.append(id) }
}
