package tj.app.quran_todo.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.ui.states.StateKind
import tj.app.quran_todo.ui.states.StateScreen
import tj.app.quran_todo.ui.undo.UndoKind

/** The words of one state: a title (one line), a quiet explanation (one line, optional) and the label of the button. */
@Immutable
class StateText(
    val title: String,
    val message: String? = null,
    val action: String? = null,
    /** The label of the second, quieter button; null when the state has one button. */
    val secondaryAction: String? = null,
)

/**
 * The words of the empty, offline and error states, of the "Undo" bar and of the loading line, in the five app languages (phase 5,
 * decision 6). The state itself (drawing, symbol, button) is in [tj.app.quran_todo.ui.states.StateCatalog]. Russian is the source; the
 * Tajik, Uzbek and Turkish lines are to be checked by native speakers (docs/redesign/review).
 *
 * The line "no network" is the one of PERSONAL_APP_PLAN_2, 2.2, word for word: [offline].
 */
@Immutable
class StateCopy internal constructor(
    private val texts: Map<Pair<StateScreen, StateKind>, StateText>,
    /** The whole sentence "the tafsir opens when you are online; the Quran text, translation and downloaded surahs work without internet". */
    val offline: String,
    /** The line next to the skeleton after 5 seconds of waiting. */
    val loadingSlow: String,
    /** The button of the bar that undoes a removal. */
    val undo: String,
    private val removed: Map<UndoKind, String>,
    private val searchEmptyFormat: String,
    private val tafsirEmptyFormat: String,
    private val downloadDoneFormat: String,
    private val tomorrowFormat: String,
) {
    /** The words of [screen] in [kind]; null when the catalogue has no such state. */
    fun text(screen: StateScreen, kind: StateKind): StateText? = texts[screen to kind]

    /** The line of the "Undo" bar: what was removed ([kind]); the button is [undo]. */
    fun undoRemoved(kind: UndoKind): String = removed.getValue(kind)

    /** The title of the empty search for [query] ("Nothing found for “...”"). */
    fun searchEmpty(query: String): String = searchEmptyFormat.replace("{query}", query)

    /** The title of the empty tafsir state for the book [name] ("No commentary for this ayah in “...”"). */
    fun tafsirEmpty(name: String): String = tafsirEmptyFormat.replace("{name}", name)

    /** The line of the bar when a download is complete (the name of the surah or the group). */
    fun downloadDone(name: String): String = downloadDoneFormat.replace("{name}", name)

    /** "Tomorrow — Al-Mulk 6–10": the second line of the finished day. */
    fun tomorrow(next: String): String = tomorrowFormat.replace("{next}", next)
}

@Composable
fun rememberStateCopy(language: AppLanguage = LocalAppLanguage.current): StateCopy = remember(language) { stateCopy(language) }

fun stateCopy(language: AppLanguage): StateCopy = when (language) {
    AppLanguage.RU -> ru()
    AppLanguage.EN -> en()
    AppLanguage.TG -> tg()
    AppLanguage.UZ -> uz()
    AppLanguage.TR -> tr()
}

private class Builder {
    val map = LinkedHashMap<Pair<StateScreen, StateKind>, StateText>()

    fun put(screen: StateScreen, kind: StateKind, title: String, message: String? = null, action: String? = null, secondary: String? = null) {
        map[screen to kind] = StateText(title, message, action, secondary)
    }
}

private fun build(
    offline: String,
    loadingSlow: String,
    undo: String,
    removed: List<String>,
    searchEmpty: String,
    tafsirEmpty: String,
    downloadDone: String,
    tomorrow: String,
    fill: Builder.() -> Unit,
): StateCopy {
    val builder = Builder().apply(fill)
    val kinds = UndoKind.entries
    check(removed.size == kinds.size) { "one removal line per UndoKind" }
    return StateCopy(
        texts = builder.map,
        offline = offline,
        loadingSlow = loadingSlow,
        undo = undo,
        removed = kinds.zip(removed).toMap(),
        searchEmptyFormat = searchEmpty,
        tafsirEmptyFormat = tafsirEmpty,
        downloadDoneFormat = downloadDone,
        tomorrowFormat = tomorrow,
    )
}

