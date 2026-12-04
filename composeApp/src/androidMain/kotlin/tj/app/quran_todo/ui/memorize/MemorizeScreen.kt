package tj.app.quran_todo.ui.memorize

import tj.app.quran_todo.ui.adaptive.readableWidth
import tj.app.quran_todo.common.analytics.tracked
import tj.app.quran_todo.ui.player.PlayerViewModel
import androidx.compose.foundation.background
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BarChart
import tj.app.quran_todo.ui.components.QhIconButton
import tj.app.quran_todo.ui.home.HomeEvent
import tj.app.quran_todo.ui.home.HomePhase
import tj.app.quran_todo.ui.home.LessonCardState
import tj.app.quran_todo.ui.home.HomeUiViewModel
import tj.app.quran_todo.ui.i18n.progressCopy
import tj.app.quran_todo.ui.i18n.rememberTodayCopy
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import org.koin.compose.koinInject
import tj.app.quran_todo.hifz.EpochDayTicker
import tj.app.quran_todo.ui.home.components.LessonLinkRow
import tj.app.quran_todo.ui.home.components.LessonTile
import tj.app.quran_todo.ui.i18n.rememberLessonCardCopy
import tj.app.quran_todo.ui.i18n.rememberSeasonUiCopy
import tj.app.quran_todo.ui.i18n.rememberTabsCopy
import tj.app.quran_todo.ui.lesson.LessonIntroSheet
import tj.app.quran_todo.ui.state.UiPrefs
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.components.QhCard
import tj.app.quran_todo.ui.components.QhLinearProgress
import tj.app.quran_todo.ui.home.PlanRowUi
import tj.app.quran_todo.ui.i18n.ayahShareLabel
import tj.app.quran_todo.ui.today.TodayCardId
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
    onOpenMySurahs: () -> Unit,
    onOpenDrill: () -> Unit,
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
    val lessonCardCopy = rememberLessonCardCopy()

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
            .background(colors.bgGrouped),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(top = topPadding, bottom = bottomPadding)
                .readableWidth(),
        ) {
            val card = ui.lesson
            when {
                ui.phase == HomePhase.Error -> StateView(
                    StateScreen.GENERAL,
                    StateKind.ERROR,
                    modifier = Modifier.fillMaxWidth().height(360.dp),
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
                    if (card.state == LessonCardState.NoPlan && !card.quietInvite) {
                        // No plan and nothing to repeat: the one invitation of the state catalogue (a drawing, one button).
                        StateView(
                            StateScreen.MEMORIZE,
                            StateKind.EMPTY,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 320.dp)
                                .padding(horizontal = QhSpacing.screen)
                                .staggeredEnter(0, stagger),
                        ) { onOpenPlan() }
                    } else {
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
                    }
                    // The goal of the plan: its name, a gold-free bar and "41 of 564 ayahs" (the same numbers as "My plan").
                    ui.planRow?.let { row ->
                        GoalCard(
                            row = row,
                            modifier = Modifier
                                .padding(start = QhSpacing.screen, end = QhSpacing.screen, top = QhSpacing.x3)
                                .staggeredEnter(1, stagger),
                        )
                    }
                    // The list of the screen, in the order of the mockup. "Review" opens the sheet "Listen to the old".
                    val rows = buildList<@Composable (Modifier) -> Unit> {
                        add { m -> PlanRow(row = null, onClick = tracked("memorize_screen_open_plan", onOpenPlan), modifier = m) }
                        add { m ->
                            LessonLinkRow(Icons.Rounded.CollectionsBookmark, todayCopy.mySurahsTitle, null, tracked("memorize_my_surahs", onOpenMySurahs), m, LessonTile.Blue)
                        }
                        add { m ->
                            LessonLinkRow(
                                Icons.Rounded.Repeat,
                                todayCopy.cardTitle(TodayCardId.REVIEW),
                                lessonCardCopy.reviewRowHint,
                                tracked("memorize_listen_old") { listenOpen = true },
                                m,
                                LessonTile.Gold,
                            )
                        }
                        add { m -> LessonLinkRow(Icons.Rounded.Flag, progressLabels.hardTitle, null, tracked("memorize_hard_drill", onOpenDrill), m, LessonTile.Red) }
                        if (ui.quizReady) add { m -> QuizRow(onClick = tracked("memorize_screen_open_quiz", onOpenQuiz), modifier = m) }
                        add { m -> LessonLinkRow(Icons.Rounded.BarChart, progressLabels.title, null, tracked("memorize_progress", onOpenProgress), m, LessonTile.Blue) }
                    }
                    rows.forEachIndexed { index, row ->
                        row(
                            Modifier
                                .padding(start = QhSpacing.screen, end = QhSpacing.screen, top = QhSpacing.x2)
                                .staggeredEnter((2 + index).coerceAtMost(4), stagger),
                        )
                    }
                    // "How the lesson works": asked for, never shown by itself; the caption says the order of the lesson.
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = QhSpacing.screen, vertical = QhSpacing.x4)
                            .staggeredEnter(4, stagger),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // A text link in the primary colour, like iOS; the caption under it is the quiet line.
                        Box(
                            Modifier
                                .defaultMinSize(minHeight = QhSpacing.minTouch)
                                .pressable(onClick = tracked("memorize_screen_intro_open") { introOpen = true }, haptic = HapticKind.Tick, shape = QhTheme.shapes.sm),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = lessonCardCopy.howItWorks,
                                style = QhTheme.type.callout,
                                color = colors.primary,
                                textAlign = TextAlign.Center,
                            )
                        }
                        Text(
                            text = lessonCardCopy.howItWorksCaption,
                            style = QhTheme.type.label,
                            color = colors.inkTertiary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }

        QhLargeTopBar(
            backdrop = QhTheme.colors.bgGrouped,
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
                    onClick = tracked("memorize_screen_back", onBack),
                    filled = false,
                )
            },
        )
    }

    if (listenOpen) ListenOldSheet(onDismiss = { listenOpen = false })
    if (introOpen) LessonIntroSheet(onDismiss = { introOpen = false })
}

/** The goal of the plan under the lesson: "Juz Amma", the bar of what is covered and "41 of 564 ayahs". */
@Composable
private fun GoalCard(row: PlanRowUi, modifier: Modifier = Modifier) {
    val language = LocalAppLanguage.current
    val colors = QhTheme.colors
    val name = remember(language, row) { progressCopy(language).scopeName(row.scope) }
    val share = remember(language, row) { ayahShareLabel(row.covered, row.total, language) }
    val progress = if (row.total > 0) (row.covered.toFloat() / row.total).coerceIn(0f, 1f) else 0f
    QhCard(modifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = "$name. $share" }) {
        Text(text = name, style = QhTheme.type.title2, color = colors.ink)
        QhLinearProgress(
            progress = progress,
            modifier = Modifier.padding(top = QhSpacing.x3),
            height = 8.dp,
            color = colors.gold,
            trackColor = colors.surfaceMuted,
        )
        Text(text = share, style = QhTheme.type.callout, color = colors.inkSecondary, modifier = Modifier.padding(top = QhSpacing.x2))
    }
}
