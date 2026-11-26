import ComposeApp
import XCTest
@testable import Quran_Hifz

@MainActor
final class WallpaperAndDayAyahTests: XCTestCase {
    // MARK: Style access

    func testOnlyDarkAndPaperAreFree() {
        XCTAssertEqual(WallpaperStyle.allCases.filter(\.isFree), [.dark, .paper])
        XCTAssertEqual(WallpaperStyle.allCases.count, 6)
    }

    func testFreeStylesExportWithoutPlus() {
        XCTAssertTrue(WallpaperStyle.canExport(.dark, isPlus: false))
        XCTAssertTrue(WallpaperStyle.canExport(.paper, isPlus: false))
        XCTAssertFalse(WallpaperStyle.needsPaywall(.dark, isPlus: false))
    }

    func testLockedStylesNeedPlusToSaveOrShare() {
        for style in [WallpaperStyle.emerald, .arabicOnly, .blur, .minimal] {
            XCTAssertFalse(WallpaperStyle.canExport(style, isPlus: false), "\(style)")
            XCTAssertTrue(WallpaperStyle.needsPaywall(style, isPlus: false), "\(style)")
            XCTAssertTrue(WallpaperStyle.canExport(style, isPlus: true), "\(style)")
            XCTAssertFalse(WallpaperStyle.needsPaywall(style, isPlus: true), "\(style)")
        }
    }

    // MARK: Content

    func testReferenceOfOneAyahAndOfARange() {
        XCTAssertEqual(WallpaperContent(surah: 94, from: 5, to: 5, arabic: "", translation: nil).reference(), "94:5")
        XCTAssertEqual(WallpaperContent.sample.reference(), "94:5\u{2013}6")
        XCTAssertEqual(WallpaperContent.sample.reference(dash: "-"), "94:5-6")
    }

    func testFootnoteMarksAreDroppedFromThePicture() {
        XCTAssertEqual(WallpaperContent.withoutFootnoteMarks("In the name of Allah[2] the Merciful[3]"), "In the name of Allah the Merciful")
        XCTAssertEqual(WallpaperContent.withoutFootnoteMarks("Those [who] believe"), "Those [who] believe")
    }

    // MARK: Rendering

    func testRendersAnUncompressed1290By2796Picture() throws {
        let image = try XCTUnwrap(WallpaperRenderer.image(style: .dark, content: .sample, face: .madinah, quranLabel: "Quran"))
        XCTAssertEqual(Int(image.size.width * image.scale), 1290)
        XCTAssertEqual(Int(image.size.height * image.scale), 2796)
    }

    /// Writes all six styles for a look (set `QH_SHOTS_DIR` or the default /private/tmp/qh-wave1f-shots).
    func testWritesSixStylesForReview() throws {
        let folder = URL(fileURLWithPath: ProcessInfo.processInfo.environment["QH_SHOTS_DIR"] ?? "/private/tmp/qh-wave1f-shots", isDirectory: true)
        try? FileManager.default.createDirectory(at: folder, withIntermediateDirectories: true)
        let long = WallpaperContent(
            surah: 2, from: 255, to: 255,
            arabic: "ٱللَّهُ لَآ إِلَٰهَ إِلَّا هُوَ ٱلْحَىُّ ٱلْقَيُّومُ ۚ لَا تَأْخُذُهُۥ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُۥ مَا فِى ٱلسَّمَٰوَٰتِ وَمَا فِى ٱلْأَرْضِ ۗ مَن ذَا ٱلَّذِى يَشْفَعُ عِندَهُۥٓ إِلَّا بِإِذْنِهِۦ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ",
            translation: "Allah! There is no god but He, the Ever-Living, the Self-Subsisting. Neither drowsiness nor sleep overtakes Him. To Him belongs whatever is in the heavens and whatever is on the earth. Who is there that can intercede with Him except by His permission?")
        for style in WallpaperStyle.allCases {
            for (name, content) in [("short", WallpaperContent.sample), ("long", long)] {
                let image = try XCTUnwrap(WallpaperRenderer.image(style: style, content: content, face: .madinah, quranLabel: "Quran"))
                let data = try XCTUnwrap(image.pngData())
                try data.write(to: folder.appendingPathComponent("wallpaper-\(style.rawValue)-\(name).png"))
            }
        }
    }

    // MARK: Ayah of the day

    func testEveryRefIsAnAyahThatExists() {
        for ref in DayAyah.refs {
            let count = Int(QuranMeta.shared.ayahCount(surah: Int32(ref.surah)))
            XCTAssertTrue((1...count).contains(ref.ayah), "\(ref.surah):\(ref.ayah)")
        }
        XCTAssertEqual(Set(DayAyah.refs).count, DayAyah.refs.count, "no ayah twice in the list")
    }

    func testPickIsDeterministicAndCoversTheListBeforeRepeating() {
        XCTAssertEqual(DayAyah.pick(epochDay: 20_000), DayAyah.pick(epochDay: 20_000))
        let n = DayAyah.refs.count
        var a = DayAyah.stride, b = n
        while b != 0 { (a, b) = (b, a % b) }
        XCTAssertEqual(a, 1, "the stride is coprime with the list")
        let cycle = (0..<n).map { DayAyah.pick(epochDay: 20_000 + $0) }
        XCTAssertEqual(Set(cycle).count, n)
        XCTAssertEqual(DayAyah.pick(epochDay: 20_000), DayAyah.pick(epochDay: 20_000 + n))
        XCTAssertNotEqual(DayAyah.pick(epochDay: 20_000), DayAyah.pick(epochDay: 20_001))
    }

    func testPickHandlesDaysBefore1970() {
        XCTAssertTrue(DayAyah.refs.contains(DayAyah.pick(epochDay: -5)))
    }

    func testEpochDayFollowsTheCalendarDayOfThePerson() {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: "Asia/Dushanbe") ?? .current   // UTC+5
        let lateEvening = calendar.date(from: DateComponents(year: 2026, month: 11, day: 25, hour: 23, minute: 30))!
        let earlyMorning = calendar.date(from: DateComponents(year: 2026, month: 11, day: 26, hour: 0, minute: 30))!
        XCTAssertEqual(DayAyah.epochDay(of: lateEvening, calendar: calendar) + 1, DayAyah.epochDay(of: earlyMorning, calendar: calendar))
        XCTAssertEqual(DayAyah.epochDay(of: lateEvening, calendar: calendar), 20_782)
        XCTAssertEqual(calendar.component(.hour, from: DayAyah.start(ofEpochDay: 20_782, calendar: calendar)), 0)
    }

    // MARK: Widget hand-off

    func testListenNoteIsAcceptedOnceWhenFreshAndRejectedWhenOld() {
        let now = Date()
        XCTAssertEqual(ListenHandoff.parse(["surah": 78, "ayah": 12, "at": now.timeIntervalSince1970 - 5], now: now)?.surah, 78)
        XCTAssertNil(ListenHandoff.parse(["surah": 78, "ayah": 12, "at": now.timeIntervalSince1970 - 600], now: now))
        XCTAssertNil(ListenHandoff.parse(["surah": 999, "ayah": 1, "at": now.timeIntervalSince1970], now: now))
    }
}
