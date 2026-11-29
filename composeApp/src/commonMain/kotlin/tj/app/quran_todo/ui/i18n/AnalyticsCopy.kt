package tj.app.quran_todo.ui.i18n

import androidx.compose.runtime.Immutable
import tj.app.quran_todo.common.i18n.AppLanguage

/**
 * Strings of the detailed analytics, the report of a period and "My notes" (task F5a) in the five app languages. Texts with numbers
 * or names are patterns with `{n}`, `{d}`, `{date}`, `{parts}` and `{name}` placeholders, so each language keeps its own word order.
 * Numbers with a noun ("3 ayahs", "5 repetitions") come from the shared labels of the other copies ([ayahCountLabel],
 * [lessonCopy]), which know the plural forms.
 */
@Immutable
data class AnalyticsCopy(
    val language: AppLanguage,

    // Entries on the progress screen and in the settings
    val notesRowTitle: String,

    // The detailed screen
    val screenTitle: String,
    val back: String,

    // Retention by surah / juz

    // The year heat map
    val activeDaysFmt: String,
    val nextYear: String,
    val bubbleFmt: String,
    val dayNewFmt: String,
    val dayReviewedFmt: String,
    val dayListenedFmt: String,
    val dayNothing: String,
    val dayPause: String,

    // The forecast by surah
    val forecastLeftFmt: String,
    val forecastDateFmt: String,
    val forecastEmpty: String,

    // The hardest places
    val hardPlaceFmt: String,
    val hardMissesFmt: String,

    // The report of a period
    val periodCustom: String,
    val formatImage: String,
    val formatPdf: String,
    val formatText: String,
    val formatTitle: String,
    val pickRangeTitle: String,
    val pickRangeConfirm: String,
    val pickRangeCancel: String,
    val reportStripLabel: String,

    // My notes
    val notesTitle: String,
    val notesSearch: String,
    val notesSearchClear: String,
    val notesNoMatchTitle: String,
    val notesNoMatchBody: String,
    val notesAyahFmt: String,
    val notesDeleteDescription: String,
) {
    private fun String.fill(vararg values: Pair<String, Any>): String =
        values.fold(this) { text, (key, value) -> text.replace("{$key}", value.toString()) }

    fun activeDays(n: Int): String = activeDaysFmt.fill("n" to n)

    fun forecastLeft(ayahs: Int): String = forecastLeftFmt.fill("n" to ayahCountLabel(ayahs, language))

    fun forecastDate(date: String): String = forecastDateFmt.fill("date" to date)

    fun hardPlace(name: String, ayah: Int): String = hardPlaceFmt.fill("name" to name, "n" to ayah)

    fun hardMisses(n: Int): String = hardMissesFmt.fill("n" to n)

    fun notesAyah(name: String, ayah: Int): String = notesAyahFmt.fill("name" to name, "n" to ayah)

    /** The bubble of a day of the heat map: "12 Mar: new 1, repeated 3, listened 2", or "12 Mar: no studying" / "12 Mar: plan pause". */
    fun bubble(date: String, newCount: Int, reviewed: Int, listened: Int, paused: Boolean): String {
        val parts = buildList {
            if (newCount > 0) add(dayNewFmt.fill("n" to newCount))
            if (reviewed > 0) add(dayReviewedFmt.fill("n" to reviewed))
            if (listened > 0) add(dayListenedFmt.fill("n" to listened))
        }
        val text = when {
            parts.isNotEmpty() -> parts.joinToString(", ")
            paused -> dayPause
            else -> dayNothing
        }
        return bubbleFmt.fill("date" to date, "parts" to text)
    }

}

