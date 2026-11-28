import Foundation

/// The six looks of an ayah wallpaper. Two are free for everyone, four come with Hifz+.
enum WallpaperStyle: String, CaseIterable, Identifiable {
    case dark, paper, emerald, arabicOnly, blur, minimal
    var id: String { rawValue }

    /// Dark and Paper are free (previewing, saving and sharing); the rest can be previewed by anyone but saved only with Hifz+.
    var isFree: Bool { self == .dark || self == .paper }

    /// Saving or sharing [style]: free styles always, the others only with Hifz+.
    static func canExport(_ style: WallpaperStyle, isPlus: Bool) -> Bool { style.isFree || isPlus }

    /// Tapping [style] in the row: the paywall opens for a locked one (the preview still switches to it).
    static func needsPaywall(_ style: WallpaperStyle, isPlus: Bool) -> Bool { !canExport(style, isPlus: isPlus) }
}

/// What a wallpaper says: one ayah or a short range of one surah.
struct WallpaperContent: Equatable {
    var surah: Int
    var from: Int
    var to: Int
    var arabic: String
    var translation: String?

    /// The most ayahs one wallpaper holds (a longer text would not stay readable on a phone screen).
    static let maxAyahs = 8

    /// "94:5–6" (en dash) for the row of the screen, "94:5-6" (hyphen) for the picture.
    func reference(dash: String = "\u{2013}") -> String {
        to > from ? "\(surah):\(from)\(dash)\(to)" : "\(surah):\(from)"
    }

    /// The text cut into runs, marking the footnote marks of QuranEnc (`[2]`, `[2011]`): the translation is never changed, so the card keeps
    /// the marks and only draws them smaller and paler (phase 5). The runs put together are the text, letter for letter.
    static func footnoteRuns(_ text: String) -> [(text: String, isMark: Bool)] {
        var runs: [(text: String, isMark: Bool)] = []
        var plain = ""
        var index = text.startIndex
        while index < text.endIndex {
            if text[index] == "[", let close = text[index...].firstIndex(of: "]") {
                let digits = text[text.index(after: index)..<close]
                if (1...5).contains(digits.count), digits.allSatisfy(\.isASCII), digits.allSatisfy(\.isNumber) {
                    if !plain.isEmpty { runs.append((plain, false)); plain = "" }
                    runs.append((String(text[index...close]), true))
                    index = text.index(after: close)
                    continue
                }
            }
            plain.append(text[index])
            index = text.index(after: index)
        }
        if !plain.isEmpty { runs.append((plain, false)) }
        return runs
    }

    /// Footnote marks of QuranEnc (`[2]`, `[2011]`) cut out of [text]. The wallpaper card no longer uses it (it keeps the marks); the
    /// widgets, which have no room for notes, still do.
    static func withoutFootnoteMarks(_ text: String) -> String {
        var out = ""
        var removed = false
        var index = text.startIndex
        while index < text.endIndex {
            if text[index] == "[", let close = text[index...].firstIndex(of: "]") {
                let digits = text[text.index(after: index)..<close]
                if (1...5).contains(digits.count), digits.allSatisfy(\.isASCII), digits.allSatisfy(\.isNumber) {
                    index = text.index(after: close)
                    removed = true
                    continue
                }
            }
            out.append(text[index])
            index = text.index(after: index)
        }
        return removed ? out.replacingOccurrences(of: "  ", with: " ").trimmingCharacters(in: .whitespacesAndNewlines) : text
    }

    /// The ayahs 5-6 of Al-Inshirah: the sample of the gallery, the previews and the tests.
    static let sample = WallpaperContent(
        surah: 94, from: 5, to: 6,
        arabic: "فَإِنَّ مَعَ ٱلْعُسْرِ يُسْرًا إِنَّ مَعَ ٱلْعُسْرِ يُسْرًا",
        translation: "So, surely with hardship comes ease. Surely with hardship comes ease.")
}
