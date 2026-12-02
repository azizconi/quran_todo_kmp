import Foundation

/// Pure pricing and formatting rules of the Hifz+ paywall. No StoreKit and no UI here, so the numbers can be tested.
/// Real prices always come from the store (through RevenueCat); only the no-key preview uses `Placeholder`.
enum PaywallPricing {
    /// Prices shown only while the app has no RevenueCat key (a preview, never a product).
    enum Placeholder {
        static let year: Decimal = 59.99
        static let month: Decimal = 9.99
        static let lifetime: Decimal = 149.99
        static let ramadanYear: Decimal = 35.99
        static let trialDays = 7
        static let currencyCode = "USD"
    }

    /// A price as text in the given currency ("$9.99", "59,99 €").
    static func format(_ price: Decimal, currencyCode: String, locale: Locale = .current) -> String {
        let formatter = NumberFormatter()
        formatter.numberStyle = .currency
        formatter.locale = locale
        formatter.currencyCode = currencyCode
        return formatter.string(from: price as NSDecimalNumber) ?? "\(price) \(currencyCode)"
    }

    /// The monthly share of a yearly price (rounded to cents), as text.
    static func perMonth(ofYearly yearly: Decimal, currencyCode: String, locale: Locale = .current) -> String {
        format(monthlyShare(ofYearly: yearly), currencyCode: currencyCode, locale: locale)
    }

    static func monthlyShare(ofYearly yearly: Decimal) -> Decimal {
        var value = yearly / 12
        var rounded = Decimal()
        NSDecimalRound(&rounded, &value, 2, .plain)
        return rounded
    }

    /// The discount of `price` against `regular` in whole percent, or nil when there is none.
    static func discountPercent(regular: Decimal, price: Decimal) -> Int? {
        guard regular > 0, price < regular else { return nil }
        var value = (regular - price) / regular * 100
        var rounded = Decimal()
        NSDecimalRound(&rounded, &value, 0, .plain)
        let percent = NSDecimalNumber(decimal: rounded).intValue
        return percent > 0 ? percent : nil
    }

    /// Trial length in days from a store period.
    static func days(value: Int, unit: PeriodUnit) -> Int {
        switch unit {
        case .day: return value
        case .week: return value * 7
        case .month: return value * 30
        case .year: return value * 365
        }
    }

    enum PeriodUnit { case day, week, month, year }
}
