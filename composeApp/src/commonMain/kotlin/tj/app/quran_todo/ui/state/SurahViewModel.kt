package tj.app.quran_todo.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.ktor.util.date.getTimeMillis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import tj.app.quran_todo.data.database.dao.AyahNoteDao
import tj.app.quran_todo.data.database.entity.todo.AyahNoteEntity
import tj.app.quran_todo.data.translation.TranslationChoice
import tj.app.quran_todo.domain.use_case.GetAyahTranslationsUseCase
import tj.app.quran_todo.domain.use_case.GetChapterNamesUseCase
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.domain.model.ChapterNameModel

class SurahViewModel(
    private val ayahNoteDao: AyahNoteDao,
    private val getChapterNamesUseCase: GetChapterNamesUseCase,
    private val getAyahTranslationsUseCase: GetAyahTranslationsUseCase,
) : ViewModel() {

    private val _ayahTranslations = MutableStateFlow<Map<Int, String>>(emptyMap())
    val ayahTranslations: StateFlow<Map<Int, String>> = _ayahTranslations.asStateFlow()

    private val _ayahFootnotes = MutableStateFlow<Map<Int, String>>(emptyMap())

    /**
     * The QuranEnc footnotes of the loaded translation by global ayah number (task F4b): the string of QuranEnc, parsed by
     * `TranslationFootnotes.parse` where it is shown. It is set before [ayahTranslations], so a screen that sees the text has its notes.
     */
    val ayahFootnotes: StateFlow<Map<Int, String>> = _ayahFootnotes.asStateFlow()

    private val _translationFailedSurah = MutableStateFlow<Int?>(null)

    /**
     * Number of the surah whose translation could not be loaded by the last [loadTranslations] (offline, a
     * server error), or null: nothing failed, or a new load has started. A reader shows its "Retry" hint
     * when this is its own surah.
     */
    val translationFailedSurah: StateFlow<Int?> = _translationFailedSurah.asStateFlow()

    private val _chapterNames = MutableStateFlow<Map<Int, ChapterNameModel>>(emptyMap())
    val chapterNames: StateFlow<Map<Int, ChapterNameModel>> = _chapterNames.asStateFlow()

    /** The surah, the language of the interface and the key of the edition that was asked for: another edition is another request. */
    private var lastLoaded: Triple<Int, AppLanguage, String>? = null
    private var lastChapterLanguage: AppLanguage? = null
    private var translationJob: Job? = null
    private var chapterNamesJob: Job? = null

    /** [force] is the explicit "Retry": it also goes through the failed-request memory of the repository. */
    fun loadTranslations(
        surahNumber: Int,
        language: AppLanguage,
        expectedCount: Int,
        force: Boolean = false,
    ) {
        val request = Triple(surahNumber, language, TranslationChoice.selection.editionFor(language).key)
        if (!force &&
            lastLoaded == request &&
            _ayahTranslations.value.isNotEmpty() &&
            (_ayahTranslations.value.size == expectedCount || expectedCount <= 0)
        ) {
            return
        }
        val sameRequest = lastLoaded == request
        lastLoaded = request
        _ayahTranslations.value = emptyMap()
        _ayahFootnotes.value = emptyMap()
        // The "failed" mark stays while the same surah is quietly asked for again (the repository answers at
        // once from its memory of failures), so the retry hint does not blink; a new surah or a retry clears it.
        if (force || !sameRequest) _translationFailedSurah.value = null
        translationJob?.cancel()

        translationJob = viewModelScope.launch(Dispatchers.IO) {
            val translations = getAyahTranslationsUseCase(
                surahNumber = surahNumber,
                language = language,
                expectedCount = expectedCount,
                force = force,
            )
            if (lastLoaded != request) return@launch
            val footnotes = if (translations.isEmpty()) {
                emptyMap()
            } else {
                runCatching { getAyahTranslationsUseCase.footnotes(surahNumber, language, expectedCount) }.getOrDefault(emptyMap())
            }
            if (lastLoaded != request) return@launch
            _ayahFootnotes.value = footnotes
            _ayahTranslations.value = translations
            _translationFailedSurah.value = if (translations.isEmpty()) surahNumber else null
        }
    }

    fun loadChapterNames(language: AppLanguage) {
        if (lastChapterLanguage == language && _chapterNames.value.isNotEmpty()) return
        lastChapterLanguage = language
        chapterNamesJob?.cancel()
        chapterNamesJob = viewModelScope.launch(Dispatchers.IO) {
            val names = getChapterNamesUseCase(language)
            if (lastChapterLanguage != language) return@launch
            _chapterNames.value = names
        }
    }

    fun upsertNote(ayahNumber: Int, surahNumber: Int, note: String) {
        viewModelScope.launch(Dispatchers.IO) {
            if (note.isBlank()) {
                ayahNoteDao.getByAyahNumber(ayahNumber)?.let { ayahNoteDao.delete(it) }
            } else {
                ayahNoteDao.upsert(
                    AyahNoteEntity(
                        ayahNumber = ayahNumber,
                        surahNumber = surahNumber,
                        note = note.trim(),
                        updatedAt = getTimeMillis()
                    )
                )
            }
        }
    }
}
