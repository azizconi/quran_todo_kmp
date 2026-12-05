package tj.app.quran_todo.ui.ayah

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform
import tj.app.quran_todo.common.analytics.AnalyticsValues
import tj.app.quran_todo.common.analytics.ReadingTelemetry
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LanguageStorage
import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.data.translation.BundledTranslations
import tj.app.quran_todo.data.translation.CompareRow
import tj.app.quran_todo.data.translation.CompareTranslationsModel
import tj.app.quran_todo.data.translation.TranslationCatalog
import tj.app.quran_todo.data.translation.TranslationChoice
import tj.app.quran_todo.data.translation.TranslationChoiceStore
import tj.app.quran_todo.data.translation.TranslationEdition
import tj.app.quran_todo.domain.repository.QuranReferenceRepository

/** What the sheet "Compare translations" shows: [loaded] is false until the texts are read. */
@Immutable
data class CompareUi(val loaded: Boolean, val rows: List<CompareRow>)

/**
 * "Compare translations" of one ayah: the text in every edition that is readable offline (bundled, or downloaded whole), the one
 * being read first. [useEdition] makes an edition the reading translation, the same way the picker of the settings does.
 */
class CompareTranslationsViewModel internal constructor(
    private val language: () -> AppLanguage,
    private val store: TranslationChoiceStore,
    private val textOf: suspend (TranslationEdition) -> String?,
    private val editions: () -> List<TranslationEdition>,
    private val log: (String) -> Unit,
) : ViewModel() {
    constructor(surah: Int, ayah: Int) : this(
        language = { LanguageStorage.getSavedLanguage() ?: LanguageStorage.getDeviceLanguage() },
        store = TranslationChoice.store,
        textOf = AppCompareTexts(surah, ayah)::textOf,
        editions = { TranslationCatalog.offered() },
        log = { ReadingTelemetry.logAyahAction(it, AnalyticsValues.PLACE_READER) },
    )

    private val state = MutableStateFlow(CompareUi(false, emptyList()))
    val ui: StateFlow<CompareUi> = state.asStateFlow()

    init {
        log(AnalyticsValues.AYAH_COMPARE_TRANSLATIONS)
        // Built again after every choice: the view model outlives the sheet (it is kept by ayah), so "Reading now" must follow.
        viewModelScope.launch { store.revision.collect { load() } }
    }

    private suspend fun load() {
        val interfaceLanguage = language()
        val rows = try {
            CompareTranslationsModel.rows(interfaceLanguage, store.editionFor(interfaceLanguage), editions(), textOf)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            emptyList()
        }
        state.value = CompareUi(true, rows)
    }

    /** Reads with [key] from now on. False when the edition is unknown or retired (nothing changes). */
    fun useEdition(key: String): Boolean {
        val edition = TranslationCatalog.byKey(key)?.takeUnless(TranslationCatalog::isRetired) ?: return false
        store.select(language(), edition)
        log(AnalyticsValues.AYAH_COMPARE_USE)
        return true
    }
}

/** The text of the ayah in an edition: from the bundled file, else from a copy stored whole; null when the phone has neither. */
internal class AppCompareTexts(private val surah: Int, private val ayah: Int) {
    private val global = QuranFacts.firstAyahNumber(surah) + ayah - 1
    private var downloaded: Set<String>? = null

    suspend fun textOf(edition: TranslationEdition): String? {
        val bundled = BundledTranslations.shared
        bundled.ensureLoaded()
        if (bundled.has(edition.key)) {
            return bundled.surah(edition.key, surah).firstOrNull { it.ayah == ayah }?.text
        }
        return try {
            val repository = KoinPlatform.getKoin().get<QuranReferenceRepository>()
            val keys = downloaded ?: repository.downloadedTranslations().also { downloaded = it }
            if (edition.key !in keys) null else repository.getStoredTranslation(edition)[global]
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
    }
}
