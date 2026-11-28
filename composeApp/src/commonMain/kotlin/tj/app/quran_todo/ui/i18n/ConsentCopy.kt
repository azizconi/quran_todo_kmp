package tj.app.quran_todo.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage

/**
 * The honest line about the anonymous statistics (phase 5, B): what it is for, what it never holds, and where to turn it off. It sits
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
        toggle = "Помочь улучшить приложение",
        body = "Помогите понять, чем пользуются в приложении. Анонимно: без заметок, текста и вашего имени. Выключить — в Настройках.",
    )

    AppLanguage.EN -> ConsentCopy(
        toggle = "Help improve the app",
        body = "Help us understand what is used in the app. Anonymous: no notes, no text, no name. You can turn it off in Settings.",
    )

    AppLanguage.TG -> ConsentCopy(
        toggle = "Кӯмак ба беҳтар шудани барнома",
        body = "Ба мо кӯмак кунед, то бифаҳмем, ки аз барнома чӣ истифода мешавад. Беном: бе ёддошт, матн ва номи шумо. Дар Танзимот хомӯш кардан мумкин аст.",
    )

    AppLanguage.UZ -> ConsentCopy(
        toggle = "Ilovani yaxshilashga yordam berish",
        body = "Ilovadan nimalar ishlatilishini tushunishga yordam bering. Anonim: eslatmalar, matn va ismingizsiz. Sozlamalarda o‘chirish mumkin.",
    )

    AppLanguage.TR -> ConsentCopy(
        toggle = "Uygulamanın gelişmesine yardım et",
        body = "Uygulamada nelerin kullanıldığını anlamamıza yardım edin. Anonim: not, metin ve adınız olmadan. Ayarlar’dan kapatabilirsiniz.",
    )
}
