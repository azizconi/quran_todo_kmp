package tj.app.quran_todo.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage

/**
 * Two small additions to the lesson summary in the five app languages: the question "Remind you about tomorrow's lesson?" (task U2)
 * and the line with the real time of the lesson (task U3).
 */
@Immutable
data class SummaryExtrasCopy(
    val language: AppLanguage,
    val askTitle: String,
    val askOtherTime: String,
    val askYes: String,
    val askNo: String,
    private val takesAboutFmt: String,
    private val surahCompleteFmt: String,
    // Phase 6: the end of the lesson
    private val learnedFmt: String,
    /** The title when nothing new was learned today. */
    val lessonDone: String,
    /** The one main button: opens the reader on the first new ayah with the translation on. */
    val readMeaning: String,
    private val salahFmt: String,
    /** "Done": closes the summary. */
    val doneButton: String,
    /** The label of the "..." menu of the summary (the drill of hard ayahs and the test live there). */
    val moreActions: String,
) {
    /** "An-Nas 1-6 learned" ([range] is "An-Nas 1-6"). */
    fun learned(range: String): String = learnedFmt.replace("{range}", range)

    /** "Recite it in the prayer today: An-Nas 1-6". */
    fun salah(range: String): String = salahFmt.replace("{range}", range)

    /** "We'll repeat it tomorrow and in 3 days" for the days [days] of the ladder (1 = tomorrow). */
    fun nextReview(days: List<Int>): String {
        val phrases = days.map { inDays(it) }
        return when (language) {
            AppLanguage.RU -> "Повторим ${phrases.joinToString(" и ")}"
            AppLanguage.EN -> "We'll repeat it ${phrases.joinToString(" and ")}"
            AppLanguage.TG -> "Такрор мекунем: ${phrases.joinToString(" ва ")}"
            AppLanguage.UZ -> "Takrorlaymiz: ${phrases.joinToString(" va ")}"
            AppLanguage.TR -> "Tekrar edeceğiz: ${phrases.joinToString(" ve ")}"
        }
    }

    private fun inDays(n: Int): String = when (language) {
        AppLanguage.RU -> if (n == 1) "завтра" else "через $n ${russianPlural(n, "день", "дня", "дней")}"
        AppLanguage.EN -> if (n == 1) "tomorrow" else "in $n days"
        AppLanguage.TG -> if (n == 1) "фардо" else "пас аз $n рӯз"
        AppLanguage.UZ -> if (n == 1) "ertaga" else "$n kundan keyin"
        AppLanguage.TR -> if (n == 1) "yarın" else "$n gün sonra"
    }

    /** The caption under the number of ayahs of the day. */
    fun ayahsTodayLabel(n: Int): String = when (language) {
        AppLanguage.RU -> russianPlural(n, "аят сегодня", "аята сегодня", "аятов сегодня")
        AppLanguage.EN -> if (n == 1) "ayah today" else "ayahs today"
        AppLanguage.TG -> "оят имрӯз"
        AppLanguage.UZ -> "bugungi oyat"
        AppLanguage.TR -> "bugünkü ayet"
    }

    /** The caption under the number of minutes. */
    fun minutesLabel(n: Int): String = minuteWord(n)

    /** The caption under the number of days in a row. */
    fun streakLabel(n: Int): String = when (language) {
        AppLanguage.RU -> russianPlural(n, "день подряд", "дня подряд", "дней подряд")
        AppLanguage.EN -> if (n == 1) "day in a row" else "days in a row"
        AppLanguage.TG -> "рӯз пайи ҳам"
        AppLanguage.UZ -> "kun ketma-ket"
        AppLanguage.TR -> "gün üst üste"
    }

    /** "Surah An-Nas is complete" (task U13). */
    fun surahComplete(name: String): String = surahCompleteFmt.replace("{name}", name)

    /** "Your lesson takes about 12 minutes". */
    fun takesAbout(minutes: Int): String = takesAboutFmt.replace("{min}", "$minutes ${minuteWord(minutes)}")

    private fun minuteWord(n: Int): String = when (language) {
        AppLanguage.RU -> if (n % 10 == 1 && n % 100 != 11) "минуты" else "минут"
        AppLanguage.EN -> if (n == 1) "minute" else "minutes"
        AppLanguage.TG -> "дақиқа"
        AppLanguage.UZ -> "daqiqa"
        AppLanguage.TR -> "dakika"
    }
}

