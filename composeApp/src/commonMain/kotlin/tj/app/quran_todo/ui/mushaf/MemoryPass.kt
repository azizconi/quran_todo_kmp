package tj.app.quran_todo.ui.mushaf

import androidx.compose.runtime.Immutable
import tj.app.quran_todo.common.mushaf.AyahKey
import tj.app.quran_todo.common.mushaf.MushafPages
import tj.app.quran_todo.common.voice.live.LiveMark
import tj.app.quran_todo.ui.common.JuzIndex
import tj.app.quran_todo.ui.home.QuranMeta

/**
 * One ayah of «По памяти»: its words in the passage are `start until start + count` (0 when it has no phonetic script: it opens at
 * once). [texts] are its Arabic words, one to one with the phonetic ones (empty when the two do not line up: the words are then not
 * named). [page] is the page the ayah starts on.
 */
@Immutable
data class MemoryItem(
    val key: AyahKey,
    val start: Int,
    val count: Int,
    val texts: List<String> = emptyList(),
    val page: Int = MushafPages.pageOf(key.surah, key.ayah),
)

/** Where a «По памяти» session ends (MEMORY_MODE_PLAN stage 1): the end of the page it starts on, of the surah, or of the juz. */
enum class MemoryEnd { Page, Surah, Juz }

/**
 * How the hidden words look (MEMORY_MODE_PLAN stage 2): [Outline] blurred (the length of the lines stays: the eye's memory of the
 * mushaf), [FirstLetters] only the first letter of every word ([MemoryVeils.firstLetter]), [Blank] nothing (the ayah-end markers stay).
 * On iOS the last two are Hifz+.
 */
enum class MemoryVeil(val key: String) {
    Outline("outline"), FirstLetters("letters"), Blank("blank");

    /** Hifz+ on iOS (Android is free). */
    val isPlus: Boolean get() = this != Outline

    companion object {
        fun of(key: String?): MemoryVeil = entries.firstOrNull { it.key == key } ?: Outline
    }
}

object MemoryVeils {
    /**
     * The first letter of an Arabic [word] with nothing on it: the first letter of the Arabic alphabet in it (marks, tatweel and the
     * small Quranic signs are skipped; a hamza on a seat, alef wasla and the other forms are kept as they are written). Empty when there
     * is none.
     */
    fun firstLetter(word: String): String {
        for (c in word) if (isLetter(c)) return c.toString()
        return ""
    }

    private fun isLetter(c: Char): Boolean {
        val code = c.code
        return code in 0x0621..0x063A || code in 0x0641..0x064A || code == 0x0671 || code in 0x0672..0x06D3
    }
}

/** What «По памяти» remembers: the [veil] chosen last. Android: `SharedPreferencesStore`; iOS: `iosPrefs`. */
class MemoryPrefs(private val store: tj.app.quran_todo.ui.platform.KeyValueStore) {
    var veil: MemoryVeil
        get() = MemoryVeil.of(store.getString(KEY_VEIL, null))
        set(value) = store.putString(KEY_VEIL, value.key)

    companion object {
        const val PREFS_NAME = "memory_prefs"
        private const val KEY_VEIL = "memory_veil"
    }
}

/** A word found wrong: its index in the ayah (0-based) and whether it was left out or said differently. */
@Immutable
data class MemoryMistake(val word: Int, val missed: Boolean)

/** How an ayah of the passage is drawn: opened, the one being read (hidden, with the strip), or waiting its turn (hidden, paler). */
enum class MemoryLook { Open, Current, Waiting }

