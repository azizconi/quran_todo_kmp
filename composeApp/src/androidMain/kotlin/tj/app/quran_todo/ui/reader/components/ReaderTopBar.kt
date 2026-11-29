package tj.app.quran_todo.ui.reader.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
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
import tj.app.quran_todo.ui.i18n.GoToCopy
import tj.app.quran_todo.ui.i18n.MushafCopy
import tj.app.quran_todo.ui.i18n.ReaderCopy
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.reader.MushafPlace
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/** Height of the bar's button row (below the status bar). */
val ReaderTopBarRowHeight = 64.dp

/**
 * The reader's top bar, as in the mockup: round glass buttons (back, «Aa», «⋯») over the text, which fades out into the page
 * colour under them, and the surah name always in the middle with "Juz 3 · p. 42" under it. A tap on the title opens "Go to".
 * There are no captions under the buttons and no counter: the scrubber on the right edge says where in the surah the reader is.
 *
 * [place] is a derived state, so the line under the name only recomposes when the juz or the page of the top ayah really changes.
 */
@Composable
fun ReaderTopBar(
    surahName: String,
    place: State<MushafPlace?>,
    copy: ReaderCopy,
    mushaf: MushafCopy,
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
                // The text goes under the bar and fades out: page colour to transparent, status bar included.
                drawRect(
                    Brush.verticalGradient(
                        0f to colors.readerBg,
                        0.55f to colors.readerBg,
                        1f to colors.readerBg.copy(alpha = 0f),
                    ),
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
            GlassButton(contentDescription = copy.back, onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = colors.ink, modifier = Modifier.size(QhSpacing.iconBar))
            }
            // The title takes the room between the buttons and grows with the font instead of being cut.
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .pressable(onClick = onGoTo, shape = RoundedCornerShape(12.dp), onClickLabel = goTo.title)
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
                PlaceLine(place = place, mushaf = mushaf)
            }
            GlassButton(contentDescription = copy.textSettings, onClick = onTextSettings) {
                Text(text = "Aa", style = QhTheme.type.title2, color = colors.ink, maxLines = 1, modifier = Modifier.clearAndSetSemantics { })
            }
            Box {
                GlassButton(contentDescription = copy.more, onClick = onMore) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = null, tint = colors.ink, modifier = Modifier.size(QhSpacing.iconBar))
                }
                moreMenu()
            }
        }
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

/**
 * "Juz 3 · p. 42" for the ayah on top. This leaf is the only thing that recomposes while reading, and only when the value really
 * changed (a data class compares equal), so scrolling inside one page does not touch it.
 */
@Composable
private fun PlaceLine(place: State<MushafPlace?>, mushaf: MushafCopy) {
    val current = place.value ?: return
    val text = remember(current, mushaf) { "${mushaf.juzLabel(current.juz)} · ${mushaf.pageLabel(current.page)}" }
    Text(
        text = text,
        style = QhTheme.type.callout,
        color = QhTheme.colors.inkSecondary,
        textAlign = TextAlign.Center,
    )
}
