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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import tj.app.quran_todo.common.startup.StartupTiming
import tj.app.quran_todo.common.utils.Resource
import tj.app.quran_todo.common.utils.currentLocalDate
import tj.app.quran_todo.common.utils.parseSurahList
import tj.app.quran_todo.data.database.dao.AyahReviewDao
import tj.app.quran_todo.data.database.entity.quran.SurahEntity
import tj.app.quran_todo.data.database.entity.quran.SurahWithAyahs
import tj.app.quran_todo.data.database.entity.todo.SurahTodoEntity
import tj.app.quran_todo.data.database.entity.todo.AyahTodoEntity
import tj.app.quran_todo.data.database.entity.todo.AyahReviewEntity
import tj.app.quran_todo.domain.model.SurahModel
import tj.app.quran_todo.domain.use_case.GetChapterNamesUseCase
import tj.app.quran_todo.domain.use_case.GetCompleteQuranUseCase
import tj.app.quran_todo.domain.use_case.TodoGetSurahListUseCase
import tj.app.quran_todo.domain.use_case.AyahTodoGetAllUseCase
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.settings.weakAyahKeySet
import tj.app.quran_todo.common.settings.ReviewStateStore
import tj.app.quran_todo.domain.model.ChapterNameModel

sealed interface QuranLoadState {
    data object Loading : QuranLoadState
    data object Content : QuranLoadState
    data class Error(val message: String) : QuranLoadState
}

data class HomeUiState(
    val surahList: List<SurahModel> = emptyList(),
    val todoSurahs: List<SurahTodoEntity> = emptyList(),
    val ayahTodos: List<AyahTodoEntity> = emptyList(),
    val completeQuran: List<SurahWithAyahs> = emptyList(),
    /** The 114 surah rows (names only), read by one small query at start; the home list is built from them without the whole Quran. */
    val surahRows: List<SurahEntity> = emptyList(),
    val chapterNames: Map<Int, ChapterNameModel> = emptyMap(),
    val dueReviews: List<AyahReviewEntity> = emptyList(),
    val lastActivityAt: Long? = null,
    val weakAyahKeys: Set<String> = emptySet(),
    val quranLoadState: QuranLoadState = QuranLoadState.Loading,
    val currentEpochDay: Int = currentLocalDate().toEpochDays(),
)

class HomeViewModel(
    private val ayahReviewDao: AyahReviewDao,
    todoGetSurahListUseCase: TodoGetSurahListUseCase,
    private val getCompleteQuranUseCase: GetCompleteQuranUseCase,
    private val getChapterNamesUseCase: GetChapterNamesUseCase,
    ayahTodoGetAllUseCase: AyahTodoGetAllUseCase,
    private val quranText: tj.app.quran_todo.data.quran.QuranText,
): ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    @kotlin.concurrent.Volatile
    private var completeQuranJob: Job? = null
    private var chapterNamesJob: Job? = null
    private var lastChapterLanguage: AppLanguage? = null

    init {
        val initialWeakAyahKeys = weakAyahKeySet()
        _uiState.update {
            it.copy(weakAyahKeys = initialWeakAyahKeys)
        }

        viewModelScope.launch(Dispatchers.IO) {
            val list = parseSurahList()
            _uiState.update { it.copy(surahList = list) }
        }

        viewModelScope.launch {
            todoGetSurahListUseCase().collect { list ->
                _uiState.update { it.copy(todoSurahs = list) }
            }
        }

        viewModelScope.launch {
            ayahTodoGetAllUseCase().collect { list ->
                val lastActivity = list.map { it.updatedAt }.filter { it > 0 }.maxOrNull()
                _uiState.update {
                    it.copy(
                        ayahTodos = list,
                        lastActivityAt = lastActivity
                    )
                }
                viewModelScope.launch(Dispatchers.IO) {
                    val weakAyahs = ReviewStateStore.withExclusiveAccess {
                        weakAyahKeySet()
                    }
                    _uiState.update { it.copy(weakAyahKeys = weakAyahs) }
                    refreshDueReviews()
                }
            }
        }

        // The home list needs only the names of the surahs: one small query, not the whole Quran (that one loads in the background).
        viewModelScope.launch(Dispatchers.IO) {
            val rows = try {
                StartupTiming.measure("surah rows") { quranText.surahs() }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                emptyList()
            }
            // Without the 114 rows the list waits for the whole Quran, as before.
            if (rows.size == SURAH_ROWS) _uiState.update { it.copy(surahRows = rows) }
        }
    }

    /**
     * Starts loading the whole Quran into [HomeUiState.completeQuran] unless it was started already (the background queue does it after
     * the first screen; a screen that needs the text sooner calls it too). A second call never loads again; "Retry" is [refreshQuran].
     */
    fun ensureFullQuran() {
        if (completeQuranJob != null) return
        refreshQuran(withLocalAction = true)
    }

    /** [ensureFullQuran], then waits until the Quran is in [HomeUiState.completeQuran] or the load has failed. */
    suspend fun awaitFullQuran() {
        ensureFullQuran()
        _uiState.first { it.completeQuran.isNotEmpty() || it.quranLoadState is QuranLoadState.Error }
    }

    /** One ayah by its place: from the whole Quran when it is loaded, otherwise one short query. Null when there is none. */
    suspend fun ayah(surah: Int, ayah: Int): tj.app.quran_todo.data.database.entity.quran.AyahEntity? = quranText.ayah(surah, ayah)

    /** One surah with its ayahs: from the whole Quran when it is loaded, otherwise one short query. Null for a number out of range. */
    suspend fun surahWithAyahs(number: Int): SurahWithAyahs? =
        _uiState.value.completeQuran.firstOrNull { it.surah.number == number } ?: quranText.surah(number)

    fun loadChapterNames(language: AppLanguage) {
        if (lastChapterLanguage == language && _uiState.value.chapterNames.isNotEmpty()) return
        lastChapterLanguage = language
        chapterNamesJob?.cancel()
        chapterNamesJob = viewModelScope.launch(Dispatchers.IO) {
            val names = getChapterNamesUseCase(language)
            if (lastChapterLanguage != language) return@launch
            _uiState.update { it.copy(chapterNames = names) }
        }
    }

    private suspend fun refreshDueReviews() {
        val due = ayahReviewDao.getDue(getTimeMillis())
        val today = currentLocalDate().toEpochDays()
        _uiState.update {
            it.copy(
                dueReviews = due,
                currentEpochDay = today
            )
        }
    }

    fun refreshQuran(withLocalAction: Boolean = true) {
        completeQuranJob?.cancel()
        val startedAt = getTimeMillis()
        completeQuranJob = viewModelScope.launch {
            getCompleteQuranUseCase(withLocalAction).collect { result ->
                when (result) {
                    is Resource.Loading -> {
                        _uiState.update {
                            it.copy(
                                quranLoadState = QuranLoadState.Loading,
                            )
                        }
                    }
                    is Resource.Success -> {
                        quranText.offerFull(result.data)
                        StartupTiming.mark { "whole Quran loaded in ${getTimeMillis() - startedAt} ms (${result.data.size} surahs)" }
                        _uiState.update {
                            it.copy(
                                completeQuran = result.data,
                                quranLoadState = QuranLoadState.Content,
                            )
                        }
                    }
                    is Resource.Error -> {
                        _uiState.update {
                            it.copy(
                                quranLoadState = QuranLoadState.Error(
                                    result.errorMessage ?: "Unable to load Quran",
                                ),
                            )
                        }
                    }
                    is Resource.Idle -> Unit
                }
            }
        }
    }

    private companion object {
        const val SURAH_ROWS = 114
    }
}
