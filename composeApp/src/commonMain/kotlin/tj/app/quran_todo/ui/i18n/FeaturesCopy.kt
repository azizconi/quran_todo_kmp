package tj.app.quran_todo.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.ui.features.FeatureId
import tj.app.quran_todo.ui.features.FeatureSection

/** The words of one feature in the catalog and in its first-visit intro: the name, what it is in one line, three steps, an optional honest note. */
@Immutable
class FeatureText(
    val title: String,
    val oneLine: String,
    val steps: List<String>,
    /** A sentence of honesty about the limits of the feature (the voice ones); null for the rest. */
    val note: String? = null,
) {
    init {
        require(steps.size == 3) { "A feature explains itself in exactly three steps: $title" }
    }
}

/**
 * The "Features" catalog and the first-visit intros of the features (UX26): one name per feature, a line that says what it is, and three
 * steps of how it works. The same words on Android and iOS (iOS reads them through `IosCopy.featuresCopy()`).
 *
 * Russian is written first, for a person who is not used to apps: plain words, no jargon. The Tajik, Uzbek and Turkish wording
 * should be checked by a native speaker (see the open list in docs/redesign/GLOSSARY.md).
 */
@Immutable
class FeaturesCopy(
    val language: AppLanguage,
    /** The title of the catalog screen: "Features". */
    val catalogTitle: String,
    val catalogSubtitle: String,
    /** The heading over the three steps. */
    val howItWorks: String,
    /** The button that closes an intro and goes to the feature. */
    val start: String,
    /** The button of a catalog row. */
    val open: String,
    /** The row of the settings that shows every intro once more. */
    val showTipsAgain: String,
    /** The toast after [showTipsAgain]. */
    val tipsReset: String,
    /** The button that closes an intro without going anywhere. */
    val gotIt: String,
    /** The title of the screen of the text sizes (`quranhifz://settings/text`): "Text and font". */
    val textAndFont: String,
    /** The badge of a feature that exists on iPhone only. */
    val iosOnly: String,
    /** The badge of a feature that needs the subscription (a daily use is free). */
    val plusBadge: String,
    private val sections: Map<FeatureSection, String>,
    private val texts: Map<FeatureId, FeatureText>,
) {
    fun sectionTitle(section: FeatureSection): String = sections.getValue(section)

    fun text(id: FeatureId): FeatureText = texts.getValue(id)

    fun title(id: FeatureId): String = text(id).title

    fun oneLine(id: FeatureId): String = text(id).oneLine

    /** Exactly three short steps. */
    fun steps(id: FeatureId): List<String> = text(id).steps

    /** The honest note of the voice features, or null. */
    fun note(id: FeatureId): String? = text(id).note
}

private fun f(title: String, line: String, s1: String, s2: String, s3: String, note: String? = null) =
    FeatureText(title, line, listOf(s1, s2, s3), note)

private fun sections(learn: String, read: String, khatm: String, sound: String, data: String) = mapOf(
    FeatureSection.LEARN to learn,
    FeatureSection.READ to read,
    FeatureSection.KHATM_SEASONS to khatm,
    FeatureSection.SOUND to sound,
    FeatureSection.DATA to data,
)

fun featuresCopy(language: AppLanguage): FeaturesCopy = when (language) {
    AppLanguage.RU -> FeaturesCopy(
        language = language,
        catalogTitle = "Возможности",
        catalogSubtitle = "Всё, что умеет приложение, и как этим пользоваться",
        howItWorks = "Как это работает",
        start = "Начать",
        open = "Открыть",
        showTipsAgain = "Показать подсказки снова",
        tipsReset = "Подсказки появятся снова",
        gotIt = "Понятно",
        textAndFont = "Текст и шрифт",
        iosOnly = "Только на iPhone",
        plusBadge = "Hifz+",
        sections = sections("Учёба", "Чтение", "Хатм и сезоны", "Звук", "Данные"),
        texts = russianTexts,
    )

    AppLanguage.EN -> FeaturesCopy(
        language = language,
        catalogTitle = "Features",
        catalogSubtitle = "Everything the app can do, and how to use it",
        howItWorks = "How it works",
        start = "Start",
        open = "Open",
        showTipsAgain = "Show tips again",
        tipsReset = "The tips will show again",
        gotIt = "Got it",
        textAndFont = "Text and font",
        iosOnly = "iPhone only",
        plusBadge = "Hifz+",
        sections = sections("Learning", "Reading", "Khatm and seasons", "Sound", "Data"),
        texts = englishTexts,
    )

    AppLanguage.TG -> FeaturesCopy(
        language = language,
        catalogTitle = "Имкониятҳо",
        catalogSubtitle = "Ҳар он чи барнома карда метавонад ва тарзи истифодаи он",
        howItWorks = "Чӣ тавр кор мекунад",
        start = "Оғоз",
        open = "Кушодан",
        showTipsAgain = "Маслиҳатҳоро аз нав нишон диҳед",
        tipsReset = "Маслиҳатҳо дубора нишон дода мешаванд",
        gotIt = "Фаҳмидам",
        textAndFont = "Матн ва хат",
        iosOnly = "Танҳо дар iPhone",
        plusBadge = "Hifz+",
        sections = sections("Омӯзиш", "Хондан", "Хатм ва мавсимҳо", "Садо", "Маълумот"),
        texts = tajikTexts,
    )

    AppLanguage.UZ -> FeaturesCopy(
        language = language,
        catalogTitle = "Imkoniyatlar",
        catalogSubtitle = "Ilova nimalarni qila oladi va ulardan qanday foydalanish",
        howItWorks = "Bu qanday ishlaydi",
        start = "Boshlash",
        open = "Ochish",
        showTipsAgain = "Maslahatlarni qayta ko‘rsatish",
        tipsReset = "Maslahatlar yana ko‘rsatiladi",
        gotIt = "Tushunarli",
        textAndFont = "Matn va shrift",
        iosOnly = "Faqat iPhone’da",
        plusBadge = "Hifz+",
        sections = sections("O‘rganish", "O‘qish", "Xatm va mavsumlar", "Ovoz", "Ma’lumotlar"),
        texts = uzbekTexts,
    )

    AppLanguage.TR -> FeaturesCopy(
        language = language,
        catalogTitle = "Özellikler",
        catalogSubtitle = "Uygulamanın yapabildiği her şey ve nasıl kullanılacağı",
        howItWorks = "Nasıl çalışır",
        start = "Başla",
        open = "Aç",
        showTipsAgain = "İpuçlarını yeniden göster",
        tipsReset = "İpuçları yeniden gösterilecek",
        gotIt = "Anladım",
        textAndFont = "Metin ve yazı tipi",
        iosOnly = "Yalnızca iPhone",
        plusBadge = "Hifz+",
        sections = sections("Öğrenme", "Okuma", "Hatim ve mevsimler", "Ses", "Veriler"),
        texts = turkishTexts,
    )
}

@Composable
fun rememberFeaturesCopy(): FeaturesCopy {
    val language = LocalAppLanguage.current
    return remember(language) { featuresCopy(language) }
}