fun analyticsCopy(language: AppLanguage): AnalyticsCopy = when (language) {
    AppLanguage.RU -> AnalyticsCopy(
        language = language,
        notesRowTitle = "Мои заметки",
        screenTitle = "Подробно", back = "Назад",
        activeDaysFmt = "Дней с занятиями: {n}", nextYear = "Следующий год",
        bubbleFmt = "{date}: {parts}", dayNewFmt = "новое {n}", dayReviewedFmt = "повторено {n}", dayListenedFmt = "прослушано {n}",
        dayNothing = "занятий не было", dayPause = "пауза плана",
        forecastLeftFmt = "осталось {n}", forecastDateFmt = "≈ {date}",
        forecastEmpty = "Составьте план, и здесь появится прогноз по сурам.",
        hardPlaceFmt = "{name} · аят {n}", hardMissesFmt = "{n} раз",
        periodCustom = "Свой период", formatImage = "Картинка", formatPdf = "PDF", formatText = "Текст", formatTitle = "Формат",
        pickRangeTitle = "Выберите даты отчёта", pickRangeConfirm = "Готово", pickRangeCancel = "Отмена",
        reportStripLabel = "Дни периода",
        notesTitle = "Мои заметки", notesSearch = "Поиск по заметкам", notesSearchClear = "Очистить поиск",
        notesNoMatchTitle = "Ничего не найдено", notesNoMatchBody = "Попробуйте другое слово.",
        notesAyahFmt = "{name} · аят {n}", notesDeleteDescription = "Удалить заметку",
    )
    AppLanguage.EN -> AnalyticsCopy(
        language = language,
        notesRowTitle = "My notes",
        screenTitle = "In detail", back = "Back",
        activeDaysFmt = "Days with studying: {n}", nextYear = "Next year",
        bubbleFmt = "{date}: {parts}", dayNewFmt = "new {n}", dayReviewedFmt = "reviewed {n}", dayListenedFmt = "listened {n}",
        dayNothing = "no studying", dayPause = "plan pause",
        forecastLeftFmt = "{n} left", forecastDateFmt = "≈ {date}",
        forecastEmpty = "Make a plan and the forecast by surah will appear here.",
        hardPlaceFmt = "{name} · ayah {n}", hardMissesFmt = "{n} times",
        periodCustom = "Custom period", formatImage = "Image", formatPdf = "PDF", formatText = "Text", formatTitle = "Format",
        pickRangeTitle = "Choose the dates of the report", pickRangeConfirm = "Done", pickRangeCancel = "Cancel",
        reportStripLabel = "Days of the period",
        notesTitle = "My notes", notesSearch = "Search notes", notesSearchClear = "Clear search",
        notesNoMatchTitle = "Nothing found", notesNoMatchBody = "Try another word.",
        notesAyahFmt = "{name} · ayah {n}", notesDeleteDescription = "Delete the note",
    )
    AppLanguage.TG -> AnalyticsCopy(
        language = language,
        notesRowTitle = "Ёддоштҳои ман",
        screenTitle = "Муфассал", back = "Бозгашт",
        activeDaysFmt = "Рӯзҳои машғулият: {n}", nextYear = "Соли оянда",
        bubbleFmt = "{date}: {parts}", dayNewFmt = "нав {n}", dayReviewedFmt = "такрор {n}", dayListenedFmt = "шунида шуд {n}",
        dayNothing = "машғулият набуд", dayPause = "танаффуси нақша",
        forecastLeftFmt = "монд: {n}", forecastDateFmt = "≈ {date}",
        forecastEmpty = "Нақша созед, ва пешгӯии сураҳо дар ин ҷо пайдо мешавад.",
        hardPlaceFmt = "{name} · оят {n}", hardMissesFmt = "{n} маротиба",
        periodCustom = "Давраи дилхоҳ", formatImage = "Акс", formatPdf = "PDF", formatText = "Матн", formatTitle = "Шакл",
        pickRangeTitle = "Санаҳои ҳисоботро интихоб кунед", pickRangeConfirm = "Анҷом", pickRangeCancel = "Бекор",
        reportStripLabel = "Рӯзҳои давра",
        notesTitle = "Ёддоштҳои ман", notesSearch = "Ҷустуҷӯ дар ёддоштҳо", notesSearchClear = "Пок кардани ҷустуҷӯ",
        notesNoMatchTitle = "Чизе ёфт нашуд", notesNoMatchBody = "Калимаи дигарро санҷед.",
        notesAyahFmt = "{name} · оят {n}", notesDeleteDescription = "Нест кардани ёддошт",
    )
    AppLanguage.UZ -> AnalyticsCopy(
        language = language,
        notesRowTitle = "Eslatmalarim",
        screenTitle = "Batafsil", back = "Orqaga",
        activeDaysFmt = "Mashg‘ulot kunlari: {n}", nextYear = "Keyingi yil",
        bubbleFmt = "{date}: {parts}", dayNewFmt = "yangi {n}", dayReviewedFmt = "takror {n}", dayListenedFmt = "tinglangan {n}",
        dayNothing = "mashg‘ulot bo‘lmagan", dayPause = "reja pauzasi",
        forecastLeftFmt = "{n} qoldi", forecastDateFmt = "≈ {date}",
        forecastEmpty = "Reja tuzing, suralar prognozi shu yerda paydo bo‘ladi.",
        hardPlaceFmt = "{name} · {n}-oyat", hardMissesFmt = "{n} marta",
        periodCustom = "O‘z davrim", formatImage = "Rasm", formatPdf = "PDF", formatText = "Matn", formatTitle = "Format",
        pickRangeTitle = "Hisobot sanalarini tanlang", pickRangeConfirm = "Tayyor", pickRangeCancel = "Bekor qilish",
        reportStripLabel = "Davr kunlari",
        notesTitle = "Eslatmalarim", notesSearch = "Eslatmalardan qidirish", notesSearchClear = "Qidiruvni tozalash",
        notesNoMatchTitle = "Hech narsa topilmadi", notesNoMatchBody = "Boshqa so‘zni sinab ko‘ring.",
        notesAyahFmt = "{name} · {n}-oyat", notesDeleteDescription = "Eslatmani o‘chirish",
    )
    AppLanguage.TR -> AnalyticsCopy(
        language = language,
        notesRowTitle = "Notlarım",
        screenTitle = "Ayrıntılı", back = "Geri",
        activeDaysFmt = "Çalışılan gün: {n}", nextYear = "Sonraki yıl",
        bubbleFmt = "{date}: {parts}", dayNewFmt = "yeni {n}", dayReviewedFmt = "tekrar {n}", dayListenedFmt = "dinlenen {n}",
        dayNothing = "çalışma yok", dayPause = "plan molası",
        forecastLeftFmt = "{n} kaldı", forecastDateFmt = "≈ {date}",
        forecastEmpty = "Bir plan yapın, sure tahmini burada görünsün.",
        hardPlaceFmt = "{name} · ayet {n}", hardMissesFmt = "{n} kez",
        periodCustom = "Özel dönem", formatImage = "Resim", formatPdf = "PDF", formatText = "Metin", formatTitle = "Biçim",
        pickRangeTitle = "Raporun tarihlerini seçin", pickRangeConfirm = "Tamam", pickRangeCancel = "Vazgeç",
        reportStripLabel = "Dönemin günleri",
        notesTitle = "Notlarım", notesSearch = "Notlarda ara", notesSearchClear = "Aramayı temizle",
        notesNoMatchTitle = "Bir şey bulunamadı", notesNoMatchBody = "Başka bir kelime deneyin.",
        notesAyahFmt = "{name} · ayet {n}", notesDeleteDescription = "Notu sil",
    )
}
