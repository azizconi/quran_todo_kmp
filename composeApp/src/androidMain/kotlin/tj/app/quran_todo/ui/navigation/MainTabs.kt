package tj.app.quran_todo.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.widthIn
import tj.app.quran_todo.ui.adaptive.AdaptiveWidths
import tj.app.quran_todo.ui.adaptive.LocalSearchRequests
import tj.app.quran_todo.ui.adaptive.LocalWindowLayout
import tj.app.quran_todo.ui.adaptive.ShellKeys
import tj.app.quran_todo.ui.adaptive.shellKeyboard
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.KoinExperimentalAPI
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.ui.player.PlayerViewModel
import tj.app.quran_todo.ui.home.QuranPanes
import tj.app.quran_todo.ui.home.QuranTab
import tj.app.quran_todo.ui.home.components.MiniPlayerHost
import tj.app.quran_todo.ui.home.components.listBottomPadding
import tj.app.quran_todo.ui.i18n.homeCopy
import tj.app.quran_todo.ui.i18n.tabsCopy
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.today.TabConfig
import tj.app.quran_todo.ui.today.TabId
import tj.app.quran_todo.ui.today.TodayActions
import tj.app.quran_todo.ui.today.TodayScreen
import androidx.compose.foundation.layout.PaddingValues
import tj.app.quran_todo.ui.navigation.SettingsPageId
import tj.app.quran_todo.ui.settings.SettingsPanes
import tj.app.quran_todo.ui.settings.SettingsScreen
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * How much of the bottom of the screen the tab bar takes (the bar with the navigation-bar inset), 0 when it is not on screen. The
 * scaffold writes it; things that float over the bottom of every screen (the update banner) stand above it.
 */
@Stable
class BottomChrome {
    var height: Dp by mutableStateOf(0.dp)
        internal set
}

val LocalBottomChrome = compositionLocalOf { BottomChrome() }

/** Everything the three tabs can ask the app to open. */
class MainTabActions(
    val openReader: (Dest.Reader) -> Unit,
    val openPrivacy: () -> Unit,
    val openSources: () -> Unit,
    val openDownloads: () -> Unit,
    val openNotes: () -> Unit,
    /** UX26-E: «Text and font», pushed from the Settings tab. */
    val openTextSize: () -> Unit = {},
    val openLesson: () -> Unit,
    /** Phase 2: the pushed «Заучивание» (`Dest.Memorize`); the done lesson strip of the Quran tab opens it. */
    val openMemorize: () -> Unit = {},
    /** Phase 2: «Мои цели и экран» (`Dest.MyGoals`), the first row of the Settings. */
    val openMyGoals: () -> Unit = {},
    /** The pages one tap under the root of the Settings tab (`Dest.SettingsPage`). */
    val openSettingsPage: (SettingsPageId) -> Unit = {},
    /** Phase 2: everything the Today tab asks the shell to do. */
    val today: TodayActions = TodayActions.None,
    val openPlan: () -> Unit,
    val openQuiz: () -> Unit,
    /** UX26: opens «Смыслы» on a place, or with the picker first (`Dest.Feed.pick`). */
    val openFeed: (Dest.Feed) -> Unit,
    /** Stage 3: «Коран → ⋯ → Закладки» (`Dest.Bookmarks`). */
    val openBookmarks: () -> Unit = {},
    val openKhatm: () -> Unit,
    val openKhatmPicker: () -> Unit,
    val openRamadan: () -> Unit,
    val openNights: () -> Unit,
    val openMushaf: (page: Int) -> Unit,
    val openDrill: () -> Unit,
    /** UX26-H: «Итоги Рамадана» row of the Progress tab (after Ramadan). */
    val openRamadanSummary: () -> Unit = {},
    /** Non-null in debug builds only. */
    val openCatalog: (() -> Unit)?,
)

/**
 * The body of [Dest.Home] (UX task U14, phase 2): the tabs of [config] (Today, Quran, Settings) and their bar. The chosen tab lives
 * above, in the app navigation ([selected], [onSelect]), so a deep entry can change it and a rotation or a process death keeps it. Only
 * the chosen tab is composed; the others keep their scroll position and their fields through a
 * [androidx.compose.runtime.saveable.SaveableStateHolder].
 *
 * The bar is hidden while the keyboard is up. System back on a tab other than the launch tab goes to it; on the launch tab it is not
 * taken here, so the app is left. The floating mini player sits above the bar on all tabs.
 */
@Composable
fun MainTabs(
    selected: TabId,
    config: TabConfig,
    onSelect: (TabId) -> Unit,
    actions: MainTabActions,
) {
    // Keyboard (tablet, fold, Chromebook): Ctrl+F asks the tab for its search, Esc and Ctrl+[ go back.
    val keys = remember { ShellKeys() }
    CompositionLocalProvider(LocalSearchRequests provides keys.searchRequests) {
        Box(Modifier.fillMaxSize().shellKeyboard(keys)) {
            MainTabsBody(selected, config, onSelect, actions)
        }
    }
}

