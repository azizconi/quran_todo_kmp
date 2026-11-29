package tj.app.quran_todo.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.ui.onboarding.PaceSpan
import tj.app.quran_todo.ui.onboarding.SpanUnit

/**
 * Strings of the onboarding v2 (docs/redesign/tasks/PC1-onboarding-v2.md) in the five app languages. Texts with values are
 * patterns with `{count}`, `{name}`, `{ayahs}`, `{range}`, `{min}`, `{span}`, `{date}` and `{time}` placeholders, so each language
 * keeps its own word order; the plural forms of the numbers live in the functions (and in `ayahCountLabel` / `surahCountLabel`).
 * The preset names, the date and the plan warnings come from [PlanCopy], the analytics switch from [TrustCopy].
 *
 * The Tajik, Uzbek and Turkish texts are to be checked by native speakers.
 */
@Immutable
data class OnboardingCopy(
    val language: AppLanguage,

    // Chrome
    val next: String,
    /** The main button of the welcome screen. */
    val start: String,
    /** Template with `{n}` and `{total}`; read by screen readers on the progress bar. */
    val stepOf: String,

    // 1. Language
    val welcomeSubtitle: String,
    val chooseLanguage: String,
    val chooseLanguageHint: String,

    /** The heading over the three size buttons under the live ayah of the first step ("Language and text"). */
    val textTitle: String,
    /** One line under it: tap a size, the ayah above changes at once; it can be changed later. */
    val textHint: String,

    // 2. What is known
    val knownTitle: String,
    val knownSubtitle: String,
    val knownOther: String,
    val knownNone: String,
    val knownCountFmt: String,
    val removeFmt: String,

    // 3. What to learn
    val presetTitle: String,
    val presetSubtitle: String,
    val presetJuzAmma: String,
    val presetJuzTabarak: String,
    val presetFromStart: String,
    val presetChoose: String,
    val presetStartFmt: String,
    val allKnownJuzAmma: String,
    val allKnownJuzTabarak: String,
    val allKnownFromStart: String,
    val allKnownCustom: String,
    val customEmpty: String,
    val customOrderHint: String,
    val forecastFmt: String,

    // 4. Ready
    val readyTitle: String,
    val readySubtitle: String,
    val readyLessonFmt: String,
    val readyKnownFmt: String,
    val readyForecastFmt: String,
    val readyStart: String,
    /** The label of the pace row: "Ayahs a day". */
    val readyPerDay: String,
    val readyFewer: String,
    val readyMore: String,
    /** Template with `{min}`, `{max}` and `{unit}`; the lesson length is a range, not a promise. */
    val readyMinutesFmt: String,
    val finishFailed: String,

    // 2 (phase 4). Goals
    val goalsTitle: String,
    val goalsSubtitle: String,
    val goalReadTitle: String,
    val goalReadHint: String,
    val goalMeaningTitle: String,
    val goalMeaningHint: String,
    val goalMemorizeTitle: String,
    val goalMemorizeHint: String,
    /** The line under the disabled "Next": at least one goal is needed. */
    val goalsNeedOne: String,

    // 3 (phase 4). Measures
    val measuresTitle: String,
    val measuresSubtitle: String,
    /** The word before the pages: "Read: 2 p.". */
    val measureReadLabel: String,
    val measureMeaningLabel: String,
    val measureMemorizeLabel: String,
    val measureLess: String,
    val measureMore: String,
    /** The heading of the menu "What to learn" under the minutes. */
    val whatToLearnTitle: String,

    // 5 (phase 4). Your screen is ready
    val screenTitle: String,
    val screenSubtitle: String,
    /** The subtitle while the Today tab is switched off: the preview shows the Quran tab. */
    val screenSubtitleQuran: String,
    /** The subtitle when the small preview of the screen is hidden (large text): it must not point at a picture that is not there. */
    val screenSubtitleNoPreview: String,
    /** The switch "Show the Today tab". */
    val screenTodayToggle: String,
    /** The caption under the preview: cards and tabs can be changed at any time. */
    val screenFooter: String,
    /** The one button, by the first action: reader from the start, from the last place (`{place}`), the scroll. */
    val startReadFromStart: String,
    val continueReadingFmt: String,
    val startScroll: String,
) {
    /** The note under the measures: a guide, not a duty. */
    val measuresNote: String get() = when (language) {
        AppLanguage.RU -> "Это ориентир, не обязательство. Меняется в любой момент"
        AppLanguage.EN -> "This is a guide, not a promise. You can change it at any time"
        AppLanguage.TG -> "Ин роҳнамост, не ӯҳдадорӣ. Дар ҳар лаҳза иваз мешавад"
        AppLanguage.UZ -> "Bu yo‘l-yo‘riq, majburiyat emas. Istalgan payt o‘zgaradi"
        AppLanguage.TR -> "Bu bir yol göstericidir, zorunluluk değil. İstediğiniz zaman değişir"
    }

    /** The labels of the segments of a measure: pages, ayahs, minutes. */
    val measureSegmentsRead: List<Int> get() = listOf(1, 2, 4, 10)
    val measureSegmentsMeaning: List<Int> get() = listOf(3, 5, 10)
    val measureSegmentsMemorize: List<Int> get() = listOf(3, 6, 12)
    /** "Read: 2 p.", "Meaning: 5 ayahs", "Learn: 6 min" (the lines of the "Measures" step). */
    fun measureRead(pages: Int): String = "$measureReadLabel: " + when (language) {
        AppLanguage.RU -> "$pages стр."
        AppLanguage.EN -> "$pages ${if (pages == 1) "page" else "pages"}"
        AppLanguage.TG -> "$pages саҳ."
        AppLanguage.UZ -> "$pages bet"
        AppLanguage.TR -> "$pages sayfa"
    }

    fun measureMeaning(ayahs: Int): String = "$measureMeaningLabel: ${ayahCountLabel(ayahs, language)}"

    fun measureMemorize(minutes: Int): String = "$measureMemorizeLabel: " + when (language) {
        AppLanguage.RU -> "$minutes мин"
        AppLanguage.EN -> "$minutes min"
        AppLanguage.TG -> "$minutes дақ."
        AppLanguage.UZ -> "$minutes daq."
        AppLanguage.TR -> "$minutes dk"
    }

    /** "≈ 5 new ayahs a day": what the minutes of the lesson give. */
    fun perDayHint(perDay: Int): String = when (language) {
        AppLanguage.RU -> "≈ $perDay " + russianPlural(perDay, "новый аят", "новых аята", "новых аятов") + " в день"
        AppLanguage.EN -> "≈ $perDay new ${if (perDay == 1) "ayah" else "ayahs"} a day"
        AppLanguage.TG -> "≈ $perDay оятҳои нав дар як рӯз"
        AppLanguage.UZ -> "≈ kuniga $perDay ta yangi oyat"
        AppLanguage.TR -> "≈ günde $perDay yeni ayet"
    }

    /** "Continue from 2:255". */
    fun continueReading(surah: Int, ayah: Int): String = continueReadingFmt.fill("place" to "$surah:$ayah")

    fun stepLabel(step: Int, total: Int): String = stepOf.fill("n" to step, "total" to total)

    /** "Marked: 5 surahs". */
    fun knownCount(count: Int): String = knownCountFmt.fill("count" to surahCountLabel(count, language))

    fun remove(name: String): String = removeFmt.fill("name" to name)

    /** "We start with Al-Falaq · 5 ayahs". */
    fun presetStart(surahName: String, ayahs: Int): String =
        presetStartFmt.fill("name" to surahName, "ayahs" to ayahCountLabel(ayahs, language))

    /** "3 weeks", "4 months": with the plural forms of the language. */
    fun span(span: PaceSpan): String {
        val n = span.count
        return when (language) {
            AppLanguage.RU -> when (span.unit) {
                SpanUnit.Day -> "$n ${russianPlural(n, "день", "дня", "дней")}"
                SpanUnit.Week -> "$n ${russianPlural(n, "неделя", "недели", "недель")}"
                SpanUnit.Month -> "$n ${russianPlural(n, "месяц", "месяца", "месяцев")}"
                SpanUnit.Year -> "$n ${russianPlural(n, "год", "года", "лет")}"
            }
            AppLanguage.EN -> when (span.unit) {
                SpanUnit.Day -> "$n ${if (n == 1) "day" else "days"}"
                SpanUnit.Week -> "$n ${if (n == 1) "week" else "weeks"}"
                SpanUnit.Month -> "$n ${if (n == 1) "month" else "months"}"
                SpanUnit.Year -> "$n ${if (n == 1) "year" else "years"}"
            }
            AppLanguage.TG -> when (span.unit) {
                SpanUnit.Day -> "$n рӯз"
                SpanUnit.Week -> "$n ҳафта"
                SpanUnit.Month -> "$n моҳ"
                SpanUnit.Year -> "$n сол"
            }
            AppLanguage.UZ -> when (span.unit) {
                SpanUnit.Day -> "$n kun"
                SpanUnit.Week -> "$n hafta"
                SpanUnit.Month -> "$n oy"
                SpanUnit.Year -> "$n yil"
            }
            AppLanguage.TR -> when (span.unit) {
                SpanUnit.Day -> "$n gün"
                SpanUnit.Week -> "$n hafta"
                SpanUnit.Month -> "$n ay"
                SpanUnit.Year -> "$n yıl"
            }
        }
    }

    /** "≈ 4 months · ~14 March". */
    fun forecast(span: PaceSpan, date: String): String = forecastFmt.fill("span" to span(span), "date" to date)

    /** "Lesson 1: An-Nas 1–6 · ~6 min"; without the estimate (it is still being counted) just the passage. */
    fun readyLesson(range: String, minutes: Int?): String {
        val text = readyLessonFmt.fill("range" to range, "min" to (minutes?.let { homeCopy(language).lessonMinutes(it) } ?: ""))
        return if (minutes == null) text.substringBefore(" · ").trimEnd() else text
    }

    /** "You know: 5 surahs — we will review them". */
    fun readyKnown(count: Int): String = readyKnownFmt.fill("count" to surahCountLabel(count, language))

    /** "Juz Amma: you will finish ~14 March". */
    fun readyForecast(name: String, date: String): String = readyForecastFmt.fill("name" to name, "date" to date)

    /** "5–10 minutes a day" for an estimate of [minutes]: from the estimate to twice that. */
    fun readyMinutes(minutes: Int): String {
        val low = minutes.coerceAtLeast(1)
        val high = low * 2
        val unit = when (language) {
            AppLanguage.RU -> russianPlural(high, "минуту", "минуты", "минут")
            AppLanguage.EN -> "minutes"
            AppLanguage.TG -> "дақиқа"
            AppLanguage.UZ -> "daqiqa"
            AppLanguage.TR -> "dakika"
        }
        return readyMinutesFmt.fill("min" to low, "max" to high, "unit" to unit)
    }
}

