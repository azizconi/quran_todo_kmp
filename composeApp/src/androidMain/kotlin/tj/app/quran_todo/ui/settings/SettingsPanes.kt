package tj.app.quran_todo.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.adaptive.LocalWindowLayout
import tj.app.quran_todo.ui.adaptive.PaneScope
import tj.app.quran_todo.ui.adaptive.landscape
import tj.app.quran_todo.ui.adaptive.rememberPaneSplit
import tj.app.quran_todo.ui.features.FeaturesScreen
import tj.app.quran_todo.ui.navigation.SettingsPageId
import tj.app.quran_todo.ui.theme.QhTheme

/** The body of a page of the settings: the one `when` of the pushed screen and of the pane beside the list. */
@Composable
fun SettingsPageHost(
    page: SettingsPageId,
    onBack: () -> Unit,
    onOpenTextSize: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenFeatures: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenSources: () -> Unit,
) {
    when (page) {
        SettingsPageId.Reading -> SettingsReadingPage(onBack = onBack)
        SettingsPageId.Look -> SettingsLookPage(onBack = onBack, onOpenTextSize = onOpenTextSize)
        SettingsPageId.Reminders -> SettingsRemindersPage(onBack = onBack)
        SettingsPageId.Data -> SettingsDataPage(onBack = onBack, onOpenDownloads = onOpenDownloads, onOpenNotes = onOpenNotes)
        SettingsPageId.About -> SettingsAboutPage(
            onBack = onBack,
            onOpenFeatures = onOpenFeatures,
            onOpenPrivacy = onOpenPrivacy,
            onOpenSources = onOpenSources,
        )
        SettingsPageId.Features -> FeaturesScreen(onBack = onBack)
    }
}

/**
 * The Settings tab on a wide window in landscape (or a book-posture fold): the list on the start side, the page of the chosen row beside
 * it (the row is marked). The rows that open a screen of their own (goals, text and font, downloads, notes, privacy, sources) push it as
 * before. Upright (portrait) the tab is the list alone and a row pushes its page, as on a phone.
 */
@Composable
fun SettingsPanes(
    onOpenMyGoals: () -> Unit,
    onOpenPage: (SettingsPageId) -> Unit,
    onOpenTextSize: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenSources: () -> Unit,
    tabBottomSpace: Dp,
) {
    val layout = LocalWindowLayout.current
    if (!layout.landscape) {
        SettingsScreen(onOpenMyGoals = onOpenMyGoals, onOpenPage = onOpenPage, tabBottomSpace = tabBottomSpace)
        return
    }
    val colors = QhTheme.colors
    var page by rememberSaveable { mutableStateOf(SettingsPageId.Reading) }
    val goals by rememberUpdatedState(onOpenMyGoals)
    val textSize by rememberUpdatedState(onOpenTextSize)
    val downloads by rememberUpdatedState(onOpenDownloads)
    val notes by rememberUpdatedState(onOpenNotes)
    val privacy by rememberUpdatedState(onOpenPrivacy)
    val sources by rememberUpdatedState(onOpenSources)

    BoxWithConstraints(Modifier.fillMaxSize().background(colors.bgGrouped)) {
        val total = maxWidth
        val split = rememberPaneSplit(total)
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.width(split.start).fillMaxHeight()) {
                PaneScope(split.start) {
                    SettingsScreen(
                        onOpenMyGoals = { goals() },
                        onOpenPage = { page = it },
                        tabBottomSpace = tabBottomSpace,
                        selected = page,
                    )
                }
            }
            Spacer(
                Modifier
                    .width(if (split.gap > 0.dp) split.gap else 1.dp)
                    .fillMaxHeight()
                    .background(if (split.gap > 0.dp) colors.bg else colors.hairline),
            )
            val detailWidth = total - split.start - split.gap.coerceAtLeast(1.dp)
            Box(Modifier.weight(1f).fillMaxHeight()) {
                PaneScope(detailWidth) {
                    // One screen per page: its scroll and fields start fresh when another row is chosen.
                    androidx.compose.runtime.key(page) {
                        SettingsPageHost(
                            page = page,
                            onBack = {},
                            onOpenTextSize = { textSize() },
                            onOpenDownloads = { downloads() },
                            onOpenNotes = { notes() },
                            onOpenFeatures = { page = SettingsPageId.Features },
                            onOpenPrivacy = { privacy() },
                            onOpenSources = { sources() },
                        )
                    }
                }
            }
        }
    }
}
