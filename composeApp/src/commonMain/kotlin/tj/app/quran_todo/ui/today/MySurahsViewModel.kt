package tj.app.quran_todo.ui.today

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LanguageStorage
import tj.app.quran_todo.hifz.HifzRepository
import tj.app.quran_todo.hifz.model.SurahHifzStatus
import tj.app.quran_todo.ui.home.HomeRows
import tj.app.quran_todo.ui.home.QuranIndex
import tj.app.quran_todo.ui.home.RowsInput
import tj.app.quran_todo.ui.home.SurahRowUi
import tj.app.quran_todo.ui.state.HomeViewModel

/** One row of "My surahs": a surah, its name in the app language, and "[covered] of [total] ayahs". */
@Immutable
data class MySurahRow(
    val surah: Int,
    val name: String,
    val covered: Int,
    val total: Int,
)

/** The two system lists of "My surahs" (phase 4, decision 13): the surahs being learned and the learned ones, each in surah order. */
@Immutable
data class MySurahsUi(
    val loaded: Boolean = false,
    val learning: List<MySurahRow> = emptyList(),
    val learned: List<MySurahRow> = emptyList(),
) {
    val isEmpty: Boolean get() = loaded && learning.isEmpty() && learned.isEmpty()
}

/** The two lists of "My surahs" from the rows of the surah list, the statuses and the covered ayahs. Pure. */
object MySurahsRows {
    fun build(rows: List<SurahRowUi>, statuses: Map<Int, SurahHifzStatus>, covered: Map<Int, Int>): MySurahsUi {
        val byNumber = rows.associateBy { it.number }
        fun row(number: Int): MySurahRow? {
            val source = byNumber[number] ?: return null
            val total = source.ayahCount
            return MySurahRow(surah = number, name = source.name, covered = (covered[number] ?: 0).coerceIn(0, total), total = total)
        }
        return MySurahsUi(
            loaded = true,
            learning = statuses.filterValues { it == SurahHifzStatus.LEARNING }.keys.sorted().mapNotNull(::row),
            learned = statuses.filterValues { it == SurahHifzStatus.LEARNED }.keys.sorted().mapNotNull(::row),
        )
    }
}

/**
 * The state of the screen "My surahs": the statuses and the covered ayahs of the repository and the names of the surah list. A read
 * only view model (a tap on a row opens the reader at the surah; nothing is written here). The names follow [setLanguage], as on Home.
 */
class MySurahsViewModel(
    private val hifz: HifzRepository,
    private val home: HomeViewModel,
    language: AppLanguage? = null,
) : ViewModel() {
    private val languageState = MutableStateFlow(language ?: LanguageStorage.getSavedLanguage() ?: LanguageStorage.getDeviceLanguage())

    @kotlin.concurrent.Volatile
    private var cachedIndex: Pair<Any, QuranIndex>? = null

    /** Only the names and the ayah counts are needed: the 114 surah rows, not the whole Quran. */
    private fun indexFor(rows: List<tj.app.quran_todo.data.database.entity.quran.SurahEntity>): QuranIndex {
        cachedIndex?.takeIf { it.first === rows }?.let { return it.second }
        return QuranIndex.fromSurahRows(rows).also { cachedIndex = rows to it }
    }

    private val quran = home.uiState
        .map { Triple(it.surahList, it.chapterNames, it.surahRows) }
        .distinctUntilChanged { a, b -> a.first === b.first && a.second === b.second && a.third === b.third }

    private val statuses: Flow<Map<Int, SurahHifzStatus>> = hifz.surahStatuses().catch { emit(emptyMap()) }
    private val covered: Flow<Map<Int, Int>> = hifz.coveredCounts().catch { emit(emptyMap()) }

    val ui: StateFlow<MySurahsUi> = combine(quran, languageState, statuses, covered) { names, language, statuses, covered ->
        val (surahList, chapterNames, complete) = names
        if (statuses.isEmpty() && complete.isEmpty()) return@combine MySurahsUi()
        val rows = HomeRows.build(
            RowsInput(
                language = language,
                surahList = surahList,
                index = indexFor(complete),
                chapterNames = chapterNames,
                statuses = statuses,
                coveredAyahs = covered,
                currentPlanSurah = null,
                pinned = emptySet(),
            ),
        )
        MySurahsRows.build(rows, statuses, covered)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(StopTimeoutMillis), MySurahsUi())

    init {
        home.loadChapterNames(languageState.value)
    }

    /** The names follow the language of the app. */
    fun setLanguage(next: AppLanguage) {
        if (languageState.value == next) return
        languageState.value = next
        home.loadChapterNames(next)
    }

    private companion object {
        const val StopTimeoutMillis = 5_000L
    }
}
