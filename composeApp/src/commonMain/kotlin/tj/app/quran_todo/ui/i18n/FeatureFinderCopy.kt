package tj.app.quran_todo.ui.i18n

import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.ui.features.FeatureId

/**
 * The words that make the "Features" catalog a finder (UX26-E): a "Where to find it" line for every feature, and simple synonyms the
 * search also matches («шрифт» finds «Текст и шрифт»). Written in the five app languages; the Tajik, Uzbek and Turkish wording has to be
 * checked by a native speaker (see docs/redesign/GLOSSARY.md).
 *
 * [TEXT_FONT] is not a [FeatureId] (the catalog of the features keeps its keys): it is the one extra row of the screen, a link to
 * «Text and font».
 */
class FeatureFinderCopy(
    private val language: AppLanguage,
    private val where: Map<FeatureId, String>,
    private val synonyms: Map<FeatureId, String>,
    val textOneLine: String,
    val textSteps: List<String>,
    val textWhere: String,
    private val textSynonyms: String,
) {
    init {
        require(textSteps.size == 3) { "three steps" }
    }

    /** "Where to find it": one line, naming the tab and the button. */
    fun whereToFind(id: FeatureId): String = where.getValue(id)

    /** Words, other than the title and the line, that find [id] in the search (lower case, separated by spaces). */
    fun synonymsOf(id: FeatureId): String = synonyms.getValue(id)

    fun textSynonyms(): String = textSynonyms

    /** The ids that no table covers (the test keeps it empty). */
    fun missing(): List<FeatureId> = FeatureId.entries.filter { it !in where || it !in synonyms }
}

/** Does every word of [query] occur in [haystack]? Case and «ё» do not matter; an empty query matches everything. */
fun searchMatches(query: String, haystack: String): Boolean {
    val words = normalizeForSearch(query).split(' ').filter { it.isNotEmpty() }
    if (words.isEmpty()) return true
    val text = normalizeForSearch(haystack)
    return words.all { it in text }
}

fun normalizeForSearch(text: String): String =
    text.lowercase().replace('ё', 'е').replace('’', '\'').replace('‘', '\'').replace('ʻ', '\'').replace('`', '\'').trim()

private fun table(vararg rows: Pair<FeatureId, String>): Map<FeatureId, String> = mapOf(*rows)

fun featureFinderCopy(language: AppLanguage): FeatureFinderCopy = when (language) {
    AppLanguage.RU -> FeatureFinderCopy(
        language, ruWhere, ruSyn,
        textOneLine = "Размер арабского текста, перевода и самого приложения, и сразу образец.",
        textSteps = listOf(
            "Откройте «Настройки» и нажмите «Текст и шрифт».",
            "Нажмите «Обычный», «Крупный» или «Очень крупный».",
            "Или подберите размеры ползунками: образец сверху меняется сразу.",
        ),
        textWhere = "«Настройки» → «Текст и шрифт»; на экране суры — кнопка «Aa».",
        textSynonyms = "размер шрифт буквы крупнее крупный мелкий мелко не вижу плохо вижу очки зрение арабский перевод масштаб",
    )

    AppLanguage.EN -> FeatureFinderCopy(
        language, enWhere, enSyn,
        textOneLine = "The size of the Arabic text, the translation and the app itself, with a sample.",
        textSteps = listOf(
            "Open «Settings» and tap «Text and font».",
            "Tap «Normal», «Large» or «Extra large».",
            "Or set the sizes with the sliders: the sample at the top changes at once.",
        ),
        textWhere = "«Settings» → «Text and font»; on the surah screen, the «Aa» button.",
        textSynonyms = "size font letters bigger larger smaller small can't see eyesight glasses arabic translation zoom",
    )

    AppLanguage.TG -> FeatureFinderCopy(
        language, tgWhere, tgSyn,
        textOneLine = "Андозаи матни арабӣ, тарҷума ва худи барнома, бо намуна.",
        textSteps = listOf(
            "«Танзимот»-ро кушоед ва «Матн ва хат»-ро пахш кунед.",
            "«Муқаррарӣ», «Калон» ё «Хеле калон»-ро пахш кунед.",
            "Ё андозаҳоро бо лағжонак танзим кунед: намунаи боло фавран тағйир меёбад.",
        ),
        textWhere = "«Танзимот» → «Матн ва хат»; дар экрани сура — тугмаи «Aa».",
        textSynonyms = "андоза хат ҳарф калон хурд намебинам чашм айнак арабӣ тарҷума",
    )

    AppLanguage.UZ -> FeatureFinderCopy(
        language, uzWhere, uzSyn,
        textOneLine = "Arabcha matn, tarjima va ilovaning o‘zi o‘lchami, namuna bilan.",
        textSteps = listOf(
            "«Sozlamalar»ni oching va «Matn va shrift»ni bosing.",
            "«Oddiy», «Katta» yoki «Juda katta»ni bosing.",
            "Yoki o‘lchamlarni slayder bilan tanlang: yuqoridagi namuna darhol o‘zgaradi.",
        ),
        textWhere = "«Sozlamalar» → «Matn va shrift»; sura ekranida — «Aa» tugmasi.",
        textSynonyms = "o'lcham razmer shrift harf katta kichik ko'rmayman ko'z ko'zoynak arabcha tarjima",
    )

    AppLanguage.TR -> FeatureFinderCopy(
        language, trWhere, trSyn,
        textOneLine = "Arapça metnin, mealin ve uygulamanın boyutu, bir örnekle.",
        textSteps = listOf(
            "«Ayarlar»ı açın ve «Metin ve yazı tipi»ne dokunun.",
            "«Normal», «Büyük» veya «Çok büyük»e dokunun.",
            "Ya da boyutları kaydırıcılarla ayarlayın: üstteki örnek hemen değişir.",
        ),
        textWhere = "«Ayarlar» → «Metin ve yazı tipi»; sure ekranında «Aa» düğmesi.",
        textSynonyms = "boyut punto yazı harf büyük küçük göremiyorum göz gözlük arapça meal çeviri",
    )
}

