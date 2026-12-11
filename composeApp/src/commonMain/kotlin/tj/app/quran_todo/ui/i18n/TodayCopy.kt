package tj.app.quran_todo.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.khatm.HijriDate
import tj.app.quran_todo.ui.onboarding.OnboardingPlanMath
import tj.app.quran_todo.ui.today.Goal
import tj.app.quran_todo.ui.today.GoalRingUi
import tj.app.quran_todo.ui.today.HorizonPhase
import tj.app.quran_todo.ui.today.RingState
import tj.app.quran_todo.ui.today.TodayCardId

/**
 * Strings of the Today tab (phase 2): the title and the date line, the cards and the goal rings, the edit mode and the empty state,
 * the one-time tip, "My goals", the strip of the Quran tab and the "What's new" line about the three tabs, in ru, en, tg, uz and tr.
 * Each string keeps its five translations on one line, in that order: `t(ru, en, tg, uz, tr)`. Plurals of Russian go through
 * [russianPlural]; the other languages do not change the noun after a number.
 */
@Immutable
class TodayCopy(val language: AppLanguage) {
    private fun t(ru: String, en: String, tg: String, uz: String, tr: String): String = when (language) {
        AppLanguage.RU -> ru
        AppLanguage.EN -> en
        AppLanguage.TG -> tg
        AppLanguage.UZ -> uz
        AppLanguage.TR -> tr
    }

    private fun String.fill(vararg values: Pair<String, Any>): String =
        values.fold(this) { text, (key, value) -> text.replace("{$key}", value.toString()) }

    // -- title and date ------------------------------------------------------------------------------------------------

    val title: String get() = t("Сегодня", "Today", "Имрӯз", "Bugun", "Bugün")

    /** [weekday] is 0 for Monday up to 6 for Sunday. */
    fun weekdayName(weekday: Int): String {
        val names = when (language) {
            AppLanguage.RU -> listOf("Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье")
            AppLanguage.EN -> listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
            AppLanguage.TG -> listOf("Душанбе", "Сешанбе", "Чоршанбе", "Панҷшанбе", "Ҷумъа", "Шанбе", "Якшанбе")
            AppLanguage.UZ -> listOf("Dushanba", "Seshanba", "Chorshanba", "Payshanba", "Juma", "Shanba", "Yakshanba")
            AppLanguage.TR -> listOf("Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi", "Pazar")
        }
        return names[((weekday % 7) + 7) % 7]
    }

    /** The name of the Hijri [month] (1..12) as it stands after a day number ("7 jumada al-akhirah"). */
    fun hijriMonthName(month: Int): String {
        val names = when (language) {
            AppLanguage.RU -> listOf(
                "мухаррама", "сафара", "раби-уль-авваля", "раби-уль-ахира", "джумада-уль-уля", "джумада-ль-ахира",
                "раджаба", "шаабана", "рамадана", "шаввала", "зуль-каада", "зуль-хиджжи",
            )
            AppLanguage.EN -> listOf(
                "Muharram", "Safar", "Rabi al-Awwal", "Rabi al-Thani", "Jumada al-Ula", "Jumada al-Akhirah",
                "Rajab", "Shaban", "Ramadan", "Shawwal", "Dhul Qadah", "Dhul Hijjah",
            )
            AppLanguage.TG -> listOf(
                "Муҳаррам", "Сафар", "Рабеъ-ул-аввал", "Рабеъ-ус-сонӣ", "Ҷумоди-ул-аввал", "Ҷумоди-ус-сонӣ",
                "Раҷаб", "Шабон", "Рамазон", "Шаввол", "Зулқаъда", "Зулҳиҷҷа",
            )
            AppLanguage.UZ -> listOf(
                "Muharram", "Safar", "Rabiul-avval", "Rabiul-oxir", "Jumodul-avval", "Jumodul-oxir",
                "Rajab", "Sha‘bon", "Ramazon", "Shavvol", "Zulqa‘da", "Zulhijja",
            )
            AppLanguage.TR -> listOf(
                "Muharrem", "Safer", "Rebiülevvel", "Rebiülahir", "Cemaziyelevvel", "Cemaziyelahir",
                "Recep", "Şaban", "Ramazan", "Şevval", "Zilkade", "Zilhicce",
            )
        }
        return names[(month - 1).coerceIn(0, 11)]
    }

    /** "Friday · 7 jumada al-akhirah": the line under the title. */
    fun dateLine(weekday: Int, hijri: HijriDate): String = "${weekdayName(weekday)} · ${hijri.day} ${hijriMonthName(hijri.month)}"

    fun horizonDescription(phase: HorizonPhase): String = when (phase) {
        HorizonPhase.DAWN -> t("Рассвет", "Dawn", "Субҳ", "Tong", "Şafak")
        HorizonPhase.DAY -> t("День", "Day", "Рӯз", "Kun", "Gündüz")
        HorizonPhase.SUNSET -> t("Закат", "Sunset", "Ғуруб", "Shom", "Gün batımı")
        HorizonPhase.NIGHT -> t("Ночь", "Night", "Шаб", "Tun", "Gece")
    }

    // -- cards ---------------------------------------------------------------------------------------------------------

    fun cardTitle(card: TodayCardId): String = when (card) {
        TodayCardId.CONTINUE -> t("Продолжить чтение", "Continue reading", "Давоми хониш", "O‘qishni davom ettirish", "Okumaya devam et")
        TodayCardId.KHATM -> t("Хатм", "Khatm", "Хатм", "Xatm", "Hatim")
        TodayCardId.MEANING_FEED -> t("Листать смыслы", "Browse the meanings", "Варақ задани маъноҳо", "Ma’nolarni varaqlash", "Anlamlara göz at")
        TodayCardId.DAY_AYAH -> t("Аят дня", "Ayah of the day", "Ояти рӯз", "Kun oyati", "Günün ayeti")
        TodayCardId.LESSON -> t("Урок на сегодня", "Today’s lesson", "Дарси имрӯза", "Bugungi dars", "Bugünün dersi")
        TodayCardId.PLAN -> t("Мой план", "My plan", "Нақшаи ман", "Mening rejam", "Planım")
        TodayCardId.REVIEW -> t("Повторение", "Review", "Такрор", "Takrorlash", "Tekrar")
        TodayCardId.PROGRESS -> t("Прогресс", "Progress", "Пешрафт", "Natija", "İlerleme")
        TodayCardId.NOTES -> t("Последние заметки", "Recent notes", "Қайдҳои охирин", "So‘nggi qaydlar", "Son notlar")
        TodayCardId.MY_SURAHS -> t("Мои суры", "My surahs", "Сураҳои ман", "Mening suralarim", "Surelerim")
        TodayCardId.LISTEN -> t("Слушать", "Listen", "Гӯш кардан", "Tinglash", "Dinle")
    }

