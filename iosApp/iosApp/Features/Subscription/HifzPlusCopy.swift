import ComposeApp
import Foundation

/// Strings of the Hifz+ paywall and its Settings section in the five app languages. A Swift table (the paywall is iOS only), keyed
/// by `AppLanguage`; prices, trial length and dates are always passed in from the store.
struct HifzPlusCopy {
    let restore: String
    let close: String
    let title: String
    let benefit1: String
    let benefit2: String
    let benefit3: String
    let benefit3Ramadan: String
    let ramadanOverline: String
    let yearName: String
    let monthName: String
    let perMonthSuffix: String      // "{price} в месяц" builder uses it
    let continueLabel: String
    let reassurance: String
    let terms: String
    let privacy: String
    let code: String
    let unavailable: String
    let purchaseFailed: String
    let restoredNothing: String
    let restoredOk: String
    /// Ask to Buy: the purchase waits for a parent's approval (not an error).
    let pendingApproval: String
    let pendingApprovalNote: String
    /// The reassurance line when notifications are off: the reminder cannot come.
    let reassuranceNoNotifications: String
    let ok: String
    let lifetimeNoteTitle: String
    let lifetimeNoteBody: String
    let openAppleSettings: String
    let buyAnyway: String
    let cancel: String
    // Settings
    let settingsSection: String
    let rowActive: String
    let rowInactive: String
    let restorePurchases: String
    let manage: String
    let redeem: String
    let userID: String
    let userIDCopied: String
    let lifetimeStatus: String
    private let untilFormat: String
    private let monthlyFormat: String
    private let lifetimeLineFormat: String
    private let tryDaysFormat: String
    private let trialDaysFormat: String
    private let trialYearFormat: String
    private let legalYearFormat: String
    private let legalYearTrialFormat: String
    private let legalYearIntroFormat: String
    private let legalMonthFormat: String
    private let buyLifetimeFormat: String
    private let lifetimeLegalFormat: String
    private let daysForms: [String]   // one, few, many (other languages repeat one form)
    private let plural: (Int) -> Int

    func days(_ n: Int) -> String {
        daysForms[plural(n)].replacingOccurrences(of: "{n}", with: String(n)).replacingOccurrences(of: " ", with: "\u{00A0}")
    }
    func until(_ date: String) -> String { untilFormat.replacingOccurrences(of: "{date}", with: date) }
    func monthly(_ price: String) -> String { monthlyFormat.replacingOccurrences(of: "{price}", with: price) }
    func lifetimeLine(_ price: String) -> String { lifetimeLineFormat.replacingOccurrences(of: "{price}", with: price) }
    func buyLifetime(_ price: String) -> String { buyLifetimeFormat.replacingOccurrences(of: "{price}", with: price) }
    func lifetimeLegal(_ price: String) -> String { lifetimeLegalFormat.replacingOccurrences(of: "{price}", with: price) }
    /// `{days}` is the counted noun ("7 дней"), `{n}` the bare number for adjective forms such as English "7-day".
    func trialYearName(_ n: Int) -> String { withDays(trialYearFormat, n) }
    private func withDays(_ format: String, _ n: Int) -> String {
        format.replacingOccurrences(of: "{days}", with: days(n)).replacingOccurrences(of: "{n}", with: String(n))
    }
    func tryDays(_ n: Int) -> String { tryDaysFormat.replacingOccurrences(of: "{days}", with: days(n)) }
    func yearSubtitle(perMonth: String, trialDays: Int?) -> String {
        var line = "≈ " + monthly(perMonth)
        if let trialDays { line += " · " + withDays(trialDaysFormat, trialDays) }
        return line
    }
    /// The renewal disclosure of the yearly plan, chosen by the kind of introductory offer (App Store 3.1.2): after a free trial
    /// "Then {price}"; after a pay-up-front first year "First year {intro}, then {price}"; without an intro just the price.
    func legalYear(_ offer: PlanOffer) -> String {
        switch offer.intro {
        case .freeTrial:
            return legalYearTrialFormat.replacingOccurrences(of: "{price}", with: offer.renewalPriceText)
        case .payUpFront:
            return legalYearIntroFormat.replacingOccurrences(of: "{intro}", with: offer.priceText)
                .replacingOccurrences(of: "{price}", with: offer.renewalPriceText)
        case nil:
            return legalYearFormat.replacingOccurrences(of: "{price}", with: offer.renewalPriceText)
        }
    }
    func legalMonth(_ price: String) -> String { legalMonthFormat.replacingOccurrences(of: "{price}", with: price) }

