package tj.app.quran_todo.data.translation

import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.code

/**
 * «Ошибка в переводе»: the page of one ayah of a QuranEnc edition. It has QuranEnc's own form for remarks, so a report goes to the
 * publisher; we never edit the text ourselves. Null for an edition of another origin.
 */
object TranslationReport {
    /** Interface languages of quranenc.com that the app also has (`ru` has no interface there and answers 404). */
    private val siteLanguages = setOf("en", "tr", "tg", "uz")

    fun urlFor(edition: TranslationEdition, surah: Int, ayah: Int, language: AppLanguage): String? {
        if (edition.origin != TranslationOrigin.QURAN_ENC || edition.remoteId.isBlank()) return null
        val ui = language.code.takeIf { it in siteLanguages } ?: "en"
        return "https://quranenc.com/$ui/browse/${edition.remoteId}/$surah/$ayah"
    }
}
