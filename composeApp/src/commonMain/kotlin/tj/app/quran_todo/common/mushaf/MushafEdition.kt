package tj.app.quran_todo.common.mushaf

/**
 * The printed fonts the pages of the mushaf can be drawn in (owner 2026-12-03: "choose and change the mushaf fonts", like Tarteel).
 * All three are the page fonts of the King Fahd Glorious Quran Printing Complex (KFGQPC), one font per page, served by Quran
 * Foundation (`verses.quran.com`), the same source and terms as the V1 fonts the app always used (`docs/redesign/MUSHAF_LAYOUT_LICENSE.md`):
 *
 *  - [V1]: the Madinah print of 1405 AH (QCF V1), the layout `code_v1` + `line_number` of the API's default.
 *  - [V2]: the Madinah print of 1421 AH (QCF V2), sharper letters; the layout `code_v2` + the lines of `mushaf=1`. The pages hold the
 *    same ayahs as V1 (checked on all 604), only the words on the lines differ.
 *  - [TAJWEED]: the same 1421 print with the tajweed rules in colour (QCF V4, COLR v0 + CPAL). Its glyphs are those of V2 (same
 *    codes), so it shares V2's layout files. The font has six palettes: 0 light, 1 dark, 2 sepia, then the same three without the
 *    tajweed colours; [palette] picks one ([MushafFontPalette] makes it the first one, the one every renderer draws).
 *
 * A page of each edition is two files with the edition's prefixes ([layoutPrefix], [fontPrefix]); V1 keeps the names it always had,
 * so nothing that was downloaded is lost.
 */
enum class MushafEdition(
    /** Kept in the preferences and sent to analytics. */
    val key: String,
    val layoutPrefix: String,
    val fontPrefix: String,
    val fontsBaseUrl: String,
    /** The word field of the API that holds the glyph codes of this font. */
    val glyphField: String,
    /** The `mushaf` parameter of the API whose `line_number` is the line of this print; null for the API's default (V1). */
    val mushafParam: Int?,
    /** The font draws its own colours (palettes), not the colour of the ink. */
    val colored: Boolean,
) {
    V1("v1", "mushaf_p", "mushaf_f", "https://verses.quran.com/fonts/quran/hafs/v1/ttf/", "code_v1", null, false),
    V2("v2", "mushafv2_p", "mushafv2_f", "https://verses.quran.com/fonts/quran/hafs/v2/ttf/", "code_v2", 1, false),
    TAJWEED("v4", "mushafv2_p", "mushafv4_f", "https://verses.quran.com/fonts/quran/hafs/v4/colrv1/ttf/", "code_v2", 1, true),
    ;

    /** The palette of the font for the theme: the light or the dark tajweed colours; 0 (the font as it is) for a plain font. */
    fun palette(dark: Boolean): Int = if (colored && dark) DARK_PALETTE else 0

    companion object {
        /** The edition of the people who never chose: the one the app always had, so their downloaded pages stay in use. */
        val DEFAULT = V1

        const val DARK_PALETTE = 1

        fun of(key: String?): MushafEdition = entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

/**
 * The palettes of a colour font (OpenType `CPAL`): a renderer draws palette 0, and neither CoreText nor Android lets an app pick
 * another one. [select] returns a copy of the font whose palette 0 is palette [index]: the 2-byte index of the first palette's colours
 * is set to that of [index]. The glyphs, the codes and every other table stay byte for byte as published.
 */
object MushafFontPalette {
    /** A copy of [font] that draws palette [index]; [font] itself for 0; null when it has no `CPAL` table or no such palette. */
    fun select(font: ByteArray, index: Int): ByteArray? {
        if (index == 0) return font
        if (font.size < 12 || index < 0) return null
        val tables = u16(font, 4)
        for (i in 0 until tables) {
            val record = 12 + 16 * i
            if (record + 16 > font.size) return null
            if (font[record] != 'C'.code.toByte() || font[record + 1] != 'P'.code.toByte() ||
                font[record + 2] != 'A'.code.toByte() || font[record + 3] != 'L'.code.toByte()
            ) continue
            val cpal = u32(font, record + 8)
            if (cpal < 0 || cpal + 12 > font.size) return null
            val palettes = u16(font, cpal + 4)
            if (index >= palettes || cpal + 12 + 2 * palettes > font.size) return null
            val first = cpal + 12
            val chosen = first + 2 * index
            return font.copyOf().also {
                it[first] = font[chosen]
                it[first + 1] = font[chosen + 1]
            }
        }
        return null
    }

    private fun u16(b: ByteArray, at: Int): Int = ((b[at].toInt() and 0xFF) shl 8) or (b[at + 1].toInt() and 0xFF)

    private fun u32(b: ByteArray, at: Int): Int =
        ((b[at].toInt() and 0xFF) shl 24) or ((b[at + 1].toInt() and 0xFF) shl 16) or
            ((b[at + 2].toInt() and 0xFF) shl 8) or (b[at + 3].toInt() and 0xFF)
}
