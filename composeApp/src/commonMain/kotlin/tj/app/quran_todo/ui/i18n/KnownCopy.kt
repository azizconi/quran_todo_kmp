package tj.app.quran_todo.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage

/**
 * Strings of the bulk "I know it" (docs/redesign/BULK_MARK_PLAN.md) in ru, en, tg, uz and tr: the choices of the ayah sheet, the
 * surah sheet "Only a part", the juz sheet, the bar of "Undo", and the big sheet "What do you already know" (stage 3).
 * Each string keeps its five translations on one line, in that order: `t(ru, en, tg, uz, tr)`. Numbers with a noun come from
 * [ayahCountLabel] and [PlanCopy.daysLabel]; the other languages do not change the noun after a number.
 *
 * Russian is the source. The Tajik, Uzbek and Turkish lines are to be read by a native speaker before the release
 * (TODO(native review): tg, uz, tr).
 */
@Immutable
class KnownCopy(val language: AppLanguage) {
    private fun t(ru: String, en: String, tg: String, uz: String, tr: String): String = when (language) {
        AppLanguage.RU -> ru
        AppLanguage.EN -> en
        AppLanguage.TG -> tg
        AppLanguage.UZ -> uz
        AppLanguage.TR -> tr
    }

    private fun String.fill(vararg values: Pair<String, Any>): String =
        values.fold(this) { text, (key, value) -> text.replace("{$key}", value.toString()) }

    // -- the ayah sheet (page "Memorizing") ---------------------------------------------------------------------------

    /** The heading of the group of choices. */
    val knownTitle: String get() = t("Знаю наизусть", "I know it by heart", "Аз ёд медонам", "Yoddan bilaman", "Ezbere biliyorum")

    val onlyThisAyah: String get() = t("Только этот аят", "Only this ayah", "Танҳо ин оят", "Faqat shu oyat", "Yalnızca bu ayet")

    /** "From the start of the surah to 2:141" ([ref] is the reference of the ayah). */
    fun fromSurahStartTo(ref: String): String =
        t("С начала суры до $ref", "From the start of the surah to $ref", "Аз аввали сура то $ref", "Sura boshidan $ref gacha", "Surenin başından $ref ayetine kadar")

    /** The note under the choice: "141 ayahs" ([newAyahs] = `AyahSheetUi.knownUpToNewAyahs`), or "Already marked" when none is new. */
    fun upToAyahCount(newAyahs: Int): String = if (newAyahs <= 0) alreadyMarked else ayahCountLabel(newAyahs, language)

    /** The button of the group. */
    val markButton: String get() = t("Отметить", "Mark", "Қайд кардан", "Belgilash", "İşaretle")

    /** Nothing is new in the selection: the button is off. */
    val alreadyMarked: String get() = t("Уже отмечено", "Already marked", "Аллакай қайд шудааст", "Allaqachon belgilangan", "Zaten işaretli")

    // -- the surah sheet ----------------------------------------------------------------------------------------------

    /** The row under the card "I know it": opens the wheel "up to ayah N". */
    val partRow: String get() = t("Только часть", "Only a part", "Танҳо қисм", "Faqat bir qismi", "Yalnızca bir kısım")

    val untilAyah: String get() = t("До аята", "Up to ayah", "То оят", "Oyatgacha", "Şu ayete kadar")

    /** The button of the wheel: "Mark 141 ayahs" ([newAyahs] is `KnownQuick.newAyahsUpTo`); off with "Already marked" for 0. */
    fun markAyahs(newAyahs: Int): String =
        if (newAyahs <= 0) alreadyMarked else t("Отметить ${ayahCountLabel(newAyahs, language)}", "Mark ${ayahCountLabel(newAyahs, language)}", "Қайд кардан: ${ayahCountLabel(newAyahs, language)}", "Belgilash: ${ayahCountLabel(newAyahs, language)}", "${ayahCountLabel(newAyahs, language)} işaretle")

    // -- the juz sheet ------------------------------------------------------------------------------------------------

    /** "Juz 1" (the Arabic name goes next to it). */
    fun juzTitle(juz: Int): String = t("Джуз $juz", "Juz $juz", "Ҷузъи $juz", "$juz-juz", "$juz. cüz")

    /** «Джуз 1 · Алиф Лям Мим»: the number and the traditional name ([JuzNames]), so the row, the menu and the sheet say what a juz it is. */
    fun juzFullTitle(juz: Int): String = juzTitle(juz) + " · " + tj.app.quran_todo.ui.common.JuzNames.of(juz, language)

