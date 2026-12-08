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

    /**
     * The row of an ayah carries a small label with its place in plain digits ([ayahLabel], 94:5) above the text, the way the apps
     * that show a translation do (Quran.com, Quran for Android, Muslim Pro, the cards of Tarteel): a person who reads the translation
     * may not read the Eastern Arabic digits of the sign that closes the Arabic (owner, 2026-12-08). The sign itself stays as the
     * mushaf prints it. True for the views that show the translation; ARABIC keeps the look of the mushaf, and PAGES is the mushaf.
     */
    val showsAyahLabel: Boolean get() = showsTranslation

    companion object {
        fun fromKey(key: String?): ReaderView? = entries.firstOrNull { it.key == key }

        /** The view the two old settings stand for: the mushaf is PAGES, the text with the translation is ARABIC_TRANSLATION. */
        fun derive(layout: ReaderLayout, showTranslation: Boolean): ReaderView = when {
            layout == ReaderLayout.MUSHAF -> PAGES
            showTranslation -> ARABIC_TRANSLATION
            else -> ARABIC
        }

        /**
         * The view of one visit of the text reader. [withTranslation] is a visit that came for the translation
         * (`Dest.Reader.withTranslation`): a saved view that hides it (ARABIC, PAGES) is shown as ARABIC_TRANSLATION, one that shows it
         * stays. Nothing is stored.
         */
        fun forVisit(saved: ReaderView, withTranslation: Boolean): ReaderView =
            if (withTranslation && !saved.showsTranslation) ARABIC_TRANSLATION else saved

        /** The text of the label of an ayah ([showsAyahLabel]): surah and ayah in plain digits in every language, 94:5. */
        fun ayahLabel(surah: Int, ayah: Int): String = "$surah:$ayah"

        /** The rows of «Aa» that are stored views; the fifth row, «По одному аяту», is a jump into «Листать», not a view. */
        val Offered: List<ReaderView> = listOf(ARABIC_TRANSLATION, TRANSLATION, ARABIC, PAGES)
    }
}
