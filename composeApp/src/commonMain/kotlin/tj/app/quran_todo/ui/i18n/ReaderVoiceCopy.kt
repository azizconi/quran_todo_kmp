package tj.app.quran_todo.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage

/**
 * UX26-F: the labelled actions of the reader, the mushaf zoom, the repeat state of the player, and the two voice features of the
 * reader ("Follow my reading" and "Check yourself by voice"). Shared with Android (package J). The texts with a value use `{n}` and
 * `{total}`.
 *
 * Voice is processed on the phone and never recorded or sent; the info line is the honest one of IOS_PRO_PLAN 6.6. The Tajik, Uzbek and
 * Turkish wording should be checked by a native speaker; Turkish says "döngü" for the audio loop ("tekrar" is the hifz review).
 */
@Immutable
data class ReaderVoiceCopy(
    // The labelled strip under the surah header and the same entries in the "..." menu
    val listenAction: String,
    val follow: String,
    /** The short label of the mushaf toolbar. */
    val followShort: String,
    val checkYourself: String,
    val textAction: String,
    /** With the ellipsis: it opens a sheet. */
    val goToAyahMenu: String,
    // "Aa"
    val textAndFont: String,
    val smaller: String,
    val larger: String,
    // Player
    val repeatPattern: String,
    // Follow my reading
    val followIntro: String,
    val listeningPattern: String,
    val stop: String,
    val louder: String,
    /** One voice mode: the text stays visible (reading along), the level that comes before the veil levels of «По памяти». */
    val textVisible: String,
    /** The end of a voice session: it goes on over the pages and surahs until the person stops it. */
    val untilStop: String,
    /** The place could not be heard, so reading along started from the chosen ayah. */
    val locateFallback: String,
    /** The menu entry that listens first and works out where in the Quran the person reads. */
    val locateStart: String,
    /** While the app listens for where the person reads. */
    val findingPlace: String,
    /** The floating listening control over the mushaf: fold the open panel back into the round button. */
    val collapse: String,
    val surahDone: String,
    val nextSurahAction: String,
    val followInfo: String,
    val followInfoLabel: String,
    /** The button of the panel after a call or a change of headphones took the microphone. */
    val resumeAction: String,
    // Check yourself by voice
    val markCorrect: String,
    /** Under the summary of a check with red words. */
    val redWordHint: String,
    /** "One check today, no subscription": said while the free check of the day is still there. */
    val freePerDay: String,
    // The Hifz+ block next to the voice check (iOS only; the Android app has no Hifz+): a title, three benefit lines, two buttons
    val plusTitle: String,
    val plusBenefit1Title: String,
    val plusBenefit1Body: String,
    val plusBenefit2Title: String,
    val plusBenefit2Body: String,
    val plusBenefit3Title: String,
    val plusBenefit3Body: String,
    val plusCheckNow: String,
    val plusLearnMore: String,
    // The sheet in the app that explains the limit before the paywall
    val limitTitle: String,
    val limitBody: String,
    val limitNotNow: String,
    // Mushaf zoom
    val zoomIn: String,
    val zoomOut: String,
    val zoomReset: String,
    val mushafZoomSwitch: String,
    /** The «×» of the zoom control: turns the zoom option off (VoiceOver/TalkBack label). */
    val zoomOff: String,
    // The printed font of the mushaf pages (MushafEdition): the title of the choice, the three fonts, the note under them
    val mushafFontTitle: String,
    val mushafFontV1: String,
    val mushafFontV2: String,
    val mushafFontTajweed: String,
    val mushafFontNote: String,
    // The picker with samples (first open and «Aa»): the compact 1421 print, the title, the button, the full width switch, a caption per font
    val mushafFontV2Compact: String,
    val mushafPickerTitle: String,
    val mushafPickerDone: String,
    val mushafFullWidth: String,
    val mushafCaptionV1: String,
    val mushafCaptionV2: String,
    val mushafCaptionV2Compact: String,
    val mushafCaptionTajweed: String,
    // «По памяти» on the pages: the ayahs are hidden, the person reads aloud, an ayah opens when it is read, mistakes are named
    val memoryMode: String,
    val memoryIntro: String,
    val memoryListeningPattern: String,
    val memoryCleanPattern: String,
    val memoryMistakesPattern: String,
    val memoryMissed: String,
    val memoryNotExact: String,
    val memoryChecking: String,
    val pageDone: String,
    val pageClean: String,
    val pageMistakesPattern: String,
    val nextPageAction: String,
    val againAction: String,
    // «По памяти» across pages (MEMORY_MODE_PLAN stage 1): where the session ends, the end of the passage, go on after it.
    val memoryEndPage: String,
    val memoryEndSurah: String,
    val memoryEndJuz: String,
    val memoryDone: String,
    val memoryContinue: String,
    // Stage 2: the hint, the looks of the hidden words, going over the hard ayahs, listening to an ayah with a mistake.
    // `{n}` is a number.
    val memoryHint: String,
    val memoryHinted: String,
    val memoryHintsPattern: String,
    val memoryVeilTitle: String,
    val memoryVeilOutline: String,
    val memoryVeilLetters: String,
    val memoryVeilBlank: String,
    val memoryRepeatPattern: String,
    val memoryListen: String,
    /** Under the result of a session: it was written as a check / counted as the lesson's repetition (stage 3). */
    val memorySaved: String,
    val memorySavedLesson: String,
    /** «По памяти» without the voice (the former «Проверить себя», by tap). */
    val memoryNoVoice: String,
    /** The ayah sheet of the pages: «По памяти» from this ayah. */
    val memoryFromHere: String,
    /** The legend of the surah map: the mark of a surah with difficult ayahs. */
    val memoryHardOnMap: String,
    // The voice states of «По памяти» on Android (iOS has them in VoiceCopy.swift); `{pct}` is the share of the model download.
    val voicePreparing: String,
    val voiceDownloadingPattern: String,
    val voiceInterrupted: String,
    val voiceFailed: String,
    val micDeniedTitle: String,
    val micDeniedBody: String,
    val openSettings: String,
    val doneAction: String,
) {
    /** "Downloading the recognition model, 40%". */
    fun voiceDownloading(percent: Int): String = voiceDownloadingPattern.replace("{pct}", percent.toString())

    /** "From memory · ayah 5". */
    fun memoryListening(ayah: Int): String = memoryListeningPattern.replace("{n}", ayah.toString())

    /** "Ayah 5 — no mistakes". */
    fun memoryClean(ayah: Int): String = memoryCleanPattern.replace("{n}", ayah.toString())

    /** "Ayah 5: mistakes" (when the words cannot be named). */
    fun memoryMistakes(ayah: Int): String = memoryMistakesPattern.replace("{n}", ayah.toString())

    /** "Mistakes: 3". */
    fun pageMistakes(count: Int): String = pageMistakesPattern.replace("{n}", count.toString())

    /** "Repeat 3 of 10". */
    fun repeatState(n: Int, total: Int): String = repeatPattern.replace("{n}", n.toString()).replace("{total}", total.toString())

    /** "Listening · ayah 255". */
    fun listening(ayah: Int): String = listeningPattern.replace("{n}", ayah.toString())
}

