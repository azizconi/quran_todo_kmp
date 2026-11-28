package tj.app.quran_todo.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.ui.share.ShareTemplate

/** The words of the card "Share an ayah" in the five app languages. The Tajik, Uzbek and Turkish lines are to be checked by native speakers. */
@Immutable
class ShareCardCopy(
    val title: String,
    /** The button that sends the picture. */
    val share: String,
    /** The title of the system chooser. */
    val chooserTitle: String,
    /** The picture could not be made. */
    val failed: String,
    /** Pattern with `{reference}`: what a screen reader says for the card. */
    private val cardDescriptionFormat: String,
    /** Pattern with `{name}`: the line of the source under the translation. */
    private val sourceFormat: String,
    private val templateNames: List<String>,
) {
    fun templateName(template: ShareTemplate): String = templateNames[template.ordinal]

    fun cardDescription(reference: String): String = cardDescriptionFormat.replace("{reference}", reference)

    fun source(name: String): String = sourceFormat.replace("{name}", name)
}

@Composable
fun rememberShareCardCopy(language: AppLanguage = LocalAppLanguage.current): ShareCardCopy = remember(language) { shareCardCopy(language) }

fun shareCardCopy(language: AppLanguage): ShareCardCopy = when (language) {
    AppLanguage.RU -> ShareCardCopy(
        title = "Карточка аята",
        share = "Поделиться",
        chooserTitle = "Поделиться аятом",
        failed = "Не удалось подготовить карточку",
        cardDescriptionFormat = "Карточка с аятом {reference}",
        sourceFormat = "Перевод: {name}",
        // DARK, PAPER, EMERALD, ARABIC_ONLY, BLUR, MINIMAL
        templateNames = listOf("Ночь", "Бумага", "Изумруд", "Только арабский", "Размытие", "Минимализм"),
    )

    AppLanguage.EN -> ShareCardCopy(
        title = "Ayah card",
        share = "Share",
        chooserTitle = "Share the ayah",
        failed = "The card could not be made",
        cardDescriptionFormat = "Card with the ayah {reference}",
        sourceFormat = "Translation: {name}",
        templateNames = listOf("Night", "Paper", "Emerald", "Arabic only", "Blur", "Minimal"),
    )

    AppLanguage.TG -> ShareCardCopy(
        title = "Корти оят",
        share = "Мубодила",
        chooserTitle = "Мубодилаи оят",
        failed = "Корт омода нашуд",
        cardDescriptionFormat = "Корт бо ояти {reference}",
        sourceFormat = "Тарҷума: {name}",
        templateNames = listOf("Шаб", "Коғаз", "Зумуррад", "Танҳо арабӣ", "Норавшан", "Содда"),
    )

    AppLanguage.UZ -> ShareCardCopy(
        title = "Oyat kartochkasi",
        share = "Ulashish",
        chooserTitle = "Oyatni ulashish",
        failed = "Kartochkani tayyorlab bo‘lmadi",
        cardDescriptionFormat = "{reference} oyati kartochkasi",
        sourceFormat = "Tarjima: {name}",
        templateNames = listOf("Tun", "Qog‘oz", "Zumrad", "Faqat arabcha", "Xira", "Minimal"),
    )

    AppLanguage.TR -> ShareCardCopy(
        title = "Ayet kartı",
        share = "Paylaş",
        chooserTitle = "Ayeti paylaş",
        failed = "Kart hazırlanamadı",
        cardDescriptionFormat = "{reference} ayetinin kartı",
        sourceFormat = "Meal: {name}",
        templateNames = listOf("Gece", "Kâğıt", "Zümrüt", "Yalnızca Arapça", "Bulanık", "Sade"),
    )
}
