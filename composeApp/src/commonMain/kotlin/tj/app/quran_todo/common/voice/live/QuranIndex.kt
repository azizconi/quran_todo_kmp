package tj.app.quran_todo.common.voice.live

/**
 * The search side of the phonetic table (task P4, "which ayah is being read"): the *skeleton* of every ayah (the consonant signs of its
 * phonetic script: the short-vowel and long-vowel marks are left out, because the model is weakest there), all of them joined in one
 * text with the start of every ayah and word, and an inverted index of 4-signs grams over that text (a counting-sort layout, built once).
 *
 * Only the bundled phonetic table is read; no Arabic or translation text is touched.
 */
class QuranIndex(scripts: PhoneticScripts) {
    /** Ayahs with a script, in mushaf order: the ordinal of an ayah is its place in this order. */
    val count: Int
    val surahOf: IntArray
    val ayahOf: IntArray

    /** All skeletons joined; ayah `o` is `text[start[o] until start[o + 1]]`. */
    val text: String
    val start: IntArray

    /** Per ayah: where every word of it starts, from the start of the ayah (a word without a sound is left out, see [wordNumber]). */
    private val wordAt: Array<IntArray>
    private val wordNo: Array<IntArray>
    private val ordinalOfKey = HashMap<Int, Int>(7000)

    private val ayahOfPosition: ShortArray
    private val heads: IntArray
    private val postings: IntArray

    init {
        val entries = scripts.entries()
        count = entries.size
        surahOf = IntArray(count)
        ayahOf = IntArray(count)
        start = IntArray(count + 1)
        val all = StringBuilder(300_000)
        val words = ArrayList<IntArray>(count)
        val numbers = ArrayList<IntArray>(count)
        entries.forEachIndexed { o, (surah, ayah, ws) ->
            surahOf[o] = surah
            ayahOf[o] = ayah
            ordinalOfKey[surah * 1000 + ayah] = o
            start[o] = all.length
            val at = ArrayList<Int>()
            val no = ArrayList<Int>()
            val cur = StringBuilder()
            ws.forEachIndexed { i, w ->
                val skeleton = Skeleton.of(w)
                if (skeleton.isEmpty()) return@forEachIndexed
                if (cur.isNotEmpty() && cur[cur.length - 1] == skeleton[0]) {
                    at += cur.length - 1
                    cur.append(skeleton, 1, skeleton.length)
                } else {
                    at += cur.length
                    cur.append(skeleton)
                }
                no += i
            }
            words += at.toIntArray()
            numbers += no.toIntArray()
            all.append(cur)
        }
        start[count] = all.length
        text = all.toString()
        wordAt = words.toTypedArray()
        wordNo = numbers.toTypedArray()
        ayahOfPosition = ShortArray(text.length)
        for (o in 0 until count) for (p in start[o] until start[o + 1]) ayahOfPosition[p] = o.toShort()
        // the inverted index of grams: counting sort
        heads = IntArray(Grams + 1)
        val codes = IntArray(text.length) { Skeleton.code(text[it]) }
        for (o in 0 until count) {
            for (p in start[o]..start[o + 1] - N) heads[key(codes, p) + 1]++
        }
        for (k in 0 until Grams) heads[k + 1] += heads[k]
        postings = IntArray(heads[Grams])
        val fill = heads.copyOf(Grams)
        for (o in 0 until count) {
            for (p in start[o]..start[o + 1] - N) postings[fill[key(codes, p)]++] = p
        }
    }

    /** The ordinal of the ayah, or -1 when it has no script. */
    fun ordinal(surah: Int, ayah: Int): Int = ordinalOfKey[surah * 1000 + ayah] ?: -1

    /** The first ayah at or after (surah, ayah), as an ordinal ([count] when there is none). */
    fun ordinalAtOrAfter(surah: Int, ayah: Int): Int {
        var lo = 0
        var hi = count
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (surahOf[mid] * 1000 + ayahOf[mid] < surah * 1000 + ayah) lo = mid + 1 else hi = mid
        }
        return lo
    }

    fun ayahAt(position: Int): Int = ayahOfPosition[position.coerceIn(0, text.length - 1)].toInt()

    /** The number (in the ayah's word list, 0-based) of the word that is heard from [offset] signs into the ayah, rounding up to the next word past its middle. */
    fun wordNumber(ordinal: Int, offset: Int): Int {
        val at = wordAt[ordinal]
        if (at.isEmpty()) return 0
        var w = 0
        while (w + 1 < at.size && at[w + 1] <= offset) w++
        val end = if (w + 1 < at.size) at[w + 1] else start[ordinal + 1] - start[ordinal]
        if (offset - at[w] > (end - at[w]) / 2 + 1 && w + 1 < at.size) w++
        return wordNo[ordinal][w]
    }

    internal fun gramHits(codes: IntArray, from: Int, onPosition: (Int) -> Unit) {
        val k = key(codes, from)
        if (k < 0) return
        for (i in heads[k] until heads[k + 1]) onPosition(postings[i])
    }

    internal fun key(codes: IntArray, p: Int): Int {
        var k = 0
        for (i in 0 until N) {
            val c = codes[p + i]
            if (c == 0) return -1
            k = k * Skeleton.Codes + c
        }
        return k
    }

    companion object {
        const val N = 4
        private const val Grams = 34 * 34 * 34 * 34
    }
}

/** The consonant skeleton of a phonetic script. */
object Skeleton {
    private const val Letters = "ءابتثجحخدذرزسشصضطظعغفقكلمنهويڇں۾ٲ"
    const val Codes = 34
    private val table = IntArray(0x700).also { t -> Letters.forEachIndexed { i, c -> t[c.code] = i + 1 } }

    /** 1..33 for a letter of the script, 0 for any other sign. */
    fun code(c: Char): Int = if (c.code < table.size) table[c.code] else 0

    private fun isMark(c: Char): Boolean = code(c) == 0

    /** The letters of [script] without the vowel marks, a run of one letter as one. */
    fun of(script: String): String {
        val out = StringBuilder(script.length)
        for (c in script) {
            if (isMark(c)) continue
            if (out.isEmpty() || out[out.length - 1] != c) out.append(c)
        }
        return out.toString()
    }
}
