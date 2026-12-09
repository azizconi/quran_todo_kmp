package tj.app.quran_todo.ui.home

import tj.app.quran_todo.common.analytics.tracked
import tj.app.quran_todo.common.analytics.trackedLongPress
import tj.app.quran_todo.ui.player.PlayerViewModel
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.produceState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.KoinExperimentalAPI
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.common.utils.getQuranFontFamily
import tj.app.quran_todo.hifz.model.SurahCoverage
import tj.app.quran_todo.ui.components.LoadingGateBox
import tj.app.quran_todo.ui.states.StateKind
import tj.app.quran_todo.ui.states.StateScreen
import tj.app.quran_todo.ui.states.StateView
import tj.app.quran_todo.ui.home.components.HomeSkeleton
import tj.app.quran_todo.ui.home.components.JuzSheet
import tj.app.quran_todo.ui.components.LocalToaster
import tj.app.quran_todo.ui.components.QhLargeTopBar
import tj.app.quran_todo.ui.components.QhSegmentedControl
import tj.app.quran_todo.ui.components.ToastKind
import tj.app.quran_todo.ui.components.rememberQhTopBarState
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.haptics.LocalHaptics
import tj.app.quran_todo.ui.feed.ScrollEntryButtons
import tj.app.quran_todo.ui.home.components.QuranMoreLabels
import tj.app.quran_todo.ui.home.components.QuranMoreMenu
import tj.app.quran_todo.ui.i18n.analyticsCopy
import tj.app.quran_todo.ui.i18n.downloadsCopy
import tj.app.quran_todo.ui.i18n.rememberA11yCopy
import tj.app.quran_todo.ui.i18n.rememberReadingCopy
import org.koin.compose.koinInject
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.home.components.HomeSkeletonRow
import tj.app.quran_todo.ui.home.components.HomeSkeletonTop
import tj.app.quran_todo.ui.home.components.JuzListRow
import tj.app.quran_todo.ui.home.components.LessonStripCard
import tj.app.quran_todo.ui.home.components.ListEmptyState
import tj.app.quran_todo.ui.home.components.RowTexts
import tj.app.quran_todo.ui.home.components.SearchHeader
import tj.app.quran_todo.ui.home.components.SmartResultCard
import tj.app.quran_todo.ui.home.components.SurahListRow
import tj.app.quran_todo.ui.motion.sharedBoundsKey
import tj.app.quran_todo.ui.motion.SharedResize
import tj.app.quran_todo.ui.motion.SharedKeys
import tj.app.quran_todo.ui.home.components.SurahQuickActions
import tj.app.quran_todo.hifz.model.SurahHifzStatus
import tj.app.quran_todo.data.database.entity.todo.SurahTodoStatus
import tj.app.quran_todo.ui.home.components.SurahSheet
import tj.app.quran_todo.ui.home.components.listBottomPadding
import tj.app.quran_todo.ui.i18n.HomeCopy
import tj.app.quran_todo.ui.i18n.downloadsCopy
import tj.app.quran_todo.ui.i18n.homeCopy
import tj.app.quran_todo.ui.i18n.pauseCopy
import tj.app.quran_todo.ui.i18n.mushafCopy
import tj.app.quran_todo.ui.i18n.translationCopy
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.orSnap
import tj.app.quran_todo.ui.motion.rememberStaggerState
import tj.app.quran_todo.ui.motion.staggeredEnter
import tj.app.quran_todo.ui.navigation.Dest
import tj.app.quran_todo.ui.navigation.Origin
import tj.app.quran_todo.ui.today.QuranStrip
import tj.app.quran_todo.ui.today.QuranStripRow
import tj.app.quran_todo.ui.today.TodayViewModel
import tj.app.quran_todo.ui.i18n.rememberTodayCopy
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.translation.TranslationSearchUi
import tj.app.quran_todo.ui.translation.TranslationSearchViewModel
import tj.app.quran_todo.ui.translation.translationSearchItems
import tj.app.quran_todo.ui.theme.QhTheme
import kotlin.math.abs
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow

/**
 * The "Quran" tab (UX task U14; docs/redesign/ANDROID_REDESIGN.md, 6.3): a large "Quran" title (no gear: Settings is a tab), the "Continue"
 * row naming the place, "You read", a sticky search field with the status segments, the 114 surahs (or the 30 juz). The lesson of the day lives on the
 * "Lesson" tab ([LessonTab]) and shows here as a compact card on top; the floating mini player is hosted by the tab scaffold.
 *
 * [onOpenCatalog] is non-null in debug builds only: a long press on the title area opens the
 * component catalog.
 */
@OptIn(KoinExperimentalAPI::class)
@Composable
fun QuranTab(
    onOpenReader: (Dest.Reader) -> Unit,
    onOpenFeed: (Dest.Feed) -> Unit = {},
    onOpenCatalog: (() -> Unit)? = null,
    onOpenLesson: () -> Unit = {},
    onOpenMemorize: () -> Unit = {},
    onOpenBookmarks: () -> Unit = {},
    onOpenNotes: () -> Unit = {},
    onOpenDownloads: () -> Unit = {},
) {
    val viewModel = koinViewModel<HomeUiViewModel>()
    val language = LocalAppLanguage.current
    val copy = remember(language) { homeCopy(language) }
    val toaster = LocalToaster.current

    LaunchedEffect(language) { viewModel.setLanguage(language) }
    // The search "In translation" (task F4a) has a view model of its own: the text of the edition is read only while it is on screen.
    val translationViewModel = koinViewModel<TranslationSearchViewModel>()
    LaunchedEffect(language) { translationViewModel.setLanguage(language) }
    val translationUi by translationViewModel.ui.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }
    LaunchedEffect(viewModel, copy) {
        viewModel.events.collect { event ->
            when (event) {
                HomeEvent.StatusUpdateFailed -> toaster.show(copy.statusUpdateFailed, ToastKind.Error)
                HomeEvent.ResumeFailed -> toaster.show(pauseCopy(copy.language).failed, ToastKind.Error)
            }
        }
    }

    // Frozen while another screen is on top or a transition is running, so the cards do not reorder
    // under the shared element animation; fresh as soon as the screen is resumed again.
    val ui by viewModel.ui.collectAsStateWithLifecycle(minActiveState = Lifecycle.State.RESUMED)
    val player by koinViewModel<PlayerViewModel>().mini.collectAsStateWithLifecycle()

    val actions = remember(viewModel, translationViewModel, onOpenReader) {
        HomeActions(
            openReader = onOpenReader,
            setQuery = viewModel::setQuery,
            setFilter = viewModel::setFilter,
            retry = viewModel::retry,
            applyStatus = viewModel::applyStatus,
            coverage = viewModel::coverage,
            togglePin = viewModel::togglePin,
            listen = viewModel::listen,
            setTranslationQuery = translationViewModel::setQuery,
            setTranslationActive = translationViewModel::setActive,
            downloadTranslation = translationViewModel::download,
            retryTranslation = translationViewModel::retry,
        )
    }
    // Phase 2: the strip over the list shows only while the Today tab is hidden (Today shows the same rows itself).
    val todayViewModel = koinViewModel<TodayViewModel>()
    val todayUi by todayViewModel.ui.collectAsStateWithLifecycle()
    val stripRows = remember(ui.continueItem, ui.lesson, todayUi.goals, todayUi.tabs) {
        QuranStrip.of(ui.continueItem, ui.lesson, todayUi.goals.enabled, todayUi.tabs.todayVisible)
    }
    HomeContent(
        ui = ui,
        stripRows = stripRows,
        translation = translationUi,
        player = player,
        copy = copy,
        actions = actions,
        onOpenCatalog = onOpenCatalog,
        onOpenFeed = onOpenFeed,
        onOpenLesson = onOpenLesson,
        onOpenMemorize = onOpenMemorize,
        onOpenBookmarks = onOpenBookmarks,
        onOpenNotes = onOpenNotes,
        onOpenDownloads = onOpenDownloads,
    )
}