// ---------------------------------------------------------------- Russian

private val ruWhere = table(
    FeatureId.LESSON to "Вкладка «Урок».",
    FeatureId.PLAN to "Вкладка «Урок», строка «Мой план».",
    FeatureId.LISTEN_OLD to "Вкладка «Урок», часть «Старое», кнопка «Слушать».",
    FeatureId.QUIZ to "Вкладка «Урок», кнопка «Тест».",
    FeatureId.HARD_PLACES to "Вкладка «Прогресс», раздел «Трудные места».",
    FeatureId.CHECK to "На экране суры — кнопка «Проверьте себя».",
    FeatureId.RECITE_ALOUD to "В уроке, на шаге «Вспомнить», кнопка «Прочитать вслух».",
    FeatureId.SIMILAR to "На экране суры — метка у похожих аятов.",
    FeatureId.REPORT to "Вкладка «Прогресс», кнопка «Отчёт для устаза».",
    FeatureId.READER to "Вкладка «Коран», выберите суру.",
    FeatureId.MUSHAF to "На экране суры — переключатель «Страницы / Текст».",
    FeatureId.FOLLOW to "На экране суры — кнопка «Следить за чтением».",
    FeatureId.VOICE_CHECK to "На экране суры — «Проверьте себя», затем значок микрофона.",
    FeatureId.MEANINGS to "Вкладка «Коран», карточка «Смыслы: аят за аятом».",
    FeatureId.TAFSIR to "На экране суры нажмите на аят, затем «Тафсир».",
    FeatureId.TAJWEED to "На экране суры — кнопка «Aa», строка «Таджвид».",
    FeatureId.WORD_MEANINGS to "На экране суры — кнопка «Aa», строка «Значения слов».",
    FeatureId.NOTES to "На экране суры нажмите на аят, затем «Заметка». Все заметки: «Настройки» → «Мои заметки».",
    FeatureId.WALLPAPER to "На экране суры нажмите на аят, затем «Обои».",
    FeatureId.KHATM to "Вкладка «Урок», кнопка «Хатм».",
    FeatureId.RAMADAN to "Вкладка «Урок», карточка «Рамадан».",
    FeatureId.TEN_NIGHTS to "Раздел «Рамадан» → «Последние десять ночей».",
    FeatureId.KHATM_PRAYERS to "Раздел «Рамадан» → «Хатм по намазам».",
    FeatureId.RAMADAN_SUMMARY to "Раздел «Рамадан» → «Итоги Рамадана».",
    FeatureId.TARAWIH to "Раздел «Рамадан» → «Таравих со мной».",
    FeatureId.SEASONS to "Вкладка «Урок», карточка текущего дня сверху.",
    FeatureId.RECITERS to "На экране суры — кнопка «Слушать». Чтец: «Настройки» → «Чтец».",
    FeatureId.DOWNLOADS to "«Настройки» → «Загрузки».",
    FeatureId.REMINDERS to "«Настройки» → «Напоминания».",
    FeatureId.BACKUP to "«Настройки» → «Резервная копия».",
    FeatureId.ICLOUD to "«Настройки» → «Синхронизация iCloud».",
    FeatureId.WIDGETS to "Главный экран: нажмите и подержите пустое место, затем виджеты → Quran Hifz.",
)

