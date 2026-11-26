package tj.app.quran_todo.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage

/**
 * Strings of the translation feed (task L) in the five app languages: the entrance on the Quran tab, the edge indicator of the khatm,
 * the actions of the screen and its quiet failures. Texts with values are patterns with `{juz}`, `{percent}`, `{page}` placeholders.
 * The screen itself has no explanations: most of these are accessibility labels and the buttons of the actions.
 *
 * The Tajik, Uzbek and Turkish wording should be checked by a native speaker.
 */
@Immutable
data class FeedCopy(
    val language: AppLanguage,
    /** The entrance on the Quran tab and the title of the screen for accessibility. */
    val title: String,
    /** The quiet row on the Quran tab that opens the feed. */
    val entry: String,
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
) {
    fun juz(juz: Int, percent: Int): String = juzPattern.replace("{juz}", juz.toString()).replace("{percent}", percent.toString())

    fun plan(percent: Int): String = planPattern.replace("{percent}", percent.toString())

    fun markKhatm(page: Int): String = markKhatmPattern.replace("{page}", page.toString())

    fun ayah(reference: String): String = ayahPattern.replace("{ref}", reference)
}

@Composable
fun rememberFeedCopy(language: AppLanguage = LocalAppLanguage.current): FeedCopy = remember(language) { feedCopy(language) }

fun feedCopy(language: AppLanguage): FeedCopy = when (language) {
    AppLanguage.RU -> FeedCopy(
        language = language,
        title = "Лента",
        entry = "Читать перевод лентой",
        juzPattern = "Джуз {juz} · {percent} %",
        planPattern = "План хатма · {percent} %",
        markKhatmPattern = "Отметить хатм до стр. {page}",
        khatmMarked = "Хатм отмечен",
        khatmFailed = "Не удалось сохранить",
        listen = "Слушать аят",
        listenTranslation = "Слушать перевод",
        stopTranslation = "Остановить чтение перевода",
        share = "Поделиться",
        wallpaper = "Обои",
        openInReader = "Открыть в чтении",
        back = "Назад",
        ayahPattern = "Аят {ref}",
        loadFailed = "Не удалось загрузить текст",
        noTranslation = "Перевода этого аята нет на телефоне",
        retry = "Повторить",
        voiceMissing = "На телефоне нет голоса для этого языка",
        locked = "Входит в Hifz+",
    )

    AppLanguage.EN -> FeedCopy(
        language = language,
        title = "Feed",
        entry = "Read the translation as a feed",
        juzPattern = "Juz {juz} · {percent}%",
        planPattern = "Khatm plan · {percent}%",
        markKhatmPattern = "Mark khatm up to page {page}",
        khatmMarked = "Khatm marked",
        khatmFailed = "Could not save",
        listen = "Listen to the ayah",
        listenTranslation = "Listen to the translation",
        stopTranslation = "Stop reading the translation",
        share = "Share",
        wallpaper = "Wallpaper",
        openInReader = "Open in the reader",
        back = "Back",
        ayahPattern = "Ayah {ref}",
        loadFailed = "Could not load the text",
        noTranslation = "This ayah has no translation on the phone",
        retry = "Try again",
        voiceMissing = "No voice for this language on the phone",
        locked = "Part of Hifz+",
    )

    AppLanguage.TG -> FeedCopy(
        language = language,
        title = "Лента",
        entry = "Тарҷумаро ҳамчун лента хондан",
        juzPattern = "Ҷузъ {juz} · {percent} %",
        planPattern = "Нақшаи хатм · {percent} %",
        markKhatmPattern = "Хатмро то саҳ. {page} қайд кунед",
        khatmMarked = "Хатм қайд шуд",
        khatmFailed = "Захира нашуд",
        listen = "Шунидани оят",
        listenTranslation = "Шунидани тарҷума",
        stopTranslation = "Қатъи хондани тарҷума",
        share = "Мубодила",
        wallpaper = "Тасвири замина",
        openInReader = "Кушодан дар хониш",
        back = "Бозгашт",
        ayahPattern = "Оят {ref}",
        loadFailed = "Матн бор нашуд",
        noTranslation = "Тарҷумаи ин оят дар телефон нест",
        retry = "Бори дигар",
        voiceMissing = "Дар телефон барои ин забон овоз нест",
        locked = "Дар Hifz+ ҳаст",
    )

    AppLanguage.UZ -> FeedCopy(
        language = language,
        title = "Lenta",
        entry = "Tarjimani lenta shaklida o‘qish",
        juzPattern = "{juz}-juz · {percent} %",
        planPattern = "Xatm rejasi · {percent} %",
        markKhatmPattern = "Xatmni {page}-betgacha belgilash",
        khatmMarked = "Xatm belgilandi",
        khatmFailed = "Saqlab bo‘lmadi",
        listen = "Oyatni tinglash",
        listenTranslation = "Tarjimani tinglash",
        stopTranslation = "Tarjimani o‘qishni to‘xtatish",
        share = "Ulashish",
        wallpaper = "Fon rasmi",
        openInReader = "O‘qishda ochish",
        back = "Orqaga",
        ayahPattern = "Oyat {ref}",
        loadFailed = "Matnni yuklab bo‘lmadi",
        noTranslation = "Bu oyatning tarjimasi telefonda yo‘q",
        retry = "Qayta urinish",
        voiceMissing = "Telefonda bu til uchun ovoz yo‘q",
        locked = "Hifz+ tarkibida",
    )

    AppLanguage.TR -> FeedCopy(
        language = language,
        title = "Akış",
        entry = "Mealı akış olarak oku",
        juzPattern = "{juz}. cüz · %{percent}",
        planPattern = "Hatim planı · %{percent}",
        markKhatmPattern = "Hatmi {page}. sayfaya kadar işaretle",
        khatmMarked = "Hatim işaretlendi",
        khatmFailed = "Kaydedilemedi",
        listen = "Ayeti dinle",
        listenTranslation = "Mealı dinle",
        stopTranslation = "Meal okumayı durdur",
        share = "Paylaş",
        wallpaper = "Duvar kağıdı",
        openInReader = "Okumada aç",
        back = "Geri",
        ayahPattern = "Ayet {ref}",
        loadFailed = "Metin yüklenemedi",
        noTranslation = "Bu ayetin meali telefonda yok",
        retry = "Tekrar dene",
        voiceMissing = "Telefonda bu dil için ses yok",
        locked = "Hifz+ içinde",
    )
}
