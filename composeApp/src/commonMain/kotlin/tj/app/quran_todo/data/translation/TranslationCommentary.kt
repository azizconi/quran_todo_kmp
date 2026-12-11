package tj.app.quran_todo.data.translation

/**
 * One ayah of a translation, split into what the translation says and the translator's commentary.
 *
 * @property main the translation proper: the text with every commentary block taken out. Only whitespace at the cut is joined or
 * trimmed, no other character is changed.
 * @property commentary the inside of each `[[...]]` block, in order, character for character (the double brackets are the markup
 * and are not part of it). Empty when the ayah has no commentary.
 */
data class TranslationParts(val main: String, val commentary: List<String>) {
    val hasCommentary: Boolean get() = commentary.isNotEmpty()
}

/**
 * The commentary of the Russian "Al-Muntahab" (Tanzil): the translator's notes stand in the text between `[[` and `]]` (a surah
 * introduction on its first ayah, an explanation elsewhere). The text itself is never edited (the rule of AGENTS.md), so the screens
 * split it here and draw the commentary as a separate, muted block under the translation. The original string is what is copied and
 * shared.
 *
 * A `[[` without a closing `]]` is plain text. Footnote marks `[2]` of QuranEnc are not touched (one bracket).
 */
object TranslationCommentary {
    private const val OPEN = "[["
    private const val CLOSE = "]]"
    private const val CLOSING_PUNCTUATION = ".,;:!?"

    /** True when [text] has at least one complete block. */
    fun has(text: String): Boolean {
        val open = text.indexOf(OPEN)
        return open >= 0 && text.indexOf(CLOSE, open + OPEN.length) >= 0
    }

    fun split(text: String): TranslationParts {
        if (!has(text)) return TranslationParts(text, emptyList())
        val main = StringBuilder()
        val notes = ArrayList<String>()
        var index = 0
        while (index < text.length) {
            val open = text.indexOf(OPEN, index)
            val close = if (open < 0) -1 else text.indexOf(CLOSE, open + OPEN.length)
            if (close < 0) {
                join(main, text.substring(index))
                break
            }
            join(main, text.substring(index, open))
            notes += text.substring(open + OPEN.length, close).trim()
            index = close + CLOSE.length
        }
        return TranslationParts(main.toString().trim(), notes.filter { it.isNotEmpty() })
    }

    /** The translation proper of [text]: `split(text).main`. */
    fun main(text: String): String = split(text).main

    /**
     * Appends [piece] to [out]. The first piece stays as it is; after a cut the whitespace on both sides of it becomes one space,
     * and none before a mark of punctuation.
     */
    private fun join(out: StringBuilder, piece: String) {
        if (out.isEmpty()) {
            out.append(piece)
            return
        }
        while (out.isNotEmpty() && out.last().isWhitespace()) out.setLength(out.length - 1)
        val next = piece.trimStart()
        if (next.isEmpty()) return
        if (out.isNotEmpty() && next.first() !in CLOSING_PUNCTUATION) out.append(' ')
        out.append(next)
    }
}