private val ruSyn = table(
    FeatureId.LESSON to "занятие ежедневный задание сегодня новое недавнее старое",
    FeatureId.PLAN to "заучивание хифз темп сколько аятов в день цель",
    FeatureId.LISTEN_OLD to "повторение слушать повторить выученное",
    FeatureId.QUIZ to "экзамен проверка вопросы викторина",
    FeatureId.HARD_PLACES to "ошибки слабые места тренировка",
    FeatureId.CHECK to "по памяти скрыть текст вспомнить самопроверка",
    FeatureId.RECITE_ALOUD to "вслух микрофон читать голосом проверка",
    FeatureId.SIMILAR to "похожие двойники путаю муташабихат",
    FeatureId.REPORT to "учитель устаз отчет поделиться",
    FeatureId.READER to "читать сура текст чтение",
    FeatureId.MUSHAF to "страницы мусхаф книга печатный",
    FeatureId.FOLLOW to "подсветка слежение читаю вслух голос",
    FeatureId.VOICE_CHECK to "голос микрофон по памяти вслух",
    FeatureId.MEANINGS to "лента перевод листать смыслы",
    FeatureId.TAFSIR to "толкование объяснение комментарий",
    FeatureId.TAJWEED to "тажвид правила чтения цвета",
    FeatureId.WORD_MEANINGS to "слова перевод слов словарь",
    FeatureId.NOTES to "заметка запись блокнот",
    FeatureId.WALLPAPER to "обои картинка фон открытка",
    FeatureId.KHATM to "хатм прочитать коран целиком дата план чтения",
    FeatureId.RAMADAN to "рамазан рамадан пост месяц",
    FeatureId.TEN_NIGHTS to "десять ночей ночь предопределения",
    FeatureId.KHATM_PRAYERS to "намаз хатм страницы после намаза",
    FeatureId.RAMADAN_SUMMARY to "итоги результат месяц",
    FeatureId.TARAWIH to "таравих тарвих имам намаз ночной",
    FeatureId.SEASONS to "пятница кахф мульк особые дни хиджра месяц",
    FeatureId.RECITERS to "чтец кари звук плеер скорость повтор эхо голос",
    FeatureId.DOWNLOADS to "скачать без интернета офлайн память загрузить",
    FeatureId.REMINDERS to "уведомление напомнить время будильник",
    FeatureId.BACKUP to "копия сохранить файл перенос восстановить резерв",
    FeatureId.ICLOUD to "айклауд синхронизация устройства облако",
    FeatureId.WIDGETS to "виджет главный экран",
)

// ---------------------------------------------------------------- English

