package tj.app.quran_todo.ui.translation

import io.ktor.client.HttpClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform
import tj.app.quran_todo.common.analytics.AnalyticsEvents
import tj.app.quran_todo.common.analytics.AnalyticsParams
import tj.app.quran_todo.common.analytics.AppTelemetry
import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.data.quran.QuranText
import tj.app.quran_todo.data.translation.AyahPreviewRemote
import tj.app.quran_todo.data.translation.AyahPreviewResult
import tj.app.quran_todo.data.translation.AyahPreviewSource
import tj.app.quran_todo.data.translation.BundledTranslations
import tj.app.quran_todo.data.translation.TranslationEdition
import tj.app.quran_todo.data.translation.TranslationPicker
import tj.app.quran_todo.domain.repository.QuranReferenceRepository
import tj.app.quran_todo.ui.reader.cutBismillah

/**
 * What the new sheet "Translation" needs from the rest of the app, one door for Android and iOS: the Arabic of the example ayah,
 * its translation in any edition (bundled, stored, or one ayah over the network), the whole download that a choice starts, and the
 * four analytics events. Never throws.
 */
object TranslationPickerDoors {
    private val koin get() = KoinPlatform.getKoin()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val source: AyahPreviewSource by lazy {
        val remote = AyahPreviewRemote(koin.get<HttpClient>())
        AyahPreviewSource(local = ::localText, remote = remote::fetch)
    }

    /** The Arabic of [surah]:[ayah] as the reader draws it (without the bismillah line of the surah), or null. */
    suspend fun arabic(surah: Int, ayah: Int): String? = try {
        koin.get<QuranText>().ayah(surah, ayah)?.let { cutBismillah(surah, ayah, it.text).trim() }?.takeIf { it.isNotEmpty() }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    /** The text of the ayah in [edition]; `offline` when nothing could be had. */
    suspend fun translation(edition: TranslationEdition, surah: Int, ayah: Int): AyahPreviewResult = source.load(edition, surah, ayah)

    private suspend fun localText(edition: TranslationEdition, surah: Int, ayah: Int): String? {
        val bundled = BundledTranslations.shared
        bundled.ensureLoaded()
        if (bundled.has(edition.key)) {
            return bundled.surah(edition.key, surah).firstOrNull { it.ayah == ayah }?.text
        }
        val repository = koin.get<QuranReferenceRepository>()
        if (edition.key !in repository.downloadedTranslations()) return null
        return repository.getStoredTranslation(edition)[QuranFacts.firstAyahNumber(surah) + ayah - 1]
    }

    /**
     * Starts the whole download of [edition] when it is not on the phone and not already coming. It goes on when the sheet is closed;
     * [TranslationPicker.downloading] says what is coming now, the repository's `translationChanges` says when it is there.
     */
    fun startDownload(edition: TranslationEdition) {
        if (TranslationPicker.downloading.value.contains(edition.key)) return
        TranslationPicker.setDownloading(edition.key, true)
        scope.launch {
            try {
                val bundled = BundledTranslations.shared
                bundled.ensureLoaded()
                val repository = koin.get<QuranReferenceRepository>()
                if (!bundled.has(edition.key) && edition.key !in repository.downloadedTranslations()) {
                    repository.downloadWholeTranslation(edition)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // The reader still loads the surahs one by one; the card goes back to its size.
            } finally {
                TranslationPicker.setDownloading(edition.key, false)
            }
        }
    }

    // -- analytics -----------------------------------------------------------------------------------------------------------

    fun trackPreview(edition: TranslationEdition) = log(AnalyticsEvents.TRANSLATION_PREVIEW, edition)

    fun trackSelect(edition: TranslationEdition) = log(AnalyticsEvents.TRANSLATION_SELECT, edition)

    fun trackInfoOpen(edition: TranslationEdition) = log(AnalyticsEvents.TRANSLATION_INFO_OPEN, edition)

    fun trackLanguageOpen(languageCode: String) =
        AppTelemetry.logEvent(AnalyticsEvents.TRANSLATION_LANGUAGE_OPEN, mapOf(AnalyticsParams.LANGUAGE to languageCode))

    private fun log(event: String, edition: TranslationEdition) =
        AppTelemetry.logEvent(event, mapOf(AnalyticsParams.EDITION to edition.key, AnalyticsParams.LANGUAGE to edition.language.code))
}
