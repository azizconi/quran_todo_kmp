package tj.app.quran_todo.ui.translation

import androidx.compose.ui.text.style.TextDirection
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.VerbatimTtsAnnotation
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.clickable
import tj.app.quran_todo.data.translation.TranslationCommentary
import tj.app.quran_todo.data.translation.TranslationFootnotes
import tj.app.quran_todo.data.translation.TranslationSegment
import tj.app.quran_todo.ui.components.QhSheet
import tj.app.quran_todo.ui.i18n.FootnoteCopy
import tj.app.quran_todo.ui.i18n.rememberFootnoteCopy
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

private val MarkStyle = SpanStyle(baselineShift = BaselineShift.Superscript, fontSize = 0.72.em, fontWeight = FontWeight.SemiBold)

/**
 * The text of a QuranEnc translation with its footnote marks `[2]` drawn small and raised (task F4b); a tap on a mark opens a sheet
 * with the note. The characters of the text are never changed (QuranEnc's terms), only styled.
 *
 * [footnotes] is the string of QuranEnc for the ayah (`[2] ...\n[3] ...`). A mark without a note, and any text without notes, stays
 * plain text. A screen reader says "Footnote 2" for a mark and offers it as a link.
 */
@Composable
fun FootnoteText(
    text: String,
    footnotes: String?,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    // The translator's commentary [[...]] (ru.muntahab) is not part of the translation: it is its own muted block under it.
    val parts = remember(text) { TranslationCommentary.split(text) }
    if (!parts.hasCommentary) {
        FootnoteTextBody(text, footnotes, style, color, modifier, maxLines, overflow)
        return
    }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
        if (parts.main.isNotEmpty()) FootnoteTextBody(parts.main, footnotes, style, color, Modifier, maxLines, overflow)
        CommentaryBlock(parts.commentary, style)
    }
}

@Composable
private fun FootnoteTextBody(
    text: String,
    footnotes: String?,
    style: TextStyle,
    color: Color,
    modifier: Modifier,
    maxLines: Int,
    overflow: TextOverflow,
) {
    val notes = remember(footnotes) { if (footnotes.isNullOrBlank()) emptyMap() else TranslationFootnotes.parse(footnotes) }
    // Stage 5 of MORE_LANGUAGES_PLAN: the direction of the paragraph comes from the text (Urdu, Persian and the Arabic tafsirs run
    // right to left inside a left-to-right screen), and the text takes the whole width, so that a short line stands at its own start.
    val style = style.copy(textDirection = TextDirection.Content)
    val modifier = modifier.fillMaxWidth()
    if (notes.isEmpty() || '[' !in text) {
        Text(text = text, style = style, color = color, modifier = modifier, maxLines = maxLines, overflow = overflow)
        return
    }
    var opened by remember { mutableStateOf<Int?>(null) }
    val copy = rememberFootnoteCopy()
    val markColor = QhTheme.colors.primary
    val annotated = remember(text, notes, copy, markColor) {
        footnoted(text, notes, copy, markColor) { opened = it }
    }
    Text(text = annotated, style = style, color = color, modifier = modifier, maxLines = maxLines, overflow = overflow)
    opened?.let { number ->
        notes[number]?.let { body -> FootnoteSheet(number = number, body = body, copy = copy, onDismiss = { opened = null }) }
    }
}

/**
 * The commentary of a translator under a translation: a small label, then the text in a smaller, muted type, folded to three lines with
 * a "more" button when it is longer. The characters are the ones of the source.
 */
@Composable
fun CommentaryBlock(commentary: List<String>, base: TextStyle, modifier: Modifier = Modifier) {
    if (commentary.isEmpty()) return
    val copy = rememberFootnoteCopy()
    val colors = QhTheme.colors
    val body = commentary.joinToString("\n\n")
    var expanded by remember(body) { mutableStateOf(false) }
    var overflows by remember(body) { mutableStateOf(false) }
    val size = if (base.fontSize.isSpecified) base.fontSize * 0.85f else QhTheme.type.callout.fontSize
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = copy.commentary, style = QhTheme.type.label, color = colors.inkSecondary)
        Text(
            text = body,
            style = base.copy(fontSize = size, lineHeight = TextUnit.Unspecified, textDirection = TextDirection.Content),
            color = colors.inkSecondary,
            maxLines = if (expanded) Int.MAX_VALUE else COMMENTARY_FOLDED_LINES,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { if (!expanded) overflows = it.hasVisualOverflow },
            modifier = Modifier.fillMaxWidth(),
        )
        if (overflows || expanded) {
            Text(
                text = if (expanded) copy.less else copy.more,
                style = QhTheme.type.label,
                color = colors.primary,
                modifier = Modifier.clickable(role = Role.Button) { expanded = !expanded }.padding(vertical = 6.dp),
            )
        }
    }
}

private const val COMMENTARY_FOLDED_LINES = 3

/**
 * [text] as an [AnnotatedString] whose marks that have a note in [notes] are small, raised, coloured and tappable ([onOpen] gets the
 * number); every other character, and every mark without a note, is appended as it is.
 */
@OptIn(ExperimentalTextApi::class)
internal fun footnoted(
    text: String,
    notes: Map<Int, String>,
    copy: FootnoteCopy,
    markColor: Color,
    onOpen: (Int) -> Unit,
): AnnotatedString = buildAnnotatedString {
    TranslationFootnotes.split(text).forEach { segment ->
        when (segment) {
            is TranslationSegment.Plain -> append(segment.text)
            is TranslationSegment.Marker -> if (segment.number in notes) {
                val link = LinkAnnotation.Clickable(
                    tag = "footnote-${segment.number}",
                    styles = TextLinkStyles(style = MarkStyle.copy(color = markColor)),
                    linkInteractionListener = { onOpen(segment.number) },
                )
                pushTtsAnnotation(VerbatimTtsAnnotation(copy.mark(segment.number)))
                withLink(link) { append(segment.raw) }
                pop()
            } else {
                append(segment.raw)
            }
        }
    }
}

/**
 * The search results: the marks of [text] are small and raised ([MarkStyle]) but not tappable, since a row of the results opens the
 * reader at that ayah, where the marks open their notes. Applied to the characters of [text] in place, so the ranges of the found
 * words stay where they are.
 */
internal fun AnnotatedString.Builder.styleFootnoteMarks(text: String, markColor: Color) {
    var offset = 0
    TranslationFootnotes.split(text).forEach { segment ->
        val length = when (segment) {
            is TranslationSegment.Plain -> segment.text.length
            is TranslationSegment.Marker -> segment.raw.length.also { addStyle(MarkStyle.copy(color = markColor), offset, offset + it) }
        }
        offset += length
    }
}

/** The sheet with the text of one footnote. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FootnoteSheet(number: Int, body: String, copy: FootnoteCopy, onDismiss: () -> Unit) {
    QhSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = QhSpacing.x4),
            verticalArrangement = Arrangement.spacedBy(QhSpacing.x3),
        ) {
            Text(text = copy.sheetTitle(number), style = QhTheme.type.title2, color = QhTheme.colors.primary)
            Text(text = body, style = QhTheme.type.body, color = QhTheme.colors.ink)
        }
    }
}
