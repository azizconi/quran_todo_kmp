import ComposeApp
import Foundation

/// Strings of the voice features of the iOS app in the five app languages: "Recite aloud" of the lesson's Recall and
/// "Taraweeh with me". iOS only, so a Swift table keyed by `AppLanguage` (the pattern of `HifzPlusCopy`). The words follow
/// docs/redesign/GLOSSARY.md; tg / uz / tr wait for a native speaker (docs/redesign/WAVE1_TASKS.md, "Хвосты").
struct VoiceCopy {
    // The lesson, "Recall"
    let reciteAloud: String
    let plusBadge: String
    let preparing: String
    let downloadingFormat: String      // {pct}
    let listening: String
    let checking: String
    let listeningHint: String
    let wordsReachedFormat: String     // {n} {total}
    let done: String
    let cancel: String
    let heardAll: String
    let resultCleanFormat: String      // {answer}
    let suggestionFormat: String       // {answer}
    let missedWords: String            // used with {n}
    let replacedWords: String
    let extraWords: String
    let interrupted: String
    let failed: String
    let tryAgain: String
    let noText: String
    // Permission and the first start
    let introTitle: String
    let introBody: String
    let introDownloadNote: String      // {mb}
    let introContinue: String
    let deniedTitle: String
    let deniedBody: String
    let openSettings: String
    // Taraweeh
    let tarawihTitle: String
    let tarawihBeta: String
    let tarawihOverline: String
    let tarawihLead: String
    let tarawihManualTitle: String
    let tarawihFrom: String
    let tarawihTo: String
    let tarawihSave: String
    let tarawihSavedToast: String
    let tarawihNights: String
    let tarawihNightFormat: String     // {n}
    let tarawihNoNights: String
    let tarawihSummaryFormat: String   // {range} {pages}
    let tarawihFeedsKhatm: String
    let tarawihMarkKhatm: String
    let tarawihKhatmMarked: String
    let tarawihNoKhatm: String
    let tarawihDelete: String
    let tarawihListenTitle: String
    let tarawihListenBody: String
    let tarawihListenStart: String
    let tarawihListenStop: String
    let tarawihListening: String
    let tarawihPlaceFormat: String     // {surah} {ayah}
    let tarawihReadSoFarFormat: String // {range}
    let tarawihBetaNote: String
    let tarawihBetaSwitch: String
    let tarawihBetaSwitchNote: String
    let tarawihScreenOn: String
    let tarawihAfterTitle: String
    let tarawihAfterBody: String
    let tarawihUseThis: String
    let tarawihAdjust: String
    let tarawihLocked: String
    let tarawihOpen: String
    let tarawihRowSubtitle: String
    let tarawihPagesFormat: String     // {n}
    let tarawihAyah: String
    let tarawihSurah: String
    let close: String

    func wordsReached(_ n: Int, of total: Int) -> String {
        wordsReachedFormat.replacingOccurrences(of: "{n}", with: "\(n)").replacingOccurrences(of: "{total}", with: "\(total)")
    }
    func downloading(_ percent: Int) -> String { downloadingFormat.replacingOccurrences(of: "{pct}", with: "\(percent)") }
    func resultClean(_ answer: String) -> String { resultCleanFormat.replacingOccurrences(of: "{answer}", with: answer) }
    func suggestion(_ answer: String) -> String { suggestionFormat.replacingOccurrences(of: "{answer}", with: answer) }
    func introDownload(megabytes: Int) -> String { introDownloadNote.replacingOccurrences(of: "{mb}", with: "\(megabytes)") }
    func night(_ n: Int) -> String { tarawihNightFormat.replacingOccurrences(of: "{n}", with: "\(n)") }
    func place(surah: String, ayah: Int) -> String {
        tarawihPlaceFormat.replacingOccurrences(of: "{surah}", with: surah).replacingOccurrences(of: "{ayah}", with: "\(ayah)")
    }
    func summary(range: String, pages: Int) -> String {
        tarawihSummaryFormat.replacingOccurrences(of: "{range}", with: range)
            .replacingOccurrences(of: "{pages}", with: tarawihPagesFormat.replacingOccurrences(of: "{n}", with: "\(pages)"))
    }
    func readSoFar(_ range: String) -> String { tarawihReadSoFarFormat.replacingOccurrences(of: "{range}", with: range) }

