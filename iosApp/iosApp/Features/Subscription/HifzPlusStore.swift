import ComposeApp
import Foundation
import Observation
import RevenueCat
import UIKit

/// Store identifiers (App Store Connect / RevenueCat, see docs/redesign/ASC_SETUP.md).
enum HifzPlusIDs {
    static let annual = "hifz_plus_annual"
    static let monthly = "hifz_plus_monthly"
    static let annualRamadan = "annual_ramadan"
    static let lifetime = "hifz_plus_lifetime"
    /// Custom package of the `ramadan` offering that holds `hifz_plus_annual`: the year with the free trial.
    static let trialPackage = "annual_trial"
    /// Promotional offer of `hifz_plus_annual` for people who already used the trial.
    static let returningOffer = "ramadan_returning"
    /// Offering metadata flag that asks for the returning offer.
    static let returningMetadataKey = "returning_offer"
}

/// The plans of Hifz+. `trialYear` is the year with the free trial, shown under the discounted year in the Ramadan offering.
enum PlanKind: String, CaseIterable, Identifiable {
    case year, trialYear, month, lifetime
    var isYearly: Bool { self == .year || self == .trialYear }
    var id: String { rawValue }
}

/// One plan as the paywall draws it. Everything comes from the store; nothing is invented here.
struct PlanOffer: Equatable, Identifiable {
    let kind: PlanKind
    let price: Decimal
    let currencyCode: String
    /// The full price as the store formats it.
    let priceText: String
    /// "$4.99" for the yearly plan: its monthly share.
    let perMonthText: String?
    /// The introductory offer the person can still get (a free trial or a pay-up-front first period), from the store.
    let intro: Intro?
    /// The price after the introductory period (the product's own price). Equals `price` when there is no pay-up-front intro.
    let renewalPrice: Decimal
    let renewalPriceText: String
    var id: PlanKind { kind }

    enum Intro: Equatable {
        case freeTrial(days: Int)
        case payUpFront
    }

    /// Length of the free trial in days; nil for no intro or a pay-up-front one.
    var trialDays: Int? {
        if case let .freeTrial(days) = intro { return days }
        return nil
    }

    var isPayUpFront: Bool { intro == .payUpFront }
}

/// What the paywall shows right now: the plans, and in the Ramadan variant the regular yearly price to cross out.
struct PaywallOffers: Equatable {
    var year: PlanOffer?
    var trialYear: PlanOffer?
    var month: PlanOffer?
    var lifetime: PlanOffer?
    var isRamadan = false

    func offer(_ kind: PlanKind) -> PlanOffer? {
        switch kind {
        case .year: return year
        case .trialYear: return trialYear
        case .month: return month
        case .lifetime: return lifetime
        }
    }

    /// The plan cards in order (the lifetime plan is a line under them, not a card). The year with a trial shows only while it
    /// has something to offer: a free trial the person can still use, or a promotional first year.
    var visiblePlans: [PlanKind] {
        var kinds: [PlanKind] = []
        if year != nil { kinds.append(.year) }
        if let trialYear, trialYear.trialDays != nil || trialYear.isPayUpFront { kinds.append(.trialYear) }
        if month != nil { kinds.append(.month) }
        return kinds
    }

    /// Preview plans for a build without a RevenueCat key (placeholder prices, never sold).
    static func placeholder(ramadan: Bool) -> PaywallOffers {
        typealias P = PaywallPricing.Placeholder
        let us = Locale(identifier: "en_US")
        func text(_ price: Decimal) -> String { PaywallPricing.format(price, currencyCode: P.currencyCode, locale: us) }
        func make(_ kind: PlanKind, _ price: Decimal, renewal: Decimal? = nil, intro: PlanOffer.Intro? = nil) -> PlanOffer {
            PlanOffer(kind: kind, price: price, currencyCode: P.currencyCode, priceText: text(price),
                      perMonthText: kind.isYearly ? PaywallPricing.perMonth(ofYearly: price, currencyCode: P.currencyCode, locale: us) : nil,
                      intro: intro, renewalPrice: renewal ?? price, renewalPriceText: text(renewal ?? price))
        }
        // Ramadan: the first year is paid up front at the lower price (no trial); the regular year has the free trial.
        let year = ramadan ? make(.year, P.ramadanYear, renewal: P.year, intro: .payUpFront)
                           : make(.year, P.year, intro: .freeTrial(days: P.trialDays))
        let trialYear = ramadan ? make(.trialYear, P.year, intro: .freeTrial(days: P.trialDays)) : nil
        return PaywallOffers(year: year, trialYear: trialYear, month: make(.month, P.month), lifetime: make(.lifetime, P.lifetime),
                             isRamadan: ramadan)
    }
}

