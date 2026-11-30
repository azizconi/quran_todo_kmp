package tj.app.quran_todo.ui.mushaf

import androidx.compose.runtime.Immutable
import tj.app.quran_todo.common.mushaf.AyahKey
import tj.app.quran_todo.common.mushaf.MushafPages
import tj.app.quran_todo.common.voice.live.LiveMark
import tj.app.quran_todo.ui.home.QuranMeta

/**
 * One ayah of «По памяти»: its words in the passage are `start until start + count` (0 when it has no phonetic script: it opens at
 * once). [texts] are its Arabic words, one to one with the phonetic ones (empty when the two do not line up: the words are then not
 * named).
 */
@Immutable
data class MemoryItem(val key: AyahKey, val start: Int, val count: Int, val texts: List<String> = emptyList())

/** A word found wrong: its index in the ayah (0-based) and whether it was left out or said differently. */
@Immutable
data class MemoryMistake(val word: Int, val missed: Boolean)

/** How an ayah of the passage is drawn: opened, the one being read (hidden, with the strip), or waiting its turn (hidden, paler). */
enum class MemoryLook { Open, Current, Waiting }

/**
 * «По памяти» on a page, as pure data (the Android twin of iOS `MemoryRecital`, the listening itself is the platform's): the ayahs of
 * the page from the chosen one to the end are hidden; one listening covers them all, and an ayah opens when its last word is heard.
 * [shown] and [marks] are those of the listening (words reached, what to show about each); [finished] is the end of the page (the
 * whole passage was judged once more: every ayah is open, the marks are the final ones); [following] is true while the voice is on
 * (preparing, listening or interrupted), when there is an ayah being read.
 */
@Immutable
data class MemoryPass(
    val page: Int,
    val items: List<MemoryItem>,
    val shown: Int = 0,
    val marks: List<LiveMark> = emptyList(),
    val finished: Boolean = false,
    val following: Boolean = true,
) {
    fun isRevealed(item: MemoryItem): Boolean = finished || shown >= item.start + item.count

    /** The ayah being read now. */
    val current: MemoryItem? get() = if (following && !finished) items.firstOrNull { !isRevealed(it) } else null

    /** How many words of the current ayah were read: they are open on the page. */
    fun readIn(item: MemoryItem): Int = (shown - item.start).coerceIn(0, item.count)

    /** How much of the current ayah was read (0..1). */
    val currentProgress: Float get() = current?.takeIf { it.count > 0 }?.let { readIn(it).toFloat() / it.count } ?: 0f

    /** The last ayah that opened (its result is the line of the panel). */
    val lastRevealed: AyahKey? get() = items.lastOrNull { isRevealed(it) && it.count > 0 }?.key

    /** The wrong words of [key]: all its words once it is open, the words already said while it is being read. */
    fun mistakes(key: AyahKey): List<MemoryMistake> {
        val item = items.firstOrNull { it.key == key } ?: return emptyList()
        val said = if (isRevealed(item)) item.count else readIn(item)
        return buildList {
            for (i in 0 until said) {
                when (marks.getOrNull(item.start + i)) {
                    LiveMark.Missed -> add(MemoryMistake(i, missed = true))
                    LiveMark.Replaced -> add(MemoryMistake(i, missed = false))
                    else -> Unit
                }
            }
        }
    }

    val mistakeCount: Int get() = items.sumOf { mistakes(it.key).size }

    /** The ayahs with at least one mistake, in reading order. */
    val wrongAyahs: List<MemoryItem> get() = items.filter { mistakes(it.key).isNotEmpty() }

    /** The looks of the passage. Until the words are known (the model is still loading) the first ayah is current, the rest wait. */
    fun looks(): Map<AyahKey, MemoryLook> {
        if (!finished && items.all { it.count == 0 }) {
            return items.withIndex().associate { (i, item) -> item.key to if (i == 0) MemoryLook.Current else MemoryLook.Waiting }
        }
        val now = current?.key
        return items.associate { item ->
            item.key to when {
                isRevealed(item) -> MemoryLook.Open
                item.key == now -> MemoryLook.Current
                else -> MemoryLook.Waiting
            }
        }
    }

    /** The words of the current ayah already read (it stays hidden, they show one by one), by ayah. */
    fun openWords(): Map<AyahKey, Int> {
        val item = current ?: return emptyMap()
        return mapOf(item.key to readIn(item))
    }

    /** The wrong words by ayah, 0-based, with the number of words the check knows for that ayah (to match them with the page). */
    fun flagged(): Map<AyahKey, Pair<Set<Int>, Int>> = buildMap {
        for (item in items) {
            val wrong = mistakes(item.key)
            if (wrong.isNotEmpty()) put(item.key, wrong.map { it.word }.toSet() to item.count)
        }
    }

    /** The same pass with the words of the listening laid out: [scripts] are the phonetic words of each ayah. */
    fun withWords(scripts: (AyahKey) -> List<String>?): Pair<MemoryPass, List<String>> {
        val words = ArrayList<String>()
        val built = items.map { item ->
            val script = scripts(item.key).orEmpty()
            val texts = item.texts.takeIf { it.size == script.size }.orEmpty()
            MemoryItem(item.key, words.size, script.size, texts).also { words += script }
        }
        return copy(items = built) to words
    }

    companion object {
        /** A pass over [page] from [from] (the whole page when [from] is not on it); [texts] are the Arabic words of its ayahs. */
        fun start(page: Int, from: AyahKey?, texts: Map<AyahKey, List<String>>): MemoryPass =
            MemoryPass(page, ayahsOf(page, from).map { MemoryItem(it, 0, 0, texts[it].orEmpty()) })

        /** The ayahs that start on [page], from [from] on (the whole page when [from] is not on it). */
        fun ayahsOf(page: Int, from: AyahKey?): List<AyahKey> {
            val first = MushafPages.firstAyahOf(page)
            val next = if (page < MushafPages.COUNT) MushafPages.firstAyahOf(page + 1) else null
            val refs = ArrayList<AyahKey>()
            var surah = first.surah
            var ayah = first.ayah
            while (surah <= 114 && refs.size < 400) {
                val key = AyahKey(surah, ayah)
                if (key == next) break
                refs += key
                if (ayah < QuranMeta.ayahCount(surah)) ayah++ else { surah++; ayah = 1 }
            }
            val index = from?.let { refs.indexOf(it) } ?: -1
            return if (index >= 0) refs.subList(index, refs.size).toList() else refs
        }
    }
}