private val enWhere = table(
    FeatureId.LESSON to "The «Lesson» tab.",
    FeatureId.PLAN to "The «Lesson» tab, the «My plan» row.",
    FeatureId.LISTEN_OLD to "The «Lesson» tab, the «Old» part, the «Listen» button.",
    FeatureId.QUIZ to "The «Lesson» tab, the «Test» button.",
    FeatureId.HARD_PLACES to "The «Progress» tab, the «Hard places» section.",
    FeatureId.CHECK to "On the surah screen: the «Check yourself» button.",
    FeatureId.RECITE_ALOUD to "In the lesson, at the «Recall» step: the «Recite aloud» button.",
    FeatureId.SIMILAR to "On the surah screen: the mark beside similar ayahs.",
    FeatureId.REPORT to "The «Progress» tab, the «Report for your teacher» button.",
    FeatureId.READER to "The «Quran» tab: choose a surah.",
    FeatureId.MUSHAF to "On the surah screen: the «Pages / Text» switch.",
    FeatureId.FOLLOW to "On the surah screen: the «Follow my reading» button.",
    FeatureId.VOICE_CHECK to "On the surah screen: «Check yourself», then the microphone.",
    FeatureId.MEANINGS to "The «Quran» tab, the «Meanings: ayah by ayah» card.",
    FeatureId.TAFSIR to "On the surah screen tap an ayah, then «Tafsir».",
    FeatureId.TAJWEED to "On the surah screen: the «Aa» button, the «Tajweed» row.",
    FeatureId.WORD_MEANINGS to "On the surah screen: the «Aa» button, the «Word meanings» row.",
    FeatureId.NOTES to "On the surah screen tap an ayah, then «Note». All notes: «Settings» → «My notes».",
    FeatureId.WALLPAPER to "On the surah screen tap an ayah, then «Wallpaper».",
    FeatureId.KHATM to "The «Lesson» tab, the «Khatm» button.",
    FeatureId.RAMADAN to "The «Lesson» tab, the «Ramadan» card.",
    FeatureId.TEN_NIGHTS to "The «Ramadan» section → «The last ten nights».",
    FeatureId.KHATM_PRAYERS to "The «Ramadan» section → «Khatm by prayers».",
    FeatureId.RAMADAN_SUMMARY to "The «Ramadan» section → «Ramadan in review».",
    FeatureId.TARAWIH to "The «Ramadan» section → «Taraweeh with me».",
    FeatureId.SEASONS to "The «Lesson» tab: the card of the current day at the top.",
    FeatureId.RECITERS to "On the surah screen: the «Listen» button. The reciter: «Settings» → «Reciter».",
    FeatureId.DOWNLOADS to "«Settings» → «Downloads».",
    FeatureId.REMINDERS to "«Settings» → «Reminders».",
    FeatureId.BACKUP to "«Settings» → «Backup».",
    FeatureId.ICLOUD to "«Settings» → «iCloud sync».",
    FeatureId.WIDGETS to "The home screen: touch and hold an empty spot, then widgets → Quran Hifz.",
)

private val enSyn = table(
    FeatureId.LESSON to "daily session task today new recent old",
    FeatureId.PLAN to "memorizing hifz pace how many ayahs a day goal",
    FeatureId.LISTEN_OLD to "review listen revise memorized",
    FeatureId.QUIZ to "exam quiz questions check",
    FeatureId.HARD_PLACES to "mistakes weak spots practice drill",
    FeatureId.CHECK to "from memory hide text recall self-test",
    FeatureId.RECITE_ALOUD to "aloud microphone voice speak recite",
    FeatureId.SIMILAR to "similar twins confuse mutashabihat",
    FeatureId.REPORT to "teacher ustaz share report",
    FeatureId.READER to "read surah text reading",
    FeatureId.MUSHAF to "pages mushaf book printed",
    FeatureId.FOLLOW to "highlight follow read aloud voice",
    FeatureId.VOICE_CHECK to "voice microphone from memory aloud",
    FeatureId.MEANINGS to "feed translation swipe meanings",
    FeatureId.TAFSIR to "explanation commentary interpretation",
    FeatureId.TAJWEED to "tajwid rules colours recitation",
    FeatureId.WORD_MEANINGS to "words dictionary word by word",
    FeatureId.NOTES to "note notebook write",
    FeatureId.WALLPAPER to "wallpaper picture background image",
    FeatureId.KHATM to "khatm finish the whole quran read date reading plan",
    FeatureId.RAMADAN to "ramadan ramazan fasting month",
    FeatureId.TEN_NIGHTS to "ten nights laylat al-qadr",
    FeatureId.KHATM_PRAYERS to "prayer salah khatm pages after prayer",
    FeatureId.RAMADAN_SUMMARY to "summary results month",
    FeatureId.TARAWIH to "taraweeh tarawih imam night prayer",
    FeatureId.SEASONS to "friday kahf mulk special days hijri month",
    FeatureId.RECITERS to "reciter qari sound player speed repeat echo voice",
    FeatureId.DOWNLOADS to "download offline no internet storage",
    FeatureId.REMINDERS to "notification remind time alarm",
    FeatureId.BACKUP to "copy save file transfer restore export import",
    FeatureId.ICLOUD to "sync devices cloud icloud",
    FeatureId.WIDGETS to "widget home screen",
)

// ---------------------------------------------------------------- Tajik