/// A short message the paywall or the Settings section shows after an action.
enum HifzPlusMessage: Equatable {
    case unavailable, purchaseFailed, restoredNothing, restoredOk
    /// Ask to Buy: a family organizer has to approve the purchase. Not an error.
    case pendingApproval
    /// A subscription is running and the person tapped Lifetime (App Store guideline 3.1.2(b)).
    case lifetimeWhileSubscribed
}

/// Hifz+: the subscription of the iOS app, over RevenueCat. Without an API key (a build without `Secrets.xcconfig`) nothing is
/// configured and the paywall shows placeholder prices; purchases then say they are unavailable.
@MainActor
@Observable
final class HifzPlusStore {
    static let shared = HifzPlusStore()

    static let entitlementID = "hifz_plus"
    static let defaultOffering = "default"
    static let ramadanOffering = "ramadan"
    static let manageURL = URL(string: "https://apps.apple.com/account/subscriptions")!

    private(set) var isPlus = false
    /// A time-limited subscription is running (a lifetime purchase is not one).
    private(set) var hasActiveSubscription = false
    private(set) var expiresAt: Date?
    private(set) var offers: PaywallOffers
    private(set) var isLoaded = false
    private(set) var busy = false
    private(set) var appUserID: String?
    var message: HifzPlusMessage?
    /// The app language, for the text of the trial reminder; the Settings section keeps it current.
    @ObservationIgnored var language: AppLanguage = .en

    /// True when RevenueCat is configured (a key is present).
    let isLive: Bool

    /// Hifz+ may be shown at all: the store is live, or this is a Debug build (placeholder prices for design and QA). A Release build
    /// without a key does not compile (Run Script), and if one slips through, every entry point to Hifz+ is hidden.
    var isAvailable: Bool {
        #if DEBUG
        return true
        #else
        return isLive
        #endif
    }

    /// The paywall that appears once, after the first finished lesson (see `lessonCompleted()`). The root view shows it.
    private(set) var autoPaywallPending = false
    @ObservationIgnored private static let autoPaywallShownKey = "hifzPlus.autoPaywallShown"

    @ObservationIgnored private var packages: [PlanKind: Package] = [:]
    /// Promotional discounts offered to this person, by the plan they belong to.
    @ObservationIgnored private var promos: [PlanKind: StoreProductDiscount] = [:]
    @ObservationIgnored private var started = false
    @ObservationIgnored private var listener: Task<Void, Never>?

    private init() {
        let key = Self.apiKey
        isLive = key != nil
        offers = key == nil ? .placeholder(ramadan: Self.inRamadanOfferWindow) : PaywallOffers()
    }

    /// The key from Info.plist (`RevenueCatAPIKey`, from `Secrets.xcconfig`); nil when empty or not substituted.
    static var apiKey: String? {
        let raw = (Bundle.main.object(forInfoDictionaryKey: "RevenueCatAPIKey") as? String)?
            .trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        return raw.isEmpty || raw.hasPrefix("$(") ? nil : raw
    }

    /// "ramadan" from 7 days before Ramadan to 3 days after Eid al-Fitr (package J), for the real offerings and the placeholder alike.
    /// A debug build may move the day (launch argument -QHDebugDate, see DebugDay.kt) or force it (qhPlusRamadan).
    private static var inRamadanOfferWindow: Bool {
        let today = DebugDay.shared.override.value.map { Int32(truncating: $0) } ?? Int32(truncating: IosUi.shared.ticker.day.value)
        return IosUi.shared.seasonCalendar.isRamadanOfferWindow(epochDay: today) || debugRamadan
    }

    private static var debugRamadan: Bool {
        #if DEBUG
        return UserDefaults.standard.bool(forKey: "qhPlusRamadan")
        #else
        return false
        #endif
    }

