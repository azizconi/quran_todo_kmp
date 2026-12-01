package tj.app.quran_todo.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage

/**
 * The sheet «Вид и текст» («Aa») of the reader, as in the mockup ReaderAa: the title, the wide row «По одному аяту · Листать», the two
 * short slider labels and the row «Шрифт и тема» behind which everything else of the sheet stays. Shared with iOS.
 * The Tajik, Uzbek and Turkish wording should be checked by a native speaker.
 */
@Immutable
data class ReaderAaCopy(
    /** The title of the sheet and the spoken name of the button «Aa». */
    val title: String,
    /** The wide row under the view tiles; it leaves for «Листать». */
    val oneByOneRow: String,
    /** The row at the bottom; it opens the page with the font, the translation edition, the highlights and the theme. */
    val fontAndTheme: String,
    /** The short label of the Arabic size slider. */
    val arabicShort: String,
    /** The short label of the translation size slider. */
    val translationShort: String,
    /** The spoken name of the close button of the sheet. */
    val close: String,
    /** The primary button at the bottom of the sheet: the draft is kept only when it is pressed. */
    val done: String,
    /** The title of an ayah in a sheet: «Аль-Бакара · 255». */
    val ayahSheetTitlePattern: String,
) {
    fun ayahSheetTitle(surahName: String, ayah: Int): String =
        ayahSheetTitlePattern.replace("{name}", surahName).replace("{n}", ayah.toString())
}

@Composable
fun rememberReaderAaCopy(language: AppLanguage = LocalAppLanguage.current): ReaderAaCopy = remember(language) { readerAaCopy(language) }

fun readerAaCopy(language: AppLanguage): ReaderAaCopy = when (language) {
    AppLanguage.RU -> ReaderAaCopy(
        title = "Вид и текст", oneByOneRow = "По одному аяту · Листать", fontAndTheme = "Шрифт и тема",
        arabicShort = "Арабский", translationShort = "Перевод", close = "Закрыть", done = "Готово", ayahSheetTitlePattern = "{name} · {n}",
    )
    AppLanguage.EN -> ReaderAaCopy(
        title = "View and text", oneByOneRow = "One ayah at a time · Swipe", fontAndTheme = "Font and theme",
        arabicShort = "Arabic", translationShort = "Translation", close = "Close", done = "Done", ayahSheetTitlePattern = "{name} · {n}",
    )
    AppLanguage.TG -> ReaderAaCopy(
        title = "Намуд ва матн", oneByOneRow = "Оят ба оят · Варақ задан", fontAndTheme = "Ҳуруф ва мавзӯъ",
        arabicShort = "Арабӣ", translationShort = "Тарҷума", close = "Бастан", done = "Анҷом", ayahSheetTitlePattern = "{name} · {n}",
    )
    AppLanguage.UZ -> ReaderAaCopy(
        title = "Ko‘rinish va matn", oneByOneRow = "Oyatma-oyat · Varaqlash", fontAndTheme = "Shrift va mavzu",
        arabicShort = "Arabcha", translationShort = "Tarjima", close = "Yopish", done = "Tayyor", ayahSheetTitlePattern = "{name} · {n}",
    )
    AppLanguage.TR -> ReaderAaCopy(
        title = "Görünüm ve metin", oneByOneRow = "Ayet ayet · Kaydır", fontAndTheme = "Yazı tipi ve tema",
        arabicShort = "Arapça", translationShort = "Meal", close = "Kapat", done = "Bitti", ayahSheetTitlePattern = "{name} · {n}",
    )
}