    /** One line about the card, for the "Add a card" sheet. */
    fun cardHint(card: TodayCardId): String = when (card) {
        TodayCardId.CONTINUE -> t("С того места, где вы остановились", "From where you stopped", "Аз ҷое, ки истодаед", "To‘xtagan joyingizdan", "Kaldığınız yerden")
        TodayCardId.KHATM -> t("Кольцо чтения всего Корана", "The ring of reading the whole Quran", "Ҳалқаи хондани тамоми Қуръон", "Butun Qur’on o‘qish halqasi", "Tüm Kur’an okuma halkası")
        TodayCardId.MEANING_FEED -> t("Один аят на экран, смысл первым", "One ayah per screen, meaning first", "Як оят дар як экран, аввал маъно", "Har ekranda bitta oyat, avval ma’no", "Her ekranda bir ayet, önce anlam")
        TodayCardId.DAY_AYAH -> t("Аят со смыслом и тафсиром", "An ayah with meaning and tafsir", "Як оят дар як рӯз бо маъно ва тафсир", "Kuniga bitta oyat, ma’no va tafsir bilan", "Günde bir ayet, anlam ve tefsirle")
        TodayCardId.LESSON -> t("Новое, недавнее и повторение на сегодня", "New, recent and review for today", "Нав, наздик ва такрор барои имрӯз", "Bugun uchun yangi, yaqin va takror", "Bugün için yeni, yakın ve tekrar")
        TodayCardId.PLAN -> t("Что учим, в каком порядке и в каком темпе", "What you learn, in which order and at what pace", "Чӣ меомӯзед, бо кадом тартиб ва суръат", "Nima o‘rganiladi, qaysi tartib va sur’atda", "Ne öğrenilir, hangi sırayla ve hangi hızla")
        TodayCardId.REVIEW -> t("Повторить выученное", "Repeat what you have memorized", "Такрори ёдгирифта", "Yodlanganni takrorlash", "Ezberlenenleri tekrar")
        TodayCardId.PROGRESS -> t("Неделя и карта сур", "The week and the map of surahs", "Ҳафта ва харитаи сураҳо", "Hafta va suralar xaritasi", "Hafta ve sure haritası")
        TodayCardId.NOTES -> t("Ваши мысли об аятах", "Your thoughts on ayahs", "Қайдҳои шумо ба оятҳо", "Oyatlarga yozgan qaydlaringiz", "Ayetlere notlarınız")
        TodayCardId.MY_SURAHS -> t("Учу и выучено", "Learning and learned", "Сураҳое, ки меомӯзед ва омӯхтаед", "O‘rganayotgan va o‘rgangan suralaringiz", "Öğrendiğiniz ve öğrenmekte olduğunuz sureler")
        TodayCardId.LISTEN -> t("Продолжить с места, где остановились", "Continue from where you stopped", "Гӯш кардан аз ҷое, ки истодаед", "To‘xtagan joyingizdan tinglash", "Kaldığınız yerden dinleyin")
    }

    /** The line of the "Continue reading" card before anything was read. */
    val continueFresh: String get() = t("Начните с суры «Аль-Фатиха»", "Start with Al-Fatihah", "Аз сураи «Фотиҳа» оғоз кунед", "Fotiha surasidan boshlang", "Fâtiha suresiyle başlayın")

    /** "5 ayahs for today" on the card "Browse the meanings". */
    fun meaningToday(count: Int): String = when (language) {
        AppLanguage.RU -> "$count " + russianPlural(count, "аят", "аята", "аятов") + " на сегодня"
        AppLanguage.EN -> if (count == 1) "1 ayah for today" else "$count ayahs for today"
        AppLanguage.TG -> "$count оят барои имрӯз"
        AppLanguage.UZ -> "Bugun uchun $count ta oyat"
        AppLanguage.TR -> "Bugün için $count ayet"
    }

    // -- phase 4: the paths of the goals -----------------------------------------------------------------------------------

    private fun span(days: Int): String = onboardingCopy(language).span(OnboardingPlanMath.paceSpan(days))

    /** The line under a Read goal with a reading plan: "Left 120 p., ≈ 2 months". */
    fun pathKhatm(pagesLeft: Int, daysLeft: Int): String = t(
        "Осталось $pagesLeft стр., ≈ ${span(daysLeft)}",
        "$pagesLeft pages left, ≈ ${span(daysLeft)}",
        "$pagesLeft саҳ. монд, ≈ ${span(daysLeft)}",
        "$pagesLeft bet qoldi, ≈ ${span(daysLeft)}",
        "$pagesLeft sayfa kaldı, ≈ ${span(daysLeft)}",
    )

    /** The line under a Read goal without a plan: "The whole Quran ≈ 10 months at 2 p. a day". */
    fun pathWholeQuran(daysAtPace: Int, pagesPerDay: Int): String = t(
        "Весь Коран ≈ ${span(daysAtPace)} при $pagesPerDay стр. в день",
        "The whole Quran ≈ ${span(daysAtPace)} at $pagesPerDay p. a day",
        "Тамоми Қуръон ≈ ${span(daysAtPace)} бо $pagesPerDay саҳ. дар як рӯз",
        "Butun Qur’on ≈ ${span(daysAtPace)}, kuniga $pagesPerDay bet",
        "Tüm Kur’an ≈ ${span(daysAtPace)}, günde $pagesPerDay sayfa",
    )

    /** The link next to it: opens the reading plan to make one. */
    val pathMakeKhatm: String get() = t("Составить хатм", "Make a khatm plan", "Нақшаи хатм созед", "Xatm rejasini tuzing", "Hatim planı yap")

