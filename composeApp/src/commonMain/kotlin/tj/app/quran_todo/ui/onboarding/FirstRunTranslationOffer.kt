package tj.app.quran_todo.ui.onboarding

import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.data.translation.TextLanguage
import tj.app.quran_todo.data.translation.TranslationCatalog
import tj.app.quran_todo.data.translation.TranslationChoice
import tj.app.quran_todo.data.translation.TranslationChoiceStore
import tj.app.quran_todo.data.translation.TranslationEdition
import tj.app.quran_todo.data.translation.TranslationPickerModel
import tj.app.quran_todo.ui.settings.ReadingPreviewSource

/**
 * Stage 7 of docs/redesign/MORE_LANGUAGES_PLAN.md: the first run offers, with one tap on the step "Language and text", the
 * translation in the language of the phone or of its country when it differs from the language of the interface (a phone in Urdu,
 * or a phone in English in Pakistan: "Translation: Urdu"). Only editions on offer ([TranslationCatalog.offered]: approved), the main
 * one of the language. Without network the choice is taken back and the bundled edition of the interface stays; the picker keeps
 * the language "for you" for later.
 */
object FirstRunTranslationOffer {
    /** The main edition of the first language of the phone or its region that has editions on offer and is not the interface's; null when none. */
    fun edition(
        ui: AppLanguage,
        deviceTags: List<String>,
        region: String?,
        languages: List<TextLanguage> = TranslationCatalog.textLanguages(),
        editionsIn: (TextLanguage) -> List<TranslationEdition> = TranslationCatalog::editionsIn,
    ): TranslationEdition? {
        val available = languages.filter { editionsIn(it).isNotEmpty() }.toSet()
        val language = TranslationPickerModel.suggested(ui, deviceTags, region, available).firstOrNull() ?: return null
        return editionsIn(language).firstOrNull()
    }

    /** [edition] with the catalog of this phone (Swift sees no default arguments). */
    fun forDevice(ui: AppLanguage, deviceTags: List<String>, region: String?): TranslationEdition? = edition(ui, deviceTags, region)

    /** True when [offer] is what the interface in [ui] shows now (the tap was made). */
    fun isTaken(ui: AppLanguage, offer: TranslationEdition, store: TranslationChoiceStore = TranslationChoice.store): Boolean =
        store.editionFor(ui).key == offer.key

    /**
     * The tap: [offer] becomes the translation of the interface in [ui], and [sample] (the text of the preview ayah, loaded the way
     * the reader loads it) must come; when it does not (no network), the choice is taken back and false is returned.
     */
    suspend fun take(
        ui: AppLanguage,
        offer: TranslationEdition,
        store: TranslationChoiceStore = TranslationChoice.store,
        sample: suspend () -> String?,
    ): Boolean {
        store.select(ui, offer)
        if (!sample().isNullOrBlank()) return true
        store.clear(ui)
        return false
    }

    /** [take] with the preview ayah of the step (1:2), for both platforms. */
    suspend fun takeWithPreview(ui: AppLanguage, offer: TranslationEdition): Boolean =
        take(ui, offer) { ReadingPreviewSource.translation(ui) }

    /** The second tap: back to the bundled edition of the interface. */
    fun undo(ui: AppLanguage, store: TranslationChoiceStore = TranslationChoice.store) = store.clear(ui)
}
