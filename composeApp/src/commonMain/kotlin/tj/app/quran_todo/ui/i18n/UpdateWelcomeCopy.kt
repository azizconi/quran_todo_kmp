package tj.app.quran_todo.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.ui.update.UpdateDemo

/** One page of the demos: a short title, one short sentence under it, and what a screen reader says about the moving picture. */
@Immutable
class UpdateDemoCopy(val title: String, val caption: String, val description: String)

/**
 * The words of the welcome for people who updated (phase 5, A; W2: every new thing is a short looping demo). Very short plain words:
 * a title, one sentence of at most eight words. The names of the goals come from [OnboardingCopy]; the consent line is [ConsentCopy].
 * The Tajik, Uzbek and Turkish lines are to be checked by native speakers.
 */
@Immutable
class UpdateWelcomeCopy(
    /** The small line over the title of a demo page. */
    val whatsNew: String,
    private val demos: Map<UpdateDemo, UpdateDemoCopy>,
    // Goals
    val goalsTitle: String,
    val goalsHint: String,
    /** Shown when "Memorize" is turned off: the cards go away, the plan stays. */
    val keepPlanNote: String,
    // The first tab
    val screenTitle: String,
    val tabToday: String,
    val tabQuran: String,
    /** What a screen reader adds to the tile of the Quran / of Today. */
    val tabQuranHint: String,
    val tabTodayHint: String,
    val showToday: String,
    // Ready
    val readyTitle: String,
    val readyHint: String,
    /** What a screen reader says for the picture of the phone on the last page. */
    val previewDescription: String,
    /** Pattern with `{name}`: "The translation is now “…”". */
    private val translationNowFormat: String,
    /** Pattern with `{name}`: the button "Keep “…”". */
    private val keepPreviousFormat: String,
    // Buttons
    val next: String,
    val done: String,
    /** "Keep as it is": on every page; closing the welcome means the same. */
    val keepAsIs: String,
    private val stepOfFormat: String,
) {
    /** The words of one demo page. */
    fun demo(demo: UpdateDemo): UpdateDemoCopy = demos.getValue(demo)

    fun translationNow(name: String): String = translationNowFormat.replace("{name}", name)

    fun keepPrevious(name: String): String = keepPreviousFormat.replace("{name}", name)

    /** What a screen reader says for the progress: "Page 2 of 12". */
    fun stepOf(step: Int, total: Int): String = stepOfFormat.replace("{n}", step.toString()).replace("{total}", total.toString())

    /** Every text of the copy (the demos of every platform), for the checks of the copy tests. */
    fun allTexts(): List<String> = listOf(
        whatsNew, goalsTitle, goalsHint, keepPlanNote, screenTitle, tabToday, tabQuran, tabQuranHint, tabTodayHint, showToday, readyTitle,
        readyHint, previewDescription, translationNow("x"), keepPrevious("x"), next, done, keepAsIs, stepOf(1, 4),
    ) + UpdateDemo.entries.flatMap { listOf(demo(it).title, demo(it).caption, demo(it).description) }
}

@Composable
fun rememberUpdateWelcomeCopy(language: AppLanguage = LocalAppLanguage.current): UpdateWelcomeCopy =
    remember(language) { updateWelcomeCopy(language) }

private fun demoCopies(vararg rows: Triple<String, String, String>): Map<UpdateDemo, UpdateDemoCopy> {
    require(rows.size == UpdateDemo.entries.size) { "one row per demo" }
    return UpdateDemo.entries.mapIndexed { index, demo -> demo to UpdateDemoCopy(rows[index].first, rows[index].second, rows[index].third) }.toMap()
}

