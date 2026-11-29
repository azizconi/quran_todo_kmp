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
    let plusActive: String
    let plusBenefits: String
    let plusFreeCheck: String
    let plusCheckByVoice: String
    let plusICloud: String

    @MainActor
    static func of(_ language: AppLanguage) -> SettingsRootCopy {
        func make(_ v: [String]) -> SettingsRootCopy {
            SettingsRootCopy(reading: v[0], textLook: v[1], reminders: v[2], data: v[3], about: v[4], off: v[5], noGoals: v[6],
                             plusActive: v[7], plusBenefits: v[8], plusFreeCheck: v[9], plusCheckByVoice: v[10], plusICloud: v[11])
        }
        switch language {
        case .ru:
            return make(["Чтение и перевод", "Текст и оформление", "Напоминания", "Данные и копия", "О приложении", "Выкл.", "—",
                         "Hifz+ · активен", "Проверка чтения голосом, история ошибок, копия в iCloud, обои",
                         "Сегодня одна проверка — без подписки", "Проверить голосом", "Копия в iCloud"])
        case .tg:
            return make(["Хониш ва тарҷума", "Матн ва намуд", "Ёдоварӣ", "Маълумот ва нусха", "Дар бораи барнома", "Хомӯш", "—",
                         "Hifz+ · фаъол", "Санҷиши хониш бо овоз, таърихи хатоҳо, нусха дар iCloud, тасвирҳо",
                         "Имрӯз як санҷиш — бе обуна", "Бо овоз санҷед", "Нусха дар iCloud"])
        case .uz:
            return make(["O‘qish va tarjima", "Matn va ko‘rinish", "Eslatmalar", "Ma’lumot va zaxira nusxa", "Ilova haqida", "O‘chiq", "—",
                         "Hifz+ · faol", "Ovoz bilan tekshirish, xatolar tarixi, iCloud nusxasi, fon rasmlari",
                         "Bugun bitta tekshiruv — obunasiz", "Ovoz bilan tekshirish", "iCloud nusxasi"])
        case .tr:
            return make(["Okuma ve çeviri", "Metin ve görünüm", "Hatırlatmalar", "Veri ve yedek", "Uygulama hakkında", "Kapalı", "—",
                         "Hifz+ · etkin", "Sesle okuma kontrolü, hata geçmişi, iCloud yedeği, duvar kâğıtları",
                         "Bugün bir kontrol — abonelik olmadan", "Sesle kontrol et", "iCloud yedeği"])
        default:
            return make(["Reading and translation", "Text and appearance", "Reminders", "Data and backup", "About the app", "Off", "—",
                         "Hifz+ · active", "Voice check of your recitation, mistakes history, iCloud copy, wallpapers",
                         "One check today — no subscription needed", "Check by voice", "iCloud copy"])
        }
    }
}