@Composable
fun rememberSummaryExtrasCopy(language: AppLanguage = LocalAppLanguage.current): SummaryExtrasCopy =
    remember(language) { summaryExtrasCopy(language) }

fun summaryExtrasCopy(language: AppLanguage): SummaryExtrasCopy = when (language) {
    AppLanguage.RU -> SummaryExtrasCopy(
        language = language,
        askTitle = "Напомнить завтра об уроке?",
        askOtherTime = "Другое…",
        askYes = "Напоминать",
        askNo = "Не сейчас",
        takesAboutFmt = "Ваш урок занимает около {min}",
        surahCompleteFmt = "Сура {name} пройдена полностью",
        learnedFmt = "{range} выучено",
        lessonDone = "Урок выполнен",
        readMeaning = "Прочитать смысл этих аятов",
        salahFmt = "Прочитайте сегодня в намазе: {range}",
        doneButton = "Готово",
        moreActions = "Ещё",
    )
    AppLanguage.EN -> SummaryExtrasCopy(
        language = language,
        askTitle = "Remind you about tomorrow's lesson?",
        askOtherTime = "Other…",
        askYes = "Remind me",
        askNo = "Not now",
        takesAboutFmt = "Your lesson takes about {min}",
        surahCompleteFmt = "Surah {name} is complete",
        learnedFmt = "{range} learned",
        lessonDone = "Lesson done",
        readMeaning = "Read the meaning of these ayahs",
        salahFmt = "Recite it in your prayer today: {range}",
        doneButton = "Done",
        moreActions = "More",
    )
    AppLanguage.TG -> SummaryExtrasCopy(
        language = language,
        askTitle = "Оид ба дарси фардо ёдрас кунем?",
        askOtherTime = "Вақти дигар…",
        askYes = "Ёдрас кунед",
        askNo = "Ҳозир не",
        takesAboutFmt = "Дарси шумо тақрибан {min} давом мекунад",
        surahCompleteFmt = "Сураи {name} пурра гузашта шуд",
        learnedFmt = "{range} ёд гирифта шуд",
        lessonDone = "Дарс иҷро шуд",
        readMeaning = "Маънои ин оятҳоро хонед",
        salahFmt = "Имрӯз дар намоз хонед: {range}",
        doneButton = "Тайёр",
        moreActions = "Бештар",
    )
    AppLanguage.UZ -> SummaryExtrasCopy(
        language = language,
        askTitle = "Ertangi dars haqida eslatib qo‘yaylikmi?",
        askOtherTime = "Boshqa vaqt…",
        askYes = "Eslatib turing",
        askNo = "Hozir emas",
        takesAboutFmt = "Darsingiz taxminan {min} davom etadi",
        surahCompleteFmt = "{name} surasi to‘liq o‘tildi",
        learnedFmt = "{range} yodlandi",
        lessonDone = "Dars bajarildi",
        readMeaning = "Bu oyatlarning ma’nosini o‘qing",
        salahFmt = "Bugun namozda o‘qing: {range}",
        doneButton = "Tayyor",
        moreActions = "Yana",
    )
    AppLanguage.TR -> SummaryExtrasCopy(
        language = language,
        askTitle = "Yarınki ders için hatırlatalım mı?",
        askOtherTime = "Başka saat…",
        askYes = "Hatırlat",
        askNo = "Şimdi değil",
        takesAboutFmt = "Dersiniz yaklaşık {min} sürüyor",
        surahCompleteFmt = "{name} suresi baştan sona tamamlandı",
        learnedFmt = "{range} ezberlendi",
        lessonDone = "Ders tamamlandı",
        readMeaning = "Bu ayetlerin anlamını oku",
        salahFmt = "Bugün namazda oku: {range}",
        doneButton = "Bitti",
        moreActions = "Daha fazla",
    )
}