    @MainActor
    static func of(_ language: AppLanguage) -> HifzPlusCopy {
        switch language {
        case .ru: return ru
        case .tg: return tg
        case .uz: return uz
        case .tr: return tr
        default: return en
        }
    }

    // MARK: Tables

    private static let ru = HifzPlusCopy(
        restore: "Восстановить", close: "Закрыть",
        title: "Читайте наизусть — приложение слушает",
        benefit1: "Проверка голосом без ограничений",
        benefit2: "Урок голосом и история ошибок",
        benefit3: "Голос не записывается и не уходит с телефона",
        benefit3Ramadan: "Таравих со мной и программы месяца",
        ramadanOverline: "Рамадан · до Ид аль-Фитр",
        yearName: "Год", monthName: "Месяц", perMonthSuffix: "в месяц",
        continueLabel: "Продолжить",
        reassurance: "Сегодня без оплаты · напомним за 2 дня до конца",
        terms: "Условия", privacy: "Конфиденциальность", code: "Код",
        unavailable: "Покупки пока недоступны. Попробуйте позже.",
        purchaseFailed: "Не удалось оформить покупку. Попробуйте ещё раз.",
        restoredNothing: "Покупок для восстановления не найдено.",
        restoredOk: "Hifz+ восстановлен.",
        pendingApproval: "Ожидает одобрения",
        pendingApprovalNote: "Покупку должен подтвердить взрослый из семейного доступа. Когда её одобрят, Hifz+ включится сам.",
        reassuranceNoNotifications: "Сегодня платить не нужно · Включите уведомления, чтобы мы напомнили",
        ok: "Хорошо",
        lifetimeNoteTitle: "У вас уже есть подписка",
        lifetimeNoteBody: "Чтобы не платить дважды, сначала отмените подписку в настройках Apple ID.",
        openAppleSettings: "Открыть настройки Apple ID", buyAnyway: "Всё равно купить", cancel: "Отмена",
        settingsSection: "Hifz+", rowActive: "Hifz+ включён", rowInactive: "Подключить Hifz+",
        restorePurchases: "Восстановить покупки", manage: "Управление подпиской", redeem: "Ввести код",
        userID: "Номер для поддержки", userIDCopied: "Номер скопирован", lifetimeStatus: "навсегда",
        untilFormat: "до {date}", monthlyFormat: "{price} в месяц", lifetimeLineFormat: "Или навсегда за {price}, одним платежом",
        tryDaysFormat: "Попробовать {days}", trialDaysFormat: "{days} пробы",
        trialYearFormat: "Год с пробой {days}",
        legalYearFormat: "{price} в год. Продлевается автоматически, пока не отмените в настройках Apple ID",
        legalYearTrialFormat: "Потом {price} в год. Продлевается автоматически, пока не отмените в настройках Apple ID",
        legalYearIntroFormat: "Первый год {intro}, затем {price} в год. Продлевается автоматически, пока не отмените в настройках Apple ID",
        legalMonthFormat: "{price} в месяц. Продлевается автоматически, пока не отмените в настройках Apple ID",
        buyLifetimeFormat: "Купить за {price}", lifetimeLegalFormat: "Один платёж {price}, без подписки",
        daysForms: ["{n} день", "{n} дня", "{n} дней"],
        plural: { n in
            let m10 = n % 10, m100 = n % 100
            if m10 == 1 && m100 != 11 { return 0 }
            if (2...4).contains(m10) && !(12...14).contains(m100) { return 1 }
            return 2
        })

