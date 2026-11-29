package tj.app.quran_todo.ui.share

import androidx.compose.runtime.Immutable

/**
 * The six looks of the card "Share an ayah" (phase 5, decision 12). The [key] is the same word as the `rawValue` of `WallpaperStyle` on
 * iOS, so both platforms (and the analytics) name a look the same way. On Android all six are available to everyone; the iOS rule
 * that four of them come with Hifz+ stays where it is (decision 13).
 */
enum class ShareTemplate(
    val key: String,
    /** The word of the `template` parameter of `share_card` (snake_case, as every closed value of the catalog). */
    val analyticsName: String,
    val showsTranslation: Boolean = true,
) {
    DARK("dark", "dark"),
    PAPER("paper", "paper"),
    EMERALD("emerald", "emerald"),
    ARABIC_ONLY("arabicOnly", "arabic_only", showsTranslation = false),
    BLUR("blur", "blur"),
    MINIMAL("minimal", "minimal"),
    ;

    companion object {
        fun fromKey(key: String?): ShareTemplate? = entries.firstOrNull { it.key == key }
    }
}

/** A piece of the translation text: a run of words, or a footnote mark such as `[2]` that QuranEnc puts in the text. */
@Immutable
class TextPiece(val text: String, val isFootnoteMark: Boolean)

/**
 * What a card says: one ayah or a short range of one surah ([from]..[to], at most [MAX_AYAHS]), the Arabic text, the translation and
 * its source. The translation is exactly as it is stored: the rule of QuranEnc is that its text is never changed, so the footnote marks
 * `[n]` stay on the card (the renderer may draw them smaller and paler, see [translationPieces], but never drops a character).
 */
@Immutable
class ShareCardContent(
    val surah: Int,
    val from: Int,
    val to: Int,
    /** The Arabic text of the ayahs, in the font of the mushaf when it is drawn. */
    val arabic: String,
    /** The translation as stored; null when the person reads without one (or the template is [ShareTemplate.ARABIC_ONLY]). */
    val translation: String?,
    /** The name of the translation edition and its author, as the line of the source ("Translation: ..."); null without a translation. */
    val source: String?,
    /** The name of the surah in the language of the app ("Al-Fatihah"); the card then says "Al-Fatihah 1:1". Null: the reference alone. */
    val surahName: String? = null,
) {
    /** `94:5–6` (an en dash) for a screen, `94:5-6` (a hyphen) for the picture. */
    fun reference(dash: String = "–"): String = if (to > from) "$surah:$from$dash$to" else "$surah:$from"

    /** The line of the card under the text: the surah name and the reference ("Al-Fatihah 1:1"), or the reference alone. */
    fun label(dash: String = "–"): String = surahName?.trim()?.takeIf { it.isNotEmpty() }?.let { "$it ${reference(dash)}" } ?: reference(dash)

    /** The translation cut into runs of words and footnote marks; joined again the pieces give the translation, character for character. */
    fun translationPieces(): List<TextPiece> = translation?.let(::splitFootnoteMarks).orEmpty()

    /** The text of [template] that is drawn as the translation: null for the look without one. */
    fun translationFor(template: ShareTemplate): String? = if (template.showsTranslation) translation else null

    companion object {
        /** The signature line at the bottom of the card (the name of the app; the same on every look and in every language). */
        const val SIGNATURE = "Quran Hifz"

        /** The most ayahs one card holds (a longer text would not stay readable on a phone screen). */
        const val MAX_AYAHS = 8

        /** The last ayah of a card that starts at [from] and was asked to end at [to]: at most [MAX_AYAHS] ayahs. */
        fun clampedTo(from: Int, to: Int): Int = to.coerceIn(from, from + MAX_AYAHS - 1)

        private const val MAX_MARK_DIGITS = 5

        /** `[2]`, `[2011]`: one to five ASCII digits between square brackets. */
        fun splitFootnoteMarks(text: String): List<TextPiece> {
            val pieces = ArrayList<TextPiece>()
            val plain = StringBuilder()
            var i = 0
            while (i < text.length) {
                if (text[i] == '[') {
                    val close = text.indexOf(']', i + 1)
                    if (close > i + 1) {
                        val digits = text.substring(i + 1, close)
                        if (digits.length <= MAX_MARK_DIGITS && digits.all { it in '0'..'9' }) {
                            if (plain.isNotEmpty()) {
                                pieces.add(TextPiece(plain.toString(), isFootnoteMark = false))
                                plain.clear()
                            }
                            pieces.add(TextPiece(text.substring(i, close + 1), isFootnoteMark = true))
                            i = close + 1
                            continue
                        }
                    }
                }
                plain.append(text[i])
                i++
            }
            if (plain.isNotEmpty()) pieces.add(TextPiece(plain.toString(), isFootnoteMark = false))
            return pieces
        }
    }
}
