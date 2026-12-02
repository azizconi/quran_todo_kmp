package tj.app.quran_todo.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage

/**
 * Strings of the footnotes of QuranEnc translations (task F4b): the spoken name of a small raised mark `[2]` and the title of the
 * sheet it opens. `{n}` is the number of the note. The Tajik, Uzbek and Turkish wording should be checked by a native speaker.
 */
@Immutable
data class FootnoteCopy(
    val language: AppLanguage,
    /** Pattern with `{n}`: what a screen reader says for the mark ("Footnote 2"). */
    val markPattern: String,
    /** Pattern with `{n}`: the title of the sheet ("Footnote 2"). */
    val sheetTitlePattern: String,
    /** The label of the button that closes the sheet. */
    val close: String,
) {
    fun mark(number: Int): String = markPattern.replace("{n}", number.toString())

    fun sheetTitle(number: Int): String = sheetTitlePattern.replace("{n}", number.toString())
}

fun footnoteCopy(language: AppLanguage): FootnoteCopy = when (language) {
    AppLanguage.RU -> FootnoteCopy(language, markPattern = "Сноска {n}", sheetTitlePattern = "Сноска {n}", close = "Закрыть")
    AppLanguage.EN -> FootnoteCopy(language, markPattern = "Footnote {n}", sheetTitlePattern = "Footnote {n}", close = "Close")
    AppLanguage.TG -> FootnoteCopy(language, markPattern = "Ҳошия {n}", sheetTitlePattern = "Ҳошия {n}", close = "Пӯшидан")
    AppLanguage.UZ -> FootnoteCopy(language, markPattern = "Izoh {n}", sheetTitlePattern = "Izoh {n}", close = "Yopish")
    AppLanguage.TR -> FootnoteCopy(language, markPattern = "Dipnot {n}", sheetTitlePattern = "Dipnot {n}", close = "Kapat")
}

@Composable
fun rememberFootnoteCopy(language: AppLanguage = LocalAppLanguage.current): FootnoteCopy =
    remember(language) { footnoteCopy(language) }
