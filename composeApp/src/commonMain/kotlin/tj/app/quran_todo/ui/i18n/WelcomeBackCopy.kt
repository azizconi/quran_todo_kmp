package tj.app.quran_todo.ui.i18n

import androidx.compose.runtime.Immutable
import tj.app.quran_todo.common.i18n.AppLanguage

/**
 * Strings of "Welcome back" at the start of the lesson (task U17) and the quiet line of a lighter week, in the five app languages.
 * Calm wording, no blame; counts are formatted by the functions so each language keeps its own plural forms.
 */
@Immutable
class WelcomeBackCopy(
    val language: AppLanguage,
    val title: String,
    private val missedPattern: String,
    private val todayPattern: String,
    private val newSuffix: String,
    private val bestPattern: String,
    val catchUp: String,
    val lighter: String,
    val lighterNote: String,
    private val lighterLinePattern: String,
    /** One calm line of the card after a break (UX26-D): the day starts with review. No count of missed days. */
    val returnLine: String,
    /** The same when nothing is due for review: the lesson goes on where it stopped. */
    val returnLineNoReview: String,
) {
    /** "Missed 3 days". */
    fun missed(days: Int): String = missedPattern.replace("{n}", shortDaysWord(days))

    /** "Today: 12 repetitions · ~25 min", with " · plus a new passage" when the lesson has one. */
    fun today(repetitions: Int, minutes: Int, hasNew: Boolean): String =
        todayPattern.replace("{k}", repetitionsWord(repetitions)).replace("{m}", minutes.toString()) +
            if (hasNew) newSuffix else ""

    /** "Best result: 12 days in a row". */
    fun best(days: Int): String = bestPattern.replace("{n}", daysWord(days))

    /** "Lighter week: until 18 November". */
    fun lighterLine(date: String): String = lighterLinePattern.replace("{date}", date)

    private fun shortDaysWord(n: Int): String = when (language) {
        AppLanguage.RU -> "$n дн."
        else -> daysWord(n)
    }

    private fun daysWord(n: Int): String = when (language) {
        AppLanguage.RU -> "$n ${russianPlural(n, "день", "дня", "дней")}"
        AppLanguage.EN -> "$n ${if (n == 1) "day" else "days"}"
        AppLanguage.TG -> "$n рӯз"
        AppLanguage.UZ -> "$n kun"
        AppLanguage.TR -> "$n gün"
    }

    private fun repetitionsWord(n: Int): String = when (language) {
        AppLanguage.RU -> "$n ${russianPlural(n, "повторение", "повторения", "повторений")}"
        AppLanguage.EN -> "$n ${if (n == 1) "review" else "reviews"}"
        AppLanguage.TG -> "$n такрор"
        AppLanguage.UZ -> "$n takror"
        AppLanguage.TR -> "$n tekrar"
    }
}

fun welcomeBackCopy(language: AppLanguage): WelcomeBackCopy = when (language) {
    AppLanguage.RU -> WelcomeBackCopy(
        language = language,
        title = "С возвращением",
        missedPattern = "Пропущено {n}",
        todayPattern = "Сегодня: {k} · ≈{m} мин",
        newSuffix = " · и новое",
        bestPattern = "Лучший результат: {n} подряд",
        catchUp = "Догнать за несколько дней",
        lighter = "Облегчить неделю",
        lighterNote = "7 дней — вдвое меньше нового, повторения как обычно",
        lighterLinePattern = "Лёгкая неделя: до {date}",
        returnLine = "С возвращением. Сегодня начнём с повторения.",
        returnLineNoReview = "С возвращением. Продолжим с того места, где остановились.",
    )
    AppLanguage.EN -> WelcomeBackCopy(
        language = language,
        title = "Welcome back",
        missedPattern = "Missed {n}",
        todayPattern = "Today: {k} · ≈{m} min",
        newSuffix = " · plus a new passage",
        bestPattern = "Best result: {n} in a row",
        catchUp = "Catch up over a few days",
        lighter = "A lighter week",
        lighterNote = "7 days: half as much new, reviews as usual",
        lighterLinePattern = "Lighter week: until {date}",
        returnLine = "Welcome back. Today we start with review.",
        returnLineNoReview = "Welcome back. We go on where you stopped.",
    )
    AppLanguage.TG -> WelcomeBackCopy(
        language = language,
        title = "Хуш омадед",
        missedPattern = "Нагузашт: {n}",
        todayPattern = "Имрӯз: {k} · ≈{m} дақ",
        newSuffix = " · ва порчаи нав",
        bestPattern = "Беҳтарин натиҷа: {n} пай дар пай",
        catchUp = "Дар чанд рӯз ҷуброн кардан",
        lighter = "Ҳафтаи сабуктар",
        lighterNote = "7 рӯз — нав ду баробар камтар, такрорҳо мисли ҳамеша",
        lighterLinePattern = "Ҳафтаи сабук: то {date}",
        returnLine = "Хуш омадед. Имрӯз аз такрор оғоз мекунем.",
        returnLineNoReview = "Хуш омадед. Аз ҷое, ки истодаед, идома медиҳем.",
    )
    AppLanguage.UZ -> WelcomeBackCopy(
        language = language,
        title = "Xush kelibsiz",
        missedPattern = "O‘tkazilgan: {n}",
        todayPattern = "Bugun: {k} · ≈{m} daq",
        newSuffix = " · va yangi qism",
        bestPattern = "Eng yaxshi natija: {n} ketma-ket",
        catchUp = "Bir necha kunda yetib olish",
        lighter = "Haftani yengillashtirish",
        lighterNote = "7 kun — yangisi ikki barobar kam, takrorlar odatdagidek",
        lighterLinePattern = "Yengil hafta: {date} gacha",
        returnLine = "Xush kelibsiz. Bugun takrordan boshlaymiz.",
        returnLineNoReview = "Xush kelibsiz. To‘xtagan joyingizdan davom etamiz.",
    )
    AppLanguage.TR -> WelcomeBackCopy(
        language = language,
        title = "Tekrar hoş geldin",
        missedPattern = "Ara verilen: {n}",
        todayPattern = "Bugün: {k} · ≈{m} dk",
        newSuffix = " · ve yeni bölüm",
        bestPattern = "En iyi sonuç: üst üste {n}",
        catchUp = "Birkaç günde telafi et",
        lighter = "Haftayı hafiflet",
        lighterNote = "7 gün — yeni kısım yarıya iner, tekrarlar her zamanki gibi",
        lighterLinePattern = "Hafif hafta: {date} tarihine kadar",
        returnLine = "Tekrar hoş geldiniz. Bugün tekrarla başlıyoruz.",
        returnLineNoReview = "Tekrar hoş geldiniz. Kaldığınız yerden devam ediyoruz.",
    )
}
