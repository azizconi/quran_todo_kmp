package tj.app.quran_todo.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.common.similar.SimilarMarksMode
import tj.app.quran_todo.common.similar.StudyKind
import tj.app.quran_todo.common.similar.StudyScopeKind

/**
 * Strings of the similar ayahs (mutashabihat, task F6) in the five app languages: the mark by an ayah, the row of the ayah sheet, the
 * sheet "Similar verses", the line of the lesson, the switch of the "Aa" sheet and the question "Tell apart" of the quiz. Texts with
 * numbers and names are patterns with `{n}`, `{times}`, `{surah}`, `{place}`, `{a}` and `{pairs}` placeholders filled by the functions
 * below, so each language keeps its own word order. No star and no rub el hizb sign anywhere: the mark is two rings (`SimilarIcon`).
 */
@Immutable
data class SimilarCopy(
    val language: AppLanguage,

    // The mark, the row of the ayah sheet and the switch of the "Aa" sheet
    val markDescription: String,
    /** The word of the chip under an ayah: «Похожие · 2». */
    val chipWord: String,
    val sheetRowPattern: String,
    val switchTitle: String,
    val switchHint: String,

    // The sheet
    val title: String,
    val legend: String,
    val thisAyah: String,
    val learned: String,
    val repeatsPattern: String,
    val repeatsInSurahPattern: String,
    val places: String,
    val tellApart: String,
    val tellApartNeedsTwo: String,
    val openInReader: String,

    // The lesson
    val lessonHintPattern: String,

    // The question "Tell apart"
    val drillTitle: String,
    val drillHint: String,
    val placePattern: String,
    val knewApart: String,
    val mixedUp: String,
    val differencesNote: String,
    val entryPattern: String,
    val emptyTitle: String,
    val emptyBody: String,

    // "Similar places in a juz / surah" (M4): the entry row, the reader menu, the screen. Counts that inflect are functions below.
    val studyEntryTitle: String,
    val studyReaderMenu: String,
    val studyTabJuzPattern: String,
    val studyTabSurahPattern: String,
    val studyTabQuranPattern: String,
    val studyKindWords: String,
    val studyKindContinuation: String,
    val studyKindBeginning: String,
    val studyKindRepeat: String,
    val studyKindWholeAyah: String,
    val studyEasy: String,
    val studyNotLearned: String,
    val studyOutsideJuz: String,
    val studyOutsideSurah: String,
    val studyListen: String,
    val studyStop: String,
    val studyCompare: String,
    val studyCompareHint: String,
    val studyLess: String,
    val studyRulesTitle: String,
    val studyRulesSubtitleJuz: String,
    val studyRulesSubtitleSurah: String,
    val studyUsual: String,
    val studyExcept: String,
    val studyTimesInQuranPattern: String,
    val studyInJuzPattern: String,
    val studyInSurahPattern: String,
    val studyA11yLearned: String,
    val studyA11yNotLearned: String,
    val studyOpenInQuran: String,

    // M5: the mode "Color" of the "Aa" sheet and the coloured reader
    /** The segments "Off | Marks | Colour". */
    val modeOff: String,
    val modeMarks: String,
    val modeColor: String,
    /** The hint under the segments, one per mode. */
    val modeHintOff: String,
    val modeHintMarks: String,
    val modeHintColor: String,
    /** The switch of the mode Color and its hint. */
    val easyOnlyTitle: String,
    val easyOnlyHint: String,
    /** The title of the legend of the page: easy-only or all. */
    val legendEasy: String,
    val legendAll: String,
    /** "Similar to {list}": the row under a coloured ayah; `{list}` is the places, e.g. "2:144, 2:150". */
    val colorChipPattern: String,
    /** Accessibility: "Similar group {n}" (the badge) and "Ayah {n}, similar group {g}" (the ayah number). */
    val a11yGroupPattern: String,
    val a11yAyahPattern: String,
) {
    private fun String.fill(vararg values: Pair<String, Any>): String =
        values.fold(this) { text, (key, value) -> text.replace("{$key}", value.toString()) }

    /** The label of a segment of the mode picker. */
    fun modeLabel(mode: SimilarMarksMode): String = when (mode) {
        SimilarMarksMode.Off -> modeOff
        SimilarMarksMode.Marks -> modeMarks
        SimilarMarksMode.Color -> modeColor
    }

    /** The hint under the segments for the chosen [mode]. */
    fun modeHint(mode: SimilarMarksMode): String = when (mode) {
        SimilarMarksMode.Off -> modeHintOff
        SimilarMarksMode.Marks -> modeHintMarks
        SimilarMarksMode.Color -> modeHintColor
    }

    /** The title of the legend of a page. */
    fun colorLegend(easyOnly: Boolean): String = if (easyOnly) legendEasy else legendAll

    /** "Similar to 2:144, 2:150" ([places] already written as the screen writes them). */
    fun colorChip(places: String): String = colorChipPattern.fill("list" to places)

    /** Accessibility text of the badge of group [group]. */
    fun a11yGroup(group: Int): String = a11yGroupPattern.fill("n" to group)

    /** Accessibility text of the number of ayah [ayah] in group [group]. */
    fun a11yAyah(ayah: Int, group: Int): String = a11yAyahPattern.fill("n" to ayah, "g" to group)

    /** "Similar (3)": the row of the ayah sheet. */
    fun sheetRow(count: Int): String = sheetRowPattern.fill("n" to count)

    /** "Repeated 31 times in Ar-Rahman". */
    fun repeatsInSurah(count: Int, surahName: String): String =
        repeatsInSurahPattern.fill("times" to timesLabel(count, language), "surah" to surahName)

    /** "Repeated 3 times": a refrain that is in several surahs. */
    fun repeats(count: Int): String = repeatsPattern.fill("times" to timesLabel(count, language))

    /** "Similar to Al-A'raf 19 - compare": the line under the new ayah of the lesson. */
    fun lessonHint(place: String): String = lessonHintPattern.fill("place" to place)

    /** "Place 2": the label of a place of the question "Tell apart". */
    fun place(number: Int): String = placePattern.fill("a" to number)

    /** "Tell apart similar verses - 3 pairs". */
    fun entry(pairs: Int): String = entryPattern.fill("pairs" to pairCountLabel(pairs, language))

    // -- "Similar places in a juz / surah" (M4) -----------------------------------------------------------------

    /** The subtitle of the entry row: "3 groups that are easy to mix up". */
    fun studyEntrySubtitle(groups: Int): String = when (language) {
        AppLanguage.RU -> "$groups ${russianPlural(groups, "группа, которую", "группы, которые", "групп, которые")} легко спутать"
        AppLanguage.EN -> if (groups == 1) "1 group that is easy to mix up" else "$groups groups that are easy to mix up"
        AppLanguage.TG -> "$groups гурӯҳ, ки ба осонӣ омехта мешаванд"
        AppLanguage.UZ -> "Adashtirish oson $groups ta guruh"
        AppLanguage.TR -> "Karıştırılması kolay $groups grup"
    }

    /** "In the juz · 17" / "In the surah · 17": the first segment, [groups] counts the groups inside the scope. */
    fun studyTabInside(scope: StudyScopeKind, groups: Int): String =
        (if (scope == StudyScopeKind.Juz) studyTabJuzPattern else studyTabSurahPattern).fill("n" to groups)

    /** "Whole Quran · 66" (short: it shares a segmented control with the inside tab). */
    fun studyTabWithQuran(groups: Int): String = studyTabQuranPattern.fill("n" to groups)

    /** The label of the kind of a group ("Words differ"). */
    fun studyKind(kind: StudyKind): String = when (kind) {
        StudyKind.Words -> studyKindWords
        StudyKind.Continuation -> studyKindContinuation
        StudyKind.Beginning -> studyKindBeginning
        StudyKind.Repeat -> studyKindRepeat
        StudyKind.WholeAyah -> studyKindWholeAyah
    }

    /** "outside the juz" / "outside the surah": the tag of a place that is not in the scope. */
    fun studyOutside(scope: StudyScopeKind): String = if (scope == StudyScopeKind.Juz) studyOutsideJuz else studyOutsideSurah

    /** "5 places": how many places a group has. */
    fun studyPlaces(n: Int): String = when (language) {
        AppLanguage.RU -> "$n ${russianPlural(n, "место", "места", "мест")}"
        AppLanguage.EN -> "$n ${if (n == 1) "place" else "places"}"
        AppLanguage.TG -> "$n ҷой"
        AppLanguage.UZ -> "$n ta o‘rin"
        AppLanguage.TR -> "$n yer"
    }

    /** "3 more places": the button that shows the rest of a group. */
    fun studyMore(n: Int): String = when (language) {
        AppLanguage.RU -> "Ещё $n ${russianPlural(n, "место", "места", "мест")}"
        AppLanguage.EN -> "$n more ${if (n == 1) "place" else "places"}"
        AppLanguage.TG -> "Боз $n ҷой"
        AppLanguage.UZ -> "Yana $n ta o‘rin"
        AppLanguage.TR -> "$n yer daha"
    }

    /** The subtitle of "Usually so, except...": the exceptions of this juz or surah. */
    fun studyRulesSubtitle(scope: StudyScopeKind): String = if (scope == StudyScopeKind.Juz) studyRulesSubtitleJuz else studyRulesSubtitleSurah

    /** "x12 in the Quran". */
    fun studyTimesInQuran(n: Int): String = studyTimesInQuranPattern.fill("n" to n)

    /** "3 in this juz" / "3 in this surah": how many places of a form the scope has. */
    fun studyInScope(scope: StudyScopeKind, n: Int): String =
        (if (scope == StudyScopeKind.Juz) studyInJuzPattern else studyInSurahPattern).fill("n" to n)

    /** "2 more places outside the juz": the places of an exception that are not in the scope. */
    fun studyMoreOutside(scope: StudyScopeKind, n: Int): String {
        val juz = scope == StudyScopeKind.Juz
        return when (language) {
            AppLanguage.RU -> "ещё $n ${russianPlural(n, "место", "места", "мест")} вне ${if (juz) "джуза" else "суры"}"
            AppLanguage.EN -> "$n more ${if (n == 1) "place" else "places"} outside the ${if (juz) "juz" else "surah"}"
            AppLanguage.TG -> "боз $n ҷой берун аз ${if (juz) "ҷуз" else "сура"}"
            AppLanguage.UZ -> "${if (juz) "juzdan" else "suradan"} tashqarida yana $n ta o‘rin"
            AppLanguage.TR -> "${if (juz) "cüzün" else "surenin"} dışında $n yer daha"
        }
    }

    /** "17 groups · 40 ayahs": the summary line of the screen. */
    fun studySummary(groups: Int, ayahs: Int): String = when (language) {
        AppLanguage.RU -> "$groups ${russianPlural(groups, "группа", "группы", "групп")} · $ayahs ${russianPlural(ayahs, "аят", "аята", "аятов")}"
        AppLanguage.EN -> "$groups ${if (groups == 1) "group" else "groups"} · $ayahs ${if (ayahs == 1) "ayah" else "ayahs"}"
        AppLanguage.TG -> "$groups гурӯҳ · $ayahs оят"
        AppLanguage.UZ -> "$groups ta guruh · $ayahs ta oyat"
        AppLanguage.TR -> "$groups grup · $ayahs ayet"
    }
}

