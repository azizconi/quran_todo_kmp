package tj.app.quran_todo.ui.home

import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Nightlight
import org.koin.compose.koinInject
import tj.app.quran_todo.hifz.EpochDayTicker
import tj.app.quran_todo.season.IslamicCalendar
import tj.app.quran_todo.season.Season
import tj.app.quran_todo.season.SeasonActionKind
import tj.app.quran_todo.season.SeasonCard
import tj.app.quran_todo.season.SeasonCardKind
import tj.app.quran_todo.season.SeasonCardViewModel
import tj.app.quran_todo.ui.home.components.LessonLinkRow
import tj.app.quran_todo.ui.i18n.rememberLessonCardCopy
import tj.app.quran_todo.ui.i18n.rememberSeasonUiCopy
import tj.app.quran_todo.ui.i18n.rememberTabsCopy
import tj.app.quran_todo.ui.lesson.LessonIntroSheet
import tj.app.quran_todo.ui.state.UiPrefs
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.KoinExperimentalAPI
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.ui.components.EmptyState
import tj.app.quran_todo.ui.components.LocalToaster
import tj.app.quran_todo.ui.components.QhLargeTopBar
import tj.app.quran_todo.ui.components.Skeleton
import tj.app.quran_todo.ui.components.ToastKind
import tj.app.quran_todo.ui.components.rememberQhTopBarState
import tj.app.quran_todo.ui.home.components.LessonCard
import tj.app.quran_todo.ui.home.components.PlanRow
import tj.app.quran_todo.ui.home.components.QuizRow
import tj.app.quran_todo.ui.home.components.listBottomPadding
import tj.app.quran_todo.ui.i18n.homeCopy
import tj.app.quran_todo.ui.i18n.pauseCopy
import tj.app.quran_todo.ui.Features
import tj.app.quran_todo.ui.khatm.KhatmHomeCards
import tj.app.quran_todo.ui.listen.ListenOldSheet
import tj.app.quran_todo.ui.navigation.Dest
import tj.app.quran_todo.ui.season.SeasonHomeCard
import tj.app.quran_todo.ui.motion.rememberStaggerState
import tj.app.quran_todo.ui.motion.staggeredEnter
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * The "Lesson" tab (UX26-K, mirrors the iOS `LessonTabView`): the large title "Lesson" with no gear (Settings is a tab), then the day as
 * ONE card (three blocks with ranges and minutes, one main button, "Short lesson"), "My plan" (always there), "Check" when it is ready,
 * the reading-plan (khatm) cards, the card of the season with the entries of its three windows, and "How the lesson works". No long
 * press anywhere. Nothing of the library: that is the "Quran" tab.
 */