private val russianTexts: Map<FeatureId, FeatureText> = mapOf(
    FeatureId.LESSON to f(
        "Урок дня", "Одно занятие в день: новое, недавнее и старое. Всё нужное собрано в одном месте.",
        "Новое: послушайте отрывок, прочитайте его, потом вспомните без текста.",
        "Недавнее: повторите то, что выучили за последние дни.",
        "Старое: освежите давно выученное, чтобы оно не забылось.",
    ),
    FeatureId.PLAN to f(
        "Мой план", "Что вы заучиваете, в каком порядке и в каком темпе.",
        "Откройте вкладку «Урок» и нажмите «Мой план».",
        "Выберите суры, которые хотите выучить, и удобный темп.",
        "Приложение само подбирает отрывок на каждый день.",
    ),
    FeatureId.LISTEN_OLD to f(
        "Слушать старое", "Послушайте давно выученное, пока заняты делом: руки свободны.",
        "Откройте урок дня.",
        "В части «Старое» нажмите «Слушать».",
        "Слушайте и повторяйте за чтецом, а потом отметьте, как прошло.",
    ),
    FeatureId.QUIZ to f(
        "Тест", "Несколько коротких вопросов о том, что вы прошли. В повторения ничего не записывается.",
        "Откройте вкладку «Урок» и нажмите «Тест».",
        "Ответьте на вопросы: продолжите аят, назовите суру.",
        "В конце посмотрите, что получилось и что стоит повторить.",
    ),
    FeatureId.HARD_PLACES to f(
        "Трудные места", "Аяты, в которых вы чаще ошибаетесь, собраны в одном месте.",
        "Откройте вкладку «Прогресс».",
        "Найдите раздел «Трудные места».",
        "Нажмите «Тренировать»: аяты идут по одному, не больше двадцати за раз.",
    ),
    FeatureId.CHECK to f(
        "Проверьте себя", "Текст скрыт: вы вспоминаете аят сами, а потом сверяетесь.",
        "Откройте суру и включите «Проверьте себя».",
        "Читайте по памяти, пока текст закрыт.",
        "Откройте аят, сверьтесь и отметьте «Помню» или «Ошибся».",
    ),
    FeatureId.RECITE_ALOUD to f(
        "Прочитать вслух", "Прочтите отрывок вслух: приложение слушает и показывает, где вы запнулись.",
        "В уроке дойдите до шага «Вспомнить».",
        "Нажмите «Прочитать вслух» и читайте по памяти.",
        "Приложение отметит пропущенные и ошибочные слова. Одна проверка в день бесплатна, дальше нужен Hifz+.",
        note = "Слушает, пока вы читаете. Может пропустить или ошибочно отметить слово, особенно в шуме. Огласовки и правила таджвида не проверяет и не заменяет учителя. Голос не покидает телефон и не сохраняется.",
    ),
    FeatureId.SIMILAR to f(
        "Похожие аяты", "Некоторые аяты похожи, и их легко перепутать. Приложение отмечает такие места.",
        "Откройте суру: у похожих аятов есть метка.",
        "Нажмите на метку, чтобы увидеть, чем аяты отличаются.",
        "Нажмите «Сравнить» и потренируйтесь различать их.",
    ),
    FeatureId.REPORT to f(
        "Отчёт для устаза", "Короткий отчёт о ваших занятиях, который можно показать учителю.",
        "Откройте вкладку «Прогресс».",
        "Нажмите «Отчёт для устаза» и выберите период.",
        "Отправьте отчёт учителю любым удобным способом.",
    ),
    FeatureId.READER to f(
        "Чтение суры", "Арабский текст, перевод и звук на одном экране.",
        "Откройте вкладку «Коран» и выберите суру.",
        "Листайте текст. Нажмите на аят, и откроются действия.",
        "Кнопка «Aa» меняет размер текста и шрифт.",
    ),
    FeatureId.MUSHAF to f(
        "Страницы мусхафа", "Страницы, как в печатном Коране.",
        "Откройте вкладку «Коран» и выберите суру.",
        "В читалке включите режим «Страницы».",
        "Листайте страницы пальцем. Нажмите на аят, и откроются действия.",
    ),
    FeatureId.FOLLOW to f(
        "Следить за чтением", "Вы читаете вслух, а подсветка идёт за вашим голосом. Бесплатно и без ограничений.",
        "Откройте суру и нажмите «Следить за чтением».",
        "Читайте вслух: подсвечено слово, до которого вы дошли.",
        "Нажмите «Стоп», когда закончите.",
        note = "Слушает, пока вы читаете, и показывает, до какого слова вы дошли. Может пропустить или ошибочно отметить слово, особенно в шуме. Огласовки и правила таджвида не проверяет и не заменяет учителя. Голос не покидает телефон и не сохраняется.",
    ),
    FeatureId.VOICE_CHECK to f(
        "Проверьте себя голосом", "Текст скрыт, вы читаете по памяти вслух, и слова проступают по мере правильного чтения.",
        "Откройте суру и включите «Проверьте себя».",
        "Нажмите на микрофон и читайте по памяти.",
        "Верные слова проступают, ошибки краснеют. Одна проверка в день бесплатна, дальше нужен Hifz+.",
        note = "Слушает, пока вы читаете. Может пропустить или ошибочно отметить слово, особенно в шуме. Огласовки и правила таджвида не проверяет и не заменяет учителя. Голос не покидает телефон и не сохраняется.",
    ),
    FeatureId.MEANINGS to f(
        "Смыслы: аят за аятом", "Листайте вверх, как ленту: один аят и его смысл на экране.",
        "Откройте вкладку «Коран» и нажмите на карточку «Смыслы: аят за аятом».",
        "Выберите, с какого места начать: «Продолжить» или «Выбрать суру».",
        "Листайте вверх: следующий аят и его перевод.",
    ),
    FeatureId.TAFSIR to f(
        "Тафсир", "Объяснение аята знающими людьми, не выходя из чтения.",
        "Откройте аят в читалке.",
        "В действиях аята нажмите «Тафсир».",
        "Выберите книгу тафсира и читайте.",
    ),
    FeatureId.TAJWEED to f(
        "Таджвид", "Цвета в тексте подсказывают правила чтения.",
        "Откройте вкладку «Настройки».",
        "Включите «Таджвид».",
        "Откройте суру: буквы с правилом окрашены.",
    ),
    FeatureId.WORD_MEANINGS to f(
        "Значения слов", "Нажмите на слово и увидите его значение.",
        "Включите «Значения слов» в настройках.",
        "Откройте суру и нажмите на слово.",
        "Под словом появится его значение.",
    ),
    FeatureId.NOTES to f(
        "Мои заметки", "Ваши записи к аятам в одном месте, с поиском.",
        "Нажмите на аят и выберите «Заметка».",
        "Напишите, что хотите запомнить.",
        "Все заметки найдёте в настройках, в разделе «Мои заметки».",
    ),
    FeatureId.WALLPAPER to f(
        "Обои с аятом", "Картинка с аятом для экрана телефона.",
        "Нажмите на аят и выберите «Обои».",
        "Выберите оформление.",
        "Сохраните картинку и поставьте её на экран.",
    ),
    FeatureId.KHATM to f(
        "Хатм", "Прочесть весь Коран к выбранной дате: приложение считает дневную норму.",
        "Откройте вкладку «Урок» и нажмите «Хатм».",
        "Выберите дату, к которой хотите закончить.",
        "Читайте дневную норму и отмечайте прочитанное.",
    ),
    FeatureId.RAMADAN to f(
        "Рамадан", "Всё о месяце в одном месте: день месяца, джуз дня и ваш хатм.",
        "Нажмите «Открыть»: откроется раздел Рамадана, даже вне месяца.",
        "Посмотрите джуз дня и ход хатма.",
        "Отсюда открываются последние десять ночей, хатм по намазам и итоги.",
    ),
    FeatureId.TEN_NIGHTS to f(
        "Последние десять ночей", "Для каждой из последних десяти ночей Рамадана своя короткая подборка из Корана.",
        "Откройте раздел «Рамадан».",
        "Нажмите «Последние десять ночей».",
        "Выберите ночь и прочитайте её подборку.",
    ),
    FeatureId.KHATM_PRAYERS to f(
        "Хатм по намазам", "Оставшиеся страницы делятся по намазам оставшихся дней Рамадана.",
        "Откройте раздел «Рамадан».",
        "Нажмите «Хатм по намазам».",
        "После каждого намаза читайте столько страниц, сколько показано.",
    ),
    FeatureId.RAMADAN_SUMMARY to f(
        "Итоги Рамадана", "Что вы прочли и выучили за месяц.",
        "Откройте раздел «Рамадан».",
        "Нажмите «Итоги Рамадана».",
        "Просмотрите итоги месяца. К ним можно вернуться в любой день.",
    ),
    FeatureId.TARAWIH to f(
        "Таравих со мной", "Отмечайте каждую ночь, что прочитал имам, — приложение ведёт хатм за Рамадан.",
        "Откройте «Таравих со мной» в разделе «Рамадан».",
        "После намаза отметьте, до какого места дочитал имам.",
        "По желанию включите «Слушать имама (бета)»: приложение само найдёт место в Коране.",
    ),
    FeatureId.SEASONS to f(
        "Особые дни", "Напоминания об особых днях: сура Аль-Кахф в пятницу, Аль-Мульк по ночам, месяцы по хиджре.",
        "Откройте вкладку «Урок»: наверху карточка текущего дня.",
        "В пятницу в ней сура Аль-Кахф, по ночам — Аль-Мульк.",
        "Нажмите на карточку, чтобы открыть чтение.",
    ),
    FeatureId.RECITERS to f(
        "Чтецы и плеер", "Выберите чтеца, скорость и повтор, чтобы послушать аят ещё раз.",
        "Откройте суру и нажмите «Слушать».",
        "Выберите чтеца, скорость и число повторов.",
        "Включите «Эхо»: чтец читает, потом пауза, чтобы повторили вы.",
    ),
    FeatureId.DOWNLOADS to f(
        "Загрузки", "Скачайте звук и переводы, чтобы слушать и читать без интернета.",
        "Откройте «Настройки» и нажмите «Загрузки».",
        "Выберите чтеца или перевод и нажмите «Скачать».",
        "Следите за загрузкой. Место на телефоне видно сразу.",
    ),
    FeatureId.REMINDERS to f(
        "Напоминание", "Напомним о занятии в удобное для вас время.",
        "Откройте «Настройки» и найдите «Напоминание».",
        "Выберите время и дни недели.",
        "Разрешите уведомления, когда телефон спросит.",
    ),
    FeatureId.BACKUP to f(
        "Резервная копия", "Сохраните прогресс в файл и верните его на другом телефоне.",
        "Откройте «Настройки» и найдите «Резервная копия».",
        "Нажмите «Сохранить» и выберите, куда положить файл.",
        "На новом телефоне нажмите «Восстановить» и выберите этот файл.",
    ),
    FeatureId.ICLOUD to f(
        "Синхронизация iCloud", "Прогресс сам переезжает между вашими устройствами через iCloud.",
        "Откройте «Настройки» и найдите «Синхронизация iCloud».",
        "Включите её на каждом устройстве с одним Apple ID.",
        "Прогресс обновится сам. Синхронизация входит в Hifz+, а файл копии бесплатен.",
    ),
    FeatureId.WIDGETS to f(
        "Виджеты", "Урок дня на главном экране: видно, что осталось сделать сегодня.",
        "Нажмите и подержите пустое место на главном экране.",
        "Выберите виджеты и найдите Quran Hifz.",
        "Выберите виджет и поставьте его на экран.",
    ),
)

