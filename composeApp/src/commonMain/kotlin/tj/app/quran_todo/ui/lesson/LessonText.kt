package tj.app.quran_todo.ui.lesson

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.data.database.entity.quran.SurahWithAyahs
import tj.app.quran_todo.domain.model.ChapterNameModel
import tj.app.quran_todo.ui.state.HomeViewModel
import tj.app.quran_todo.ui.state.SurahViewModel

/**
 * Where the lesson gets the text of the Quran, the names of the surahs and the translation from: the two shared view models of the app,
 * seen through one small seam so that the lesson can be tested with plain fakes (the shared view models need a database).
 */
interface LessonText {
    /** The whole Quran with its ayahs; empty until it is loaded. */
    val completeQuran: Flow<List<SurahWithAyahs>>
    fun completeQuranNow(): List<SurahWithAyahs>

    /** The names of the surahs in Russian by number (the list the home screen shows). */
    val surahNames: Flow<Map<Int, String>>
    fun surahNamesNow(): Map<Int, String>

    val chapterNames: StateFlow<Map<Int, ChapterNameModel>>
    val translations: StateFlow<Map<Int, String>>
    val footnotes: StateFlow<Map<Int, String>>
    val translationFailedSurah: StateFlow<Int?>

    fun loadChapterNames(language: AppLanguage)
    fun loadTranslations(surah: Int, language: AppLanguage, expectedCount: Int, force: Boolean)
}

/** [LessonText] over the shared [HomeViewModel] and [SurahViewModel]. */
class SharedLessonText(
    private val home: HomeViewModel,
    private val surahViewModel: SurahViewModel,
) : LessonText {
    init {
        // The lesson reads its passages from the whole Quran: start loading it now if the background queue has not yet.
        home.ensureFullQuran()
    }

    override val completeQuran: Flow<List<SurahWithAyahs>> =
        home.uiState.map { it.completeQuran }.distinctUntilChanged { old, new -> old === new }

    override fun completeQuranNow(): List<SurahWithAyahs> = home.uiState.value.completeQuran

    override val surahNames: Flow<Map<Int, String>> =
        home.uiState.map { state -> state.surahList.associate { it.surahNumber to it.name } }.distinctUntilChanged()

    override fun surahNamesNow(): Map<Int, String> = home.uiState.value.surahList.associate { it.surahNumber to it.name }

    override val chapterNames: StateFlow<Map<Int, ChapterNameModel>> get() = surahViewModel.chapterNames
    override val translations: StateFlow<Map<Int, String>> get() = surahViewModel.ayahTranslations
    override val footnotes: StateFlow<Map<Int, String>> get() = surahViewModel.ayahFootnotes
    override val translationFailedSurah: StateFlow<Int?> get() = surahViewModel.translationFailedSurah

    override fun loadChapterNames(language: AppLanguage) = surahViewModel.loadChapterNames(language)

    override fun loadTranslations(surah: Int, language: AppLanguage, expectedCount: Int, force: Boolean) =
        surahViewModel.loadTranslations(surah, language, expectedCount, force)
}
