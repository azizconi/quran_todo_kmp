@file:OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)

package tj.app.quran_todo.ui.feed

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.i18n.rememberReadingCopy
import tj.app.quran_todo.ui.motion.SharedResize
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.motion.sharedBoundsKey
import tj.app.quran_todo.ui.reading.ReadingPlace
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * Shared bounds of the two cards of the Quran tab (mockup MotionZoom): the card zooms into the screen it opens. «Листать» ends in the
 * root of [FeedScreen]; «Читать» is ready for the reader to take the same key ([QuranCardKeys.Read]) on its root.
 */
object QuranCardKeys {
    const val Read = "quran-card-read"
    const val Scroll = "quran-card-scroll"
}

/**
 * The two actions of the Quran tab (mockup Quran): «Читать · Страница с аятами» as the filled green card and «Листать · По одному аяту»
 * as the white one, and under them one gray line «Продолжить · Аль-Бакара 255 ›» that goes on from the shared place. Not a switch: the
 * person chooses a way to read. [placeName] is the surah name in the language of the app; with no place saved the line is absent.
 */
@Composable
fun ScrollEntryButtons(
    place: ReadingPlace?,
    onRead: () -> Unit,
    onScroll: () -> Unit,
    modifier: Modifier = Modifier,
    placeName: String? = null,
) {
    val copy = rememberReadingCopy()
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3),
        ) {
            EntryCard(
                title = copy.quranRead,
                line = copy.quranReadSub,
                icon = Icons.Rounded.MenuBook,
                filled = true,
                key = QuranCardKeys.Read,
                onClick = onRead,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            EntryCard(
                title = copy.quranScroll,
                line = copy.quranScrollSub,
                icon = Icons.Rounded.ViewAgenda,
                filled = false,
                key = QuranCardKeys.Scroll,
                onClick = onScroll,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
        place?.let {
            val name = "${placeName ?: "№ ${it.surah}"} ${it.ayah}"
            val colors = QhTheme.colors
            val line = "${copy.quranContinueWord} · $name"
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = QhSpacing.minTouch)
                    .pressable(onClick = onRead, shape = QhTheme.shapes.md, role = Role.Button)
                    .padding(horizontal = QhSpacing.x1)
                    .semantics { contentDescription = line },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(QhSpacing.x1),
            ) {
                // Gray text, the place in semibold ink (mockup); it wraps at large text sizes: the place of reading is never cut.
                Text(
                    text = buildAnnotatedString {
                        append(copy.quranContinueWord + " · ")
                        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = colors.ink)) { append(name) }
                    },
                    style = QhTheme.type.callout,
                    color = colors.inkSecondary,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = colors.inkTertiary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/**
 * One of the two cards: an icon on top, the way (a title) and what it opens (one line) at the foot. [filled] is the main card: green
 * with white text; the other is white. The whole card is the button and the bounds of its zoom into the screen it opens.
 */
@Composable
private fun EntryCard(
    title: String,
    line: String,
    icon: ImageVector,
    filled: Boolean,
    key: String,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val colors = QhTheme.colors
    val shape = RoundedCornerShape(26.dp)
    val titleColor = if (filled) colors.onPrimary else colors.ink
    val lineColor = if (filled) colors.onPrimary.copy(alpha = 0.88f) else if (colors.isDark) colors.inkSecondary else androidx.compose.ui.graphics.Color(0xFF4E5A55)
    Column(
        modifier
            .sharedBoundsKey(key, SharedResize.Remeasure)
            .heightIn(min = 112.dp)
            .pressable(onClick = onClick, shape = shape, highlight = !filled)
            .clip(shape)
            .background(if (filled) colors.primary else if (colors.isDark) colors.surface else androidx.compose.ui.graphics.Color.White)
            .padding(horizontal = QhSpacing.x4, vertical = 14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Icon(icon, contentDescription = null, tint = if (filled) colors.onPrimary else colors.primary, modifier = Modifier.size(28.dp))
        Column(Modifier.padding(top = QhSpacing.x2)) {
            Text(text = title, style = QhTheme.type.title2.copy(fontSize = androidx.compose.ui.unit.TextUnit(20f, androidx.compose.ui.unit.TextUnitType.Sp)), color = titleColor)
            Text(text = line, style = QhTheme.type.label, color = lineColor)
        }
    }
}
