package tj.app.quran_todo.data.translation

import tj.app.quran_todo.common.i18n.AppLanguage

/** Which way a script runs: Urdu, Arabic, Persian, Pashto, Uyghur and Sorani Kurdish run right to left. */
enum class WritingDirection { LTR, RTL }

/**
 * The language a translation is written in. It is not the language of the interface: the interface has five languages ([AppLanguage]),
 * the translations will have many more (docs/redesign/MORE_LANGUAGES_PLAN.md). The five languages of the interface are text languages
 * too, and [appLanguage] links them.
 *
 * @property code the ISO 639 code (`ur`, `kk`, `ar`), stable: it is never shown and never stored in place of an edition key.
 * @property nativeName the name of the language in itself (`اردو`, `Қазақша`), shown as the heading of its group in the picker.
 * @property direction the direction of the text under the ayah.
 * @property appLanguage the language of the interface with the same code, null for a language the interface does not have.
 */
class TextLanguage private constructor(
    val code: String,
    val nativeName: String,
    val direction: WritingDirection = WritingDirection.LTR,
    val appLanguage: AppLanguage? = null,
) {
    override fun equals(other: Any?): Boolean = other is TextLanguage && other.code == code

    override fun hashCode(): Int = code.hashCode()

    override fun toString(): String = code

    companion object {
        // The names match the language list of the settings, so a group in the picker reads the same as the language there.
        val EN = TextLanguage("en", "English", appLanguage = AppLanguage.EN)
        val RU = TextLanguage("ru", "Русский", appLanguage = AppLanguage.RU)
        val UZ = TextLanguage("uz", "O‘zbek", appLanguage = AppLanguage.UZ)
        val TG = TextLanguage("tg", "Тоҷикӣ", appLanguage = AppLanguage.TG)
        val TR = TextLanguage("tr", "Türkçe", appLanguage = AppLanguage.TR)

        /** Every known text language: the five of the interface first, then those of [GeneratedTextLanguages] (more languages). */
        val all: List<TextLanguage> = listOf(EN, RU, UZ, TG, TR) +
            GeneratedTextLanguages.rows.map { (code, name, rtl) ->
                TextLanguage(code, name, if (rtl) WritingDirection.RTL else WritingDirection.LTR)
            }

        private val byCode: Map<String, TextLanguage> = all.associateBy { it.code }

        /** The text language of an interface language. */
        fun of(language: AppLanguage): TextLanguage = all.first { it.appLanguage == language }

        /** The language with this ISO code, or null when the app does not know it. */
        fun byCode(code: String): TextLanguage? = byCode[code]
    }
}

/**
 * The direction of a piece of translation text, read from the text itself (its first letter of a script with a direction): the screens
 * that show a translation do not all know its edition, and a text in Urdu has to run right to left wherever it is shown, while the
 * screen around it stays in the direction of the interface.
 */
object TextDirectionOf {
    fun isRightToLeft(text: String): Boolean {
        for (char in text) {
            val code = char.code
            when {
                // Hebrew, Arabic, Syriac, Thaana, NKo, Samaritan, Arabic supplements and presentation forms.
                code in 0x0590..0x08FF || code in 0xFB1D..0xFDFF || code in 0xFE70..0xFEFF -> return true
                char.isLetter() -> return false
            }
        }
        return false
    }

    fun of(text: String): WritingDirection = if (isRightToLeft(text)) WritingDirection.RTL else WritingDirection.LTR
}