    private static let en = HifzPlusCopy(
        restore: "Restore", close: "Close",
        title: "Recite from memory — the app listens",
        benefit1: "Voice check without limits",
        benefit2: "Voice lessons and a history of mistakes",
        benefit3: "Your voice never leaves your phone",
        benefit3Ramadan: "Taraweeh with me and monthly programs",
        ramadanOverline: "Ramadan · until Eid al-Fitr",
        yearName: "Year", monthName: "Month", perMonthSuffix: "per month",
        continueLabel: "Continue",
        reassurance: "Nothing to pay today · we'll remind you 2 days before it ends",
        terms: "Terms", privacy: "Privacy", code: "Code",
        unavailable: "Purchases are not available yet. Please try again later.",
        purchaseFailed: "The purchase did not go through. Please try again.",
        restoredNothing: "There are no purchases to restore.",
        restoredOk: "Hifz+ is restored.",
        pendingApproval: "Waiting for approval",
        pendingApprovalNote: "A family organizer needs to approve this purchase. Hifz+ turns on by itself once they do.",
        reassuranceNoNotifications: "Nothing to pay today · Turn on notifications so we can remind you",
        ok: "OK",
        lifetimeNoteTitle: "You already have a subscription",
        lifetimeNoteBody: "To avoid paying twice, cancel the subscription in your Apple ID settings first.",
        openAppleSettings: "Open Apple ID settings", buyAnyway: "Buy anyway", cancel: "Cancel",
        settingsSection: "Hifz+", rowActive: "Hifz+ is on", rowInactive: "Get Hifz+",
        restorePurchases: "Restore purchases", manage: "Manage subscription", redeem: "Enter a code",
        userID: "Support ID", userIDCopied: "ID copied", lifetimeStatus: "lifetime",
        untilFormat: "until {date}", monthlyFormat: "{price} per month", lifetimeLineFormat: "Or once and for all for {price}",
        tryDaysFormat: "Try {days}", trialDaysFormat: "{n}-day trial",
        trialYearFormat: "Year with a {n}-day trial",
        legalYearFormat: "{price} per year. Renews automatically until you cancel in your Apple ID settings",
        legalYearTrialFormat: "Then {price} per year. Renews automatically until you cancel in your Apple ID settings",
        legalYearIntroFormat: "First year {intro}, then {price} per year. Renews automatically until you cancel in your Apple ID settings",
        legalMonthFormat: "{price} per month. Renews automatically until you cancel in your Apple ID settings",
        buyLifetimeFormat: "Buy for {price}", lifetimeLegalFormat: "One payment of {price}, no subscription",
        daysForms: ["{n} day", "{n} days", "{n} days"],
        plural: { $0 == 1 ? 0 : 2 })

    private static let tg = HifzPlusCopy(
        restore: "Барқарор кардан", close: "Пӯшидан",
        title: "Аз ёд хонед — барнома гӯш мекунад",
        benefit1: "Санҷиши овозӣ бидуни маҳдудият",
        benefit2: "Дарси овозӣ ва таърихи хатогиҳо",
        benefit3: "Овоз сабт намешавад ва аз телефон берун намеравад",
        benefit3Ramadan: "Таровеҳ бо ман ва барномаҳои моҳ",
        ramadanOverline: "Рамазон · то Иди Фитр",
        yearName: "Сол", monthName: "Моҳ", perMonthSuffix: "дар як моҳ",
        continueLabel: "Давом додан",
        reassurance: "Имрӯз пардохт нест · 2 рӯз пеш аз анҷом ёдрас мекунем",
        terms: "Шартҳо", privacy: "Махфият", code: "Рамз",
        unavailable: "Харид ҳоло дастнорас аст. Баъдтар кӯшиш кунед.",
        purchaseFailed: "Харид анҷом нашуд. Боз кӯшиш кунед.",
        restoredNothing: "Харидҳо барои барқарор кардан ёфт нашуданд.",
        restoredOk: "Hifz+ барқарор шуд.",
        pendingApproval: "Мунтазири тасдиқ",
        pendingApprovalNote: "Харидро ташкилкунандаи оила бояд тасдиқ кунад. Пас аз тасдиқ Hifz+ худ фаъол мешавад.",
        reassuranceNoNotifications: "Имрӯз пардохт нест · Огоҳиномаҳоро фаъол кунед, то ёдрас кунем",
        ok: "Хуб",
        lifetimeNoteTitle: "Шумо аллакай обуна доред",
        lifetimeNoteBody: "Барои дубора пардохт накардан, аввал обунаро дар танзимоти Apple ID бекор кунед.",
        openAppleSettings: "Танзимоти Apple ID-ро кушодан", buyAnyway: "Ба ҳар ҳол харидан", cancel: "Бекор кардан",
        settingsSection: "Hifz+", rowActive: "Hifz+ фаъол аст", rowInactive: "Пайваст кардани Hifz+",
        restorePurchases: "Барқарор кардани харидҳо", manage: "Идораи обуна", redeem: "Ворид кардани рамз",
        userID: "Рақам барои дастгирӣ", userIDCopied: "Рақам нусха шуд", lifetimeStatus: "то абад",
        untilFormat: "то {date}", monthlyFormat: "{price} дар як моҳ", lifetimeLineFormat: "Ё то абад бо {price}, як пардохт",
        tryDaysFormat: "Санҷидан: {days}", trialDaysFormat: "санҷиш: {days}",
        trialYearFormat: "Сол бо санҷиши {days}",
        legalYearFormat: "{price} дар як сол. Худкор тамдид мешавад, то даме ки дар танзимоти Apple ID бекор накунед",
        legalYearTrialFormat: "Баъд {price} дар як сол. Худкор тамдид мешавад, то даме ки дар танзимоти Apple ID бекор накунед",
        legalYearIntroFormat: "Соли аввал {intro}, баъд {price} дар як сол. Худкор тамдид мешавад, то даме ки дар танзимоти Apple ID бекор накунед",
        legalMonthFormat: "{price} дар як моҳ. Худкор тамдид мешавад, то даме ки дар танзимоти Apple ID бекор накунед",
        buyLifetimeFormat: "Харидан бо {price}", lifetimeLegalFormat: "Як пардохт: {price}, бе обуна",
        daysForms: ["{n} рӯз", "{n} рӯз", "{n} рӯз"],
        plural: { _ in 0 })