    /** "Meaning of the whole Quran: 3 %". */
    fun pathMeaning(percent: Int): String = t(
        "Смысл всего Корана: $percent %",
        "Meaning of the whole Quran: $percent%",
        "Маънои тамоми Қуръон: $percent%",
        "Butun Qur’on ma’nosi: $percent%",
        "Tüm Kur’an’ın anlamı: %$percent",
    )

    /** "41 of 564 ayahs · by 14 March"; [date] is the formatted finish day, null when the plan does not end. */
    fun pathMemorize(covered: Int, total: Int, date: String?): String {
        val share = ayahShareLabel(covered, total, language)
        return if (date == null) share else share + t(" · к $date", " · by $date", " · то $date", " · $date gacha", " · $date’e kadar")
    }

    /** The line of Memorize without a plan. */
    val pathNoPlan: String get() = t("Плана пока нет", "No plan yet", "Ҳоло нақша нест", "Reja hali yo‘q", "Henüz plan yok")

    // -- phase 4: the measure of the day ------------------------------------------------------------------------------------

    /** "Read: 2 p.", "Understand: 5 ayahs", "Memorize: 6 min": the name of the goal and its measure, one pattern for all three (the value is what the person set, so no "≈"). */
    fun measureLine(goal: Goal, value: Int): String = goalName(goal) + ": " + when (goal) {
        Goal.READ -> t("$value стр.", "$value p.", "$value саҳ.", "$value bet", "$value sayfa")
        Goal.MEANING -> ayahCountLabel(value, language)
        Goal.MEMORIZE -> minutesShort(value)
    }

    val measureLess: String get() = t("Меньше", "Less", "Камтар", "Kamroq", "Daha az")
    val measureMore: String get() = t("Больше", "More", "Бештар", "Ko‘proq", "Daha çok")

    /** The spoken label of a stepper button: "Less: Read, 2 p." */
    fun stepperDescription(up: Boolean, goal: Goal, value: Int): String = (if (up) measureMore else measureLess) + ": " + measureLine(goal, value)

    /** "≈ 5 new ayahs a day": what the minutes of the lesson give. */
    fun newPerDay(perDay: Int): String = when (language) {
        AppLanguage.RU -> "≈ $perDay " + russianPlural(perDay, "новый аят", "новых аята", "новых аятов") + " в день"
        AppLanguage.EN -> "≈ $perDay new ${if (perDay == 1) "ayah" else "ayahs"} a day"
        AppLanguage.TG -> "≈ $perDay оятҳои нав дар як рӯз"
        AppLanguage.UZ -> "≈ kuniga $perDay ta yangi oyat"
        AppLanguage.TR -> "≈ günde $perDay yeni ayet"
    }

    /** The line of a plan with a target date (no stepper): "By date: 4 ayahs a day". */
    fun byDatePerDay(perDay: Int): String = when (language) {
        AppLanguage.RU -> "По дате: ${ayahCountLabel(perDay, language)} в день"
        AppLanguage.EN -> "By date: ${ayahCountLabel(perDay, language)} a day"
        AppLanguage.TG -> "Аз рӯи сана: ${ayahCountLabel(perDay, language)} дар як рӯз"
        AppLanguage.UZ -> "Sana bo‘yicha: kuniga ${ayahCountLabel(perDay, language)}"
        AppLanguage.TR -> "Tarihe göre: günde ${ayahCountLabel(perDay, language)}"
    }

    /** The link after it: opens "My plan". */
    val changePlanLink: String get() = t("Изменить план", "Change the plan", "Нақшаро тағйир диҳед", "Rejani o‘zgartirish", "Planı değiştir")

    // -- phase 4: cards ---------------------------------------------------------------------------------------------------------

    /** The "Review" card before the lesson: "3 passages ≈ 8 min". */
    fun reviewSummary(passages: Int, minutes: Int): String = when (language) {
        AppLanguage.RU -> "$passages " + russianPlural(passages, "отрывок", "отрывка", "отрывков") + " ≈ ${minutesShort(minutes)}"
        AppLanguage.EN -> "$passages ${if (passages == 1) "passage" else "passages"} ≈ ${minutesShort(minutes)}"
        AppLanguage.TG -> "$passages порча ≈ ${minutesShort(minutes)}"
        AppLanguage.UZ -> "$passages ta parcha ≈ ${minutesShort(minutes)}"
        AppLanguage.TR -> "$passages pasaj ≈ ${minutesShort(minutes)}"
    }

    /** The "Review" card with nothing left to repeat. */
    val reviewNothing: String get() = t("Повторять нечего", "Nothing to review", "Такрор кардан чизе нест", "Takrorlash uchun hech narsa yo‘q", "Tekrar edilecek bir şey yok")

    /** The card after the lesson: a link to the sheet of the old passages. */
    val reviewListenOld: String get() = t("Послушать повторение", "Listen to the review", "Гӯш кардани такрор", "Takrorni tinglash", "Tekrarı dinle")

    /** The card with difficult ayahs: a link to the drill. */
    val reviewHard: String get() = t("Трудные аяты", "Hard ayahs", "Оятҳои душвор", "Qiyin oyatlar", "Zor ayetler")

    /** "Learning 3 · Learned 12": the card "My surahs". */
    fun mySurahsSummary(learning: Int, learned: Int): String = t(
        "Учу $learning · Выучено $learned",
        "Learning $learning · Learned $learned",
        "Меомӯзам $learning · Омӯхта $learned",
        "O‘rganyapman $learning · O‘rganilgan $learned",
        "Öğreniyorum $learning · Öğrenildi $learned",
    )

    /** The title of the screen "My surahs" and its two lists. */
    val mySurahsTitle: String get() = cardTitle(TodayCardId.MY_SURAHS)
    val mySurahsLearning: String get() = t("Учу", "Learning", "Меомӯзам", "O‘rganyapman", "Öğreniyorum")
    val mySurahsLearned: String get() = t("Выучено", "Learned", "Омӯхта", "O‘rganilgan", "Öğrenildi")

    /** "12 of 40 ayahs": the row of a surah. */
    fun mySurahRow(covered: Int, total: Int): String =
        if (covered >= total) ayahCountLabel(total, language) else ayahShareLabel(covered, total, language)

