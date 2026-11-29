package tj.app.quran_todo.ui.feed

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.components.QhCard
import tj.app.quran_todo.ui.components.QhCardStyle
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.i18n.rememberReadingCopy
import tj.app.quran_todo.ui.reading.ReadingPlace
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * The two actions of the Quran tab, as two equal cards with an icon and one line each («Читать · страница с аятами», «Листать · по одному
 * аяту»), and under them one row «Продолжить · Аль-Бакара 255» that goes on from the shared place. Not a switch and not two buttons of the
 * same weight as the rest of the screen: the person chooses a way to read. [placeName] is the surah name in the language of the app; with
 * no place saved the row is absent.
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
                onClick = onRead,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            EntryCard(
                title = copy.quranScroll,
                line = copy.quranScrollSub,
                icon = Icons.Rounded.ViewAgenda,
                onClick = onScroll,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
        place?.let {
            val line = copy.quranContinueRow(placeName ?: "№ ${it.surah}", it.ayah)
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = QhSpacing.minTouch)
                    .pressable(onClick = onRead, shape = QhTheme.shapes.md, role = Role.Button)
                    .padding(horizontal = QhSpacing.x1)
                    .semantics { contentDescription = line },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2),
            ) {
                // Wraps at large text sizes: the place of reading is never cut.
                Text(text = line, style = QhTheme.type.callout, color = QhTheme.colors.primary, modifier = Modifier.weight(1f))
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = QhTheme.colors.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/** One of the two cards: an icon, the way (a title) and what it opens (one line). The whole card is the button. */
@Composable
private fun EntryCard(title: String, line: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit, modifier: Modifier) {
    val colors = QhTheme.colors
    QhCard(modifier = modifier, onClick = onClick, style = QhCardStyle.Standard) {
        Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(28.dp))
        Text(text = title, style = QhTheme.type.title2, color = colors.ink, modifier = Modifier.padding(top = QhSpacing.x2))
        Text(text = line, style = QhTheme.type.callout, color = colors.inkSecondary)
    }
}
