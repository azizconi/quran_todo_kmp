package tj.app.quran_todo.ui.reader.components

import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.adaptive.LocalPaneEmbedded
import tj.app.quran_todo.ui.adaptive.LocalPaneListButton
import tj.app.quran_todo.ui.i18n.GoToCopy
import tj.app.quran_todo.ui.i18n.rememberPanesCopy
import tj.app.quran_todo.ui.i18n.ReaderCopy
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/** Height of the bar's button row (below the status bar). */
val ReaderTopBarRowHeight = 64.dp

/**
 * The reader's top bar, as in the mockup: round glass buttons (back, «Aa», «⋯») over the text, which fades out into the page
 * colour under them, and the surah name always in the middle (the juz and the page are only in the scrub bubble). A tap on the title opens "Go to".
 * There are no captions under the buttons and no counter: the scrubber on the right edge says where in the surah the reader is.
 */
@Composable
fun ReaderTopBar(
    surahName: String,
    copy: ReaderCopy,
    goTo: GoToCopy,
    onBack: () -> Unit,
    onTextSettings: () -> Unit,
    onMore: () -> Unit,
    /** The tap on the title: opens the sheet "Go to". */
    onGoTo: () -> Unit,
    modifier: Modifier = Modifier,
    /** The `DropdownMenu` of «⋯», anchored to its button (stage 3). */
    moreMenu: @Composable () -> Unit = {},
) {
    val colors = QhTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            // The bar sits over the list: taps on its empty part must not reach the ayahs behind it.
            .pointerInput(Unit) { }
            .drawBehind {
                // The bar is a solid page-colour backing (status bar included) so the text never shows between the buttons and under the
                // title; only a short strip below it fades out, drawn outside the bar's own bounds.
                drawRect(colors.readerBg)
                val fade = 20.dp.toPx()
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(colors.readerBg, colors.readerBg.copy(alpha = 0f)),
                        startY = size.height,
                        endY = size.height + fade,
                    ),
                    topLeft = androidx.compose.ui.geometry.Offset(0f, size.height),
                    size = androidx.compose.ui.geometry.Size(size.width, fade),
                )
            }
            .statusBarsPadding(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = ReaderTopBarRowHeight)
                .padding(horizontal = QhSpacing.x4),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2),
        ) {
            val embedded = LocalPaneEmbedded.current
            val listButton = LocalPaneListButton.current
            when {
                // A pane of a list-detail screen: «Суры» opens the list (tablet upright), or nothing (the list is beside it).
                embedded && listButton != null -> SurahsButton(label = rememberPanesCopy().surahsButton, onClick = tracked("reader_top_bar_surahs", listButton))
                embedded -> Spacer(Modifier.size(QhSpacing.x1))
                else -> GlassButton(contentDescription = copy.back, onClick = tracked("reader_top_bar_back", onBack)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = colors.ink, modifier = Modifier.size(QhSpacing.iconBar))
                }
            }
            // The title takes the room between the buttons and grows with the font instead of being cut.
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .pressable(onClick = tracked("reader_top_bar_go_to", onGoTo), shape = RoundedCornerShape(12.dp), onClickLabel = goTo.title)
                    .heightIn(min = QhSpacing.minTouch)
                    .padding(horizontal = QhSpacing.x1),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = surahName,
                    style = QhTheme.type.title2,
                    color = colors.ink,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
            }
            GlassButton(contentDescription = copy.textSettings, onClick = tracked("reader_top_bar_text_settings", onTextSettings)) {
                Text(text = "Aa", style = QhTheme.type.title2, color = colors.ink, maxLines = 1, modifier = Modifier.clearAndSetSemantics { })
            }
            Box {
                GlassButton(contentDescription = copy.more, onClick = tracked("reader_top_bar_more", onMore)) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = null, tint = colors.ink, modifier = Modifier.size(QhSpacing.iconBar))
                }
                moreMenu()
            }
        }
    }
}

/** The pill that slides the list of surahs in: a list icon and the word, the same glass as the round buttons. */
@Composable
internal fun SurahsButton(label: String, onClick: () -> Unit) {
    val colors = QhTheme.colors
    Row(
        Modifier
            .heightIn(min = QhSpacing.minTouch)
            .clip(CircleShape)
            .background(colors.surface.copy(alpha = 0.86f))
            .border(1.dp, colors.hairline, CircleShape)
            .pressable(onClick = onClick, shape = CircleShape, onClickLabel = label)
            .padding(horizontal = QhSpacing.x4),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2),
    ) {
        Icon(Icons.Rounded.Menu, contentDescription = null, tint = colors.ink, modifier = Modifier.size(QhSpacing.iconInline))
        Text(text = label, style = QhTheme.type.title2, color = colors.ink, maxLines = 1)
    }
}

/** A round glass button: the page colour a little see-through with a hairline, so the text under it stays a hint. */
@Composable
private fun GlassButton(contentDescription: String, onClick: () -> Unit, content: @Composable () -> Unit) {
    val colors = QhTheme.colors
    Box(
        Modifier
            .size(QhSpacing.minTouch)
            .clip(CircleShape)
            .background(colors.surface.copy(alpha = 0.86f))
            .border(1.dp, colors.hairline, CircleShape)
            .pressable(onClick = onClick, shape = CircleShape, onClickLabel = contentDescription)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