    /** The card "Listen": "Listen from · Al-Baqarah 255" and, while it plays, "Playing · Al-Baqarah 255". */
    fun listenFrom(place: String): String = t("Слушать: $place", "Listen: $place", "Гӯш кардан: $place", "Tinglash: $place", "Dinle: $place")

    /** "Al-Fatihah, ayah 1": the place of the card "Listen" and the fallback of the card with the surah name (never bare "2:255"). */
    fun listenPlaceLabel(surahName: String, ayah: Int): String = t("$surahName, аят $ayah", "$surahName, ayah $ayah", "$surahName, ояти $ayah", "$surahName, $ayah-oyat", "$surahName, $ayah. ayet")

    /** "Al-Baqarah · 2:255": the reference of the ayah of the day (the surah name, then the numbers). */
    fun dayAyahReference(surahName: String, surah: Int, ayah: Int): String = "$surahName · $surah:$ayah"
    fun listenPlaying(place: String): String = t("Играет · $place", "Playing · $place", "Гӯш карда мешавад · $place", "Ijro etilmoqda · $place", "Çalıyor · $place")
    val listenPlay: String get() = t("Слушать", "Play", "Гӯш кардан", "Ijro", "Oynat")
    val listenPause: String get() = t("Пауза", "Pause", "Таваққуф", "To‘xtatish", "Duraklat")

    /** "Reset the cards": back to the cards of the goals, with a confirmation. */
    val resetCards: String get() = t("Карточки по умолчанию", "Default cards", "Кортҳои аввала", "Standart kartalar", "Varsayılan kartlar")
    val resetCardsTitle: String get() = t("Вернуть карточки по умолчанию?", "Restore the default cards?", "Кортҳои аввала баргардонда шаванд?", "Standart kartalar qaytarilsinmi?", "Varsayılan kartlar geri yüklensin mi?")
    val resetCardsBody: String get() = t(
        "Порядок и набор карточек станут такими, как для ваших целей по умолчанию. Цели и прогресс не меняются.",
        "The order and the set of cards go back to the default for your goals. Goals and progress stay as they are.",
        "Тартиб ва маҷмӯи кортҳо ба ҳолати аввала барои мақсадҳои шумо бармегардад. Мақсадҳо ва пешрафт тағйир намеёбанд.",
        "Kartalar tartibi va to‘plami maqsadlaringiz uchun odatdagiga qaytadi. Maqsadlar va natija o‘zgarmaydi.",
        "Kartların sırası ve takımı hedefleriniz için varsayılana döner. Hedefler ve ilerleme değişmez.",
    )
    val resetCardsConfirm: String get() = t("Вернуть", "Restore", "Баргардонед", "Qaytarish", "Geri yükle")
    val cancel: String get() = t("Отмена", "Cancel", "Бекор кардан", "Bekor qilish", "Vazgeç")

    /** "Change" in the bar of "My goals": from the summary to the form. */
    val goalsEdit: String get() = t("Изменить", "Edit", "Тағйир додан", "O‘zgartirish", "Düzenle")

    /** The captions of the three parts of the summary of a goal in the sheet "My goals". */
    val goalMeasureCaption: String get() = t("Мера на день", "Measure for the day", "Андоза барои рӯз", "Kunlik me’yor", "Günlük ölçü")
    val goalTodayCaption: String get() = t("Сегодня", "Today", "Имрӯз", "Bugun", "Bugün")
    val goalPathCaption: String get() = t("Путь", "The way", "Роҳ", "Yo‘l", "Yol")

    // -- goals and rings -----------------------------------------------------------------------------------------------

    /**
     * One name for a goal on every screen (the cards of the goals, the measure lines, the toggles, the goals sheet): Read / Understand / Memorize.
     * The names of the rings ([ringName]) are captions of what is counted (reading, meaning, lesson), not names of the goals.
     * The goals are listed in the order of [Goal.displayOrder] everywhere (Read, Understand, Memorize).
     */
    fun goalName(goal: Goal): String = when (goal) {
        Goal.READ -> t("Читать", "Read", "Хондан", "O‘qish", "Okumak")
        Goal.MEANING -> t("Понимать", "Understand", "Фаҳмидан", "Tushunish", "Anlamak")
        Goal.MEMORIZE -> t("Учить", "Memorize", "Ёд гирифтан", "Yodlash", "Ezberlemek")
    }

    /** The caption of a ring of the strip. */
    fun ringName(goal: Goal): String = when (goal) {
        Goal.READ -> t("Читать", "Read", "Хондан", "O‘qish", "Okumak")
        Goal.MEANING -> t("Смысл", "Meaning", "Маъно", "Ma’no", "Anlam")
        Goal.MEMORIZE -> t("Урок", "Lesson", "Дарс", "Dars", "Ders")
    }

    /** "1 из 2 стр." */
    private fun pagesProgress(seenRaw: Int, target: Int): String {
        val seen = if (target > 0) minOf(seenRaw, target) else seenRaw
        return t("$seen из $target стр.", "$seen of $target p.", "$seen аз $target саҳ.", "$target betdan $seen", "$target sayfadan $seen")
    }

    /** "3 из 5 аятов": the value of the meaning ring. */
    private fun ayahsProgress(seenRaw: Int, target: Int): String {
        // Never "7 of 5": what is read beyond the target is not shown as a bigger numerator.
        val seen = if (target > 0) minOf(seenRaw, target) else seenRaw
        return ayahsProgressText(seen, target)
    }

    private fun ayahsProgressText(seen: Int, target: Int): String = when (language) {
        AppLanguage.RU -> "$seen из $target " + russianPlural(target, "аята", "аятов", "аятов")
        AppLanguage.EN -> "$seen of $target ayahs"
        AppLanguage.TG -> "$seen аз $target оят"
        AppLanguage.UZ -> "$target ta oyatdan $seen tasi"
        AppLanguage.TR -> "$target ayetten $seen"
    }