@Composable
fun rememberReaderVoiceCopy(language: AppLanguage = LocalAppLanguage.current): ReaderVoiceCopy =
    remember(language) { readerVoiceCopy(language) }

fun readerVoiceCopy(language: AppLanguage): ReaderVoiceCopy = when (language) {
    AppLanguage.RU -> ReaderVoiceCopy(
        listenAction = "Слушать", follow = "Следить за чтением", followShort = "Следить", checkYourself = "Проверьте себя",
        textAction = "Текст",
        goToAyahMenu = "Перейти к аяту…",
        textAndFont = "Текст и шрифт…", smaller = "Меньше", larger = "Больше",
        repeatPattern = "Повтор {n} из {total}",
        followIntro = "Вы читаете вслух, а подсветка идёт за вашим голосом.",
        listeningPattern = "Слушаю · аят {n}", stop = "Стоп", collapse = "Свернуть", louder = "Не слышно? Читайте громче и ближе к телефону",
        textVisible = "Текст виден", untilStop = "Пока не остановлю", locateFallback = "Не расслышал, где вы. Иду с выбранного аята", locateStart = "Определить, откуда я читаю", findingPlace = "Ищу, где вы читаете…",
        surahDone = "Сура прочитана", nextSurahAction = "Следующая сура",
        followInfo = "Сверяет слова, а не таджвид. Лучше в тихой комнате. Не заменяет учителя.", followInfoLabel = "Как это работает",
        resumeAction = "Продолжить",
        redWordHint = "Слово красное, но вы прочитали его верно? Нажмите на него.",
        markCorrect = "Прочитано верно", freePerDay = "Сегодня одна проверка — без подписки",
        plusTitle = "Проверка чтения голосом",
        plusBenefit1Title = "Читайте вслух", plusBenefit1Body = "Приложение слушает и сверяет с текстом",
        plusBenefit2Title = "Видно, где сбились", plusBenefit2Body = "Ошибки отмечаются спокойно, без оценок",
        plusBenefit3Title = "Повторите сразу", plusBenefit3Body = "Трудное место можно прочитать ещё раз",
        plusCheckNow = "Проверить сейчас", plusLearnMore = "Подробнее о Hifz+",
        limitTitle = "Проверка на сегодня использована", limitBody = "Завтра будет ещё одна проверка без подписки. С Hifz+ можно проверять голосом сколько угодно.", limitNotNow = "Не сейчас",
        mushafFontTitle = "Шрифт мусхафа", mushafFontV1 = "Мадина 1405", mushafFontV2 = "Мадина 1421", mushafFontTajweed = "Мадина 1421 с таджвидом",
        mushafFontNote = "Страницы в новом шрифте скачиваются при чтении",
        mushafFontV2Compact = "Мадина 1421, компактный", mushafPickerTitle = "Выберите шрифт мусхафа", mushafPickerDone = "Готово", mushafFullWidth = "На всю ширину экрана", mushafCaptionV1 = "как в привычной книге", mushafCaptionV2 = "чётче буквы", mushafCaptionV2Compact = "крупнее, плотнее", mushafCaptionTajweed = "с цветами таджвида",
        zoomIn = "Увеличить", zoomOut = "Уменьшить", zoomReset = "Вернуть масштаб", mushafZoomSwitch = "Масштаб", zoomOff = "Убрать масштаб",
        memoryMode = "По памяти", memoryIntro = "Аяты скрыты. Читайте вслух по памяти: аят откроется, когда вы его прочитаете, а ошибки будут отмечены.",
        memoryListeningPattern = "По памяти · аят {n}", memoryCleanPattern = "Аят {n} — без ошибок", memoryMistakesPattern = "Аят {n}: есть ошибки",
        memoryMissed = "пропущено", memoryNotExact = "неточно", memoryChecking = "Проверяю…",
        pageDone = "Страница прочитана", pageClean = "Без ошибок", pageMistakesPattern = "Ошибок: {n}",
        nextPageAction = "Следующая страница", againAction = "Ещё раз",
        memoryEndPage = "Эта страница", memoryEndSurah = "До конца суры", memoryEndJuz = "До конца джуза", memoryDone = "Отрывок прочитан", memoryContinue = "Дальше",
        memoryHint = "Подсказка", memoryHinted = "подсказано", memoryHintsPattern = "Подсказок: {n}", memoryVeilTitle = "Как скрыть", memoryVeilOutline = "Контур", memoryVeilLetters = "Первые буквы", memoryVeilBlank = "Пусто", memoryRepeatPattern = "Повторить трудные: {n}", memoryListen = "Послушать", memorySaved = "Записано в прогресс", memorySavedLesson = "Засчитано в урок", memoryNoVoice = "Без голоса", memoryFromHere = "По памяти отсюда", memoryHardOnMap = "Есть трудные места",
        voicePreparing = "Готовлю распознавание…", voiceDownloadingPattern = "Загружаю модель распознавания, {pct} %",
        voiceInterrupted = "Слушание прервано (звонок или другое приложение взяло микрофон).",
        voiceFailed = "Не удалось запустить распознавание. Для первой загрузки модели нужен интернет.",
        micDeniedTitle = "Нет доступа к микрофону",
        micDeniedBody = "Разрешите микрофон для Quran Hifz в настройках телефона, чтобы приложение слушало ваше чтение.",
        openSettings = "Открыть настройки", doneAction = "Готово",
    )
    AppLanguage.EN -> ReaderVoiceCopy(
        listenAction = "Listen", follow = "Follow my reading", followShort = "Follow", checkYourself = "Check yourself",
        textAction = "Text",
        goToAyahMenu = "Go to ayah…",
        textAndFont = "Text and font…", smaller = "Smaller", larger = "Larger",
        repeatPattern = "Repeat {n} of {total}",
        followIntro = "You read aloud and the highlight follows your voice.",
        listeningPattern = "Listening · ayah {n}", stop = "Stop", collapse = "Collapse", louder = "Can't hear you? Read louder and closer to the phone",
        textVisible = "Text visible", untilStop = "Until I stop", locateFallback = "Could not tell where you are. Following from the chosen ayah", locateStart = "Find where I am reading", findingPlace = "Finding where you are reading…",
        surahDone = "Surah finished", nextSurahAction = "Next surah",
        followInfo = "It matches words, not tajweed. Best in a quiet room. It does not replace a teacher.", followInfoLabel = "How it works",
        resumeAction = "Continue",
        redWordHint = "A word is red but you read it right? Tap it.",
        markCorrect = "I read it right", freePerDay = "One check today — no subscription",
        plusTitle = "Check your recitation by voice",
        plusBenefit1Title = "Read aloud", plusBenefit1Body = "The app listens and matches the text",
        plusBenefit2Title = "See where you slipped", plusBenefit2Body = "Mistakes are marked calmly, with no scores",
        plusBenefit3Title = "Repeat at once", plusBenefit3Body = "Read a hard place again right away",
        plusCheckNow = "Check now", plusLearnMore = "Learn more about Hifz+",
        limitTitle = "Today’s check is used", limitBody = "There will be another check without a subscription tomorrow. With Hifz+ you can check by voice as often as you like.", limitNotNow = "Not now",
        mushafFontTitle = "Mushaf font", mushafFontV1 = "Madani 1405", mushafFontV2 = "Madani 1421", mushafFontTajweed = "Madani 1421 with tajweed",
        mushafFontNote = "Pages in a new font download as you read",
        mushafFontV2Compact = "Madani 1421, compact", mushafPickerTitle = "Choose a mushaf font", mushafPickerDone = "Done", mushafFullWidth = "Full screen width", mushafCaptionV1 = "the classic print", mushafCaptionV2 = "sharper letters", mushafCaptionV2Compact = "larger, tighter", mushafCaptionTajweed = "with tajweed colours",
        zoomIn = "Zoom in", zoomOut = "Zoom out", zoomReset = "Reset zoom", mushafZoomSwitch = "Zoom", zoomOff = "Turn off zoom",
        memoryMode = "From memory", memoryIntro = "The ayahs are hidden. Read aloud from memory: an ayah opens once you have read it, and mistakes are marked.",
        memoryListeningPattern = "From memory · ayah {n}", memoryCleanPattern = "Ayah {n} — no mistakes", memoryMistakesPattern = "Ayah {n}: mistakes",
        memoryMissed = "missed", memoryNotExact = "not exact", memoryChecking = "Checking…",
        pageDone = "Page finished", pageClean = "No mistakes", pageMistakesPattern = "Mistakes: {n}",
        nextPageAction = "Next page", againAction = "Again",
        memoryEndPage = "This page", memoryEndSurah = "To the end of the surah", memoryEndJuz = "To the end of the juz", memoryDone = "Passage finished", memoryContinue = "Continue",
        memoryHint = "Hint", memoryHinted = "hinted", memoryHintsPattern = "Hints: {n}", memoryVeilTitle = "How to hide", memoryVeilOutline = "Outline", memoryVeilLetters = "First letters", memoryVeilBlank = "Blank", memoryRepeatPattern = "Repeat the hard ones: {n}", memoryListen = "Listen", memorySaved = "Saved to your progress", memorySavedLesson = "Counted in today's lesson", memoryNoVoice = "Without voice", memoryFromHere = "From memory from here", memoryHardOnMap = "Has hard places",
        voicePreparing = "Getting recognition ready…", voiceDownloadingPattern = "Downloading the recognition model, {pct}%",
        voiceInterrupted = "Listening was interrupted (a call, or another app took the microphone).",
        voiceFailed = "Recognition could not start. The first download of the model needs the internet.",
        micDeniedTitle = "No access to the microphone",
        micDeniedBody = "Allow the microphone for Quran Hifz in the phone settings so that the app can listen to your recitation.",
        openSettings = "Open settings", doneAction = "Done",
    )
    AppLanguage.TG -> ReaderVoiceCopy(
        listenAction = "Шунидан", follow = "Пайравӣ аз хондан", followShort = "Пайравӣ", checkYourself = "Худро санҷед",
        textAction = "Матн",
        goToAyahMenu = "Гузариш ба оят…",
        textAndFont = "Матн ва ҳарфҳо…", smaller = "Хурдтар", larger = "Калонтар",
        repeatPattern = "Такрор {n} аз {total}",
        followIntro = "Шумо бо овози баланд мехонед ва равшангардонӣ аз паси овози шумо меравад.",
        listeningPattern = "Гӯш мекунам · оят {n}", stop = "Қатъ", collapse = "Печондан", louder = "Садо намеояд? Баландтар ва наздиктар ба телефон хонед",
        textVisible = "Матн намоён", untilStop = "То қатъ кардан", locateFallback = "Ҷойро нашунидам. Аз ояти интихобшуда мераванд", locateStart = "Ҷои хондани маро ёфтан", findingPlace = "Ҷои хондани шуморо меҷӯям…",
        surahDone = "Сура хонда шуд", nextSurahAction = "Сураи навбатӣ",
        followInfo = "Калимаҳоро муқоиса мекунад, на таҷвидро. Дар ҳуҷраи ором беҳтар аст. Муаллимро иваз намекунад.",
        followInfoLabel = "Чӣ тавр кор мекунад",
        resumeAction = "Давом додан",
        redWordHint = "Калима сурх аст, аммо шумо онро дуруст хондед? Онро пахш кунед.",
        markCorrect = "Ман дуруст хондам", freePerDay = "Имрӯз як санҷиш — бе обуна",
        plusTitle = "Санҷиши хониш бо овоз",
        plusBenefit1Title = "Бо овози баланд хонед", plusBenefit1Body = "Барнома гӯш мекунад ва бо матн муқоиса мекунад",
        plusBenefit2Title = "Мебинед, ки дар куҷо хато шуд", plusBenefit2Body = "Хатоҳо оромона қайд мешаванд, бе баҳо",
        plusBenefit3Title = "Фавран такрор кунед", plusBenefit3Body = "Ҷойи душворро дубора хондан мумкин аст",
        plusCheckNow = "Ҳозир санҷед", plusLearnMore = "Дар бораи Hifz+ бештар",
        limitTitle = "Санҷиши имрӯза истифода шуд", limitBody = "Фардо боз як санҷиш бе обуна ҳаст. Бо Hifz+ бо овоз ҳар қадар хоҳед санҷида метавонед.", limitNotNow = "Не ҳозир",
        mushafFontTitle = "Ҳуруфи мусҳаф", mushafFontV1 = "Мадина 1405", mushafFontV2 = "Мадина 1421", mushafFontTajweed = "Мадина 1421 бо таҷвид",
        mushafFontNote = "Саҳифаҳо бо ҳуруфи нав ҳангоми хондан боргирӣ мешаванд",
        mushafFontV2Compact = "Мадина 1421, фишурда", mushafPickerTitle = "Ҳуруфи мусҳафро интихоб кунед", mushafPickerDone = "Тайёр", mushafFullWidth = "Дар тамоми паҳнои экран", mushafCaptionV1 = "чопи маъмулӣ", mushafCaptionV2 = "ҳарфҳои равшантар", mushafCaptionV2Compact = "калонтар, зичтар", mushafCaptionTajweed = "бо рангҳои таҷвид",
        zoomIn = "Калон кардан", zoomOut = "Хурд кардан", zoomReset = "Баргардонидани андоза", mushafZoomSwitch = "Калон кардан", zoomOff = "Хомӯш кардани калонкунӣ",
        memoryMode = "Аз ёд", memoryIntro = "Оятҳо пинҳонанд. Аз ёд бо овоз хонед: оят баъди хондан кушода мешавад ва хатоҳо нишон дода мешаванд.",
        memoryListeningPattern = "Аз ёд · ояти {n}", memoryCleanPattern = "Ояти {n} — бе хато", memoryMistakesPattern = "Ояти {n}: хато ҳаст",
        memoryMissed = "партофта шуд", memoryNotExact = "ноаниқ", memoryChecking = "Санҷида истодаам…",
        pageDone = "Саҳифа хонда шуд", pageClean = "Бе хато", pageMistakesPattern = "Хатоҳо: {n}",
        nextPageAction = "Саҳифаи навбатӣ", againAction = "Боз як бор",
        memoryEndPage = "Ҳамин саҳифа", memoryEndSurah = "То охири сура", memoryEndJuz = "То охири ҷузъ", memoryDone = "Порча хонда шуд", memoryContinue = "Давом",
        memoryHint = "Ишора", memoryHinted = "бо ишора", memoryHintsPattern = "Ишораҳо: {n}", memoryVeilTitle = "Чӣ тавр пинҳон кардан", memoryVeilOutline = "Шакл", memoryVeilLetters = "Ҳарфҳои аввал", memoryVeilBlank = "Холӣ", memoryRepeatPattern = "Такрори душворҳо: {n}", memoryListen = "Гӯш кардан", memorySaved = "Дар пешрафт сабт шуд", memorySavedLesson = "Ба дарс ҳисоб шуд", memoryNoVoice = "Бе овоз", memoryFromHere = "Аз ёд аз ин ҷо", memoryHardOnMap = "Ҷойҳои душвор ҳаст",
        voicePreparing = "Шинохтан омода мешавад…", voiceDownloadingPattern = "Модели шинохтан боргирӣ мешавад, {pct} %",
        voiceInterrupted = "Гӯш кардан қатъ шуд (занг ё барномаи дигар микрофонро гирифт).",
        voiceFailed = "Шинохтан оғоз нашуд. Барои боргирии аввали модел интернет лозим аст.",
        micDeniedTitle = "Дастрасӣ ба микрофон нест",
        micDeniedBody = "Дар танзимоти телефон микрофонро барои Quran Hifz иҷозат диҳед, то барнома хондани шуморо гӯш кунад.",
        openSettings = "Кушодани танзимот", doneAction = "Анҷом",
    )
    AppLanguage.UZ -> ReaderVoiceCopy(
        listenAction = "Tinglash", follow = "O‘qishni kuzatish", followShort = "Kuzatish", checkYourself = "O‘zingizni tekshiring",
        textAction = "Matn",
        goToAyahMenu = "Oyatga o‘tish…",
        textAndFont = "Matn va shrift…", smaller = "Kichikroq", larger = "Kattaroq",
        repeatPattern = "Takror {n} / {total}",
        followIntro = "Siz ovoz chiqarib o‘qiysiz, ajratib ko‘rsatish ovozingiz ortidan boradi.",
        listeningPattern = "Tinglayapman · {n}-oyat", stop = "To‘xtatish", collapse = "Yig‘ish", louder = "Eshitilmayaptimi? Balandroq va telefonga yaqinroq o‘qing",
        textVisible = "Matn ko‘rinadi", untilStop = "To‘xtatgunimcha", locateFallback = "Qayerdaligingiz eshitilmadi. Tanlangan oyatdan boryapman", locateStart = "Qayerdan o‘qiyotganimni topish", findingPlace = "Qayerdan o‘qiyotganingizni qidiryapman…",
        surahDone = "Sura o‘qib bo‘lindi", nextSurahAction = "Keyingi sura",
        followInfo = "So‘zlarni solishtiradi, tajvidni emas. Sokin xonada yaxshiroq. Ustozning o‘rnini bosmaydi.",
        followInfoLabel = "Qanday ishlaydi",
        resumeAction = "Davom etish",
        redWordHint = "So‘z qizil, lekin to‘g‘ri o‘qidingizmi? Uni bosing.",
        markCorrect = "To‘g‘ri o‘qidim", freePerDay = "Bugun bitta tekshiruv — obunasiz",
        plusTitle = "Ovoz bilan o‘qishni tekshirish",
        plusBenefit1Title = "Ovoz chiqarib o‘qing", plusBenefit1Body = "Ilova tinglaydi va matn bilan solishtiradi",
        plusBenefit2Title = "Qayerda adashganingiz ko‘rinadi", plusBenefit2Body = "Xatolar xotirjam belgilanadi, baholarsiz",
        plusBenefit3Title = "Darrov takrorlang", plusBenefit3Body = "Qiyin joyni yana o‘qish mumkin",
        plusCheckNow = "Hozir tekshirish", plusLearnMore = "Hifz+ haqida batafsil",
        limitTitle = "Bugungi tekshiruv ishlatildi", limitBody = "Ertaga obunasiz yana bitta tekshiruv bo‘ladi. Hifz+ bilan ovoz orqali istalgancha tekshirish mumkin.", limitNotNow = "Hozir emas",
        mushafFontTitle = "Mushaf shrifti", mushafFontV1 = "Madina 1405", mushafFontV2 = "Madina 1421", mushafFontTajweed = "Madina 1421 tajvid bilan",
        mushafFontNote = "Yangi shriftdagi sahifalar o‘qish paytida yuklanadi",
        mushafFontV2Compact = "Madina 1421, ixcham", mushafPickerTitle = "Mushaf shriftini tanlang", mushafPickerDone = "Tayyor", mushafFullWidth = "Ekranning butun kengligida", mushafCaptionV1 = "odatdagi nashr", mushafCaptionV2 = "harflar aniqroq", mushafCaptionV2Compact = "kattaroq, zichroq", mushafCaptionTajweed = "tajvid ranglari bilan",
        zoomIn = "Kattalashtirish", zoomOut = "Kichraytirish", zoomReset = "Masshtabni qaytarish", mushafZoomSwitch = "Kattalashtirish", zoomOff = "Kattalashtirishni o‘chirish",
        memoryMode = "Yoddan", memoryIntro = "Oyatlar yashirilgan. Yoddan ovoz chiqarib o‘qing: oyat o‘qilgach ochiladi, xatolar belgilanadi.",
        memoryListeningPattern = "Yoddan · {n}-oyat", memoryCleanPattern = "{n}-oyat — xatosiz", memoryMistakesPattern = "{n}-oyat: xato bor",
        memoryMissed = "tushib qoldi", memoryNotExact = "noaniq", memoryChecking = "Tekshirilmoqda…",
        pageDone = "Sahifa o‘qib bo‘lindi", pageClean = "Xatosiz", pageMistakesPattern = "Xatolar: {n}",
        nextPageAction = "Keyingi sahifa", againAction = "Yana bir bor",
        memoryEndPage = "Shu sahifa", memoryEndSurah = "Sura oxirigacha", memoryEndJuz = "Juz oxirigacha", memoryDone = "Parcha o‘qib bo‘lindi", memoryContinue = "Davom etish",
        memoryHint = "Ishora", memoryHinted = "ishora bilan", memoryHintsPattern = "Ishoralar: {n}", memoryVeilTitle = "Qanday yashirish", memoryVeilOutline = "Shakl", memoryVeilLetters = "Birinchi harflar", memoryVeilBlank = "Bo‘sh", memoryRepeatPattern = "Qiyinlarini takrorlash: {n}", memoryListen = "Tinglash", memorySaved = "Natijaga yozildi", memorySavedLesson = "Darsga hisoblandi", memoryNoVoice = "Ovozsiz", memoryFromHere = "Shu yerdan yoddan", memoryHardOnMap = "Qiyin joylar bor",
        voicePreparing = "Aniqlash tayyorlanmoqda…", voiceDownloadingPattern = "Aniqlash modeli yuklanmoqda, {pct} %",
        voiceInterrupted = "Tinglash to‘xtadi (qo‘ng‘iroq yoki boshqa ilova mikrofonni oldi).",
        voiceFailed = "Aniqlashni ishga tushirib bo‘lmadi. Modelni birinchi marta yuklash uchun internet kerak.",
        micDeniedTitle = "Mikrofonga ruxsat yo‘q",
        micDeniedBody = "Ilova o‘qishingizni tinglashi uchun telefon sozlamalarida Quran Hifz uchun mikrofonga ruxsat bering.",
        openSettings = "Sozlamalarni ochish", doneAction = "Tayyor",
    )
    AppLanguage.TR -> ReaderVoiceCopy(
        listenAction = "Dinle", follow = "Okumayı izle", followShort = "İzle", checkYourself = "Kendinizi sınayın",
        textAction = "Metin",
        goToAyahMenu = "Ayete git…",
        textAndFont = "Metin ve yazı tipi…", smaller = "Daha küçük", larger = "Daha büyük",
        repeatPattern = "Döngü {n} / {total}",
        followIntro = "Siz sesli okursunuz, vurgu sesinizi izler.",
        listeningPattern = "Dinliyorum · ayet {n}", stop = "Durdur", collapse = "Küçült", louder = "Sesiniz duyulmuyor mu? Daha yüksek sesle ve telefona yakın okuyun",
        textVisible = "Metin görünür", untilStop = "Ben durdurana kadar", locateFallback = "Yeriniz anlaşılmadı. Seçilen ayetten gidiyorum", locateStart = "Nereden okuduğumu bul", findingPlace = "Nerede okuduğunuzu arıyorum…",
        surahDone = "Sure okundu", nextSurahAction = "Sonraki sure",
        followInfo = "Kelimeleri karşılaştırır, tecvidi değil. Sessiz odada daha iyi. Hocanın yerini tutmaz.",
        followInfoLabel = "Nasıl çalışır",
        resumeAction = "Devam et",
        redWordHint = "Kelime kırmızı ama doğru okudunuz mu? Dokunun.",
        markCorrect = "Doğru okudum", freePerDay = "Bugün bir kontrol — abonelik olmadan",
        plusTitle = "Okumayı sesle kontrol",
        plusBenefit1Title = "Sesli okuyun", plusBenefit1Body = "Uygulama dinler ve metinle karşılaştırır",
        plusBenefit2Title = "Nerede takıldığınız görünür", plusBenefit2Body = "Hatalar sakince işaretlenir, not verilmez",
        plusBenefit3Title = "Hemen tekrarlayın", plusBenefit3Body = "Zor yer hemen yeniden okunabilir",
        plusCheckNow = "Şimdi kontrol et", plusLearnMore = "Hifz+ hakkında daha fazla",
        limitTitle = "Bugünkü kontrol kullanıldı", limitBody = "Yarın abonelik olmadan bir kontrol daha var. Hifz+ ile istediğiniz kadar sesle kontrol edebilirsiniz.", limitNotNow = "Şimdi değil",
        mushafFontTitle = "Mushaf yazı tipi", mushafFontV1 = "Medine 1405", mushafFontV2 = "Medine 1421", mushafFontTajweed = "Medine 1421 tecvidli",
        mushafFontNote = "Yeni yazı tipindeki sayfalar okurken indirilir",
        mushafFontV2Compact = "Medine 1421, sıkı", mushafPickerTitle = "Mushaf yazı tipini seçin", mushafPickerDone = "Tamam", mushafFullWidth = "Tam ekran genişliği", mushafCaptionV1 = "bilinen baskı", mushafCaptionV2 = "daha net harfler", mushafCaptionV2Compact = "daha büyük, daha sıkı", mushafCaptionTajweed = "tecvid renkleriyle",
        zoomIn = "Yakınlaştır", zoomOut = "Uzaklaştır", zoomReset = "Yakınlaştırmayı sıfırla", mushafZoomSwitch = "Yakınlaştırma", zoomOff = "Yakınlaştırmayı kapat",
        memoryMode = "Ezberden", memoryIntro = "Ayetler gizli. Ezberden sesli okuyun: ayet okununca açılır, hatalar işaretlenir.",
        memoryListeningPattern = "Ezberden · {n}. ayet", memoryCleanPattern = "{n}. ayet — hatasız", memoryMistakesPattern = "{n}. ayet: hata var",
        memoryMissed = "atlandı", memoryNotExact = "tam değil", memoryChecking = "Kontrol ediliyor…",
        pageDone = "Sayfa okundu", pageClean = "Hatasız", pageMistakesPattern = "Hatalar: {n}",
        nextPageAction = "Sonraki sayfa", againAction = "Tekrar",
        memoryEndPage = "Bu sayfa", memoryEndSurah = "Sure sonuna kadar", memoryEndJuz = "Cüz sonuna kadar", memoryDone = "Bölüm okundu", memoryContinue = "Devam",
        memoryHint = "İpucu", memoryHinted = "ipucuyla", memoryHintsPattern = "İpuçları: {n}", memoryVeilTitle = "Nasıl gizlensin", memoryVeilOutline = "Taslak", memoryVeilLetters = "İlk harfler", memoryVeilBlank = "Boş", memoryRepeatPattern = "Zorları tekrarla: {n}", memoryListen = "Dinle", memorySaved = "İlerlemeye kaydedildi", memorySavedLesson = "Bugünkü derse sayıldı", memoryNoVoice = "Sessiz", memoryFromHere = "Buradan ezberden", memoryHardOnMap = "Zor yerler var",
        voicePreparing = "Tanıma hazırlanıyor…", voiceDownloadingPattern = "Tanıma modeli indiriliyor, %{pct}",
        voiceInterrupted = "Dinleme kesildi (bir arama ya da başka bir uygulama mikrofonu aldı).",
        voiceFailed = "Tanıma başlatılamadı. Modelin ilk indirilmesi için internet gerekir.",
        micDeniedTitle = "Mikrofona erişim yok",
        micDeniedBody = "Uygulamanın okumanızı dinleyebilmesi için telefon ayarlarında Quran Hifz için mikrofona izin verin.",
        openSettings = "Ayarları aç", doneAction = "Bitti",
    )
}