    /// Configures RevenueCat (once) and starts listening to the customer info. Safe to call again.
    func start() {
        guard !started else { return }
        started = true
        #if DEBUG
        // QA and screenshots: `-qhPlus YES` shows the subscriber state of the Hifz+ card (no purchase, nothing is stored).
        if UserDefaults.standard.bool(forKey: "qhPlus") { isPlus = true }
        #endif
        Task { await syncTrialReminder() }
        guard let key = Self.apiKey else { isLoaded = true; return }
        Purchases.configure(withAPIKey: key)
        appUserID = Purchases.shared.appUserID
        listener = Task { [weak self] in
            for await info in Purchases.shared.customerInfoStream { self?.apply(info) }
        }
        Task { await refresh() }
    }

    /// Reloads the plans and the customer info.
    func refresh() async {
        guard isLive, started else { return }
        if let info = try? await Purchases.shared.customerInfo() { apply(info) }
        do {
            let all = try await Purchases.shared.offerings()
            await load(all)
        } catch {
            isLoaded = true
        }
    }

    // MARK: Actions

    /// Returns true when the purchase went through and Hifz+ is now active (the paywall then closes).
    @discardableResult
    func purchase(_ kind: PlanKind, force: Bool = false) async -> Bool {
        guard isLive, let package = packages[kind] else { message = .unavailable; return false }
        if kind == .lifetime {
            // Either RevenueCat or the device's own StoreKit entitlements saying "subscribed" is enough (works offline too).
            let local = await StoreKitEntitlements.snapshot()
            if LifetimeGuard.shouldWarn(revenueCatSubscribed: hasActiveSubscription, storeKit: local, forced: force) {
                message = .lifetimeWhileSubscribed
                return false
            }
        }
        busy = true
        defer { busy = false }
        do {
            let result: PurchaseResultData
            if let discount = promos[kind] {
                let promo = try await Purchases.shared.promotionalOffer(forProductDiscount: discount, product: package.storeProduct)
                result = try await Purchases.shared.purchase(package: package, promotionalOffer: promo)
            } else {
                result = try await Purchases.shared.purchase(package: package)
            }
            guard !result.userCancelled else { return false }
            apply(result.customerInfo)
            return isPlus
        } catch {
            if let code = error as? ErrorCode, code == .paymentPendingError {
                message = .pendingApproval
            } else if let code = error as? ErrorCode, code == .purchaseCancelledError {
                // The person closed the sheet: nothing to say.
            } else {
                message = .purchaseFailed
            }
            return false
        }
    }

    // MARK: Paywall after the first lesson

    /// Call when a lesson is finished (the summary appears). The first time, and only for a person without Hifz+ in a build where
    /// Hifz+ is available, it asks the root view to show the paywall once the lesson is closed. Never shown twice.
    func lessonCompleted() {
        guard isAvailable, !isPlus else { return }
        let defaults = UserDefaults.standard
        guard !defaults.bool(forKey: Self.autoPaywallShownKey) else { return }
        defaults.set(true, forKey: Self.autoPaywallShownKey)
        autoPaywallPending = true
    }

    /// The root view took the request (it shows the paywall now).
    func consumeAutoPaywall() { autoPaywallPending = false }

    func restore() async {
        guard isLive else { message = .unavailable; return }
        busy = true
        defer { busy = false }
        do {
            let info = try await Purchases.shared.restorePurchases()
            apply(info)
            message = isPlus ? .restoredOk : .restoredNothing
        } catch {
            message = .purchaseFailed
        }
    }

    func redeemCode() {
        guard isLive else { message = .unavailable; return }
        Purchases.shared.presentCodeRedemptionSheet()
    }

    // MARK: Mapping

    private func apply(_ info: CustomerInfo) {
        let entitlement = info.entitlements[Self.entitlementID]
        isPlus = entitlement?.isActive == true
        #if DEBUG
        // `-qhPlus YES` keeps the subscriber state even after RevenueCat answers (demo videos, QA).
        if UserDefaults.standard.bool(forKey: "qhPlus") { isPlus = true }
        #endif
        hasActiveSubscription = !info.activeSubscriptions.isEmpty
        expiresAt = entitlement?.expirationDate
        appUserID = Purchases.shared.appUserID
        Task { await syncTrialReminder() }
    }

    /// Schedules the reminder two days before a free trial ends, or cancels it (cancelled, ended, no trial). StoreKit gives the date.
    func syncTrialReminder() async {
        let snapshot = await StoreKitEntitlements.snapshot()
        await TrialReminder.reconcile(snapshot, copy: TrialReminderCopy.of(language))
    }

