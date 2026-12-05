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
    /** The row of the ayah sheet and the title of its page "Compare translations". */
    val compareTranslations: String,
    val readingNow: String,
    val readWithThis: String,
    val compareEmpty: String,
)

@Composable
fun rememberAyahActionsCopy(language: AppLanguage = LocalAppLanguage.current): AyahActionsCopy =
    remember(language) { ayahActionsCopy(language) }

fun ayahActionsCopy(language: AppLanguage): AyahActionsCopy = when (language) {
    AppLanguage.RU -> AyahActionsCopy(
        listen = "Слушать", repeat = "Повтор", more = "Ещё",
        offerQuestion = "Перевод включается кнопкой «Aa»", yes = "Понятно", no = "Нет",
        compareTranslations = "Сравнить переводы", readingNow = "Читаю сейчас", readWithThis = "Читать с этим",
        compareEmpty = "Нет переводов, доступных без интернета",
    )
    AppLanguage.EN -> AyahActionsCopy(
        listen = "Listen", repeat = "Repeat", more = "More",
        offerQuestion = "Turn the translation on with the “Aa” button", yes = "Got it", no = "No",
        compareTranslations = "Compare translations", readingNow = "Reading now", readWithThis = "Read with this",
        compareEmpty = "No translations available offline",
    )
    AppLanguage.TG -> AyahActionsCopy(
        listen = "Шунидан", repeat = "Такрор", more = "Бештар",
        offerQuestion = "Тарҷума бо тугмаи «Aa» фаъол мешавад", yes = "Фаҳмидам", no = "Не",
        compareTranslations = "Муқоисаи тарҷумаҳо", readingNow = "Ҳоло хонда истодаам", readWithThis = "Бо ин хондан",
        compareEmpty = "Тарҷумаҳои бе интернет дастрас нестанд",
    )
    AppLanguage.UZ -> AyahActionsCopy(
        listen = "Tinglash", repeat = "Takror", more = "Yana",
        offerQuestion = "Tarjima “Aa” tugmasi orqali yoqiladi", yes = "Tushunarli", no = "Yo'q",
        compareTranslations = "Tarjimalarni solishtirish", readingNow = "Hozir o‘qilmoqda", readWithThis = "Shu bilan o‘qish",
        compareEmpty = "Internetsiz mavjud tarjimalar yo‘q",
    )
    AppLanguage.TR -> AyahActionsCopy(
        listen = "Dinle", repeat = "Tekrar", more = "Diğer",
        offerQuestion = "Çeviri “Aa” düğmesiyle açılır", yes = "Anladım", no = "Hayır",
        compareTranslations = "Çevirileri karşılaştır", readingNow = "Şu an okunuyor", readWithThis = "Bununla oku",
        compareEmpty = "Çevrimdışı çeviri yok",
    )
}
