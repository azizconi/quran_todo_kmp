package tj.app.quran_todo.ui.bookmarks

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.ktor.util.date.getTimeMillis
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.domain.repository.QuranReferenceRepository
import tj.app.quran_todo.ui.common.SurahNames
import tj.app.quran_todo.ui.platform.KeyValueStore
import tj.app.quran_todo.ui.state.HomeViewModel
import tj.app.quran_todo.ui.state.UiPrefs

/** One bookmarked ayah: [surah]:[ayah] and when it was saved (epoch milliseconds). */
data class Bookmark(val surah: Int, val ayah: Int, val savedAtMs: Long)

/** The clock of the bookmarks. */
fun currentTimeMs(): Long = getTimeMillis()

/**
 * The bookmarks of the person (stage 3): ayahs they marked with the ribbon. They live on the device only (`KeyValueStore`, the key
 * [KEY]), as one string `"s:a:ms,s:a:ms"`, newest first, at most [MAX] of them. A broken part of the string is skipped.
 */
class BookmarkStore(private val prefs: KeyValueStore, private val nowMs: () -> Long = ::currentTimeMs) {
    private val state = MutableStateFlow(decode(prefs.getString(KEY, null)))

    /** Newest first, at most [MAX]. */
    val bookmarks: StateFlow<List<Bookmark>> = state.asStateFlow()

    fun isBookmarked(surah: Int, ayah: Int): Boolean = state.value.any { it.surah == surah && it.ayah == ayah }

    /** Sets the bookmark when there is none, removes it when there is one; true = now bookmarked. */
    fun toggle(surah: Int, ayah: Int): Boolean {
        if (!isValid(surah, ayah)) return false
        if (isBookmarked(surah, ayah)) {
            remove(surah, ayah)
            return false
        }
        write((listOf(Bookmark(surah, ayah, nowMs())) + state.value).take(MAX))
        return true
    }

    /** Removes the bookmark and returns it (for «Отменить»); null when there was none. */
    fun remove(surah: Int, ayah: Int): Bookmark? {
        val found = state.value.firstOrNull { it.surah == surah && it.ayah == ayah } ?: return null
        write(state.value - found)
        return found
    }

    /** Puts a removed bookmark back where its date says (the list stays newest first); a bookmark that exists is not doubled. */
    fun restore(bookmark: Bookmark) {
        if (!isValid(bookmark.surah, bookmark.ayah) || isBookmarked(bookmark.surah, bookmark.ayah)) return
        write((state.value + bookmark).sortedByDescending { it.savedAtMs }.take(MAX))
    }

    /** A backup came in: its bookmarks join the phone's (the same place stays once, the newer date wins), newest first, at most [MAX]. */
    fun merge(imported: List<Bookmark>) {
        val byPlace = LinkedHashMap<Pair<Int, Int>, Bookmark>()
        for (bookmark in state.value + imported) {
            if (!isValid(bookmark.surah, bookmark.ayah)) continue
            val key = bookmark.surah to bookmark.ayah
            val known = byPlace[key]
            if (known == null || bookmark.savedAtMs > known.savedAtMs) byPlace[key] = bookmark
        }
        write(byPlace.values.sortedByDescending { it.savedAtMs }.take(MAX))
    }

    private fun write(list: List<Bookmark>) {
        prefs.putString(KEY, encode(list))
        state.value = list
    }

    companion object {
        const val KEY = "bookmarks"
        const val MAX = 2000

        private fun isValid(surah: Int, ayah: Int): Boolean =
            surah in 1..QuranFacts.SURAH_COUNT && ayah in 1..QuranFacts.ayahCount(surah)

        internal fun encode(list: List<Bookmark>): String = list.joinToString(",") { "${it.surah}:${it.ayah}:${it.savedAtMs}" }

        /** The part that is not `s:a:ms` with a place that exists is dropped; the same place twice stays once (the first, the newest). */
        internal fun decode(raw: String?): List<Bookmark> {
            if (raw.isNullOrBlank()) return emptyList()
            val seen = HashSet<Pair<Int, Int>>()
            return raw.split(',').mapNotNull { part ->
                val fields = part.trim().split(':')
                if (fields.size != 3) return@mapNotNull null
                val surah = fields[0].toIntOrNull() ?: return@mapNotNull null
                val ayah = fields[1].toIntOrNull() ?: return@mapNotNull null
                val savedAt = fields[2].toLongOrNull() ?: return@mapNotNull null
                if (!isValid(surah, ayah) || !seen.add(surah to ayah)) null else Bookmark(surah, ayah, savedAt)
            }.take(MAX)
        }
    }
}

