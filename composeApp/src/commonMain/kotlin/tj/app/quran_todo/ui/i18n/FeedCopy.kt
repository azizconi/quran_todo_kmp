package tj.app.quran_todo.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage

/**
 * Strings of «Meanings: ayah by ayah» (the former translation feed, task L) in the five app languages: the entrance on the Quran tab, the edge indicator of the khatm,
 * the actions of the screen and its quiet failures. Texts with values are patterns with `{juz}`, `{percent}`, `{page}` placeholders.
 * The screen itself has no explanations: most of these are accessibility labels and the buttons of the actions.
 *
 * The Tajik, Uzbek and Turkish wording should be checked by a native speaker.
 */
@Immutable
data class FeedCopy(
    val language: AppLanguage,
    /** The full name of the feature: the card on the Quran tab and the title of the screen for accessibility. */
    val title: String,
    /** The short name for buttons. */
    val short: String,
    /** The quiet row on the Quran tab that opens the feed (the full name). */
    val entry: String,
    /** One plain line under the name on the card: what the screen is. */
    val summary: String,
    /** Pattern with `{name}` and `{ref}`: "Continue · Al-Baqarah, 2:255". */
    val continuePattern: String,
    /** Pattern with `{name}`: "From the start · Al-Fatihah" (the first use, the line of [FeedViewModel.startLabel]). */
    val fromStartPattern: String,
    /** Pattern with `{name}`: the button of the card on a first use, "Start · Al-Fatihah". */
    val beginPattern: String,
    /** The second button of the card and the title of the picker: "Choose a surah". */
    val pickSurah: String,
    /** Pattern with `{ref}`, `{juz}` and `{percent}`: the second line of the title, "2:255 · juz 3 · 12%". */
    val placePattern: String,
    /** The accessibility hint of the title button that opens the picker. */
    val choosePlace: String,
    /** The accessibility label of the "more" menu. */
    val menu: String,
    /** The menu item that opens the explanation of the feature. */
    val howItWorks: String,
    val close: String,
    /** The buttons that do what the swipe up and down does. */
    /** The menu item that shows or hides the Arabic text (a tap on the page does the same). */
    val arabicText: String,
    val previousAyah: String,
    val nextAyah: String,
    /** Pattern with `{juz}` and `{percent}`: what a touch on the edge indicator says ("Juz 3 · 7 %"). */
    val juzPattern: String,
    /** Pattern with `{percent}`: the second line of the touch when a khatm plan exists. */
    val planPattern: String,
    /** Pattern with `{page}`: the quiet button "mark the khatm up to the page". */
    val markKhatmPattern: String,
    val khatmMarked: String,
    val khatmFailed: String,
    // Actions
    val listen: String,
    val listenTranslation: String,
    val stopTranslation: String,
    val share: String,
    val wallpaper: String,
    val openInReader: String,
    val back: String,
    /** Pattern with `{ref}`: the accessibility label of an ayah ("Ayah 2:153"). */
    val ayahPattern: String,
    // Quiet failures
    val loadFailed: String,
    val noTranslation: String,
    val retry: String,
    val voiceMissing: String,
    val locked: String,
    // Package QS: «Листать» as in the mockups
    /** The accessibility label of the back button (a chevron) and of the close of the picker. */
    val backToQuran: String,
    /** The bottom bar button on Android: «Сохранить» / «Сохранено». */
    val save: String,
    val saved: String,
    // The picker «Перейти»
    val goSearchHint: String,
    val chipStart: String,
    val chipPlace: String,
    val chipDay: String,
    /** Pattern with `{name}`, `{count}` and `{juz}`: "Al-Baqarah · 286 ayahs · juz 3". */
    val goInfoPattern: String,
    /** Pattern with `{ref}`: the button "Scroll from 2:255". */
    val goButtonPattern: String,
    // The end of a surah
    /** Pattern with `{name}`: the chip "Al-Fatihah is read". */
    val endReadPattern: String,
    val endNext: String,
    /** Pattern with `{name}` and `{count}`: "Al-Baqarah · 286 ayahs". */
    val endNextPattern: String,
    /** Pattern with `{ref}`: the peek under the end page, "Keep scrolling · 2:1". */
    val endPeekPattern: String,
) {
    fun goInfo(name: String, count: String, juz: Int): String =
        goInfoPattern.replace("{name}", name).replace("{count}", count).replace("{juz}", juz.toString())

    fun goButton(reference: String): String = goButtonPattern.replace("{ref}", reference)

    fun endRead(name: String): String = endReadPattern.replace("{name}", name)

    fun endNextLine(name: String, count: String): String = endNextPattern.replace("{name}", name).replace("{count}", count)

    fun endPeek(reference: String): String = endPeekPattern.replace("{ref}", reference)

    fun juz(juz: Int, percent: Int): String = juzPattern.replace("{juz}", juz.toString()).replace("{percent}", percent.toString())

    fun plan(percent: Int): String = planPattern.replace("{percent}", percent.toString())

    fun markKhatm(page: Int): String = markKhatmPattern.replace("{page}", page.toString())

    fun ayah(reference: String): String = ayahPattern.replace("{ref}", reference)

    fun continueFrom(name: String, reference: String): String = continuePattern.replace("{name}", name).replace("{ref}", reference)

    fun fromStart(name: String): String = fromStartPattern.replace("{name}", name)

    fun begin(name: String): String = beginPattern.replace("{name}", name)

    fun place(reference: String, juz: Int, percent: Int): String =
        placePattern.replace("{ref}", reference).replace("{juz}", juz.toString()).replace("{percent}", percent.toString())
}

