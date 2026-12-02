package tj.app.quran_todo.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage

/** Strings of the inline hints (one quiet line on a screen) in the five app languages. */
@Immutable
data class HintsCopy(
    /** Content description of the "×" on a hint. */
    val dismiss: String,
)

@Composable
fun rememberHintsCopy(language: AppLanguage = LocalAppLanguage.current): HintsCopy = remember(language) { hintsCopy(language) }

fun hintsCopy(language: AppLanguage): HintsCopy = when (language) {
    AppLanguage.RU -> HintsCopy(
        dismiss = "Скрыть подсказку",
    )
    AppLanguage.EN -> HintsCopy(
        dismiss = "Hide this tip",
    )
    AppLanguage.TG -> HintsCopy(
        dismiss = "Пинҳон кардани маслиҳат",
    )
    AppLanguage.UZ -> HintsCopy(
        dismiss = "Maslahatni yashirish",
    )
    AppLanguage.TR -> HintsCopy(
        dismiss = "İpucunu gizle",
    )
}
