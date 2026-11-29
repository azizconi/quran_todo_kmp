package tj.app.quran_todo.ui.i18n

import androidx.compose.runtime.Immutable
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.ui.lesson.LessonBlock

/**
 * Strings of the lesson screen in the five app languages (wording follows the glossary of
 * docs/redesign/ANDROID_REDESIGN.md, section 10). The recall component has its own [HifzCopy]. Texts with numbers or
 * names are patterns with `{n}`, `{m}`, `{a}`, `{b}`, `{name}`, `{what}`, `{date}` and `{ayahs}` placeholders, filled by
 * the functions below, so each language keeps its own word order and plural forms.
 */
@Immutable
data class LessonCopy(
    val language: AppLanguage,

    // Header
    val title: String,
    val back: String,
    val stepNew: String,
    val stepRecent: String,
    val stepOld: String,
    val minutesLeftFmt: String,
    val catchingUp: String,
    val stepProgressFmt: String,
    val stepDoneFmt: String,

    // The new passage
    val phaseListen: String,
    val phaseRead: String,
    val phaseRecall: String,
    val listenPlay: String,
    val listenPause: String,
    val listenReplay: String,
    val listenHintOnlyAyahsFmt: String,
    val readHint: String,
    val next: String,
    val listenSettings: String,
    val settingsTitle: String,
    val ayahRepeatsLabel: String,

    // A repetition
    val rangeOneFmt: String,
    val rangeManyFmt: String,
    val overdueFmt: String,
    val hardCountFmt: String,
    val listenFirst: String,
    val startRecall: String,

    // Leaving
    val exitTitle: String,
    val exitBody: String,
    val stay: String,
    val leave: String,

    // Empty states
    val noPlanTitle: String,
    val noPlanAction: String,
    val nothingTitle: String,
    val nothingBody: String,
    val planDoneTitle: String,
    val planDoneBody: String,
    val toHome: String,
    val saveFailed: String,
    /** A calm line when the recitation cannot be played (not downloaded, no network): read the text, the lesson goes on. */
    val audioUnavailable: String,

    // Summary
    val summaryTitle: String,
    val summaryCaption: String,
    val streakFmt: String,
    val forecastFinishFmt: String,
    val forecastBehindFmt: String,
    val planFinished: String,
    val tomorrowFmt: String,
    val tomorrowNothing: String,
    val tomorrowAnd: String,
    val tomorrowNewFmt: String,
    val repetitionOne: String,
    val repetitionFew: String,
    val repetitionMany: String,

    // UX26-D: the session in plain words
    /** The minutes of the block in the subtitle of the bar: "≈6 min" (`{n}` the minutes). */
    private val barMinutesFmt: String,
    /** The subtitle of the bar when another block follows: "≈6 min · then Old" (`{time}` the minutes text, `{block}` the next block). */
    private val barNextFmt: String,
    /** "Listen to the ayah and repeat after the reciter": the hint of "Listen". */
    val listenStepHint: String,
    /** "Recite from memory, the text is hidden": the hint of "Recall". */
    val recallStepHint: String,
    /** The label over the last ayahs of the previous passage: "Link with the last lesson". */
    val linkTitle: String,
    val menuTranslation: String,
    val menuHowItWorks: String,
    val menuLabel: String,
    val close: String,
    val done: String,
    val allDone: String,
    /** The hint of "Recite aloud" for a person without the subscription: said before they start, never after. */
    val voiceFreePerDay: String,
    val voiceUsedUp: String,
    /** The step row, for screen readers: "Steps of the new passage". */
    val stepsLabel: String,
    private val tomorrowReview: String,
) {
    fun minutesLeft(minutes: Int): String = minutesLeftFmt.fill("n" to minutes)

    fun stepProgress(done: Int, total: Int): String = stepProgressFmt.fill("a" to done, "b" to total)

    /** Spoken form of a step of the header: "Recent: 2 of 5". */
    fun stepDescription(name: String, done: Int, total: Int): String =
        stepDoneFmt.fill("name" to name, "a" to done, "b" to total)

    /** "Every ayah ×3": the line of the listening settings (there is no pass over the whole passage). */
    fun listenHint(ayahRepeats: Int): String = listenHintOnlyAyahsFmt.fill("n" to ayahRepeats)

    /** "New", "Recent", "Old" in the language of the app. */
    fun blockName(block: LessonBlock): String = when (block) {
        LessonBlock.New -> stepNew
        LessonBlock.Recent -> stepRecent
        LessonBlock.Old -> stepOld
    }

    /** "Ayah 3" or "Ayahs 6–10". */
    fun range(start: Int, end: Int): String =
        if (start == end) rangeOneFmt.fill("a" to start) else rangeManyFmt.fill("a" to start, "b" to end)

    fun overdue(days: Int): String = overdueFmt.fill("n" to days)

    fun hardCount(count: Int): String = hardCountFmt.fill("n" to count)

    fun ayahCount(count: Int): String = readerCopy(language).ayahCount(count)

    /** "5 days in a row": the day counts when its smallest block is done. */
    fun streak(days: Int): String = streakFmt.fill("n" to daysWord(days))

    /** "≈6 min" or, when another block follows, "≈6 min · then Old" (the subtitle of the bar of the lesson; no "step x of y"). */
    fun barSubtitle(minutes: Int, nextBlock: LessonBlock?): String {
        val time = barMinutesFmt.fill("n" to minutes)
        return if (nextBlock == null) time else barNextFmt.fill("time" to time, "block" to blockName(nextBlock))
    }

    private fun daysWord(n: Int): String = when (language) {
        AppLanguage.RU -> "$n ${russianPlural(n, "день", "дня", "дней")}"
        AppLanguage.EN -> "$n ${if (n == 1) "day" else "days"}"
        AppLanguage.TG -> "$n рӯз"
        AppLanguage.UZ -> "$n kun"
        AppLanguage.TR -> "$n gün"
    }

    fun forecastFinish(date: String): String = forecastFinishFmt.fill("date" to date)

    fun forecastBehind(ayahs: Int): String = forecastBehindFmt.fill("ayahs" to ayahCount(ayahs))

    /** "Repetition", "3 repetitions" with the plural forms of the language. */
    fun repetitions(count: Int): String {
        val pattern = when (language) {
            AppLanguage.RU -> {
                val mod10 = count % 10
                val mod100 = count % 100
                when {
                    mod10 == 1 && mod100 != 11 -> repetitionOne
                    mod10 in 2..4 && mod100 !in 12..14 -> repetitionFew
                    else -> repetitionMany
                }
            }
            AppLanguage.EN -> if (count == 1) repetitionOne else repetitionMany
            else -> repetitionMany
        }
        return pattern.fill("n" to count)
    }

    /**
     * "Tomorrow: New · An-Naba 6–10" (UX26-D: no counts of repetitions). [newRange] is "An-Naba 6–10" (null when no new passage is
     * planned); with nothing new but reviews due the line says "Tomorrow: review"; [dueCount] only tells whether there are any.
     */
    fun tomorrow(newRange: String?, dueCount: Int): String = when {
        newRange != null -> tomorrowFmt.fill("what" to tomorrowNewFmt.fill("name" to newRange))
        dueCount > 0 -> tomorrowFmt.fill("what" to tomorrowReview)
        else -> tomorrowNothing
    }
}

