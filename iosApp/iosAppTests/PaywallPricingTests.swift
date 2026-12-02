import XCTest
@testable import Quran_Hifz

@MainActor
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

    func testPlaceholderOffers() {
        let regular = PaywallOffers.placeholder(ramadan: false).year
        XCTAssertEqual(regular?.priceText, "$59.99")
        XCTAssertEqual(regular?.trialDays, 7)
        let ramadan = PaywallOffers.placeholder(ramadan: true).year
        XCTAssertEqual(ramadan?.priceText, "$35.99")
        XCTAssertEqual(ramadan?.renewalPriceText, "$59.99")
        XCTAssertTrue(ramadan?.isPayUpFront == true)
        XCTAssertNil(ramadan?.trialDays)
        XCTAssertEqual(PaywallOffers.placeholder(ramadan: true).lifetime?.priceText, "$149.99")
    }

    func testRamadanPlansIncludeTrialYear() {
        let ramadan = PaywallOffers.placeholder(ramadan: true)
        XCTAssertEqual(ramadan.visiblePlans, [.year, .trialYear, .month])
        XCTAssertEqual(PaywallOffers.placeholder(ramadan: false).visiblePlans, [.year, .month])
        let trial = ramadan.trialYear!
        XCTAssertEqual(trial.trialDays, 7)
        XCTAssertEqual(trial.priceText, "$59.99")
        XCTAssertEqual(HifzPlusCopy.of(.ru).trialYearName(7), "Год с пробой 7\u{00A0}дней")
        XCTAssertEqual(HifzPlusCopy.of(.en).trialYearName(7), "Year with a 7-day trial")
        XCTAssertTrue(HifzPlusCopy.of(.en).yearSubtitle(perMonth: "$5.00", trialDays: 7).hasSuffix("7-day trial"))
    }

    func testTrialYearHiddenWhenNothingToOffer() {
        var offers = PaywallOffers.placeholder(ramadan: true)
        offers.trialYear = nil
        XCTAssertEqual(offers.visiblePlans, [.year, .month])
        // Present but no trial left and no promotion: hidden too.
        let spent = PlanOffer(kind: .trialYear, price: 59.99, currencyCode: "USD", priceText: "$59.99", perMonthText: nil, intro: nil,
                              renewalPrice: 59.99, renewalPriceText: "$59.99")
        offers.trialYear = spent
        XCTAssertEqual(offers.visiblePlans, [.year, .month])
    }

    func testTrialYearDisclosureIsTrialText() {
        let t = HifzPlusCopy.of(.en)
        let trial = PaywallOffers.placeholder(ramadan: true).trialYear!
        XCTAssertEqual(t.legalYear(trial), "Then $59.99 per year. Renews automatically until you cancel in your Apple ID settings")
    }

    func testDisclosureSelection() {
        let t = HifzPlusCopy.of(.en)
        let trial = PaywallOffers.placeholder(ramadan: false).year!
        XCTAssertEqual(t.legalYear(trial), "Then $59.99 per year. Renews automatically until you cancel in your Apple ID settings")
        let upFront = PaywallOffers.placeholder(ramadan: true).year!
        XCTAssertEqual(t.legalYear(upFront),
                       "First year $35.99, then $59.99 per year. Renews automatically until you cancel in your Apple ID settings")
        let none = PlanOffer(kind: .year, price: 59.99, currencyCode: "USD", priceText: "$59.99", perMonthText: "$5.00", intro: nil,
                             renewalPrice: 59.99, renewalPriceText: "$59.99")
        XCTAssertEqual(t.legalYear(none), "$59.99 per year. Renews automatically until you cancel in your Apple ID settings")
        XCTAssertTrue(HifzPlusCopy.of(.ru).legalYear(upFront).hasPrefix("Первый год $35.99, затем $59.99 в год."))
    }
}
