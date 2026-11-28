package tj.app.quran_todo.data.translation

import tj.app.quran_todo.common.i18n.AppLanguage

/**
 * What the welcome for people who updated says about the translation (phase 5, C): the translation of [language] was changed to
 * [newEditionKey] by the second step of the migration. [previousKey] is the edition they had before (the old default) and
 * [canKeepPrevious] says whether it may be offered again on this platform ("Keep the old one" is not offered where the edition is not
 * allowed: on iOS the Tanzil editions are not). The old key is kept in the settings either way, so "Keep" is a real way back.
 */
class TranslationUpgradeOffer(
    val language: AppLanguage,
    val newEditionKey: String,
    val newEditionName: String,
    val previousKey: String?,
    val canKeepPrevious: Boolean,
    /** The name of the previous edition (for the button "Keep ..."); null when there is none. */
    val previousEditionName: String? = null,
)

/**
 * Where the welcome asks for the translation offer and where it sends the answer. Package T implements it on top of the migration
 * state; until then [NoTranslationUpgrade] answers "nothing to say", so the welcome shows no translation line.
 */
interface TranslationUpgradeSource {
    /** The offer for the person's language, or null when the migration did not change their translation. */
    suspend fun offer(): TranslationUpgradeOffer?

    /** The person asked to keep the previous edition: it becomes their choice again. */
    suspend fun keepPrevious(offer: TranslationUpgradeOffer)
}

/** The stub of package K: nothing was upgraded. */
object NoTranslationUpgrade : TranslationUpgradeSource {
    override suspend fun offer(): TranslationUpgradeOffer? = null

    override suspend fun keepPrevious(offer: TranslationUpgradeOffer) = Unit
}