private val tgWhere = table(
    FeatureId.LESSON to "Бахши «Дарс».",
    FeatureId.PLAN to "Бахши «Дарс», сатри «Нақшаи ман».",
    FeatureId.LISTEN_OLD to "Бахши «Дарс», қисми «Кӯҳна», тугмаи «Гӯш кардан».",
    FeatureId.QUIZ to "Бахши «Дарс», тугмаи «Тест».",
    FeatureId.HARD_PLACES to "Бахши «Пешрафт», бахши «Ҷойҳои душвор».",
    FeatureId.CHECK to "Дар экрани сура — тугмаи «Худро санҷед».",
    FeatureId.RECITE_ALOUD to "Дар дарс, дар қадами «Ба ёд овардан» — тугмаи «Бо овоз хондан».",
    FeatureId.SIMILAR to "Дар экрани сура — аломат дар оятҳои шабеҳ.",
    FeatureId.REPORT to "Бахши «Пешрафт», тугмаи «Ҳисобот барои устод».",
    FeatureId.READER to "Бахши «Қуръон», сураро интихоб кунед.",
    FeatureId.MUSHAF to "Дар экрани сура — гузариши «Саҳифаҳо / Матн».",
    FeatureId.FOLLOW to "Дар экрани сура — тугмаи «Пайравӣ аз хондан».",
    FeatureId.VOICE_CHECK to "Дар экрани сура — «Худро санҷед», сипас нишони микрофон.",
    FeatureId.MEANINGS to "Бахши «Қуръон», корти «Маъноҳо: оят ба оят».",
    FeatureId.TAFSIR to "Дар экрани сура ба оят пахш кунед, сипас «Тафсир».",
    FeatureId.TAJWEED to "Дар экрани сура — тугмаи «Aa», сатри «Таҷвид».",
    FeatureId.WORD_MEANINGS to "Дар экрани сура — тугмаи «Aa», сатри «Маънои калимаҳо».",
    FeatureId.NOTES to "Дар экрани сура ба оят пахш кунед, сипас «Ёддошт». Ҳамаи ёддоштҳо: «Танзимот» → «Ёддоштҳои ман».",
    FeatureId.WALLPAPER to "Дар экрани сура ба оят пахш кунед, сипас «Тасвири замина».",
    FeatureId.KHATM to "Бахши «Дарс», тугмаи «Хатм».",
    FeatureId.RAMADAN to "Бахши «Дарс», корти «Рамазон».",
    FeatureId.TEN_NIGHTS to "Бахши «Рамазон» → «Даҳ шаби охир».",
    FeatureId.KHATM_PRAYERS to "Бахши «Рамазон» → «Хатм аз рӯи намозҳо».",
    FeatureId.RAMADAN_SUMMARY to "Бахши «Рамазон» → «Натиҷаҳои Рамазон».",
    FeatureId.TARAWIH to "Бахши «Рамазон» → «Таровеҳ бо ман».",
    FeatureId.SEASONS to "Бахши «Дарс»: корти рӯзи ҷорӣ дар боло.",
    FeatureId.RECITERS to "Дар экрани сура — тугмаи «Гӯш кардан». Қорӣ: «Танзимот» → «Қорӣ».",
    FeatureId.DOWNLOADS to "«Танзимот» → «Боргириҳо».",
    FeatureId.REMINDERS to "«Танзимот» → «Ёдраскуниҳо».",
    FeatureId.BACKUP to "«Танзимот» → «Нусхаи эҳтиётӣ».",
    FeatureId.ICLOUD to "«Танзимот» → «Ҳамоҳангсозии iCloud».",
    FeatureId.WIDGETS to "Экрани асосӣ: ҷои холиро дароз пахш кунед, сипас виҷетҳо → Quran Hifz.",
)

private val tgSyn = table(
    FeatureId.LESSON to "машғулият имрӯз нав наздик кӯҳна вазифа",
    FeatureId.PLAN to "ҳифз аз бар кардан суръат чанд оят ҳадаф",
    FeatureId.LISTEN_OLD to "такрор гӯш кардан такрор кардан",
    FeatureId.QUIZ to "имтиҳон савол санҷиш",
    FeatureId.HARD_PLACES to "хато ҷойи душвор машқ",
    FeatureId.CHECK to "аз ёд пинҳон матн ба ёд овардан",
    FeatureId.RECITE_ALOUD to "овоз микрофон хондан",
    FeatureId.SIMILAR to "шабеҳ монанд омехта муташобиҳот",
    FeatureId.REPORT to "устод муаллим ҳисобот",
    FeatureId.READER to "хондан сура матн",
    FeatureId.MUSHAF to "саҳифа мусҳаф китоб",
    FeatureId.FOLLOW to "равшан пайравӣ овоз хондан",
    FeatureId.VOICE_CHECK to "овоз микрофон аз ёд",
    FeatureId.MEANINGS to "лента тарҷума маъно",
    FeatureId.TAFSIR to "шарҳ тафсир",
    FeatureId.TAJWEED to "таҷвид қоида ранг",
    FeatureId.WORD_MEANINGS to "калима луғат",
    FeatureId.NOTES to "ёддошт қайд дафтар",
    FeatureId.WALLPAPER to "замина акс расм",
    FeatureId.KHATM to "хатм тамоми қуръон сана",
    FeatureId.RAMADAN to "рамазон рӯза моҳ",
    FeatureId.TEN_NIGHTS to "даҳ шаб шаби қадр",
    FeatureId.KHATM_PRAYERS to "намоз хатм саҳифа",
    FeatureId.RAMADAN_SUMMARY to "натиҷа моҳ",
    FeatureId.TARAWIH to "таровеҳ имом намоз",
    FeatureId.SEASONS to "ҷумъа каҳф мулк рӯзҳои махсус ҳиҷрӣ",
    FeatureId.RECITERS to "қорӣ садо плеер суръат такрор",
    FeatureId.DOWNLOADS to "боргирӣ бе интернет хотира",
    FeatureId.REMINDERS to "ёдрас огоҳӣ вақт",
    FeatureId.BACKUP to "нусха захира файл интиқол барқарор",
    FeatureId.ICLOUD to "icloud ҳамоҳангсозӣ дастгоҳ абр",
    FeatureId.WIDGETS to "виҷет экрани асосӣ",
)