private fun String.fill(vararg values: Pair<String, Any>): String {
    var result = this
    values.forEach { (key, value) -> result = result.replace("{$key}", value.toString()) }
    return result
}

fun lessonCopy(language: AppLanguage): LessonCopy = when (language) {
    AppLanguage.RU -> LessonCopy(
        language = language,
        title = "Урок дня", back = "Назад", stepNew = "Новое", stepRecent = "Недавнее", stepOld = "Повторение",
        minutesLeftFmt = "Осталось ≈ {n} мин",
        catchingUp = "Догоняем: часть повторений перенесена на следующие дни",
        stepProgressFmt = "{a} из {b}", stepDoneFmt = "{name}: {a} из {b}",
        phaseListen = "Слушать", phaseRead = "Читать", phaseRecall = "Вспомнить",
        listenPlay = "Слушать", listenPause = "Пауза", listenReplay = "Сначала",
        listenHintOnlyAyahsFmt = "Каждый аят ×{n}",
        readHint = "Нажмите на аят, чтобы послушать его", next = "Дальше",
        listenSettings = "Настройки прослушивания", settingsTitle = "Настройки урока",
        ayahRepeatsLabel = "Повторов каждого аята",
        rangeOneFmt = "Аят {a}", rangeManyFmt = "Аяты {a}–{b}",
        overdueFmt = "Просрочено на {n} дн.", hardCountFmt = "Трудных аятов: {n}",
        listenFirst = "Послушать сначала", startRecall = "Вспомнить",
        exitTitle = "Выйти из урока?",
        exitBody = "Сделанное сохранено. Урок продолжится с первого невыполненного отрывка.",
        stay = "Остаться", leave = "Выйти",
        noPlanTitle = "Составьте план, и здесь появится урок", noPlanAction = "Составить план",
        nothingTitle = "На сегодня заданий нет", nothingBody = "Загляните завтра — урок появится сам.",
        planDoneTitle = "План выполнен",
        planDoneBody = "Все суры плана пройдены. Повторения вернутся по расписанию.",
        toHome = "На главную", saveFailed = "Не удалось сохранить результат",
        audioUnavailable = "Звук сейчас недоступен. Читайте по тексту, урок продолжается",
        summaryTitle = "Урок выполнен", summaryCaption = "На сегодня всё. Хорошая работа!",
        streakFmt = "{n} подряд", forecastFinishFmt = "План закончите ≈ {date}",
        forecastBehindFmt = "Отстаёте от срока: {ayahs}", planFinished = "План выполнен",
        tomorrowFmt = "Завтра: {what}", tomorrowNothing = "До завтра", tomorrowAnd = "и",
        tomorrowNewFmt = "Новое · {name}",
        repetitionOne = "{n} повторение", repetitionFew = "{n} повторения", repetitionMany = "{n} повторений",
        barMinutesFmt = "≈{n} мин", barNextFmt = "{time} · потом {block}",
        listenStepHint = "Слушайте аят и повторяйте за чтецом",
        recallStepHint = "Прочитайте вслух по памяти и отметьте сами",
        linkTitle = "Связка с прошлым уроком", menuTranslation = "Перевод", menuHowItWorks = "Как устроен урок",
        menuLabel = "Меню урока", close = "Закрыть", done = "Готово", allDone = "На сегодня всё",
        voiceFreePerDay = "Сегодня одна проверка — без подписки",
        voiceUsedUp = "Проверка голосом — завтра снова",
        stepsLabel = "Шаги нового: слушать, читать, вспомнить",
        tomorrowReview = "повторение",
    )
    AppLanguage.EN -> LessonCopy(
        language = language,
        title = "Today's lesson", back = "Back", stepNew = "New", stepRecent = "Recent", stepOld = "Review",
        minutesLeftFmt = "≈ {n} min left",
        catchingUp = "Catching up: some reviews were moved to the next days",
        stepProgressFmt = "{a} of {b}", stepDoneFmt = "{name}: {a} of {b}",
        phaseListen = "Listen", phaseRead = "Read", phaseRecall = "Recall",
        listenPlay = "Listen", listenPause = "Pause", listenReplay = "Restart",
        listenHintOnlyAyahsFmt = "Every ayah ×{n}",
        readHint = "Tap an ayah to hear it", next = "Next",
        listenSettings = "Listening settings", settingsTitle = "Lesson settings",
        ayahRepeatsLabel = "Repeats of every ayah",
        rangeOneFmt = "Ayah {a}", rangeManyFmt = "Ayahs {a}–{b}",
        overdueFmt = "{n} d overdue", hardCountFmt = "Hard ayahs: {n}",
        listenFirst = "Listen first", startRecall = "Recall",
        exitTitle = "Leave the lesson?",
        exitBody = "What you did is saved. The lesson goes on from the first passage that is not done.",
        stay = "Stay", leave = "Leave",
        noPlanTitle = "Make a plan and your lesson will appear here", noPlanAction = "Make a plan",
        nothingTitle = "Nothing to do today", nothingBody = "Come back tomorrow — the lesson will be here.",
        planDoneTitle = "Plan complete",
        planDoneBody = "Every surah of the plan is covered. Reviews will come back on schedule.",
        toHome = "To home", saveFailed = "Couldn't save the result",
        audioUnavailable = "No sound right now. Read the text, the lesson goes on",
        summaryTitle = "Lesson complete", summaryCaption = "That's all for today. Well done!",
        streakFmt = "{n} in a row", forecastFinishFmt = "You will finish the plan ≈ {date}",
        forecastBehindFmt = "Behind schedule: {ayahs}", planFinished = "Plan complete",
        tomorrowFmt = "Tomorrow: {what}", tomorrowNothing = "See you tomorrow", tomorrowAnd = "and",
        tomorrowNewFmt = "New · {name}",
        repetitionOne = "{n} review", repetitionFew = "{n} reviews", repetitionMany = "{n} reviews",
        barMinutesFmt = "≈{n} min", barNextFmt = "{time} · then {block}",
        listenStepHint = "Listen to the ayah and repeat after the reciter",
        recallStepHint = "Recite aloud from memory and mark yourself",
        linkTitle = "Link with the last lesson", menuTranslation = "Translation", menuHowItWorks = "How the lesson works",
        menuLabel = "Lesson menu", close = "Close", done = "Done", allDone = "That's all for today",
        voiceFreePerDay = "One check today — no subscription",
        voiceUsedUp = "Voice check: again tomorrow",
        stepsLabel = "Steps of the new passage: listen, read, recall",
        tomorrowReview = "review",
    )
    AppLanguage.TG -> LessonCopy(
        language = language,
        title = "Дарси рӯз", back = "Бозгашт", stepNew = "Нав", stepRecent = "Нав ёдгирифта", stepOld = "Такрор",
        minutesLeftFmt = "Боқӣ ≈ {n} дақ",
        catchingUp = "Ҷуброн мекунем: як қисми такрорҳо ба рӯзҳои оянда гузошта шуд",
        stepProgressFmt = "{a} аз {b}", stepDoneFmt = "{name}: {a} аз {b}",
        phaseListen = "Гӯш кунед", phaseRead = "Бихонед", phaseRecall = "Ба ёд оред",
        listenPlay = "Гӯш кардан", listenPause = "Таваққуф", listenReplay = "Аз аввал",
        listenHintOnlyAyahsFmt = "Ҳар оят ×{n}",
        readHint = "Барои шунидан ба оят зер кунед", next = "Давом",
        listenSettings = "Танзимоти гӯш кардан", settingsTitle = "Танзимоти дарс",
        ayahRepeatsLabel = "Такрори ҳар оят",
        rangeOneFmt = "Оят {a}", rangeManyFmt = "Оятҳои {a}–{b}",
        overdueFmt = "{n} рӯз дер шудааст", hardCountFmt = "Оятҳои душвор: {n}",
        listenFirst = "Аввал гӯш кардан", startRecall = "Ба ёд овардан",
        exitTitle = "Аз дарс мебароед?",
        exitBody = "Ҳар чи анҷом ёфт, захира шуд. Дарс аз аввалин порчаи анҷомнаёфта давом меёбад.",
        stay = "Мондан", leave = "Баромадан",
        noPlanTitle = "Нақша созед, ва дарс дар ин ҷо пайдо мешавад", noPlanAction = "Сохтани нақша",
        nothingTitle = "Имрӯз вазифа нест", nothingBody = "Фардо боз оед — дарс худаш пайдо мешавад.",
        planDoneTitle = "Нақша иҷро шуд",
        planDoneBody = "Ҳамаи сураҳои нақша гузашта шуданд. Такрорҳо аз рӯи нақша бармегарданд.",
        toHome = "Ба саҳифаи асосӣ", saveFailed = "Натиҷаро захира кардан муяссар нашуд",
        audioUnavailable = "Ҳоло садо нест. Аз рӯи матн хонед, дарс давом мекунад",
        summaryTitle = "Дарс анҷом ёфт", summaryCaption = "Барои имрӯз ҳамин қадар. Офарин!",
        streakFmt = "{n} пай дар пай", forecastFinishFmt = "Нақшаро тақрибан {date} анҷом медиҳед",
        forecastBehindFmt = "Аз мӯҳлат қафо мондаед: {ayahs}", planFinished = "Нақша иҷро шуд",
        tomorrowFmt = "Фардо: {what}", tomorrowNothing = "То фардо", tomorrowAnd = "ва",
        tomorrowNewFmt = "Нав · {name}",
        repetitionOne = "{n} такрор", repetitionFew = "{n} такрор", repetitionMany = "{n} такрор",
        barMinutesFmt = "≈{n} дақ", barNextFmt = "{time} · баъд {block}",
        listenStepHint = "Оятро гӯш кунед ва аз паси қорӣ такрор кунед",
        recallStepHint = "Аз ёд бо овоз хонед ва худатон қайд кунед",
        linkTitle = "Пайвастшавӣ бо дарси гузашта", menuTranslation = "Тарҷума", menuHowItWorks = "Дарс чӣ тавр кор мекунад",
        menuLabel = "Менюи дарс", close = "Пӯшидан", done = "Анҷом", allDone = "Барои имрӯз ҳамин қадар",
        voiceFreePerDay = "Имрӯз як санҷиш — бе обуна",
        voiceUsedUp = "Санҷиши овозӣ — фардо боз",
        stepsLabel = "Қадамҳои порчаи нав: гӯш кардан, хондан, ба ёд овардан",
        tomorrowReview = "такрор",
    )
    AppLanguage.UZ -> LessonCopy(
        language = language,
        title = "Kun darsi", back = "Orqaga", stepNew = "Yangi", stepRecent = "Yaqinda", stepOld = "Takror",
        minutesLeftFmt = "Qoldi ≈ {n} daq",
        catchingUp = "Yetib olyapmiz: ba’zi takrorlar keyingi kunlarga ko‘chirildi",
        stepProgressFmt = "{a} / {b}", stepDoneFmt = "{name}: {a} / {b}",
        phaseListen = "Tinglang", phaseRead = "O‘qing", phaseRecall = "Eslang",
        listenPlay = "Tinglash", listenPause = "Pauza", listenReplay = "Boshidan",
        listenHintOnlyAyahsFmt = "Har bir oyat ×{n}",
        readHint = "Eshitish uchun oyatni bosing", next = "Keyingi",
        listenSettings = "Tinglash sozlamalari", settingsTitle = "Dars sozlamalari",
        ayahRepeatsLabel = "Har bir oyat takrori",
        rangeOneFmt = "{a}-oyat", rangeManyFmt = "{a}–{b}-oyatlar",
        overdueFmt = "{n} kunga kechikkan", hardCountFmt = "Qiyin oyatlar: {n}",
        listenFirst = "Avval tinglash", startRecall = "Eslab aytish",
        exitTitle = "Darsdan chiqasizmi?",
        exitBody = "Bajarilgani saqlandi. Dars bajarilmagan birinchi parchadan davom etadi.",
        stay = "Qolish", leave = "Chiqish",
        noPlanTitle = "Reja tuzing, dars shu yerda paydo bo‘ladi", noPlanAction = "Reja tuzish",
        nothingTitle = "Bugun vazifa yo‘q", nothingBody = "Ertaga qaytib keling — dars o‘zi paydo bo‘ladi.",
        planDoneTitle = "Reja bajarildi",
        planDoneBody = "Rejadagi barcha suralar o‘tildi. Takrorlar jadval bo‘yicha qaytadi.",
        toHome = "Bosh sahifaga", saveFailed = "Natijani saqlab bo‘lmadi",
        audioUnavailable = "Hozir ovoz yo‘q. Matndan o‘qing, dars davom etadi",
        summaryTitle = "Dars tugadi", summaryCaption = "Bugunga shu. Barakalla!",
        streakFmt = "{n} ketma-ket", forecastFinishFmt = "Rejani taxminan {date} tugatasiz",
        forecastBehindFmt = "Muddatdan orqadasiz: {ayahs}", planFinished = "Reja bajarildi",
        tomorrowFmt = "Ertaga: {what}", tomorrowNothing = "Ertagacha", tomorrowAnd = "va",
        tomorrowNewFmt = "Yangi · {name}",
        repetitionOne = "{n} ta takror", repetitionFew = "{n} ta takror", repetitionMany = "{n} ta takror",
        barMinutesFmt = "≈{n} daq", barNextFmt = "{time} · keyin {block}",
        listenStepHint = "Oyatni tinglang va qori ortidan takrorlang",
        recallStepHint = "Yoddan ovoz chiqarib o‘qing va o‘zingiz belgilang",
        linkTitle = "O‘tgan dars bilan bog‘lanish", menuTranslation = "Tarjima", menuHowItWorks = "Dars qanday ishlaydi",
        menuLabel = "Dars menyusi", close = "Yopish", done = "Tayyor", allDone = "Bugunga shu",
        voiceFreePerDay = "Bugun bitta tekshiruv — obunasiz",
        voiceUsedUp = "Ovozli tekshiruv — ertaga yana",
        stepsLabel = "Yangi parcha qadamlari: tinglash, o‘qish, eslash",
        tomorrowReview = "takror",
    )
    AppLanguage.TR -> LessonCopy(
        language = language,
        title = "Günün dersi", back = "Geri", stepNew = "Yeni", stepRecent = "Yakın zamanda", stepOld = "Tekrar",
        minutesLeftFmt = "Kalan ≈ {n} dk",
        catchingUp = "Telafi ediyoruz: bazı tekrarlar sonraki günlere ertelendi",
        stepProgressFmt = "{a} / {b}", stepDoneFmt = "{name}: {a} / {b}",
        phaseListen = "Dinleyin", phaseRead = "Okuyun", phaseRecall = "Hatırlayın",
        listenPlay = "Dinle", listenPause = "Duraklat", listenReplay = "Baştan",
        listenHintOnlyAyahsFmt = "Her ayet ×{n}",
        readHint = "Dinlemek için ayete dokunun", next = "İleri",
        listenSettings = "Dinleme ayarları", settingsTitle = "Ders ayarları",
        ayahRepeatsLabel = "Her ayetin tekrarı",
        rangeOneFmt = "{a}. ayet", rangeManyFmt = "{a}–{b}. ayetler",
        overdueFmt = "{n} gün gecikti", hardCountFmt = "Zor ayetler: {n}",
        listenFirst = "Önce dinle", startRecall = "Hatırlayın",
        exitTitle = "Dersten çıkılsın mı?",
        exitBody = "Yaptıklarınız kaydedildi. Ders, tamamlanmamış ilk bölümden devam eder.",
        stay = "Kal", leave = "Çık",
        noPlanTitle = "Bir plan yapın, ders burada görünsün", noPlanAction = "Plan yap",
        nothingTitle = "Bugün yapılacak bir şey yok", nothingBody = "Yarın tekrar gelin — ders kendiliğinden çıkar.",
        planDoneTitle = "Plan tamamlandı",
        planDoneBody = "Plandaki tüm sureler geçildi. Tekrarlar programa göre geri gelir.",
        toHome = "Ana sayfaya", saveFailed = "Sonuç kaydedilemedi",
        audioUnavailable = "Şu an ses yok. Metinden okuyun, ders devam eder",
        summaryTitle = "Ders tamamlandı", summaryCaption = "Bugünlük bu kadar. Tebrikler!",
        streakFmt = "üst üste {n}", forecastFinishFmt = "Planı yaklaşık {date} bitireceksiniz",
        forecastBehindFmt = "Süreden geridesiniz: {ayahs}", planFinished = "Plan tamamlandı",
        tomorrowFmt = "Yarın: {what}", tomorrowNothing = "Yarına kadar", tomorrowAnd = "ve",
        tomorrowNewFmt = "Yeni · {name}",
        repetitionOne = "{n} tekrar", repetitionFew = "{n} tekrar", repetitionMany = "{n} tekrar",
        barMinutesFmt = "≈{n} dk", barNextFmt = "{time} · sonra {block}",
        listenStepHint = "Ayeti dinleyin ve kâriyi tekrar edin",
        recallStepHint = "Ezberden sesli okuyun ve kendiniz işaretleyin",
        linkTitle = "Önceki dersle bağlantı", menuTranslation = "Çeviri", menuHowItWorks = "Ders nasıl işler",
        menuLabel = "Ders menüsü", close = "Kapat", done = "Bitti", allDone = "Bugünlük bu kadar",
        voiceFreePerDay = "Bugün bir kontrol — abonelik olmadan",
        voiceUsedUp = "Sesli kontrol — yarın tekrar",
        stepsLabel = "Yeni bölümün adımları: dinlemek, okumak, hatırlamak",
        tomorrowReview = "tekrar",
    )
}