fun updateWelcomeCopy(language: AppLanguage): UpdateWelcomeCopy = when (language) {
    AppLanguage.RU -> UpdateWelcomeCopy(
        whatsNew = "Что нового",
        demos = demoCopies(
            Triple("Три вкладки", "Коран, Сегодня, Настройки", "Внизу три вкладки. Первой стоит Коран."),
            Triple("Листайте аяты", "Аят и перевод — одним движением", "Аят с переводом плавно едет вверх."),
            Triple("Перевод без интернета", "Нужный перевод уже в приложении", "Открытая книга и перечёркнутое облако: интернет не нужен."),
            Triple("Ваш день", "Кольца и карточки на одном экране", "Кольца заполняются, поднимаются карточки дня."),
            Triple("Слушайте аяты", "Слово за словом, вместе с чтецом", "Нажимают кнопку, подсветка идёт от слова к слову."),
            Triple("Закладка", "Вернитесь туда, где остановились", "Закладка падает на страницу, кнопка возвращает к ней."),
            Triple("Аят картинкой", "Поделитесь красивой карточкой", "Аят становится картинкой, которой можно поделиться."),
            Triple("На экране блокировки", "Сура видна, пока звучит чтение", "Плашка с сурой на заблокированном экране."),
            Triple("Удалили случайно?", "Верните одним нажатием", "Строка уходит, внизу появляется кнопка, строка возвращается."),
        ),
        goalsTitle = "Что вы делаете с Кораном?",
        goalsHint = "Выберите одно или несколько.",
        keepPlanNote = "Карточки уйдут, а план останется.",
        screenTitle = "Что открывать первым?",
        tabToday = "Сегодня",
        tabQuran = "Коран",
        tabQuranHint = "Список сур и чтение",
        tabTodayHint = "Ваш день: кольца и карточки",
        showToday = "Показывать «Сегодня»",
        readyTitle = "Всё готово",
        readyHint = "Так будет выглядеть ваш экран.",
        previewDescription = "Экран приложения: так будет выглядеть ваша главная вкладка.",
        translationNowFormat = "Перевод теперь: «{name}»",
        keepPreviousFormat = "Оставить «{name}»",
        next = "Дальше",
        done = "Готово",
        keepAsIs = "Оставить как есть",
        stepOfFormat = "Страница {n} из {total}",
    )

    AppLanguage.EN -> UpdateWelcomeCopy(
        whatsNew = "What’s new",
        demos = demoCopies(
            Triple("Three tabs", "Quran, Today, Settings", "Three tabs at the bottom. The Quran comes first."),
            Triple("Scroll the ayahs", "Ayah and translation in one move", "An ayah with its translation glides upward."),
            Triple("Translation without internet", "Your translation is already inside", "An open book and a crossed-out cloud: no internet needed."),
            Triple("Your day", "Rings and cards on one screen", "The rings fill up and the cards of the day rise."),
            Triple("Listen to the ayahs", "Word by word, with the reciter", "Play is pressed and the highlight walks from word to word."),
            Triple("Bookmark", "Go back to where you stopped", "A ribbon drops onto a page and a button jumps back to it."),
            Triple("Ayah as a picture", "Share a beautiful card", "An ayah becomes a picture you can share."),
            Triple("On the lock screen", "The surah shows while it plays", "A banner with the surah on the locked screen."),
            Triple("Deleted by mistake?", "Bring it back with one tap", "A row slides away, a button appears, the row comes back."),
        ),
        goalsTitle = "What do you do with the Quran?",
        goalsHint = "Choose one or more.",
        keepPlanNote = "The cards go, the plan stays.",
        screenTitle = "What opens first?",
        tabToday = "Today",
        tabQuran = "Quran",
        tabQuranHint = "The list of surahs and reading",
        tabTodayHint = "Your day: rings and cards",
        showToday = "Show “Today”",
        readyTitle = "All set",
        readyHint = "This is how your screen will look.",
        previewDescription = "The app screen: this is how your main tab will look.",
        translationNowFormat = "The translation is now “{name}”",
        keepPreviousFormat = "Keep “{name}”",
        next = "Next",
        done = "Done",
        keepAsIs = "Keep as it is",
        stepOfFormat = "Page {n} of {total}",
    )

    AppLanguage.TG -> UpdateWelcomeCopy(
        whatsNew = "Чӣ нав аст",
        demos = demoCopies(
            Triple("Се варақ", "Қуръон, Имрӯз, Танзимот", "Дар поён се варақ ҳаст. Қуръон якум аст."),
            Triple("Оятҳоро варақ занед", "Оят ва тарҷума бо як ҳаракат", "Оят бо тарҷума оҳиста ба боло меравад."),
            Triple("Тарҷума бе интернет", "Тарҷумаи лозимӣ дар худи барнома", "Китоби кушода ва абри хатхӯрда: интернет лозим нест."),
            Triple("Рӯзи шумо", "Ҳалқаҳо ва кортҳо дар як экран", "Ҳалқаҳо пур мешаванд, кортҳои рӯз боло меоянд."),
            Triple("Оятҳоро гӯш кунед", "Калима ба калима бо қорӣ", "Тугма пахш мешавад, равшангӣ аз калима ба калима мегузарад."),
            Triple("Хатбарак", "Ба ҷое баргардед, ки монда будед", "Хатбарак ба саҳифа меафтад, тугма ба он бармегардонад."),
            Triple("Оят ҳамчун расм", "Корти зебоеро мубодила кунед", "Оят ба расм табдил меёбад, ки онро мубодила кардан мумкин аст."),
            Triple("Дар экрани қулфшуда", "Сура ҳангоми хониш намоён аст", "Лавҳаи сура дар экрани қулфшуда."),
            Triple("Тасодуфан нест кардед?", "Бо як пахш баргардонед", "Сатр меравад, тугма пайдо мешавад, сатр бармегардад."),
        ),
        goalsTitle = "Бо Қуръон чӣ кор мекунед?",
        goalsHint = "Як ё якчанд интихоб кунед.",
        keepPlanNote = "Кортҳо меравад, нақша мемонад.",
        screenTitle = "Аввал чӣ кушода шавад?",
        tabToday = "Имрӯз",
        tabQuran = "Қуръон",
        tabQuranHint = "Рӯйхати сураҳо ва хониш",
        tabTodayHint = "Рӯзи шумо: ҳалқаҳо ва кортҳо",
        showToday = "Нишон додани «Имрӯз»",
        readyTitle = "Ҳама тайёр аст",
        readyHint = "Экрани шумо чунин мешавад.",
        previewDescription = "Экрани барнома: варақи асосии шумо чунин мешавад.",
        translationNowFormat = "Акнун тарҷума: «{name}»",
        keepPreviousFormat = "Нигоҳ доштани «{name}»",
        next = "Давом",
        done = "Тайёр",
        keepAsIs = "Монданаш ҳамин тавр",
        stepOfFormat = "Саҳифаи {n} аз {total}",
    )

    AppLanguage.UZ -> UpdateWelcomeCopy(
        whatsNew = "Yangiliklar",
        demos = demoCopies(
            Triple("Uchta bo‘lim", "Qur’on, Bugun, Sozlamalar", "Pastda uchta bo‘lim bor. Birinchisi Qur’on."),
            Triple("Oyatlarni varaqlang", "Oyat va tarjima bir harakatda", "Tarjimali oyat yumshoq yuqoriga suriladi."),
            Triple("Tarjima internetsiz", "Kerakli tarjima ilovaning o‘zida", "Ochiq kitob va chizilgan bulut: internet kerak emas."),
            Triple("Sizning kuningiz", "Halqalar va kartochkalar bir ekranda", "Halqalar to‘ladi, kun kartochkalari ko‘tariladi."),
            Triple("Oyatlarni tinglang", "So‘zma-so‘z, qori bilan birga", "Tugma bosiladi, belgi so‘zdan so‘zga o‘tadi."),
            Triple("Xatcho‘p", "To‘xtagan joyingizga qayting", "Xatcho‘p sahifaga tushadi, tugma unga qaytaradi."),
            Triple("Oyat rasm sifatida", "Chiroyli kartochkani ulashing", "Oyat ulashish mumkin bo‘lgan rasmga aylanadi."),
            Triple("Qulf ekranida", "Sura tinglayotganda ko‘rinib turadi", "Qulflangan ekranda sura lavhasi."),
            Triple("Tasodifan o‘chirdingizmi?", "Bir bosishda qaytaring", "Qator ketadi, tugma chiqadi, qator qaytadi."),
        ),
        goalsTitle = "Qur’on bilan nima qilasiz?",
        goalsHint = "Bir yoki bir nechtasini tanlang.",
        keepPlanNote = "Kartochkalar ketadi, reja qoladi.",
        screenTitle = "Avval nima ochilsin?",
        tabToday = "Bugun",
        tabQuran = "Qur’on",
        tabQuranHint = "Suralar ro‘yxati va o‘qish",
        tabTodayHint = "Sizning kuningiz: halqalar va kartochkalar",
        showToday = "«Bugun»ni ko‘rsatish",
        readyTitle = "Hammasi tayyor",
        readyHint = "Ekraningiz shunday ko‘rinadi.",
        previewDescription = "Ilova ekrani: asosiy bo‘limingiz shunday ko‘rinadi.",
        translationNowFormat = "Endi tarjima: «{name}»",
        keepPreviousFormat = "«{name}»ni qoldirish",
        next = "Keyingisi",
        done = "Tayyor",
        keepAsIs = "Shundayligicha qoldirish",
        stepOfFormat = "{n}-sahifa, jami {total}",
    )

    AppLanguage.TR -> UpdateWelcomeCopy(
        whatsNew = "Yenilikler",
        demos = demoCopies(
            Triple("Üç sekme", "Kur’an, Bugün, Ayarlar", "Altta üç sekme var. Önce Kur’an gelir."),
            Triple("Ayetleri kaydırın", "Ayet ve meal tek harekette", "Mealiyle ayet yumuşakça yukarı kayar."),
            Triple("İnternetsiz meal", "İstediğiniz meal uygulamanın içinde", "Açık kitap ve üstü çizili bulut: internet gerekmez."),
            Triple("Gününüz", "Halkalar ve kartlar tek ekranda", "Halkalar dolar, günün kartları yükselir."),
            Triple("Ayetleri dinleyin", "Kelime kelime, kâriyle birlikte", "Oynat’a basılır, vurgu kelimeden kelimeye geçer."),
            Triple("Yer imi", "Kaldığınız yere dönün", "Yer imi sayfaya düşer, düğme oraya geri götürür."),
            Triple("Ayet resim olarak", "Güzel bir kartı paylaşın", "Ayet paylaşılabilir bir resme dönüşür."),
            Triple("Kilit ekranında", "Sure çalarken görünür", "Kilitli ekranda sure şeridi."),
            Triple("Yanlışlıkla mı sildiniz?", "Tek dokunuşla geri alın", "Satır kayar, düğme belirir, satır geri gelir."),
        ),
        goalsTitle = "Kur’an ile ne yapıyorsunuz?",
        goalsHint = "Bir veya birkaçını seçin.",
        keepPlanNote = "Kartlar kalkar, plan kalır.",
        screenTitle = "Önce ne açılsın?",
        tabToday = "Bugün",
        tabQuran = "Kur’an",
        tabQuranHint = "Sure listesi ve okuma",
        tabTodayHint = "Gününüz: halkalar ve kartlar",
        showToday = "«Bugün»ü göster",
        readyTitle = "Hepsi hazır",
        readyHint = "Ekranınız böyle görünecek.",
        previewDescription = "Uygulama ekranı: ana sekmeniz böyle görünecek.",
        translationNowFormat = "Meal artık «{name}»",
        keepPreviousFormat = "«{name}» kalsın",
        next = "İleri",
        done = "Bitti",
        keepAsIs = "Olduğu gibi bırak",
        stepOfFormat = "Sayfa {n} / {total}",
    )
}
