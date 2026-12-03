package tj.app.quran_todo.data.translation

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.data.database.entity.translation.AyahTranslationEntity
import tj.app.quran_todo.data.database.entity.translation.AyahTranslationNoteEntity

/** One entry of `index.json` of the mirror (written by `scripts/translations/build_mirror.py publish`). */
@Serializable
data class MirrorEntry(
    val key: String,
    val file: String,
    /** The version of the edition at QuranEnc when the file was made. */
    val version: String? = null,
    val ayahs: Int = 0,
    val bytes: Long = 0,
    val sha256: String = "",
)

@Serializable
private class MirrorIndex(val editions: List<MirrorEntry> = emptyList())

/** The text of an edition from one file of the mirror, ready for Room: the same rows as 114 requests to QuranEnc give. */
class MirrorEdition(val version: String?, val rows: List<AyahTranslationEntity>, val notes: List<AyahTranslationNoteEntity>)

/**
 * Our mirror of QuranEnc (docs/redesign/MORE_LANGUAGES_PLAN.md, stage 3): one `.tsvgz` per edition, the same format as the files
 * inside the app, the text of QuranEnc unchanged, with its version and sha256 in `index.json`. One request instead of 114.
 *
 * The mirror is only a faster road to the same text: a file is used only when its sum and size match the index, it decodes to the
 * 6236 ayahs in order, and its version is the newest one the app knows (QuranEnc asks that the latest version be kept). Anything
 * else and the repository asks QuranEnc itself.
 */
object TranslationMirror {
    private val json = Json { ignoreUnknownKeys = true }

    /** The URL of a file of the mirror: [base] ends with `/`. */
    fun url(base: String, file: String): String = base + file

    const val INDEX = "index.json"

    /** Edition key to its entry; a damaged index is an empty one (the repository then goes to QuranEnc). */
    fun parseIndex(text: String): Map<String, MirrorEntry> =
        runCatching { json.decodeFromString(MirrorIndex.serializer(), text).editions.associateBy { it.key } }.getOrDefault(emptyMap())

    /** True when the mirror has the version the app wants: the newest known, or any when the app knows none. */
    fun isCurrent(entry: MirrorEntry, latest: String?): Boolean = latest == null || entry.version == latest

    /**
     * The rows of [bytes] (the gzip file of [entry]) for [key]; throws when the size or the sum differ or the text is not whole,
     * so a damaged or changed file is never stored.
     */
    fun decode(entry: MirrorEntry, bytes: ByteArray, key: String, unzip: (ByteArray) -> ByteArray = ::gunzip): MirrorEdition {
        if (entry.bytes > 0 && bytes.size.toLong() != entry.bytes) throw IllegalStateException("$key: ${bytes.size} bytes, expected ${entry.bytes}")
        val sum = Sha256.hex(bytes)
        if (!sum.equals(entry.sha256, ignoreCase = true)) throw IllegalStateException("$key: sha256 $sum, expected ${entry.sha256}")
        val edition = BundledTranslations.decode(unzip(bytes).decodeToString())
        val rows = ArrayList<AyahTranslationEntity>(QuranFacts.AYAH_COUNT)
        val notes = ArrayList<AyahTranslationNoteEntity>()
        for (surah in 1..QuranFacts.SURAH_COUNT) {
            val first = QuranFacts.firstAyahNumber(surah)
            for (index in 0 until QuranFacts.ayahCount(surah)) {
                val number = first + index
                val row = edition.row(number)
                rows += AyahTranslationEntity(ayahNumber = number, surahNumber = surah, languageCode = key, text = row.text)
                val note = row.footnotes
                if (note.isNotBlank()) notes += AyahTranslationNoteEntity(editionKey = key, surahNumber = surah, ayahNumber = number, text = note)
            }
        }
        return MirrorEdition(entry.version, rows, notes)
    }
}
