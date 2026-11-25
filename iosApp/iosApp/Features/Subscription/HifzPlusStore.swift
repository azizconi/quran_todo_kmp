import Foundation
import Observation
import RevenueCat
import UIKit

/// The three plans of Hifz+.
enum PlanKind: String, CaseIterable, Identifiable {
    case year, month, lifetime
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
    /// Length of the free trial the person can still get, in days.
    let trialDays: Int?
    var id: PlanKind { kind }
}

/// What the paywall shows right now: the plans, and in the Ramadan variant the regular yearly price to cross out.
struct PaywallOffers: Equatable {
    var year: PlanOffer?
    var month: PlanOffer?
    var lifetime: PlanOffer?
    var isRamadan = false
    /// The yearly price outside the Ramadan offering (crossed out), when it is higher than the current one.
    var regularYear: PlanOffer?

    func offer(_ kind: PlanKind) -> PlanOffer? {
        switch kind {
        case .year: return year
        case .month: return month
        case .lifetime: return lifetime
        }
    }

    /// Preview plans for a build without a RevenueCat key (placeholder prices, never sold).
    static func placeholder(ramadan: Bool) -> PaywallOffers {
        typealias P = PaywallPricing.Placeholder
        func make(_ kind: PlanKind, _ price: Decimal, trial: Int? = nil) -> PlanOffer {
            PlanOffer(kind: kind, price: price, currencyCode: P.currencyCode,
                      priceText: PaywallPricing.format(price, currencyCode: P.currencyCode, locale: Locale(identifier: "en_US")),
                      perMonthText: kind == .year
                          ? PaywallPricing.perMonth(ofYearly: price, currencyCode: P.currencyCode, locale: Locale(identifier: "en_US")) : nil,
                      trialDays: trial)
        }
        let regular = make(.year, P.year, trial: P.trialDays)
        return PaywallOffers(year: ramadan ? make(.year, P.ramadanYear, trial: P.trialDays) : regular,
                             month: make(.month, P.month), lifetime: make(.lifetime, P.lifetime),
                             isRamadan: ramadan, regularYear: ramadan ? regular : nil)
    }
}

/// A short message the paywall or the Settings section shows after an action.
enum HifzPlusMessage: Equatable {
    case unavailable, purchaseFailed, restoredNothing, restoredOk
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

    /// True when RevenueCat is configured (a key is present).
    let isLive: Bool

    @ObservationIgnored private var packages: [PlanKind: Package] = [:]
    @ObservationIgnored private var started = false
    @ObservationIgnored private var listener: Task<Void, Never>?

    private init() {
        let key = Self.apiKey
        isLive = key != nil
        offers = key == nil ? .placeholder(ramadan: Self.debugRamadan) : PaywallOffers()
    }

    /// The key from Info.plist (`RevenueCatAPIKey`, from `Secrets.xcconfig`); nil when empty or not substituted.
    static var apiKey: String? {
        let raw = (Bundle.main.object(forInfoDictionaryKey: "RevenueCatAPIKey") as? String)?
            .trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        return raw.isEmpty || raw.hasPrefix("$(") ? nil : raw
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

    func purchase(_ kind: PlanKind, force: Bool = false) async {
        guard isLive, let package = packages[kind] else { message = .unavailable; return }
        if kind == .lifetime, hasActiveSubscription, !force { message = .lifetimeWhileSubscribed; return }
        busy = true
        defer { busy = false }
        do {
            let result = try await Purchases.shared.purchase(package: package)
            if !result.userCancelled { apply(result.customerInfo) }
        } catch {
            message = .purchaseFailed
        }
    }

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
        hasActiveSubscription = !info.activeSubscriptions.isEmpty
        expiresAt = entitlement?.expirationDate
        appUserID = Purchases.shared.appUserID
    }

    private func load(_ all: Offerings) async {
        let ramadan = all[Self.ramadanOffering]
        let isRamadan = ramadan != nil && all.current?.identifier == Self.ramadanOffering
        let regular = all[Self.defaultOffering] ?? (isRamadan ? nil : all.current)
        guard let main = isRamadan ? ramadan : (regular ?? all.current) else { isLoaded = true; return }

        var found: [PlanKind: Package] = [:]
        found[.year] = main.annual
        found[.month] = main.monthly ?? regular?.monthly
        found[.lifetime] = main.lifetime ?? regular?.lifetime
        packages = found

        var result = PaywallOffers(isRamadan: isRamadan)
        for kind in PlanKind.allCases {
            guard let package = found[kind] else { continue }
            let trial = kind == .year ? await trialDays(of: package.storeProduct) : nil
            result.set(kind, Self.offer(kind, package.storeProduct, trialDays: trial))
        }
        if isRamadan, let regularYear = regular?.annual, let year = result.year, regularYear.storeProduct.price > year.price {
            result.regularYear = Self.offer(.year, regularYear.storeProduct, trialDays: nil)
        }
        offers = result
        isLoaded = true
    }

    private func trialDays(of product: StoreProduct) async -> Int? {
        guard let discount = product.introductoryDiscount, discount.paymentMode == .freeTrial else { return nil }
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
        return PaywallPricing.days(value: period.value, unit: unit)
    }

    private static func offer(_ kind: PlanKind, _ product: StoreProduct, trialDays: Int?) -> PlanOffer {
        let code = product.currencyCode ?? "USD"
        let locale = product.priceFormatter?.locale ?? .current
        return PlanOffer(kind: kind, price: product.price, currencyCode: code, priceText: product.localizedPriceString,
                         perMonthText: kind == .year ? PaywallPricing.perMonth(ofYearly: product.price, currencyCode: code, locale: locale) : nil,
                         trialDays: trialDays)
    }
}

private extension PaywallOffers {
    mutating func set(_ kind: PlanKind, _ offer: PlanOffer) {
        switch kind {
        case .year: year = offer
        case .month: month = offer
        case .lifetime: lifetime = offer
        }
    }
}