@OptIn(KoinExperimentalAPI::class)
@Composable
private fun MainTabsBody(
    selected: TabId,
    config: TabConfig,
    onSelect: (TabId) -> Unit,
    actions: MainTabActions,
) {
    // Declared before the tabs, so a back handler inside a tab (the search of the Quran tab) is asked first.
    val backTarget = config.backTarget(selected)
    BackHandler(enabled = backTarget != null) { backTarget?.let(onSelect) }

    val language = LocalAppLanguage.current
    val copy = remember(language) { tabsCopy(language) }
    val homeCopy = remember(language) { homeCopy(language) }
    val colors = QhTheme.colors
    val density = LocalDensity.current
    val reduced = LocalReducedMotion.current
    val holder = rememberSaveableStateHolder()

    val viewModel = koinViewModel<PlayerViewModel>()
    val player by viewModel.mini.collectAsStateWithLifecycle()
    val playbackProgress = viewModel.progress.collectAsState()

    val barVisible = WindowInsets.ime.getBottom(density) == 0
    val chrome = LocalBottomChrome.current
    DisposableEffect(chrome) { onDispose { chrome.height = 0.dp } }
    LaunchedEffect(barVisible) { if (!barVisible) chrome.height = 0.dp }

    val wide = LocalWindowLayout.current.wide
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    if (wide) {
        // Wide windows: the tabs are a rail on the start side, the bottom chrome stays 0.
        Row(
            Modifier
                .fillMaxSize()
                .background(colors.bg),
        ) {
            MainTabRail(selected = selected, config = config, onSelect = onSelect, copy = copy)
            Box(Modifier.weight(1f)) {
                holder.SaveableStateProvider(selected.key) {
                    when (selected) {
                        TabId.TODAY -> TodayScreen(
                            actions = actions.today,
                            contentPadding = PaddingValues(
                                bottom = listBottomPadding(navBottom, playerVisible = player != null, fontScale = density.fontScale),
                            ),
                        )

                        // Wide windows: the list of surahs and the opened surah side by side (or the list sliding in over it).
                        TabId.QURAN -> QuranPanes(
                            onOpenFeed = actions.openFeed,
                            onOpenCatalog = actions.openCatalog,
                            onOpenLesson = actions.openLesson,
                            onOpenMemorize = actions.openMemorize,
                            onOpenBookmarks = actions.openBookmarks,
                            onOpenNotes = actions.openNotes,
                            onOpenDownloads = actions.openDownloads,
                            onOpenTextSize = actions.openTextSize,
                        )

                        TabId.SETTINGS -> SettingsPanes(
                            onOpenMyGoals = actions.openMyGoals,
                            onOpenPage = actions.openSettingsPage,
                            onOpenTextSize = actions.openTextSize,
                            onOpenDownloads = actions.openDownloads,
                            onOpenNotes = actions.openNotes,
                            onOpenPrivacy = actions.openPrivacy,
                            onOpenSources = actions.openSources,
                            tabBottomSpace = listBottomPadding(navBottom, playerVisible = player != null, fontScale = density.fontScale),
                        )
                    }
                }

                MiniPlayerHost(
                    player = player,
                    progress = playbackProgress,
                    copy = homeCopy,
                    onOpen = { current ->
                        actions.openReader(Dest.Reader(surah = current.surah, ayah = current.ayah, origin = Origin.PLAYER))
                    },
                    onToggle = viewModel::toggle,
                    onStop = viewModel::stop,
                    // No bar below on wide windows (the rail is at the side): the player owns the navigation-bar inset.
                    bottomInset = navBottom,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .widthIn(max = AdaptiveWidths.sheet)
                        .imePadding(),
                )
            }

        }
        return
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(colors.bg),
    ) {
        Box(Modifier.weight(1f)) {
            holder.SaveableStateProvider(selected.key) {
                when (selected) {
                    TabId.TODAY -> TodayScreen(
                        actions = actions.today,
                        contentPadding = PaddingValues(
                            bottom = listBottomPadding(0.dp, playerVisible = player != null, fontScale = density.fontScale),
                        ),
                    )

                    TabId.QURAN -> QuranTab(
                        onOpenReader = actions.openReader,
                        onOpenFeed = actions.openFeed,
                        onOpenCatalog = actions.openCatalog,
                        onOpenLesson = actions.openLesson,
                        onOpenMemorize = actions.openMemorize,
                        onOpenBookmarks = actions.openBookmarks,
                        onOpenNotes = actions.openNotes,
                        onOpenDownloads = actions.openDownloads,
                    )

                    TabId.SETTINGS -> SettingsScreen(
                        onOpenMyGoals = actions.openMyGoals,
                        onOpenPage = actions.openSettingsPage,
                        tabBottomSpace = listBottomPadding(0.dp, playerVisible = player != null, fontScale = density.fontScale),
                    )
                }
            }

            MiniPlayerHost(
                player = player,
                progress = playbackProgress,
                copy = homeCopy,
                onOpen = { current ->
                    actions.openReader(Dest.Reader(surah = current.surah, ayah = current.ayah, origin = Origin.PLAYER))
                },
                onToggle = viewModel::toggle,
                onStop = viewModel::stop,
                // The bar below owns the navigation-bar inset; with the keyboard up the player rides above it.
                bottomInset = 0.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .imePadding(),
            )
        }

        AnimatedVisibility(
            visible = barVisible,
            enter = if (reduced) EnterTransition.None else expandVertically(QhMotion.snappy()) + fadeIn(QhMotion.snappy()),
            exit = if (reduced) ExitTransition.None else shrinkVertically(QhMotion.snappy()) + fadeOut(QhMotion.snappy()),
        ) {
            MainTabBar(
                selected = selected,
                config = config,
                onSelect = onSelect,
                copy = copy,
                modifier = Modifier.onSizeChanged { size -> chrome.height = with(density) { size.height.toDp() } },
            )
        }
    }
}
