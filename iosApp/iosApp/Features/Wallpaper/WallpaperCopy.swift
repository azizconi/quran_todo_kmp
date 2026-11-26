import ComposeApp
import Foundation

/// Strings of the wallpaper screen in the five app languages (a Swift table: the screen is iOS only).
struct WallpaperCopy {
    let title: String
    let ayahRow: String
    let pickTitle: String
    let surah: String
    let from: String
    let to: String
    let done: String
    let close: String
    let save: String
    let share: String
    let saved: String
    let photosDenied: String
    let saveFailed: String
    let loadFailed: String
    let loading: String
    let plusBadge: String
    private let styleNames: [WallpaperStyle: String]

    func name(_ style: WallpaperStyle) -> String { styleNames[style] ?? style.rawValue }

    @MainActor
    static func of(_ language: AppLanguage) -> WallpaperCopy {
        switch language {
        case .ru: return ru
        case .tg: return tg
        case .uz: return uz
        case .tr: return tr
        default: return en
        }
    }

    private static let ru = WallpaperCopy(
        title: "Обои", ayahRow: "Аят", pickTitle: "Выбор аята", surah: "Сура", from: "С аята", to: "По аят", done: "Готово", close: "Закрыть",
        save: "Сохранить в Фото", share: "Поделиться", saved: "Сохранено в Фото",
        photosDenied: "Нет доступа к Фото. Разрешите его в настройках iPhone.", saveFailed: "Не удалось сохранить картинку",
        loadFailed: "Не удалось загрузить текст аята", loading: "Загрузка", plusBadge: "Hifz+",
        styleNames: [.dark: "Тьма", .paper: "Бумага", .emerald: "Изумруд", .arabicOnly: "Только арабский", .blur: "Фото-размытие", .minimal: "Минимал светлый"])

    private static let en = WallpaperCopy(
        title: "Wallpaper", ayahRow: "Ayah", pickTitle: "Choose an ayah", surah: "Surah", from: "From ayah", to: "To ayah", done: "Done", close: "Close",
        save: "Save to Photos", share: "Share", saved: "Saved to Photos",
        photosDenied: "No access to Photos. Allow it in iPhone Settings.", saveFailed: "Could not save the picture",
        loadFailed: "Could not load the ayah text", loading: "Loading", plusBadge: "Hifz+",
        styleNames: [.dark: "Dark", .paper: "Paper", .emerald: "Emerald", .arabicOnly: "Arabic only", .blur: "Blurred", .minimal: "Light minimal"])

    private static let tg = WallpaperCopy(
        title: "Тасвири замина", ayahRow: "Оят", pickTitle: "Интихоби оят", surah: "Сура", from: "Аз оят", to: "То оят", done: "Тайёр", close: "Пӯшидан",
        save: "Ба «Акс» захира кардан", share: "Мубодила кардан", saved: "Ба «Акс» захира шуд",
        photosDenied: "Ба «Акс» дастрасӣ нест. Дар танзимоти iPhone иҷозат диҳед.", saveFailed: "Тасвир захира нашуд",
        loadFailed: "Матни оят бор нашуд", loading: "Бор шуда истодааст", plusBadge: "Hifz+",
        styleNames: [.dark: "Торик", .paper: "Коғаз", .emerald: "Зумуррад", .arabicOnly: "Танҳо арабӣ", .blur: "Замина бо тирагӣ", .minimal: "Сабуки минималӣ"])

    private static let uz = WallpaperCopy(
        title: "Fon rasmi", ayahRow: "Oyat", pickTitle: "Oyatni tanlang", surah: "Sura", from: "Oyatdan", to: "Oyatgacha", done: "Tayyor", close: "Yopish",
        save: "Rasmlarga saqlash", share: "Ulashish", saved: "Rasmlarga saqlandi",
        photosDenied: "Rasmlarga ruxsat yo‘q. iPhone sozlamalarida ruxsat bering.", saveFailed: "Rasmni saqlab bo‘lmadi",
        loadFailed: "Oyat matnini yuklab bo‘lmadi", loading: "Yuklanmoqda", plusBadge: "Hifz+",
        styleNames: [.dark: "Zulmat", .paper: "Qog‘oz", .emerald: "Zumrad", .arabicOnly: "Faqat arabcha", .blur: "Xira fon", .minimal: "Yorug‘ minimal"])

    private static let tr = WallpaperCopy(
        title: "Duvar kağıdı", ayahRow: "Ayet", pickTitle: "Ayet seç", surah: "Sure", from: "Ayetten", to: "Ayete kadar", done: "Tamam", close: "Kapat",
        save: "Fotoğraflar'a kaydet", share: "Paylaş", saved: "Fotoğraflar'a kaydedildi",
        photosDenied: "Fotoğraflar'a erişim yok. iPhone Ayarları'ndan izin verin.", saveFailed: "Görsel kaydedilemedi",
        loadFailed: "Ayet metni yüklenemedi", loading: "Yükleniyor", plusBadge: "Hifz+",
        styleNames: [.dark: "Karanlık", .paper: "Kağıt", .emerald: "Zümrüt", .arabicOnly: "Sadece Arapça", .blur: "Bulanık", .minimal: "Açık minimal"])
}