@Composable
fun rememberSimilarCopy(language: AppLanguage = LocalAppLanguage.current): SimilarCopy = remember(language) { similarCopy(language) }

/** "31 times"; Russian 1 раз / 2 раза / 5 раз; Tajik, Uzbek and Turkish do not inflect after a number. */
fun timesLabel(n: Int, language: AppLanguage): String = when (language) {
    AppLanguage.RU -> "$n ${russianPlural(n, "раз", "раза", "раз")}"
    AppLanguage.EN -> if (n == 1) "once" else "$n times"
    AppLanguage.TG -> "$n маротиба"
    AppLanguage.UZ -> "$n marta"
    AppLanguage.TR -> "$n kez"
}

/** "1 pair", "3 pairs"; Russian 1 пара / 2 пары / 5 пар. */
fun pairCountLabel(n: Int, language: AppLanguage): String = when (language) {
    AppLanguage.RU -> "$n ${russianPlural(n, "пара", "пары", "пар")}"
    AppLanguage.EN -> "$n ${if (n == 1) "pair" else "pairs"}"
    AppLanguage.TG -> "$n ҷуфт"
    AppLanguage.UZ -> "$n juft"
    AppLanguage.TR -> "$n çift"
}

fun similarCopy(language: AppLanguage): SimilarCopy = when (language) {
    AppLanguage.RU -> SimilarCopy(
        language = language,
        markDescription = "Есть похожие аяты",
        chipWord = "Похожие",
        sheetRowPattern = "Похожие ({n})",
        switchTitle = "Метки похожих аятов",
        switchHint = "Значок у аята и строка в уроке, если он похож на уже выученный.",
        title = "Похожие аяты",
        legend = "Места, где слова почти совпадают (муташабихат). Отличия выделены цветом.",
        thisAyah = "Этот аят",
        learned = "выучен",
        repeatsPattern = "Повторяется {times}",
        repeatsInSurahPattern = "Повторяется {times} в суре {surah}",
        places = "Все места",
        tellApart = "Сравнить",
        tellApartNeedsTwo = "Чтобы различать, выучите хотя бы два места.",
        openInReader = "Открыть в Коране",
        lessonHintPattern = "Похож на {place} — сравнить",
        drillTitle = "Сравните похожие аяты",
        drillHint = "Вспомните оба аята по общему началу. Потом сравните.",
        placePattern = "Место {a}",
        knewApart = "Различил",
        mixedUp = "Перепутал",
        differencesNote = "Отличия выделены цветом.",
        entryPattern = "Сравнить похожие · {pairs}",
        emptyTitle = "Пока нечего сравнивать",
        emptyBody = "Когда выучены оба места похожих аятов, они появятся здесь. Нажмите «Сравнить», чтобы вспомнить оба.",
        studyEntryTitle = "Похожие места",
        studyReaderMenu = "Похожие в этой суре",
        studyTabJuzPattern = "В джузе · {n}",
        studyTabSurahPattern = "В суре · {n}",
        studyTabQuranPattern = "Весь Коран · {n}",
        studyKindWords = "Отличаются слова",
        studyKindContinuation = "Разное продолжение",
        studyKindBeginning = "Разное начало",
        studyKindRepeat = "Повтор слово в слово",
        studyKindWholeAyah = "Повтор целого аята",
        studyEasy = "Легко спутать",
        studyNotLearned = "ещё нет",
        studyOutsideJuz = "вне джуза",
        studyOutsideSurah = "вне суры",
        studyListen = "Слушать",
        studyStop = "Стоп",
        studyCompare = "Сравнить",
        studyCompareHint = "Чтобы сравнить, выучите ещё одно место",
        studyLess = "Свернуть",
        studyRulesTitle = "Обычно так, кроме…",
        studyRulesSubtitleJuz = "Короткие фразы, которые почти везде пишутся одинаково. Здесь исключения из этого джуза.",
        studyRulesSubtitleSurah = "Короткие фразы, которые почти везде пишутся одинаково. Здесь исключения из этой суры.",
        studyUsual = "Обычно",
        studyExcept = "Кроме",
        studyTimesInQuranPattern = "×{n} в Коране",
        studyInJuzPattern = "{n} в этом джузе",
        studyInSurahPattern = "{n} в этой суре",
        studyA11yLearned = "выучен",
        studyA11yNotLearned = "ещё не выучен",
        studyOpenInQuran = "Открыть в Коране",
        modeOff = "Выкл",
        modeMarks = "Значки",
        modeColor = "Цвет",
        modeHintOff = "Похожие аяты никак не отмечены. Лист похожих по-прежнему открывается из меню аята.",
        modeHintMarks = "Значок под аятом, у которого есть похожие места.",
        modeHintColor = "Похожие аяты страницы окрашены: у каждой группы свой цвет и номер.",
        easyOnlyTitle = "Только легко спутать",
        easyOnlyHint = "Меньше цвета на странице. Выключите, чтобы красить все похожие.",
        legendEasy = "Легко спутать на странице",
        legendAll = "Все похожие на странице",
        colorChipPattern = "Похоже на {list}",
        a11yGroupPattern = "Группа похожих {n}",
        a11yAyahPattern = "Аят {n}, группа похожих {g}",
    )
    AppLanguage.EN -> SimilarCopy(
        language = language,
        markDescription = "Has similar verses",
        chipWord = "Similar",
        sheetRowPattern = "Similar ({n})",
        switchTitle = "Similar verse marks",
        switchHint = "A mark by the verse, and a line in the lesson when it looks like one you know.",
        title = "Similar ayahs",
        legend = "Places where the words almost match (mutashabihat). The differences are highlighted.",
        thisAyah = "This verse",
        learned = "learned",
        repeatsPattern = "Repeated {times}",
        repeatsInSurahPattern = "Repeated {times} in {surah}",
        places = "All places",
        tellApart = "Compare",
        tellApartNeedsTwo = "Memorize at least two of the places to tell them apart.",
        openInReader = "Open in the reader",
        lessonHintPattern = "Similar to {place} — compare",
        drillTitle = "Compare similar ayahs",
        drillHint = "Recall both verses from their common start, then compare.",
        placePattern = "Place {a}",
        knewApart = "Told apart",
        mixedUp = "Mixed up",
        differencesNote = "The differences are highlighted.",
        entryPattern = "Compare similar ayahs · {pairs}",
        emptyTitle = "Nothing to compare yet",
        emptyBody = "Once both places of similar verses are memorized, they appear here.",
        studyEntryTitle = "Similar places",
        studyReaderMenu = "Similar in this surah",
        studyTabJuzPattern = "In the juz · {n}",
        studyTabSurahPattern = "In the surah · {n}",
        studyTabQuranPattern = "Whole Quran · {n}",
        studyKindWords = "Words differ",
        studyKindContinuation = "Different continuation",
        studyKindBeginning = "Different beginning",
        studyKindRepeat = "Word-for-word repeat",
        studyKindWholeAyah = "Whole-ayah repeat",
        studyEasy = "Easy to mix up",
        studyNotLearned = "not yet",
        studyOutsideJuz = "outside the juz",
        studyOutsideSurah = "outside the surah",
        studyListen = "Listen",
        studyStop = "Stop",
        studyCompare = "Compare",
        studyCompareHint = "Memorize one more place to compare",
        studyLess = "Collapse",
        studyRulesTitle = "Usually so, except…",
        studyRulesSubtitleJuz = "Short phrases that are written the same almost everywhere. Here are the exceptions in this juz.",
        studyRulesSubtitleSurah = "Short phrases that are written the same almost everywhere. Here are the exceptions in this surah.",
        studyUsual = "Usually",
        studyExcept = "Except",
        studyTimesInQuranPattern = "×{n} in the Quran",
        studyInJuzPattern = "{n} in this juz",
        studyInSurahPattern = "{n} in this surah",
        studyA11yLearned = "learned",
        studyA11yNotLearned = "not learned yet",
        studyOpenInQuran = "Open in the Quran",
        modeOff = "Off",
        modeMarks = "Marks",
        modeColor = "Colour",
        modeHintOff = "Similar ayahs are not marked. The sheet of similar ayahs still opens from the ayah menu.",
        modeHintMarks = "A mark under an ayah that has similar places.",
        modeHintColor = "The similar ayahs of a page are coloured: each group has its own colour and number.",
        easyOnlyTitle = "Only easy to mix up",
        easyOnlyHint = "Less colour on the page. Turn off to colour all similar ayahs.",
        legendEasy = "Easy to mix up on this page",
        legendAll = "All similar on this page",
        colorChipPattern = "Similar to {list}",
        a11yGroupPattern = "Similar group {n}",
        a11yAyahPattern = "Ayah {n}, similar group {g}",
    )
    AppLanguage.TG -> SimilarCopy(
        language = language,
        markDescription = "Оятҳои монанд дорад",
        chipWord = "Монанд",
        sheetRowPattern = "Монандҳо ({n})",
        switchTitle = "Нишонаи оятҳои монанд",
        switchHint = "Нишона дар оят ва сатр дар дарс, агар он ба оятҳои ёдгирифташуда монанд бошад.",
        title = "Оятҳои монанд",
        legend = "Ҷойҳое, ки калимаҳояшон қариб баробаранд (муташобиҳот). Фарқҳо бо ранг нишон дода шудаанд.",
        thisAyah = "Ин оят",
        learned = "ёд гирифта шудааст",
        repeatsPattern = "{times} такрор мешавад",
        repeatsInSurahPattern = "Дар сураи {surah} {times} такрор мешавад",
        places = "Ҳамаи ҷойҳо",
        tellApart = "Муқоиса кардан",
        tellApartNeedsTwo = "Барои фарқ кардан ақаллан ду ҷойро ёд гиред.",
        openInReader = "Дар хониш кушодан",
        lessonHintPattern = "Ба {place} монанд аст — муқоиса кунед",
        drillTitle = "Оятҳои монандро муқоиса кунед",
        drillHint = "Ҳар ду оятро аз оғози умумӣ ба ёд оред. Сипас муқоиса кунед.",
        placePattern = "Ҷои {a}",
        knewApart = "Фарқ кардам",
        mixedUp = "Омехта кардам",
        differencesNote = "Фарқҳо бо ранг нишон дода шудаанд.",
        entryPattern = "Муқоисаи оятҳои монанд · {pairs}",
        emptyTitle = "Ҳоло чизе барои муқоиса нест",
        emptyBody = "Вақте ҳар ду ҷойи оятҳои монанд ёд гирифта шаванд, дар ин ҷо пайдо мешаванд.",
        studyEntryTitle = "Ҷойҳои монанд",
        studyReaderMenu = "Монандҳо дар ин сура",
        studyTabJuzPattern = "Дар ҷуз · {n}",
        studyTabSurahPattern = "Дар сура · {n}",
        studyTabQuranPattern = "Тамоми Қуръон · {n}",
        studyKindWords = "Калимаҳо фарқ мекунанд",
        studyKindContinuation = "Давомаш фарқ мекунад",
        studyKindBeginning = "Оғозаш фарқ мекунад",
        studyKindRepeat = "Такрори айнан",
        studyKindWholeAyah = "Такрори тамоми оят",
        studyEasy = "Ба осонӣ омехта мешавад",
        studyNotLearned = "ҳанӯз не",
        studyOutsideJuz = "берун аз ҷуз",
        studyOutsideSurah = "берун аз сура",
        studyListen = "Шунидан",
        studyStop = "Қатъ",
        studyCompare = "Муқоиса кардан",
        studyCompareHint = "Барои муқоиса як ҷои дигарро ёд гиред",
        studyLess = "Камтар",
        studyRulesTitle = "Одатан чунин, ғайр аз…",
        studyRulesSubtitleJuz = "Ибораҳои кӯтоҳе, ки қариб ҳама ҷо якхела навишта мешаванд. Дар ин ҷо истисноҳои ҳамин ҷуз оварда шудаанд.",
        studyRulesSubtitleSurah = "Ибораҳои кӯтоҳе, ки қариб ҳама ҷо якхела навишта мешаванд. Дар ин ҷо истисноҳои ҳамин сура оварда шудаанд.",
        studyUsual = "Одатан",
        studyExcept = "Ғайр аз",
        studyTimesInQuranPattern = "×{n} дар Қуръон",
        studyInJuzPattern = "{n} дар ин ҷуз",
        studyInSurahPattern = "{n} дар ин сура",
        studyA11yLearned = "ёд гирифта шудааст",
        studyA11yNotLearned = "ҳоло ёд гирифта нашудааст",
        studyOpenInQuran = "Дар Қуръон кушодан",
        modeOff = "Хомӯш",
        modeMarks = "Нишонаҳо",
        modeColor = "Ранг",
        modeHintOff = "Оятҳои монанд нишон дода намешаванд. Варақаи монандҳо аз менюи оят ҳамчунон кушода мешавад.",
        modeHintMarks = "Дар зери оятҳое, ки ҷойҳои монанд доранд, нишона пайдо мешавад.",
        modeHintColor = "Оятҳои монанди саҳифа ранг карда мешаванд: ҳар гурӯҳ рангу рақами худро дорад.",
        easyOnlyTitle = "Танҳо оятҳое, ки ба осонӣ омехта мешаванд",
        easyOnlyHint = "Ранги камтар дар саҳифа. Барои ранг кардани ҳамаи монандҳо хомӯш кунед.",
        legendEasy = "Дар саҳифа: ба осонӣ омехта мешаванд",
        legendAll = "Ҳамаи монандҳо дар саҳифа",
        colorChipPattern = "Монанд ба {list}",
        a11yGroupPattern = "Гурӯҳи монандҳо {n}",
        a11yAyahPattern = "Оят {n}, гурӯҳи монандҳо {g}",
    )
    AppLanguage.UZ -> SimilarCopy(
        language = language,
        markDescription = "O‘xshash oyatlari bor",
        chipWord = "O‘xshash",
        sheetRowPattern = "O‘xshashlari ({n})",
        switchTitle = "O‘xshash oyatlar belgisi",
        switchHint = "Oyat yonidagi belgi va darsdagi satr: oyat yodlangan oyatga o‘xshasa.",
        title = "O‘xshash oyatlar",
        legend = "So‘zlari deyarli mos keladigan o‘rinlar (mutashobihot). Farqlar rang bilan ajratilgan.",
        thisAyah = "Bu oyat",
        learned = "yodlangan",
        repeatsPattern = "{times} takrorlanadi",
        repeatsInSurahPattern = "{surah} surasida {times} takrorlanadi",
        places = "Barcha o‘rinlar",
        tellApart = "Solishtirish",
        tellApartNeedsTwo = "Farqlash uchun kamida ikkita o‘rinni yodlang.",
        openInReader = "O‘qish ekranida ochish",
        lessonHintPattern = "{place} oyatiga o‘xshash — solishtiring",
        drillTitle = "O‘xshash oyatlarni solishtiring",
        drillHint = "Ikkala oyatni umumiy boshlanishiga qarab eslang. Keyin solishtiring.",
        placePattern = "{a}-o‘rin",
        knewApart = "Farqladim",
        mixedUp = "Adashtirdim",
        differencesNote = "Farqlar rang bilan ajratilgan.",
        entryPattern = "O‘xshash oyatlarni solishtirish · {pairs}",
        emptyTitle = "Hozircha solishtiradigan narsa yo‘q",
        emptyBody = "O‘xshash oyatlarning ikkala o‘rni ham yodlanganda, ular shu yerda paydo bo‘ladi.",
        studyEntryTitle = "O‘xshash o‘rinlar",
        studyReaderMenu = "Shu suradagi o‘xshashlar",
        studyTabJuzPattern = "Juzda · {n}",
        studyTabSurahPattern = "Surada · {n}",
        studyTabQuranPattern = "Butun Qur’on · {n}",
        studyKindWords = "So‘zlari farq qiladi",
        studyKindContinuation = "Davomi boshqacha",
        studyKindBeginning = "Boshlanishi boshqacha",
        studyKindRepeat = "So‘zma-so‘z takror",
        studyKindWholeAyah = "Butun oyat takrori",
        studyEasy = "Adashtirish oson",
        studyNotLearned = "hali yo‘q",
        studyOutsideJuz = "juzdan tashqarida",
        studyOutsideSurah = "suradan tashqarida",
        studyListen = "Tinglash",
        studyStop = "To‘xtatish",
        studyCompare = "Solishtirish",
        studyCompareHint = "Solishtirish uchun yana bitta o‘rinni yodlang",
        studyLess = "Kamroq",
        studyRulesTitle = "Odatda shunday, faqat…",
        studyRulesSubtitleJuz = "Deyarli hamma joyda bir xil yoziladigan qisqa iboralar. Bu yerda shu juzdagi istisnolar.",
        studyRulesSubtitleSurah = "Deyarli hamma joyda bir xil yoziladigan qisqa iboralar. Bu yerda shu suradagi istisnolar.",
        studyUsual = "Odatda",
        studyExcept = "Istisno",
        studyTimesInQuranPattern = "Qur’onda ×{n}",
        studyInJuzPattern = "Shu juzda {n} ta",
        studyInSurahPattern = "Shu surada {n} ta",
        studyA11yLearned = "yodlangan",
        studyA11yNotLearned = "hali yodlanmagan",
        studyOpenInQuran = "Qur’onda ochish",
        modeOff = "O‘chiq",
        modeMarks = "Belgilar",
        modeColor = "Rang",
        modeHintOff = "O‘xshash oyatlar belgilanmaydi. O‘xshashlar varag‘i oyat menyusidan baribir ochiladi.",
        modeHintMarks = "O‘xshash o‘rinlari bor oyat ostida belgi chiqadi.",
        modeHintColor = "Sahifadagi o‘xshash oyatlar bo‘yaladi: har bir guruhning o‘z rangi va raqami bor.",
        easyOnlyTitle = "Faqat adashtirish oson o‘rinlar",
        easyOnlyHint = "Sahifada rang kamroq. Hammasini bo‘yash uchun o‘chiring.",
        legendEasy = "Sahifadagi adashtirish oson oyatlar",
        legendAll = "Sahifadagi barcha o‘xshashlar",
        colorChipPattern = "O‘xshash: {list}",
        a11yGroupPattern = "O‘xshashlar guruhi {n}",
        a11yAyahPattern = "{n}-oyat, o‘xshashlar guruhi {g}",
    )
    AppLanguage.TR -> SimilarCopy(
        language = language,
        markDescription = "Benzer ayetleri var",
        chipWord = "Benzer",
        sheetRowPattern = "Benzerleri ({n})",
        switchTitle = "Benzer ayet işaretleri",
        switchHint = "Ayetin yanında bir işaret ve derste, ezberlediğiniz bir ayete benziyorsa bir satır.",
        title = "Benzer ayetler",
        legend = "Kelimeleri neredeyse aynı olan yerler (müteşabihat). Farklar renkle gösterilir.",
        thisAyah = "Bu ayet",
        learned = "ezberlendi",
        repeatsPattern = "{times} tekrarlanır",
        repeatsInSurahPattern = "{surah} suresinde {times} tekrarlanır",
        places = "Tüm yerler",
        tellApart = "Karşılaştır",
        tellApartNeedsTwo = "Ayırmak için en az iki yeri ezberleyin.",
        openInReader = "Okuyucuda aç",
        lessonHintPattern = "{place} ayetine benziyor — karşılaştırın",
        drillTitle = "Benzer ayetleri karşılaştırın",
        drillHint = "İki ayeti de ortak başlangıçtan hatırlayın. Sonra karşılaştırın.",
        placePattern = "{a}. yer",
        knewApart = "Ayırt ettim",
        mixedUp = "Karıştırdım",
        differencesNote = "Farklar renkle gösterilir.",
        entryPattern = "Benzer ayetleri karşılaştır · {pairs}",
        emptyTitle = "Henüz karşılaştırılacak bir şey yok",
        emptyBody = "Benzer ayetlerin iki yeri de ezberlenince burada görünür.",
        studyEntryTitle = "Benzer yerler",
        studyReaderMenu = "Bu suredeki benzerler",
        studyTabJuzPattern = "Cüzde · {n}",
        studyTabSurahPattern = "Surede · {n}",
        studyTabQuranPattern = "Tüm Kur’an · {n}",
        studyKindWords = "Kelimeler farklı",
        studyKindContinuation = "Devamı farklı",
        studyKindBeginning = "Başlangıcı farklı",
        studyKindRepeat = "Kelimesi kelimesine tekrar",
        studyKindWholeAyah = "Tüm ayetin tekrarı",
        studyEasy = "Karıştırılması kolay",
        studyNotLearned = "ezberlenmedi",
        studyOutsideJuz = "cüzün dışında",
        studyOutsideSurah = "surenin dışında",
        studyListen = "Dinle",
        studyStop = "Durdur",
        studyCompare = "Karşılaştır",
        studyCompareHint = "Karşılaştırmak için bir yeri daha ezberleyin",
        studyLess = "Daralt",
        studyRulesTitle = "Genelde böyle, şunlar hariç…",
        studyRulesSubtitleJuz = "Neredeyse her yerde aynı yazılan kısa ifadeler. Burada bu cüzdeki istisnalar var.",
        studyRulesSubtitleSurah = "Neredeyse her yerde aynı yazılan kısa ifadeler. Burada bu suredeki istisnalar var.",
        studyUsual = "Genelde",
        studyExcept = "İstisna",
        studyTimesInQuranPattern = "Kur’an’da ×{n}",
        studyInJuzPattern = "Bu cüzde {n}",
        studyInSurahPattern = "Bu surede {n}",
        studyA11yLearned = "ezberlendi",
        studyA11yNotLearned = "henüz ezberlenmedi",
        studyOpenInQuran = "Kur’an’da aç",
        modeOff = "Kapalı",
        modeMarks = "İşaretler",
        modeColor = "Renk",
        modeHintOff = "Benzer ayetler işaretlenmez. Benzer ayetler listesi yine ayet menüsünden açılır.",
        modeHintMarks = "Benzer yerleri olan ayetin altında bir işaret.",
        modeHintColor = "Sayfadaki benzer ayetler renklenir: her grubun kendi rengi ve numarası var.",
        easyOnlyTitle = "Yalnızca karıştırılması kolay olanlar",
        easyOnlyHint = "Sayfada daha az renk. Tüm benzerleri renklendirmek için kapatın.",
        legendEasy = "Bu sayfada karıştırılması kolay",
        legendAll = "Sayfadaki tüm benzerler",
        colorChipPattern = "{list} ile benzer",
        a11yGroupPattern = "Benzer grup {n}",
        a11yAyahPattern = "{n}. ayet, benzer grup {g}",
    )
}
