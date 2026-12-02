import Foundation
import StoreKit

/// What the device itself knows about Hifz+ from StoreKit 2, without any server: which Hifz+ products are owned, whether a
/// subscription is running, and whether it is still a free trial. It works offline and against a StoreKit Configuration file
/// (`iosApp/QuranHifz.storekit`), so the purchase flows can be tested without RevenueCat.
///
/// RevenueCat stays the source of truth for the entitlement; this is the local cross-check that the "lifetime while subscribed"
/// guard (App Store guideline 3.1.2(b)) and the trial reminder rely on.
struct StoreKitEntitlementSnapshot: Equatable {
    /// A running free trial: the date it ends and whether the subscription will renew into a paid year (false once cancelled).
    struct Trial: Equatable {
        let end: Date
        let willRenew: Bool
    }

    var ownsLifetime = false
    /// Product ids of auto-renewable Hifz+ subscriptions that are active now.
    var activeSubscriptions: Set<String> = []
    var trial: Trial?

    var hasActiveSubscription: Bool { !activeSubscriptions.isEmpty }
    var isPlus: Bool { ownsLifetime || hasActiveSubscription }
}

enum StoreKitEntitlements {
    static let subscriptionIDs: Set<String> = [HifzPlusIDs.annual, HifzPlusIDs.monthly, HifzPlusIDs.annualRamadan]

    /// A free trial of the yearly plan lasts a week; a paid first period (the pay-up-front Ramadan year) lasts a year. Anything an
    /// introductory transaction does within this many days is a trial.
    static let trialMaxDays = 31

    /// Reads the current entitlements. Unverified transactions are ignored.
    static func snapshot(now: Date = Date()) async -> StoreKitEntitlementSnapshot {
        var result = StoreKitEntitlementSnapshot()
        var trialTransaction: Transaction?
        for await entitlement in Transaction.currentEntitlements {
            guard case let .verified(transaction) = entitlement, transaction.revocationDate == nil else { continue }
            if transaction.productID == HifzPlusIDs.lifetime {
                result.ownsLifetime = true
            } else if subscriptionIDs.contains(transaction.productID) {
                if let end = transaction.expirationDate, end <= now { continue }
                result.activeSubscriptions.insert(transaction.productID)
                if isTrial(transaction) { trialTransaction = transaction }
            }
        }
        if let trialTransaction, let end = trialTransaction.expirationDate {
            result.trial = .init(end: end, willRenew: await willRenew(trialTransaction))
        }
        return result
    }

    /// An introductory-offer transaction that spans a few days is the free trial (a pay-up-front intro spans a whole year).
    static func isTrial(_ transaction: Transaction) -> Bool {
        guard transaction.offerType == .introductory, let end = transaction.expirationDate else { return false }
        return end.timeIntervalSince(transaction.purchaseDate) <= Double(trialMaxDays) * 86_400
    }

    private static func willRenew(_ transaction: Transaction) async -> Bool {
        guard let group = transaction.subscriptionGroupID,
              let statuses = try? await Product.SubscriptionInfo.status(for: group) else { return true }
        for status in statuses {
            guard case let .verified(info) = status.renewalInfo, info.currentProductID == transaction.productID else { continue }
            return info.willAutoRenew
        }
        return true
    }
}

/// The decision behind the Lifetime button when the person already subscribes (guideline 3.1.2(b)): warn first, unless the person
/// confirmed. Either source saying "subscribed" is enough, so it also holds offline.
enum LifetimeGuard {
    static func shouldWarn(revenueCatSubscribed: Bool, storeKit: StoreKitEntitlementSnapshot, forced: Bool) -> Bool {
        !forced && (revenueCatSubscribed || storeKit.hasActiveSubscription)
    }
}
