package tj.app.quran_todo.ui.reader.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit

/** The number in Eastern Arabic digits, as the mushaf prints it: 255 becomes ٢٥٥. */
internal fun arabicIndicDigits(number: Int): String =
    number.toString().map { '٠' + (it - '0') }.joinToString("")

/**
 * The sign at the end of an ayah, ﴿٢٥٥﴾: the brackets in gold and the number bold (in [numberColor], which also carries the
 * status of the ayah). It is a suffix of the Arabic paragraph, so it ends the last line like in the mushaf. A [weak] ayah gets
 * a small dot after it in [weakColor].
 */
internal fun ayahEndMark(
    number: Int,
    bracketColor: Color,
    numberColor: Color,
    weak: Boolean,
    weakColor: Color,
    fontSize: TextUnit,
    /** M5 mode "Color": the ink of the group colours the sign and its number. [similarFill] is kept for callers; a span background would draw a box around the glyph, so it is not used. */
    similarInk: Color? = null,
    similarFill: Color? = null,
): AnnotatedString = buildAnnotatedString {
    // A no-break space keeps the sign off a line of its own and gives it the gap of the mockup.
    append(' ')
    withStyle(SpanStyle(color = similarInk ?: bracketColor, fontSize = fontSize)) {
        append('﴿')
        withStyle(SpanStyle(color = similarInk ?: numberColor, fontWeight = FontWeight.Bold)) { append(arabicIndicDigits(number)) }
        append('﴾')
    }
    if (weak) withStyle(SpanStyle(color = weakColor, fontSize = fontSize)) { append(" ●") }
}
