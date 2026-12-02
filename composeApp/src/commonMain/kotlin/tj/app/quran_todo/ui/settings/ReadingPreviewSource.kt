package tj.app.quran_todo.ui.settings

import org.koin.mp.KoinPlatform
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.data.translation.BundledTranslations
import tj.app.quran_todo.data.translation.TranslationChoice
import tj.app.quran_todo.data.translation.TranslationEdition
import tj.app.quran_todo.domain.repository.QuranReferenceRepository

/**
 * The sample ayah of the live previews ("Text and font"): Al-Fatiha 1:2. The Arabic is the Uthmani text the reader shows; the
 * translation is the edition the person chose, read from the QuranEnc files that ship in the app (never altered; footnote marks `[N]`
 * stay in the text and are only styled where it is drawn, see `TranslationFootnotes.split`).
 */
object ReadingPreviewSource {
    const val SURAH = 1
    const val AYAH = 2

    /** The number of 1:2 in the whole Quran. */
    private const val GLOBAL_NUMBER = 2

    /** Al-Fatiha 1:2, as the reader draws it. */
    const val ARABIC = "ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَٰلَمِينَ"

    /**
     * The text of 1:2 in the edition chosen for [language]: from the bundled file when the edition ships in the app (no network), else
     * the way the reader loads it (a downloaded copy, or the network). Null when none of them has it: the preview then shows no translation.
     */
    suspend fun translation(language: AppLanguage): String? {
        val edition = TranslationChoice.selection.editionFor(language)
        bundledText(edition, BundledTranslations.shared)?.let { return it }
        return try {
            KoinPlatform.getKoin().get<QuranReferenceRepository>()
                .getAyahTranslations(SURAH, language, expectedCount = 7)[GLOBAL_NUMBER]
                ?.takeIf { it.isNotBlank() }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    /** The text of 1:2 of [edition] from the bundled files, or null when the edition is not bundled. */
    suspend fun bundledText(edition: TranslationEdition, bundled: BundledTranslations): String? {
        bundled.ensureLoaded()
        if (!bundled.has(edition.key)) return null
        return bundled.surah(edition.key, SURAH).firstOrNull { it.ayah == AYAH }?.text?.takeIf { it.isNotBlank() }
    }
}
