package tj.app.quran_todo.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage

/**
 * The words of the new sheet "Translation" (docs/redesign/TRANSLATION_PICKER_PLAN.md section 4): the live example, the chips, the
 * cards of editions, "About the translation" and the screen of languages. Plain, short words. Patterns use `{n}`, `{host}`,
 * `{surah}`, `{range}`. The Tajik, Uzbek and Turkish wording should be read by a native speaker.
 */
@Immutable
data class TranslationPickerCopy(
    val language: AppLanguage,
    val title: String,
    val close: String,
    val done: String,
    val back: String,
    /** Pattern with `{n}`: the last chip ("All languages . 24"). */
    val allLanguagesChip: String,
    /** The example could not be had (no network and the edition is not on the phone). */
    val noNetwork: String,
    val inApp: String,
    val downloaded: String,
    val downloading: String,
    val selected: String,
    /** The accessibility label of the (i) button. */
    val aboutButton: String,
    // About the translation
    val aboutTitle: String,
    val selectedNow: String,
    val madeBy: String,
    val reviewedBy: String,
    val reads: String,
    val source: String,
    /** Pattern with `{host}`: the source of an edition that is on the phone. */
    val sourceOnPhone: String,
    /** Pattern with `{host}`: the source of an edition that is not on the phone yet. */
    val sourceOnline: String,
    /** Pattern with `{surah}` and `{range}`: "Sounds like . Al-Ikhlas 2-4". */
    val soundsLike: String,
    val readWith: String,
    val report: String,
    // Languages
    val languagesTitle: String,
    val languageSearch: String,
    val forYou: String,
    val allLanguages: String,
    val selectedMark: String,
    val noLanguage: String,
    private val editionWord: (Int) -> String,
) {
    private fun String.fill(vararg values: Pair<String, Any>): String {
        var text = this
        values.forEach { (name, value) -> text = text.replace("{$name}", value.toString()) }
        return text
    }

    /** "3 editions" in the grammar of the language. */
    fun editionCount(n: Int): String = "$n ${editionWord(n)}"

    fun allLanguagesLabel(n: Int): String = allLanguagesChip.fill("n" to n)

    /** The line of a tile of the screen of languages: "3 editions . selected". */
    fun tileCount(n: Int, isSelected: Boolean): String = editionCount(n) + if (isSelected) " · $selectedMark" else ""

    fun sourceLine(host: String, onPhone: Boolean): String = (if (onPhone) sourceOnPhone else sourceOnline).fill("host" to host)

    fun soundsLikeLabel(surahName: String, range: String): String = soundsLike.fill("surah" to surahName, "range" to range)
}

private fun ruEditions(n: Int): String {
    val last = n % 10
    val tail = n % 100
    return when {
        last == 1 && tail != 11 -> "издание"
        last in 2..4 && tail !in 12..14 -> "издания"
        else -> "изданий"
    }
}