private fun ru() = build(
    offline = "Тафсир откроется, когда появится сеть. Текст Корана, перевод и скачанные суры работают без интернета.",
    loadingSlow = "Загружаем…",
    undo = "Отменить",
    // BOOKMARK, NOTE, CARD, PLAN_SURAH, DOWNLOAD, TARAWIH_NIGHT
    removed = listOf("Закладка удалена", "Заметка удалена", "Карточка убрана", "Сура убрана из плана", "Загрузка удалена", "Ночь удалена", "Отмечено"),
    searchEmpty = "Ничего не нашли по «{query}»",
    tafsirEmpty = "К этому аяту в «{name}» нет комментария",
    downloadDone = "Скачано: {name}",
    tomorrow = "Завтра — {next}",
) {
    put(StateScreen.TODAY, StateKind.FIRST_TIME, "Ваш экран готов. Начнём с Аль-Фатихи", action = "Читать")
    put(StateScreen.TODAY, StateKind.EMPTY, "Здесь только чтение. Добавьте то, что нужно вам", action = "Изменить экран")
    put(StateScreen.TODAY, StateKind.SUCCESS, "На сегодня всё", action = "Читать")
    put(StateScreen.TODAY, StateKind.OFFLINE, "Нет сети. Скачанные суры и уроки работают", action = "Скачанные суры")
    put(StateScreen.TODAY, StateKind.RETURNING, "С возвращением. Начнём с повторения", action = "Повторить 5 мин")
    put(StateScreen.QURAN_LIST, StateKind.OFFLINE, "Список работает без сети", "Звук — только у скачанных сур")
    put(StateScreen.BOOKMARKS, StateKind.EMPTY, "Закладок пока нет", "Нажмите на номер аята, чтобы добавить", "Открыть Аль-Фатиху")
    put(StateScreen.NOTES, StateKind.EMPTY, "Здесь будут ваши мысли об аятах", "Нажмите на аят во время чтения и выберите «Заметка»", "Открыть Коран")
    put(StateScreen.SEARCH, StateKind.EMPTY, "Ничего не нашли", "Попробуйте номер суры или «2:255»", "Очистить")
    put(StateScreen.MUSHAF, StateKind.ERROR, "Страницы не загрузились", "Текст аятов доступен", "Ещё раз", "Читать текстом")
    put(StateScreen.READER, StateKind.OFFLINE, "Эта сура не скачана", "Скачать, когда будет сеть?", "Скачать позже")
    put(StateScreen.SCROLL, StateKind.SUCCESS, "Вы дошли до конца", "Начните сначала или откройте другую суру")
    put(StateScreen.TAFSIR, StateKind.EMPTY, "К этому аяту нет комментария", action = "Другой тафсир")
    put(StateScreen.TAFSIR, StateKind.OFFLINE, "Тафсир откроется, когда появится сеть", "Текст Корана, перевод и скачанные суры работают без интернета.", "Попробовать снова", "Скачать тафсир на потом")
    put(StateScreen.MEMORIZE, StateKind.EMPTY, "Хотите учить наизусть?", action = "Составить план")
    put(StateScreen.MEMORIZE, StateKind.SUCCESS, "На сегодня всё", action = "Повторить ещё")
    put(StateScreen.MEMORIZE, StateKind.RETURNING, "Начнём с повторения", action = "Начать")
    put(StateScreen.MY_SURAHS, StateKind.EMPTY, "Пока ни одной выученной суры", "Первая — после урока", "Начать урок")
    put(StateScreen.PLAN, StateKind.EMPTY, "Плана ещё нет", "Две минуты — и он готов", "Составить план")
    put(StateScreen.PLAN, StateKind.SUCCESS, "План выполнен", action = "Новый план")
    put(StateScreen.PROGRESS, StateKind.EMPTY, "Здесь появится ваш путь", "После первого урока", "Начать урок")
    put(StateScreen.DOWNLOADS, StateKind.EMPTY, "Ничего не скачано", "Скачайте суры для чтения без сети", "Выбрать суры")
    put(StateScreen.DOWNLOADS, StateKind.ERROR, "Не удалось скачать", "Уже скачанное сохранено", "Ещё раз")
    put(StateScreen.GENERAL, StateKind.OFFLINE, "Нет сети", "Текст Корана, перевод и скачанные суры работают без интернета.", "Ещё раз")
    put(StateScreen.GENERAL, StateKind.ERROR, "Что-то пошло не так", "Ваши данные сохранены", "Ещё раз")
}