    /// "Missed 1 · Replaced 2 · Extra 1", only the parts that are not zero.
    func mistakes(missed: Int, replaced: Int, extra: Int) -> String {
        var parts: [String] = []
        if missed > 0 { parts.append("\(missedWords) \(missed)") }
        if replaced > 0 { parts.append("\(replacedWords) \(replaced)") }
        if extra > 0 { parts.append("\(extraWords) \(extra)") }
        return parts.joined(separator: " · ")
    }

    @MainActor
    static func of(_ language: AppLanguage) -> VoiceCopy {
        switch language {
        case .ru: return ru
        case .tg: return tg
        case .uz: return uz
        case .tr: return tr
        default: return en
        }
    }

    // MARK: Tables

    private static let ru = VoiceCopy(
        reciteAloud: "Прочитать вслух", plusBadge: "Hifz+", preparing: "Готовлю распознавание…",
        downloadingFormat: "Загружаю модель распознавания, {pct} %", listening: "Слушаю…", checking: "Проверяю…",
        listeningHint: "Читайте аят по памяти: слова откроются, когда вы их произнесёте",
        wordsReachedFormat: "{n} из {total} слов", done: "Готово", cancel: "Отмена", heardAll: "Аят дочитан",
        resultCleanFormat: "Без ошибок. Предлагаем: «{answer}»",
        suggestionFormat: "Предлагаем: «{answer}»", missedWords: "Пропущено", replacedWords: "Заменено", extraWords: "Лишнее",
        interrupted: "Слушание прервано (звонок или смена наушников). Можно закончить и посмотреть, что услышано.",
        failed: "Не удалось запустить распознавание. Для первой загрузки модели нужен интернет.", tryAgain: "Ещё раз",
        noText: "Для этого аята пока нет текста для проверки.",
        introTitle: "Распознавание работает на телефоне",
        introBody: "Голос не записывается и никуда не отправляется. Приложение слушает, пока вы читаете, и открывает слова по мере чтения.",
        introDownloadNote: "Один раз нужно загрузить модель ({mb} МБ), дальше интернет не нужен.", introContinue: "Продолжить",
        deniedTitle: "Нет доступа к микрофону",
        deniedBody: "Разрешите микрофон для Quran Hifz в настройках iPhone, чтобы приложение слушало ваше чтение.",
        openSettings: "Открыть настройки",
        tarawihTitle: "Таравих со мной", tarawihBeta: "Бета", tarawihOverline: "Рамадан",
        tarawihLead: "Отметьте, что имам прочитал сегодня ночью: страницы пойдут в хатм.",
        tarawihManualTitle: "Что прочитал имам", tarawihFrom: "С аята", tarawihTo: "До аята", tarawihSave: "Сохранить ночь",
        tarawihSavedToast: "Ночь сохранена", tarawihNights: "Ночи", tarawihNightFormat: "Ночь {n}",
        tarawihNoNights: "Пока нет отмеченных ночей", tarawihSummaryFormat: "{range} · {pages}",
        tarawihFeedsKhatm: "Отмеченное идёт в хатм по мусхафу", tarawihMarkKhatm: "Добавить в хатм",
        tarawihKhatmMarked: "Хатм отмечен до страницы", tarawihNoKhatm: "Плана хатма пока нет", tarawihDelete: "Убрать ночь",
        tarawihListenTitle: "Слушать имама", tarawihListenBody: "Положите телефон ближе к имаму или включите трансляцию. Приложение узнаёт место чтения на телефоне, звук не записывается.",
        tarawihListenStart: "Слушать", tarawihListenStop: "Закончить", tarawihListening: "Слушаю имама…",
        tarawihPlaceFormat: "Сейчас: {surah}, аят {ayah}", tarawihReadSoFarFormat: "Прочитано: {range}",
        tarawihBetaNote: "Бета: лучше всего работает с трансляцией или когда телефон близко к имаму. В мечети с эхом возможны ошибки, проверьте итог.",
        tarawihBetaSwitch: "Слушать имама (бета)", tarawihBetaSwitchNote: "Распознавание в мечети ещё проверяется. Ручная отметка работает всегда.",
        tarawihScreenOn: "Экран не гаснет, пока приложение слушает",
        tarawihAfterTitle: "Итог ночи", tarawihAfterBody: "Проверьте границы и сохраните.", tarawihUseThis: "Сохранить", tarawihAdjust: "Поправить",
        tarawihLocked: "Слушать имама — в Hifz+", tarawihOpen: "Открыть", tarawihRowSubtitle: "Отметьте, сколько прочитал имам",
        tarawihPagesFormat: "{n} стр.", tarawihAyah: "Аят", tarawihSurah: "Сура", close: "Закрыть")

