package tj.app.quran_todo.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage

/**
 * The honest line about the anonymous statistics (phase 5, B): what it never holds and where to turn it off, in two short lines. It sits
 * next to a switch that is OFF by default ([DEFAULT_ON]). The Tajik, Uzbek and Turkish lines are to be checked by native speakers.
 */
@Immutable
class ConsentCopy(
    /** The label of the switch. */
    val toggle: String,
    /** The explanation under the switch. */
    val body: String,
) {
    companion object {
        /** The switch is off until the person turns it on: consent is never assumed. */
        const val DEFAULT_ON = false
    }
}

@Composable
fun rememberConsentCopy(language: AppLanguage = LocalAppLanguage.current): ConsentCopy = remember(language) { consentCopy(language) }

fun consentCopy(language: AppLanguage): ConsentCopy = when (language) {
    AppLanguage.RU -> ConsentCopy(
        toggle = "Отправлять обезличенную статистику (без имени)",
        body = "Анонимно: без заметок, текста и имени. Выключить — в Настройках.",
    )

    AppLanguage.EN -> ConsentCopy(
        toggle = "Send anonymous statistics (no name)",
        body = "Anonymous: no notes, text or name. Turn off in Settings.",
    )

    AppLanguage.TG -> ConsentCopy(
        toggle = "Омори беном фиристодан",
        body = "Беном: бе ёддошт, матн ва ном. Дар Танзимот хомӯш кунед.",
    )

    AppLanguage.UZ -> ConsentCopy(
        toggle = "Anonim statistikani yuborish (ismsiz)",
        body = "Anonim: eslatma, matn va ismsiz. Sozlamalarda o‘chirish mumkin.",
    )

    AppLanguage.TR -> ConsentCopy(
        toggle = "Anonim istatistik gönder (adsız)",
        body = "Anonim: not, metin ve ad yok. Ayarlar’dan kapatabilirsiniz.",
    )
}