@Composable
fun rememberFeedCopy(language: AppLanguage = LocalAppLanguage.current): FeedCopy = remember(language) { feedCopy(language) }

fun feedCopy(language: AppLanguage): FeedCopy = when (language) {
    AppLanguage.RU -> FeedCopy(
        language = language,
        title = "Листать",
        short = "Листать",
        entry = "Листать",
        summary = "Один аят на экране: перевод крупно, арабский над ним.",
        continuePattern = "Продолжить · {name}, {ref}",
        fromStartPattern = "С начала · {name}",
        beginPattern = "Начать · {name}",
        pickSurah = "Выбрать суру",
        placePattern = "{ref} · джуз {juz} · {percent} %",
        choosePlace = "Выбрать суру и аят",
        menu = "Меню",
        howItWorks = "Как это работает",
        close = "Закрыть",
        arabicText = "Арабский текст",
        previousAyah = "Предыдущий аят",
        nextAyah = "Следующий аят",
        juzPattern = "Джуз {juz} · {percent} %",
        planPattern = "План хатма · {percent} %",
        markKhatmPattern = "Отметить хатм до страницы {page}",
        khatmMarked = "Хатм отмечен",
        khatmFailed = "Не удалось сохранить",
        listen = "Слушать",
        listenTranslation = "Перевод вслух",
        stopTranslation = "Остановить",
        share = "Поделиться",
        wallpaper = "Обои",
        openInReader = "В тексте",
        back = "Назад",
        ayahPattern = "Аят {ref}",
        loadFailed = "Не удалось загрузить текст",
        noTranslation = "Перевода этого аята нет на телефоне",
        retry = "Ещё раз",
        voiceMissing = "На телефоне нет голоса для этого языка",
        locked = "Входит в Hifz+",
        backToQuran = "Назад к Корану",
        save = "Сохранить",
        saved = "Сохранено",
        goSearchHint = "Сура или номер, например 2:255",
        chipStart = "Начало суры",
        chipPlace = "Где остановились",
        chipDay = "Аят дня",
        goInfoPattern = "{name} · {count} · джуз {juz}",
        goButtonPattern = "Листать с {ref}",
        endReadPattern = "{name} прочитана",
        endNext = "Следующая сура",
        endNextPattern = "{name} · {count}",
        endPeekPattern = "Листайте дальше · {ref}",
    )

    AppLanguage.EN -> FeedCopy(
        language = language,
        title = "Scroll",
        short = "Scroll",
        entry = "Scroll",
        summary = "One ayah on the screen: the translation large, the Arabic above it.",
        continuePattern = "Continue · {name}, {ref}",
        fromStartPattern = "From the start · {name}",
        beginPattern = "Start · {name}",
        pickSurah = "Choose a surah",
        placePattern = "{ref} · juz {juz} · {percent}%",
        choosePlace = "Choose a surah and an ayah",
        menu = "Menu",
        howItWorks = "How it works",
        close = "Close",
        arabicText = "Arabic text",
        previousAyah = "Previous ayah",
        nextAyah = "Next ayah",
        juzPattern = "Juz {juz} · {percent}%",
        planPattern = "Khatm plan · {percent}%",
        markKhatmPattern = "Mark khatm up to page {page}",
        khatmMarked = "Khatm marked",
        khatmFailed = "Could not save",
        listen = "Listen",
        listenTranslation = "Translation aloud",
        stopTranslation = "Stop",
        share = "Share",
        wallpaper = "Wallpaper",
        openInReader = "In the text",
        back = "Back",
        ayahPattern = "Ayah {ref}",
        loadFailed = "Could not load the text",
        noTranslation = "This ayah has no translation on the phone",
        retry = "Retry",
        voiceMissing = "No voice for this language on the phone",
        locked = "Part of Hifz+",
        backToQuran = "Back to the Quran",
        save = "Save",
        saved = "Saved",
        goSearchHint = "Surah or number, e.g. 2:255",
        chipStart = "Start of surah",
        chipPlace = "Where I stopped",
        chipDay = "Ayah of the day",
        goInfoPattern = "{name} · {count} · juz {juz}",
        goButtonPattern = "Scroll from {ref}",
        endReadPattern = "{name} is read",
        endNext = "Next surah",
        endNextPattern = "{name} · {count}",
        endPeekPattern = "Keep scrolling · {ref}",
    )

    AppLanguage.TG -> FeedCopy(
        language = language,
        title = "Варақ задан",
        short = "Варақ задан",
        entry = "Варақ задан",
        summary = "Як оят дар экран: тарҷума калон, арабӣ болояш.",
        continuePattern = "Давом додан · {name}, {ref}",
        fromStartPattern = "Аз аввал · {name}",
        beginPattern = "Оғоз кардан · {name}",
        pickSurah = "Сураро интихоб кунед",
        placePattern = "{ref} · ҷузъ {juz} · {percent} %",
        choosePlace = "Сура ва оятро интихоб кунед",
        menu = "Меню",
        howItWorks = "Чӣ тавр кор мекунад",
        close = "Бастан",
        arabicText = "Матни арабӣ",
        previousAyah = "Ояти қаблӣ",
        nextAyah = "Ояти навбатӣ",
        juzPattern = "Ҷузъ {juz} · {percent} %",
        planPattern = "Нақшаи хатм · {percent} %",
        markKhatmPattern = "Хатмро то саҳ. {page} қайд кунед",
        khatmMarked = "Хатм қайд шуд",
        khatmFailed = "Захира нашуд",
        listen = "Шунидан",
        listenTranslation = "Тарҷума бо овоз",
        stopTranslation = "Қатъ кардан",
        share = "Мубодила",
        wallpaper = "Тасвири замина",
        openInReader = "Дар матн",
        back = "Бозгашт",
        ayahPattern = "Оят {ref}",
        loadFailed = "Матн бор нашуд",
        noTranslation = "Тарҷумаи ин оят дар телефон нест",
        retry = "Бори дигар",
        voiceMissing = "Дар телефон барои ин забон овоз нест",
        locked = "Дар Hifz+ ҳаст",
        backToQuran = "Бозгашт ба Қуръон",
        save = "Нигоҳ доштан",
        saved = "Нигоҳ дошта шуд",
        goSearchHint = "Сура ё рақам, масалан 2:255",
        chipStart = "Аввали сура",
        chipPlace = "Ҷое ки истодем",
        chipDay = "Ояти рӯз",
        goInfoPattern = "{name} · {count} · ҷузъ {juz}",
        goButtonPattern = "Варақ задан аз {ref}",
        endReadPattern = "{name} хонда шуд",
        endNext = "Сураи навбатӣ",
        endNextPattern = "{name} · {count}",
        endPeekPattern = "Варақ занед · {ref}",
    )

    AppLanguage.UZ -> FeedCopy(
        language = language,
        title = "Varaqlash",
        short = "Varaqlash",
        entry = "Varaqlash",
        summary = "Ekranda bitta oyat: tarjima yirik, arabcha matn uning tepasida.",
        continuePattern = "Davom etish · {name}, {ref}",
        fromStartPattern = "Boshidan · {name}",
        beginPattern = "Boshlash · {name}",
        pickSurah = "Surani tanlash",
        placePattern = "{ref} · {juz}-juz · {percent} %",
        choosePlace = "Sura va oyatni tanlash",
        menu = "Menyu",
        howItWorks = "Qanday ishlaydi",
        close = "Yopish",
        arabicText = "Arab matni",
        previousAyah = "Oldingi oyat",
        nextAyah = "Keyingi oyat",
        juzPattern = "{juz}-juz · {percent} %",
        planPattern = "Xatm rejasi · {percent} %",
        markKhatmPattern = "Xatmni {page}-betgacha belgilash",
        khatmMarked = "Xatm belgilandi",
        khatmFailed = "Saqlab bo‘lmadi",
        listen = "Tinglash",
        listenTranslation = "Tarjima ovozda",
        stopTranslation = "To‘xtatish",
        share = "Ulashish",
        wallpaper = "Fon rasmi",
        openInReader = "Matnda",
        back = "Orqaga",
        ayahPattern = "Oyat {ref}",
        loadFailed = "Matnni yuklab bo‘lmadi",
        noTranslation = "Bu oyatning tarjimasi telefonda yo‘q",
        retry = "Qayta urinish",
        voiceMissing = "Telefonda bu til uchun ovoz yo‘q",
        locked = "Hifz+ tarkibida",
        backToQuran = "Qur’onga qaytish",
        save = "Saqlash",
        saved = "Saqlandi",
        goSearchHint = "Sura yoki raqam, masalan 2:255",
        chipStart = "Sura boshi",
        chipPlace = "Qolgan joy",
        chipDay = "Kun oyati",
        goInfoPattern = "{name} · {count} · {juz}-juz",
        goButtonPattern = "{ref} dan varaqlash",
        endReadPattern = "{name} o‘qildi",
        endNext = "Keyingi sura",
        endNextPattern = "{name} · {count}",
        endPeekPattern = "Varaqlang · {ref}",
    )

    AppLanguage.TR -> FeedCopy(
        language = language,
        title = "Kaydır",
        short = "Kaydır",
        entry = "Kaydır",
        summary = "Ekranda tek bir ayet: çeviri büyük, Arapça metin üstünde.",
        continuePattern = "Devam et · {name}, {ref}",
        fromStartPattern = "Baştan · {name}",
        beginPattern = "Başla · {name}",
        pickSurah = "Sure seç",
        placePattern = "{ref} · {juz}. cüz · %{percent}",
        choosePlace = "Sure ve ayet seç",
        menu = "Menü",
        howItWorks = "Nasıl çalışır",
        close = "Kapat",
        arabicText = "Arapça metin",
        previousAyah = "Önceki ayet",
        nextAyah = "Sonraki ayet",
        juzPattern = "{juz}. cüz · %{percent}",
        planPattern = "Hatim planı · %{percent}",
        markKhatmPattern = "Hatmi {page}. sayfaya kadar işaretle",
        khatmMarked = "Hatim işaretlendi",
        khatmFailed = "Kaydedilemedi",
        listen = "Dinle",
        listenTranslation = "Meal sesli",
        stopTranslation = "Durdur",
        share = "Paylaş",
        wallpaper = "Duvar kağıdı",
        openInReader = "Metinde",
        back = "Geri",
        ayahPattern = "Ayet {ref}",
        loadFailed = "Metin yüklenemedi",
        noTranslation = "Bu ayetin meali telefonda yok",
        retry = "Tekrar dene",
        voiceMissing = "Telefonda bu dil için ses yok",
        locked = "Hifz+ içinde",
        backToQuran = "Kur’an’a dön",
        save = "Kaydet",
        saved = "Kaydedildi",
        goSearchHint = "Sure veya numara, örn. 2:255",
        chipStart = "Sure başı",
        chipPlace = "Kaldığım yer",
        chipDay = "Günün ayeti",
        goInfoPattern = "{name} · {count} · {juz}. cüz",
        goButtonPattern = "{ref} yerinden kaydır",
        endReadPattern = "{name} okundu",
        endNext = "Sonraki sure",
        endNextPattern = "{name} · {count}",
        endPeekPattern = "Kaydırmaya devam · {ref}",
    )
}