    private static let en = VoiceCopy(
        reciteAloud: "Recite aloud", plusBadge: "Hifz+", preparing: "Getting recognition ready…",
        downloadingFormat: "Downloading the recognition model, {pct}%", listening: "Listening…", checking: "Checking…",
        listeningHint: "Recite the ayah from memory: words open as you say them",
        wordsReachedFormat: "{n} of {total} words", done: "Done", cancel: "Cancel", heardAll: "Ayah finished",
        resultCleanFormat: "No mistakes. Suggested: “{answer}”",
        suggestionFormat: "Suggested: “{answer}”", missedWords: "Missed", replacedWords: "Replaced", extraWords: "Extra",
        interrupted: "Listening was interrupted (a call or a change of headphones). You can finish and see what was heard.",
        failed: "Recognition could not start. The first download of the model needs the internet.", tryAgain: "Try again",
        noText: "There is no text to check for this ayah yet.",
        introTitle: "Recognition works on your phone",
        introBody: "Your voice is not recorded and goes nowhere. The app listens while you recite and opens the words as you say them.",
        introDownloadNote: "The model ({mb} MB) is downloaded once, then no internet is needed.", introContinue: "Continue",
        deniedTitle: "No access to the microphone",
        deniedBody: "Allow the microphone for Quran Hifz in iPhone Settings so that the app can listen to your recitation.",
        openSettings: "Open Settings",
        tarawihTitle: "Taraweeh with me", tarawihBeta: "Beta", tarawihOverline: "Ramadan",
        tarawihLead: "Mark what the imam read tonight: the pages go into your khatm.",
        tarawihManualTitle: "What the imam read", tarawihFrom: "From ayah", tarawihTo: "To ayah", tarawihSave: "Save the night",
        tarawihSavedToast: "Night saved", tarawihNights: "Nights", tarawihNightFormat: "Night {n}",
        tarawihNoNights: "No nights marked yet", tarawihSummaryFormat: "{range} · {pages}",
        tarawihFeedsKhatm: "What you mark goes into the khatm over the mushaf", tarawihMarkKhatm: "Add to khatm",
        tarawihKhatmMarked: "Khatm marked up to page", tarawihNoKhatm: "There is no khatm plan yet", tarawihDelete: "Remove the night",
        tarawihListenTitle: "Listen to the imam", tarawihListenBody: "Put the phone closer to the imam or play the broadcast. The app finds the place of the reading on the phone; no sound is recorded.",
        tarawihListenStart: "Listen", tarawihListenStop: "Finish", tarawihListening: "Listening to the imam…",
        tarawihPlaceFormat: "Now: {surah}, ayah {ayah}", tarawihReadSoFarFormat: "Read so far: {range}",
        tarawihBetaNote: "Beta: it works best with a broadcast or when the phone is close to the imam. An echoing mosque can cause mistakes, check the result.",
        tarawihBetaSwitch: "Listen to the imam (beta)", tarawihBetaSwitchNote: "Recognition in a mosque is still being tested. Marking by hand always works.",
        tarawihScreenOn: "The screen stays on while the app listens",
        tarawihAfterTitle: "Tonight's result", tarawihAfterBody: "Check the limits and save.", tarawihUseThis: "Save", tarawihAdjust: "Adjust",
        tarawihLocked: "Listening to the imam is in Hifz+", tarawihOpen: "Open", tarawihRowSubtitle: "Mark how much the imam read",
        tarawihPagesFormat: "{n} pp.", tarawihAyah: "Ayah", tarawihSurah: "Surah", close: "Close")

