package tj.app.quran_todo.ui.onboarding

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.i18n.OnboardingCopy
import tj.app.quran_todo.ui.state.ReaderLayout
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * Step 2 on Android: how to read (docs/redesign/ANDROID_SIMPLE_PLAN.md, wave B). Two cards, each with a small drawn preview of the
 * layout: the book (pages of the Mushaf) and the text by surah (the text reader, preselected). The choice lives in the view model
 * and is written to `UiPrefs` by the last screen of the onboarding, with the rest. The line "You can change this later in Settings"
 * is the footer note of the screen.
 */
@Composable
internal fun ReadingModeStep(
    copy: OnboardingCopy,
    selected: ReaderLayout,
    onChoose: (ReaderLayout) -> Unit,
) {
    StepColumn {
        StepHeader(copy.readingModeTitle, copy.readingModeSubtitle)
        ReadingModeCard(
            title = copy.readingModeBookTitle,
            body = copy.readingModeBookBody,
            selected = selected == ReaderLayout.MUSHAF,
            onClick = { onChoose(ReaderLayout.MUSHAF) },
        ) { BookPreview() }
        ReadingModeCard(
            title = copy.readingModeTextTitle,
            body = copy.readingModeTextBody,
            selected = selected == ReaderLayout.LIST,
            onClick = { onChoose(ReaderLayout.LIST) },
        ) { TextPreview() }
    }
}

/** A choice card: the preview on the start side, the title with a check mark and the line under it on the other. */
@Composable
private fun ReadingModeCard(
    title: String,
    body: String,
    selected: Boolean,
    onClick: () -> Unit,
    preview: @Composable () -> Unit,
) {
    val colors = QhTheme.colors
    ChoiceCard(selected = selected, onClick = onClick) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(QhSpacing.x4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            preview()
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(QhSpacing.x1)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = QhTheme.type.title1,
                        color = colors.ink,
                        modifier = Modifier.weight(1f),
                    )
                    if (selected) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                Text(text = body, style = QhTheme.type.callout, color = colors.inkSecondary)
            }
        }
    }
}

private val PreviewWidth = 92.dp
private val PreviewHeight = 96.dp

/** Two pages side by side with a gutter between them and thin lines of text on each (plain rectangles, no ornaments). */
@Composable
private fun BookPreview() {
    val colors = QhTheme.colors
    val paper = colors.readerBg
    val edge = colors.hairline
    val line = colors.inkTertiary.copy(alpha = LineAlpha)
    val accent = colors.primary.copy(alpha = 0.55f)
    Canvas(Modifier.width(PreviewWidth).height(PreviewHeight)) {
        val gutter = 3.dp.toPx()
        val pageWidth = (size.width - gutter) / 2f
        for (page in 0..1) {
            val left = page * (pageWidth + gutter)
            drawPage(paper, edge, Offset(left, 0f), Size(pageWidth, size.height))
            val inset = 8.dp.toPx()
            val textWidth = pageWidth - inset * 2
            // A thin frame line on top and the lines of text under it.
            drawBar(accent, Offset(left + inset, 9.dp.toPx()), Size(textWidth * 0.5f, 2.dp.toPx()))
            var y = 20.dp.toPx()
            val step = 8.dp.toPx()
            var row = 0
            while (y < size.height - 12.dp.toPx()) {
                val width = if (row % 5 == 4) textWidth * 0.6f else textWidth
                drawBar(line, Offset(left + inset, y), Size(width, 2.dp.toPx()))
                y += step
                row++
            }
            // The page number at the foot.
            drawBar(line, Offset(left + pageWidth / 2f - 5.dp.toPx(), size.height - 8.dp.toPx()), Size(10.dp.toPx(), 2.dp.toPx()))
        }
    }
}

/** One column: a bar for the surah header, then short lines of text of different lengths, one under another. */
@Composable
private fun TextPreview() {
    val colors = QhTheme.colors
    val paper = colors.readerBg
    val edge = colors.hairline
    val line = colors.inkTertiary.copy(alpha = LineAlpha)
    val header = colors.primary.copy(alpha = 0.55f)
    Canvas(Modifier.width(PreviewWidth).height(PreviewHeight)) {
        drawPage(paper, edge, Offset.Zero, size)
        val inset = 10.dp.toPx()
        val textWidth = size.width - inset * 2
        // The surah header: a wider bar, centered, with a thin rule under it.
        drawBar(header, Offset(size.width / 2f - textWidth * 0.3f, 10.dp.toPx()), Size(textWidth * 0.6f, 6.dp.toPx()))
        drawBar(edge, Offset(inset, 21.dp.toPx()), Size(textWidth, 1.dp.toPx()))
        val widths = floatArrayOf(1f, 0.82f, 0.94f, 0.6f, 0.9f, 0.7f, 1f)
        var y = 29.dp.toPx()
        var row = 0
        while (y < size.height - 8.dp.toPx() && row < widths.size) {
            drawBar(line, Offset(inset, y), Size(textWidth * widths[row], 2.dp.toPx()))
            y += 9.dp.toPx()
            row++
        }
    }
}

private const val LineAlpha = 0.6f

private fun DrawScope.drawPage(paper: Color, edge: Color, topLeft: Offset, size: Size) {
    val radius = CornerRadius(4.dp.toPx())
    drawRoundRect(paper, topLeft, size, radius)
    drawRoundRect(edge, topLeft, size, radius, style = Stroke(width = 1.dp.toPx()))
}

private fun DrawScope.drawBar(color: Color, topLeft: Offset, size: Size) {
    drawRoundRect(color, topLeft, size, CornerRadius(size.height / 2f))
}
