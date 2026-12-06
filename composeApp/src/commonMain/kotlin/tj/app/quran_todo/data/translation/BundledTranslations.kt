package tj.app.quran_todo.data.translation

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import qurantodo.composeapp.generated.resources.Res
import tj.app.quran_todo.common.startup.StartupTiming
import tj.app.quran_todo.data.bundled.QuranFacts

/** One entry of the manifest `files/translations/index.json` (written by `scripts/translations/build_bundled.py`). */
@Serializable
data class BundledManifestEntry(
    val key: String,
    val language: String = "",
    val file: String,
    /** The version of the edition at QuranEnc when the file was built; null where the list of QuranEnc names none. */
    val version: String? = null,
    val ayahs: Int = 0,
    val bytes: Long = 0,
    val sha256: String = "",
    val fetchedAt: String = "",
    val source: String = "",
)

@Serializable
private class BundledManifest(val editions: List<BundledManifestEntry> = emptyList())

/** One ayah of a bundled edition: [text] exactly as QuranEnc has it, [footnotes] as QuranEnc has them (empty when there are none). */
data class BundledAyah(
    val surah: Int,
    val ayah: Int,
    /** The number of the ayah in the whole Quran (1..6236). */
    val ayahNumber: Int,
    val text: String,
    val footnotes: String,
)

/**
 * The translations that ship inside the app: `files/translations/{key with ':' as '_'}.tsvgz` and the manifest `index.json`, built
 * by `scripts/translations/build_bundled.py`. They are read straight from the file, never copied into Room. A line of a file is
 * `surah TAB ayah TAB text TAB footnotes` with `\`, newline, tab and carriage return escaped (see [TsvText]).
 *
 * The manifest has to be read once ([ensureLoaded]) before [has] and [version] answer; [surah], [all] and [footnotes] do that
 * themselves. An unpacked edition (1-3 MB of text) is kept in memory; at most [CACHED_EDITIONS] of them, the least recently used goes
 * first. Unpacking happens on [Dispatchers.Default], never on the main thread.
 *
 * Only the lines that are asked for are parsed (docs/redesign/STARTUP_LOADING_PLAN.md): unpacking a file takes milliseconds, parsing
 * all 6236 lines took ~300 ms, so a surah parses its own lines and nothing else. The file is checked as a whole when it is unpacked
 * (exactly 6236 lines) and each line when it is parsed (its place, a non-empty text); a damaged surah gives an empty list.
 *
 * [readBytes] and [unzip] are parameters so that the loading can be tested without the resources machinery.
 */