private val englishTexts: Map<FeatureId, FeatureText> = mapOf(
    FeatureId.LESSON to f(
        "Lesson of the day", "One session a day: new, recent and old. Everything you need is in one place.",
        "New: listen to a passage, read it, then recall it without the text.",
        "Recent: go over what you learned in the last few days.",
        "Old: refresh what you learned long ago so it does not fade.",
    ),
    FeatureId.PLAN to f(
        "My plan", "What you are memorizing, in which order and at what pace.",
        "Open the Lesson tab and tap My plan.",
        "Choose the surahs you want to learn and a comfortable pace.",
        "The app picks a passage for every day.",
    ),
    FeatureId.LISTEN_OLD to f(
        "Listen to the old", "Listen to what you learned long ago while you do something else: your hands stay free.",
        "Open the lesson of the day.",
        "In the Old part, tap Listen.",
        "Listen and repeat after the reciter, then mark how it went.",
    ),
    FeatureId.QUIZ to f(
        "Test", "A few short questions about what you have covered. Nothing is written to your reviews.",
        "Open the Lesson tab and tap Test.",
        "Answer the questions: continue the ayah, name the surah.",
        "At the end, see how it went and what is worth reviewing.",
    ),
    FeatureId.HARD_PLACES to f(
        "Hard places", "The ayahs where you make mistakes most often, gathered in one place.",
        "Open the Progress tab.",
        "Find the Hard places section.",
        "Tap Train: ayahs come one by one, twenty at most at a time.",
    ),
    FeatureId.CHECK to f(
        "Check yourself", "The text is hidden: you recall the ayah yourself, then check.",
        "Open a surah and turn on Check yourself.",
        "Read from memory while the text is closed.",
        "Open the ayah, compare, and mark I remember or I slipped.",
    ),
    FeatureId.RECITE_ALOUD to f(
        "Recite aloud", "Recite a passage aloud: the app listens and shows where you stumbled.",
        "In the lesson, get to the Recall step.",
        "Tap Recite aloud and read from memory.",
        "The app marks skipped and wrong words. One check a day is free, more needs Hifz+.",
        note = "It listens while you read. It may miss a word or mark one wrongly, especially in noise. It does not check vowel marks or tajweed rules and does not replace a teacher. Your voice never leaves the phone and is not saved.",
    ),
    FeatureId.SIMILAR to f(
        "Similar ayahs", "Some ayahs look alike and are easy to mix up. The app marks such places.",
        "Open a surah: similar ayahs have a mark.",
        "Tap the mark to see how the ayahs differ.",
        "Tap Compare and practise telling them apart.",
    ),
    FeatureId.REPORT to f(
        "Report for your teacher", "A short report of your sessions that you can show to a teacher.",
        "Open the Progress tab.",
        "Tap Report for your teacher and choose a period.",
        "Send it to your teacher in any way you like.",
    ),
    FeatureId.READER to f(
        "Reading a surah", "Arabic text, translation and audio on one screen.",
        "Open the Quran tab and choose a surah.",
        "Scroll the text. Tap an ayah to open its actions.",
        "The Aa button changes the text size and the font.",
    ),
    FeatureId.MUSHAF to f(
        "Mushaf pages", "Pages as in a printed Quran.",
        "Open the Quran tab and choose a surah.",
        "In the reader, switch to Pages.",
        "Turn the pages with your finger. Tap an ayah to open its actions.",
    ),
    FeatureId.FOLLOW to f(
        "Follow my reading", "You read aloud and the highlight follows your voice. Free, with no limit.",
        "Open a surah and tap Follow my reading.",
        "Read aloud: the word you have reached is highlighted.",
        "Tap Stop when you are done.",
        note = "It listens while you read and shows the word you have reached. It may miss a word or mark one wrongly, especially in noise. It does not check vowel marks or tajweed rules and does not replace a teacher. Your voice never leaves the phone and is not saved.",
    ),
    FeatureId.VOICE_CHECK to f(
        "Check yourself by voice", "The text is hidden, you recite from memory aloud, and words appear as you read them right.",
        "Open a surah and turn on Check yourself.",
        "Tap the microphone and recite from memory.",
        "Right words appear, mistakes turn red. One check a day is free, more needs Hifz+.",
        note = "It listens while you read. It may miss a word or mark one wrongly, especially in noise. It does not check vowel marks or tajweed rules and does not replace a teacher. Your voice never leaves the phone and is not saved.",
    ),
    FeatureId.MEANINGS to f(
        "Meanings: ayah by ayah", "Swipe up like a feed: one ayah and its meaning on the screen.",
        "Open the Quran tab and tap the Meanings: ayah by ayah card.",
        "Choose where to start: Continue or Choose a surah.",
        "Swipe up for the next ayah and its translation.",
    ),
    FeatureId.TAFSIR to f(
        "Tafsir", "An explanation of the ayah by scholars, without leaving your reading.",
        "Open an ayah in the reader.",
        "In the ayah actions, tap Tafsir.",
        "Choose a tafsir book and read.",
    ),
    FeatureId.TAJWEED to f(
        "Tajweed", "Colours in the text hint at the rules of recitation.",
        "Open the Settings tab.",
        "Turn on Tajweed.",
        "Open a surah: letters with a rule are coloured.",
    ),
    FeatureId.WORD_MEANINGS to f(
        "Word meanings", "Tap a word to see what it means.",
        "Turn on Word meanings in the settings.",
        "Open a surah and tap a word.",
        "Its meaning appears under the word.",
    ),
    FeatureId.NOTES to f(
        "My notes", "Your notes on ayahs in one place, with search.",
        "Tap an ayah and choose Note.",
        "Write what you want to remember.",
        "Find every note in the settings, under My notes.",
    ),
    FeatureId.WALLPAPER to f(
        "Ayah wallpaper", "A picture with an ayah for your phone screen.",
        "Tap an ayah and choose Wallpaper.",
        "Choose a style.",
        "Save the picture and set it as your wallpaper.",
    ),
    FeatureId.KHATM to f(
        "Khatm", "Read the whole Quran by a date you choose: the app counts the daily portion.",
        "Open the Lesson tab and tap Khatm.",
        "Choose the date you want to finish by.",
        "Read the daily portion and mark what you have read.",
    ),
    FeatureId.RAMADAN to f(
        "Ramadan", "Everything about the month in one place: the day of the month, the juz of the day and your khatm.",
        "Tap Open: the Ramadan section opens, even outside the month.",
        "See the juz of the day and the progress of your khatm.",
        "From here you reach the last ten nights, the khatm by prayers and the summary.",
    ),
    FeatureId.TEN_NIGHTS to f(
        "The last ten nights", "A short set of readings from the Quran for each of the last ten nights of Ramadan.",
        "Open the Ramadan section.",
        "Tap The last ten nights.",
        "Choose a night and read its set.",
    ),
    FeatureId.KHATM_PRAYERS to f(
        "Khatm by prayers", "The pages left are shared out over the prayers of the days left in Ramadan.",
        "Open the Ramadan section.",
        "Tap Khatm by prayers.",
        "After each prayer, read the number of pages shown.",
    ),
    FeatureId.RAMADAN_SUMMARY to f(
        "Ramadan in review", "What you read and learned during the month.",
        "Open the Ramadan section.",
        "Tap Ramadan in review.",
        "Look through the summary. You can come back to it any day.",
    ),
    FeatureId.TARAWIH to f(
        "Taraweeh with me", "Mark each night what the imam recited, and the app keeps your Ramadan khatm.",
        "Open Taraweeh with me in the Ramadan section.",
        "After the prayer, mark how far the imam got.",
        "If you like, turn on Listen to the imam (beta): the app finds the place in the Quran itself.",
    ),
    FeatureId.SEASONS to f(
        "Special days", "Reminders of special days: Al-Kahf on Friday, Al-Mulk at night, the Hijri months.",
        "Open the Lesson tab: the card of the current day is on top.",
        "On Friday it holds Al-Kahf, at night Al-Mulk.",
        "Tap the card to open the reading.",
    ),
    FeatureId.RECITERS to f(
        "Reciters and player", "Choose a reciter, speed and repeat to hear an ayah again.",
        "Open a surah and tap Listen.",
        "Choose the reciter, the speed and the number of repeats.",
        "Turn on Echo: the reciter reads, then a pause for you to repeat.",
    ),
    FeatureId.DOWNLOADS to f(
        "Downloads", "Download audio and translations to listen and read without internet.",
        "Open Settings and tap Downloads.",
        "Choose a reciter or a translation and tap Download.",
        "Watch the download. The free space on the phone is shown.",
    ),
    FeatureId.REMINDERS to f(
        "Reminder", "We remind you of your lesson at a time that suits you.",
        "Open Settings and find Reminder.",
        "Choose the time and the days of the week.",
        "Allow notifications when the phone asks.",
    ),
    FeatureId.BACKUP to f(
        "Backup", "Save your progress to a file and bring it back on another phone.",
        "Open Settings and find Backup.",
        "Tap Save and choose where to put the file.",
        "On the new phone tap Restore and choose that file.",
    ),
    FeatureId.ICLOUD to f(
        "iCloud sync", "Your progress moves between your devices by itself through iCloud.",
        "Open Settings and find iCloud sync.",
        "Turn it on on each device with the same Apple ID.",
        "The progress updates by itself. Sync is part of Hifz+, the backup file is free.",
    ),
    FeatureId.WIDGETS to f(
        "Widgets", "The lesson of the day on the home screen: you see what is left to do today.",
        "Touch and hold an empty place on the home screen.",
        "Open the widgets and find Quran Hifz.",
        "Choose a widget and place it on the screen.",
    ),
)