    val juzNotStarted: String get() = t("Не начат", "Not started", "Оғоз нашудааст", "Boshlanmagan", "Başlanmadı")
    /** The same word as the surah sheet's card (HomeCopy.sheetKnown), so both sheets read alike. */
    val juzKnown: String get() = t("Выучено", "Memorized", "Аз бар шуд", "Yodlangan", "Ezberlendi")
    val juzPartly: String get() = t("Выучен частично", "Partly memorized", "Қисман ёд гирифта шудааст", "Qisman yodlangan", "Kısmen ezberlendi")
    val juzRead: String get() = t("Читать", "Read", "Хондан", "O‘qish", "Oku")

    /** "Memorized 40 of 148 ayahs": the progress line of the sheet (worded like HomeCopy.coverageLine). */
    fun juzProgress(learned: Int, total: Int): String =
        t("Выучено $learned из $total аятов", "Memorized $learned of $total ayahs", "$learned аз $total оят аз бар шудааст", "$total ta oyatdan $learned tasi yodlangan", "$total ayetten $learned ayet ezberlendi")

    /** The row of the juz in the list, read by a screen reader: "Juz 1, learned 40 percent, opens the sheet". */
    fun juzRowA11y(juz: Int, percent: Int): String =
        t("Джуз $juz, выучено $percent %", "Juz $juz, $percent percent learned", "Ҷузъи $juz, $percent% ёд гирифта шуд", "$juz-juz, $percent% yodlangan", "$juz. cüz, yüzde $percent ezberlendi")

    /** The item of the juz row's context menu (iOS) that opens the juz sheet; like HomeCopy.sheetStatus «Статус суры». */
    val juzStatus: String get() = t("Статус джуза", "Juz status", "Ҳолати ҷузъ", "Juz holati", "Cüz durumu") // tg/uz/tr: native review

    /** The "more" button of the row (the visible twin of the long press). */
    fun juzMoreA11y(juz: Int): String = t("Джуз $juz: ещё", "Juz $juz: more", "Ҷузъи $juz: дигар", "$juz-juz: yana", "$juz. cüz: daha fazla")

    /** The line before "Remove from the repetitions?" for a juz: [lostAyahs] memorized ayahs would lose their schedule. */
    fun juzForgetConfirm(lostAyahs: Int): String =
        t("Убрать ${ayahCountLabel(lostAyahs, language)} из повторений?", "Remove ${ayahCountLabel(lostAyahs, language)} from your reviews?", "${ayahCountLabel(lostAyahs, language)} аз такрорҳо хориҷ карда шавад?", "${ayahCountLabel(lostAyahs, language)} takrorlardan olib tashlansinmi?", "${ayahCountLabel(lostAyahs, language)} tekrarlardan kaldırılsın mı?")

    // -- the bar of "Undo" --------------------------------------------------------------------------------------------

    /** "Marked: 712 ayahs" (Russian "Отмечено: 1 аят / 2 аята / 5 аятов"). */
    fun marked(ayahs: Int): String =
        t("Отмечено: ${ayahCountLabel(ayahs, language)}", "Marked: ${ayahCountLabel(ayahs, language)}", "Қайд шуд: ${ayahCountLabel(ayahs, language)}", "Belgilandi: ${ayahCountLabel(ayahs, language)}", "İşaretlendi: ${ayahCountLabel(ayahs, language)}")

    val undo: String get() = t("Отменить", "Undo", "Бекор кардан", "Bekor qilish", "Geri al")

    // -- the big sheet "What do you already know" (stage 3) ------------------------------------------------------------

    val sheetTitle: String get() = t("Что вы уже знаете", "What you already know", "Шумо аллакай чӣ медонед", "Siz nimani bilasiz", "Zaten bildikleriniz")
    val tabJuz: String get() = t("Джузы", "Juz", "Ҷузъҳо", "Juzlar", "Cüzler")
    val tabSurahs: String get() = t("Суры", "Surahs", "Сураҳо", "Suralar", "Sureler")
    val tabRange: String get() = t("Отрывок", "Passage", "Порча", "Parcha", "Bölüm")
    val done: String get() = t("Готово", "Done", "Тайёр", "Tayyor", "Bitti")
    val rangeFrom: String get() = t("С", "From", "Аз", "Dan", "Başlangıç")
    val rangeTo: String get() = t("До", "To", "То", "Gacha", "Bitiş")
    val fromStartOfQuran: String get() = t("С начала Корана", "From the start of the Quran", "Аз аввали Қуръон", "Qur’on boshidan", "Kur’an’ın başından")
    val fromEndOfQuran: String get() = t("С конца (Ан-Нас)", "From the end (An-Nas)", "Аз охир (Ан-Нос)", "Oxiridan (An-Nos)", "Sondan (En-Nas)")
    val removeChip: String get() = t("Убрать", "Remove", "Нест кардан", "Olib tashlash", "Kaldır")

