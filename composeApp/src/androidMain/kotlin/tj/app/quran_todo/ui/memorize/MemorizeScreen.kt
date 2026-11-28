package tj.app.quran_todo.ui.memorize

import tj.app.quran_todo.ui.player.PlayerViewModel
import androidx.compose.foundation.background
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BarChart
import tj.app.quran_todo.ui.components.QhIconButton
import tj.app.quran_todo.ui.home.HomeEvent
import tj.app.quran_todo.ui.home.HomePhase
import tj.app.quran_todo.ui.home.HomeUiViewModel
import tj.app.quran_todo.ui.i18n.progressCopy
import tj.app.quran_todo.ui.i18n.rememberTodayCopy
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import org.koin.compose.koinInject
import tj.app.quran_todo.hifz.EpochDayTicker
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
import tj.app.quran_todo.ui.components.LoadingGateBox
import tj.app.quran_todo.ui.states.StateKind
import tj.app.quran_todo.ui.states.StateScreen
import tj.app.quran_todo.ui.states.StateView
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
import tj.app.quran_todo.ui.listen.ListenOldSheet
import tj.app.quran_todo.ui.motion.rememberStaggerState
import tj.app.quran_todo.ui.motion.staggeredEnter
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * "Memorize" (phase 2, `Dest.Memorize`): what the Lesson tab was, as a pushed screen over the home tab: the day as ONE card (the card
 * shares nothing with Today: `sharedKey = null`), "My plan", "Check" when it is ready, "How the lesson works", and a "Progress" row.
 * The reading plan and the season cards live on Today now.
 */
@OptIn(KoinExperimentalAPI::class)
@Composable
fun MemorizeScreen(
    onBack: () -> Unit,
    onOpenLesson: () -> Unit,
    onOpenPlan: () -> Unit,
    onOpenQuiz: () -> Unit,
    onOpenProgress: () -> Unit,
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
    val player by koinViewModel<PlayerViewModel>().mini.collectAsStateWithLifecycle()
    // "Listen to the old" while its queue plays: the card says where it is.
    val listening by viewModel.listening.collectAsStateWithLifecycle()
    // The sheet "Listen to the old" (task F1b); the queue itself lives in the playback controller, not in this sheet.
    var listenOpen by rememberSaveable { mutableStateOf(false) }
    var introOpen by rememberSaveable { mutableStateOf(false) }
    val uiPrefs = koinInject<UiPrefs>()
    val ticker = koinInject<EpochDayTicker>()
    val todayCopy = rememberTodayCopy()
    val progressLabels = remember(language) { progressCopy(language) }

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
                ui.phase == HomePhase.Error -> StateView(
                    StateScreen.GENERAL,
                    StateKind.ERROR,
                    modifier = Modifier.fillMaxWidth().height(360.dp),
                    message = copy.loadErrorBody,
                ) { viewModel.retry() }

                // The rule of waiting: nothing for 300 ms, then the placeholder of the card, after 5 s the line "Loading...".
                card == null -> LoadingGateBox(
                    loading = true,
                    skeleton = {
                        Skeleton(
                            Modifier
                                .padding(horizontal = QhSpacing.screen)
                                .fillMaxWidth()
                                .height(196.dp),
                            QhTheme.shapes.lg,
                        )
                    },
                ) {}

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
                        sharedKey = null,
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
                    // "Progress": the pushed Progress screen.
                    LessonLinkRow(
                        icon = Icons.Rounded.BarChart,
                        title = progressLabels.title,
                        subtitle = null,
                        onClick = onOpenProgress,
                        modifier = Modifier
                            .padding(start = QhSpacing.screen, end = QhSpacing.screen, top = QhSpacing.x2)
                            .staggeredEnter(3, stagger),
                    )
                }
            }
        }

        QhLargeTopBar(
            title = todayCopy.memorizeTitle,
            state = topBarState,
            modifier = Modifier.onSizeChanged { size ->
                // Only an unscrolled bar is fully expanded.
                if (scrollState.value == 0) expandedBarPx = size.height
            },
            navigation = {
                QhIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = progressLabels.back,
                    onClick = onBack,
                    filled = false,
                )
            },
        )
    }

    if (listenOpen) ListenOldSheet(onDismiss = { listenOpen = false })
    if (introOpen) LessonIntroSheet(onDismiss = { introOpen = false })
}