@OptIn(KoinExperimentalAPI::class)
@Composable
fun LessonTab(
    onOpenLesson: () -> Unit,
    onOpenPlan: () -> Unit,
    onOpenQuiz: () -> Unit,
    onOpenKhatm: () -> Unit,
    onOpenKhatmPicker: () -> Unit,
    onOpenMushaf: (page: Int) -> Unit,
    onOpenRamadan: () -> Unit,
    onOpenNights: () -> Unit,
    onOpenReader: (Dest.Reader) -> Unit,
    /** "Ramadan in review" (the month after the Eid). Not wired by the shell yet: it opens the Ramadan hub, which links to the summary. */
    onOpenRamadanSummary: () -> Unit = onOpenRamadan,
) {
    val viewModel = koinViewModel<HomeUiViewModel>()
    val language = LocalAppLanguage.current
    val copy = remember(language) { homeCopy(language) }
    val toaster = LocalToaster.current
    val colors = QhTheme.colors
    val density = LocalDensity.current

    LaunchedEffect(language) { viewModel.setLanguage(language) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }
    LaunchedEffect(viewModel, copy) {
        viewModel.events.collect { event ->
            when (event) {
                HomeEvent.StatusUpdateFailed -> toaster.show(copy.statusUpdateFailed, ToastKind.Error)
                HomeEvent.ResumeFailed -> toaster.show(pauseCopy(copy.language).failed, ToastKind.Error)
            }
        }
    }

    // Frozen while another screen is on top or a transition is running, so the card does not change under the shared element
    // animation; fresh as soon as the screen is resumed again.
    val ui by viewModel.ui.collectAsStateWithLifecycle(minActiveState = Lifecycle.State.RESUMED)
    val player by viewModel.player.collectAsStateWithLifecycle()
    // "Listen to the old" while its queue plays: the card says where it is.
    val listening by viewModel.listening.collectAsStateWithLifecycle()
    // The sheet "Listen to the old" (task F1b); the queue itself lives in the playback controller, not in this sheet.
    var listenOpen by rememberSaveable { mutableStateOf(false) }
    var introOpen by rememberSaveable { mutableStateOf(false) }
    val uiPrefs = koinInject<UiPrefs>()
    val ticker = koinInject<EpochDayTicker>()
    val tabsCopy = rememberTabsCopy()
    val seasonEntry = rememberSeasonEntry()

    val scrollState = rememberScrollState()
    val topBarState = rememberQhTopBarState(scrollState)
    val stagger = rememberStaggerState(ready = ui.phase == HomePhase.Content && ui.lesson != null)

    // The bar floats over the content: reserve its expanded height (the estimate is exact for a one-line title).
    val statusBarTop = WindowInsets.statusBars.getTop(density)
    val estimatedBarPx = statusBarTop + with(density) {
        (56.dp + QhTheme.type.display.lineHeight.toDp() + QhSpacing.x2).roundToPx()
    }
    var expandedBarPx by remember { mutableIntStateOf(estimatedBarPx) }
    val topPadding = with(density) { expandedBarPx.toDp() } + QhSpacing.x2
    // The tab bar owns the navigation-bar inset; the floating mini player (of the scaffold) needs room under the last row.
    val bottomPadding = listBottomPadding(0.dp, playerVisible = player != null, fontScale = density.fontScale)

    Box(
        Modifier
            .fillMaxSize()
            .background(colors.bg),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(top = topPadding, bottom = bottomPadding),
        ) {
            val card = ui.lesson
            when {
                ui.phase == HomePhase.Error -> EmptyState(
                    title = copy.loadErrorTitle,
                    message = copy.loadErrorBody,
                    actionLabel = copy.retry,
                    onAction = viewModel::retry,
                    modifier = Modifier.fillMaxWidth().height(360.dp),
                )

                card == null -> Skeleton(
                    Modifier
                        .padding(horizontal = QhSpacing.screen)
                        .fillMaxWidth()
                        .height(196.dp),
                    QhTheme.shapes.lg,
                )

                else -> {
                    LessonCard(
                        card = card,
                        copy = copy,
                        // The model decides what a tap is (lesson_card_tap): the face of the card now, one event per tap.
                        onOpenLesson = {
                            viewModel.onLessonCardTap()
                            onOpenLesson()
                        },
                        onOpenPlan = {
                            viewModel.onLessonCardPlanTap()
                            onOpenPlan()
                        },
                        modifier = Modifier
                            .padding(horizontal = QhSpacing.screen)
                            .staggeredEnter(0, stagger),
                        onListenOld = { listenOpen = true },
                        listening = listening,
                        onResumePlan = viewModel::resumePlan,
                        // "Short on time? Short lesson": today's lesson without Recent; the skipped review stays due tomorrow.
                        onShortLesson = {
                            uiPrefs.setShortLessonDay(ticker.day.value)
                            viewModel.onLessonCardTap()
                            onOpenLesson()
                        },
                        onFullLesson = { uiPrefs.setShortLessonDay(null) },
                    )
                    // "My plan": always there; with a plan that runs it says "Juz Amma · covered 10 of 564 · finish ~2 March" (U15).
                    PlanRow(
                        row = ui.planRow,
                        onClick = onOpenPlan,
                        modifier = Modifier
                            .padding(start = QhSpacing.screen, end = QhSpacing.screen, top = QhSpacing.x2)
                            .staggeredEnter(1, stagger),
                    )
                    // "Check · 5 questions on what you know": a row of its own under the plan, also while the plan is paused.
                    if (ui.quizReady) {
                        QuizRow(
                            onClick = onOpenQuiz,
                            modifier = Modifier
                                .padding(start = QhSpacing.screen, end = QhSpacing.screen, top = QhSpacing.x2)
                                .staggeredEnter(2, stagger),
                        )
                    }
                    // The reading plan (khatm): each card shows only when there is something to say; with no reading plan the quiet
                    // row "Reading plan" is the last of the cards. Hidden by Features.READING_PLAN (stage 1 of "simpler").
                    if (Features.READING_PLAN) {
                        KhatmHomeCards(
                            onOpenKhatm = onOpenKhatm,
                            onOpenKhatmPicker = onOpenKhatmPicker,
                            onOpenMushaf = onOpenMushaf,
                            modifier = Modifier
                                .padding(start = QhSpacing.screen, end = QhSpacing.screen, top = QhSpacing.x2)
                                .staggeredEnter(3, stagger),
                            showReadingPlanEntry = true,
                        )
                    }
                    // The card of the season (package J): one at a time, Ramadan, the ten days of Dhul Hijjah, Friday, the evening...
                    SeasonHomeCard(
                        onOpenRamadan = onOpenRamadan,
                        onOpenSummary = onOpenRamadanSummary,
                        onOpenNights = onOpenNights,
                        onOpenLesson = onOpenLesson,
                        onOpenReader = onOpenReader,
                        modifier = Modifier
                            .padding(start = QhSpacing.screen, end = QhSpacing.screen, top = QhSpacing.x2)
                            .staggeredEnter(3, stagger),
                    )
                    // The three windows of Ramadan, so the entry is on the tab even when its card was dismissed today.
                    seasonEntry?.let { entry ->
                        val season = rememberSeasonUiCopy()
                        val (title, subtitle) = when (entry) {
                            is SeasonEntry.Hub -> season.cardTitle(entry.card) to season.cardBody(entry.card)
                            SeasonEntry.Summary -> season.summaryRow to season.summaryRowBody
                        }
                        LessonLinkRow(
                            icon = Icons.Rounded.Nightlight,
                            title = title,
                            subtitle = subtitle,
                            onClick = { if (entry is SeasonEntry.Summary) onOpenRamadanSummary() else onOpenRamadan() },
                            modifier = Modifier
                                .padding(start = QhSpacing.screen, end = QhSpacing.screen, top = QhSpacing.x2)
                                .staggeredEnter(3, stagger),
                        )
                    }
                    // "How the lesson works": the explanation is asked for, never shown by itself.
                    LessonLinkRow(
                        icon = Icons.AutoMirrored.Rounded.HelpOutline,
                        title = rememberLessonCardCopy().howItWorks,
                        subtitle = null,
                        onClick = { introOpen = true },
                        modifier = Modifier
                            .padding(start = QhSpacing.screen, end = QhSpacing.screen, top = QhSpacing.x2)
                            .staggeredEnter(3, stagger),
                    )
                }
            }
        }

        QhLargeTopBar(
            title = tabsCopy.tabLesson,
            state = topBarState,
            modifier = Modifier.onSizeChanged { size ->
                // Only an unscrolled bar is fully expanded.
                if (scrollState.value == 0) expandedBarPx = size.height
            },
        )
    }

    if (listenOpen) ListenOldSheet(onDismiss = { listenOpen = false })
    if (introOpen) LessonIntroSheet(onDismiss = { introOpen = false })
}