/** Everything the screen can ask for, in one stable object so the list items do not rebuild lambdas. */
@Immutable
internal class HomeActions(
    val openReader: (Dest.Reader) -> Unit,
    val setQuery: (String) -> Unit,
    val setFilter: (SurahFilter) -> Unit,
    val retry: () -> Unit,
    val applyStatus: (surah: Int, target: SurahTarget) -> Unit,
    val coverage: (surah: Int) -> Flow<SurahCoverage>,
    val togglePin: (surah: Int) -> Unit,
    val listen: (surah: Int, readAyah: Int) -> Unit,
    val setTranslationQuery: (String) -> Unit,
    val setTranslationActive: (Boolean) -> Unit,
    val downloadTranslation: () -> Unit,
    val retryTranslation: () -> Unit,
)

/** Which row just became memorized; [token] changes every time so the burst fires again. */
private data class Celebration(val surah: Int = 0, val token: Int = 0)

@OptIn(ExperimentalFoundationApi::class, androidx.compose.animation.ExperimentalSharedTransitionApi::class)
@Composable
private fun HomeContent(
    ui: HomeUi,
    stripRows: List<QuranStripRow>,
    translation: TranslationSearchUi,
    player: MiniPlayerUi?,
    copy: HomeCopy,
    actions: HomeActions,
    onOpenCatalog: (() -> Unit)?,
    onOpenFeed: (Dest.Feed) -> Unit,
    onOpenLesson: () -> Unit,
    onOpenMemorize: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenDownloads: () -> Unit,
) {
    val colors = QhTheme.colors
    val type = QhTheme.type
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val haptics = LocalHaptics.current
    val toaster = LocalToaster.current

    // -- Screen state -----------------------------------------------------------------------------
    var query by rememberSaveable { mutableStateOf("") }
    // "Surahs" / "Juz": kept for as long as the screen lives (a rotation, coming back from the reader).
    var tabOrdinal by rememberSaveable { mutableStateOf(0) }
    var sheetSurah by rememberSaveable { mutableStateOf<Int?>(null) }
    var sheetJuz by rememberSaveable { mutableStateOf<Int?>(null) }
    var searchFocused by remember { mutableStateOf(false) }
    var celebration by remember { mutableStateOf(Celebration()) }
    // A status from a swipe or the quick menu: the same path as the sheet; the sheet itself asks when ayahs would be lost.
    val requestStatus: (SurahRowUi, SurahTarget) -> Unit = { row, target ->
        val current = when (row.status) {
            null -> null
            SurahTodoStatus.LEARNING -> SurahHifzStatus.LEARNING
            SurahTodoStatus.LEARNED -> SurahHifzStatus.LEARNED
        }
        val covered = Math.round(row.learnedFraction * row.ayahCount)
        if (SurahStatusChange.lostAyahs(current, covered, target) > 0) {
            sheetSurah = row.number
        } else {
            when (target) {
                SurahTarget.Known -> {
                    haptics.perform(HapticKind.Success)
                    toaster.show(copy.learnedToast(row.name), ToastKind.Success)
                }
                SurahTarget.Learning -> toaster.show(copy.learningToast(row.name), ToastKind.Info)
                SurahTarget.NotStarted -> Unit
            }
            actions.applyStatus(row.number, target)
            if (target == SurahTarget.Known) celebration = Celebration(row.number, celebration.token + 1)
        }
    }
    val tab = HomeTab.entries.getOrElse(tabOrdinal) { HomeTab.Surahs }
    val mushaf = remember(copy.language) { mushafCopy(copy.language) }
    val translationText = remember(copy.language) { translationCopy(copy.language) }
    val tabLabels = remember(mushaf) { listOf(mushaf.tabSurahs, mushaf.tabJuz) }
    // While the person searches the switch has a third segment: the search in the text of the translation (task F4a).
    val searchTabLabels = remember(mushaf, translationText) { tabLabels + translationText.searchTab }
    // The search text lives here (an immediate echo for the field); the ViewModel filters off the UI thread.
    LaunchedEffect(Unit) {
        actions.setQuery(query)
        actions.setTranslationQuery(query)
        // The status filters are gone from the tab: the list always shows every surah.
        actions.setFilter(SurahFilter.All)
    }
    // While the person searches, the hero / today / recent fold away and the field rises to the top.
    val searchMode = searchFocused || query.isNotBlank()
    // "In translation" only makes sense while searching: with the field closed the list is the surahs again.
    val shownTab = if (tab == HomeTab.Translation && !searchMode) HomeTab.Surahs else tab
    // The text of the translation is kept in memory only while that tab is on screen.
    LaunchedEffect(shownTab) { actions.setTranslationActive(shownTab == HomeTab.Translation) }

    val listState = rememberLazyListState()
    val stagger = rememberStaggerState(ready = ui.phase == HomePhase.Content)
    val focusRequester = remember { FocusRequester() }

    // The font loads asynchronously, so the family must be re-read on every composition (it is the
    // same instance once loaded, which keeps these styles equal and the rows skippable).
    val quranFont = getQuranFontFamily()
    val rowArabicStyle = type.quranInline(quranFont)
    val rowTexts = remember(copy) { RowTexts.of(copy) }

    // -- Geometry of the top bar ------------------------------------------------------------------
    // The bar overlays the list. The list starts under the collapsed bar (status bar + 56dp), so the
    // sticky search header pins right below it; the first list item reserves the room of the big
    // title, which the bar collapses over the first scroll distance.
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val collapsedBar = statusTop + TopBarRowHeight
    val estimatedTitleBlock = with(density) { type.display.lineHeight.toDp() } + QhSpacing.x2
    var expandedBarPx by remember { mutableIntStateOf(0) }
    val measuredTitleBlock = with(density) { expandedBarPx.toDp() } - collapsedBar
    val titleBlock = maxOf(estimatedTitleBlock, measuredTitleBlock)
    val topBarState = rememberQhTopBarState(listState, collapseDistance = titleBlock)

    // -- Bottom: the tab bar (which owns the navigation-bar inset) and the floating mini player of the scaffold ----------
    val imeInsets = WindowInsets.ime
    val bottomPadding by animateDpAsState(
        // With the side rail (wide windows) there is no bar below that owns the navigation inset.
        targetValue = listBottomPadding(
            if (tj.app.quran_todo.ui.adaptive.LocalWindowLayout.current.wide) WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() else 0.dp,
            playerVisible = player != null, fontScale = density.fontScale,
        ),
        animationSpec = QhMotion.gentle<Dp>().orSnap(),
        label = "list-bottom-padding",
    )

    // Scrolling the list puts the keyboard away (the search text and the results stay).
    val dismissKeyboardOnScroll = remember(keyboard) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && abs(available.y) > 0f) keyboard?.hide()
                return Offset.Zero
            }
        }
    }

    fun open(dest: Dest.Reader) {
        focusManager.clearFocus()
        actions.openReader(dest)
    }

    // Stage 3: one reading place for the text, the pages and «Листать»; the two big buttons start from it.
    val place by koinInject<UiPrefs>().readingPlace.collectAsStateWithLifecycle()
    val placeName = place?.let { p -> ui.rows.firstOrNull { it.number == p.surah }?.name }
    val readingCopy = rememberReadingCopy()
    val moreLabels = QuranMoreLabels(
        more = rememberA11yCopy().wheelMore,
        bookmarks = readingCopy.bookmarksTitle,
        notes = analyticsCopy(copy.language).notesTitle,
        downloads = downloadsCopy(copy.language).title,
    )
    // Index of the sticky header: the title space and whatever sections exist above it, then the tabs.
    val todayCopy = rememberTodayCopy()
    // The search field stands right under the title: item 0 is the room of the big title, item 1 the sticky field.
    val searchHeaderIndex = 1
    val searchStuck = remember(listState, searchHeaderIndex) { { listState.firstVisibleItemIndex >= searchHeaderIndex } }

    // Focusing the field lifts it under the top bar. Only when the sections above it are still on
    // screen: from the middle of the list the field is already pinned and the list must not jump.
    LaunchedEffect(searchFocused) {
        if (searchFocused && listState.firstVisibleItemIndex < searchHeaderIndex) {
            listState.animateScrollToItem(searchHeaderIndex)
        }
    }
    // Once the keyboard is gone the field is not "in use" any more: let go of its focus, so the hero,
    // Today and the status segments come back when the field is empty.
    LaunchedEffect(imeInsets, density) {
        var wasVisible = false
        snapshotFlow { imeInsets.getBottom(density) > 0 }.collect { visible ->
            if (wasVisible && !visible) focusManager.clearFocus()
            wasVisible = visible
        }
    }
    // Ctrl+F (keyboard of the shell): the field takes the focus.
    val searchRequests = tj.app.quran_todo.ui.adaptive.LocalSearchRequests.current
    LaunchedEffect(searchRequests) {
        searchRequests?.collect {
            if (ui.phase == HomePhase.Content) {
                listState.animateScrollToItem(searchHeaderIndex)
                runCatching { focusRequester.requestFocus() }
            }
        }
    }
    val clearSearch: () -> Unit = {
        query = ""
        actions.setQuery("")
        actions.setTranslationQuery("")
    }
    // Back leaves search mode first (clears the field and the focus); only then does it leave the app.
    BackHandler(enabled = searchMode) {
        query = ""
        actions.setQuery("")
        actions.setTranslationQuery("")
        keyboard?.hide()
        focusManager.clearFocus()
    }
    // When search ends and the list is still near the top, bring the hero back into view.
    val wasSearching = remember { booleanArrayOf(false) }
    LaunchedEffect(searchMode) {
        if (!searchMode && wasSearching[0] && listState.firstVisibleItemIndex <= searchHeaderIndex) {
            listState.animateScrollToItem(0)
        }
        wasSearching[0] = searchMode
    }
    // The burst is over after a second; forget it so a row scrolled back into view does not replay it.
    LaunchedEffect(celebration) {
        if (celebration.token != 0) {
            delay(CelebrationMillis)
            celebration = Celebration()
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(colors.bg)
            .imePadding(),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = collapsedBar)
                .nestedScroll(dismissKeyboardOnScroll),
            // Wide windows: the list scrolls over the whole tab, its rows sit in a centred readable column.
            contentPadding = PaddingValues(start = tj.app.quran_todo.ui.navigation.tabColumnSidePadding(), end = tj.app.quran_todo.ui.navigation.tabColumnSidePadding(), bottom = bottomPadding),
        ) {
            item(key = "title-space", contentType = "space") { Spacer(Modifier.height(titleBlock)) }

            when (ui.phase) {
                HomePhase.Loading -> {
                    item(key = "skeleton", contentType = "skeleton") {
                        LoadingGateBox(loading = true, skeleton = { HomeSkeleton(SkeletonRowCount) }) {}
                    }
                }

                HomePhase.Error -> item(key = "error", contentType = "error") {
                    StateView(
                        StateScreen.GENERAL,
                        StateKind.ERROR,
                        modifier = Modifier.fillParentMaxHeight(0.7f),
                    ) { actions.retry() }
                }

                HomePhase.Content -> {
                    stickyHeader(key = "search", contentType = "search") {
                        SearchHeader(
                            query = query,
                            onQueryChange = {
                                query = it
                                actions.setQuery(it)
                                actions.setTranslationQuery(it)
                            },
                            copy = copy,
                            focusRequester = focusRequester,
                            onFocusChange = { searchFocused = it },
                            stuck = searchStuck,
                            modifier = Modifier.staggeredEnter(SearchStaggerIndex, stagger),
                            placeholder = when (shownTab) {
                                HomeTab.Juz -> mushaf.juzSearchPlaceholder
                                HomeTab.Translation -> translationText.searchPlaceholder
                                HomeTab.Surahs -> null
                            },
                            showTabs = searchMode,
                            tabs = {
                                QhSegmentedControl(
                                    options = searchTabLabels,
                                    selectedIndex = tab.ordinal,
                                    onSelect = { tabOrdinal = it },
                                )
                            },
                        )
                    }

                    // The banners at the top of the tab (owner 2026-12-03), folded away while searching.
                    item(key = "banners", contentType = "banners") {
                        FoldableSection(visible = !searchMode, trailingSpace = QhSpacing.x1) {
                            tj.app.quran_todo.ui.banners.BannerCarousel(
                                place = "quran",
                                modifier = Modifier.padding(start = QhSpacing.screen, end = QhSpacing.screen, top = QhSpacing.x2),
                            )
                        }
                    }

                    // "Today's lesson", compact: on top of the hero, folded away while searching.
                    stripRows.forEachIndexed { index, row ->
                        item(key = "strip-$index", contentType = "lesson-strip") {
                            FoldableSection(visible = !searchMode, trailingSpace = QhSpacing.x3) {
                                val text = when (row) {
                                    is QuranStripRow.Lesson ->
                                        if (row.done) todayCopy.quranStripLessonDone else todayCopy.quranStripLesson(row.minutes)
                                }
                                LessonStripCard(
                                    strip = LessonStripUi(text, done = row.done),
                                    // One action per row: the lesson cover, or "Memorize" once the day is done.
                                    onClick = when (row) {
                                        is QuranStripRow.Lesson -> if (row.done) tracked("quran_strip_memorize", onOpenMemorize) else tracked("quran_strip_lesson", onOpenLesson)
                                    },
                                    modifier = Modifier
                                        .padding(start = QhSpacing.screen, end = QhSpacing.screen, top = QhSpacing.x2)
                                        // The lesson screen grows out of the strip (the same key as the lesson card of Today); "Memorize" slides.
                                        .then(if (row.done) Modifier else Modifier.sharedBoundsKey(SharedKeys.LessonCard, SharedResize.Remeasure))
                                        .staggeredEnter(0, stagger),
                                )
                            }
                        }
                    }
                    item(key = "scroll-entry", contentType = "scroll-entry") {
                        FoldableSection(visible = !searchMode, trailingSpace = QhSpacing.x4) {
                            ScrollEntryButtons(
                                place = place,
                                placeName = placeName,
                                onRead = {
                                    val at = place
                                    open(
                                        if (at == null) {
                                            Dest.Reader(surah = 1, origin = QuranReadOrigin)
                                        } else {
                                            Dest.Reader(surah = at.surah, ayah = at.ayah, origin = QuranReadOrigin)
                                        },
                                    )
                                },
                                // No arguments: «Листать» goes on from the shared place.
                                onScroll = {
                                    focusManager.clearFocus()
                                    onOpenFeed(Dest.Feed())
                                },
                                modifier = Modifier
                                    .padding(horizontal = QhSpacing.screen, vertical = QhSpacing.x1)
                                    .staggeredEnter(0, stagger),
                            )
                        }
                    }
                    item(key = "tabs", contentType = "tabs") {
                        // No space after the switch: the sticky header below has its own top padding.
                        FoldableSection(visible = !searchMode, trailingSpace = 0.dp) {
                            QhSegmentedControl(
                                options = tabLabels,
                                selectedIndex = shownTab.ordinal,
                                onSelect = { tabOrdinal = it },
                                modifier = Modifier
                                    .padding(horizontal = QhSpacing.screen)
                                    .staggeredEnter(TabsStaggerIndex, stagger),
                            )
                        }
                    }

                    when (shownTab) {
                        HomeTab.Translation -> translationSearchItems(
                            ui = translation,
                            query = query,
                            copy = translationText,
                            language = copy.language,
                            sizeLabel = { bytes -> downloadsCopy(copy.language).sizeLabel(bytes) },
                            surahName = { number -> ui.rows.firstOrNull { it.number == number }?.name ?: number.toString() },
                            // The person tapped a line of translation, so the reader opens with the translation on this visit.
                            onOpen = { surah, ayah -> open(Dest.Reader(surah = surah, ayah = ayah, origin = Origin.SEARCH, withTranslation = true)) },
                            onDownload = actions.downloadTranslation,
                            onRetry = actions.retryTranslation,
                        )

                        HomeTab.Surahs -> {
                            val listing = ui.listing
                            listing.smartResult?.let { smart ->
                                item(key = "smart", contentType = "smart") {
                                    SmartResultCard(
                                        result = smart,
                                        copy = copy,
                                        onOpen = {
                                            open(Dest.Reader(surah = smart.row.number, ayah = smart.ayah, origin = Origin.SEARCH))
                                        },
                                        modifier = Modifier
                                            .padding(horizontal = QhSpacing.screen, vertical = QhSpacing.x1)
                                            .then(rowAnimation()),
                                    )
                                }
                            }
                            if (listing.rows.isEmpty() && listing.smartResult == null) {
                                item(key = "empty", contentType = "empty") {
                                    ListEmptyState(
                                        isSearching = listing.isSearching,
                                        filter = SurahFilter.All,
                                        copy = copy,
                                        query = query,
                                        onClearSearch = clearSearch,
                                        modifier = rowAnimation(),
                                    )
                                }
                            }
                            val rowOrigin = if (listing.isSearching) Origin.SEARCH else Origin.LIST
                            itemsIndexed(listing.rows, key = { _, row -> row.number }, contentType = { _, _ -> "row" }) { position, row ->
                                SurahListRow(
                                    row = row,
                                    origin = rowOrigin,
                                    texts = rowTexts,
                                    arabicStyle = rowArabicStyle,
                                    celebration = if (celebration.surah == row.number) celebration.token else 0,
                                    onOpen = { open(Dest.Reader(surah = it, origin = rowOrigin)) },
                                    onLongPress = { sheetSurah = it },
                                    onMore = { sheetSurah = it },
                                    copy = copy,
                                    quick = SurahQuickActions(
                                        listen = { actions.listen(row.number, place?.takeIf { it.surah == row.number }?.ayah ?: 1) },
                                        togglePin = { actions.togglePin(row.number) },
                                        setStatus = { target -> requestStatus(row, target) },
                                        openSheet = { sheetSurah = row.number },
                                    ),
                                    modifier = Modifier
                                        // The burst reaches into the neighbouring rows: draw this one on top of them.
                                        .zIndex(if (celebration.surah == row.number && celebration.token != 0) 1f else 0f)
                                        .then(rowAnimation())
                                        .staggeredEnter(FirstRowStaggerIndex + position, stagger),
                                )
                            }
                        }

                        HomeTab.Juz -> {
                            val juzListing = ui.juzListing
                            if (juzListing.isEmpty()) {
                                item(key = "juz-empty", contentType = "empty") {
                                    ListEmptyState(
                                        isSearching = true,
                                        filter = SurahFilter.All,
                                        copy = copy,
                                        query = query,
                                        onClearSearch = clearSearch,
                                        modifier = rowAnimation(),
                                        searchBody = mushaf.juzNoResultsBody,
                                    )
                                }
                            }
                            itemsIndexed(juzListing, key = { _, row -> "juz-${row.juz}" }, contentType = { _, _ -> "juz" }) { position, row ->
                                JuzListRow(
                                    row = row,
                                    copy = copy,
                                    mushaf = mushaf,
                                    arabicStyle = rowArabicStyle,
                                    onOpen = { juz ->
                                        // The start of the juz: the reader opens on that ayah (and marks it for a moment).
                                        open(Dest.Reader(surah = juz.startSurah, ayah = juz.startAyah, origin = JuzRows.ORIGIN))
                                    },
                                    onMore = { sheetJuz = it.juz },
                                    modifier = Modifier
                                        .then(rowAnimation())
                                        .staggeredEnter(FirstRowStaggerIndex + position, stagger),
                                )
                            }
                        }
                    }
                }
            }
        }

        QhLargeTopBar(
            title = copy.title,
            state = topBarState,
            modifier = Modifier.onSizeChanged { expandedBarPx = maxOf(expandedBarPx, it.height) },
            actions = {
                QuranMoreMenu(
                    labels = moreLabels,
                    onOpenBookmarks = onOpenBookmarks,
                    onOpenNotes = onOpenNotes,
                    onOpenDownloads = onOpenDownloads,
                )
            },
        )

        if (onOpenCatalog != null) {
            // Debug builds: a long press on the big title opens the component catalog.
            Box(
                Modifier
                    .padding(top = collapsedBar)
                    .size(width = 160.dp, height = titleBlock)
                    .combinedClickable(onClick = {}, onLongClick = trackedLongPress("open_open_catalog", onOpenCatalog)),
            )
        }
    }

    val juzSheetRow = sheetJuz?.let { juz -> ui.juzListing.firstOrNull { it.juz == juz } }
    if (juzSheetRow != null) {
        JuzSheet(
            row = juzSheetRow,
            copy = copy,
            arabicStyle = rowArabicStyle,
            onRead = { juz -> open(Dest.Reader(surah = juz.startSurah, ayah = juz.startAyah, origin = JuzRows.ORIGIN)) },
            onDismiss = { sheetJuz = null },
        )
    }

    val sheetRow = sheetSurah?.let { number -> ui.rows.firstOrNull { it.number == number } }
    if (sheetRow != null) {
        // One subscription, only while the sheet is open.
        val coverage by produceState<SurahCoverage?>(initialValue = null, sheetRow.number) {
            actions.coverage(sheetRow.number).collect { value = it }
        }
        SurahSheet(
            row = sheetRow,
            coverage = coverage,
            copy = copy,
            arabicStyle = rowArabicStyle,
            onPicked = { target ->
                // At the tap, while the sheet slides away: the toast stays up for its full 3 seconds and
                // the haptic does not depend on the row being on screen.
                when (target) {
                    SurahTarget.Known -> {
                        haptics.perform(HapticKind.Success)
                        toaster.show(copy.learnedToast(sheetRow.name), ToastKind.Success)
                    }

                    SurahTarget.Learning -> toaster.show(copy.learningToast(sheetRow.name), ToastKind.Info)
                    SurahTarget.NotStarted -> Unit
                }
            },
            onApply = { target ->
                // Once the sheet is gone: the badge fills and the burst plays on the visible row.
                actions.applyStatus(sheetRow.number, target)
                if (target == SurahTarget.Known) {
                    celebration = Celebration(sheetRow.number, celebration.token + 1)
                }
            },
            onTogglePin = { actions.togglePin(sheetRow.number) },
            onListen = {
                actions.listen(sheetRow.number, place?.takeIf { it.surah == sheetRow.number }?.ayah ?: 1)
            },
            onDismiss = { sheetSurah = null },
        )
    }
}