    /** "3 из 5 аятов сегодня": the progress line of the meaning card. */
    fun meaningProgress(seen: Int, target: Int): String = when (language) {
        AppLanguage.RU -> ayahsProgress(seen, target) + " сегодня"
        AppLanguage.EN -> ayahsProgress(seen, target) + " today"
        AppLanguage.TG -> ayahsProgress(seen, target) + " имрӯз"
        AppLanguage.UZ -> "Bugun $target ta oyatdan ${shown(seen, target)} tasi"
        AppLanguage.TR -> "Bugün $target ayetten ${shown(seen, target)}"
    }

    private fun shown(seen: Int, target: Int): Int = if (target > 0) minOf(seen, target) else seen

    /** The overline above the lesson card on Today. */
    val lessonCardTitle: String get() = t("Урок на сегодня", "Today’s lesson", "Дарси имрӯза", "Bugungi dars", "Bugünün dersi")

    /** "Read, Memorize · “Today” first": the description of the settings row «My goals and screen». */
    fun goalsRowSummary(goals: String, todayFirst: Boolean, todayVisible: Boolean): String {
        val today = when {
            !todayVisible -> t("«Сегодня» скрыта", "“Today” hidden", "«Имрӯз» пинҳон аст", "“Bugun” yashirin", "“Bugün” gizli")
            todayFirst -> t("«Сегодня» первая", "“Today” first", "«Имрӯз» аввал аст", "“Bugun” birinchi", "“Bugün” ilk sırada")
            else -> null
        }
        return when {
            goals.isBlank() -> today.orEmpty()
            today == null -> goals
            else -> "$goals · $today"
        }
    }

    /** The caption under the preview of the tab bar in "My goals". */
    val tabsPreviewCaption: String get() = t("Так будет выглядеть панель", "This is how the bar will look", "Навори бахшҳо чунин менамояд", "Panel shunday ko‘rinadi", "Çubuk böyle görünecek")

    /** The bare unit of the minutes of the day, for the stepper ("min"). */
    val minutesUnit: String get() = t("мин", "min", "дақ.", "daq.", "dk")

    fun minutesShort(minutes: Int): String = t("$minutes мин", "$minutes min", "$minutes дақ.", "$minutes daq.", "$minutes dk")

    /** "2 из 6 мин": the minutes of the lesson done against the goal (the ring of the lesson counts toward the goal, not the estimate). */
    fun minutesProgress(done: Int, target: Int): String = t(
        "$done из $target мин", "$done of $target min", "$done аз $target дақ.", "$done / $target daq.", "$done / $target dk",
    )

    val pausedWord: String get() = t("пауза", "paused", "танаффус", "pauza", "mola")
    val makePlan: String get() = t("Составить план", "Make a plan", "Нақша созед", "Reja tuzing", "Plan yap")
    val doneWord: String get() = t("готово", "done", "анҷом", "tayyor", "tamam")

    /** The value under the ring: "1/2 стр.", "✓", "пауза", "Составить план", "≈4 мин". */
    fun ringValue(ring: GoalRingUi): String = when (ring.state) {
        RingState.DONE, RingState.PLAN_FINISHED -> done
        RingState.PAUSED -> pausedWord
        RingState.NO_PLAN -> makePlan
        RingState.ACTIVE -> when (ring.goal) {
            Goal.READ -> pagesProgress(ring.current, ring.target)
            Goal.MEANING -> ayahsProgress(ring.current, ring.target)
            Goal.MEMORIZE -> if (ring.target > 0) minutesProgress(ring.current, ring.target) else "–"
        }
    }

    /** The spoken form of a ring: "Reading: 1/2 p." or "Lesson: done". */
    fun ringDescription(ring: GoalRingUi): String {
        val value = if (ring.state == RingState.DONE || ring.state == RingState.PLAN_FINISHED) doneWord else ringValue(ring)
        return "${ringName(ring.goal)}: $value"
    }

    /** The line that replaces the strip when every ring is satisfied. */
    val allDoneLine: String get() = t(
        "На сегодня всё — да благословит Аллах ваш труд",
        "That is all for today. May Allah bless your effort",
        "Барои имрӯз ҳамааш тайёр — Аллоҳ заҳмататонро баракат диҳад",
        "Bugunga hammasi tayyor — Alloh mehnatingizga baraka bersin",
        "Bugünlük hepsi tamam — Allah emeğinize bereket versin",
    )

    val welcomeBack: String get() = t("С возвращением", "Welcome back", "Хуш омадед", "Xush kelibsiz", "Tekrar hoş geldiniz")

    /** The spoken hint of the strip: a tap opens "My goals". */
    val stripHint: String get() = t("Открывает «Мои цели»", "Opens “My goals”", "«Мақсадҳои ман»-ро мекушояд", "“Maqsadlarim”ni ochadi", "“Hedeflerim”i açar")

    // -- edit mode -----------------------------------------------------------------------------------------------------

    val edit: String get() = t("Изменить", "Edit", "Таҳрир", "Tahrirlash", "Düzenle")
    val done: String get() = t("Готово", "Done", "Анҷом", "Tayyor", "Bitti")
    val editScreen: String get() = t("Изменить экран", "Edit screen", "Таҳрири экран", "Ekranni tahrirlash", "Ekranı düzenle")
    val addCard: String get() = t("Добавить карточку", "Add a card", "Илова кардани корт", "Karta qo‘shish", "Kart ekle")
    val removeCard: String get() = t("Убрать карточку", "Remove card", "Бардоштани корт", "Kartani olib tashlash", "Kartı kaldır")
    fun removeCardDescription(title: String): String = t("Убрать «{card}»", "Remove “{card}”", "Бардоштани «{card}»", "“{card}”ni olib tashlash", "“{card}” kartını kaldır").fill("card" to title)
    val move: String get() = t("Переместить", "Move", "Ҷойивазкунӣ", "Ko‘chirish", "Taşı")
    val moveUp: String get() = t("Выше", "Up", "Боло", "Yuqoriga", "Yukarı")
    val moveDown: String get() = t("Ниже", "Down", "Поён", "Pastga", "Aşağı")
    val moveFirst: String get() = t("В начало", "To the top", "Ба аввал", "Boshiga", "En başa")