    private static let tg = VoiceCopy(
        reciteAloud: "Бо овоз хондан", plusBadge: "Hifz+", preparing: "Шинохтан омода мешавад…",
        downloadingFormat: "Модели шинохтан боргирӣ мешавад, {pct} %", listening: "Гӯш мекунам…", checking: "Месанҷам…",
        listeningHint: "Оятро аз ёд хонед: калимаҳо ҳангоми гуфтан кушода мешаванд",
        wordsReachedFormat: "{n} аз {total} калима", done: "Тайёр", cancel: "Бекор кардан", heardAll: "Оят хонда шуд",
        resultCleanFormat: "Бидуни хато. Пешниҳод: «{answer}»",
        suggestionFormat: "Пешниҳод: «{answer}»", missedWords: "Гузашта", replacedWords: "Иваз шуда", extraWords: "Зиёдатӣ",
        interrupted: "Гӯш кардан қатъ шуд (занг ё иваз шудани гӯшмонак). Метавонед тамом кунед ва шунидаро бинед.",
        failed: "Шинохтан оғоз нашуд. Барои боргирии аввали модел интернет лозим аст.", tryAgain: "Боз як бор",
        noText: "Барои ин оят ҳоло матни санҷиш нест.",
        introTitle: "Шинохтан дар худи телефон кор мекунад",
        introBody: "Овоз сабт намешавад ва ба ҷое фиристода намешавад. Барнома ҳангоми хондани шумо гӯш мекунад ва калимаҳоро кушода меравад.",
        introDownloadNote: "Модел ({mb} МБ) як бор боргирӣ мешавад, баъд интернет лозим нест.", introContinue: "Давом додан",
        deniedTitle: "Дастрасӣ ба микрофон нест",
        deniedBody: "Дар танзимоти iPhone микрофонро барои Quran Hifz иҷозат диҳед, то барнома хондани шуморо гӯш кунад.",
        openSettings: "Кушодани танзимот",
        tarawihTitle: "Таровеҳ бо ман", tarawihBeta: "Бета", tarawihOverline: "Рамазон",
        tarawihLead: "Қайд кунед, ки имом имшаб чӣ хонд: саҳифаҳо ба хатм меоянд.",
        tarawihManualTitle: "Имом чӣ хонд", tarawihFrom: "Аз оят", tarawihTo: "То оят", tarawihSave: "Нигоҳ доштани шаб",
        tarawihSavedToast: "Шаб нигоҳ дошта шуд", tarawihNights: "Шабҳо", tarawihNightFormat: "Шаби {n}",
        tarawihNoNights: "Ҳоло шаби қайдшуда нест", tarawihSummaryFormat: "{range} · {pages}",
        tarawihFeedsKhatm: "Қайдшуда ба хатм аз рӯи мусҳаф меравад", tarawihMarkKhatm: "Ба хатм илова кардан",
        tarawihKhatmMarked: "Хатм то саҳифа қайд шуд", tarawihNoKhatm: "Нақшаи хатм ҳоло нест", tarawihDelete: "Хориҷ кардани шаб",
        tarawihListenTitle: "Гӯш кардани имом", tarawihListenBody: "Телефонро ба имом наздиктар гузоред ё пахши мустақимро ба кор андозед. Барнома ҷои хонданро дар телефон меёбад, садо сабт намешавад.",
        tarawihListenStart: "Гӯш кардан", tarawihListenStop: "Тамом кардан", tarawihListening: "Имомро гӯш мекунам…",
        tarawihPlaceFormat: "Ҳозир: {surah}, оят {ayah}", tarawihReadSoFarFormat: "Хонда шуд: {range}",
        tarawihBetaNote: "Бета: бо пахши мустақим ё вақте телефон ба имом наздик аст беҳтар кор мекунад. Дар масҷиди пуракс хато мумкин аст, натиҷаро санҷед.",
        tarawihBetaSwitch: "Гӯш кардани имом (бета)", tarawihBetaSwitchNote: "Шинохтан дар масҷид ҳанӯз санҷида мешавад. Қайди дастӣ ҳамеша кор мекунад.",
        tarawihScreenOn: "То даме ки барнома гӯш мекунад, экран хомӯш намешавад",
        tarawihAfterTitle: "Натиҷаи шаб", tarawihAfterBody: "Ҳудудро санҷед ва нигоҳ доред.", tarawihUseThis: "Нигоҳ доштан", tarawihAdjust: "Ислоҳ кардан",
        tarawihLocked: "Гӯш кардани имом дар Hifz+ аст", tarawihOpen: "Кушодан", tarawihRowSubtitle: "Қайд кунед, ки имом чӣ қадар хонд",
        tarawihPagesFormat: "{n} саҳ.", tarawihAyah: "Оят", tarawihSurah: "Сура", close: "Пӯшидан")

