package tj.app.quran_todo.ui.feed

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.LaunchedEffect
import org.koin.compose.viewmodel.koinViewModel
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.components.QhCard
import tj.app.quran_todo.ui.components.QhIconTile
import tj.app.quran_todo.ui.i18n.rememberFeedCopy
import tj.app.quran_todo.ui.navigation.Dest
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * The «Meanings: ayah by ayah» card of the Quran tab (package H places it and passes [onOpen] to the navigation). It names the content,
 * says in one plain line what it is, and offers two actions that say where they start:
 * - the primary one, «Continue · Al-Baqarah, 2:255» (or «Start · Al-Fatihah» on a first use), opens `Dest.Feed()`;
 * - the second, «Choose a surah», opens `Dest.Feed(pick = true)`: the picker comes first.
 *
 * The place is the saved place of the feed itself, never the place of the reader.
 */
@Composable
fun FeedEntryCard(onOpen: (Dest.Feed) -> Unit, modifier: Modifier = Modifier) {
    val language = LocalAppLanguage.current
    val copy = rememberFeedCopy(language)
    val colors = QhTheme.colors
    val viewModel = koinViewModel<FeedViewModel>()
    LaunchedEffect(language) { viewModel.loadNames(language) }
    // Back from the feed the saved place may have moved.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshStart() }
    val ui by viewModel.ui.collectAsStateWithLifecycle()

    QhCard(modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
                QhIconTile(Icons.Rounded.Translate, tint = colors.primary)
                Text(
                    text = copy.title,
                    style = QhTheme.type.title2,
                    color = colors.ink,
                    modifier = Modifier.weight(1f),
                )
            }
            Text(text = copy.summary, style = QhTheme.type.body, color = colors.inkSecondary)
            // Tonal and text, not a solid button: the tab's one primary action is «Продолжить» reading (design rules §2).
            QhButton(
                text = ui.primaryLabel(language),
                onClick = { onOpen(Dest.Feed()) },
                modifier = Modifier.fillMaxWidth(),
                variant = QhButtonVariant.Tonal,
                size = QhButtonSize.M,
            )
            QhButton(
                text = copy.pickSurah,
                onClick = { onOpen(Dest.Feed(pick = true)) },
                modifier = Modifier.fillMaxWidth(),
                variant = QhButtonVariant.Ghost,
                size = QhButtonSize.M,
            )
        }
    }
}
