package tj.app.quran_todo.ui.memorize

import tj.app.quran_todo.ui.components.readableSidePadding
import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.KoinExperimentalAPI
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.ui.states.StateKind
import tj.app.quran_todo.ui.states.StateScreen
import tj.app.quran_todo.ui.states.StateView
import tj.app.quran_todo.ui.components.QhCard
import tj.app.quran_todo.ui.components.QhIconButton
import tj.app.quran_todo.ui.components.QhLargeTopBar
import tj.app.quran_todo.ui.components.QhSectionHeader
import tj.app.quran_todo.ui.components.rememberQhTopBarState
import tj.app.quran_todo.ui.i18n.TodayCopy
import tj.app.quran_todo.ui.i18n.rememberSettingsCopy
import tj.app.quran_todo.ui.i18n.rememberTodayCopy
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme
import tj.app.quran_todo.ui.today.MySurahRow
import tj.app.quran_todo.ui.today.MySurahsViewModel

/**
 * "My surahs" (phase 4, decision 13): the surahs being learned and the learned ones, each a row "12 of 40 ayahs"; a tap opens the
 * reader at the surah. Read only: nothing is written here.
 */
@OptIn(KoinExperimentalAPI::class)
@Composable
fun MySurahsScreen(
    onBack: () -> Unit,
    onOpenSurah: (surah: Int) -> Unit,
    /** The action of the empty state: opens the plan, where the surahs to learn are chosen. */
    onOpenPlan: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: MySurahsViewModel = koinViewModel(),
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val copy = rememberTodayCopy()
    val language = LocalAppLanguage.current
    LaunchedEffect(language) { viewModel.setLanguage(language) }
    val back = rememberSettingsCopy(language).native.back
    val colors = QhTheme.colors
    val density = LocalDensity.current

    val listState = rememberLazyListState()
    val topBarState = rememberQhTopBarState(listState)
    val statusBarTop = WindowInsets.statusBars.getTop(density)
    val estimatedBarPx = statusBarTop + with(density) { (56.dp + QhTheme.type.display.lineHeight.toDp() + QhSpacing.x2).roundToPx() }
    var expandedBarPx by remember { mutableIntStateOf(estimatedBarPx) }

    Box(modifier.fillMaxSize().background(colors.bg)) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = readableSidePadding(),
                end = readableSidePadding(),
                top = with(density) { expandedBarPx.toDp() } + QhSpacing.x2,
                bottom = QhSpacing.x8,
            ),
            verticalArrangement = Arrangement.spacedBy(QhSpacing.x2),
        ) {
            if (ui.isEmpty) {
                item(key = "empty") {
                    // No button "Start a lesson" exists on this screen: it opens the plan, where the surahs to learn are chosen.
                    StateView(StateScreen.MY_SURAHS, StateKind.EMPTY) { onOpenPlan() }
                }
            }
            surahSection(key = "learning", title = copy.mySurahsLearning, rows = ui.learning, copy = copy, onOpenSurah = onOpenSurah)
            surahSection(key = "learned", title = copy.mySurahsLearned, rows = ui.learned, copy = copy, onOpenSurah = onOpenSurah)
        }

        QhLargeTopBar(
            title = copy.mySurahsTitle,
            state = topBarState,
            modifier = Modifier.onSizeChanged { size ->
                if (listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0) expandedBarPx = size.height
            },
            navigation = {
                QhIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = back,
                    onClick = tracked("my_surahs_screen_back", onBack),
                    filled = false,
                )
            },
        )
    }
}

private fun LazyListScope.surahSection(
    key: String,
    title: String,
    rows: List<MySurahRow>,
    copy: TodayCopy,
    onOpenSurah: (Int) -> Unit,
) {
    if (rows.isEmpty()) return
    item(key = "$key-header") { QhSectionHeader(title = title, modifier = Modifier.padding(top = QhSpacing.x2)) }
    items(rows, key = { "$key-${it.surah}" }) { row ->
        val colors = QhTheme.colors
        QhCard(contentPadding = PaddingValues(0.dp)) {
            ListItem(
                headlineContent = { Text("${row.surah}. ${row.name}", style = QhTheme.type.title2) },
                supportingContent = { Text(copy.mySurahRow(row.covered, row.total), style = QhTheme.type.callout) },
                trailingContent = {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.inkTertiary)
                },
                colors = ListItemDefaults.colors(
                    containerColor = Color.Transparent,
                    headlineColor = colors.ink,
                    supportingColor = colors.inkSecondary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .pressable(onClick = tracked("surah_section_open_surah") { onOpenSurah(row.surah) }, role = Role.Button),
            )
        }
    }
}