/** The row of the season under the card: the hub in Ramadan and in Shaaban, the review for the month of Shawwal. */
private sealed interface SeasonEntry {
    data class Hub(val card: SeasonCard) : SeasonEntry
    data object Summary : SeasonEntry
}

/**
 * The entry of the season that the card of the day may not show (the card can be dismissed): the hub in Ramadan, "Ramadan in N days" in
 * Shaaban, "Ramadan in review" in Shawwal. Null while the card of the same kind is on the tab, so nothing is shown twice.
 */
@Composable
private fun rememberSeasonEntry(): SeasonEntry? {
    val calendar = koinInject<IslamicCalendar>()
    val ticker = koinInject<EpochDayTicker>()
    val seasonCards = koinViewModel<SeasonCardViewModel>()
    val shown = seasonCards.ui.collectAsStateWithLifecycle().value.card?.kind
    val day by ticker.day.collectAsStateWithLifecycle()
    return remember(day, shown) {
        calendar.seasonsOn(day).firstNotNullOfOrNull { season ->
            when {
                season is Season.Ramadan && shown != SeasonCardKind.RAMADAN && shown != SeasonCardKind.LAST_TEN ->
                    SeasonEntry.Hub(SeasonCard(SeasonCardKind.RAMADAN, number = season.day, action = SeasonActionKind.OPEN_RAMADAN))
                season is Season.Shaaban && shown != SeasonCardKind.RAMADAN_SOON ->
                    SeasonEntry.Hub(SeasonCard(SeasonCardKind.RAMADAN_SOON, number = season.daysToRamadan, action = SeasonActionKind.OPEN_RAMADAN))
                season is Season.Shawwal -> SeasonEntry.Summary
                else -> null
            }
        }
    }
}
