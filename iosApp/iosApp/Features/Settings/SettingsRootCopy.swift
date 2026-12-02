import ComposeApp
import Foundation

/// Words of the Settings root, its five sub-screens and the Hifz+ card (the owner's minimal design), in the five app languages. The
/// older settings words stay in the Kotlin `SettingsCopy`; this table only holds what the new structure needs.
struct SettingsRootCopy {
    let reading: String
    let textLook: String
    let reminders: String
    let data: String
    let about: String
    let off: String
    let noGoals: String
    // Hifz+ card
    let plusBenefits: String

    @MainActor
    static func of(_ language: AppLanguage) -> SettingsRootCopy {
        func make(_ v: [String]) -> SettingsRootCopy {
            SettingsRootCopy(reading: v[0], textLook: v[1], reminders: v[2], data: v[3], about: v[4], off: v[5], noGoals: v[6],
                             plusBenefits: v[7])
        }
        switch language {
        case .ru:
            return make(["Чтение и перевод", "Текст и оформление", "Напоминания", "Данные и копия", "О приложении", "Выкл.", "—",
                         "Проверка голосом, копия в iCloud"])
        case .tg:
            return make(["Хониш ва тарҷума", "Матн ва намуд", "Ёдоварӣ", "Маълумот ва нусха", "Дар бораи барнома", "Хомӯш", "—",
                         "Санҷиш бо овоз, нусха дар iCloud"])
        case .uz:
            return make(["O‘qish va tarjima", "Matn va ko‘rinish", "Eslatmalar", "Ma’lumot va zaxira nusxa", "Ilova haqida", "O‘chiq", "—",
                         "Ovoz bilan tekshirish, iCloud nusxasi"])
        case .tr:
            return make(["Okuma ve çeviri", "Metin ve görünüm", "Hatırlatmalar", "Veri ve yedek", "Uygulama hakkında", "Kapalı", "—",
                         "Sesle kontrol, iCloud yedeği"])
        default:
            return make(["Reading and translation", "Text and appearance", "Reminders", "Data and backup", "About the app", "Off", "—",
                         "Voice check, iCloud copy"])
        }
    }
}
