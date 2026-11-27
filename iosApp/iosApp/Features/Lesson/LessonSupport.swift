import ComposeApp
import SwiftUI

// Shared helpers of the S4 / S6 screens: copy accessors that are not in `Bridge/Copy.swift`, the reading face of the Quran text,
// and the conversion of the Kotlin ayah entity to the display model of `QuranText`.

/// Copies cached per language for the accessors below (`Copy` keeps its own cache private).
@MainActor
private enum ExtraCopyCache {
    static var store: [String: Any] = [:]
    static func get<T>(_ copy: Copy, _ key: String, _ make: () -> T) -> T {
        let full = "\(copy.language.name)/\(key)"
        if let hit = store[full] as? T { return hit }
        let value = make()
        store[full] = value
        return value
    }
}

extension Copy {
    var lessonCopy: LessonCopy { ExtraCopyCache.get(self, "lesson") { IosCopy.shared.lessonCopy() } }
    var lessonListenCopy: LessonListenCopy { ExtraCopyCache.get(self, "lessonListen") { IosCopy.shared.lessonListenCopy() } }
    var hifzKotlinCopy: HifzCopy { ExtraCopyCache.get(self, "hifz") { IosCopy.shared.hifzCopy() } }
    var summaryExtrasCopy: SummaryExtrasCopy { ExtraCopyCache.get(self, "summaryExtras") { IosCopy.shared.summaryExtrasCopy() } }
    var drillCopy: DrillCopy { ExtraCopyCache.get(self, "drill") { IosCopy.shared.drillCopy() } }
    var readerCopy: ReaderCopy { ExtraCopyCache.get(self, "reader") { IosCopy.shared.readerCopy() } }
    var reminderCopy: ReminderCopy { ExtraCopyCache.get(self, "reminder") { IosCopy.shared.reminderCopy() } }
    var analyticsCopy: AnalyticsCopy { ExtraCopyCache.get(self, "analytics") { IosCopy.shared.analyticsCopy() } }
    var reportCopy: ReportCopy { ExtraCopyCache.get(self, "report") { IosCopy.shared.reportCopy() } }
    var hintsCopy: HintsCopy { ExtraCopyCache.get(self, "hints") { IosCopy.shared.hintsCopy() } }
    /// The texts of the one-sheet explanations (`FeatureIntroSheet`): "How the lesson works" reads `.lesson`.
    var lessonFeaturesCopy: FeaturesCopy { ExtraCopyCache.get(self, "lessonFeatures") { IosCopy.shared.featuresCopy() } }

    /// "14 March" in the language of the app.
    func day(_ epochDay: Int) -> String { FormatDayKt.formatDay(epochDay: Int32(epochDay), language: language) }
}

/// The face and size the Arabic text is read in: the person's choice of the reader (`ThemeStorage`, `UserSettingsStorage`).
@MainActor
enum LessonArabic {
    /// Read through the observable `ReadingPrefs`, so a card re-draws when the Aa sheet changes the face or the size.
    static var face: QhQuranFace { ReadingPrefs.shared.face }

    /// The reading size of the reader (default 28), clamped to the range of the settings.
    static var size: CGFloat { CGFloat(ReadingPrefs.shared.size) }

    /// Passages of the lesson are drawn a little larger than in the reader (`rememberLessonArabicStyle`: +2, at most 40).
    static var lessonSize: CGFloat { min(size + 2, 40) }

    /// The size of the translation under an ayah in the lesson: the reader's own setting (`translationSize`); it scales with Dynamic Type
    /// through `qhText({ $0.body.sized(...) })`.
    static var translationSize: CGFloat { CGFloat(ReadingPrefs.shared.translationSize) }
}

/// The pieces of the lesson that read the Kotlin side for "today".
@MainActor
enum LessonToday {
    /// Today's epoch day (the ticker of the app).
    static var epochDay: Int { Int(truncating: IosUi.shared.ticker.day.value) }

    /// "Short lesson" for today (`UiPrefs.shortLessonDay`): the lesson skips the Recent block, which stays due.
    static func setShortLesson(_ on: Bool) {
        IosUi.shared.uiPrefs.setShortLessonDay(epochDay: on ? KotlinInt(int: Int32(epochDay)) : nil)
    }
}

extension AyahEntity {
    /// The display model of the ayah (Bismillah cut, rub el hizb hidden, words) through the Swift ports of the Kotlin helpers.
    var display: QuranAyahDisplay {
        QuranAyahDisplay.make(surah: Int(surahNumber), ayah: Int(numberInSurah), databaseText: text)
    }
}