    /** The whole phrases of the long-press menu and of the accessibility actions (no "Move: Up" with a capital after a colon). */
    val moveUpAction: String get() = t("Переместить выше", "Move up", "Боло бурдан", "Yuqoriga ko‘chirish", "Yukarı taşı")
    val moveDownAction: String get() = t("Переместить ниже", "Move down", "Поён бурдан", "Pastga ko‘chirish", "Aşağı taşı")
    val moveFirstAction: String get() = t("Переместить в начало", "Move to the top", "Ба аввал бурдан", "Boshiga ko‘chirish", "En başa taşı")

    /** The bar after removing a card ("Card “Review” removed · Undo"): the message and the action. */
    fun cardRemoved(title: String): String = t("Карточка «$title» убрана", "Card “$title” removed", "Корти «$title» бардошта шуд", "“$title” kartasi olib tashlandi", "“$title” kartı kaldırıldı")
    val undo: String get() = t("Отменить", "Undo", "Бекор кардан", "Bekor qilish", "Geri al")

    /** The last row of the edit mode, with a switch. */
    val showTabToggle: String get() = t("Показывать вкладку «Сегодня»", "Show the “Today” tab", "Бахши «Имрӯз»-ро нишон додан", "“Bugun” bo‘limini ko‘rsatish", "“Bugün” sekmesini göster")

    val addSheetEmpty: String get() = t("Все карточки уже на экране", "All the cards are already on the screen", "Ҳамаи кортҳо аллакай дар экран ҳастанд", "Barcha kartalar allaqachon ekranda", "Tüm kartlar zaten ekranda")
    val addSheetGoalsLink: String get() = t("Другие карточки — в «Моих целях»", "More cards: turn on goals in “My goals”", "Кортҳои дигар — дар «Мақсадҳои ман»", "Boshqa kartalar — “Maqsadlarim”da", "Diğer kartlar “Hedeflerim” içinde")

    // -- empty state and tip ---------------------------------------------------------------------------------------------

    val emptyTitle: String get() = t("Скрыть вкладку «Сегодня»?", "Hide the “Today” tab?", "Бахши «Имрӯз» пинҳон карда шавад?", "“Bugun” bo‘limi yashirilsinmi?", "“Bugün” sekmesi gizlensin mi?")
    val emptyBody: String get() = t("Приложение будет открываться на «Коране»", "The app will open on “Quran”", "Барнома дар «Қуръон» кушода мешавад", "Ilova “Qur’on”da ochiladi", "Uygulama “Kur’an” sekmesinde açılacak")
    val emptyHide: String get() = t("Скрыть", "Hide", "Пинҳон кардан", "Yashirish", "Gizle")

    // -- my goals ------------------------------------------------------------------------------------------------------

    val myGoalsTitle: String get() = t("Мои цели", "My goals", "Мақсадҳои ман", "Maqsadlarim", "Hedeflerim")
    val myGoalsScreenTitle: String get() = t("Мои цели и экран", "My goals and screen", "Мақсадҳо ва экрани ман", "Maqsadlar va ekran", "Hedefler ve ekran")

    fun pagesPerDay(count: Int): String = when (language) {
        AppLanguage.RU -> "$count " + russianPlural(count, "страница", "страницы", "страниц") + " в день"
        AppLanguage.EN -> if (count == 1) "1 page a day" else "$count pages a day"
        AppLanguage.TG -> "$count саҳифа дар як рӯз"
        AppLanguage.UZ -> "Kuniga $count bet"
        AppLanguage.TR -> "Günde $count sayfa"
    }

    fun ayahsPerDay(count: Int): String = when (language) {
        AppLanguage.RU -> "$count " + russianPlural(count, "аят", "аята", "аятов") + " со смыслом в день"
        AppLanguage.EN -> if (count == 1) "1 ayah with meaning a day" else "$count ayahs with meaning a day"
        AppLanguage.TG -> "$count оят бо маъно дар як рӯз"
        AppLanguage.UZ -> "Kuniga ma’nosi bilan $count ta oyat"
        AppLanguage.TR -> "Günde anlamıyla $count ayet"
    }

    fun lessonMinutes(minutes: Int): String =
        t("Урок: $minutes мин", "Lesson: $minutes min", "Дарс: $minutes дақ.", "Dars: $minutes daq.", "Ders: $minutes dk")

    val changePlan: String get() = t("Изменить план", "Change plan", "Тағйири нақша", "Rejani o‘zgartirish", "Planı değiştir")
    val goalsFooter: String get() = t(
        "Данные не стираются: выключенную цель можно включить снова",
        "Nothing is erased: you can turn a goal back on",
        "Маълумот нест намешавад: мақсадро дубора фаъол кардан мумкин",
        "Ma’lumotlar o‘chmaydi: maqsadni qayta yoqish mumkin",
        "Hiçbir şey silinmez: hedefi yeniden açabilirsiniz",
    )

    val tabsSection: String get() = t("Вкладки", "Tabs", "Бахшҳо", "Bo‘limlar", "Sekmeler")
    val firstTab: String get() = t("Первая вкладка", "First tab", "Бахши аввал", "Birinchi bo‘lim", "İlk sekme")

    // -- the mockups pass (Today, edit mode, add card, tabs) -------------------------------------------------------------

    /** "Reading 2 p. a day": the line of the Khatm card. */
    fun khatmDaily(pages: Int): String = t(
        "Читаю по $pages стр. в день", "Reading $pages p. a day", "Рӯзе $pages саҳ. мехонам", "Kuniga $pages bet o‘qiyman", "Günde $pages sayfa okuyorum",
    )

    /** "Ан-Наба 1–5 · ≈6 мин": the row of the lesson card. */
    fun lessonLine(place: String, minutes: Int): String = if (minutes > 0) "$place · ≈${minutesShort(minutes)}" else place

    /** "An-Naba 1–5": the place of the lesson row (one ayah: "An-Naba 1"). */
    fun lessonPlace(surahName: String, start: Int, end: Int): String = if (start == end) "$surahName $start" else "$surahName $start–$end"

    /** "41 of 564 ayahs": the line of the "My plan" half card. */
    fun planShare(covered: Int, total: Int): String = ayahShareLabel(covered, total, language)

    val lessonStart: String get() = t("Начать", "Start", "Оғоз", "Boshlash", "Başla")

