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
    let close: String
    // Finding where the person is reading (P4), and the row of the ayah sheet
    let locating: String
    let readFromHere: String

    func wordsReached(_ n: Int, of total: Int) -> String {
        wordsReachedFormat.replacingOccurrences(of: "{n}", with: "\(n)").replacingOccurrences(of: "{total}", with: "\(total)")
    }
    func downloading(_ percent: Int) -> String { downloadingFormat.replacingOccurrences(of: "{pct}", with: "\(percent)") }
    func resultClean(_ answer: String) -> String { resultCleanFormat.replacingOccurrences(of: "{answer}", with: answer) }
    func suggestion(_ answer: String) -> String { suggestionFormat.replacingOccurrences(of: "{answer}", with: answer) }
    func introDownload(megabytes: Int) -> String { introDownloadNote.replacingOccurrences(of: "{mb}", with: "\(megabytes)") }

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
        close: "Закрыть",
        locating: "Ищу, где вы читаете…", readFromHere: "Читать голосом отсюда")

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
        close: "Close",
        locating: "Finding where you are reading…", readFromHere: "Read by voice from here")

    private static let tg = VoiceCopy(
        reciteAloud: "Бо овоз хондан", plusBadge: "Hifz+", preparing: "Шинохтан омода мешавад…",
        downloadingFormat: "Модели шинохтан боргирӣ мешавад, {pct} %", listening: "Гӯш мекунам…", checking: "Месанҷам…",
        listeningHint: "Оятро аз ёд хонед: калимаҳо ҳангоми гуфтан кушода мешаванд",
        wordsReachedFormat: "{n} аз {total} калима", done: "Анҷом", cancel: "Бекор кардан", heardAll: "Оят хонда шуд",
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
        close: "Пӯшидан",
        locating: "Ҷои хондани шуморо меҷӯям…", readFromHere: "Аз ин ҷо бо овоз хондан")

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
        close: "Yopish",
        locating: "Qayerdan o‘qiyotganingizni qidiryapman…", readFromHere: "Bu yerdan ovoz bilan o‘qish")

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
        close: "Kapat",
        locating: "Nerede okuduğunuzu arıyorum…", readFromHere: "Buradan sesli oku")
}
