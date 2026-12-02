package tj.app.quran_todo.ui.reader

import tj.app.quran_todo.ui.state.ReaderLayout

/**
 * The four ways to read that «Aa» offers (stage 3). The stored value is [key] (`reader_view`); the old `reader_layout` and
 * `show_ayah_translation` are written from it and read back through [derive], so nothing that still reads them breaks.
 */
enum class ReaderView(val key: String) {
    ARABIC_TRANSLATION("arabic_translation"),
    TRANSLATION("translation"),
    ARABIC("arabic"),
    PAGES("pages");

    /** PAGES -> MUSHAF, else LIST. */
    val layout: ReaderLayout get() = if (this == PAGES) ReaderLayout.MUSHAF else ReaderLayout.LIST

    /** False only for TRANSLATION (a tap reveals the Arabic of an ayah). */
    val showsArabic: Boolean get() = this != TRANSLATION

    /** False for ARABIC and PAGES. */
    val showsTranslation: Boolean get() = this == ARABIC_TRANSLATION || this == TRANSLATION

    companion object {
        fun fromKey(key: String?): ReaderView? = entries.firstOrNull { it.key == key }

        /** The view the two old settings stand for: the mushaf is PAGES, the text with the translation is ARABIC_TRANSLATION. */
        fun derive(layout: ReaderLayout, showTranslation: Boolean): ReaderView = when {
            layout == ReaderLayout.MUSHAF -> PAGES
            showTranslation -> ARABIC_TRANSLATION
            else -> ARABIC
        }

        /** The rows of «Aa» that are stored views; the fifth row, «По одному аяту», is a jump into «Листать», not a view. */
        val Offered: List<ReaderView> = listOf(ARABIC_TRANSLATION, TRANSLATION, ARABIC, PAGES)
    }
}
