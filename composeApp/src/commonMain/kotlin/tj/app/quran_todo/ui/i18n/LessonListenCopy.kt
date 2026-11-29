package tj.app.quran_todo.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.hifz.model.ReviewGrade
import tj.app.quran_todo.ui.hifz.HintStep
import tj.app.quran_todo.ui.hifz.RecallResult

/**
 * Strings of the "Listen" and "Read" phases of the new passage added by the UX plan (U7, U8): where the listening is and the
 * "Translation" chip; and (phase 6, the lesson "like with a teacher") the steps of a part, the hint ladder, the two answers and
 * the "Hard" mark of a passage. Patterns carry `{a}`, `{b}`, `{n}`, `{r}`, `{m}`, `{p}` placeholders so each language keeps its own
 * word order.
 *
 * The Tajik, Uzbek and Turkish wording should be checked by a native speaker.
 */
@Immutable
data class LessonListenCopy(
    val language: AppLanguage,
    /** "Ayah 2 of 6 · repeat 1 of 3": `{a}` the ayah of the passage, `{n}` their count, `{r}` the repeat, `{m}` the repeats. */
    val ayahProgressPattern: String,
    /** "Whole passage · 1 of 2": `{p}` the pass, `{m}` the passes. */
    val passageProgressPattern: String,
    val translationChip: String,
    // Phase 6: the steps of a part of a new passage
    val stepListen: String,
    val stepRead: String,
    val stepRecall: String,
    /** The last step of a passage of several parts: the whole passage from memory. */
    val stepWhole: String,
    /** "Part 2 of 3". */
    private val partPattern: String,
    /** "Repeat 1 of 3" (the repeats of "Read"). */
    private val readRepeatPattern: String,
    /** "Link: ayah 3": the ayah that precedes the part, shown to start from; it is not graded. */
    private val linkAyahPattern: String,
    /** The line under the title of "All together". */
    val wholeHint: String,
    // The hint ladder
    val hintButton: String,
    val hintFirstLetter: String,
    val hintFirstWord: String,
    val hintAudio: String,
    val hintShow: String,
    // The two answers and the "Hard" mark
    val markRemembered: String,
    /** Neutral in gender: "With a mistake". */
    val markMistake: String,
    /** The one-tap mark of a passage: it comes first next time. */
    val markHard: String,
    val markedHard: String,
    /** "Change" of the result row offers these two for the whole passage. */
    val changeRememberedAll: String,
    val changeWasHard: String,
    /** The second line of the question "Leave the lesson?". */
    val exitProgressSaved: String,
    // Phase 6 fix round: the result row, the return line, the hint line, the label over the ayah in focus, the header of a part
    /** Line 1 of the result row when no ayah was answered "With a mistake". */
    val resultAllRemembered: String,
    /** Line 1 of the result row: "With a mistake: 2 of 6" (`{n}` the ayahs with a mistake, `{m}` the ayahs). */
    private val resultMistakesFmt: String,
    /** Line 2 of the result row: "We'll repeat it tomorrow". */
    private val returnsTomorrow: String,
    /** "We'll repeat it in 3 days" (`{n}` the days). */
    private val returnsInDaysFmt: String,
    /** The line under the hint button after two hints: "Hints: 2. You can mark "With a mistake"" (`{n}` the hints taken). */
    private val hintsTakenFmt: String,
    /** The label over the ayah in focus of Recall: "Ayah 2 of 6" (`{a}` the place in the part, `{n}` the ayahs of the part). */
    private val ayahOfPattern: String,
    /** The range line of a card during the parts: "Ayahs 4-6 · part 2 of 2" (`{r}` the range, `{a}` the part, `{b}` the parts). */
    private val partRangeFmt: String,
    /** After "With a mistake" in a part: read it with the text 2 more times, then recall it again. */
    val redoHint: String,
    /** The button that goes back to reading the part after a mistake. */
    val redoButton: String,
) {
    private fun String.fill(vararg values: Pair<String, Any>): String =
        values.fold(this) { text, (key, value) -> text.replace("{$key}", value.toString()) }

    /**
     * The one counter of "Listen" and "Read": "Ayah 1 of 3 · 2 more times" ([left] the repeats still to come, 0 leaves the place only).
     * It replaces the second counter ("repeat 1 of 3") so the screen has one line, not two.
     */
    fun ayahProgressLeft(ayah: Int, ayahs: Int, left: Int): String {
        val place = ayahOf(ayah, ayahs)
        if (left <= 0) return place
        val more = when (language) {
            AppLanguage.RU -> "ещё $left ${russianPlural(left, "раз", "раза", "раз")}"
            AppLanguage.EN -> if (left == 1) "1 more time" else "$left more times"
            AppLanguage.TG -> "боз $left маротиба"
            AppLanguage.UZ -> "yana $left marta"
            AppLanguage.TR -> "$left kez daha"
        }
        return "$place · $more"
    }

    fun ayahProgress(ayah: Int, ayahs: Int, repeat: Int, repeats: Int): String =
        ayahProgressPattern.fill("a" to ayah, "n" to ayahs, "r" to repeat, "m" to repeats)

    fun passageProgress(pass: Int, passes: Int): String = passageProgressPattern.fill("p" to pass, "m" to passes)

    /** "Part 2 of 3". */
    fun part(part: Int, parts: Int): String = partPattern.fill("a" to part, "b" to parts)

    /** "Repeat 1 of 3". */
    fun readRepeat(repeat: Int, repeats: Int): String = readRepeatPattern.fill("a" to repeat, "b" to repeats)

    /** Line 1 of the result row: "You remember every ayah" or "With a mistake: 2 of 6"; "It was hard" when the person said so without marking ayahs. */
    fun resultLine(result: RecallResult, total: Int): String = when {
        result.hard.isNotEmpty() -> resultMistakesFmt.fill("n" to result.hard.size, "m" to total)
        result.grade == ReviewGrade.HARD || result.grade == ReviewGrade.FORGOT -> changeWasHard
        else -> resultAllRemembered
    }

    /** Line 2 of the result row: "We'll repeat it tomorrow" / "We'll repeat it in 3 days" ([days] counted from today, at least 1). */
    fun returnLine(days: Int): String = if (days <= 1) returnsTomorrow else returnsInDaysFmt.fill("n" to days)

    /** "Hints: 2. You can mark "With a mistake"". */
    fun hintsTaken(count: Int): String = hintsTakenFmt.fill("n" to count)

    /** "Ayah 2 of 6": the place of the ayah in focus among the ayahs of the part. */
    fun ayahOf(place: Int, ayahs: Int): String = ayahOfPattern.fill("a" to place, "n" to ayahs)

    /** "Ayahs 4-6 · part 2 of 2": [range] is the text of the range of the part ([LessonCopy.range]). */
    fun partRange(range: String, part: Int, parts: Int): String = partRangeFmt.fill("r" to range, "a" to part, "b" to parts)

    /** "Link: ayah 3". */
    fun linkAyah(ayah: Int): String = linkAyahPattern.fill("a" to ayah)

    /** The name of a step of the hint ladder; the label of the "Hint" button is the name of the step it opens next. */
    fun hintStepName(step: HintStep): String = when (step) {
        HintStep.FIRST_LETTER -> hintFirstLetter
        HintStep.FIRST_WORD -> hintFirstWord
        HintStep.AUDIO -> hintAudio
        HintStep.SHOW -> hintShow
    }
}

