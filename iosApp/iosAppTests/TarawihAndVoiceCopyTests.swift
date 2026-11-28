import ComposeApp
import XCTest
@testable import Quran_Hifz

/// The free part of "Taraweeh with me" (the log of nights, no engine) and the voice texts in the five languages.
@MainActor
final class TarawihAndVoiceCopyTests: XCTestCase {
    private let languages: [AppLanguage] = [.ru, .en, .tg, .uz, .tr]

    func testNightsAreKeptPerDayAndCountPages() {
        let log = TarawihLog.shared
        for night in log.nights { log.delete(day: night.day) }
        let first = log.save(day: 20_000, from: (2, 142), to: (2, 252), source: "manual")
        XCTAssertEqual(first.range, "2:142–252")
        XCTAssertGreaterThanOrEqual(first.pages, 18)
        XCTAssertLessThanOrEqual(first.pages, 22)
        XCTAssertEqual(first.firstPage, TarawihLog.page((2, 142)))
        log.save(day: 20_000, from: (2, 253), to: (3, 92), source: "voice")
        XCTAssertEqual(log.nights.count, 1, "a second save of the same day replaces the first")
        XCTAssertEqual(log.latest?.source, "voice")
        XCTAssertEqual(log.latest?.range, "2:253–3:92")
        log.save(day: 20_001, from: (3, 93), to: (3, 93), source: "manual")
        XCTAssertEqual(log.nights.first?.day, 20_001, "the latest night first")
        XCTAssertEqual(log.latest?.range, "3:93")
        XCTAssertEqual(log.latest?.pages, 1)
        for night in log.nights { log.delete(day: night.day) }
        XCTAssertTrue(log.nights.isEmpty)
    }

    func testNextNightStartsAfterTheLastOne() {
        let log = TarawihLog.shared
        for night in log.nights { log.delete(day: night.day) }
        XCTAssertNil(log.continuation)
        log.save(day: 20_100, from: (1, 1), to: (2, 286), source: "manual")
        XCTAssertEqual(log.continuation?.surah, 3)
        XCTAssertEqual(log.continuation?.ayah, 1)
        log.save(day: 20_101, from: (3, 1), to: (3, 50), source: "manual")
        XCTAssertEqual(log.continuation?.surah, 3)
        XCTAssertEqual(log.continuation?.ayah, 51)
        for night in log.nights { log.delete(day: night.day) }
    }

    func testEveryLanguageHasAllTextsAndNoOpenPlaceholders() {
        for language in languages {
            let t = VoiceCopy.of(language)
            let s = SeasonUiCopy(language: language)
            let all = [t.reciteAloud, t.listening, t.checking, t.done, t.cancel, t.introTitle, t.introBody, t.deniedTitle, t.deniedBody,
                       t.failed, t.interrupted,
                       s.tarawihTitle, s.tarawihBeta, s.tarawihManualTitle, s.tarawihSave, s.tarawihBetaNote,
                       s.tarawihListenBody, s.tarawihMarkKhatm, s.tarawihNoKhatm]
            XCTAssertTrue(all.allSatisfy { !$0.isEmpty }, "\(language)")
            let filled = [t.wordsReached(3, of: 8), t.downloading(40), t.resultClean("x"), t.suggestion("x"), t.introDownload(megabytes: 23),
                          s.tarawihNight(n: 2), s.tarawihPlace(surah: "Al-Baqarah", ayah: 5), s.tarawihSummary(range: "2:1-5", pages: 2),
                          s.tarawihReadSoFar(range: "2:1-5")]
            for text in filled { XCTAssertFalse(text.contains("{"), "\(language): \(text)") }
            XCTAssertTrue(t.wordsReached(3, of: 8).contains("3") && t.wordsReached(3, of: 8).contains("8"))
            XCTAssertEqual(t.mistakes(missed: 0, replaced: 0, extra: 0), "")
            XCTAssertTrue(t.mistakes(missed: 1, replaced: 2, extra: 0).contains("·"))
        }
    }

    func testNoForbiddenPromoLines() {
        for language in languages {
            let t = VoiceCopy.of(language)
            let s = SeasonUiCopy(language: language)
            let text = [t.introBody, s.tarawihBetaNote, s.tarawihListenBody].joined(separator: " ").lowercased()
            for banned in ["бесплатно", "без рекламы", "no ads", "free,"] { XCTAssertFalse(text.contains(banned)) }
        }
    }
}