    private func load(_ all: Offerings) async {
        // The offering follows the date (package J): "ramadan" from 7 days before Ramadan to 3 days after Eid al-Fitr, else the regular one.
        let inWindow = Self.inRamadanOfferWindow
        let chosenID = OfferingChoice.shared.choose(offerWindow: inWindow, available: Array(all.all.keys),
                                                    currentId: all.current?.identifier)
        let chosen = chosenID.flatMap { all[$0] }
        let isRamadan = chosenID == Self.ramadanOffering
        let regular = all[Self.defaultOffering] ?? (isRamadan ? nil : all.current)
        guard let main = chosen ?? regular ?? all.current else { isLoaded = true; return }

        var found: [PlanKind: Package] = [:]
        found[.year] = main.annual
        found[.trialYear] = main.package(identifier: HifzPlusIDs.trialPackage)
        found[.month] = main.monthly ?? regular?.monthly
        found[.lifetime] = main.lifetime ?? regular?.lifetime
        packages = found

        var result = PaywallOffers(isRamadan: isRamadan)
        var promoFound: [PlanKind: StoreProductDiscount] = [:]
        let wantsReturning = Self.wantsReturningOffer(main)
        for kind in PlanKind.allCases {
            guard let package = found[kind] else { continue }
            var intro = kind.isYearly ? await intro(of: package.storeProduct) : nil
            // No trial left for this person: a promotional first year, when the offering or a launch argument asks for it.
            if kind.isYearly, intro == nil, wantsReturning,
               let promo = package.storeProduct.discounts.first(where: { $0.offerIdentifier == HifzPlusIDs.returningOffer }) {
                intro = (.payUpFront, promo.price, promo.localizedPriceString)
                promoFound[kind] = promo
            }
            result.set(kind, Self.offer(kind, package.storeProduct, intro: intro))
        }
        promos = promoFound
        offers = result
        isLoaded = true
    }

    private static func wantsReturningOffer(_ offering: Offering) -> Bool {
        #if DEBUG
        if UserDefaults.standard.bool(forKey: "qhPlusReturning") { return true }
        #endif
        return (offering.metadata[HifzPlusIDs.returningMetadataKey] as? Bool) == true
    }

    /// The introductory offer the person can still use: a free trial, or a pay-up-front first period.
    private func intro(of product: StoreProduct) async -> (kind: PlanOffer.Intro, price: Decimal, text: String)? {
        guard let discount = product.introductoryDiscount,
              discount.paymentMode == .freeTrial || discount.paymentMode == .payUpFront else { return nil }
        let eligibility = await Purchases.shared.checkTrialOrIntroDiscountEligibility(product: product)
        guard eligibility == .eligible else { return nil }
        let period = discount.subscriptionPeriod
        let unit: PaywallPricing.PeriodUnit
        switch period.unit {
        case .day: unit = .day
        case .week: unit = .week
        case .month: unit = .month
        case .year: unit = .year
        @unknown default: unit = .day
        }
        if discount.paymentMode == .payUpFront { return (.payUpFront, discount.price, discount.localizedPriceString) }
        return (.freeTrial(days: PaywallPricing.days(value: period.value, unit: unit)), product.price, product.localizedPriceString)
    }

    private static func offer(_ kind: PlanKind, _ product: StoreProduct,
                              intro: (kind: PlanOffer.Intro, price: Decimal, text: String)?) -> PlanOffer {
        let code = product.currencyCode ?? "USD"
        let locale = product.priceFormatter?.locale ?? .current
        // A pay-up-front intro is what is charged today: it is the big price, the product's own price is what follows.
        let upFront = intro?.kind == .payUpFront
        let price = upFront ? (intro?.price ?? product.price) : product.price
        return PlanOffer(kind: kind, price: price, currencyCode: code,
                         priceText: upFront ? (intro?.text ?? product.localizedPriceString) : product.localizedPriceString,
                         perMonthText: kind.isYearly ? PaywallPricing.perMonth(ofYearly: price, currencyCode: code, locale: locale) : nil,
                         intro: intro?.kind, renewalPrice: product.price, renewalPriceText: product.localizedPriceString)
    }
}

private extension PaywallOffers {
    mutating func set(_ kind: PlanKind, _ offer: PlanOffer) {
        switch kind {
        case .year: year = offer
        case .trialYear: trialYear = offer
        case .month: month = offer
        case .lifetime: lifetime = offer
        }
    }
}