class BundledTranslations(
    private val readBytes: suspend (String) -> ByteArray = { path -> Res.readBytes(path) },
    private val unzip: (ByteArray) -> ByteArray = ::gunzip,
) {
    private val mutex = Mutex()
    private var manifest: Map<String, BundledManifestEntry>? = null
    private val decoded = LinkedHashMap<String, Edition>()

    /** The editions of the manifest (empty before the manifest is read). */
    val keys: Set<String> get() = manifest?.keys.orEmpty()

    /** True when the manifest has [key]. Call [ensureLoaded] first (the repository does). */
    fun has(key: String): Boolean = manifest?.containsKey(key) == true

    /** The version of [key] named in the manifest: null for an edition that is not bundled or has no version. */
    fun version(key: String): String? = manifest?.get(key)?.version

    /** The manifest entry of [key]. */
    fun entry(key: String): BundledManifestEntry? = manifest?.get(key)

    /** Reads the manifest once; a missing or damaged manifest means "nothing is bundled" (the network is used), never a crash. */
    suspend fun ensureLoaded() {
        if (manifest != null) return
        mutex.withLock {
            if (manifest != null) return
            manifest = withContext(Dispatchers.Default) {
                runCatching { parseManifest(readBytes(MANIFEST_PATH).decodeToString()) }.getOrDefault(emptyMap())
            }
        }
    }

    /**
     * The ayahs of surah [number] of [key], in order; empty when [key] is not bundled or its file cannot be read. An edition with a
     * declared [AyahRemap] for this surah gives its lines under the standard ayahs; an ayah the table leaves empty is not in the list.
     */
    suspend fun surah(key: String, number: Int): List<BundledAyah> {
        val edition = edition(key) ?: return emptyList()
        val count = QuranFacts.ayahCount(number)
        if (count == 0) return emptyList()
        val first = QuranFacts.firstAyahNumber(number)
        val rows = runCatching {
            (0 until count).map { index ->
                val row = edition.row(first + index)
                BundledAyah(number, index + 1, first + index, row.text, row.footnotes)
            }
        }.getOrDefault(emptyList())
        val remap = TranslationCatalog.byKey(key)?.ayahRemap?.takeIf { it.surah == number }
        return if (remap == null || rows.isEmpty()) rows else remapped(remap, rows)
    }

    private fun remapped(remap: AyahRemap, rows: List<BundledAyah>): List<BundledAyah> {
        val bySource = rows.associateBy { it.ayah }
        return rows.mapNotNull { row ->
            val parts = remap.sourcesOf(row.ayah).mapNotNull(bySource::get)
            if (parts.isEmpty()) {
                null
            } else {
                BundledAyah(
                    row.surah, row.ayah, row.ayahNumber,
                    text = parts.joinToString(" ") { it.text },
                    footnotes = parts.map { it.footnotes }.filter { it.isNotEmpty() }.joinToString("\n"),
                )
            }
        }
    }

    /**
     * The whole text of [key] by number of the ayah in the Quran; empty when [key] is not bundled or its file cannot be read. An ayah
     * that a declared [AyahRemap] leaves without text is not a key.
     */
    suspend fun all(key: String): Map<Int, String> {
        val edition = edition(key) ?: return emptyMap()
        val map = runCatching {
            val map = LinkedHashMap<Int, String>(QuranFacts.AYAH_COUNT)
            for (number in 1..QuranFacts.AYAH_COUNT) map[number] = edition.row(number).text
            map
        }.getOrDefault(emptyMap()).toMutableMap()
        val remap = TranslationCatalog.byKey(key)?.ayahRemap
        if (remap == null || map.isEmpty()) return map
        val from = QuranFacts.firstAyahNumber(remap.surah)
        for (offset in 0 until QuranFacts.ayahCount(remap.surah)) map[from + offset] = ""
        surah(key, remap.surah).forEach { map[it.ayahNumber] = it.text }
        // An ayah without text is no key at all (the order of the others is kept).
        return map.filterValues { it.isNotEmpty() }
    }

    /** The footnotes of [key] by number of the ayah in the Quran; only the ayahs that have some. Not shown yet (stage 3b). */
    suspend fun footnotes(key: String): Map<Int, String> {
        val edition = edition(key) ?: return emptyMap()
        val map = runCatching {
            val map = LinkedHashMap<Int, String>()
            for (number in 1..QuranFacts.AYAH_COUNT) edition.row(number).footnotes.takeIf { it.isNotEmpty() }?.let { map[number] = it }
            map
        }.getOrDefault(emptyMap()).toMutableMap()
        val remap = TranslationCatalog.byKey(key)?.ayahRemap
        if (remap == null) return map
        val from = QuranFacts.firstAyahNumber(remap.surah)
        for (offset in 0 until QuranFacts.ayahCount(remap.surah)) map[from + offset] = ""
        surah(key, remap.surah).filter { it.footnotes.isNotEmpty() }.forEach { map[it.ayahNumber] = it.footnotes }
        return map.filterValues { it.isNotEmpty() }
    }

    internal class Row(val text: String, val footnotes: String)

    /**
     * An unpacked file: its text and where each of the 6236 lines starts and ends. [row] parses a line the first time it is asked
     * for and keeps it (two threads parsing the same line write the same value).
     */
    internal class Edition(private val text: String, private val starts: IntArray, private val ends: IntArray) {
        private val rows = arrayOfNulls<Row>(QuranFacts.AYAH_COUNT + 1)

        /** Ayah [number] (1..6236 in the Quran); throws when its line is damaged. */
        fun row(number: Int): Row = rows[number] ?: parse(number).also { rows[number] = it }

        private fun parse(number: Int): Row {
            val parts = text.substring(starts[number], ends[number]).split('\t')
            if (parts.size != 4) throw IllegalStateException("line $number: ${parts.size} fields")
            val surah = parts[0].toIntOrNull() ?: throw IllegalStateException("line $number: surah")
            val ayah = parts[1].toIntOrNull() ?: throw IllegalStateException("line $number: ayah")
            if (ayah > QuranFacts.ayahCount(surah) || QuranFacts.firstAyahNumber(surah) + ayah - 1 != number) {
                throw IllegalStateException("line $number: $surah:$ayah out of order")
            }
            val body = TsvText.unescape(parts[2])
            if (body.isBlank()) throw IllegalStateException("$surah:$ayah: empty text")
            return Row(body, TsvText.unescape(parts[3]))
        }
    }

    private suspend fun edition(key: String): Edition? {
        ensureLoaded()
        val entry = manifest?.get(key) ?: return null
        return mutex.withLock {
            decoded.remove(key)?.let { hit ->
                decoded[key] = hit // most recently used goes last
                return@withLock hit
            }
            val loaded = withContext(Dispatchers.Default) {
                StartupTiming.measure("bundled translation unpack ($key)") {
                    runCatching { index(unzip(readBytes(PATH_PREFIX + entry.file)).decodeToString()) }.getOrNull()
                }
            } ?: return@withLock null
            decoded[key] = loaded
            while (decoded.size > CACHED_EDITIONS) decoded.remove(decoded.keys.first())
            loaded
        }
    }

    /** Keys of the editions that are decoded in memory now, the least recently used first (for tests). */
    internal fun cachedKeys(): List<String> = decoded.keys.toList()

    companion object {
        const val PATH_PREFIX = "files/translations/"
        const val MANIFEST_PATH = PATH_PREFIX + "index.json"
        const val CACHED_EDITIONS = 2

        private val json = Json { ignoreUnknownKeys = true }

        /** Parses the manifest: edition key to its entry. */
        fun parseManifest(text: String): Map<String, BundledManifestEntry> =
            json.decodeFromString(BundledManifest.serializer(), text).editions.associateBy { it.key }

        /**
         * Finds the lines of a file: exactly 6236 non-empty lines (the ayahs of the Quran in order), otherwise it is rejected (a damaged
         * file is never shown). The lines themselves are parsed when they are asked for.
         */
        internal fun index(text: String): Edition {
            val starts = IntArray(QuranFacts.AYAH_COUNT + 2)
            val ends = IntArray(QuranFacts.AYAH_COUNT + 2)
            var count = 0
            var from = 0
            while (from < text.length) {
                val newline = text.indexOf('\n', from).let { if (it < 0) text.length else it }
                var end = newline
                if (end > from && text[end - 1] == '\r') end--
                if (end > from) {
                    count++
                    if (count > QuranFacts.AYAH_COUNT) throw IllegalStateException("more than ${QuranFacts.AYAH_COUNT} ayahs")
                    starts[count] = from
                    ends[count] = end
                }
                from = newline + 1
            }
            if (count != QuranFacts.AYAH_COUNT) throw IllegalStateException("$count ayahs, expected ${QuranFacts.AYAH_COUNT}")
            return Edition(text, starts, ends)
        }

        /** [index] and every line parsed: the whole file checked at once (tests, the build checks). */
        internal fun decode(text: String): Edition = index(text).also { edition ->
            for (number in 1..QuranFacts.AYAH_COUNT) edition.row(number)
        }

        /** The one instance of this phone (the repository and the update check ask the same manifest). */
        val shared: BundledTranslations by lazy { BundledTranslations() }
    }
}

