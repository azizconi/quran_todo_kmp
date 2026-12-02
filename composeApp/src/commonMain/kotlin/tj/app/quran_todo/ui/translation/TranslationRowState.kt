package tj.app.quran_todo.ui.translation

/** What a translation row says about the edition (the sheet of editions, the section "Translations" of the downloads). */
enum class TranslationOffer {
    /** Bundled in the app, nothing newer: "On this device", no size, no download, no delete. */
    ON_DEVICE,

    /** On the phone, but QuranEnc has a newer version: "Update available" and the button to download it. */
    UPDATE_AVAILABLE,

    /** Downloaded whole (not bundled): "Downloaded" and the button to delete. */
    DOWNLOADED,

    /** Not on the phone: "Download whole · size". */
    DOWNLOADABLE,
}

/** The rules of the rows of translations that depend on whether the edition ships inside the app (pure, for tests). */
object TranslationRowState {
    fun offer(bundled: Boolean, complete: Boolean, updateAvailable: Boolean): TranslationOffer = when {
        (bundled || complete) && updateAvailable -> TranslationOffer.UPDATE_AVAILABLE
        bundled -> TranslationOffer.ON_DEVICE
        complete -> TranslationOffer.DOWNLOADED
        else -> TranslationOffer.DOWNLOADABLE
    }

    /** A bundled edition cannot be deleted: it falls back to the file inside the app. */
    fun canDelete(bundled: Boolean, complete: Boolean): Boolean = complete && !bundled

    /**
     * The section "Translations" of the downloads: the chosen edition is always there; another one only when it can be deleted
     * (downloaded, not bundled) or has an update. The bundled ones that are not chosen are not listed (they are always there).
     */
    fun listed(bundled: Boolean, chosen: Boolean, complete: Boolean, updateAvailable: Boolean): Boolean =
        chosen || canDelete(bundled, complete) || (bundled && updateAvailable)

    /** "Download the translation with the audio" means nothing for a bundled edition: the row is hidden. */
    fun showsWithTranslationSwitch(chosenBundled: Boolean): Boolean = !chosenBundled
}