private fun en() = build(
    offline = "The tafsir opens when you are online. The Quran text, translation and downloaded surahs work without internet.",
    loadingSlow = "Loading…",
    undo = "Undo",
    removed = listOf("Bookmark deleted", "Note deleted", "Card removed", "Surah removed from the plan", "Download deleted", "Tarawih night deleted", "Marked as known"),
    searchEmpty = "Nothing found for “{query}”",
    tafsirEmpty = "No commentary for this ayah in “{name}”",
    downloadDone = "Downloaded: {name}",
    tomorrow = "Tomorrow — {next}",
) {
    put(StateScreen.TODAY, StateKind.FIRST_TIME, "Your screen is ready. Let’s begin with Al-Fatihah", action = "Read")
    put(StateScreen.TODAY, StateKind.EMPTY, "Only reading is here. Add what you need", action = "Edit screen")
    put(StateScreen.TODAY, StateKind.SUCCESS, "That’s all for today", action = "Read")
    put(StateScreen.TODAY, StateKind.OFFLINE, "No connection. Downloaded surahs and lessons work", action = "Downloaded surahs")
    put(StateScreen.TODAY, StateKind.RETURNING, "Welcome back. Let’s start with a review", action = "Review for 5 min")
    put(StateScreen.QURAN_LIST, StateKind.OFFLINE, "The list works offline", "Audio only for downloaded surahs")
    put(StateScreen.BOOKMARKS, StateKind.EMPTY, "No bookmarks yet", "Tap an ayah number to add one", "Open Al-Fatihah")
    put(StateScreen.NOTES, StateKind.EMPTY, "Your thoughts on the ayahs will be here", "Tap an ayah while reading and choose “Note”", "Open the Quran")
    put(StateScreen.SEARCH, StateKind.EMPTY, "Nothing found", "Try a surah number or “2:255”", "Clear")
    put(StateScreen.MUSHAF, StateKind.ERROR, "The pages did not load", "The text of the ayahs is available", "Try again", "Read as text")
    put(StateScreen.READER, StateKind.OFFLINE, "This surah is not downloaded", "Download when you are online?", "Download later")
    put(StateScreen.SCROLL, StateKind.SUCCESS, "You have reached the end", "Start again or open another surah")
    put(StateScreen.TAFSIR, StateKind.EMPTY, "No commentary for this ayah", action = "Another tafsir")
    put(StateScreen.TAFSIR, StateKind.OFFLINE, "The tafsir opens when you are online", "The Quran text, translation and downloaded surahs work without internet.", "Try again", "Download the tafsir for later")
    put(StateScreen.MEMORIZE, StateKind.EMPTY, "Want to memorize?", action = "Make a plan")
    put(StateScreen.MEMORIZE, StateKind.SUCCESS, "That’s all for today", action = "Review more")
    put(StateScreen.MEMORIZE, StateKind.RETURNING, "Let’s start with a review", action = "Start")
    put(StateScreen.MY_SURAHS, StateKind.EMPTY, "No memorized surahs yet", "The first one comes after a lesson", "Start a lesson")
    put(StateScreen.PLAN, StateKind.EMPTY, "No plan yet", "Two minutes and it is ready", "Make a plan")
    put(StateScreen.PLAN, StateKind.SUCCESS, "Plan completed", action = "New plan")
    put(StateScreen.PROGRESS, StateKind.EMPTY, "Your path will appear here", "After the first lesson", "Start a lesson")
    put(StateScreen.DOWNLOADS, StateKind.EMPTY, "Nothing downloaded", "Download surahs to read offline", "Choose surahs")
    put(StateScreen.DOWNLOADS, StateKind.ERROR, "The download did not finish", "What is already downloaded is kept", "Try again")
    put(StateScreen.GENERAL, StateKind.OFFLINE, "No connection", "The Quran text, translation and downloaded surahs work without internet.", "Try again")
    put(StateScreen.GENERAL, StateKind.ERROR, "Something went wrong", "Your data is safe", "Try again")
}