    private static let uz = HifzPlusCopy(
        restore: "Tiklash", close: "Yopish",
        title: "Yoddan o‘qing — ilova tinglaydi",
        benefit1: "Cheklovsiz ovozli tekshiruv",
        benefit2: "Ovozli dars va xatolar tarixi",
        benefit3: "Ovoz yozilmaydi va telefondan chiqmaydi",
        benefit3Ramadan: "Taroveh men bilan va oy dasturlari",
        ramadanOverline: "Ramazon · Iyd al-Fitrgacha",
        yearName: "Yil", monthName: "Oy", perMonthSuffix: "oyiga",
        continueLabel: "Davom etish",
        reassurance: "Bugun to‘lov yo‘q · tugashiga 2 kun qolganda eslatamiz",
        terms: "Shartlar", privacy: "Maxfiylik", code: "Kod",
        unavailable: "Xaridlar hozircha mavjud emas. Keyinroq urinib ko‘ring.",
        purchaseFailed: "Xarid amalga oshmadi. Qayta urinib ko‘ring.",
        restoredNothing: "Tiklash uchun xaridlar topilmadi.",
        restoredOk: "Hifz+ tiklandi.",
        pendingApproval: "Tasdiqlash kutilmoqda",
        pendingApprovalNote: "Xaridni oila tashkilotchisi tasdiqlashi kerak. Tasdiqlangach, Hifz+ o‘zi yoqiladi.",
        reassuranceNoNotifications: "Bugun to‘lov yo‘q · Eslatishimiz uchun bildirishnomalarni yoqing",
        ok: "Yaxshi",
        lifetimeNoteTitle: "Sizda allaqachon obuna bor",
        lifetimeNoteBody: "Ikki marta to‘lamaslik uchun avval obunani Apple ID sozlamalarida bekor qiling.",
        openAppleSettings: "Apple ID sozlamalarini ochish", buyAnyway: "Baribir sotib olish", cancel: "Bekor qilish",
        settingsSection: "Hifz+", rowActive: "Hifz+ yoqilgan", rowInactive: "Hifz+ ni ulash",
        restorePurchases: "Xaridlarni tiklash", manage: "Obunani boshqarish", redeem: "Kod kiritish",
        userID: "Yordam uchun raqam", userIDCopied: "Raqam nusxalandi", lifetimeStatus: "umrbod",
        untilFormat: "{date} gacha", monthlyFormat: "oyiga {price}", lifetimeLineFormat: "Yoki umrbod {price}, bir marta to‘lov",
        tryDaysFormat: "{days} sinab ko‘rish", trialDaysFormat: "{days} sinov",
        trialYearFormat: "Yil, {days} sinov bilan",
        legalYearFormat: "Yiliga {price}. Apple ID sozlamalarida bekor qilmaguningizcha avtomatik yangilanadi",
        legalYearTrialFormat: "Keyin yiliga {price}. Apple ID sozlamalarida bekor qilmaguningizcha avtomatik yangilanadi",
        legalYearIntroFormat: "Birinchi yil {intro}, keyin yiliga {price}. Apple ID sozlamalarida bekor qilmaguningizcha avtomatik yangilanadi",
        legalMonthFormat: "Oyiga {price}. Apple ID sozlamalarida bekor qilmaguningizcha avtomatik yangilanadi",
        buyLifetimeFormat: "{price} ga sotib olish", lifetimeLegalFormat: "Bir martalik to‘lov {price}, obunasiz",
        daysForms: ["{n} kun", "{n} kun", "{n} kun"],
        plural: { _ in 0 })