/**
 * Wraps a section above the search field. It folds to nothing (and back) when the person starts
 * searching, which lifts the search field to the top of the screen without any manual scrolling.
 */
@Composable
private fun FoldableSection(
    visible: Boolean,
    trailingSpace: Dp = QhSpacing.section,
    content: @Composable () -> Unit,
) {
    val reduced = LocalReducedMotion.current
    AnimatedVisibility(
        visible = visible,
        enter = if (reduced) {
            EnterTransition.None
        } else {
            expandVertically(QhMotion.gentle()) + fadeIn(QhMotion.snappy())
        },
        exit = if (reduced) {
            ExitTransition.None
        } else {
            shrinkVertically(QhMotion.gentle()) + fadeOut(tween(QhMotion.Short))
        },
    ) {
        Column {
            content()
            Spacer(Modifier.height(trailingSpace))
        }
    }
}

/** Fade and re-placement of list items when the filter or the query changes; none under reduced motion. */
@Composable
private fun LazyItemScope.rowAnimation(): Modifier =
    if (LocalReducedMotion.current) {
        Modifier.animateItem(fadeInSpec = null, placementSpec = null, fadeOutSpec = null)
    } else {
        Modifier.animateItem()
    }

/** The reader opened from «Читать»: its root takes the shared bounds of the «Читать» card (`QuranCardKeys.Read`), not a surah row. */
private const val QuranReadOrigin = "quran_read"

private val TopBarRowHeight = 56.dp
private const val SkeletonRowCount = 9
private const val TabsStaggerIndex = 2
private const val SearchStaggerIndex = 3
private const val FirstRowStaggerIndex = 4
private const val CelebrationMillis = 1_100L