private fun tg() = build(
    offline = "Тафсир вақте кушода мешавад, ки шабака пайдо шавад. Матни Қуръон, тарҷума ва сураҳои боргиришуда бе интернет кор мекунанд.",
    loadingSlow = "Бор мешавад…",
    undo = "Бекор кардан",
    removed = listOf("Хатбар нест шуд", "Ёддошт нест шуд", "Корт тоза шуд", "Сура аз нақша тоза шуд", "Боргирӣ нест шуд", "Шаби тарвеҳ нест шуд", "Қайд шуд"),
    searchEmpty = "Бо «{query}» чизе ёфт нашуд",
    tafsirEmpty = "Дар «{name}» ба ин оят тафсир нест",
    downloadDone = "Боргирӣ шуд: {name}",
    tomorrow = "Фардо — {next}",
) {
    put(StateScreen.TODAY, StateKind.FIRST_TIME, "Экрани шумо тайёр аст. Аз сураи Фотиҳа оғоз мекунем", action = "Хондан")
    put(StateScreen.TODAY, StateKind.EMPTY, "Дар ин ҷо танҳо хондан аст. Он чизеро, ки лозим аст, илова кунед", action = "Тағйир додани экран")
    put(StateScreen.TODAY, StateKind.SUCCESS, "Барои имрӯз ҳамин қадар", action = "Хондан")
    put(StateScreen.TODAY, StateKind.OFFLINE, "Шабака нест. Сураҳои боргиришуда ва дарсҳо кор мекунанд", action = "Сураҳои боргиришуда")
    put(StateScreen.TODAY, StateKind.RETURNING, "Хуш омадед. Бо такрор оғоз мекунем", action = "Такрор, 5 дақиқа")
    put(StateScreen.QURAN_LIST, StateKind.OFFLINE, "Феҳрист бе шабака кор мекунад", "Садо танҳо барои сураҳои боргиришуда")
    put(StateScreen.BOOKMARKS, StateKind.EMPTY, "Ҳоло ҳеҷ хатбаре нест", "Барои илова кардан ба рақами оят пахш кунед", "Кушодани Фотиҳа")
    put(StateScreen.NOTES, StateKind.EMPTY, "Дар ин ҷо фикрҳои шумо дар бораи оятҳо хоҳанд буд", "Ҳангоми хондан ба оят зер кунед ва «Ёддошт»-ро интихоб намоед", "Кушодани Қуръон")
    put(StateScreen.SEARCH, StateKind.EMPTY, "Чизе ёфт нашуд", "Рақами сура ё «2:255»-ро санҷед", "Тоза кардан")
    put(StateScreen.MUSHAF, StateKind.ERROR, "Саҳифаҳо бор нашуданд", "Матни оятҳо дастрас аст", "Бори дигар", "Хондан бо матн")
    put(StateScreen.READER, StateKind.OFFLINE, "Ин сура боргирӣ нашудааст", "Вақте шабака пайдо шуд, боргирӣ кунем?", "Баъдтар боргирӣ кардан")
    put(StateScreen.SCROLL, StateKind.SUCCESS, "Ба охир расидед", "Аз аввал оғоз кунед ё сураи дигарро кушоед")
    put(StateScreen.TAFSIR, StateKind.EMPTY, "Ба ин оят тафсир нест", action = "Тафсири дигар")
    put(StateScreen.TAFSIR, StateKind.OFFLINE, "Тафсир вақте кушода мешавад, ки шабака пайдо шавад", "Матни Қуръон, тарҷума ва сураҳои боргиришуда бе интернет кор мекунанд.", "Бори дигар", "Тафсирро барои баъдтар боргирӣ кунед")
    put(StateScreen.MEMORIZE, StateKind.EMPTY, "Мехоҳед аз ёд кунед?", action = "Сохтани нақша")
    put(StateScreen.MEMORIZE, StateKind.SUCCESS, "Барои имрӯз ҳамин қадар", action = "Боз такрор кардан")
    put(StateScreen.MEMORIZE, StateKind.RETURNING, "Бо такрор оғоз мекунем", action = "Оғоз")
    put(StateScreen.MY_SURAHS, StateKind.EMPTY, "Ҳоло ягон сураи аз ёдкардашуда нест", "Аввалинаш — баъд аз дарс", "Оғози дарс")
    put(StateScreen.PLAN, StateKind.EMPTY, "Нақша ҳоло нест", "Ду дақиқа — ва тайёр аст", "Сохтани нақша")
    put(StateScreen.PLAN, StateKind.SUCCESS, "Нақша иҷро шуд", action = "Нақшаи нав")
    put(StateScreen.PROGRESS, StateKind.EMPTY, "Роҳи шумо дар ин ҷо пайдо мешавад", "Баъд аз дарси аввал", "Оғози дарс")
    put(StateScreen.DOWNLOADS, StateKind.EMPTY, "Чизе боргирӣ нашудааст", "Барои хондан бе шабака сураҳоро боргирӣ кунед", "Интихоби сураҳо")
    put(StateScreen.DOWNLOADS, StateKind.ERROR, "Боргирӣ анҷом наёфт", "Он чи боргирӣ шуда буд, нигоҳ дошта шуд", "Бори дигар")
    put(StateScreen.GENERAL, StateKind.OFFLINE, "Шабака нест", "Матни Қуръон, тарҷума ва сураҳои боргиришуда бе интернет кор мекунанд.", "Бори дигар")
    put(StateScreen.GENERAL, StateKind.ERROR, "Чизе хато шуд", "Маълумоти шумо нигоҳ дошта шудааст", "Бори дигар")
}

