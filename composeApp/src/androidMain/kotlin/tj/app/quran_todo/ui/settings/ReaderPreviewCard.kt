package tj.app.quran_todo.ui.settings

import tj.app.quran_todo.ui.quran.displayQuranText
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tj.app.quran_todo.common.theme.ReadingFontStyle
import tj.app.quran_todo.common.utils.getQuranFontFamily
import tj.app.quran_todo.ui.components.AyahNumberRing
import tj.app.quran_todo.ui.components.RoundMark
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.orSnap
import tj.app.quran_todo.ui.reader.hideRubSign
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.translation.styleFootnoteMarks
import tj.app.quran_todo.ui.theme.QhTheme

/** One ayah of a live preview: its number inside the surah and its Arabic text. */
internal data class PreviewAyah(val number: Int, val text: String)

/** Al-Fatiha 1:2, the preview of the typography sheet. */
internal val FatihaSecondAyah = PreviewAyah(number = 2, text = "ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَٰلَمِينَ")

/**
 * A card on the reader paper (`readerBg`) that shows [ayahs] the way the reader will: the chosen
 * [fontStyle] at [fontSize], each ayah closed by its number ring. A new size springs to its value and a
 * new font crossfades, so the person watches the text answer to the controls under it.
 */
@Composable
internal fun ReaderPreviewCard(
    caption: String,
    ayahs: List<PreviewAyah>,
    fontStyle: ReadingFontStyle,
    fontSize: Int,
    modifier: Modifier = Modifier,
    /** A line in the interface text, to show the text step of the app (null: none). */
    uiSample: String? = null,
    /** The translation of the ayah as it is stored (marks like [1] are only styled), and its size in sp; null: none. */
    translation: String? = null,
    translationSize: Int = 18,
) {
    val colors = QhTheme.colors
    val shape = QhTheme.shapes.md
    val reduced = LocalReducedMotion.current
    val animatedSize by animateFloatAsState(
        targetValue = fontSize.toFloat(),
        animationSpec = QhMotion.snappy<Float>().orSnap(),
        label = "preview-size",
    )
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.readerBg)
            .border(1.dp, colors.hairline, shape)
            .animateContentSize(QhMotion.gentle<IntSize>().orSnap())
            .padding(QhSpacing.x4),
        verticalArrangement = Arrangement.spacedBy(QhSpacing.x2),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RoundMark(size = 14.dp, strokeWidth = 1.dp)
            Text(
                text = caption,
                style = QhTheme.type.callout,
                color = colors.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (uiSample != null) {
            Text(text = uiSample, style = QhTheme.type.body, color = colors.ink)
        }
        Crossfade(
            targetState = fontStyle,
            animationSpec = if (reduced) snap() else tween(QhMotion.Medium),
            label = "preview-font",
        ) { style ->
            PreviewText(ayahs = ayahs, fontStyle = style, size = animatedSize)
        }
        if (!translation.isNullOrBlank()) PreviewTranslation(text = translation, size = translationSize)
    }
}

/** The translation under the Arabic, at its own size; the footnote marks are small, raised and coloured, the text is not changed. */
@Composable
private fun PreviewTranslation(text: String, size: Int) {
    val colors = QhTheme.colors
    val markColor = colors.primary
    val annotated = remember(text, markColor) {
        buildAnnotatedString {
            append(text)
            styleFootnoteMarks(text, markColor)
        }
    }
    Text(
        text = annotated,
        // Urdu, Persian and Arabic tafsirs stand at the right edge: the direction comes from the text (stage 5 of MORE_LANGUAGES_PLAN).
        style = QhTheme.type.body.copy(fontSize = size.sp, lineHeight = (size * 1.45f).sp, textDirection = TextDirection.Content),
        color = colors.inkSecondary,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun PreviewText(ayahs: List<PreviewAyah>, fontStyle: ReadingFontStyle, size: Float) {
    val colors = QhTheme.colors
    val density = LocalDensity.current
    val family = getQuranFontFamily(fontStyle)
    val ringSp = (size * 0.85f).sp
    val ringDp = with(density) { ringSp.toDp() }

    val text = remember(ayahs, fontStyle) {
        buildAnnotatedString {
            ayahs.forEachIndexed { index, ayah ->
                append(displayQuranText(hideRubSign(ayah.text), fontStyle))
                append(' ')
                appendInlineContent(ringId(ayah.number), ayah.number.toString())
                if (index != ayahs.lastIndex) append(' ')
            }
        }
    }
    val inlineContent = remember(ayahs, ringSp) {
        ayahs.associate { ayah ->
            ringId(ayah.number) to InlineTextContent(
                Placeholder(
                    width = ringSp,
                    height = ringSp,
                    placeholderVerticalAlign = PlaceholderVerticalAlign.Center,
                ),
            ) { AyahNumberRing(number = ayah.number, size = ringDp) }
        }
    }
    Text(
        text = text,
        inlineContent = inlineContent,
        style = QhTheme.type.quranBody(family, size.sp),
        color = colors.ink,
        modifier = Modifier.fillMaxWidth(),
    )
}

private fun ringId(number: Int) = "ring-$number"
