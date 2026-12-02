package tj.app.quran_todo.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage

/**
 * Strings of the expanded player that gathered the audio choices from the settings (task U20): the reciter row, the one "Repeat"
 * block with its three modes, and "next ayah automatically". In this UI the audio loop is always called "Repeat" (RU: «Повтор»).
 */
@Immutable
data class PlayerRepeatCopy(
    val reciterRow: String,
    val modeNone: String,
    val ayahHint: String,
    val passageHint: String,
) {
}

@Composable
fun rememberPlayerRepeatCopy(language: AppLanguage = LocalAppLanguage.current): PlayerRepeatCopy =
    remember(language) { playerRepeatCopy(language) }

fun playerRepeatCopy(language: AppLanguage): PlayerRepeatCopy = when (language) {
    AppLanguage.RU -> PlayerRepeatCopy(
        reciterRow = "Чтец",
        modeNone = "Нет",
        ayahHint = "Каждый аят звучит столько раз, сколько выбрано.",
        passageHint = "Звучит выбранный отрывок, снова и снова.",
    )
    AppLanguage.EN -> PlayerRepeatCopy(
        reciterRow = "Reciter",
        modeNone = "Off",
        ayahHint = "Every ayah plays as many times as chosen.",
        passageHint = "The chosen passage plays again and again.",
    )
    AppLanguage.TG -> PlayerRepeatCopy(
        reciterRow = "Қорӣ",
        modeNone = "Не",
        ayahHint = "Ҳар оят ҳамон қадар бор садо медиҳад, ки интихоб шудааст.",
        passageHint = "Порчаи интихобшуда бори дигар ва дигар садо медиҳад.",
    )
    AppLanguage.UZ -> PlayerRepeatCopy(
        reciterRow = "Qori",
        modeNone = "Yo‘q",
        ayahHint = "Har bir oyat tanlangan marta yangraydi.",
        passageHint = "Tanlangan parcha qayta-qayta yangraydi.",
    )
    AppLanguage.TR -> PlayerRepeatCopy(
        reciterRow = "Kâri",
        modeNone = "Yok",
        ayahHint = "Her ayet seçilen sayıda çalınır.",
        passageHint = "Seçilen bölüm tekrar tekrar çalınır.",
    )
}
