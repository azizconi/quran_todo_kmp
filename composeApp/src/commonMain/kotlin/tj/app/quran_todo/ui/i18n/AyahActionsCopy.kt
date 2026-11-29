package tj.app.quran_todo.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage

/**
 * Strings of the row of actions under a tapped ayah of the text reader (UX_PLAN U19) and of the one-time question about the
 * translation (U22). The Tajik, Uzbek and Turkish wording should be checked by a native speaker.
 */
@Immutable
data class AyahActionsCopy(
    val listen: String,
    val repeat: String,
    val more: String,
    val offerQuestion: String,
    val yes: String,
    val no: String,
)

@Composable
fun rememberAyahActionsCopy(language: AppLanguage = LocalAppLanguage.current): AyahActionsCopy =
    remember(language) { ayahActionsCopy(language) }

fun ayahActionsCopy(language: AppLanguage): AyahActionsCopy = when (language) {
    AppLanguage.RU -> AyahActionsCopy(
        listen = "Слушать", repeat = "Повтор", more = "Ещё",
        offerQuestion = "Перевод включается кнопкой «Aa»", yes = "Понятно", no = "Нет",
    )
    AppLanguage.EN -> AyahActionsCopy(
        listen = "Listen", repeat = "Repeat", more = "More",
        offerQuestion = "Turn the translation on with the “Aa” button", yes = "Got it", no = "No",
    )
    AppLanguage.TG -> AyahActionsCopy(
        listen = "Шунидан", repeat = "Такрор", more = "Бештар",
        offerQuestion = "Тарҷума бо тугмаи «Aa» фаъол мешавад", yes = "Фаҳмидам", no = "Не",
    )
    AppLanguage.UZ -> AyahActionsCopy(
        listen = "Tinglash", repeat = "Takror", more = "Yana",
        offerQuestion = "Tarjima “Aa” tugmasi orqali yoqiladi", yes = "Tushunarli", no = "Yo'q",
    )
    AppLanguage.TR -> AyahActionsCopy(
        listen = "Dinle", repeat = "Tekrar", more = "Diğer",
        offerQuestion = "Çeviri “Aa” düğmesiyle açılır", yes = "Anladım", no = "Hayır",
    )
}
