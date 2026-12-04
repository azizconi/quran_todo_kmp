import ComposeApp
import SwiftUI

/// How the pages of the mushaf are shown on a wide window (iPad; docs/redesign/ADAPTIVE_PLAN.md, "Mushaf view modes"). The raw values are
/// the names the Android side stores too.
enum MushafViewMode: String, CaseIterable, Identifiable {
    case spread = "SPREAD"
    case single = "SINGLE"
    case meanings = "MEANINGS"
    case large = "LARGE"
    case memorize = "MEMORIZE"

    var id: String { rawValue }
    /// A mode with a pane beside (or under) the page.
    var hasPane: Bool { self == .meanings || self == .memorize }

    var icon: String {
        switch self {
        case .spread: return "book"
        case .single: return "doc"
        case .meanings: return "rectangle.split.2x1"
        case .large: return "arrow.up.left.and.arrow.down.right"
        case .memorize: return "eye.slash"
        }
    }
}

/// The choice is kept apart for landscape and for portrait.
enum MushafViewModePrefs {
    static let landscapeKey = "mushafModeLandscape"
    static let portraitKey = "mushafModePortrait"
    static let landscapeDefault = MushafViewMode.spread.rawValue
    static let portraitDefault = MushafViewMode.single.rawValue

    /// The mode to show: the stored one; a spread that does not fit (portrait, or a window under the spread width) shows one page.
    static func resolve(raw: String, spreadFits: Bool) -> MushafViewMode {
        let stored = MushafViewMode(rawValue: raw) ?? .single
        return stored == .spread && !spreadFits ? .single : stored
    }

    /// The modes the menu offers in this window.
    static func available(spreadFits: Bool) -> [MushafViewMode] {
        MushafViewMode.allCases.filter { $0 != .spread || spreadFits }
    }
}

/// What the window asks of the pages right now: the mode (nil on a phone and in a narrow window: the pages as they always were) and the room.
struct MushafArrangement: Equatable {
    var mode: MushafViewMode?
    var landscape: Bool
    var size: CGSize
    var safeTop: CGFloat
    var safeBottom: CGFloat
    var spreadFits: Bool

    var spread: Bool { mode == nil ? spreadFits : mode == .spread }
    var pane: Bool { mode?.hasPane == true }
}

/// The words of the «Вид» menu and of the pane (ru, en, tg, uz, tr; the shared copy lives in Kotlin, which this package does not touch).
struct MushafModeCopy {
    let view: String
    let spread: String
    let single: String
    let meanings: String
    let large: String
    let memorize: String
    let translation: String
    let tafsir: String
    let words: String
    let pickAyah: String
    let paneDivider: String

    func name(_ mode: MushafViewMode) -> String {
        switch mode {
        case .spread: return spread
        case .single: return single
        case .meanings: return meanings
        case .large: return large
        case .memorize: return memorize
        }
    }

    @MainActor
    static func of(_ language: AppLanguage) -> MushafModeCopy {
        switch language {
        case .ru: return ru
        case .tg: return tg
        case .uz: return uz
        case .tr: return tr
        default: return en
        }
    }

    private static let ru = MushafModeCopy(
        view: "Вид", spread: "Разворот", single: "Одна страница", meanings: "Страница и смыслы", large: "Крупно", memorize: "Заучивание",
        translation: "Перевод", tafsir: "Тафсир", words: "Слова", pickAyah: "Выберите аят", paneDivider: "Граница между страницей и смыслами")
    private static let en = MushafModeCopy(
        view: "View", spread: "Spread", single: "One page", meanings: "Page and meanings", large: "Large", memorize: "Memorize",
        translation: "Translation", tafsir: "Tafsir", words: "Words", pickAyah: "Pick an ayah", paneDivider: "Divider between the page and the meanings")
    private static let tg = MushafModeCopy(
        view: "Намуд", spread: "Ду саҳифа", single: "Як саҳифа", meanings: "Саҳифа ва маъно", large: "Калон", memorize: "Ҳифз",
        translation: "Тарҷума", tafsir: "Тафсир", words: "Калимаҳо", pickAyah: "Оятро интихоб кунед", paneDivider: "Ҳадди байни саҳифа ва маъно")
    private static let uz = MushafModeCopy(
        view: "Ko‘rinish", spread: "Ikki sahifa", single: "Bitta sahifa", meanings: "Sahifa va ma’no", large: "Yirik", memorize: "Yodlash",
        translation: "Tarjima", tafsir: "Tafsir", words: "So‘zlar", pickAyah: "Oyatni tanlang", paneDivider: "Sahifa va ma’no orasidagi chegara")
    private static let tr = MushafModeCopy(
        view: "Görünüm", spread: "Çift sayfa", single: "Tek sayfa", meanings: "Sayfa ve anlam", large: "Büyük", memorize: "Ezber",
        translation: "Çeviri", tafsir: "Tefsir", words: "Kelimeler", pickAyah: "Bir ayet seçin", paneDivider: "Sayfa ile anlam arasındaki ayırıcı")
}