/** The name of a card of the picker. */
fun ReaderVoiceCopy.mushafFont(choice: tj.app.quran_todo.common.mushaf.MushafFontChoice): String = when (choice) {
    tj.app.quran_todo.common.mushaf.MushafFontChoice.V1 -> mushafFontV1
    tj.app.quran_todo.common.mushaf.MushafFontChoice.V2 -> mushafFontV2
    tj.app.quran_todo.common.mushaf.MushafFontChoice.V2_COMPACT -> mushafFontV2Compact
    tj.app.quran_todo.common.mushaf.MushafFontChoice.TAJWEED -> mushafFontTajweed
}

/** The short caption under the name of a card of the picker. */
fun ReaderVoiceCopy.mushafCaption(choice: tj.app.quran_todo.common.mushaf.MushafFontChoice): String = when (choice) {
    tj.app.quran_todo.common.mushaf.MushafFontChoice.V1 -> mushafCaptionV1
    tj.app.quran_todo.common.mushaf.MushafFontChoice.V2 -> mushafCaptionV2
    tj.app.quran_todo.common.mushaf.MushafFontChoice.V2_COMPACT -> mushafCaptionV2Compact
    tj.app.quran_todo.common.mushaf.MushafFontChoice.TAJWEED -> mushafCaptionTajweed
}

/** The name of [edition] in the choice of the mushaf font. */
fun ReaderVoiceCopy.mushafFont(edition: tj.app.quran_todo.common.mushaf.MushafEdition): String = when (edition) {
    tj.app.quran_todo.common.mushaf.MushafEdition.V1 -> mushafFontV1
    tj.app.quran_todo.common.mushaf.MushafEdition.V2 -> mushafFontV2
    tj.app.quran_todo.common.mushaf.MushafEdition.TAJWEED -> mushafFontTajweed
}