@Composable
fun rememberOnboardingCopy(language: AppLanguage = LocalAppLanguage.current): OnboardingCopy =
    remember(language) { onboardingCopy(language) }

private fun String.fill(vararg values: Pair<String, Any>): String {
    var result = this
    values.forEach { (key, value) -> result = result.replace("{$key}", value.toString()) }
    return result
}

fun onboardingCopy(language: AppLanguage): OnboardingCopy = when (language) {
    AppLanguage.EN -> OnboardingCopy(
        language = language,
        goalsTitle = "What do you want to do with the Quran?",
        goalsSubtitle = "Choose one or more. You can change this at any time.",
        goalReadTitle = "Read",
        goalReadHint = "Read the Quran by pages, a little every day",
        goalMeaningTitle = "Understand",
        goalMeaningHint = "Read the meaning of the ayahs a little each day",
        goalMemorizeTitle = "Memorize",
        goalMemorizeHint = "Learn surahs by heart and keep them",
        goalsNeedOne = "Choose at least one goal",
        measuresTitle = "How much a day?",
        measuresSubtitle = "A small measure you can keep. You can change it at any time.",
        measureReadLabel = "Read",
        measureMeaningLabel = "Understand",
        measureMemorizeLabel = "Memorize",
        measureLess = "Less",
        measureMore = "More",
        whatToLearnTitle = "What to learn",
        screenTitle = "Your screen is ready",
        screenSubtitle = "This is how Today will look.",
        screenSubtitleQuran = "This is how the Quran tab will look.",
        screenSubtitleNoPreview = "This is how the bar will look.",
        screenTodayToggle = "Show the “Today” tab",
        screenFooter = "Cards and tabs can be changed at any time.",
        startReadFromStart = "Start with Al-Fatihah",
        continueReadingFmt = "Continue from {place}",
        startScroll = "Scroll from Al-Fatihah",
        next = "Next",
        start = "Start",
        stepOf = "Step {n} of {total}",
        welcomeSubtitle = "Memorize the Quran every day — a little at a time, and never forget it",
        chooseLanguage = "Choose your language",
        chooseLanguageHint = "You can change it later in Settings.",
        textTitle = "Text size",
        textHint = "Tap the size that is easy to read. The ayah above changes at once. You can change it later in Settings.",
        knownTitle = "What do you already know?",
        knownSubtitle = "Mark the surahs you know by heart. We will review them instead of teaching them again.",
        knownOther = "Other surahs",
        knownNone = "Nothing yet",
        knownCountFmt = "Marked: {count}",
        removeFmt = "Remove: {name}",
        presetTitle = "What shall we learn?",
        presetSubtitle = "Let’s start with something doable. You can change the list in My plan.",
        presetJuzAmma = "Juz Amma (from the end)",
        presetJuzTabarak = "Juz Tabarak",
        presetFromStart = "From the start of the Quran",
        presetChoose = "Choose surahs",
        presetStartFmt = "We start with {name} · {ayahs}",
        allKnownJuzAmma = "You already know all of Juz Amma",
        allKnownJuzTabarak = "You already know all of Juz Tabarak",
        allKnownFromStart = "You already know the whole Quran",
        allKnownCustom = "You already know all the chosen surahs",
        customEmpty = "Choose surahs in the order you will learn them",
        customOrderHint = "In the order you chose them",
        forecastFmt = "≈ {span} · ≈ {date}",
        readyTitle = "Your plan is ready",
        readySubtitle = "Here is where we start.",
        readyLessonFmt = "Lesson 1: {range} · {min}",
        readyKnownFmt = "You know: {count} — we will review them",
        readyForecastFmt = "{name}: you will finish ≈ {date}",
        readyStart = "Start the first lesson",
        readyPerDay = "Ayahs a day", readyFewer = "Fewer ayahs a day", readyMore = "More ayahs a day",
        readyMinutesFmt = "{min}–{max} {unit} a day",
        finishFailed = "Couldn’t save. Please try again.",
    )

    AppLanguage.RU -> OnboardingCopy(
        language = language,
        goalsTitle = "Чем хотите заниматься: читать, понимать, учить?",
        goalsSubtitle = "Можно выбрать несколько",
        goalReadTitle = "Читать",
        goalReadHint = "Страница за страницей, каждый день",
        goalMeaningTitle = "Понимать смысл",
        goalMeaningHint = "Аят и перевод рядом, без спешки",
        goalMemorizeTitle = "Учить наизусть",
        goalMemorizeHint = "Короткий урок и проверка по памяти",
        goalsNeedOne = "Выберите хотя бы одну цель",
        measuresTitle = "Сколько в день?",
        measuresSubtitle = "Своя мера для каждой цели",
        measureReadLabel = "Читать",
        measureMeaningLabel = "Понимать смысл",
        measureMemorizeLabel = "Учить наизусть",
        measureLess = "Меньше",
        measureMore = "Больше",
        whatToLearnTitle = "Что учить",
        screenTitle = "Ваш экран готов",
        screenSubtitle = "Так будет выглядеть «Сегодня».",
        screenSubtitleQuran = "Так будет выглядеть «Коран».",
        screenSubtitleNoPreview = "Так будет выглядеть панель.",
        screenTodayToggle = "Показывать вкладку «Сегодня»",
        screenFooter = "Карточки и вкладки можно менять в любой момент: «Изменить» на экране «Сегодня» или Настройки › Мои цели и экран",
        startReadFromStart = "Начать с Аль-Фатихи",
        continueReadingFmt = "Продолжить с {place}",
        startScroll = "Листать с Аль-Фатихи",
        next = "Далее",
        start = "Начать",
        stepOf = "Шаг {n} из {total}",
        welcomeSubtitle = "Заучивайте Коран каждый день — понемногу и без забывания",
        chooseLanguage = "Выберите язык",
        chooseLanguageHint = "Позже его можно изменить в настройках.",
        textTitle = "Размер текста",
        textHint = "Нажмите на размер, который удобно читать: аят выше меняется сразу. Позже его можно изменить в настройках.",
        knownTitle = "Что уже знаете?",
        knownSubtitle = "Отметьте суры, которые знаете наизусть. Мы будем их повторять, а не учить заново.",
        knownOther = "Другие суры",
        knownNone = "Пока ничего",
        knownCountFmt = "Отмечено: {count}",
        removeFmt = "Убрать: {name}",
        presetTitle = "Что будем учить?",
        presetSubtitle = "Начнём с посильного. Список можно изменить в «Моём плане».",
        presetJuzAmma = "Джуз Амма (с конца)",
        presetJuzTabarak = "Джуз Табарак",
        presetFromStart = "С начала Корана",
        presetChoose = "Выбрать суры",
        presetStartFmt = "Начнём с {name} · {ayahs}",
        allKnownJuzAmma = "Вы уже знаете весь Джуз Амма",
        allKnownJuzTabarak = "Вы уже знаете весь Джуз Табарак",
        allKnownFromStart = "Вы уже знаете весь Коран",
        allKnownCustom = "Вы уже знаете все выбранные суры",
        customEmpty = "Выберите суры в том порядке, в каком будете их учить",
        customOrderHint = "Порядок — как вы выбрали",
        forecastFmt = "≈ {span} · ≈ {date}",
        readyTitle = "План готов",
        readySubtitle = "Вот с чего мы начнём.",
        readyLessonFmt = "Урок 1: {range} · {min}",
        readyKnownFmt = "Знаете: {count} — будем повторять",
        readyForecastFmt = "{name}: закончите ≈ {date}",
        readyStart = "Начать первый урок",
        readyPerDay = "Аятов в день", readyFewer = "Меньше аятов в день", readyMore = "Больше аятов в день",
        readyMinutesFmt = "{min}–{max} {unit} в день",
        finishFailed = "Не получилось сохранить. Попробуйте ещё раз.",
    )

    AppLanguage.TG -> OnboardingCopy(
        language = language,
        goalsTitle = "Чӣ мехоҳед: хондан, фаҳмидан ё ёд гирифтан?",
        goalsSubtitle = "Яке ё якчандро интихоб кунед. Инро ҳар вақт тағйир додан мумкин аст.",
        goalReadTitle = "Хондан",
        goalReadHint = "Қуръонро саҳифа ба саҳифа, ҳар рӯз андаке хондан",
        goalMeaningTitle = "Фаҳмидан",
        goalMeaningHint = "Маънои оятҳоро ҳар рӯз андаке хондан",
        goalMemorizeTitle = "Ёд гирифтан",
        goalMemorizeHint = "Сураҳоро аз ёд кардан ва фаромӯш накардан",
        goalsNeedOne = "Ақаллан як мақсадро интихоб кунед",
        measuresTitle = "Дар як рӯз чӣ қадар?",
        measuresSubtitle = "Аз кам сар кунед. Баъд иваз кардан мумкин",
        measureReadLabel = "Хондан",
        measureMeaningLabel = "Фаҳмидан",
        measureMemorizeLabel = "Ёд гирифтан",
        measureLess = "Камтар",
        measureMore = "Бештар",
        whatToLearnTitle = "Чиро омӯхтан",
        screenTitle = "Экрани шумо тайёр аст",
        screenSubtitle = "«Имрӯз» чунин менамояд.",
        screenSubtitleQuran = "«Қуръон» чунин менамояд.",
        screenSubtitleNoPreview = "Экран чунин менамояд.",
        screenTodayToggle = "Нишон додани бахши «Имрӯз»",
        screenFooter = "Кортҳо ва бахшҳоро ҳар вақт тағйир додан мумкин аст.",
        startReadFromStart = "Аз сураи Фотиҳа сар кардан",
        continueReadingFmt = "Давом аз {place}",
        startScroll = "Варақ задан аз сураи Фотиҳа",
        next = "Давом",
        start = "Оғоз кардан",
        stepOf = "Қадами {n} аз {total}",
        welcomeSubtitle = "Қуръонро ҳар рӯз аз бар кунед — андак-андак ва бе фаромӯшӣ",
        chooseLanguage = "Забонро интихоб кунед",
        chooseLanguageHint = "Баъдтар онро дар танзимот иваз кардан мумкин аст.",
        textTitle = "Андозаи матн",
        textHint = "Андозаеро пахш кунед, ки хондан осон аст: ояти боло дарҳол иваз мешавад. Баъдтар онро дар танзимот иваз кардан мумкин аст.",
        knownTitle = "Аллакай чиро медонед?",
        knownSubtitle = "Сураҳоеро, ки аз бар медонед, қайд кунед. Мо онҳоро такрор мекунем, на аз нав меомӯзем.",
        knownOther = "Сураҳои дигар",
        knownNone = "Ҳоло ҳеҷ чиз",
        knownCountFmt = "Қайд шуд: {count}",
        removeFmt = "Дур кардан: {name}",
        presetTitle = "Чиро меомӯзем?",
        presetSubtitle = "Аз осонтар оғоз мекунем. Рӯйхатро дар «Нақшаи ман» иваз кардан мумкин аст.",
        presetJuzAmma = "Ҷузъи Амма (аз охир)",
        presetJuzTabarak = "Ҷузъи Табораку",
        presetFromStart = "Аз аввали Қуръон",
        presetChoose = "Интихоби сураҳо",
        presetStartFmt = "Аз {name} оғоз мекунем · {ayahs}",
        allKnownJuzAmma = "Шумо тамоми Ҷузъи Аммаро аллакай медонед",
        allKnownJuzTabarak = "Шумо тамоми Ҷузъи Табораку аллакай медонед",
        allKnownFromStart = "Шумо тамоми Қуръонро аллакай медонед",
        allKnownCustom = "Шумо ҳамаи сураҳои интихобшударо аллакай медонед",
        customEmpty = "Сураҳоро ба тартибе интихоб кунед, ки онҳоро меомӯзед",
        customOrderHint = "Тартиб — чунон ки интихоб кардед",
        forecastFmt = "≈ {span} · ≈ {date}",
        readyTitle = "Нақша тайёр аст",
        readySubtitle = "Мо аз ин ҷо оғоз мекунем.",
        readyLessonFmt = "Дарси 1: {range} · {min}",
        readyKnownFmt = "Медонед: {count} — такрор мекунем",
        readyForecastFmt = "{name}: анҷом медиҳед ≈ {date}",
        readyStart = "Оғози дарси якум",
        readyPerDay = "Оят дар як рӯз", readyFewer = "Оятҳои камтар дар як рӯз", readyMore = "Оятҳои бештар дар як рӯз",
        readyMinutesFmt = "{min}–{max} {unit} дар як рӯз",
        finishFailed = "Сабт нашуд. Боз кӯшиш кунед.",
    )

    AppLanguage.UZ -> OnboardingCopy(
        language = language,
        goalsTitle = "Qur’on bilan nima qilmoqchisiz?",
        goalsSubtitle = "Bittasini yoki bir nechtasini tanlang. Buni istalgan vaqt o‘zgartirish mumkin.",
        goalReadTitle = "O‘qish",
        goalReadHint = "Qur’onni sahifalab, har kuni ozdan o‘qish",
        goalMeaningTitle = "Tushunish",
        goalMeaningHint = "Oyatlarning ma’nosini har kuni ozdan o‘qish",
        goalMemorizeTitle = "Yodlash",
        goalMemorizeHint = "Suralarni yod olish va unutmaslik",
        goalsNeedOne = "Kamida bitta maqsadni tanlang",
        measuresTitle = "Kuniga qancha?",
        measuresSubtitle = "Bajarish mumkin bo‘lgan kichik me’yor. Uni istalgan vaqt o‘zgartirish mumkin.",
        measureReadLabel = "O‘qish",
        measureMeaningLabel = "Tushunish",
        measureMemorizeLabel = "Yodlash",
        measureLess = "Kamroq",
        measureMore = "Ko‘proq",
        whatToLearnTitle = "Nimani o‘rganish",
        screenTitle = "Ekraningiz tayyor",
        screenSubtitle = "“Bugun” shunday ko‘rinadi.",
        screenSubtitleQuran = "“Qur’on” shunday ko‘rinadi.",
        screenSubtitleNoPreview = "Panel shunday ko‘rinadi.",
        screenTodayToggle = "“Bugun” yorlig‘ini ko‘rsatish",
        screenFooter = "Kartalar va yorliqlarni istalgan vaqt o‘zgartirish mumkin.",
        startReadFromStart = "Fotiha surasidan boshlash",
        continueReadingFmt = "{place} dan davom etish",
        startScroll = "Fotihadan varaqlash",
        next = "Davom etish",
        start = "Boshlash",
        stepOf = "{n}-qadam, jami {total}",
        welcomeSubtitle = "Qur’onni har kuni yodlang — oz-ozdan va unutmasdan",
        chooseLanguage = "Tilni tanlang",
        chooseLanguageHint = "Keyinroq sozlamalarda o‘zgartirishingiz mumkin.",
        textTitle = "Matn o‘lchami",
        textHint = "O‘qishga qulay o‘lchamni bosing: yuqoridagi oyat darhol o‘zgaradi. Keyinroq sozlamalarda o‘zgartirishingiz mumkin.",
        knownTitle = "Nimani allaqachon bilasiz?",
        knownSubtitle = "Yoddan biladigan suralaringizni belgilang. Ularni qaytadan o‘rganmaymiz, takrorlaymiz.",
        knownOther = "Boshqa suralar",
        knownNone = "Hozircha hech narsa",
        knownCountFmt = "Belgilandi: {count}",
        removeFmt = "Olib tashlash: {name}",
        presetTitle = "Nimani o‘rganamiz?",
        presetSubtitle = "Osonidan boshlaymiz. Ro‘yxatni «Mening rejam»da o‘zgartirish mumkin.",
        presetJuzAmma = "Amma juzi (oxiridan)",
        presetJuzTabarak = "Tabarak juzi",
        presetFromStart = "Qur’onning boshidan",
        presetChoose = "Suralarni tanlash",
        presetStartFmt = "Boshlaymiz: {name} · {ayahs}",
        allKnownJuzAmma = "Siz butun Amma juzini allaqachon bilasiz",
        allKnownJuzTabarak = "Siz butun Tabarak juzini allaqachon bilasiz",
        allKnownFromStart = "Siz butun Qur’onni allaqachon bilasiz",
        allKnownCustom = "Siz tanlangan barcha suralarni allaqachon bilasiz",
        customEmpty = "Suralarni o‘rganish tartibida tanlang",
        customOrderHint = "Tartib — siz tanlagandek",
        forecastFmt = "≈ {span} · ≈ {date}",
        readyTitle = "Reja tayyor",
        readySubtitle = "Mana, shundan boshlaymiz.",
        readyLessonFmt = "1-dars: {range} · {min}",
        readyKnownFmt = "Bilasiz: {count} — takrorlab turamiz",
        readyForecastFmt = "{name}: ≈ {date} tugatasiz",
        readyStart = "Birinchi darsni boshlash",
        readyPerDay = "Kuniga oyat", readyFewer = "Kuniga kamroq oyat", readyMore = "Kuniga ko‘proq oyat",
        readyMinutesFmt = "Kuniga {min}–{max} {unit}",
        finishFailed = "Saqlab bo‘lmadi. Yana urinib ko‘ring.",
    )

    AppLanguage.TR -> OnboardingCopy(
        language = language,
        goalsTitle = "Kur’an ile ne yapmak istiyorsunuz?",
        goalsSubtitle = "Bir veya birkaçını seçin. Bunu istediğiniz zaman değiştirebilirsiniz.",
        goalReadTitle = "Okumak",
        goalReadHint = "Kur’an’ı sayfa sayfa, her gün biraz okumak",
        goalMeaningTitle = "Anlamak",
        goalMeaningHint = "Ayetlerin anlamını her gün biraz okumak",
        goalMemorizeTitle = "Ezberlemek",
        goalMemorizeHint = "Sureleri ezberlemek ve unutmamak",
        goalsNeedOne = "En az bir hedef seçin",
        measuresTitle = "Günde ne kadar?",
        measuresSubtitle = "Sürdürebileceğiniz küçük bir ölçü. İstediğiniz zaman değiştirebilirsiniz.",
        measureReadLabel = "Okumak",
        measureMeaningLabel = "Anlamak",
        measureMemorizeLabel = "Ezberlemek",
        measureLess = "Daha az",
        measureMore = "Daha çok",
        whatToLearnTitle = "Ne öğrenilecek",
        screenTitle = "Ekranınız hazır",
        screenSubtitle = "“Bugün” böyle görünecek.",
        screenSubtitleQuran = "“Kur’an” böyle görünecek.",
        screenSubtitleNoPreview = "Çubuk böyle görünecek.",
        screenTodayToggle = "“Bugün” sekmesini göster",
        screenFooter = "Kartlar ve sekmeler istediğiniz zaman değiştirilebilir.",
        startReadFromStart = "Fâtiha’dan başla",
        continueReadingFmt = "{place} yerinden devam et",
        startScroll = "Fâtiha’dan kaydır",
        next = "Devam",
        start = "Başla",
        stepOf = "Adım {n} / {total}",
        welcomeSubtitle = "Kur’an’ı her gün ezberleyin — azar azar ve unutmadan",
        chooseLanguage = "Dilinizi seçin",
        chooseLanguageHint = "Daha sonra Ayarlar'dan değiştirebilirsiniz.",
        textTitle = "Metin boyutu",
        textHint = "Okumaya uygun boyuta dokunun: yukarıdaki ayet hemen değişir. Daha sonra Ayarlar'dan değiştirebilirsiniz.",
        knownTitle = "Zaten neleri biliyorsunuz?",
        knownSubtitle = "Ezbere bildiğiniz sureleri işaretleyin. Onları yeniden öğrenmeyeceğiz, tekrar edeceğiz.",
        knownOther = "Diğer sureler",
        knownNone = "Şimdilik hiçbiri",
        knownCountFmt = "İşaretlenen: {count}",
        removeFmt = "Kaldır: {name}",
        presetTitle = "Ne öğrenelim?",
        presetSubtitle = "Kolayından başlayalım. Listeyi «Planım»dan değiştirebilirsiniz.",
        presetJuzAmma = "Amme cüzü (sondan)",
        presetJuzTabarak = "Tebâreke cüzü",
        presetFromStart = "Kur’an’ın başından",
        presetChoose = "Sure seç",
        presetStartFmt = "Başlangıç: {name} · {ayahs}",
        allKnownJuzAmma = "Amme cüzünün tamamını zaten biliyorsunuz",
        allKnownJuzTabarak = "Tebâreke cüzünün tamamını zaten biliyorsunuz",
        allKnownFromStart = "Kur’an’ın tamamını zaten biliyorsunuz",
        allKnownCustom = "Seçtiğiniz tüm sureleri zaten biliyorsunuz",
        customEmpty = "Sureleri öğreneceğiniz sırayla seçin",
        customOrderHint = "Sıra — seçtiğiniz gibi",
        forecastFmt = "≈ {span} · ≈ {date}",
        readyTitle = "Planınız hazır",
        readySubtitle = "İşte buradan başlıyoruz.",
        readyLessonFmt = "1. ders: {range} · {min}",
        readyKnownFmt = "Bildikleriniz: {count} — tekrar edeceğiz",
        readyForecastFmt = "{name}: ≈ {date} bitirirsiniz",
        readyStart = "İlk dersi başlat",
        readyPerDay = "Günde ayet", readyFewer = "Günde daha az ayet", readyMore = "Günde daha çok ayet",
        readyMinutesFmt = "Günde {min}–{max} {unit}",
        finishFailed = "Kaydedilemedi. Lütfen tekrar deneyin.",
    )
}
