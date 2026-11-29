import ComposeApp
import SwiftUI

/// Words of the reader and the scroll screen that only iOS has (5 languages).
@MainActor
enum ReaderText {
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

    private static let tajweedHintKey = "reader_tajweed_hint"

    /// True once: the first time the coloured letters are on the screen.
    static func takeTajweedHint() -> Bool {
        guard !IosUi.shared.uiPrefs.isFeatureIntroSeen(id: tajweedHintKey) else { return false }
        IosUi.shared.uiPrefs.markFeatureIntroSeen(id: tajweedHintKey)
        return true
    }
}