private val tajikTexts: Map<FeatureId, FeatureText> = mapOf(
    FeatureId.LESSON to f(
        "Дарси рӯз", "Дар як рӯз як машғулият: нав, наздик ва кӯҳна. Ҳама чиз дар як ҷо.",
        "Нав: порчаро гӯш кунед, хонед ва сипас бе матн ба ёд оред.",
        "Навакак: он чиро, ки дар рӯзҳои охир аз бар кардед, такрор кунед.",
        "Кӯҳна: он чиро, ки қаблан аз бар кардед, тоза кунед, то фаромӯш нашавад.",
    ),
    FeatureId.PLAN to f(
        "Нақшаи ман", "Чиро аз бар мекунед, бо кадом тартиб ва бо кадом суръат.",
        "Бахши «Дарс»-ро кушоед ва «Нақшаи ман»-ро пахш кунед.",
        "Сураҳоеро, ки мехоҳед аз бар кунед, ва суръати мувофиқро интихоб кунед.",
        "Барнома барои ҳар рӯз порчаро худаш интихоб мекунад.",
    ),
    FeatureId.LISTEN_OLD to f(
        "Гӯш кардани кӯҳна", "Он чиро, ки қаблан аз бар кардед, ҳангоми кор гӯш кунед: дастҳо озоданд.",
        "Дарси рӯзро кушоед.",
        "Дар қисмати «Кӯҳна» «Гӯш кардан»-ро пахш кунед.",
        "Гӯш кунед ва пас аз қорӣ такрор намоед, сипас натиҷаро қайд кунед.",
    ),
    FeatureId.QUIZ to f(
        "Тест", "Якчанд саволи кӯтоҳ дар бораи он чи гузаштаед. Ба такрор чизе сабт намешавад.",
        "Бахши «Дарс»-ро кушоед ва «Тест»-ро пахш кунед.",
        "Ба саволҳо ҷавоб диҳед: оятро идома диҳед, сураро номбар кунед.",
        "Дар охир бубинед, ки чӣ шуд ва чиро такрор кардан даркор аст.",
    ),
    FeatureId.HARD_PLACES to f(
        "Ҷойҳои душвор", "Оятҳое, ки дар онҳо бештар хато мекунед, дар як ҷо ҷамъ шудаанд.",
        "Бахши «Пешрафт»-ро кушоед.",
        "Қисмати «Ҷойҳои душвор»-ро ёбед.",
        "«Машқ кардан»-ро пахш кунед: оятҳо яктогӣ меоянд, ҳар дафъа на бештар аз бист.",
    ),
    FeatureId.CHECK to f(
        "Худро санҷед", "Матн пинҳон аст: шумо оятро худатон ба ёд меоред ва сипас месанҷед.",
        "Сураро кушоед ва «Худро санҷед»-ро фаъол кунед.",
        "То даме ки матн пӯшида аст, аз ёд хонед.",
        "Оятро кушоед, муқоиса кунед ва «Дар ёд дорам» ё «Хато кардам»-ро қайд намоед.",
    ),
    FeatureId.RECITE_ALOUD to f(
        "Бо овоз хондан", "Порчаро бо овози баланд хонед: барнома гӯш мекунад ва нишон медиҳад, ки дар куҷо рафтед.",
        "Дар дарс ба қадами «Ба ёд овардан» бирасед.",
        "«Бо овоз хондан»-ро пахш кунед ва аз ёд хонед.",
        "Барнома калимаҳои партофташуда ва хаторо қайд мекунад. Як санҷиш дар як рӯз ройгон аст, бештар Hifz+ мехоҳад.",
        note = "Ҳангоми хондани шумо гӯш мекунад. Метавонад калимаеро нодида гирад ё нодуруст қайд кунад, хусусан дар шовқин. Ҳаракатҳо ва қоидаҳои таҷвидро намесанҷад ва ҷои устодро намегирад. Овоз аз телефон берун намеравад ва нигоҳ дошта намешавад.",
    ),
    FeatureId.SIMILAR to f(
        "Оятҳои шабеҳ", "Баъзе оятҳо ба ҳам монанданд ва онҳоро осон омехта кардан мумкин аст. Барнома чунин ҷойҳоро қайд мекунад.",
        "Сураро кушоед: оятҳои шабеҳ нишона доранд.",
        "Нишонаро пахш кунед, то фарқи оятҳоро бинед.",
        "«Муқоиса кардан»-ро пахш кунед ва фарқ кардани онҳоро машқ намоед.",
    ),
    FeatureId.REPORT to f(
        "Ҳисобот барои устод", "Ҳисоботи кӯтоҳ дар бораи машғулиятҳои шумо, ки онро ба устод нишон додан мумкин аст.",
        "Бахши «Пешрафт»-ро кушоед.",
        "«Ҳисобот барои устод»-ро пахш кунед ва давраро интихоб намоед.",
        "Ҳисоботро бо роҳи дилхоҳ ба устод фиристед.",
    ),
    FeatureId.READER to f(
        "Хондани сура", "Матни арабӣ, тарҷума ва садо дар як экран.",
        "Бахши «Қуръон»-ро кушоед ва сураро интихоб кунед.",
        "Матнро варақ занед. Оятро пахш кунед, амалҳо кушода мешаванд.",
        "Тугмаи «Aa» андозаи матн ва хатро иваз мекунад.",
    ),
    FeatureId.MUSHAF to f(
        "Саҳифаҳои мусҳаф", "Саҳифаҳо мисли Қуръони чопӣ.",
        "Бахши «Қуръон»-ро кушоед ва сураро интихоб кунед.",
        "Дар хонанда реҷаи «Саҳифаҳо»-ро фаъол кунед.",
        "Саҳифаҳоро бо ангушт варақ занед. Оятро пахш кунед, амалҳо кушода мешаванд.",
    ),
    FeatureId.FOLLOW to f(
        "Пайравӣ аз хондан", "Шумо бо овози баланд мехонед ва равшангардонӣ аз паси овози шумо меравад. Ройгон ва бемаҳдуд.",
        "Сураро кушоед ва «Пайравӣ аз хондан»-ро пахш кунед.",
        "Бо овози баланд хонед: калимае, ки ба он расидед, равшан мешавад.",
        "Вақте тамом кардед, «Қатъ»-ро пахш кунед.",
        note = "Ҳангоми хондани шумо гӯш мекунад ва нишон медиҳад, ки ба кадом калима расидед. Метавонад калимаеро нодида гирад ё нодуруст қайд кунад, хусусан дар шовқин. Ҳаракатҳо ва қоидаҳои таҷвидро намесанҷад ва ҷои устодро намегирад. Овоз аз телефон берун намеравад ва нигоҳ дошта намешавад.",
    ),
    FeatureId.VOICE_CHECK to f(
        "Худро бо овоз санҷед", "Матн пинҳон аст, шумо аз ёд бо овози баланд мехонед ва калимаҳо ҳангоми хондани дуруст падид меоянд.",
        "Сураро кушоед ва «Худро санҷед»-ро фаъол кунед.",
        "Микрофонро пахш кунед ва аз ёд хонед.",
        "Калимаҳои дуруст падид меоянд, хатоҳо сурх мешаванд. Як санҷиш дар як рӯз ройгон аст, бештар Hifz+ мехоҳад.",
        note = "Ҳангоми хондани шумо гӯш мекунад. Метавонад калимаеро нодида гирад ё нодуруст қайд кунад, хусусан дар шовқин. Ҳаракатҳо ва қоидаҳои таҷвидро намесанҷад ва ҷои устодро намегирад. Овоз аз телефон берун намеравад ва нигоҳ дошта намешавад.",
    ),
    FeatureId.MEANINGS to f(
        "Маъноҳо: оят ба оят", "Мисли лента боло варақ занед: як оят ва маънои он дар экран.",
        "Бахши «Қуръон»-ро кушоед ва корти «Маъноҳо: оят ба оят»-ро пахш кунед.",
        "Интихоб кунед, аз куҷо оғоз кардан: «Идома додан» ё «Интихоби сура».",
        "Боло варақ занед: ояти навбатӣ ва тарҷумаи он.",
    ),
    FeatureId.TAFSIR to f(
        "Тафсир", "Шарҳи оят аз тарафи донишмандон, бе баромадан аз хондан.",
        "Оятро дар хонанда кушоед.",
        "Дар амалҳои оят «Тафсир»-ро пахш кунед.",
        "Китоби тафсирро интихоб кунед ва хонед.",
    ),
    FeatureId.TAJWEED to f(
        "Таҷвид", "Рангҳо дар матн қоидаҳои хондани онро нишон медиҳанд.",
        "Бахши «Танзимот»-ро кушоед.",
        "«Таҷвид»-ро фаъол кунед.",
        "Сураро кушоед: ҳарфҳои қоидадор ранг карда шудаанд.",
    ),
    FeatureId.WORD_MEANINGS to f(
        "Маънои калимаҳо", "Калимаро пахш кунед ва маънои онро бубинед.",
        "Дар танзимот «Маънои калимаҳо»-ро фаъол кунед.",
        "Сураро кушоед ва калимаро пахш кунед.",
        "Дар зери калима маънои он пайдо мешавад.",
    ),
    FeatureId.NOTES to f(
        "Ёддоштҳои ман", "Ёддоштҳои шумо ба оятҳо дар як ҷо, бо ҷустуҷӯ.",
        "Оятро пахш кунед ва «Ёддошт»-ро интихоб намоед.",
        "Бинависед, ки чиро мехоҳед дар хотир доред.",
        "Ҳамаи ёддоштҳоро дар танзимот, дар «Ёддоштҳои ман» меёбед.",
    ),
    FeatureId.WALLPAPER to f(
        "Тасвири замина бо оят", "Акс бо оят барои экрани телефон.",
        "Оятро пахш кунед ва «Тасвири замина»-ро интихоб намоед.",
        "Тарҳро интихоб кунед.",
        "Аксро захира кунед ва ба экран гузоред.",
    ),
    FeatureId.KHATM to f(
        "Хатм", "Тамоми Қуръонро то санаи интихобшуда хондан: барнома меъёри рӯзонаро ҳисоб мекунад.",
        "Бахши «Дарс»-ро кушоед ва «Хатм»-ро пахш кунед.",
        "Санаеро интихоб кунед, ки мехоҳед то он анҷом диҳед.",
        "Меъёри рӯзонаро хонед ва хондашударо қайд намоед.",
    ),
    FeatureId.RAMADAN to f(
        "Рамазон", "Ҳама чиз дар бораи моҳ дар як ҷо: рӯзи моҳ, ҷузи рӯз ва хатми шумо.",
        "«Кушодан»-ро пахш кунед: бахши Рамазон кушода мешавад, ҳатто берун аз моҳ.",
        "Ҷузи рӯз ва пешравии хатмро бубинед.",
        "Аз ин ҷо даҳ шаби охир, хатм аз рӯи намозҳо ва натиҷаҳо кушода мешаванд.",
    ),
    FeatureId.TEN_NIGHTS to f(
        "Даҳ шаби охир", "Барои ҳар як аз даҳ шаби охири Рамазон маҷмӯаи кӯтоҳи хониш аз Қуръон.",
        "Бахши «Рамазон»-ро кушоед.",
        "«Даҳ шаби охир»-ро пахш кунед.",
        "Шабро интихоб кунед ва маҷмӯаи онро хонед.",
    ),
    FeatureId.KHATM_PRAYERS to f(
        "Хатм аз рӯи намозҳо", "Саҳифаҳои монда байни намозҳои рӯзҳои мондаи Рамазон тақсим мешаванд.",
        "Бахши «Рамазон»-ро кушоед.",
        "«Хатм аз рӯи намозҳо»-ро пахш кунед.",
        "Пас аз ҳар намоз ҳамон қадар саҳифа хонед, ки нишон дода шудааст.",
    ),
    FeatureId.RAMADAN_SUMMARY to f(
        "Натиҷаҳои Рамазон", "Дар моҳ чиро хондед ва аз бар кардед.",
        "Бахши «Рамазон»-ро кушоед.",
        "«Натиҷаҳои Рамазон»-ро пахш кунед.",
        "Натиҷаҳои моҳро бубинед. Ба онҳо дар ҳар рӯз баргаштан мумкин аст.",
    ),
    FeatureId.TARAWIH to f(
        "Таровеҳ бо ман", "Ҳар шаб қайд кунед, ки имом чиро хонд, ва барнома хатми Рамазони шуморо пеш мебарад.",
        "«Таровеҳ бо ман»-ро дар бахши «Рамазон» кушоед.",
        "Пас аз намоз қайд кунед, ки имом то куҷо хонд.",
        "Ихтиёран «Гӯш кардани имом (бета)»-ро фаъол кунед: барнома ҷойро дар Қуръон худаш меёбад.",
    ),
    FeatureId.SEASONS to f(
        "Рӯзҳои махсус", "Ёдрас дар бораи рӯзҳои махсус: сураи Кахф рӯзи ҷумъа, Мулк шабона, моҳҳои ҳиҷрӣ.",
        "Бахши «Дарс»-ро кушоед: дар боло корти рӯзи ҷорӣ ҳаст.",
        "Рӯзи ҷумъа дар он сураи Кахф, шабона — Мулк аст.",
        "Корти онро пахш кунед, то хондан кушода шавад.",
    ),
    FeatureId.RECITERS to f(
        "Қориён ва плеер", "Қорӣ, суръат ва такрорро интихоб кунед, то оятро боз гӯш намоед.",
        "Сураро кушоед ва «Гӯш кардан»-ро пахш кунед.",
        "Қорӣ, суръат ва шумораи такрорро интихоб кунед.",
        "«Акс»-ро фаъол кунед: қорӣ мехонад, сипас танаффус, то шумо такрор намоед.",
    ),
    FeatureId.DOWNLOADS to f(
        "Боргириҳо", "Садо ва тарҷумаҳоро боргирӣ кунед, то бе интернет гӯш кунед ва хонед.",
        "«Танзимот»-ро кушоед ва «Боргириҳо»-ро пахш кунед.",
        "Қорӣ ё тарҷумаро интихоб кунед ва «Боргирӣ»-ро пахш намоед.",
        "Боргириро пайгирӣ кунед. Ҷои холии телефон дарҳол намоён аст.",
    ),
    FeatureId.REMINDERS to f(
        "Ёдрас", "Дар вақти мувофиқ ба шумо дарсро ёдрас мекунем.",
        "«Танзимот»-ро кушоед ва «Ёдрас»-ро ёбед.",
        "Вақт ва рӯзҳои ҳафтаро интихоб кунед.",
        "Вақте телефон мепурсад, огоҳиҳоро иҷозат диҳед.",
    ),
    FeatureId.BACKUP to f(
        "Нусхаи эҳтиётӣ", "Пешрафтро дар файл захира кунед ва дар телефони дигар баргардонед.",
        "«Танзимот»-ро кушоед ва «Нусхаи эҳтиётӣ»-ро ёбед.",
        "«Захира кардан»-ро пахш кунед ва ҷои файлро интихоб намоед.",
        "Дар телефони нав «Барқарор кардан»-ро пахш кунед ва ҳамин файлро интихоб намоед.",
    ),
    FeatureId.ICLOUD to f(
        "Ҳамоҳангсозии iCloud", "Пешрафт худаш тавассути iCloud байни дастгоҳҳои шумо мегузарад.",
        "«Танзимот»-ро кушоед ва «Ҳамоҳангсозии iCloud»-ро ёбед.",
        "Онро дар ҳар дастгоҳ бо як Apple ID фаъол кунед.",
        "Пешрафт худаш навсозӣ мешавад. Ҳамоҳангсозӣ ба Hifz+ дохил аст, файли нусха ройгон аст.",
    ),
    FeatureId.WIDGETS to f(
        "Виҷетҳо", "Дарси рӯз дар экрани асосӣ: бубинед, ки имрӯз чӣ мондааст.",
        "Ҷои холии экрани асосиро пахш карда доред.",
        "Виҷетҳоро кушоед ва Quran Hifz-ро ёбед.",
        "Виҷетро интихоб кунед ва ба экран гузоред.",
    ),
)

