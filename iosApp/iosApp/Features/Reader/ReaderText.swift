import ComposeApp
import SwiftUI

/// Words of the reader and the scroll screen that only iOS has (5 languages), and one rule: who sees the «Not started» chip.
@MainActor
enum ReaderText {
    /// «Aa · View»: the button of the text settings says what it is.
    static func appearanceButton(_ language: AppLanguage) -> String {
        "Aa \u{00B7} " + language.pick(ru: "Вид", en: "View", tg: "Намуд", uz: "Ko\u{2018}rinish", tr: "G\u{00F6}r\u{00FC}n\u{00FC}m")
    }

    /// «Save» (not «Bookmark») in the bar of the scroll screen.
    static func save(_ language: AppLanguage) -> String {
        language.pick(ru: "Сохранить", en: "Save", tg: "Захира", uz: "Saqlash", tr: "Kaydet")
    }

    static func saved(_ language: AppLanguage) -> String {
        language.pick(ru: "Сохранено", en: "Saved", tg: "Захира шуд", uz: "Saqlandi", tr: "Kaydedildi")
    }

    /// The one-time hint when the tajweed colours are first shown.
    static func tajweedHint(_ language: AppLanguage) -> String {
        language.pick(
            ru: "Цветные буквы показывают правила таджвида. Выключить: Aa \u{00B7} Шрифт и тема.",
            en: "Coloured letters show the tajweed rules. Turn them off in Aa \u{00B7} Font and theme.",
            tg: "Ҳарфҳои рангин қоидаҳои таҷвидро нишон медиҳанд. Хомӯш кардан: Aa \u{00B7} Ҳуруф ва мавзӯъ.",
            uz: "Rangli harflar tajvid qoidalarini ko\u{2018}rsatadi. O\u{2018}chirish: Aa \u{00B7} Shrift va mavzu.",
            tr: "Renkli harfler tecvid kurallar\u{0131}n\u{0131} g\u{00F6}sterir. Kapatmak i\u{00E7}in: Aa \u{00B7} Yaz\u{0131} tipi ve tema.")
    }

    /// The «Not started» chip of a surah is for people who memorize; a reader of the Quran is not told it «has not started».
    static var memorizeGoalOn: Bool {
        let settings = IosUi.shared.todayPrefs.settings.value
        let goals = GoalsResolver.shared.resolve(stored: settings.storedGoals, onboardingGoals: IosUi.shared.uiPrefs.onboardingGoals.value,
                                                 hasPlan: false, hasKhatm: false)
        return goals.contains(.memorize)
    }

    private static let tajweedHintKey = "reader_tajweed_hint"

    /// True once: the first time the coloured letters are on the screen.
    static func takeTajweedHint() -> Bool {
        guard !IosUi.shared.uiPrefs.isFeatureIntroSeen(id: tajweedHintKey) else { return false }
        IosUi.shared.uiPrefs.markFeatureIntroSeen(id: tajweedHintKey)
        return true
    }
}
