package tj.app.quran_todo.banners

import tj.app.quran_todo.common.i18n.AppLanguage

/** The banner language: the words themselves come from the file. */
object BannerCopy {
    /** The code `banners.json` keys its texts by. */
    fun code(language: AppLanguage): String = language.name.lowercase()
}