private val uzbekTexts: Map<FeatureId, FeatureText> = mapOf(
    FeatureId.LESSON to f(
        "Kun darsi", "Kuniga bitta mashg‘ulot: yangi, yaqindagi va eski. Hammasi bir joyda.",
        "Yangi: parchani tinglang, o‘qing, so‘ng matnsiz eslang.",
        "Yaqinda: oxirgi kunlarda yodlaganingizni takrorlang.",
        "Eski: anchadan beri yodlaganingizni yangilang, unutilmasin.",
    ),
    FeatureId.PLAN to f(
        "Mening rejam", "Nimani yodlayotganingiz, qaysi tartibda va qanday sur’atda.",
        "“Dars” bo‘limini oching va “Mening rejam”ni bosing.",
        "Yodlamoqchi bo‘lgan suralarni va qulay sur’atni tanlang.",
        "Ilova har kuni uchun parchani o‘zi tanlaydi.",
    ),
    FeatureId.LISTEN_OLD to f(
        "Eskisini tinglash", "Anchadan beri yodlaganingizni ish bilan band bo‘lib tinglang: qo‘llaringiz bo‘sh.",
        "Kun darsini oching.",
        "“Eski” qismida “Tinglash”ni bosing.",
        "Tinglang va qori ortidan takrorlang, so‘ng qanday o‘tganini belgilang.",
    ),
    FeatureId.QUIZ to f(
        "Test", "O‘tganlaringiz haqida bir nechta qisqa savol. Takrorlarga hech narsa yozilmaydi.",
        "“Dars” bo‘limini oching va “Test”ni bosing.",
        "Savollarga javob bering: oyatni davom ettiring, surani ayting.",
        "Oxirida nima bo‘lganini va nimani takrorlash kerakligini ko‘ring.",
    ),
    FeatureId.HARD_PLACES to f(
        "Qiyin joylar", "Eng ko‘p adashadigan oyatlaringiz bir joyga yig‘ilgan.",
        "“Natija” bo‘limini oching.",
        "“Qiyin joylar” qismini toping.",
        "“Mashq qilish”ni bosing: oyatlar birma-bir keladi, bir safarda yigirmadan ko‘p emas.",
    ),
    FeatureId.CHECK to f(
        "O‘zingizni tekshiring", "Matn yashirin: oyatni o‘zingiz eslaysiz, keyin tekshirasiz.",
        "Surani oching va “O‘zingizni tekshiring”ni yoqing.",
        "Matn yopiq turganda yoddan o‘qing.",
        "Oyatni oching, solishtiring va “Esimda” yoki “Adashdim”ni belgilang.",
    ),
    FeatureId.RECITE_ALOUD to f(
        "Ovoz chiqarib o‘qish", "Parchani ovoz chiqarib o‘qing: ilova tinglaydi va qayerda to‘xtalganingizni ko‘rsatadi.",
        "Darsda “Eslash” qadamiga keling.",
        "“Ovoz chiqarib o‘qish”ni bosing va yoddan o‘qing.",
        "Ilova tushib qolgan va xato so‘zlarni belgilaydi. Kuniga bitta tekshiruv bepul, ortig‘i uchun Hifz+ kerak.",
        note = "O‘qiyotganingizda tinglaydi. So‘zni o‘tkazib yuborishi yoki xato belgilashi mumkin, ayniqsa shovqinda. Harakatlar va tajvid qoidalarini tekshirmaydi va ustozning o‘rnini bosmaydi. Ovozingiz telefondan chiqmaydi va saqlanmaydi.",
    ),
    FeatureId.SIMILAR to f(
        "O‘xshash oyatlar", "Ba’zi oyatlar bir-biriga o‘xshaydi va adashtirish oson. Ilova bunday joylarni belgilaydi.",
        "Surani oching: o‘xshash oyatlarda belgi bor.",
        "Belgini bosing, oyatlar nimasi bilan farq qilishini ko‘rasiz.",
        "“Solishtirish”ni bosing va ularni ajratishni mashq qiling.",
    ),
    FeatureId.REPORT to f(
        "Ustoz uchun hisobot", "Mashg‘ulotlaringiz haqida qisqa hisobot, uni ustozga ko‘rsatish mumkin.",
        "“Natija” bo‘limini oching.",
        "“Ustoz uchun hisobot”ni bosing va davrni tanlang.",
        "Hisobotni ustozga o‘zingizga qulay yo‘l bilan yuboring.",
    ),
    FeatureId.READER to f(
        "Sura o‘qish", "Arabcha matn, tarjima va ovoz bir ekranda.",
        "“Qur’on” bo‘limini oching va surani tanlang.",
        "Matnni varaqlang. Oyatni bossangiz, amallar ochiladi.",
        "“Aa” tugmasi matn o‘lchamini va shriftni o‘zgartiradi.",
    ),
    FeatureId.MUSHAF to f(
        "Mushaf sahifalari", "Bosma Qur’ondagidek sahifalar.",
        "“Qur’on” bo‘limini oching va surani tanlang.",
        "O‘quvchida “Sahifalar” rejimini yoqing.",
        "Sahifalarni barmoq bilan varaqlang. Oyatni bossangiz, amallar ochiladi.",
    ),
    FeatureId.FOLLOW to f(
        "O‘qishni kuzatish", "Siz ovoz chiqarib o‘qiysiz, ajratib ko‘rsatish ovozingiz ortidan boradi. Bepul va cheklovsiz.",
        "Surani oching va “O‘qishni kuzatish”ni bosing.",
        "Ovoz chiqarib o‘qing: yetib borgan so‘zingiz ajratib ko‘rsatiladi.",
        "Tugatganingizda “To‘xtatish”ni bosing.",
        note = "O‘qiyotganingizda tinglaydi va qaysi so‘zga yetganingizni ko‘rsatadi. So‘zni o‘tkazib yuborishi yoki xato belgilashi mumkin, ayniqsa shovqinda. Harakatlar va tajvid qoidalarini tekshirmaydi va ustozning o‘rnini bosmaydi. Ovozingiz telefondan chiqmaydi va saqlanmaydi.",
    ),
    FeatureId.VOICE_CHECK to f(
        "O‘zingizni ovoz bilan tekshiring", "Matn yashirin, siz yoddan ovoz chiqarib o‘qiysiz, to‘g‘ri o‘qilgan so‘zlar ko‘rinib boradi.",
        "Surani oching va “O‘zingizni tekshiring”ni yoqing.",
        "Mikrofonni bosing va yoddan o‘qing.",
        "To‘g‘ri so‘zlar ko‘rinadi, xatolar qizarib qoladi. Kuniga bitta tekshiruv bepul, ortig‘i uchun Hifz+ kerak.",
        note = "O‘qiyotganingizda tinglaydi. So‘zni o‘tkazib yuborishi yoki xato belgilashi mumkin, ayniqsa shovqinda. Harakatlar va tajvid qoidalarini tekshirmaydi va ustozning o‘rnini bosmaydi. Ovozingiz telefondan chiqmaydi va saqlanmaydi.",
    ),
    FeatureId.MEANINGS to f(
        "Ma’nolar: oyatma-oyat", "Lentadek yuqoriga varaqlang: ekranda bitta oyat va uning ma’nosi.",
        "“Qur’on” bo‘limini oching va “Ma’nolar: oyatma-oyat” kartasini bosing.",
        "Qayerdan boshlashni tanlang: “Davom etish” yoki “Sura tanlash”.",
        "Yuqoriga varaqlang: keyingi oyat va uning tarjimasi.",
    ),
    FeatureId.TAFSIR to f(
        "Tafsir", "Oyatning olimlar tomonidan sharhi, o‘qishdan chiqmasdan.",
        "Oyatni o‘quvchida oching.",
        "Oyat amallarida “Tafsir”ni bosing.",
        "Tafsir kitobini tanlang va o‘qing.",
    ),
    FeatureId.TAJWEED to f(
        "Tajvid", "Matndagi ranglar o‘qish qoidalarini ko‘rsatadi.",
        "“Sozlamalar” bo‘limini oching.",
        "“Tajvid”ni yoqing.",
        "Surani oching: qoidali harflar bo‘yalgan.",
    ),
    FeatureId.WORD_MEANINGS to f(
        "So‘z ma’nolari", "So‘zni bossangiz, ma’nosini ko‘rasiz.",
        "Sozlamalarda “So‘z ma’nolari”ni yoqing.",
        "Surani oching va so‘zni bosing.",
        "So‘z tagida uning ma’nosi paydo bo‘ladi.",
    ),
    FeatureId.NOTES to f(
        "Eslatmalarim", "Oyatlarga yozgan eslatmalaringiz bir joyda, qidiruv bilan.",
        "Oyatni bosing va “Eslatma”ni tanlang.",
        "Eslab qolmoqchi bo‘lganingizni yozing.",
        "Barcha eslatmalarni sozlamalarda, “Eslatmalarim”da topasiz.",
    ),
    FeatureId.WALLPAPER to f(
        "Oyatli fon rasmi", "Telefon ekrani uchun oyatli rasm.",
        "Oyatni bosing va “Fon rasmi”ni tanlang.",
        "Ko‘rinishni tanlang.",
        "Rasmni saqlang va ekranga o‘rnating.",
    ),
    FeatureId.KHATM to f(
        "Xatm", "Butun Qur’onni tanlangan sanagacha o‘qish: ilova kunlik me’yorni hisoblaydi.",
        "“Dars” bo‘limini oching va “Xatm”ni bosing.",
        "Qaysi sanagacha tugatmoqchi ekaningizni tanlang.",
        "Kunlik me’yorni o‘qing va o‘qiganingizni belgilang.",
    ),
    FeatureId.RAMADAN to f(
        "Ramazon", "Oy haqida hammasi bir joyda: oyning kuni, kun juzi va xatmingiz.",
        "“Ochish”ni bosing: Ramazon bo‘limi ochiladi, oydan tashqarida ham.",
        "Kun juzini va xatm borishini ko‘ring.",
        "Bu yerdan oxirgi o‘n kecha, namozlar bo‘yicha xatm va yakunlar ochiladi.",
    ),
    FeatureId.TEN_NIGHTS to f(
        "Oxirgi o‘n kecha", "Ramazonning oxirgi o‘n kechasining har biri uchun Qur’ondan qisqa to‘plam.",
        "“Ramazon” bo‘limini oching.",
        "“Oxirgi o‘n kecha”ni bosing.",
        "Kechani tanlang va uning to‘plamini o‘qing.",
    ),
    FeatureId.KHATM_PRAYERS to f(
        "Namozlar bo‘yicha xatm", "Qolgan sahifalar Ramazonning qolgan kunlari namozlari bo‘yicha bo‘linadi.",
        "“Ramazon” bo‘limini oching.",
        "“Namozlar bo‘yicha xatm”ni bosing.",
        "Har namozdan keyin ko‘rsatilgan miqdorda sahifa o‘qing.",
    ),
    FeatureId.RAMADAN_SUMMARY to f(
        "Ramazon yakunlari", "Oy davomida nimani o‘qidingiz va yodladingiz.",
        "“Ramazon” bo‘limini oching.",
        "“Ramazon yakunlari”ni bosing.",
        "Oy yakunlarini ko‘rib chiqing. Ularga istalgan kuni qaytish mumkin.",
    ),
    FeatureId.TARAWIH to f(
        "Taroveh men bilan", "Har kecha imom nimani o‘qiganini belgilang, ilova Ramazon xatmingizni olib boradi.",
        "Ramazon bo‘limida “Taroveh men bilan”ni oching.",
        "Namozdan keyin imom qayergacha o‘qiganini belgilang.",
        "Xohlasangiz, “Imomni tinglash (beta)”ni yoqing: ilova Qur’ondagi o‘rinni o‘zi topadi.",
    ),
    FeatureId.SEASONS to f(
        "Maxsus kunlar", "Maxsus kunlar haqida eslatma: juma kuni Kahf, kechasi Mulk, hijriy oylar.",
        "“Dars” bo‘limini oching: tepada joriy kun kartasi bor.",
        "Juma kuni unda Kahf surasi, kechasi Mulk.",
        "O‘qishni ochish uchun kartani bosing.",
    ),
    FeatureId.RECITERS to f(
        "Qorilar va pleer", "Qori, tezlik va takrorni tanlang, oyatni yana eshiting.",
        "Surani oching va “Tinglash”ni bosing.",
        "Qori, tezlik va takrorlar sonini tanlang.",
        "“Aks-sado”ni yoqing: qori o‘qiydi, so‘ng siz takrorlashingiz uchun pauza.",
    ),
    FeatureId.DOWNLOADS to f(
        "Yuklashlar", "Internetsiz tinglash va o‘qish uchun ovoz va tarjimalarni yuklab oling.",
        "“Sozlamalar”ni oching va “Yuklashlar”ni bosing.",
        "Qori yoki tarjimani tanlang va “Yuklab olish”ni bosing.",
        "Yuklanishni kuzating. Telefondagi bo‘sh joy darhol ko‘rinadi.",
    ),
    FeatureId.REMINDERS to f(
        "Eslatma", "Darsni o‘zingizga qulay vaqtda eslatamiz.",
        "“Sozlamalar”ni oching va “Eslatma”ni toping.",
        "Vaqt va hafta kunlarini tanlang.",
        "Telefon so‘raganda bildirishnomalarga ruxsat bering.",
    ),
    FeatureId.BACKUP to f(
        "Zaxira nusxa", "Natijangizni faylga saqlang va boshqa telefonda qaytaring.",
        "“Sozlamalar”ni oching va “Zaxira nusxa”ni toping.",
        "“Saqlash”ni bosing va faylni qayerga qo‘yishni tanlang.",
        "Yangi telefonda “Tiklash”ni bosing va shu faylni tanlang.",
    ),
    FeatureId.ICLOUD to f(
        "iCloud sinxronlash", "Natijangiz iCloud orqali qurilmalaringiz o‘rtasida o‘zi ko‘chib yuradi.",
        "“Sozlamalar”ni oching va “iCloud sinxronlash”ni toping.",
        "Uni bir xil Apple ID li har bir qurilmada yoqing.",
        "Natija o‘zi yangilanadi. Sinxronlash Hifz+ ga kiradi, nusxa fayli bepul.",
    ),
    FeatureId.WIDGETS to f(
        "Vidjetlar", "Kun darsi bosh ekranda: bugun nima qolganini ko‘rasiz.",
        "Bosh ekranning bo‘sh joyini bosib turing.",
        "Vidjetlarni oching va Quran Hifz ni toping.",
        "Vidjetni tanlang va ekranga qo‘ying.",
    ),
)