/**
 * «По памяти» as pure data (the Android twin of iOS `MemoryRecital`, the listening itself is the platform's): the ayahs from the chosen
 * one to the [MemoryEnd] are hidden, on every page they cover; one listening covers them all, and an ayah opens when its last word is
 * heard. [page] is the page the passage starts on.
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
    /** Words of the passage opened by «Подсказка» (indices in the passage), MEMORY_MODE_PLAN stage 2. */
    val hinted: Set<Int> = emptySet(),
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

    /** The first and the last page of the passage (the last ayah may run on to the page after [lastPage]). */
    val firstPage: Int get() = items.firstOrNull()?.page ?: page
    val lastPage: Int get() = items.lastOrNull()?.page ?: page

    /** True when [number] shows ayahs of the passage: from its first page to the page after its last one (where its last ayah may end). */
    fun covers(number: Int): Boolean = items.isNotEmpty() && number in firstPage..minOf(lastPage + 1, MushafPages.COUNT)

    /** The page of the ayah being read now (the page the screen follows), null when nothing is being read. */
    val currentPage: Int? get() = current?.page

    /** The ayahs of the passage that start on [number]. */
    fun itemsOn(number: Int): List<MemoryItem> = items.filter { it.page == number }

    /** True when every ayah of the passage that starts on [number] is open (and there is at least one). */
    fun pageDone(number: Int): Boolean = itemsOn(number).let { on -> on.isNotEmpty() && on.all { isRevealed(it) } }

    /** The mistakes in the ayahs that start on [number]. */
    fun mistakeCount(number: Int): Int = itemsOn(number).sumOf { mistakes(it.key).size }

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

    /** The words of the current ayah already read or hinted (it stays hidden, they show one by one), by ayah. */
    fun openWords(): Map<AyahKey, Int> {
        val item = current ?: return emptyMap()
        val hintedIn = hinted.filter { it >= item.start && it < item.start + item.count }.maxOrNull()?.let { it - item.start + 1 } ?: 0
        return mapOf(item.key to maxOf(readIn(item), hintedIn))
    }

    /** The total number of words of the passage. */
    val wordCount: Int get() = items.lastOrNull()?.let { it.start + it.count } ?: 0

    /**
     * The word «Подсказка» opens now: the first word not yet heard, or the one after the last hint when that is further. Null when
     * nothing is being read or every word is open.
     */
    val nextHint: Int?
        get() {
            if (current == null || items.all { it.count == 0 }) return null
            val next = maxOf(shown, (hinted.maxOrNull() ?: -1) + 1)
            return next.takeIf { it < wordCount }
        }

    /** The hinted words of [key] (0-based in the ayah) that are not mistakes: they show as «подсказано». */
    fun hints(key: AyahKey): Set<Int> {
        val item = items.firstOrNull { it.key == key } ?: return emptySet()
        val wrong = mistakes(key).map { it.word }.toSet()
        return hinted.filter { it >= item.start && it < item.start + item.count }.map { it - item.start }.filter { it !in wrong }.toSet()
    }

    /** The hinted words that are not mistakes, in the whole passage. */
    val hintCount: Int get() = items.sumOf { hints(it.key).size }

    /** The ayahs to go over again: a mistake or a hint in them, in reading order («Повторить трудные»). */
    val hardAyahs: List<AyahKey> get() = items.filter { mistakes(it.key).isNotEmpty() || hints(it.key).isNotEmpty() }.map { it.key }

    /** The wrong words by ayah, 0-based, with the number of words the check knows for that ayah (to match them with the page). */
    fun flagged(): Map<AyahKey, Pair<Set<Int>, Int>> = buildMap {
        for (item in items) {
            val wrong = mistakes(item.key)
            if (wrong.isNotEmpty()) put(item.key, wrong.map { it.word }.toSet() to item.count)
        }
    }

    /**
     * What the session writes to the progress (MEMORY_MODE_PLAN stage 3): the ayahs judged so far (open, with words; an ayah with no
     * phonetic script is not judged), cut into runs of one surah with no gap, each with its hard ayahs ([hardAyahs]: a mistake or a
     * hint). Empty when nothing was judged. The platform writes it once, when the session ends ([MushafViewModel.saveMemory]).
     */
    fun parts(): List<PageCheckPart> {
        val judged = items.filter { it.count > 0 && isRevealed(it) }
        val hard = hardAyahs.toSet()
        val result = ArrayList<PageCheckPart>()
        var start = 0
        while (start < judged.size) {
            var end = start
            while (end + 1 < judged.size && judged[end + 1].key.surah == judged[end].key.surah &&
                judged[end + 1].key.ayah == judged[end].key.ayah + 1
            ) end++
            val run = judged.subList(start, end + 1)
            result += PageCheckPart(
                run.first().key.surah, run.first().key.ayah, run.last().key.ayah,
                run.filter { it.key in hard }.mapTo(LinkedHashSet()) { it.key.ayah },
            )
            start = end + 1
        }
        return result
    }

    /** The same pass with the words of the listening laid out: [scripts] are the phonetic words of each ayah. */
    fun withWords(scripts: (AyahKey) -> List<String>?): Pair<MemoryPass, List<String>> {
        val words = ArrayList<String>()
        val built = items.map { item ->
            val script = scripts(item.key).orEmpty()
            val texts = item.texts.takeIf { it.size == script.size }.orEmpty()
            MemoryItem(item.key, words.size, script.size, texts, item.page).also { words += script }
        }
        return copy(items = built) to words
    }

    /** The same pass with the Arabic words of more ayahs (loaded page by page after the start), to name mistakes. */
    fun withTexts(texts: Map<AyahKey, List<String>>): MemoryPass = copy(
        items = items.map { item ->
            val more = texts[item.key]
            if (item.texts.isEmpty() && more != null && (item.count == 0 || more.size == item.count)) item.copy(texts = more) else item
        },
    )

    companion object {
        /** A pass over [page] from [from] (the whole page when [from] is not on it); [texts] are the Arabic words of its ayahs. */
        fun start(page: Int, from: AyahKey?, texts: Map<AyahKey, List<String>>): MemoryPass =
            MemoryPass(page, ayahsOf(page, from).map { MemoryItem(it, 0, 0, texts[it].orEmpty(), page) })

        /**
         * A pass from [from] (or the first ayah of [page] when [from] is null or not on it) to [end]; [texts] are the Arabic words
         * known so far (more can be added with [withTexts]).
         */
        fun start(page: Int, from: AyahKey?, end: MemoryEnd, texts: Map<AyahKey, List<String>>): MemoryPass {
            val first = from?.takeIf { MushafPages.pageOf(it.surah, it.ayah) == page } ?: MushafPages.firstAyahOf(page)
            return MemoryPass(page, ayahsFrom(first, end).map { MemoryItem(it, 0, 0, texts[it].orEmpty()) })
        }

        /**
         * A pass over the ayahs [from]..[last] in mushaf order (a passage of the lesson, MEMORY_MODE_PLAN stage 3); [texts] are the
         * Arabic words known so far. Empty when [last] comes before [from].
         */
        fun range(from: AyahKey, last: AyahKey, texts: Map<AyahKey, List<String>>): MemoryPass {
            val keys = ayahsBetween(from, last)
            return MemoryPass(MushafPages.pageOf(from.surah, from.ayah), keys.map { MemoryItem(it, 0, 0, texts[it].orEmpty()) })
        }

        /** The ayahs [from]..[last] in mushaf order (empty when [last] comes before [from]). */
        fun ayahsBetween(from: AyahKey, last: AyahKey): List<AyahKey> {
            if (last.surah < from.surah || (last.surah == from.surah && last.ayah < from.ayah)) return emptyList()
            val refs = ArrayList<AyahKey>()
            var surah = from.surah
            var ayah = from.ayah
            while (surah <= 114) {
                val key = AyahKey(surah, ayah)
                refs += key
                if (key == last) break
                if (ayah < QuranMeta.ayahCount(surah)) ayah++ else { surah++; ayah = 1 }
            }
            return refs
        }

        /** A pass over just [keys] (in this order), e.g. the hard ayahs of the last session; [texts] are their Arabic words. */
        fun of(keys: List<AyahKey>, texts: Map<AyahKey, List<String>>): MemoryPass {
            val items = keys.map { MemoryItem(it, 0, 0, texts[it].orEmpty()) }
            return MemoryPass(items.firstOrNull()?.page ?: 1, items)
        }

        /** Quiet this long (no new word heard) before «Подсказка» is offered. */
        const val HintAfterMillis = 4_000L

        /** The ayahs from [from] to [end] in mushaf order. */
        fun ayahsFrom(from: AyahKey, end: MemoryEnd): List<AyahKey> {
            val last: AyahKey = when (end) {
                MemoryEnd.Page -> return ayahsOf(MushafPages.pageOf(from.surah, from.ayah), from)
                MemoryEnd.Surah -> AyahKey(from.surah, QuranMeta.ayahCount(from.surah))
                MemoryEnd.Juz -> JuzIndex.range(JuzIndex.juzOf(from.surah, from.ayah)).let { AyahKey(it.endSurah, it.endAyah) }
            }
            return ayahsBetween(from, last)
        }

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