// ---------------------------------------------------------------- Uzbek

private val uzWhere = table(
    FeatureId.LESSON to "«Dars» bo‘limi.",
    FeatureId.PLAN to "«Dars» bo‘limi, «Mening rejam» qatori.",
    FeatureId.LISTEN_OLD to "«Dars» bo‘limi, «Eski» qismi, «Tinglash» tugmasi.",
    FeatureId.QUIZ to "«Dars» bo‘limi, «Test» tugmasi.",
    FeatureId.HARD_PLACES to "«Natija» bo‘limi, «Qiyin joylar».",
    FeatureId.CHECK to "Sura ekranida — «O‘zingizni tekshiring» tugmasi.",
    FeatureId.RECITE_ALOUD to "Darsda, «Eslash» qadamida — «Ovoz chiqarib o‘qish» tugmasi.",
    FeatureId.SIMILAR to "Sura ekranida — o‘xshash oyatlardagi belgi.",
    FeatureId.REPORT to "«Natija» bo‘limi, «Ustoz uchun hisobot» tugmasi.",
    FeatureId.READER to "«Qur'on» bo‘limi, surani tanlang.",
    FeatureId.MUSHAF to "Sura ekranida — «Sahifalar / Matn» almashtirgichi.",
    FeatureId.FOLLOW to "Sura ekranida — «O‘qishni kuzatish» tugmasi.",
    FeatureId.VOICE_CHECK to "Sura ekranida — «O‘zingizni tekshiring», keyin mikrofon belgisi.",
    FeatureId.MEANINGS to "«Qur'on» bo‘limi, «Ma’nolar: oyatma-oyat» kartasi.",
    FeatureId.TAFSIR to "Sura ekranida oyatni bosing, keyin «Tafsir».",
    FeatureId.TAJWEED to "Sura ekranida — «Aa» tugmasi, «Tajvid» qatori.",
    FeatureId.WORD_MEANINGS to "Sura ekranida — «Aa» tugmasi, «So‘z ma’nolari» qatori.",
    FeatureId.NOTES to "Sura ekranida oyatni bosing, keyin «Eslatma». Hammasi: «Sozlamalar» → «Eslatmalarim».",
    FeatureId.WALLPAPER to "Sura ekranida oyatni bosing, keyin «Fon rasmi».",
    FeatureId.KHATM to "«Dars» bo‘limi, «Xatm» tugmasi.",
    FeatureId.RAMADAN to "«Dars» bo‘limi, «Ramazon» kartasi.",
    FeatureId.TEN_NIGHTS to "«Ramazon» bo‘limi → «Oxirgi o‘n kecha».",
    FeatureId.KHATM_PRAYERS to "«Ramazon» bo‘limi → «Namozlar bo‘yicha xatm».",
    FeatureId.RAMADAN_SUMMARY to "«Ramazon» bo‘limi → «Ramazon yakunlari».",
    FeatureId.TARAWIH to "«Ramazon» bo‘limi → «Taroveh men bilan».",
    FeatureId.SEASONS to "«Dars» bo‘limi: tepada joriy kun kartasi.",
    FeatureId.RECITERS to "Sura ekranida — «Tinglash» tugmasi. Qori: «Sozlamalar» → «Qori».",
    FeatureId.DOWNLOADS to "«Sozlamalar» → «Yuklashlar».",
    FeatureId.REMINDERS to "«Sozlamalar» → «Eslatmalar».",
    FeatureId.BACKUP to "«Sozlamalar» → «Zaxira nusxa».",
    FeatureId.ICLOUD to "«Sozlamalar» → «iCloud sinxronlash».",
    FeatureId.WIDGETS to "Bosh ekran: bo‘sh joyni bosib turing, keyin vidjetlar → Quran Hifz.",
)