private val turkishTexts: Map<FeatureId, FeatureText> = mapOf(
    FeatureId.LESSON to f(
        "Günün dersi", "Günde tek ders: yeni, yakın ve eski. Gereken her şey tek yerde.",
        "Yeni: bölümü dinleyin, okuyun, sonra metne bakmadan hatırlayın.",
        "Yakın: son günlerde ezberlediklerinizi tekrar edin.",
        "Eski: uzun zaman önce ezberlediklerinizi tazeleyin, unutulmasın.",
    ),
    FeatureId.PLAN to f(
        "Planım", "Neyi ezberlediğiniz, hangi sırayla ve hangi hızla.",
        "Ders sekmesini açın ve Planım’a dokunun.",
        "Ezberlemek istediğiniz sureleri ve rahat bir hız seçin.",
        "Uygulama her gün için bölümü kendisi seçer.",
    ),
    FeatureId.LISTEN_OLD to f(
        "Eskiyi dinle", "Uzun zaman önce ezberlediklerinizi bir iş yaparken dinleyin: elleriniz serbest kalır.",
        "Günün dersini açın.",
        "Eski bölümünde Dinle’ye dokunun.",
        "Dinleyin ve kâriyi tekrar edin, sonra nasıl geçtiğini işaretleyin.",
    ),
    FeatureId.QUIZ to f(
        "Test", "Geçtikleriniz hakkında birkaç kısa soru. Tekrarlarınıza hiçbir şey yazılmaz.",
        "Ders sekmesini açın ve Test’e dokunun.",
        "Soruları yanıtlayın: ayeti sürdürün, sureyi söyleyin.",
        "Sonunda nasıl geçtiğini ve neyi tekrar etmeniz gerektiğini görün.",
    ),
    FeatureId.HARD_PLACES to f(
        "Zor yerler", "En çok yanıldığınız ayetler tek yerde toplanır.",
        "İlerleme sekmesini açın.",
        "Zor yerler bölümünü bulun.",
        "Çalış’a dokunun: ayetler tek tek gelir, her seferde en çok yirmi.",
    ),
    FeatureId.CHECK to f(
        "Kendinizi sınayın", "Metin gizli: ayeti kendiniz hatırlarsınız, sonra kontrol edersiniz.",
        "Bir sureyi açın ve Kendinizi sınayın’ı açın.",
        "Metin kapalıyken ezberden okuyun.",
        "Ayeti açın, karşılaştırın ve Hatırlıyorum ya da Yanıldım’ı işaretleyin.",
    ),
    FeatureId.RECITE_ALOUD to f(
        "Sesli oku", "Bir bölümü sesli okuyun: uygulama dinler ve nerede takıldığınızı gösterir.",
        "Derste Hatırla adımına gelin.",
        "Sesli oku’ya dokunun ve ezberden okuyun.",
        "Uygulama atlanan ve yanlış kelimeleri işaretler. Günde bir kontrol ücretsizdir, fazlası için Hifz+ gerekir.",
        note = "Siz okurken dinler. Bir kelimeyi atlayabilir ya da yanlış işaretleyebilir, özellikle gürültüde. Harekeleri ve tecvid kurallarını denetlemez, hocanın yerini tutmaz. Sesiniz telefondan çıkmaz ve kaydedilmez.",
    ),
    FeatureId.SIMILAR to f(
        "Benzer ayetler", "Bazı ayetler birbirine benzer ve karıştırmak kolaydır. Uygulama bu yerleri işaretler.",
        "Bir sureyi açın: benzer ayetlerde bir işaret vardır.",
        "Ayetlerin nasıl ayrıldığını görmek için işarete dokunun.",
        "Karşılaştır’a dokunun ve ayırt etmeyi çalışın.",
    ),
    FeatureId.REPORT to f(
        "Hoca için rapor", "Çalışmalarınız hakkında hocaya gösterebileceğiniz kısa bir rapor.",
        "İlerleme sekmesini açın.",
        "Hoca için rapor’a dokunun ve bir dönem seçin.",
        "Raporu hocanıza uygun bir yolla gönderin.",
    ),
    FeatureId.READER to f(
        "Sure okuma", "Arapça metin, çeviri ve ses tek ekranda.",
        "Kur’an sekmesini açın ve bir sure seçin.",
        "Metni kaydırın. Bir ayete dokunursanız işlemleri açılır.",
        "Aa düğmesi yazı boyutunu ve yazı tipini değiştirir.",
    ),
    FeatureId.MUSHAF to f(
        "Mushaf sayfaları", "Basılı Kur’an’daki gibi sayfalar.",
        "Kur’an sekmesini açın ve bir sure seçin.",
        "Okuyucuda Sayfalar kipini açın.",
        "Sayfaları parmağınızla çevirin. Bir ayete dokunursanız işlemleri açılır.",
    ),
    FeatureId.FOLLOW to f(
        "Okumayı izle", "Siz sesli okursunuz, vurgu sesinizi izler. Ücretsiz ve sınırsız.",
        "Bir sureyi açın ve Okumayı izle’ye dokunun.",
        "Sesli okuyun: ulaştığınız kelime vurgulanır.",
        "Bitirince Durdur’a dokunun.",
        note = "Siz okurken dinler ve hangi kelimeye ulaştığınızı gösterir. Bir kelimeyi atlayabilir ya da yanlış işaretleyebilir, özellikle gürültüde. Harekeleri ve tecvid kurallarını denetlemez, hocanın yerini tutmaz. Sesiniz telefondan çıkmaz ve kaydedilmez.",
    ),
    FeatureId.VOICE_CHECK to f(
        "Kendinizi sesle sınayın", "Metin gizli, ezberden sesli okursunuz, doğru okuduğunuz kelimeler belirir.",
        "Bir sureyi açın ve Kendinizi sınayın’ı açın.",
        "Mikrofona dokunun ve ezberden okuyun.",
        "Doğru kelimeler belirir, hatalar kızarır. Günde bir kontrol ücretsizdir, fazlası için Hifz+ gerekir.",
        note = "Siz okurken dinler. Bir kelimeyi atlayabilir ya da yanlış işaretleyebilir, özellikle gürültüde. Harekeleri ve tecvid kurallarını denetlemez, hocanın yerini tutmaz. Sesiniz telefondan çıkmaz ve kaydedilmez.",
    ),
    FeatureId.MEANINGS to f(
        "Anlamlar: ayet ayet", "Akış gibi yukarı kaydırın: ekranda bir ayet ve anlamı.",
        "Kur’an sekmesini açın ve Anlamlar: ayet ayet kartına dokunun.",
        "Nereden başlayacağınızı seçin: Devam et ya da Sure seç.",
        "Yukarı kaydırın: sıradaki ayet ve çevirisi.",
    ),
    FeatureId.TAFSIR to f(
        "Tefsir", "Ayetin âlimler tarafından açıklaması, okumadan çıkmadan.",
        "Okuyucuda bir ayeti açın.",
        "Ayet işlemlerinde Tefsir’e dokunun.",
        "Bir tefsir kitabı seçin ve okuyun.",
    ),
    FeatureId.TAJWEED to f(
        "Tecvid", "Metindeki renkler okuma kurallarını gösterir.",
        "Ayarlar sekmesini açın.",
        "Tecvid’i açın.",
        "Bir sureyi açın: kuralı olan harfler renklidir.",
    ),
    FeatureId.WORD_MEANINGS to f(
        "Kelime anlamları", "Bir kelimeye dokunun, anlamını görün.",
        "Ayarlarda Kelime anlamları’nı açın.",
        "Bir sureyi açın ve bir kelimeye dokunun.",
        "Kelimenin altında anlamı belirir.",
    ),
    FeatureId.NOTES to f(
        "Notlarım", "Ayetlere yazdığınız notlar tek yerde, aramayla.",
        "Bir ayete dokunun ve Not’u seçin.",
        "Aklınızda tutmak istediğinizi yazın.",
        "Tüm notları ayarlarda, Notlarım’da bulursunuz.",
    ),
    FeatureId.WALLPAPER to f(
        "Ayetli duvar kâğıdı", "Telefon ekranınız için ayetli bir resim.",
        "Bir ayete dokunun ve Duvar kâğıdı’nı seçin.",
        "Bir görünüm seçin.",
        "Resmi kaydedin ve ekrana ayarlayın.",
    ),
    FeatureId.KHATM to f(
        "Hatim", "Kur’an’ın tamamını seçtiğiniz tarihe kadar okuyun: uygulama günlük payı hesaplar.",
        "Ders sekmesini açın ve Hatim’e dokunun.",
        "Bitirmek istediğiniz tarihi seçin.",
        "Günlük payınızı okuyun ve okuduklarınızı işaretleyin.",
    ),
    FeatureId.RAMADAN to f(
        "Ramazan", "Ay hakkında her şey tek yerde: ayın günü, günün cüzü ve hatminiz.",
        "Aç’a dokunun: Ramazan bölümü, ay dışında bile açılır.",
        "Günün cüzünü ve hatminizin ilerleyişini görün.",
        "Buradan son on gece, namazlara göre hatim ve özet açılır.",
    ),
    FeatureId.TEN_NIGHTS to f(
        "Son on gece", "Ramazan’ın son on gecesinin her biri için Kur’an’dan kısa bir derleme.",
        "Ramazan bölümünü açın.",
        "Son on gece’ye dokunun.",
        "Bir gece seçin ve derlemesini okuyun.",
    ),
    FeatureId.KHATM_PRAYERS to f(
        "Namazlara göre hatim", "Kalan sayfalar Ramazan’ın kalan günlerinin namazlarına bölünür.",
        "Ramazan bölümünü açın.",
        "Namazlara göre hatim’e dokunun.",
        "Her namazdan sonra gösterilen sayıda sayfa okuyun.",
    ),
    FeatureId.RAMADAN_SUMMARY to f(
        "Ramazan özeti", "Ay boyunca neler okuduğunuz ve ezberlediğiniz.",
        "Ramazan bölümünü açın.",
        "Ramazan özeti’ne dokunun.",
        "Ayın özetine göz atın. İstediğiniz gün geri dönebilirsiniz.",
    ),
    FeatureId.TARAWIH to f(
        "Teravih benimle", "Her gece imamın ne okuduğunu işaretleyin, uygulama Ramazan hatminizi tutar.",
        "Ramazan bölümünde Teravih benimle’yi açın.",
        "Namazdan sonra imamın nereye kadar okuduğunu işaretleyin.",
        "İsterseniz İmamı dinle (beta)’yı açın: uygulama Kur’an’daki yeri kendisi bulur.",
    ),
    FeatureId.SEASONS to f(
        "Özel günler", "Özel günlerin hatırlatması: cuma Kehf, geceleri Mülk, hicri aylar.",
        "Ders sekmesini açın: üstte günün kartı vardır.",
        "Cuma günü Kehf suresi, geceleri Mülk suresi.",
        "Okumayı açmak için karta dokunun.",
    ),
    FeatureId.RECITERS to f(
        "Kâriler ve oynatıcı", "Bir kâri, hız ve tekrar seçin; ayeti yeniden dinleyin.",
        "Bir sureyi açın ve Dinle’ye dokunun.",
        "Kâriyi, hızı ve tekrar sayısını seçin.",
        "Yankı’yı açın: kâri okur, sonra sizin tekrar etmeniz için bir ara verilir.",
    ),
    FeatureId.DOWNLOADS to f(
        "İndirilenler", "İnternetsiz dinlemek ve okumak için ses ve çevirileri indirin.",
        "Ayarlar’ı açın ve İndirilenler’e dokunun.",
        "Bir kâri ya da çeviri seçin ve İndir’e dokunun.",
        "İndirmeyi izleyin. Telefondaki boş yer hemen görünür.",
    ),
    FeatureId.REMINDERS to f(
        "Hatırlatma", "Dersinizi size uygun bir saatte hatırlatırız.",
        "Ayarlar’ı açın ve Hatırlatma’yı bulun.",
        "Saati ve haftanın günlerini seçin.",
        "Telefon sorunca bildirimlere izin verin.",
    ),
    FeatureId.BACKUP to f(
        "Yedek", "İlerlemenizi bir dosyaya kaydedin ve başka bir telefonda geri getirin.",
        "Ayarlar’ı açın ve Yedek’i bulun.",
        "Kaydet’e dokunun ve dosyayı nereye koyacağınızı seçin.",
        "Yeni telefonda Geri yükle’ye dokunun ve bu dosyayı seçin.",
    ),
    FeatureId.ICLOUD to f(
        "iCloud eşitleme", "İlerlemeniz iCloud ile cihazlarınız arasında kendiliğinden taşınır.",
        "Ayarlar’ı açın ve iCloud eşitleme’yi bulun.",
        "Aynı Apple ID’ye sahip her cihazda açın.",
        "İlerleme kendiliğinden güncellenir. Eşitleme Hifz+ içindedir, yedek dosyası ücretsizdir.",
    ),
    FeatureId.WIDGETS to f(
        "Widget’lar", "Günün dersi ana ekranda: bugün neyin kaldığını görürsünüz.",
        "Ana ekranda boş bir yere basılı tutun.",
        "Widget’ları açın ve Quran Hifz’i bulun.",
        "Bir widget seçin ve ekrana yerleştirin.",
    ),
)
