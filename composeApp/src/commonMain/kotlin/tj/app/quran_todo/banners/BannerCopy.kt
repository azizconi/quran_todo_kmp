package tj.app.quran_todo.banners

import tj.app.quran_todo.common.i18n.AppLanguage

/** The words of the banner card that are ours, not the file's: the label of the cross (the banner hides for good, not "until tomorrow"). */
object BannerCopy {
    fun hide(language: AppLanguage): String = when (language) {
        AppLanguage.RU -> "Скрыть"
        AppLanguage.EN -> "Hide"
        AppLanguage.TG -> "Пинҳон кардан"
        AppLanguage.UZ -> "Yashirish"
        AppLanguage.TR -> "Gizle"
    }

    /** The code `banners.json` keys its texts by. */
    fun code(language: AppLanguage): String = language.name.lowercase()
}