private fun uz() = build(
    offline = "Tafsir internet paydo bo‘lganda ochiladi. Qur’on matni, tarjima va yuklangan suralar internetsiz ishlaydi.",
    loadingSlow = "Yuklanmoqda…",
    undo = "Bekor qilish",
    removed = listOf("Xatcho‘p o‘chirildi", "Eslatma o‘chirildi", "Kartochka olib tashlandi", "Sura rejadan olib tashlandi", "Yuklama o‘chirildi", "Taravih kechasi o‘chirildi", "Belgilandi"),
    searchEmpty = "«{query}» bo‘yicha hech narsa topilmadi",
    tafsirEmpty = "«{name}»da bu oyat uchun tafsir yo‘q",
    downloadDone = "Yuklandi: {name}",
    tomorrow = "Ertaga — {next}",
) {
    put(StateScreen.TODAY, StateKind.FIRST_TIME, "Ekraningiz tayyor. Fotiha surasidan boshlaymiz", action = "O‘qish")
    put(StateScreen.TODAY, StateKind.EMPTY, "Bu yerda faqat o‘qish bor. Kerakli narsani qo‘shing", action = "Ekranni o‘zgartirish")
    put(StateScreen.TODAY, StateKind.SUCCESS, "Bugungi vazifa bajarildi", action = "O‘qish")
    put(StateScreen.TODAY, StateKind.OFFLINE, "Internet yo‘q. Yuklangan suralar va darslar ishlaydi", action = "Yuklangan suralar")
    put(StateScreen.TODAY, StateKind.RETURNING, "Xush kelibsiz. Takrordan boshlaymiz", action = "5 daqiqa takrorlash")
    put(StateScreen.QURAN_LIST, StateKind.OFFLINE, "Ro‘yxat internetsiz ishlaydi", "Ovoz — faqat yuklangan suralarda")
    put(StateScreen.BOOKMARKS, StateKind.EMPTY, "Hozircha xatcho‘plar yo‘q", "Qo‘shish uchun oyat raqamini bosing", "Fotihani ochish")
    put(StateScreen.NOTES, StateKind.EMPTY, "Bu yerda oyatlar haqidagi fikrlaringiz bo‘ladi", "O‘qish paytida oyatni bosing va «Eslatma»ni tanlang", "Qur’onni ochish")
    put(StateScreen.SEARCH, StateKind.EMPTY, "Hech narsa topilmadi", "Sura raqamini yoki «2:255»ni sinab ko‘ring", "Tozalash")
    put(StateScreen.MUSHAF, StateKind.ERROR, "Sahifalar yuklanmadi", "Oyatlar matni mavjud", "Qayta urinish", "Matn bilan o‘qish")
    put(StateScreen.READER, StateKind.OFFLINE, "Bu sura yuklanmagan", "Internet paydo bo‘lganda yuklaymizmi?", "Keyinroq yuklash")
    put(StateScreen.SCROLL, StateKind.SUCCESS, "Oxiriga yetdingiz", "Boshidan boshlang yoki boshqa surani oching")
    put(StateScreen.TAFSIR, StateKind.EMPTY, "Bu oyat uchun tafsir yo‘q", action = "Boshqa tafsir")
    put(StateScreen.TAFSIR, StateKind.OFFLINE, "Tafsir internet paydo bo‘lganda ochiladi", "Qur’on matni, tarjima va yuklangan suralar internetsiz ishlaydi.", "Qayta urinish", "Tafsirni keyinroq yuklab olish")
    put(StateScreen.MEMORIZE, StateKind.EMPTY, "Yodlamoqchimisiz?", action = "Reja tuzish")
    put(StateScreen.MEMORIZE, StateKind.SUCCESS, "Bugungi vazifa bajarildi", action = "Yana takrorlash")
    put(StateScreen.MEMORIZE, StateKind.RETURNING, "Takrordan boshlaymiz", action = "Boshlash")
    put(StateScreen.MY_SURAHS, StateKind.EMPTY, "Hozircha yodlangan sura yo‘q", "Birinchisi — darsdan keyin", "Darsni boshlash")
    put(StateScreen.PLAN, StateKind.EMPTY, "Reja hali yo‘q", "Ikki daqiqa — va u tayyor", "Reja tuzish")
    put(StateScreen.PLAN, StateKind.SUCCESS, "Reja bajarildi", action = "Yangi reja")
    put(StateScreen.PROGRESS, StateKind.EMPTY, "Yo‘lingiz shu yerda ko‘rinadi", "Birinchi darsdan keyin", "Darsni boshlash")
    put(StateScreen.DOWNLOADS, StateKind.EMPTY, "Hech narsa yuklanmagan", "Internetsiz o‘qish uchun suralarni yuklab oling", "Suralarni tanlash")
    put(StateScreen.DOWNLOADS, StateKind.ERROR, "Yuklash tugamadi", "Yuklab olingani saqlandi", "Qayta urinish")
    put(StateScreen.GENERAL, StateKind.OFFLINE, "Internet yo‘q", "Qur’on matni, tarjima va yuklangan suralar internetsiz ishlaydi.", "Qayta urinish")
    put(StateScreen.GENERAL, StateKind.ERROR, "Nimadir xato ketdi", "Ma’lumotlaringiz saqlangan", "Qayta urinish")
}

