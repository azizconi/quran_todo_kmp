package tj.app.quran_todo.ui.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.expandHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.KoinExperimentalAPI
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.ui.components.QhCard
import tj.app.quran_todo.ui.components.QhIconButton
import tj.app.quran_todo.ui.components.QhLargeTopBar
import tj.app.quran_todo.ui.components.QhNavRow
import tj.app.quran_todo.ui.components.QhRowDivider
import tj.app.quran_todo.ui.components.QhSectionHeader
import tj.app.quran_todo.ui.components.QhSegmentedControl
import tj.app.quran_todo.ui.components.QhSwitchRow
import tj.app.quran_todo.ui.components.rememberQhTopBarState
import tj.app.quran_todo.ui.i18n.rememberSettingsCopy
import tj.app.quran_todo.ui.i18n.rememberTabsCopy
import tj.app.quran_todo.ui.i18n.rememberTodayCopy
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * "My goals and screen" (Settings, first row; `Dest.MyGoals`): a switch and a stepper per goal (Memorize shows "Lesson ≈ N min" and
 * "Change plan" -> [TodayActions.openPlan]), then "Tabs" (show Today, the first tab, a mini preview of the bar) and "Memorize"
 * ([TodayActions.openMemorize]).
 */
@OptIn(KoinExperimentalAPI::class)
@Composable
fun MyGoalsScreen(
    actions: TodayActions,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TodayViewModel = koinViewModel(),
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val copy = rememberTodayCopy()
    val tabsCopy = rememberTabsCopy()
    val language = LocalAppLanguage.current
    val back = rememberSettingsCopy(language).native.back
    val colors = QhTheme.colors
    val density = LocalDensity.current

    val scrollState = rememberScrollState()
    val topBarState = rememberQhTopBarState(scrollState)
    val statusBarTop = WindowInsets.statusBars.getTop(density)
    val estimatedBarPx = statusBarTop + with(density) { (56.dp + QhTheme.type.display.lineHeight.toDp() + QhSpacing.x2).roundToPx() }
    var expandedBarPx by remember { mutableIntStateOf(estimatedBarPx) }

    Box(modifier.fillMaxSize().background(colors.bg)) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(
                    start = QhSpacing.screen,
                    end = QhSpacing.screen,
                    top = with(density) { expandedBarPx.toDp() } + QhSpacing.x2,
                    bottom = QhSpacing.x8,
                ),
            verticalArrangement = Arrangement.spacedBy(QhSpacing.x3),
        ) {
            GoalsForm(ui = ui, copy = copy, viewModel = viewModel, onChangePlan = actions.openPlan)

            Spacer(Modifier.height(QhSpacing.x2))
            QhSectionHeader(title = copy.tabsSection)
            QhCard(contentPadding = PaddingValues(0.dp)) {
                QhSwitchRow(
                    title = copy.showTabToggle,
                    checked = ui.tabs.todayVisible,
                    onCheckedChange = { visible ->
                        viewModel.setTodayTabVisible(visible)
                        actions.todayTabVisibleChanged(visible)
                    },
                )
                // Only meaningful while Today is a tab; with it hidden the first tab is the Quran, so there is nothing to choose.
                AnimatedVisibility(visible = ui.tabs.todayVisible) {
                    Column {
                        QhRowDivider(startIndent = QhSpacing.x4)
                        Column(Modifier.padding(horizontal = QhSpacing.x4, vertical = QhSpacing.x3)) {
                            Text(copy.firstTab, style = QhTheme.type.title2, color = colors.ink)
                            Spacer(Modifier.height(QhSpacing.x2))
                            QhSegmentedControl(
                                options = listOf(tabsCopy.tabToday, tabsCopy.tabQuran),
                                selectedIndex = if (ui.tabs.todayFirst) 0 else 1,
                                onSelect = { index -> viewModel.setTodayTabFirst(index == 0) },
                            )
                        }
                    }
                }
                QhRowDivider(startIndent = QhSpacing.x4)
                TabBarPreview(ui.tabs, tabsCopy.tabToday, tabsCopy.tabQuran, tabsCopy.tabSettings, tabsCopy.barDescription)
                Text(
                    text = copy.tabsPreviewCaption,
                    style = QhTheme.type.callout,
                    color = colors.inkSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(start = QhSpacing.x4, end = QhSpacing.x4, bottom = QhSpacing.x3),
                )
            }
            Text(
                text = copy.tabsHint,
                style = QhTheme.type.callout,
                color = colors.inkSecondary,
                modifier = Modifier.padding(horizontal = QhSpacing.x2),
            )

            QhCard(contentPadding = PaddingValues(0.dp)) {
                QhNavRow(title = copy.memorizeTitle, onClick = actions.openMemorize)
            }
        }

        QhLargeTopBar(
            title = copy.myGoalsScreenTitle,
            state = topBarState,
            modifier = Modifier.onSizeChanged { size -> if (scrollState.value == 0) expandedBarPx = size.height },
            navigation = {
                QhIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = back,
                    onClick = onBack,
                    filled = false,
                )
            },
        )
    }
}

/** A small picture of the tab bar in its current order; a tab that is switched off shrinks away (motion 9). */
@Composable
private fun TabBarPreview(
    tabs: TabConfig,
    today: String,
    quran: String,
    settings: String,
    description: String,
) {
    val colors = QhTheme.colors
    val order = tabs.order()
    Row(
        Modifier
            .fillMaxWidth()
            .padding(QhSpacing.x4)
            .clip(QhTheme.shapes.md)
            .background(colors.surfaceMuted)
            .heightIn(min = QhSpacing.minTouch)
            .padding(horizontal = QhSpacing.x2)
            .clearAndSetSemantics {
                contentDescription = description + ": " + order.joinToString(", ") {
                    when (it) {
                        TabId.TODAY -> today
                        TabId.QURAN -> quran
                        TabId.SETTINGS -> settings
                    }
                }
            },
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Every tab stays in the tree: a hidden one animates out instead of jumping.
        val all = listOf(TabId.TODAY, TabId.QURAN, TabId.SETTINGS)
        val shown = all.filter { it in order }.sortedBy { order.indexOf(it) }
        (shown + all.filter { it !in order }).forEach { id ->
            val icon: ImageVector = when (id) {
                TabId.TODAY -> Icons.Rounded.Today
                TabId.QURAN -> Icons.AutoMirrored.Rounded.MenuBook
                TabId.SETTINGS -> Icons.Rounded.Settings
            }
            val label = when (id) {
                TabId.TODAY -> today
                TabId.QURAN -> quran
                TabId.SETTINGS -> settings
            }
            AnimatedVisibility(
                visible = id in order,
                enter = expandHorizontally(QhMotion.snappy()) + fadeIn(),
                exit = shrinkHorizontally(QhMotion.snappy()) + fadeOut(),
            ) {
                Column(
                    Modifier.padding(horizontal = QhSpacing.x4, vertical = QhSpacing.x2),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(icon, contentDescription = null, tint = colors.primary)
                    Text(label, style = QhTheme.type.overline, color = colors.inkSecondary, textAlign = TextAlign.Center, maxLines = 1)
                }
            }
        }
    }
}