    /** "+712 ayahs · 26 pages". */
    fun newAyahsPages(ayahs: Int, pages: Int): String = "+${ayahCountLabel(ayahs, language)} · ${pagesLabel(pages)}"

    /** "26 pages", short for the numbers of the summary. */
    fun pagesLabel(pages: Int): String = when (language) {
        AppLanguage.RU -> "$pages стр."
        AppLanguage.EN -> "$pages ${if (pages == 1) "page" else "pages"}"
        AppLanguage.TG -> "$pages саҳ."
        AppLanguage.UZ -> "$pages bet"
        AppLanguage.TR -> "$pages sayfa"
    }

    val strengthTitle: String get() = t("Знаю", "I know it", "Медонам", "Bilaman", "Biliyorum")
    val strengthSolid: String get() = t("Твёрдо", "Firmly", "Мустаҳкам", "Mustahkam", "Sağlam")
    val strengthShaky: String get() = t("Нужно повторить", "Need to review", "Такрор лозим", "Takrorlash kerak", "Tekrar gerek")

    /** "Review: 4 pages a day · circle of 7 days". */
    fun repetition(pagesPerDay: Int, circleDays: Int): String {
        val circle = planCopy(language).daysLabel(circleDays)
        return t(
            "Повторение: ${pagesLabel(pagesPerDay)} в день · круг $circle",
            "Review: ${pagesLabel(pagesPerDay)} a day · circle of $circle",
            "Такрор: ${pagesLabel(pagesPerDay)} дар як рӯз · давра $circle",
            "Takrorlash: kuniga ${pagesLabel(pagesPerDay)} · aylana $circle",
            "Tekrar: günde ${pagesLabel(pagesPerDay)} · $circle döngü",
        )
    }

    /** The choice of the circle: "7 days". */
    fun circleChoice(days: Int): String = planCopy(language).daysLabel(days)

    /** "Advice: 30 days" next to the circle that [suggestedDays] picks. */
    fun circleAdvice(days: Int): String =
        t("Подойдёт: ${planCopy(language).daysLabel(days)}", "Suggested: ${planCopy(language).daysLabel(days)}", "Тавсия: ${planCopy(language).daysLabel(days)}", "Tavsiya: ${planCopy(language).daysLabel(days)}", "Önerilen: ${planCopy(language).daysLabel(days)}")

    /** "New lesson: Al-Baqarah 142" ([place] is the name and the ayah). */
    fun nextLesson(place: String): String = t("Новый урок: $place", "New lesson: $place", "Дарси нав: $place", "Yangi dars: $place", "Yeni ders: $place")

    /** "12 ayahs are being learned: they go on as planned". */
    fun stillLearning(ayahs: Int): String =
        t("${ayahCountLabel(ayahs, language)} уже учите — продолжат по плану", "${ayahCountLabel(ayahs, language)} are being learned — they go on as planned", "${ayahCountLabel(ayahs, language)} ҳоло меомӯзед — аз рӯи нақша давом мекунанд", "${ayahCountLabel(ayahs, language)} hozir o‘rganilyapti — reja bo‘yicha davom etadi", "${ayahCountLabel(ayahs, language)} öğreniliyor — plana göre devam eder")

    /** The big button: "Mark 712 ayahs"; "Already marked" when nothing is new. */
    fun markAll(newAyahs: Int): String = markAyahs(newAyahs)

    /** "The plan is done": every surah of the plan is marked. */
    val planDone: String get() = t("План выполнен", "The plan is done", "Нақша иҷро шуд", "Reja bajarildi", "Plan tamamlandı")

    /** The link under "Make a plan" on Today, the empty "My surahs" and the onboarding. */
    val alreadyKnowLink: String get() = t("Уже знаю часть Корана", "I already know part of the Quran", "Қисми Қуръонро аллакай медонам", "Qur’onning bir qismini bilaman", "Kur’an’ın bir kısmını zaten biliyorum")
    val juzOrPartLink: String get() = t("Джуз или часть суры", "A juz or part of a surah", "Ҷузъ ё қисми сура", "Juz yoki sura qismi", "Bir cüz veya sure bölümü")
    val markKnownLink: String get() = t("Отметить выученное", "Mark what you know", "Қайд кардани ёдгирифта", "Yodlanganni belgilash", "Ezberlediklerini işaretle")
}

fun knownCopy(language: AppLanguage): KnownCopy = KnownCopy(language)

@Composable
fun rememberKnownCopy(): KnownCopy {
    val language = LocalAppLanguage.current
    return remember(language) { knownCopy(language) }
}
