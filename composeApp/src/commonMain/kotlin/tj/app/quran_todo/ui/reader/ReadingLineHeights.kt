package tj.app.quran_todo.ui.reader

import tj.app.quran_todo.common.theme.ReadingFontStyle

/**
 * UX26-J: the line height of the Quran text in list mode as a multiple of the font size, per face. The same numbers as iOS
 * (`QhQuranFace.readingLineFactor`, UX26-F): measured on all words of the Quran so that shadda with harakat and the pause marks never touch
 * the line above. Nastaliq has tall strokes and needs more than 2.2.
 */
object ReadingLineHeights {
    fun factor(style: ReadingFontStyle): Float = when (style) {
        ReadingFontStyle.AMIRI_QURAN -> 2.2f
        ReadingFontStyle.MADINAH_MUSHAF -> 1.9f
        ReadingFontStyle.SCHEHERAZADE_NEW -> 2.2f
        ReadingFontStyle.LATEEF -> 1.9f
        ReadingFontStyle.NOTO_NASKH_ARABIC -> 1.9f
        ReadingFontStyle.NOTO_NASTALIQ_URDU -> 2.6f
        ReadingFontStyle.AREF_RUQAA_INK -> 2.2f
    }
}
