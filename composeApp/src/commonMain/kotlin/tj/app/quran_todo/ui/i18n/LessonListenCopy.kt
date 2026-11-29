package tj.app.quran_todo.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.ui.hifz.HintStep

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
) {
    private fun String.fill(vararg values: Pair<String, Any>): String =
        values.fold(this) { text, (key, value) -> text.replace("{$key}", value.toString()) }

    fun ayahProgress(ayah: Int, ayahs: Int, repeat: Int, repeats: Int): String =
        ayahProgressPattern.fill("a" to ayah, "n" to ayahs, "r" to repeat, "m" to repeats)

    fun passageProgress(pass: Int, passes: Int): String = passageProgressPattern.fill("p" to pass, "m" to passes)

    /** "Part 2 of 3". */
    fun part(part: Int, parts: Int): String = partPattern.fill("a" to part, "b" to parts)

    /** "Repeat 1 of 3". */
    fun readRepeat(repeat: Int, repeats: Int): String = readRepeatPattern.fill("a" to repeat, "b" to repeats)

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
    )
}
