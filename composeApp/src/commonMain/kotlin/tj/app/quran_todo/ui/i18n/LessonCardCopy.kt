package tj.app.quran_todo.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage

/**
 * Strings that only the faces of the lesson card (task U16) need, in the five app languages: the "Returning" button, the link to the
 * summary of a finished lesson and the calm "no plan" line for people whose goal is reading and listening. The title and the
 * "Missed 3 days" line of the returning face come from [WelcomeBackCopy].
 */
@Immutable
class LessonCardCopy(
    val language: AppLanguage,
    val continueMemorizing: String,
    val lessonSummary: String,
    val quietInvite: String,
    /** One line under the lesson: what "Recent" means (the passages of the last days). */
    val recentHint: String,
    /** One line under the lesson: what "Old" means (the review circle). */
    val oldHint: String,
    // UX26-D: the card shows the day as a short list
    /** The one main button before anything is done: named by the action. */
    val startLesson: String,
    private val continueBlockFmt: String,
    private val minutesFmt: String,
    private val stepsHeaderFmt: String,
    private val shortLessonFmt: String,
    private val shortJoin: String,
    /** The line while "Short lesson" is on: the skipped review comes back tomorrow. */
    val shortLessonOn: String,
    /** The text button that takes the skipped review back. */
    val fullLesson: String,
    /** Calm line of a day that starts with review (after a break, or while review is behind). */
    val reviewFirstLine: String,
    /** The link at the end of the list that opens the one-sheet explanation of the lesson. */
    val howItWorks: String,
    /** The caption under that link on the Memorize screen: the order of the lesson. */
    val howItWorksCaption: String,
    /** The right-hand line of the "Review" row of the Memorize screen. */
    val reviewRowHint: String,
    /** A line of the "How the lesson works" sheet: the app does not replace a teacher. */
    val teacherNote: String,
    // Phase 6: the titles of the blocks
    /** The title of the Recent block when its passage was learned yesterday ("Yesterday's"). */
    val yesterdayTitle: String,
    private val pagesFmt: String,
    private val cycleFmt: String,
) {
    /** "p. 562–563" or "p. 562, 600": the pages of the Old block, runs of following pages joined with an en dash. */
    fun pages(pages: List<Int>): String {
        val sorted = pages.distinct().sorted()
        val runs = ArrayList<String>()
        var i = 0
        while (i < sorted.size) {
            var j = i
            while (j + 1 < sorted.size && sorted[j + 1] == sorted[j] + 1) j++
            runs += if (j == i) "${sorted[i]}" else "${sorted[i]}–${sorted[j]}"
            i = j + 1
        }
        return pagesFmt.replace("{p}", runs.joinToString(", "))
    }

    /** "All the learned text in 7 days": the line of the circle of the Old block. */
    fun cycleLine(days: Int): String = cycleFmt.replace("{days}", daysWord(days))

    /** "Old · p. 562–563 · ≈5 min": the parts that exist are joined with a middle dot. */
    fun blockTitle(name: String, detail: String?, minutes: Int?): String =
        listOfNotNull(name, detail?.takeIf { it.isNotBlank() }, minutes?.let { minutes(it) }).joinToString(" · ")

    private fun daysWord(n: Int): String = when (language) {
        AppLanguage.RU -> "$n ${russianPlural(n, "день", "дня", "дней")}"
        AppLanguage.EN -> "$n ${if (n == 1) "day" else "days"}"
        AppLanguage.TG -> "$n рӯз"
        AppLanguage.UZ -> "$n kun"
        AppLanguage.TR -> "$n gün"
    }

    /** "Continue: Recent". */
    fun continueBlock(block: String): String = continueBlockFmt.replace("{block}", block)

    /** "≈6 min". */
    fun minutes(n: Int): String = minutesFmt.replace("{n}", n.toString())

    /** "3 steps · ≈15 min". */
    fun header(steps: Int, minutes: Int): String =
        stepsHeaderFmt.replace("{steps}", stepsWord(steps)).replace("{n}", minutes.toString())

    /** "Short on time? Short lesson: New and Old". [blocks] are the names of the blocks the short lesson keeps. */
    fun shortLesson(blocks: List<String>): String = shortLessonFmt.replace("{blocks}", blocks.joinToString(" $shortJoin "))

    private fun stepsWord(n: Int): String = when (language) {
        AppLanguage.RU -> "$n ${russianPlural(n, "шаг", "шага", "шагов")}"
        AppLanguage.EN -> "$n ${if (n == 1) "step" else "steps"}"
        AppLanguage.TG -> "$n қадам"
        AppLanguage.UZ -> "$n qadam"
        AppLanguage.TR -> "$n adım"
    }
}

