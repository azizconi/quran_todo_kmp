package tj.app.quran_todo.ui.quran

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.AnnotatedString
import tj.app.quran_todo.common.theme.LocalReadingFontStyle
import tj.app.quran_todo.common.theme.ReadingFontStyle

/**
 * Text preparation for the Quran faces (the same as `QuranGlyphs.prepare` on iOS): the Madinah face has no usable glyph for U+06DF
 * (small high rounded zero), which would show as a dotted circle, so there it is drawn as the sukun (U+0652) that stands for it in the
 * same text. The length never changes, so ranges of words, tajweed spans and the like stay valid.
 */
fun displayQuranText(text: String, face: ReadingFontStyle): String =
    if (face == ReadingFontStyle.MADINAH_MUSHAF && text.indexOf(RoundZero) >= 0) text.replace(RoundZero, Sukun) else text

/** The same for text with styles: the spans are kept. */
fun displayQuranText(text: AnnotatedString, face: ReadingFontStyle): AnnotatedString {
    val plain = displayQuranText(text.text, face)
    return if (plain == text.text) text else AnnotatedString(plain, text.spanStyles, text.paragraphStyles)
}

/** The text for the face the person reads in (the current one). */
@Composable
fun displayQuranText(text: String): String = displayQuranText(text, LocalReadingFontStyle.current)

private const val RoundZero = '۟'
private const val Sukun = 'ْ'