    /** The footer of the card of the meanings: "5 ayahs for today" after the reference. */
    val meaningFeedFallback: String get() = t("Смысл аята — одним взглядом", "The meaning of an ayah at a glance", "Маънои оят дар як нигоҳ", "Oyat ma’nosi bir qarashda", "Ayetin anlamı tek bakışta")

    /** The rows of the goal strip in the edit mode. */
    val stripRowTitle: String get() = t("Полоса целей", "Goal rings", "Ҳалқаҳои мақсад", "Maqsad halqalari", "Hedef halkaları")
    val stripRowHint: String get() = t("Кольца на день", "Rings for the day", "Ҳалқаҳо барои рӯз", "Kun uchun halqalar", "Gün için halkalar")

    /** The caption under the switch of the Today tab in the edit mode. */
    val showTabCaption: String get() = t(
        "Если выключить, приложение будет открываться на «Коране»",
        "If you turn it off, the app opens on “Quran”",
        "Агар хомӯш кунед, барнома дар «Қуръон» кушода мешавад",
        "O‘chirsangiz, ilova “Qur’on”da ochiladi",
        "Kapatırsanız, uygulama “Kur’an” sekmesinde açılır",
    )

    /** The segments of the "Add a card" sheet (the goals use [goalName]). */
    val addAll: String get() = t("Все", "All", "Ҳама", "Hammasi", "Tümü")
    val addAlready: String get() = t("Уже добавлено", "Already added", "Аллакай илова шудааст", "Allaqachon qo‘shilgan", "Zaten eklendi")
    val addAction: String get() = t("Добавить", "Add", "Илова кардан", "Qo‘shish", "Ekle")

    /** The two lines of the finished day (the rings stay). */
    val allDoneTitle: String get() = t("На сегодня всё.", "That is all for today.", "Барои имрӯз ҳамааш.", "Bugunga hammasi.", "Bugünlük bu kadar.")
    val allDoneBlessing: String get() = t("Да благословит Аллах ваш труд", "May Allah bless your effort", "Аллоҳ заҳмататонро баракат диҳад", "Alloh mehnatingizga baraka bersin", "Allah emeğinize bereket versin")

    // -- the Tabs screen -------------------------------------------------------------------------------------------------

    val tabsPreviewBelow: String get() = t("Так будет внизу экрана", "This is how the bar will look", "Дар поёни экран чунин мешавад", "Ekran pastida shunday bo‘ladi", "Ekranın altında böyle görünür")
    val tabTodayHint: String get() = t("Можно скрыть и переставить", "Can be hidden and moved", "Пинҳон ва ҷойивазкунӣ мешавад", "Yashirish va ko‘chirish mumkin", "Gizlenebilir ve taşınabilir")
    val tabQuranHint: String get() = t("Всегда видна", "Always shown", "Ҳамеша намоён", "Doim ko‘rinadi", "Her zaman görünür")
    val tabSettingsHint: String get() = t("Всегда последняя", "Always last", "Ҳамеша охирин", "Doim oxirgi", "Her zaman son")
    val tabsReset: String get() = t("Вернуть как было", "Reset to default", "Баргардонидан ба ҳолати аввала", "Avvalgi holatga qaytarish", "Varsayılana döndür")

    // -- Memorize screen -----------------------------------------------------------------------------------------------

    val memorizeTitle: String get() = t("Заучивание", "Memorize", "Аз ёд кардан", "Yodlash", "Ezber")

    // -- the strip of the Quran tab (Today hidden) -----------------------------------------------------------------------

    fun quranStripLesson(minutes: Int): String =
        if (minutes > 0) t("Урок на сегодня · ≈$minutes мин", "Today’s lesson · ≈$minutes min", "Дарси имрӯза · ≈$minutes дақ.", "Bugungi dars · ≈$minutes daq.", "Bugünün dersi · ≈$minutes dk")
        else t("Урок на сегодня", "Today’s lesson", "Дарси имрӯза", "Bugungi dars", "Bugünün dersi")

    val quranStripLessonDone: String get() = t("Урок на сегодня · готово", "Today’s lesson · done", "Дарси имрӯза · анҷом", "Bugungi dars · tayyor", "Bugünün dersi · tamam")

    // -- Today v2: the plan of the day, the hero and the week --------------------------------------------------------------

    /** "Now · step 1 of 3". */
    fun heroLabel(index: Int, count: Int): String = t(
        "Сейчас · шаг $index из $count", "Now · step $index of $count", "Ҳозир · қадами $index аз $count", "Hozir · $index/$count-qadam", "Şimdi · adım $index/$count",
    )

    val heroLastStep: String get() = t("Остался 1 шаг", "1 step left", "1 қадам монд", "1 qadam qoldi", "1 adım kaldı")

    fun heroMinutes(minutes: Int): String = "≈" + minutesShort(minutes)

    val heroContinueLabel: String get() = t("Сейчас", "Now", "Ҳозир", "Hozir", "Şimdi")
    val heroContinueTitle: String get() = t("Продолжить", "Continue", "Давом додан", "Davom etish", "Devam et")

    val stepTitleNew: String get() = t("Урок", "Lesson", "Дарс", "Dars", "Ders")
    val stepTitleReview: String get() = t("Повторить", "Repeat", "Такрор", "Takrorlash", "Tekrar")
    val stepTitleMakePlan: String get() = t("Составить план", "Make a plan", "Нақша тартиб додан", "Reja tuzish", "Plan yap")

    fun stepTitleRead(pages: Int): String = when (language) {
        AppLanguage.RU -> "Прочитать $pages " + russianPlural(pages, "страницу", "страницы", "страниц")
        AppLanguage.EN -> "Read $pages " + if (pages == 1) "page" else "pages"
        AppLanguage.TG -> "$pages саҳифа хондан"
        AppLanguage.UZ -> "$pages bet o‘qish"
        AppLanguage.TR -> "$pages sayfa oku"
    }

    fun stepTitleMeaning(ayahs: Int): String = when (language) {
        AppLanguage.RU -> "Понять $ayahs " + russianPlural(ayahs, "аят", "аята", "аятов")
        AppLanguage.EN -> "Understand $ayahs " + if (ayahs == 1) "ayah" else "ayahs"
        AppLanguage.TG -> "$ayahs оятро фаҳмидан"
        AppLanguage.UZ -> "$ayahs oyatni anglash"
        AppLanguage.TR -> "$ayahs ayeti anla"
    }

