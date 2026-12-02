package tj.app.quran_todo.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage

/**
 * Strings of the Hijri date correction (task S) in the five app languages: the "Hijri correction" row of the settings, where a person
 * moves the date of the app by up to two days when their country starts Ramadan or the feasts on another day.
 */
@Immutable
data class SeasonCopy(
    val language: AppLanguage,
    val hijriOffsetTitle: String,
    val hijriOffsetEarlier: String,
    val hijriOffsetLater: String,
    /** A pattern with `{d}`: the short name of the correction a screen reader reads, for example "Hijri correction: +1". */
    val hijriOffsetValueFmt: String,
) {
    /** "+1", "-2" or "0": the correction as a short signed number. */
    fun signed(offset: Int): String = if (offset > 0) "+$offset" else offset.toString()

    fun valueDescription(offset: Int): String = hijriOffsetValueFmt.replace("{d}", signed(offset))
}

@Composable
fun rememberSeasonCopy(language: AppLanguage = LocalAppLanguage.current): SeasonCopy =
    remember(language) { seasonCopy(language) }

fun seasonCopy(language: AppLanguage): SeasonCopy = when (language) {
    AppLanguage.RU -> SeasonCopy(
        language = language,
        hijriOffsetTitle = "Поправка хиджры",
        hijriOffsetEarlier = "Сдвинуть дату на день назад",
        hijriOffsetLater = "Сдвинуть дату на день вперёд",
        hijriOffsetValueFmt = "Поправка хиджры: {d}",
    )
    AppLanguage.EN -> SeasonCopy(
        language = language,
        hijriOffsetTitle = "Hijri date correction",
        hijriOffsetEarlier = "Move the date one day back",
        hijriOffsetLater = "Move the date one day forward",
        hijriOffsetValueFmt = "Hijri date correction: {d}",
    )
    AppLanguage.TG -> SeasonCopy(
        language = language,
        hijriOffsetTitle = "Ислоҳи санаи ҳиҷрӣ",
        hijriOffsetEarlier = "Санаро як рӯз ба қафо ҷобаҷо кунед",
        hijriOffsetLater = "Санаро як рӯз ба пеш ҷобаҷо кунед",
        hijriOffsetValueFmt = "Ислоҳи санаи ҳиҷрӣ: {d}",
    )
    AppLanguage.UZ -> SeasonCopy(
        language = language,
        hijriOffsetTitle = "Hijriy sana tuzatmasi",
        hijriOffsetEarlier = "Sanani bir kun orqaga surish",
        hijriOffsetLater = "Sanani bir kun oldinga surish",
        hijriOffsetValueFmt = "Hijriy sana tuzatmasi: {d}",
    )
    AppLanguage.TR -> SeasonCopy(
        language = language,
        hijriOffsetTitle = "Hicri tarih düzeltmesi",
        hijriOffsetEarlier = "Tarihi bir gün geri al",
        hijriOffsetLater = "Tarihi bir gün ileri al",
        hijriOffsetValueFmt = "Hicri tarih düzeltmesi: {d}",
    )
}
