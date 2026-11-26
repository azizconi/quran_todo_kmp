import Foundation
import SwiftUI

/// What the app writes into the App Group as `reading_widget.json` (`ReadingWidgetWriter` of the app): where the person stopped, and the
/// ayah of each of the next days with its texts. The words are already in the language of the app.
struct ReadingSnapshot: Codable, Equatable {
    struct Labels: Codable, Equatable {
        var `continue`: String
        var listen: String
        var ayahOfDay: String
        var startReading: String
    }

    struct Last: Codable, Equatable {
        var surah: Int
        var ayah: Int
        var surahName: String
        var ayahCount: Int
        var ayahWord: String
    }

    struct Day: Codable, Equatable {
        var epochDay: Int
        var surah: Int
        var ayah: Int
        var surahName: String
        var arabic: String
        var translation: String?
    }

    var version: Int = 1
    var language: String = "en"
    var palette: String? = "forest"
    /// The Quran face the person reads with ("madinah", "amiri", ...); the widget bundles the common ones.
    var face: String? = "madinah"
    var labels: Labels
    var last: Last?
    var days: [Day] = []

    static let appGroup = "group.tj.app.quran-todo"
    static let fileName = "reading_widget.json"

    static func load() -> ReadingSnapshot? {
        guard let folder = FileManager.default.containerURL(forSecurityApplicationGroupIdentifier: appGroup),
              let data = try? Data(contentsOf: folder.appendingPathComponent(fileName)) else { return nil }
        return try? JSONDecoder().decode(ReadingSnapshot.self, from: data)
    }

    /// The day [epochDay]'s ayah; a snapshot that is older than its last day keeps showing that last day, the first when it is too early.
    func day(_ epochDay: Int) -> Day? {
        days.first { $0.epochDay == epochDay } ?? (epochDay > (days.last?.epochDay ?? 0) ? days.last : days.first)
    }

    /// Local calendar day number (days since 1970-01-01 of the person's wall calendar), the same rule as the app's `DayAyah.epochDay`.
    static func epochDay(of date: Date, calendar: Calendar = .current) -> Int {
        let parts = calendar.dateComponents([.year, .month, .day], from: date)
        var utc = Calendar(identifier: .gregorian)
        utc.timeZone = TimeZone(identifier: "UTC") ?? .gmt
        return Int(((utc.date(from: parts) ?? date).timeIntervalSince1970 / 86_400).rounded(.down))
    }

    static func midnight(ofEpochDay day: Int, calendar: Calendar = .current) -> Date {
        var utc = Calendar(identifier: .gregorian)
        utc.timeZone = TimeZone(identifier: "UTC") ?? .gmt
        let parts = utc.dateComponents([.year, .month, .day], from: Date(timeIntervalSince1970: TimeInterval(day) * 86_400))
        return calendar.date(from: parts) ?? Date(timeIntervalSince1970: TimeInterval(day) * 86_400)
    }

    /// Gallery and placeholder content.
    static let sample = ReadingSnapshot(
        labels: Labels(continue: "Continue reading", listen: "Listen", ayahOfDay: "Ayah of the day", startReading: "Start with Al-Fatihah"),
        last: Last(surah: 78, ayah: 12, surahName: "An-Naba", ayahCount: 40, ayahWord: "ayah"),
        days: [Day(epochDay: 0, surah: 94, ayah: 5, surahName: "Ash-Sharh", arabic: "فَإِنَّ مَعَ ٱلْعُسْرِ يُسْرًا",
                   translation: "So, surely with hardship comes ease.")])

    /// The Arabic font the snapshot asks for, as a PostScript name the widget bundles (the widget bundles only Madinah and Amiri, about 390 KB; every other face shows in Amiri).
    var arabicFontName: String {
        switch face {
        case "madinah": return "KFGQPCHafsEx1UthmanicScript-Reg"
        default: return "AmiriQuran-Regular"
        }
    }
}
