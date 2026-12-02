package tj.app.quran_todo.common.voice.live

/**
 * The phonetic script of the Quran (`quran-phonetics.tsv`, built by `scripts/build_voice_phonetics.py`): one line
 * `surah<TAB>ayah<TAB>words` per ayah, words separated by spaces; `!` instead of words: the ayah has no script.
 */
class PhoneticScripts private constructor(private val table: Map<Int, List<String>?>) {
    /** The phonetic words of the ayah, or null when it has none. */
    fun ayah(surah: Int, ayah: Int): List<String>? = table[surah * 1000 + ayah]

    /** The ayah numbers of [surah] that are in the table, ascending. */
    fun ayahs(surah: Int): List<Int> = table.keys.filter { it / 1000 == surah }.map { it % 1000 }.sorted()

    /** Every ayah that has a script, in mushaf order: (surah, ayah, words). Built for the [QuranIndex]. */
    internal fun entries(): List<Triple<Int, Int, List<String>>> =
        table.entries.mapNotNull { (key, words) -> words?.let { Triple(key / 1000, key % 1000, it) } }
            .sortedBy { it.first * 1000 + it.second }

    /** The search index over the whole table (built once, on first use; blocking, off the main thread). */
    val index: QuranIndex by lazy { QuranIndex(this) }

    /** The phonetic words of the whole [surah] ayah by ayah (ayahs without a script are left out). */
    fun surahWords(surah: Int): List<String> = ayahs(surah).flatMap { ayah(surah, it) ?: emptyList() }

    companion object {
        fun parse(text: String): PhoneticScripts {
            val map = HashMap<Int, List<String>?>(7000)
            for (line in text.lineSequence()) {
                val fields = line.split('\t')
                if (fields.size < 3) continue
                val surah = fields[0].toIntOrNull() ?: continue
                val ayah = fields[1].toIntOrNull() ?: continue
                map[surah * 1000 + ayah] = if (fields[2] == "!") null else fields[2].trim().split(' ')
            }
            return PhoneticScripts(map)
        }
    }
}