/**
 * The escaping inside a field of a bundled file: `\` is `\\`, newline is `\n`, tab is `\t`, carriage return is `\r`; nothing else
 * changes (the text of QuranEnc is kept as it is).
 */
object TsvText {
    fun escape(field: String): String {
        if (field.none { it == '\\' || it == '\n' || it == '\t' || it == '\r' }) return field
        val out = StringBuilder(field.length + 8)
        for (char in field) {
            when (char) {
                '\\' -> out.append("\\\\")
                '\n' -> out.append("\\n")
                '\t' -> out.append("\\t")
                '\r' -> out.append("\\r")
                else -> out.append(char)
            }
        }
        return out.toString()
    }

    /** The reverse of [escape], read left to right; a backslash before any other character is kept as it is. */
    fun unescape(field: String): String {
        if ('\\' !in field) return field
        val out = StringBuilder(field.length)
        var index = 0
        while (index < field.length) {
            val char = field[index]
            if (char == '\\' && index + 1 < field.length) {
                when (val next = field[index + 1]) {
                    '\\' -> out.append('\\')
                    'n' -> out.append('\n')
                    't' -> out.append('\t')
                    'r' -> out.append('\r')
                    else -> out.append(char).append(next)
                }
                index += 2
            } else {
                out.append(char)
                index++
            }
        }
        return out.toString()
    }
}