fun translationPickerCopy(language: AppLanguage): TranslationPickerCopy = when (language) {
    AppLanguage.RU -> TranslationPickerCopy(
        language = language,
        title = "Перевод смыслов",
        close = "Закрыть",
        done = "Готово",
        back = "Назад",
        allLanguagesChip = "Все языки · {n}",
        noNetwork = "Нет сети",
        inApp = "В приложении",
        downloaded = "Скачано",
        downloading = "Загружаем",
        selected = "Выбрано",
        aboutButton = "Подробнее о переводе",
        aboutTitle = "О переводе",
        selectedNow = "Сейчас выбран",
        madeBy = "Кто сделал",
        reviewedBy = "Кто проверил",
        reads = "Как читается",
        source = "Источник",
        sourceOnPhone = "{host} · в приложении",
        sourceOnline = "{host} · по сети",
        soundsLike = "Как звучит · {surah} {range}",
        readWith = "Читать с этим переводом",
        report = "Нашли ошибку? Сообщить",
        languagesTitle = "Язык перевода",
        languageSearch = "Найти язык",
        forYou = "Для вас",
        allLanguages = "Все языки",
        selectedMark = "выбран",
        noLanguage = "Такого языка пока нет",
        editionWord = ::ruEditions,
    )
    AppLanguage.EN -> TranslationPickerCopy(
        language = language,
        title = "Translation",
        close = "Close",
        done = "Done",
        back = "Back",
        allLanguagesChip = "All languages · {n}",
        noNetwork = "No network",
        inApp = "In the app",
        downloaded = "Downloaded",
        downloading = "Downloading",
        selected = "Selected",
        aboutButton = "About this translation",
        aboutTitle = "About the translation",
        selectedNow = "Selected now",
        madeBy = "Made by",
        reviewedBy = "Checked by",
        reads = "How it reads",
        source = "Source",
        sourceOnPhone = "{host} · in the app",
        sourceOnline = "{host} · online",
        soundsLike = "How it sounds · {surah} {range}",
        readWith = "Read with this translation",
        report = "Found a mistake? Report it",
        languagesTitle = "Language",
        languageSearch = "Find a language",
        forYou = "For you",
        allLanguages = "All languages",
        selectedMark = "selected",
        noLanguage = "No such language yet",
        editionWord = { n -> if (n == 1) "edition" else "editions" },
    )
    AppLanguage.TG -> TranslationPickerCopy(
        language = language,
        title = "Тарҷумаи маъно",
        close = "Бастан",
        done = "Тайёр",
        back = "Бозгашт",
        allLanguagesChip = "Ҳама забонҳо · {n}",
        noNetwork = "Шабака нест",
        inApp = "Дар барнома",
        downloaded = "Боргирӣ шуд",
        downloading = "Боргирӣ мешавад",
        selected = "Интихоб шуд",
        aboutButton = "Дар бораи тарҷума",
        aboutTitle = "Дар бораи тарҷума",
        selectedNow = "Ҳоло интихоб шудааст",
        madeBy = "Кӣ сохтааст",
        reviewedBy = "Кӣ санҷидааст",
        reads = "Чӣ тавр хонда мешавад",
        source = "Манбаъ",
        sourceOnPhone = "{host} · дар барнома",
        sourceOnline = "{host} · аз шабака",
        soundsLike = "Чӣ тавр садо медиҳад · {surah} {range}",
        readWith = "Бо ин тарҷума хондан",
        report = "Хато ёфтед? Хабар диҳед",
        languagesTitle = "Забони тарҷума",
        languageSearch = "Ёфтани забон",
        forYou = "Барои шумо",
        allLanguages = "Ҳама забонҳо",
        selectedMark = "интихоб шуд",
        noLanguage = "Чунин забон ҳоло нест",
        editionWord = { _ -> "нашр" },
    )
    AppLanguage.UZ -> TranslationPickerCopy(
        language = language,
        title = "Ma’no tarjimasi",
        close = "Yopish",
        done = "Tayyor",
        back = "Orqaga",
        allLanguagesChip = "Barcha tillar · {n}",
        noNetwork = "Tarmoq yo‘q",
        inApp = "Ilovada",
        downloaded = "Yuklangan",
        downloading = "Yuklanmoqda",
        selected = "Tanlangan",
        aboutButton = "Tarjima haqida",
        aboutTitle = "Tarjima haqida",
        selectedNow = "Hozir tanlangan",
        madeBy = "Kim qilgan",
        reviewedBy = "Kim tekshirgan",
        reads = "Qanday o‘qiladi",
        source = "Manba",
        sourceOnPhone = "{host} · ilovada",
        sourceOnline = "{host} · tarmoqdan",
        soundsLike = "Qanday yangraydi · {surah} {range}",
        readWith = "Shu tarjima bilan o‘qish",
        report = "Xato topdingizmi? Xabar bering",
        languagesTitle = "Tarjima tili",
        languageSearch = "Til qidirish",
        forYou = "Siz uchun",
        allLanguages = "Barcha tillar",
        selectedMark = "tanlangan",
        noLanguage = "Bunday til hozircha yo‘q",
        editionWord = { _ -> "nashr" },
    )
    AppLanguage.TR -> TranslationPickerCopy(
        language = language,
        title = "Meal çevirisi",
        close = "Kapat",
        done = "Tamam",
        back = "Geri",
        allLanguagesChip = "Tüm diller · {n}",
        noNetwork = "Ağ yok",
        inApp = "Uygulamada",
        downloaded = "İndirildi",
        downloading = "İndiriliyor",
        selected = "Seçili",
        aboutButton = "Çeviri hakkında",
        aboutTitle = "Çeviri hakkında",
        selectedNow = "Şu an seçili",
        madeBy = "Kim yaptı",
        reviewedBy = "Kim denetledi",
        reads = "Nasıl okunur",
        source = "Kaynak",
        sourceOnPhone = "{host} · uygulamada",
        sourceOnline = "{host} · çevrimiçi",
        soundsLike = "Nasıl okunuyor · {surah} {range}",
        readWith = "Bu çeviriyle oku",
        report = "Hata mı buldunuz? Bildirin",
        languagesTitle = "Çeviri dili",
        languageSearch = "Dil bul",
        forYou = "Sizin için",
        allLanguages = "Tüm diller",
        selectedMark = "seçili",
        noLanguage = "Bu dil henüz yok",
        editionWord = { _ -> "baskı" },
    )
}

@Composable
fun rememberTranslationPickerCopy(language: AppLanguage = LocalAppLanguage.current): TranslationPickerCopy =
    remember(language) { translationPickerCopy(language) }