    private static let uz = VoiceCopy(
        reciteAloud: "Ovoz chiqarib o‘qish", plusBadge: "Hifz+", preparing: "Aniqlash tayyorlanmoqda…",
        downloadingFormat: "Aniqlash modeli yuklanmoqda, {pct} %", listening: "Tinglayapman…", checking: "Tekshiryapman…",
        listeningHint: "Oyatni yoddan o‘qing: so‘zlar aytganingiz sari ochiladi",
        wordsReachedFormat: "{total} ta so‘zdan {n} tasi", done: "Tayyor", cancel: "Bekor qilish", heardAll: "Oyat o‘qib bo‘lindi",
        resultCleanFormat: "Xatosiz. Taklif: «{answer}»",
        suggestionFormat: "Taklif: «{answer}»", missedWords: "Tushib qolgan", replacedWords: "Almashgan", extraWords: "Ortiqcha",
        interrupted: "Tinglash to‘xtadi (qo‘ng‘iroq yoki quloqchin almashdi). Tugatib, eshitilganini ko‘rishingiz mumkin.",
        failed: "Aniqlashni ishga tushirib bo‘lmadi. Modelni birinchi marta yuklash uchun internet kerak.", tryAgain: "Yana bir bor",
        noText: "Bu oyat uchun hozircha tekshiruv matni yo‘q.",
        introTitle: "Aniqlash telefoningizning o‘zida ishlaydi",
        introBody: "Ovozingiz yozib olinmaydi va hech qayerga yuborilmaydi. Ilova siz o‘qiyotganda tinglaydi va so‘zlarni ochib boradi.",
        introDownloadNote: "Model ({mb} MB) bir marta yuklanadi, keyin internet kerak emas.", introContinue: "Davom etish",
        deniedTitle: "Mikrofonga ruxsat yo‘q",
        deniedBody: "Ilova o‘qishingizni tinglashi uchun iPhone sozlamalarida Quran Hifz uchun mikrofonga ruxsat bering.",
        openSettings: "Sozlamalarni ochish",
        tarawihTitle: "Taroveh men bilan", tarawihBeta: "Beta", tarawihOverline: "Ramazon",
        tarawihLead: "Imom bugun kechasi nima o‘qiganini belgilang: sahifalar xatmga qo‘shiladi.",
        tarawihManualTitle: "Imom nima o‘qidi", tarawihFrom: "Oyatdan", tarawihTo: "Oyatgacha", tarawihSave: "Kechani saqlash",
        tarawihSavedToast: "Kecha saqlandi", tarawihNights: "Kechalar", tarawihNightFormat: "{n}-kecha",
        tarawihNoNights: "Hozircha belgilangan kecha yo‘q", tarawihSummaryFormat: "{range} · {pages}",
        tarawihFeedsKhatm: "Belgilangan mushaf bo‘yicha xatmga qo‘shiladi", tarawihMarkKhatm: "Xatmga qo‘shish",
        tarawihKhatmMarked: "Xatm shu sahifagacha belgilandi", tarawihNoKhatm: "Xatm rejasi hozircha yo‘q", tarawihDelete: "Kechani olib tashlash",
        tarawihListenTitle: "Imomni tinglash", tarawihListenBody: "Telefonni imomga yaqinroq qo‘ying yoki jonli efirni yoqing. Ilova o‘qilayotgan joyni telefonda aniqlaydi, tovush yozib olinmaydi.",
        tarawihListenStart: "Tinglash", tarawihListenStop: "Tugatish", tarawihListening: "Imomni tinglayapman…",
        tarawihPlaceFormat: "Hozir: {surah}, {ayah}-oyat", tarawihReadSoFarFormat: "O‘qildi: {range}",
        tarawihBetaNote: "Beta: jonli efir bilan yoki telefon imomga yaqin bo‘lganda yaxshiroq ishlaydi. Aks-sado bo‘lgan masjidda xato bo‘lishi mumkin, natijani tekshiring.",
        tarawihBetaSwitch: "Imomni tinglash (beta)", tarawihBetaSwitchNote: "Masjidda aniqlash hali sinovdan o‘tmoqda. Qo‘lda belgilash doim ishlaydi.",
        tarawihScreenOn: "Ilova tinglayotganda ekran o‘chmaydi",
        tarawihAfterTitle: "Kecha natijasi", tarawihAfterBody: "Chegaralarni tekshiring va saqlang.", tarawihUseThis: "Saqlash", tarawihAdjust: "Tuzatish",
        tarawihLocked: "Imomni tinglash Hifz+ da", tarawihOpen: "Ochish", tarawihRowSubtitle: "Imom qancha o‘qiganini belgilang",
        tarawihPagesFormat: "{n} bet", tarawihAyah: "Oyat", tarawihSurah: "Sura", close: "Yopish")