private fun tr() = build(
    offline = "Tefsir bağlantı olunca açılır. Kur’an metni, meal ve indirilen sureler internetsiz çalışır.",
    loadingSlow = "Yükleniyor…",
    undo = "Geri al",
    removed = listOf("Yer imi silindi", "Not silindi", "Kart kaldırıldı", "Sure plandan çıkarıldı", "İndirme silindi", "Teravih gecesi silindi", "İşaretlendi"),
    searchEmpty = "«{query}» için bir şey bulunamadı",
    tafsirEmpty = "«{name}» içinde bu ayet için yorum yok",
    downloadDone = "İndirildi: {name}",
    tomorrow = "Yarın — {next}",
) {
    put(StateScreen.TODAY, StateKind.FIRST_TIME, "Ekranınız hazır. Fâtiha ile başlayalım", action = "Oku")
    put(StateScreen.TODAY, StateKind.EMPTY, "Burada yalnızca okuma var. İhtiyacınız olanı ekleyin", action = "Ekranı düzenle")
    put(StateScreen.TODAY, StateKind.SUCCESS, "Bugünlük bu kadar", action = "Oku")
    put(StateScreen.TODAY, StateKind.OFFLINE, "Bağlantı yok. İndirilen sureler ve dersler çalışır", action = "İndirilen sureler")
    put(StateScreen.TODAY, StateKind.RETURNING, "Tekrar hoş geldiniz. Tekrarla başlayalım", action = "5 dk tekrar")
    put(StateScreen.QURAN_LIST, StateKind.OFFLINE, "Liste bağlantısız çalışır", "Ses yalnızca indirilen surelerde")
    put(StateScreen.BOOKMARKS, StateKind.EMPTY, "Henüz yer imi yok", "Eklemek için ayet numarasına dokunun", "Fâtiha’yı aç")
    put(StateScreen.NOTES, StateKind.EMPTY, "Ayetler hakkındaki düşünceleriniz burada olacak", "Okurken bir ayete dokunun ve «Not»u seçin", "Kur’an’ı aç")
    put(StateScreen.SEARCH, StateKind.EMPTY, "Bir şey bulunamadı", "Sure numarasını veya «2:255» yazın", "Temizle")
    put(StateScreen.MUSHAF, StateKind.ERROR, "Sayfalar yüklenmedi", "Ayetlerin metni kullanılabilir", "Tekrar dene", "Metin olarak oku")
    put(StateScreen.READER, StateKind.OFFLINE, "Bu sure indirilmemiş", "Bağlantı olunca indirelim mi?", "Sonra indir")
    put(StateScreen.SCROLL, StateKind.SUCCESS, "Sona geldiniz", "Baştan başlayın veya başka bir sure açın")
    put(StateScreen.TAFSIR, StateKind.EMPTY, "Bu ayet için yorum yok", action = "Başka tefsir")
    put(StateScreen.TAFSIR, StateKind.OFFLINE, "Tefsir bağlantı olunca açılır", "Kur’an metni, meal ve indirilen sureler internetsiz çalışır.", "Tekrar dene", "Tefsiri sonra için indir")
    put(StateScreen.MEMORIZE, StateKind.EMPTY, "Ezberlemek ister misiniz?", action = "Plan yap")
    put(StateScreen.MEMORIZE, StateKind.SUCCESS, "Bugünlük bu kadar", action = "Biraz daha tekrar")
    put(StateScreen.MEMORIZE, StateKind.RETURNING, "Tekrarla başlayalım", action = "Başla")
    put(StateScreen.MY_SURAHS, StateKind.EMPTY, "Henüz ezberlenen sure yok", "İlki dersten sonra", "Derse başla")
    put(StateScreen.PLAN, StateKind.EMPTY, "Henüz plan yok", "İki dakikada hazır", "Plan yap")
    put(StateScreen.PLAN, StateKind.SUCCESS, "Plan tamamlandı", action = "Yeni plan")
    put(StateScreen.PROGRESS, StateKind.EMPTY, "Yolunuz burada görünecek", "İlk dersten sonra", "Derse başla")
    put(StateScreen.DOWNLOADS, StateKind.EMPTY, "Hiçbir şey indirilmedi", "Bağlantısız okumak için sureleri indirin", "Sure seç")
    put(StateScreen.DOWNLOADS, StateKind.ERROR, "İndirme tamamlanmadı", "İndirilenler korundu", "Tekrar dene")
    put(StateScreen.GENERAL, StateKind.OFFLINE, "Bağlantı yok", "Kur’an metni, meal ve indirilen sureler internetsiz çalışır.", "Tekrar dene")
    put(StateScreen.GENERAL, StateKind.ERROR, "Bir şeyler ters gitti", "Verileriniz güvende", "Tekrar dene")
}
