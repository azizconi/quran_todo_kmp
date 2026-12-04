package tj.app.quran_todo.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage

/** Words of the list-detail screens on big windows (ADAPTIVE_PLAN stage 2): the button of the surah list and the empty detail. */
class PanesCopy(
    /** The button that slides the list of surahs in (tablet upright). */
    val surahsButton: String,
    /** The empty detail of the Quran tab. */
    val chooseSurah: String,
    /** The empty detail of the settings. */
    val chooseSection: String,
    /** Spoken name of the scrim that closes the list. */
    val closeList: String,
)

fun panesCopy(language: AppLanguage): PanesCopy = when (language) {
    AppLanguage.RU -> PanesCopy("Суры", "Выберите суру", "Выберите раздел", "Закрыть список")
    AppLanguage.EN -> PanesCopy("Surahs", "Choose a surah", "Choose a section", "Close the list")
    AppLanguage.TG -> PanesCopy("Сураҳо", "Сураро интихоб кунед", "Бахшро интихоб кунед", "Рӯйхатро пӯшед")
    AppLanguage.UZ -> PanesCopy("Suralar", "Surani tanlang", "Bo'limni tanlang", "Ro'yxatni yoping")
    AppLanguage.TR -> PanesCopy("Sureler", "Bir sure seçin", "Bir bölüm seçin", "Listeyi kapat")
}

@Composable
fun rememberPanesCopy(): PanesCopy {
    val language = LocalAppLanguage.current
    return remember(language) { panesCopy(language) }
}