private val uzSyn = table(
    FeatureId.LESSON to "mashg'ulot bugun yangi yaqindagi eski vazifa",
    FeatureId.PLAN to "yodlash hifz tezlik kuniga nechta oyat maqsad",
    FeatureId.LISTEN_OLD to "takrorlash tinglash takror",
    FeatureId.QUIZ to "imtihon savol tekshiruv",
    FeatureId.HARD_PLACES to "xato qiyin joy mashq",
    FeatureId.CHECK to "yoddan yashirin matn eslash",
    FeatureId.RECITE_ALOUD to "ovoz mikrofon o'qish",
    FeatureId.SIMILAR to "o'xshash adashtirish mutashobihot",
    FeatureId.REPORT to "ustoz o'qituvchi hisobot",
    FeatureId.READER to "o'qish sura matn",
    FeatureId.MUSHAF to "sahifa mushaf kitob",
    FeatureId.FOLLOW to "ajratish kuzatish ovoz o'qish",
    FeatureId.VOICE_CHECK to "ovoz mikrofon yoddan",
    FeatureId.MEANINGS to "lenta tarjima ma'no",
    FeatureId.TAFSIR to "sharh tafsir izoh",
    FeatureId.TAJWEED to "tajvid qoida rang",
    FeatureId.WORD_MEANINGS to "so'z lug'at",
    FeatureId.NOTES to "eslatma qayd daftar",
    FeatureId.WALLPAPER to "fon rasm surat",
    FeatureId.KHATM to "xatm butun qur'on sana",
    FeatureId.RAMADAN to "ramazon ro'za oy",
    FeatureId.TEN_NIGHTS to "o'n kecha qadr kechasi",
    FeatureId.KHATM_PRAYERS to "namoz xatm sahifa",
    FeatureId.RAMADAN_SUMMARY to "yakun natija oy",
    FeatureId.TARAWIH to "taroveh imom namoz",
    FeatureId.SEASONS to "juma kahf mulk maxsus kunlar hijriy",
    FeatureId.RECITERS to "qori ovoz pleer tezlik takror",
    FeatureId.DOWNLOADS to "yuklash internetsiz xotira",
    FeatureId.REMINDERS to "eslatma bildirishnoma vaqt",
    FeatureId.BACKUP to "nusxa saqlash fayl ko'chirish tiklash",
    FeatureId.ICLOUD to "icloud sinxronlash qurilma bulut",
    FeatureId.WIDGETS to "vidjet bosh ekran",
)

// ---------------------------------------------------------------- Turkish

