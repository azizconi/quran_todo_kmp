import XCTest
@testable import Quran_Hifz

final class PaywallPricingTests: XCTestCase {
    private let us = Locale(identifier: "en_US")

    func testMonthlyShareOfYearlyPrice() {
        XCTAssertEqual(PaywallPricing.monthlyShare(ofYearly: 59.99), 5.00)
        XCTAssertEqual(PaywallPricing.perMonth(ofYearly: 59.99, currencyCode: "USD", locale: us), "$5.00")
        XCTAssertEqual(PaywallPricing.perMonth(ofYearly: 35.99, currencyCode: "USD", locale: us), "$3.00")
    }

    func testDiscountPercent() {
        XCTAssertEqual(PaywallPricing.discountPercent(regular: 59.99, price: 35.99), 40)
        XCTAssertNil(PaywallPricing.discountPercent(regular: 59.99, price: 59.99))
        XCTAssertNil(PaywallPricing.discountPercent(regular: 0, price: 10))
    }

    func testTrialDays() {
        XCTAssertEqual(PaywallPricing.days(value: 7, unit: .day), 7)
        XCTAssertEqual(PaywallPricing.days(value: 1, unit: .week), 7)
    }

    func testPlaceholderOffersAreFullPriceFirst() {
        let offers = PaywallOffers.placeholder(ramadan: true)
        XCTAssertEqual(offers.year?.priceText, "$35.99")
        XCTAssertEqual(offers.regularYear?.priceText, "$59.99")
        XCTAssertEqual(offers.lifetime?.priceText, "$149.99")
        XCTAssertNil(PaywallOffers.placeholder(ramadan: false).regularYear)
    }
}
