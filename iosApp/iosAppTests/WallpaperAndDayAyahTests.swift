import ComposeApp
import CoreText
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

    func testFootnoteMarksAreKeptAndOnlyNumericOnesAreMarked() {
        // 3:139 of the bundled English edition: the translator's [true] is part of the translation, not a mark.
        let verse = "So do not weaken and do not grieve, and you will be superior if you are [true] believers."
        XCTAssertEqual(WallpaperContent.footnoteRuns(verse).map(\.text).joined(), verse)
        XCTAssertTrue(WallpaperContent.footnoteRuns(verse).allSatisfy { !$0.isMark })
        // 2:255 of the same edition: the marks [98] [99] [100] are runs of their own, [presently] is plain text, the text is whole.
        let kursi = "the Ever-Living,[98] the Self-Sustaining.[99] He knows what is [presently] before them and what will be after them,[100]"
        let runs = WallpaperContent.footnoteRuns(kursi)
        XCTAssertEqual(runs.map(\.text).joined(), kursi)
        XCTAssertEqual(runs.filter(\.isMark).map(\.text), ["[98]", "[99]", "[100]"])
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
        let zero = WallpaperContent(surah: 3, from: 139, to: 139, arabic: Self.withSmallHighZero[0],
                                    translation: "So do not weaken and do not grieve, and you will be superior if you are believers.")
        for style in WallpaperStyle.allCases {
            for (name, content) in [("short", WallpaperContent.sample), ("long", long), ("zero", zero)] {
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

    // MARK: Glyphs

    private static let withSmallHighZero = [
        "وَلَا تَهِنُوا۟ وَلَا تَحْزَنُوا۟ وَأَنتُمُ ٱلْأَعْلَوْنَ إِن كُنتُم مُّؤْمِنِينَ",   // 3:139
        "ٱللَّهُ لَآ إِلَٰهَ إِلَّا هُوَ ٱلْحَىُّ ٱلْقَيُّومُ ۚ لَا تَأْخُذُهُۥ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُۥ مَا فِى ٱلسَّمَٰوَٰتِ وَمَا فِى ٱلْأَرْضِ ۗ مَن ذَا ٱلَّذِى يَشْفَعُ عِندَهُۥٓ إِلَّا بِإِذْنِهِۦ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ",   // 2:255
        "أَوْ كَٱلَّذِى مَرَّ عَلَىٰ قَرْيَةٍ وَهِىَ خَاوِيَةٌ عَلَىٰ عُرُوشِهَا قَالَ أَنَّىٰ يُحْىِۦ هَٰذِهِ ٱللَّهُ بَعْدَ مَوْتِهَا ۖ فَأَمَاتَهُ ٱللَّهُ مِا۟ئَةَ عَامٍ ثُمَّ بَعَثَهُۥ",   // 2:259
        "فَإِنَّ مَعَ ٱلْعُسْرِ يُسْرًا", "قُلْ هُوَ ٱللَّهُ أَحَدٌ",
    ]

    func testMadinahTextHasNoSmallHighZeroLeftovers() {
        for text in Self.withSmallHighZero {
            XCTAssertFalse(QuranGlyphs.prepare(text, face: .madinah).unicodeScalars.contains { $0.value == 0x06DF })
        }
        XCTAssertTrue(Self.withSmallHighZero.joined().unicodeScalars.contains { $0.value == 0x06DF }, "the samples do contain U+06DF")
    }

    func testPreparedTextHasNoCharactersMissingFromTheFont() {
        for face in [QhQuranFace.madinah, .amiri] {   // the check is only meaningful when the bundled font itself is found
            XCTAssertEqual(CTFontCopyPostScriptName(CTFontCreateWithName(face.postScriptName as CFString, 20, nil)) as String, face.postScriptName)
        }
        print("MADINAH raw missing:", QuranGlyphs.missing(in: Self.withSmallHighZero.joined(), postScriptName: QhQuranFace.madinah.postScriptName).map { String($0, radix: 16) })
        print("AMIRI raw missing:", QuranGlyphs.missing(in: Self.withSmallHighZero.joined(), postScriptName: QhQuranFace.amiri.postScriptName).map { String($0, radix: 16) })
        for face in [QhQuranFace.madinah, .amiri] {
            for text in Self.withSmallHighZero {
                let missing = QuranGlyphs.missing(in: QuranGlyphs.prepare(text, face: face), postScriptName: face.postScriptName)
                XCTAssertTrue(missing.isEmpty, "\(face): missing \(missing.map { String($0, radix: 16) })")
            }
        }
    }

    // MARK: Widget hand-off

    func testListenNoteIsAcceptedOnceWhenFreshAndRejectedWhenOld() {
        let now = Date()
        XCTAssertEqual(ListenHandoff.parse(["surah": 78, "ayah": 12, "at": now.timeIntervalSince1970 - 5], now: now)?.surah, 78)
        XCTAssertNil(ListenHandoff.parse(["surah": 78, "ayah": 12, "at": now.timeIntervalSince1970 - 600], now: now))
        XCTAssertNil(ListenHandoff.parse(["surah": 999, "ayah": 1, "at": now.timeIntervalSince1970], now: now))
    }
}