private val trWhere = table(
    FeatureId.LESSON to "«Ders» sekmesi.",
    FeatureId.PLAN to "«Ders» sekmesi, «Planım» satırı.",
    FeatureId.LISTEN_OLD to "«Ders» sekmesi, «Eski» bölümü, «Dinle» düğmesi.",
    FeatureId.QUIZ to "«Ders» sekmesi, «Test» düğmesi.",
    FeatureId.HARD_PLACES to "«İlerleme» sekmesi, «Zor yerler» bölümü.",
    FeatureId.CHECK to "Sure ekranında «Kendinizi sınayın» düğmesi.",
    FeatureId.RECITE_ALOUD to "Derste «Hatırla» adımında «Sesli oku» düğmesi.",
    FeatureId.SIMILAR to "Sure ekranında benzer ayetlerin yanındaki işaret.",
    FeatureId.REPORT to "«İlerleme» sekmesi, «Hoca için rapor» düğmesi.",
    FeatureId.READER to "«Kur'an» sekmesi: bir sure seçin.",
    FeatureId.MUSHAF to "Sure ekranında «Sayfalar / Metin» anahtarı.",
    FeatureId.FOLLOW to "Sure ekranında «Okumayı izle» düğmesi.",
    FeatureId.VOICE_CHECK to "Sure ekranında «Kendinizi sınayın», sonra mikrofon simgesi.",
    FeatureId.MEANINGS to "«Kur'an» sekmesi, «Anlamlar: ayet ayet» kartı.",
    FeatureId.TAFSIR to "Sure ekranında bir ayete dokunun, sonra «Tefsir».",
    FeatureId.TAJWEED to "Sure ekranında «Aa» düğmesi, «Tecvid» satırı.",
    FeatureId.WORD_MEANINGS to "Sure ekranında «Aa» düğmesi, «Kelime anlamları» satırı.",
    FeatureId.NOTES to "Sure ekranında bir ayete dokunun, sonra «Not». Tüm notlar: «Ayarlar» → «Notlarım».",
    FeatureId.WALLPAPER to "Sure ekranında bir ayete dokunun, sonra «Duvar kâğıdı».",
    FeatureId.KHATM to "«Ders» sekmesi, «Hatim» düğmesi.",
    FeatureId.RAMADAN to "«Ders» sekmesi, «Ramazan» kartı.",
    FeatureId.TEN_NIGHTS to "«Ramazan» bölümü → «Son on gece».",
    FeatureId.KHATM_PRAYERS to "«Ramazan» bölümü → «Namazlara göre hatim».",
    FeatureId.RAMADAN_SUMMARY to "«Ramazan» bölümü → «Ramazan özeti».",
    FeatureId.TARAWIH to "«Ramazan» bölümü → «Teravih benimle».",
    FeatureId.SEASONS to "«Ders» sekmesi: üstte günün kartı.",
    FeatureId.RECITERS to "Sure ekranında «Dinle» düğmesi. Kâri: «Ayarlar» → «Kâri».",
    FeatureId.DOWNLOADS to "«Ayarlar» → «İndirilenler».",
    FeatureId.REMINDERS to "«Ayarlar» → «Hatırlatıcılar».",
    FeatureId.BACKUP to "«Ayarlar» → «Yedek».",
    FeatureId.ICLOUD to "«Ayarlar» → «iCloud eşitleme».",
    FeatureId.WIDGETS to "Ana ekran: boş bir yere basılı tutun, sonra widget'lar → Quran Hifz.",
)

private val trSyn = table(
    FeatureId.LESSON to "günlük ders bugün yeni yakın eski görev",
    FeatureId.PLAN to "ezber hıfz hız günde kaç ayet hedef",
    FeatureId.LISTEN_OLD to "tekrar dinle gözden geçir",
    FeatureId.QUIZ to "sınav soru kontrol",
    FeatureId.HARD_PLACES to "hata zayıf yer alıştırma",
    FeatureId.CHECK to "ezberden gizle metin hatırla",
    FeatureId.RECITE_ALOUD to "sesli mikrofon oku",
    FeatureId.SIMILAR to "benzer karıştır müteşabih",
    FeatureId.REPORT to "hoca öğretmen rapor",
    FeatureId.READER to "oku sure metin okuma",
    FeatureId.MUSHAF to "sayfa mushaf kitap basılı",
    FeatureId.FOLLOW to "vurgu izle sesli okuma",
    FeatureId.VOICE_CHECK to "ses mikrofon ezberden",
    FeatureId.MEANINGS to "akış meal anlam kaydır",
    FeatureId.TAFSIR to "açıklama tefsir yorum",
    FeatureId.TAJWEED to "tecvid kural renk",
    FeatureId.WORD_MEANINGS to "kelime sözlük",
    FeatureId.NOTES to "not defter yaz",
    FeatureId.WALLPAPER to "duvar kağıdı resim arka plan",
    FeatureId.KHATM to "hatim kuran tamamı tarih",
    FeatureId.RAMADAN to "ramazan oruç ay",
    FeatureId.TEN_NIGHTS to "on gece kadir gecesi",
    FeatureId.KHATM_PRAYERS to "namaz hatim sayfa",
    FeatureId.RAMADAN_SUMMARY to "özet sonuç ay",
    FeatureId.TARAWIH to "teravih imam namaz",
    FeatureId.SEASONS to "cuma kehf mülk özel günler hicri",
    FeatureId.RECITERS to "kâri ses oynatıcı hız tekrar",
    FeatureId.DOWNLOADS to "indir internetsiz çevrimdışı depolama",
    FeatureId.REMINDERS to "bildirim hatırlat saat alarm",
    FeatureId.BACKUP to "kopya kaydet dosya taşı geri yükle yedekle",
    FeatureId.ICLOUD to "icloud eşitleme cihaz bulut",
    FeatureId.WIDGETS to "widget ana ekran",
)
