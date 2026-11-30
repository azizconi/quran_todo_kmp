package tj.app.quran_todo.data.translation

import tj.app.quran_todo.common.analytics.AnalyticsEvents
import tj.app.quran_todo.common.analytics.AnalyticsParams
import tj.app.quran_todo.common.analytics.AnalyticsValues
import tj.app.quran_todo.common.analytics.AppTelemetry
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.code
import tj.app.quran_todo.sources.DataSources
import tj.app.quran_todo.sources.SourceProfile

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
 * Where the welcome asks for the translation offer and where it sends the answer. [StoredTranslationUpgrade] implements it on top of
 * the state of [TranslationMigrationV2]; [NoTranslationUpgrade] answers "nothing to say" (tests, previews).
 */
interface TranslationUpgradeSource {
    /** The offer for the person's language, or null when the migration did not change their translation. */
    suspend fun offer(): TranslationUpgradeOffer?

    /** The person asked to keep the previous edition: it becomes their choice again. */
    suspend fun keepPrevious(offer: TranslationUpgradeOffer)
}

/** Nothing was upgraded. */
object NoTranslationUpgrade : TranslationUpgradeSource {
    override suspend fun offer(): TranslationUpgradeOffer? = null

    override suspend fun keepPrevious(offer: TranslationUpgradeOffer) = Unit
}

/**
 * The real source: the offer exists for the language of the app when the second step moved its translation and the choice is still the
 * new bundled edition. A retired edition (Tajik Ayati) cannot come back; elsewhere "keep" is offered only when the [profile] allows the old edition.
 */
class StoredTranslationUpgrade(
    private val choices: TranslationChoiceStore,
    private val readPrevious: () -> String?,
    private val writePrevious: (String) -> Unit,
    private val language: () -> AppLanguage,
    private val profile: () -> SourceProfile = { DataSources.profile },
) : TranslationUpgradeSource {
    override suspend fun offer(): TranslationUpgradeOffer? {
        val language = language()
        // A person who picked a retired edition by hand (Diyanet, Ozturk, Porokhova) is moved now, and the welcome says so once.
        val moved = choices.moveRetiredChoices()
        if (moved.isNotEmpty()) {
            writePrevious(PreviousEditions.encode(PreviousEditions.decode(readPrevious()) + moved))
            moved.forEach { (code, key) ->
                AppTelemetry.logEvent(
                    AnalyticsEvents.TRANSLATION_MIGRATED,
                    mapOf(AnalyticsParams.LANGUAGE to code, AnalyticsParams.FROM_ORIGIN to AnalyticsValues.ORIGIN_RETIRED),
                )
            }
        }
        val previousKey = PreviousEditions.decode(readPrevious())[language.code] ?: return null
        val previous = TranslationCatalog.byKey(previousKey) ?: return null
        val current = choices.editionFor(language)
        // The person already picked something else: nothing to say.
        if (current.key != TranslationCatalog.defaultFor(previous.appLanguage ?: language).key) return null
        return TranslationUpgradeOffer(
            language = language,
            newEditionKey = current.key,
            newEditionName = current.name.of(language),
            previousKey = previous.key,
            // A retired edition (Ayati, Tajik: confirmed errors) has no way back.
            canKeepPrevious = !TranslationCatalog.isRetired(previous) && profile().translationAllowed(previous),
            previousEditionName = previous.name.of(language),
        )
    }

    override suspend fun keepPrevious(offer: TranslationUpgradeOffer) {
        val key = offer.previousKey ?: return
        if (!offer.canKeepPrevious) return
        val edition = TranslationCatalog.byKey(key) ?: return
        choices.select(offer.language, edition)
        writePrevious(PreviousEditions.encode(PreviousEditions.decode(readPrevious()) - offer.language.code))
        AppTelemetry.logEvent(AnalyticsEvents.TRANSLATION_KEPT_PREVIOUS, mapOf(AnalyticsParams.LANGUAGE to offer.language.code))
    }
}
