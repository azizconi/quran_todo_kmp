package tj.app.quran_todo.ui.tarawih

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import tj.app.quran_todo.common.mushaf.MushafPages
import tj.app.quran_todo.ui.home.QuranMeta

/**
 * One night of taraweeh: the ayahs the imam read and the mushaf pages they cover. [day] is the local calendar day (epoch day); one night
 * per day, a second save replaces the first. The same fields as the iOS `TarawihNight`.
 */
@Serializable
data class TarawihNight(
    val day: Int,
    val fromSurah: Int,
    val fromAyah: Int,
    val toSurah: Int,
    val toAyah: Int,
    val firstPage: Int,
    val lastPage: Int,
    /** "manual" (the voice beta is iOS only). */
    val source: String = "manual",
) {
    val pages: Int get() = maxOf(1, lastPage - firstPage + 1)
    val range: String get() = TarawihPlaces.range(fromSurah, fromAyah, toSurah, toAyah)
}

/** Pure helpers for places (surah, ayah) of the night. */
internal object TarawihPlaces {
    fun range(fromSurah: Int, fromAyah: Int, toSurah: Int, toAyah: Int): String = when {
        fromSurah != toSurah -> "$fromSurah:$fromAyah–$toSurah:$toAyah"
        fromAyah == toAyah -> "$fromSurah:$fromAyah"
        else -> "$fromSurah:$fromAyah–$toAyah"
    }

    fun page(surah: Int, ayah: Int): Int = MushafPages.pageOf(surah, ayah)

    /** The ayah after the one a night ended with: where the next night most likely starts. */
    fun after(surah: Int, ayah: Int): Pair<Int, Int>? {
        if (ayah < QuranMeta.ayahCount(surah)) return surah to ayah + 1
        return if (surah < 114) (surah + 1) to 1 else null
    }
}

/**
 * The nights of taraweeh, kept on the phone (SharedPreferences, JSON under the same key as iOS): no database change. What is marked
 * here feeds the khatm only when the person adds it (`KhatmViewModel.markUpTo`).
 */
class TarawihStore private constructor(context: Context) {
    private val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    private val _nights = MutableStateFlow(load())

    /** Newest night first. */
    val nights: StateFlow<List<TarawihNight>> = _nights.asStateFlow()

    /** The place after the last night's end, or null when there is no night yet. */
    val continuation: Pair<Int, Int>?
        get() = _nights.value.firstOrNull()?.let { TarawihPlaces.after(it.toSurah, it.toAyah) }

    fun save(day: Int, fromSurah: Int, fromAyah: Int, toSurah: Int, toAyah: Int, source: String = "manual"): TarawihNight {
        val first = TarawihPlaces.page(fromSurah, fromAyah)
        val last = maxOf(first, TarawihPlaces.page(toSurah, toAyah))
        val night = TarawihNight(day, fromSurah, fromAyah, toSurah, toAyah, first, last, source)
        update { list -> list.filterNot { it.day == day } + night }
        return night
    }

    /** Puts a removed night back (the "Undo" of the list). */
    fun restore(night: TarawihNight) = update { list -> list.filterNot { it.day == night.day } + night }

    fun delete(day: Int) = update { list -> list.filterNot { it.day == day } }

    private fun update(change: (List<TarawihNight>) -> List<TarawihNight>) {
        val next = change(_nights.value).sortedByDescending { it.day }
        _nights.value = next
        prefs.edit().putString(KEY, Json.encodeToString(ListSerializer(TarawihNight.serializer()), next)).apply()
    }

    private fun load(): List<TarawihNight> {
        val text = prefs.getString(KEY, null) ?: return emptyList()
        return runCatching { Json { ignoreUnknownKeys = true }.decodeFromString(ListSerializer(TarawihNight.serializer()), text) }
            .getOrDefault(emptyList())
            .sortedByDescending { it.day }
    }

    companion object {
        private const val FILE = "tarawih"

        /** The key of the iOS log (`qh.tarawih.nights.v1`). */
        private const val KEY = "qh.tarawih.nights.v1"

        @Volatile private var instance: TarawihStore? = null

        fun of(context: Context): TarawihStore =
            instance ?: synchronized(this) { instance ?: TarawihStore(context.applicationContext).also { instance = it } }
    }
}