@Composable
fun rememberLessonListenCopy(language: AppLanguage = LocalAppLanguage.current): LessonListenCopy =
    remember(language) { lessonListenCopy(language) }

fun lessonListenCopy(language: AppLanguage): LessonListenCopy = when (language) {
    AppLanguage.RU -> LessonListenCopy(
        language = language,
        ayahProgressPattern = "Аят {a} из {n} · повтор {r} из {m}",
        passageProgressPattern = "Весь отрывок · {p} из {m}",
        translationChip = "Перевод",
        stepListen = "Слушать",
        stepRead = "Читать",
        stepRecall = "Вспомнить",
        stepWhole = "Всё вместе",
        partPattern = "Часть {a} из {b}",
        readRepeatPattern = "Повтор {a} из {b}",
        linkAyahPattern = "Связка: аят {a}",
        wholeHint = "Весь отрывок по памяти",
        hintButton = "Подсказка",
        hintFirstLetter = "Первая буква",
        hintFirstWord = "Первое слово",
        hintAudio = "Послушать аят",
        hintShow = "Показать аят",
        markRemembered = "Помню",
        markMistake = "С ошибкой",
        markHard = "Трудно",
        markedHard = "Отмечено: трудно",
        changeRememberedAll = "Помню всё",
        changeWasHard = "Было трудно",
        exitProgressSaved = "Прогресс сохранён",
        resultAllRemembered = "Все аяты помните",
        resultMistakesFmt = "С ошибкой: {n} из {m}",
        returnsTomorrow = "Повторим завтра",
        returnsInDaysFmt = "Повторим через {n} дн.",
        hintsTakenFmt = "Подсказок: {n}. Можно отметить «С ошибкой»",
        ayahOfPattern = "Аят {a} из {n}",
        partRangeFmt = "{r} · часть {a} из {b}",
        redoHint = "Была ошибка. Прочитайте часть по тексту ещё 2 раза и вспомните снова",
        redoButton = "Читать ещё раз",
    )
    AppLanguage.EN -> LessonListenCopy(
        language = language,
        ayahProgressPattern = "Ayah {a} of {n} · repeat {r} of {m}",
        passageProgressPattern = "Whole passage · {p} of {m}",
        translationChip = "Translation",
        stepListen = "Listen",
        stepRead = "Read",
        stepRecall = "Recall",
        stepWhole = "All together",
        partPattern = "Part {a} of {b}",
        readRepeatPattern = "Repeat {a} of {b}",
        linkAyahPattern = "Link: ayah {a}",
        wholeHint = "The whole passage from memory",
        hintButton = "Hint",
        hintFirstLetter = "First letter",
        hintFirstWord = "First word",
        hintAudio = "Hear the ayah",
        hintShow = "Show the ayah",
        markRemembered = "I remember",
        markMistake = "With a mistake",
        markHard = "Hard",
        markedHard = "Marked as hard",
        changeRememberedAll = "I remember it all",
        changeWasHard = "It was hard",
        exitProgressSaved = "Your progress is saved",
        resultAllRemembered = "You remember every ayah",
        resultMistakesFmt = "With a mistake: {n} of {m}",
        returnsTomorrow = "We’ll repeat it tomorrow",
        returnsInDaysFmt = "We’ll repeat it in {n} days",
        hintsTakenFmt = "Hints: {n}. You can mark “With a mistake”",
        ayahOfPattern = "Ayah {a} of {n}",
        partRangeFmt = "{r} · part {a} of {b}",
        redoHint = "There was a mistake. Read the part with the text 2 more times, then recall it again",
        redoButton = "Read again",
    )
    AppLanguage.TG -> LessonListenCopy(
        language = language,
        ayahProgressPattern = "Оят {a} аз {n} · такрор {r} аз {m}",
        passageProgressPattern = "Тамоми порча · {p} аз {m}",
        translationChip = "Тарҷума",
        stepListen = "Шунидан",
        stepRead = "Хондан",
        stepRecall = "Ба ёд овардан",
        stepWhole = "Ҳама якҷоя",
        partPattern = "Қисми {a} аз {b}",
        readRepeatPattern = "Такрор {a} аз {b}",
        linkAyahPattern = "Пайванд: оят {a}",
        wholeHint = "Тамоми порча аз ёд",
        hintButton = "Ишора",
        hintFirstLetter = "Ҳарфи аввал",
        hintFirstWord = "Калимаи аввал",
        hintAudio = "Оятро шунидан",
        hintShow = "Оятро нишон додан",
        markRemembered = "Дар ёд дорам",
        markMistake = "Бо хато",
        markHard = "Душвор",
        markedHard = "Душвор қайд шуд",
        changeRememberedAll = "Ҳамаро дар ёд дорам",
        changeWasHard = "Душвор буд",
        exitProgressSaved = "Пешрафт захира шуд",
        resultAllRemembered = "Ҳамаи оятҳо дар ёданд",
        resultMistakesFmt = "Бо хато: {n} аз {m}",
        returnsTomorrow = "Фардо такрор мекунем",
        returnsInDaysFmt = "Пас аз {n} рӯз такрор мекунем",
        hintsTakenFmt = "Ишораҳо: {n}. Метавонед «Бо хато» қайд кунед",
        ayahOfPattern = "Оят {a} аз {n}",
        partRangeFmt = "{r} · қисми {a} аз {b}",
        redoHint = "Хато шуд. Қисмро аз рӯи матн боз 2 маротиба хонед ва дубора аз ёд кунед",
        redoButton = "Боз хондан",
    )
    AppLanguage.UZ -> LessonListenCopy(
        language = language,
        ayahProgressPattern = "Oyat {a} / {n} · takror {r} / {m}",
        passageProgressPattern = "Butun parcha · {p} / {m}",
        translationChip = "Tarjima",
        stepListen = "Tinglash",
        stepRead = "O‘qish",
        stepRecall = "Eslash",
        stepWhole = "Hammasi birga",
        partPattern = "{a}-qism, jami {b}",
        readRepeatPattern = "Takror {a} / {b}",
        linkAyahPattern = "Bog‘lovchi: {a}-oyat",
        wholeHint = "Butun parcha yoddan",
        hintButton = "Maslahat",
        hintFirstLetter = "Birinchi harf",
        hintFirstWord = "Birinchi so‘z",
        hintAudio = "Oyatni tinglash",
        hintShow = "Oyatni ko‘rsatish",
        markRemembered = "Esimda",
        markMistake = "Xato bilan",
        markHard = "Qiyin",
        markedHard = "Qiyin deb belgilandi",
        changeRememberedAll = "Hammasi esimda",
        changeWasHard = "Qiyin bo‘ldi",
        exitProgressSaved = "Natija saqlandi",
        resultAllRemembered = "Hamma oyat esingizda",
        resultMistakesFmt = "Xato bilan: {n} / {m}",
        returnsTomorrow = "Ertaga takrorlaymiz",
        returnsInDaysFmt = "{n} kundan keyin takrorlaymiz",
        hintsTakenFmt = "Maslahatlar: {n}. «Xato bilan» deb belgilash mumkin",
        ayahOfPattern = "Oyat {a} / {n}",
        partRangeFmt = "{r} · {a}-qism, jami {b}",
        redoHint = "Xato bo‘ldi. Qismni matn bo‘yicha yana 2 marta o‘qing va qaytadan eslang",
        redoButton = "Yana o‘qish",
    )
    AppLanguage.TR -> LessonListenCopy(
        language = language,
        ayahProgressPattern = "Ayet {a} / {n} · tekrar {r} / {m}",
        passageProgressPattern = "Tüm bölüm · {p} / {m}",
        translationChip = "Çeviri",
        stepListen = "Dinle",
        stepRead = "Oku",
        stepRecall = "Hatırla",
        stepWhole = "Hepsi birlikte",
        partPattern = "Bölüm {a} / {b}",
        readRepeatPattern = "Tekrar {a} / {b}",
        linkAyahPattern = "Bağlantı: ayet {a}",
        wholeHint = "Tüm bölüm ezberden",
        hintButton = "İpucu",
        hintFirstLetter = "İlk harf",
        hintFirstWord = "İlk kelime",
        hintAudio = "Ayeti dinle",
        hintShow = "Ayeti göster",
        markRemembered = "Hatırlıyorum",
        markMistake = "Hatalı",
        markHard = "Zor",
        markedHard = "Zor olarak işaretlendi",
        changeRememberedAll = "Hepsini hatırlıyorum",
        changeWasHard = "Zordu",
        exitProgressSaved = "İlerleme kaydedildi",
        resultAllRemembered = "Tüm ayetleri hatırlıyorsunuz",
        resultMistakesFmt = "Hatalı: {n} / {m}",
        returnsTomorrow = "Yarın tekrar edeceğiz",
        returnsInDaysFmt = "{n} gün sonra tekrar edeceğiz",
        hintsTakenFmt = "İpuçları: {n}. «Hatalı» olarak işaretleyebilirsiniz",
        ayahOfPattern = "Ayet {a} / {n}",
        partRangeFmt = "{r} · bölüm {a} / {b}",
        redoHint = "Hata oldu. Bölümü metinden 2 kez daha okuyun, sonra yine ezberden okuyun",
        redoButton = "Tekrar oku",
    )
}
