package tj.app.quran_todo.common.mushaf

/**
 * One card of the mushaf font picker (owner 2026-12-05): a printed font ([edition]) and whether its pages are drawn [compact]
 * (the 1421 glyphs with a narrow margin, so they come out larger on a small phone). The compact print has no files of its own: it
 * reads the pages of [MushafEdition.V2], so nothing is downloaded twice.
 *
 * Quran Foundation publishes no page font for a 1441 print and none for IndoPak (checked 2026-12-05 on verses.quran.com and
 * api.quran.com), so those two are not offered.
 */
enum class MushafFontChoice(val key: String, val edition: MushafEdition, val compact: Boolean) {
    V1("v1", MushafEdition.V1, false),
    V2("v2", MushafEdition.V2, false),
    V2_COMPACT("v2c", MushafEdition.V2, true),
    TAJWEED("v4", MushafEdition.TAJWEED, false),
    ;

    companion object {
        /** The page every card shows as its sample: Al-Fatihah, the same words in every print. */
        const val SAMPLE_PAGE = 1

        /** The lines of the sample: the first three of the page. */
        const val SAMPLE_LINES = 3

        /** The card that is the current choice. */
        fun of(edition: MushafEdition, compact: Boolean): MushafFontChoice =
            entries.firstOrNull { it.edition == edition && it.compact == (compact && edition == MushafEdition.V2) } ?: V1
    }
}