    /** "Al-Baqarah 2–5 · ≈4 min" (the place is the line of [lessonPlace]). */
    fun stepSubtitleNew(place: String, minutes: Int): String = lessonLine(place, minutes)

    fun stepSubtitleReview(passages: Int, minutes: Int): String {
        val count = when (language) {
            AppLanguage.RU -> "$passages " + russianPlural(passages, "отрывок", "отрывка", "отрывков")
            AppLanguage.EN -> "$passages " + if (passages == 1) "passage" else "passages"
            AppLanguage.TG -> "$passages порча"
            AppLanguage.UZ -> "$passages parcha"
            AppLanguage.TR -> "$passages parça"
        }
        return if (minutes > 0) "$count · ≈${minutesShort(minutes)}" else count
    }

    fun stepSubtitleReadFrom(surahName: String, surah: Int, ayah: Int): String =
        t("с $surahName $surah:$ayah", "from $surahName $surah:$ayah", "аз $surahName $surah:$ayah", "$surahName $surah:$ayah dan", "$surahName $surah:$ayah’den")

    fun stepProgress(current: Int, target: Int): String = t("$current из $target", "$current of $target", "$current аз $target", "$current / $target", "$current / $target")

    fun stepSubtitleMeaning(current: Int, target: Int): String = t(
        "С переводом · $current из $target", "With translation · $current of $target", "Бо тарҷума · $current аз $target", "Tarjima bilan · $current / $target", "Mealle · $current / $target",
    )

    val stepSubtitleMakePlan: String get() = t("Чтобы учить наизусть", "To learn by heart", "Барои аз ёд кардан", "Yodlash uchun", "Ezberlemek için")
    val stepDoneWord: String get() = t("готово", "done", "анҷом", "tayyor", "tamam")
    val stepOptional: String get() = t("По желанию", "If you like", "Ихтиёрӣ", "Xohlasangiz", "İsteğe bağlı")

    val buttonStartLesson: String get() = t("Начать урок", "Start the lesson", "Оғози дарс", "Darsni boshlash", "Derse başla")
    val buttonRepeat: String get() = t("Повторить", "Repeat", "Такрор кардан", "Takrorlash", "Tekrar et")
    val buttonContinueReading: String get() = t("Продолжить чтение", "Continue reading", "Давоми хониш", "O‘qishni davom ettirish", "Okumaya devam et")
    val buttonRead: String get() = t("Читать", "Read", "Хондан", "O‘qish", "Oku")
    val buttonMeaningNext: String get() = t("Понимать дальше", "Understand more", "Фаҳмидан", "Anglashda davom", "Anlamaya devam")
    val buttonMakePlan: String get() = t("Составить план", "Make a plan", "Нақша тартиб додан", "Reja tuzish", "Plan yap")
    val buttonReadMore: String get() = t("Читать дальше", "Read on", "Хондан", "O‘qishda davom", "Okumaya devam")

    val planTitle: String get() = t("План на день", "Plan for the day", "Нақшаи рӯз", "Kun rejasi", "Günün planı")
    fun planCount(done: Int, all: Int): String = t("$done из $all", "$done of $all", "$done аз $all", "$done / $all", "$done / $all")
    val dayDoneTitle: String get() = t("День выполнен", "Day done", "Рӯз анҷом ёфт", "Kun bajarildi", "Gün tamam")

    fun streakDays(days: Int): String = when (language) {
        AppLanguage.RU -> "$days " + russianPlural(days, "день", "дня", "дней") + " подряд"
        AppLanguage.EN -> "$days " + (if (days == 1) "day" else "days") + " in a row"
        AppLanguage.TG -> "$days рӯз пай дар пай"
        AppLanguage.UZ -> "Ketma-ket $days kun"
        AppLanguage.TR -> "Üst üste $days gün"
    }

    val weekTitle: String get() = t("Неделя", "Week", "Ҳафта", "Hafta", "Hafta")

    val moreEdit: String get() = t("Изменить экран", "Edit screen", "Тағйири экран", "Ekranni o‘zgartirish", "Ekranı düzenle")
    val moreGoals: String get() = t("Мои цели", "My goals", "Мақсадҳои ман", "Maqsadlarim", "Hedeflerim")
    val moreDescription: String get() = t("Ещё", "More", "Боз", "Yana", "Daha")

    /** The short name under a week circle, two letters so that no two days look alike; [weekday] is 0 for Monday up to 6 for Sunday. */
    fun weekdayInitial(weekday: Int): String {
        val names = when (language) {
            AppLanguage.RU -> listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
            AppLanguage.EN -> listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su")
            AppLanguage.TG -> listOf("Дш", "Сш", "Чш", "Пш", "Ҷм", "Шн", "Яш")
            AppLanguage.UZ -> listOf("Du", "Se", "Ch", "Pa", "Ju", "Sh", "Ya")
            AppLanguage.TR -> listOf("Pt", "Sa", "Ça", "Pe", "Cu", "Ct", "Pz")
        }
        return names[((weekday % 7) + 7) % 7]
    }

    val markDone: String get() = t("сделано", "done", "анҷом шуд", "bajarildi", "yapıldı")
    val markNotDone: String get() = t("не сделано", "not done", "анҷом нашуд", "bajarilmadi", "yapılmadı")
    fun markProgress(current: Int, target: Int): String = stepProgress(current, target)

    /** The buttons of the ayah of the day. */
    val dayAyahTafsir: String get() = t("Тафсир", "Tafsir", "Тафсир", "Tafsir", "Tefsir")
    val dayAyahShare: String get() = t("Поделиться", "Share", "Мубодила", "Ulashish", "Paylaş")

    fun weekDayDescription(weekday: Int, done: Boolean, today: Boolean): String =
        weekdayName(weekday) + (if (today) " · " + t("сегодня", "today", "имрӯз", "bugun", "bugün") else "") + " · " + if (done) markDone else markNotDone
}

fun todayCopy(language: AppLanguage): TodayCopy = TodayCopy(language)

@Composable
fun rememberTodayCopy(): TodayCopy {
    val language = LocalAppLanguage.current
    return remember(language) { todayCopy(language) }
}