    private static let tr = VoiceCopy(
        reciteAloud: "Sesli oku", plusBadge: "Hifz+", preparing: "Tanıma hazırlanıyor…",
        downloadingFormat: "Tanıma modeli indiriliyor, %{pct}", listening: "Dinliyorum…", checking: "Denetliyorum…",
        listeningHint: "Ayeti ezberden okuyun: kelimeler söylediğiniz gibi açılır",
        wordsReachedFormat: "{total} kelimeden {n}", done: "Bitti", cancel: "Vazgeç", heardAll: "Ayet okundu",
        resultCleanFormat: "Hatasız. Öneri: “{answer}”",
        suggestionFormat: "Öneri: “{answer}”", missedWords: "Atlanan", replacedWords: "Değişen", extraWords: "Fazla",
        interrupted: "Dinleme kesildi (arama veya kulaklık değişti). Bitirip duyulanı görebilirsiniz.",
        failed: "Tanıma başlatılamadı. Modelin ilk indirilmesi için internet gerekir.", tryAgain: "Tekrar dene",
        noText: "Bu ayet için henüz denetim metni yok.",
        introTitle: "Tanıma telefonunuzda çalışır",
        introBody: "Sesiniz kaydedilmez ve hiçbir yere gönderilmez. Uygulama siz okurken dinler ve kelimeleri okudukça açar.",
        introDownloadNote: "Model ({mb} MB) bir kez indirilir, sonra internet gerekmez.", introContinue: "Devam",
        deniedTitle: "Mikrofona erişim yok",
        deniedBody: "Uygulamanın okumanızı dinleyebilmesi için iPhone Ayarları’nda Quran Hifz için mikrofona izin verin.",
        openSettings: "Ayarları aç",
        tarawihTitle: "Teravih benimle", tarawihBeta: "Beta", tarawihOverline: "Ramazan",
        tarawihLead: "İmamın bu gece ne okuduğunu işaretleyin: sayfalar hatminize eklenir.",
        tarawihManualTitle: "İmam ne okudu", tarawihFrom: "Ayetten", tarawihTo: "Ayete kadar", tarawihSave: "Geceyi kaydet",
        tarawihSavedToast: "Gece kaydedildi", tarawihNights: "Geceler", tarawihNightFormat: "{n}. gece",
        tarawihNoNights: "Henüz işaretlenmiş gece yok", tarawihSummaryFormat: "{range} · {pages}",
        tarawihFeedsKhatm: "İşaretlenenler mushaf üzerindeki hatme eklenir", tarawihMarkKhatm: "Hatme ekle",
        tarawihKhatmMarked: "Hatim şu sayfaya kadar işaretlendi", tarawihNoKhatm: "Henüz hatim planı yok", tarawihDelete: "Geceyi kaldır",
        tarawihListenTitle: "İmamı dinle", tarawihListenBody: "Telefonu imama yaklaştırın veya yayını açın. Uygulama okunan yeri telefonda bulur, ses kaydedilmez.",
        tarawihListenStart: "Dinle", tarawihListenStop: "Bitir", tarawihListening: "İmamı dinliyorum…",
        tarawihPlaceFormat: "Şimdi: {surah}, {ayah}. ayet", tarawihReadSoFarFormat: "Okunan: {range}",
        tarawihBetaNote: "Beta: yayınla veya telefon imama yakınken en iyi çalışır. Yankılı bir camide hatalar olabilir, sonucu kontrol edin.",
        tarawihBetaSwitch: "İmamı dinle (beta)", tarawihBetaSwitchNote: "Camide tanıma hâlâ deneniyor. Elle işaretleme her zaman çalışır.",
        tarawihScreenOn: "Uygulama dinlerken ekran kapanmaz",
        tarawihAfterTitle: "Gecenin sonucu", tarawihAfterBody: "Sınırları kontrol edip kaydedin.", tarawihUseThis: "Kaydet", tarawihAdjust: "Düzelt",
        tarawihLocked: "İmamı dinlemek Hifz+ içinde", tarawihOpen: "Aç", tarawihRowSubtitle: "İmamın ne kadar okuduğunu işaretleyin",
        tarawihPagesFormat: "{n} sf.", tarawihAyah: "Ayet", tarawihSurah: "Sure", close: "Kapat")
}