/**
 * A row of the list «Закладки»: «Аль-Бакара», «2:255», and the translation of the ayah as it is stored (null while it is read or
 * missing). The text is whole: the screen shows its first lines and cuts nothing in the data.
 */
@Immutable
data class BookmarkRow(val surah: Int, val ayah: Int, val surahName: String, val reference: String, val preview: String?)

@Immutable
data class BookmarksUi(
    val rows: List<BookmarkRow> = emptyList(),
    /** A bookmark was removed in the last [UNDO_MS] ms: «Отменить» is offered. */
    val canUndo: Boolean = false,
)

/** The list «Закладки» (stage 3): newest first; a removal can be undone for 10 seconds. */
class BookmarksViewModel(
    private val store: BookmarkStore,
    home: HomeViewModel,
    @Suppress("unused") private val uiPrefs: UiPrefs,
    /** Where the first words of the translation come from; without it the rows have no preview. */
    private val reference: QuranReferenceRepository? = null,
) : ViewModel() {
    private val language = MutableStateFlow(AppLanguage.EN)
    private val previews = MutableStateFlow<Map<Int, Map<Int, String>>>(emptyMap())
    private val requested = HashSet<Pair<Int, AppLanguage>>()
    private val removed = MutableStateFlow<Bookmark?>(null)
    private var undoJob: Job? = null

    init {
        viewModelScope.launch { store.bookmarks.collect { loadPreviews(it) } }
    }

    /** The language of the interface: it picks the surah names and the translation of the previews. */
    fun setLanguage(value: AppLanguage) {
        if (language.value == value) return
        language.value = value
        previews.value = emptyMap()
        requested.clear()
        loadPreviews(store.bookmarks.value)
    }

    private val names = combine(home.uiState, language) { state, lang ->
        val russian = state.surahList.associate { it.surahNumber to it.name }
        (1..QuranFacts.SURAH_COUNT).associateWith { number ->
            SurahNames.displayName(
                language = lang,
                russianName = russian[number],
                transliteration = state.chapterNames[number]?.transliteration,
                fallback = "№ $number",
            )
        }
    }

    val ui: StateFlow<BookmarksUi> = combine(store.bookmarks, names, previews, removed) { list, surahNames, texts, gone ->
        BookmarksUi(
            rows = list.map { bookmark ->
                BookmarkRow(
                    surah = bookmark.surah,
                    ayah = bookmark.ayah,
                    surahName = surahNames[bookmark.surah] ?: "№ ${bookmark.surah}",
                    reference = "${bookmark.surah}:${bookmark.ayah}",
                    preview = texts[bookmark.surah]?.get(bookmark.ayah),
                )
            },
            canUndo = gone != null,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, BookmarksUi())

    private fun loadPreviews(list: List<Bookmark>) {
        val source = reference ?: return
        val lang = language.value
        for (surah in list.map { it.surah }.distinct()) {
            if (!requested.add(surah to lang)) continue
            viewModelScope.launch {
                val byGlobal = try {
                    source.getAyahTranslations(surah, lang, QuranFacts.ayahCount(surah))
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    emptyMap()
                }
                if (language.value != lang || byGlobal.isEmpty()) return@launch
                val first = QuranFacts.firstAyahNumber(surah)
                previews.value = previews.value + (surah to byGlobal.mapKeys { it.key - first + 1 })
            }
        }
    }

    /** Removes the bookmark; «Отменить» stays for [UNDO_MS] ms. */
    fun remove(surah: Int, ayah: Int) {
        val gone = store.remove(surah, ayah) ?: return
        removed.value = gone
        undoJob?.cancel()
        undoJob = viewModelScope.launch {
            delay(UNDO_MS)
            removed.value = null
        }
    }

    fun undo() {
        val gone = removed.value ?: return
        undoJob?.cancel()
        removed.value = null
        store.restore(gone)
    }

    companion object {
        const val UNDO_MS = 10_000L
    }
}
