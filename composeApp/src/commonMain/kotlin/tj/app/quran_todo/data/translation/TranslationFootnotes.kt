package tj.app.quran_todo.data.translation

/** A piece of a QuranEnc translation: plain text, or a footnote mark like `[2]` ([number] is the 2). */
sealed interface TranslationSegment {
    data class Plain(val text: String) : TranslationSegment

    /** [raw] is the mark exactly as it stands in the text (`[2]`): the characters of a translation are never changed. */
    data class Marker(val number: Int, val raw: String) : TranslationSegment
}

/**
 * The footnotes of QuranEnc (task F4b). The text of a translation has marks `[2]`, `[2011]`; the API gives the notes of the ayah as
 * one string `[2] Allah is a proper name...\n[3] Ar-Rahman...`. QuranEnc's terms forbid changing the text, so the marks stay in the
 * stored text and are only recognised here, by the one rule of [split]; the screens draw them small and raised.
 *
 * Brackets that are not a number (`[ва]`, `[and]`: words added by the translator) are plain text.
 */
object TranslationFootnotes {
    private const val MAX_DIGITS = 5

    /**
     * Splits [text] into plain pieces and marks, in order; joining `Plain.text` and `Marker.raw` gives [text] back. A mark is `[`,
     * one to five digits and `]`.
     */
    fun split(text: String): List<TranslationSegment> {
        if ('[' !in text) return listOf(TranslationSegment.Plain(text))
        val out = ArrayList<TranslationSegment>()
        var plainStart = 0
        var index = 0
        while (index < text.length) {
            val end = if (text[index] == '[') markerEnd(text, index) else -1
            if (end < 0) {
                index++
                continue
            }
            if (index > plainStart) out += TranslationSegment.Plain(text.substring(plainStart, index))
            out += TranslationSegment.Marker(text.substring(index + 1, end).toInt(), text.substring(index, end + 1))
            index = end + 1
            plainStart = index
        }
        if (plainStart < text.length) out += TranslationSegment.Plain(text.substring(plainStart))
        if (out.isEmpty()) out += TranslationSegment.Plain(text)
        return out
    }

    /** The index of the `]` of a mark that starts at [open], or -1 when there is no mark there. */
    private fun markerEnd(text: String, open: Int): Int {
        var index = open + 1
        while (index < text.length && text[index] in '0'..'9') index++
        val digits = index - open - 1
        return if (digits in 1..MAX_DIGITS && index < text.length && text[index] == ']') index else -1
    }

    /** The numbers of the marks in [text], in order. */
    fun markerNumbers(text: String): List<Int> = split(text).filterIsInstance<TranslationSegment.Marker>().map { it.number }

    /**
     * Parses the footnotes of one ayah: a line that starts with `[N]` begins note N; a line without a mark continues the previous
     * note (QuranEnc has notes of several lines). A line before the first mark is dropped. Empty input gives an empty map.
     */
    fun parse(notes: String): Map<Int, String> {
        if (notes.isBlank()) return emptyMap()
        val out = LinkedHashMap<Int, StringBuilder>()
        var current: StringBuilder? = null
        for (line in notes.split('\n')) {
            val end = if (line.startsWith("[")) markerEnd(line, 0) else -1
            if (end > 0) {
                val number = line.substring(1, end).toInt()
                val existing = out[number]
                if (existing != null) {
                    existing.append('\n').append(line.substring(end + 1).trim())
                    current = existing
                } else {
                    current = StringBuilder(line.substring(end + 1).trim()).also { out[number] = it }
                }
            } else if (current != null && line.isNotBlank()) {
                current.append('\n').append(line.trim())
            }
        }
        return out.mapValues { it.value.toString().trim() }
    }
}
