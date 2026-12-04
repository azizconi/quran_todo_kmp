package tj.app.quran_todo.ui.i18n

import androidx.compose.runtime.Immutable
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.ui.mushaf.MushafViewMode

/**
 * Words of the view modes of the mushaf on wide windows (adaptive stage 2): the menu «Вид», its five modes, the tabs of the meanings
 * pane and the few labels around it. Plain short words. The Tajik, Uzbek and Turkish wording should be checked by a native speaker.
 */
@Immutable
data class MushafViewCopy(
    val menuTitle: String,
    val spread: String,
    val single: String,
    val meanings: String,
    val large: String,
    val memorize: String,
    val tabTranslation: String,
    val tabTafsir: String,
    val tabWords: String,
    val tapAyahHint: String,
    val paneSize: String,
    val previousPage: String,
    val nextPage: String,
    val noTranslation: String,
) {
    fun label(mode: MushafViewMode): String = when (mode) {
        MushafViewMode.SPREAD -> spread
        MushafViewMode.SINGLE -> single
        MushafViewMode.MEANINGS -> meanings
        MushafViewMode.LARGE -> large
        MushafViewMode.MEMORIZE -> memorize
    }
}

fun mushafViewCopy(language: AppLanguage): MushafViewCopy = when (language) {
    AppLanguage.RU -> MushafViewCopy(
        menuTitle = "Вид", spread = "Разворот", single = "Одна страница", meanings = "Страница и смыслы", large = "Крупно",
        memorize = "Заучивание", tabTranslation = "Перевод", tabTafsir = "Тафсир", tabWords = "Слова",
        tapAyahHint = "Коснитесь аята на странице", paneSize = "Размер панели",
        previousPage = "Прошлая страница", nextPage = "Следующая страница", noTranslation = "Перевода нет",
    )
    AppLanguage.EN -> MushafViewCopy(
        menuTitle = "View", spread = "Spread", single = "One page", meanings = "Page and meanings", large = "Large",
        memorize = "Memorize", tabTranslation = "Translation", tabTafsir = "Tafsir", tabWords = "Words",
        tapAyahHint = "Tap an ayah on the page", paneSize = "Panel size",
        previousPage = "Previous page", nextPage = "Next page", noTranslation = "No translation",
    )
    AppLanguage.TG -> MushafViewCopy(
        menuTitle = "Намоиш", spread = "Ду саҳифа", single = "Як саҳифа", meanings = "Саҳифа ва маънӣ", large = "Калон",
        memorize = "Аз бар кардан", tabTranslation = "Тарҷума", tabTafsir = "Тафсир", tabWords = "Калимаҳо",
        tapAyahHint = "Ба оят дар саҳифа ламс кунед", paneSize = "Андозаи лавҳа",
        previousPage = "Саҳифаи пешина", nextPage = "Саҳифаи оянда", noTranslation = "Тарҷума нест",
    )
    AppLanguage.UZ -> MushafViewCopy(
        menuTitle = "Ko‘rinish", spread = "Ikki sahifa", single = "Bir sahifa", meanings = "Sahifa va ma’nolar", large = "Katta",
        memorize = "Yodlash", tabTranslation = "Tarjima", tabTafsir = "Tafsir", tabWords = "So‘zlar",
        tapAyahHint = "Sahifadagi oyatga tegining", paneSize = "Panel o‘lchami",
        previousPage = "Oldingi sahifa", nextPage = "Keyingi sahifa", noTranslation = "Tarjima yo‘q",
    )
    AppLanguage.TR -> MushafViewCopy(
        menuTitle = "Görünüm", spread = "Çift sayfa", single = "Tek sayfa", meanings = "Sayfa ve anlamlar", large = "Büyük",
        memorize = "Ezberleme", tabTranslation = "Meal", tabTafsir = "Tefsir", tabWords = "Kelimeler",
        tapAyahHint = "Sayfadaki bir ayete dokunun", paneSize = "Panel boyutu",
        previousPage = "Önceki sayfa", nextPage = "Sonraki sayfa", noTranslation = "Meal yok",
    )
}