    private static let tr = HifzPlusCopy(
        restore: "Geri yükle", close: "Kapat",
        title: "Ezberden okuyun — uygulama dinler",
        benefit1: "Sınırsız sesli kontrol",
        benefit2: "Sesli ders ve hata geçmişi",
        benefit3: "Sesiniz kaydedilmez ve telefondan çıkmaz",
        benefit3Ramadan: "Teravih benimle ve ayın programları",
        ramadanOverline: "Ramazan · Ramazan Bayramı'na kadar",
        yearName: "Yıl", monthName: "Ay", perMonthSuffix: "aylık",
        continueLabel: "Devam et",
        reassurance: "Bugün ödeme yok · bitmesine 2 gün kala hatırlatırız",
        terms: "Koşullar", privacy: "Gizlilik", code: "Kod",
        unavailable: "Satın alma şu an kullanılamıyor. Lütfen daha sonra deneyin.",
        purchaseFailed: "Satın alma tamamlanamadı. Lütfen tekrar deneyin.",
        restoredNothing: "Geri yüklenecek satın alma bulunamadı.",
        restoredOk: "Hifz+ geri yüklendi.",
        pendingApproval: "Onay bekleniyor",
        pendingApprovalNote: "Bu satın alımı aile düzenleyicisinin onaylaması gerekiyor. Onaylanınca Hifz+ kendiliğinden açılır.",
        reassuranceNoNotifications: "Bugün ödeme yok · Hatırlatabilmemiz için bildirimleri açın",
        ok: "Tamam",
        lifetimeNoteTitle: "Zaten bir aboneliğiniz var",
        lifetimeNoteBody: "İki kez ödememek için önce aboneliği Apple Kimliği ayarlarından iptal edin.",
        openAppleSettings: "Apple Kimliği ayarlarını aç", buyAnyway: "Yine de satın al", cancel: "Vazgeç",
        settingsSection: "Hifz+", rowActive: "Hifz+ açık", rowInactive: "Hifz+'ı etkinleştir",
        restorePurchases: "Satın alımları geri yükle", manage: "Aboneliği yönet", redeem: "Kod gir",
        userID: "Destek numarası", userIDCopied: "Numara kopyalandı", lifetimeStatus: "ömür boyu",
        untilFormat: "{date} tarihine kadar", monthlyFormat: "aylık {price}", lifetimeLineFormat: "Ya da ömür boyu {price}, tek ödeme",
        tryDaysFormat: "{days} dene", trialDaysFormat: "{days} deneme",
        trialYearFormat: "Yıl, {days} deneme",
        legalYearFormat: "Yıllık {price}. Apple Kimliği ayarlarından iptal edene kadar otomatik yenilenir",
        legalYearTrialFormat: "Sonra yıllık {price}. Apple Kimliği ayarlarından iptal edene kadar otomatik yenilenir",
        legalYearIntroFormat: "İlk yıl {intro}, sonra yıllık {price}. Apple Kimliği ayarlarından iptal edene kadar otomatik yenilenir",
        legalMonthFormat: "Aylık {price}. Apple Kimliği ayarlarından iptal edene kadar otomatik yenilenir",
        buyLifetimeFormat: "{price} karşılığında satın al", lifetimeLegalFormat: "Tek ödeme {price}, abonelik yok",
        daysForms: ["{n} gün", "{n} gün", "{n} gün"],
        plural: { _ in 0 })
}
