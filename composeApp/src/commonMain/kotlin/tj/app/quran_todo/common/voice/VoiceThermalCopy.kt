package tj.app.quran_todo.common.voice

import tj.app.quran_todo.common.i18n.AppLanguage

/** One line shown when listening is paused because the phone is too hot (iOS reads it from the shared framework). */
object VoiceThermalCopy {
    fun paused(language: AppLanguage): String = when (language) {
        AppLanguage.RU -> "Телефон сильно нагрелся, слушание на паузе. Дайте ему остыть и продолжите."
        AppLanguage.EN -> "The phone is very hot, so listening is paused. Let it cool down, then go on."
        AppLanguage.TG -> "Телефон хеле гарм шуд, гӯш кардан таваққуф шуд. Бигзор хунук шавад ва давом диҳед."
        AppLanguage.UZ -> "Telefon juda qizib ketdi, tinglash to‘xtatildi. Sovishini kuting va davom eting."
        AppLanguage.TR -> "Telefon çok ısındı, dinleme duraklatıldı. Soğumasını bekleyin, sonra devam edin."
    }
}