@Composable
fun rememberLessonCardCopy(language: AppLanguage = LocalAppLanguage.current): LessonCardCopy = remember(language) { lessonCardCopy(language) }

fun lessonCardCopy(language: AppLanguage): LessonCardCopy = when (language) {
    AppLanguage.RU -> LessonCardCopy(
        language = language,
        continueMemorizing = "Продолжить заучивание",
        lessonSummary = "Итоги урока",
        quietInvite = "Хотите заучивать? Составьте план — урок появится здесь",
        recentHint = "Недавнее — то, что вы выучили за последние дни",
        oldHint = "Повторение — давно выученное, чтобы не забылось",
        startLesson = "Начать урок",
        continueBlockFmt = "Продолжить: {block}",
        minutesFmt = "≈{n} мин",
        stepsHeaderFmt = "{steps} · ≈{n} мин",
        shortLessonFmt = "Мало времени? Короткий урок: {blocks}",
        shortJoin = "и",
        shortLessonOn = "Сегодня короткий урок. Недавнее повторите завтра.",
        fullLesson = "Вернуть Недавнее",
        reviewFirstLine = "Сегодня начнём с повторения",
        howItWorks = "Как устроен урок",
        howItWorksCaption = "Новое → Недавнее → Повторение",
        reviewRowHint = "выученное — по кругу",
        teacherNote = "Приложение помогает, но не заменяет учителя — сдавайте выученное устазу",
        yesterdayTitle = "Вчерашнее",
        pagesFmt = "стр. {p}",
        cycleFmt = "Весь выученный текст за {days}",
    )

    AppLanguage.EN -> LessonCardCopy(
        language = language,
        continueMemorizing = "Continue memorizing",
        lessonSummary = "Lesson summary",
        quietInvite = "Want to memorize? Make a plan — the lesson will appear here",
        recentHint = "Recent — what you learned in the last few days",
        oldHint = "Review — learned long ago, reviewed so it is not forgotten",
        startLesson = "Start the lesson",
        continueBlockFmt = "Continue: {block}",
        minutesFmt = "≈{n} min",
        stepsHeaderFmt = "{steps} · ≈{n} min",
        shortLessonFmt = "Short on time? Short lesson: {blocks}",
        shortJoin = "and",
        shortLessonOn = "A short lesson today. Review Recent tomorrow.",
        fullLesson = "Bring back Recent",
        reviewFirstLine = "Today we start with review",
        howItWorks = "How the lesson works",
        howItWorksCaption = "New → Recent → Review",
        reviewRowHint = "the old, round and round",
        teacherNote = "The app helps but does not replace a teacher — recite what you learned to your ustaz",
        yesterdayTitle = "Yesterday's",
        pagesFmt = "p. {p}",
        cycleFmt = "All you have learned in {days}",
    )

    AppLanguage.TG -> LessonCardCopy(
        language = language,
        continueMemorizing = "Давоми ҳифз",
        lessonSummary = "Хулосаи дарс",
        quietInvite = "Мехоҳед ҳифз кунед? Нақша созед — дарс дар ин ҷо пайдо мешавад",
        recentHint = "Нав ёдгирифта — он чӣ дар рӯзҳои охир аз бар кардед",
        oldHint = "Такрор — аз бар кардаи қаблӣ, то фаромӯш нашавад",
        startLesson = "Оғози дарс",
        continueBlockFmt = "Давом додан: {block}",
        minutesFmt = "≈{n} дақ",
        stepsHeaderFmt = "{steps} · ≈{n} дақ",
        shortLessonFmt = "Вақт кам аст? Дарси кӯтоҳ: {blocks}",
        shortJoin = "ва",
        shortLessonOn = "Имрӯз дарси кӯтоҳ. «Нав ёдгирифта»-ро фардо такрор кунед.",
        fullLesson = "Бозгардонидани «Нав ёдгирифта»",
        reviewFirstLine = "Имрӯз аз такрор оғоз мекунем",
        howItWorks = "Дарс чӣ тавр кор мекунад",
        howItWorksCaption = "Нав → Нав ёдгирифта → Такрор",
        reviewRowHint = "аз кӯҳна, давра ба давра",
        teacherNote = "Барнома кӯмак мекунад, аммо ҷои омӯзгорро намегирад — ёдгирифтаро ба устоз супоред",
        yesterdayTitle = "Дирӯза",
        pagesFmt = "саҳ. {p}",
        cycleFmt = "Тамоми матни аз бар кардашуда дар {days}",
    )

    AppLanguage.UZ -> LessonCardCopy(
        language = language,
        continueMemorizing = "Yodlashni davom ettirish",
        lessonSummary = "Dars yakunlari",
        quietInvite = "Yodlamoqchimisiz? Reja tuzing — dars shu yerda paydo bo‘ladi",
        recentHint = "Yaqinda — so‘nggi kunlarda yodlaganlaringiz",
        oldHint = "Takror — anchadan beri yodlanganlar, esdan chiqmasligi uchun",
        startLesson = "Darsni boshlash",
        continueBlockFmt = "Davom etish: {block}",
        minutesFmt = "≈{n} daq",
        stepsHeaderFmt = "{steps} · ≈{n} daq",
        shortLessonFmt = "Vaqt kammi? Qisqa dars: {blocks}",
        shortJoin = "va",
        shortLessonOn = "Bugun qisqa dars. «Yaqinda»ni ertaga takrorlang.",
        fullLesson = "«Yaqinda»ni qaytarish",
        reviewFirstLine = "Bugun takrordan boshlaymiz",
        howItWorks = "Dars qanday ishlaydi",
        howItWorksCaption = "Yangi → Yaqinda → Takror",
        reviewRowHint = "eskisi doira bo‘ylab",
        teacherNote = "Ilova yordam beradi, ammo ustozning o‘rnini bosmaydi — yodlaganingizni ustozga topshiring",
        yesterdayTitle = "Kechagi",
        pagesFmt = "bet {p}",
        cycleFmt = "Yodlangan butun matn {days} ichida",
    )

    AppLanguage.TR -> LessonCardCopy(
        language = language,
        continueMemorizing = "Ezbere devam et",
        lessonSummary = "Ders özeti",
        quietInvite = "Ezberlemek ister misiniz? Bir plan yapın — ders burada görünecek",
        recentHint = "Yakın zamanda — son günlerde ezberledikleriniz",
        oldHint = "Tekrar — uzun zaman önce ezberlenenler, unutulmasın diye",
        startLesson = "Derse başla",
        continueBlockFmt = "Devam et: {block}",
        minutesFmt = "≈{n} dk",
        stepsHeaderFmt = "{steps} · ≈{n} dk",
        shortLessonFmt = "Vaktiniz az mı? Kısa ders: {blocks}",
        shortJoin = "ve",
        shortLessonOn = "Bugün kısa ders. Yakın zamandakini yarın tekrar edin.",
        fullLesson = "Yakın zamandakini geri getir",
        reviewFirstLine = "Bugün tekrarla başlıyoruz",
        howItWorks = "Ders nasıl işler",
        howItWorksCaption = "Yeni → Yakın zamanda → Tekrar",
        reviewRowHint = "eskiler sırayla",
        teacherNote = "Uygulama yardımcı olur ama hocanın yerini tutmaz — ezberlediğinizi hocanıza okuyun",
        yesterdayTitle = "Dünkü",
        pagesFmt = "s. {p}",
        cycleFmt = "Ezberlenen tüm metin {days} içinde",
    )
}
