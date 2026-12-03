package tj.app.quran_todo.ui.lesson

import tj.app.quran_todo.common.analytics.trackedDismiss
import tj.app.quran_todo.common.analytics.tracked
import tj.app.quran_todo.common.analytics.AnalyticsValues
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.heightIn
import tj.app.quran_todo.hifz.model.AyahRange
import tj.app.quran_todo.ui.i18n.rememberLessonListenCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.KoinExperimentalAPI
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.hifz.EpochDayTicker
import tj.app.quran_todo.hifz.HifzRepository
import tj.app.quran_todo.ui.components.EmptyState
import tj.app.quran_todo.ui.components.LocalToaster
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.components.QhIconButton
import tj.app.quran_todo.ui.components.QhLinearProgress
import tj.app.quran_todo.ui.components.QhSheet
import tj.app.quran_todo.ui.components.Skeleton
import tj.app.quran_todo.ui.components.ToastKind
import tj.app.quran_todo.ui.i18n.HifzCopy
import tj.app.quran_todo.ui.i18n.LessonCopy
import tj.app.quran_todo.ui.i18n.hifzCopy
import tj.app.quran_todo.ui.i18n.lessonCopy
import tj.app.quran_todo.ui.i18n.rememberPauseCopy
import tj.app.quran_todo.ui.i18n.welcomeBackCopy
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.SharedKeys
import tj.app.quran_todo.ui.motion.sharedBoundsKey
import tj.app.quran_todo.ui.reader.components.KeepScreenOnEffect
import tj.app.quran_todo.ui.store.InAppReview
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * Today's lesson (docs/redesign/PRODUCT_PLAN.md, 3.3): the header with the three steps, then the card the person
 * works on (the new passage in three phases, then the repetitions one by one) and the summary.
 *
 * - [onBack] leaves the lesson; with ayahs opened in "Recall" it asks first ("What you did is saved").
 * - [onOpenPlan] is the action of the empty state ("Make a plan"), [onHome] the button of the summary, [onOpenQuiz] its button
 *   "Check yourself" (the quiz, task F2b).
 * - On a day inside a pause of the plan the screen says "Plan paused until ..." instead of "All done today".
 *
 * The root carries the shared bounds [SharedKeys.LessonCard] of the "Today's lesson" card of Home.
 */
@OptIn(KoinExperimentalAPI::class, ExperimentalSharedTransitionApi::class)
@Composable
fun LessonScreen(
    onBack: () -> Unit,
    onOpenPlan: () -> Unit,
    onOpenQuiz: () -> Unit,
    onHome: () -> Unit,
    onOpenDrill: () -> Unit,
    onReadMeaning: (MeaningTarget) -> Unit = {},
    /** «По памяти» on a repetition card: the mushaf opens on the passage and starts the voice session (null hides the button). */
    onOpenMemory: ((AyahRange) -> Unit)? = null,
) {
    val viewModel = koinViewModel<LessonViewModel>()
    val ticker = koinInject<EpochDayTicker>()
    val hifz = koinInject<HifzRepository>()
    val pauseCopy = rememberPauseCopy(LocalAppLanguage.current)
    // A pause of today: the lesson is empty then, and the screen says why (the view model only knows "nothing today").
    val pause by remember(hifz, ticker) { hifz.pause(ticker.day) }.collectAsState(initial = null)
    val today by ticker.day.collectAsState()
    val pausedNow = pause?.takeIf { today in it }
    val language = LocalAppLanguage.current
    val copy = remember(language) { lessonCopy(language) }
    val toaster = LocalToaster.current
    val ui by viewModel.ui.collectAsState()

    // The position inside the card survives a process death as text.
    var saved by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(viewModel) {
        viewModel.restore(saved)
        viewModel.progressText.collect { saved = it }
    }
    LaunchedEffect(language, viewModel) { viewModel.onLanguage(language) }
    // The timer that switches the day at midnight may have been late while the device slept.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { ticker.refresh() }
    // The real time of the lesson: counted only while the screen is in the foreground (task U3).
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onForeground()
                Lifecycle.Event.ON_PAUSE -> viewModel.onBackground()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.onBackground()
        }
    }
    LaunchedEffect(viewModel) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                LessonEvent.SaveFailed -> toaster.show(copy.saveFailed, ToastKind.Error)
                LessonEvent.AudioUnavailable -> toaster.show(copy.audioUnavailable, ToastKind.Info)
            }
        }
    }

    val welcome by viewModel.welcomeBack.collectAsState()
    val working = (ui as? LessonUi.Working)?.takeIf { welcome == null }
    KeepScreenOnEffect(enabled = working != null)

    // A finished lesson is the happy moment for the Google Play review card (InAppReview decides whether it is due). The short wait
    // lets the summary and its celebration play first.
    val context = LocalContext.current
    // Only the visit that finished the lesson counts (not an open of an already finished day).
    val finished = (ui as? LessonUi.Summary)?.closedNow == true
    LaunchedEffect(finished) {
        if (!finished) return@LaunchedEffect
        delay(ReviewPromptDelayMillis)
        InAppReview.onLessonFinished(context)
        // A week in a row is its own happy moment (the rules still let the card show once in a while only).
        if (viewModel.streak.value == 7) InAppReview.onMoment(context, tj.app.quran_todo.ui.store.ReviewMoment.STREAK_7)
    }

    var showExit by rememberSaveable { mutableStateOf(false) }
    var introOpen by rememberSaveable { mutableStateOf(false) }
    // Phase 6: once the person has acted (listened, taken a hint, answered) the cross and the back button ask first.
    val acted by viewModel.needsExitConfirm.collectAsState()
    val asksExit = acted && ui is LessonUi.Working && welcome == null
    BackHandler(enabled = asksExit) { showExit = true }
    val onBackPressed = { if (asksExit) showExit = true else onBack() }

    Box(
        Modifier
            .fillMaxSize()
            .sharedBoundsKey(SharedKeys.LessonCard)
            .background(QhTheme.colors.bg),
    ) {
        val emptyAndPaused = pausedNow != null && (ui is LessonUi.NoPlan || ui is LessonUi.NothingToday)
        if (emptyAndPaused && pausedNow != null) {
            LessonEmpty(
                copy = copy,
                onBack = onBack,
                title = pauseCopy.cardTitle(formatDay(pausedNow.untilEpochDay, language)),
                message = pauseCopy.lessonBody(formatDay(pausedNow.resumeEpochDay, language)),
                actionLabel = copy.toHome,
                onAction = onHome,
            )
        } else if (welcome != null) {
            // "Welcome back" (task U17): before the first card; back leaves the lesson without answering.
            welcome?.let { info ->
                WelcomeBackScreen(
                    ui = info,
                    lessonCopy = copy,
                    onCatchUp = viewModel::chooseCatchUp,
                    onLighter = viewModel::chooseLighter,
                    onBack = onBack,
                )
            }
        } else when (val state = ui) {
            LessonUi.Loading -> LessonLoading(copy = copy, onBack = onBack)
            LessonUi.NoPlan -> LessonEmpty(
                copy = copy,
                onBack = onBack,
                title = copy.noPlanTitle,
                actionLabel = copy.noPlanAction,
                onAction = onOpenPlan,
            )
            is LessonUi.NothingToday -> LessonEmpty(
                copy = copy,
                onBack = onBack,
                title = if (state.plan.planFinished) copy.planDoneTitle else copy.nothingTitle,
                message = if (state.plan.planFinished) copy.planDoneBody else copy.nothingBody,
                actionLabel = copy.toHome,
                onAction = onHome,
            )
            is LessonUi.Working -> LessonBody(
                viewModel = viewModel,
                copy = copy,
                ui = state,
                onBack = onBackPressed,
                onHowItWorks = { introOpen = true },
                onOpenMemory = onOpenMemory,
            )
            is LessonUi.Summary -> LessonBody(
                viewModel = viewModel,
                copy = copy,
                ui = state,
                onBack = onBackPressed,
                onHowItWorks = { introOpen = true },
                onHome = onHome,
                onOpenDrill = onOpenDrill,
                onOpenQuiz = onOpenQuiz,
                onReadMeaning = onReadMeaning,
            )
        }

        if (introOpen) LessonIntroSheet(onDismiss = { introOpen = false })
        if (showExit) {
            ExitDialog(copy = copy, onStay = { showExit = false }, onLeave = {
                showExit = false
                viewModel.onLeaveConfirmed()
                onBack()
            })
        }
    }
}

/** The bar and the card or summary under it, sliding from one card to the next. */
@Composable
private fun LessonBody(
    viewModel: LessonViewModel,
    copy: LessonCopy,
    ui: LessonUi,
    onBack: () -> Unit,
    onHowItWorks: () -> Unit,
    onHome: () -> Unit = {},
    onOpenDrill: () -> Unit = {},
    onOpenQuiz: () -> Unit = {},
    onReadMeaning: (MeaningTarget) -> Unit = {},
    onOpenMemory: ((AyahRange) -> Unit)? = null,
) {
    val work = ui as? LessonUi.Working
    val reduced = LocalReducedMotion.current
    val translationOn by viewModel.translationOn.collectAsState()
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        LessonTopBar(
            copy = copy,
            title = work?.let { blockName(it.card.block, copy) },
            subtitle = null,
            onBack = onBack,
            titleMenu = work?.let { current -> { dismiss -> LessonTitleMenu(viewModel, copy, current, dismiss) } },
            actions = {
                if (work != null) {
                    LessonMoreMenu(
                        copy = copy,
                        translationOn = translationOn,
                        onTranslation = viewModel::setTranslationOn,
                        showListenSettings = work.card is LessonCard.New,
                        onListenSettings = { settingsOpen = true },
                        onHowItWorks = onHowItWorks,
                    )
                } else if (ui is LessonUi.Summary) {
                    SummaryMoreMenu(viewModel = viewModel, onOpenDrill = onOpenDrill, onOpenQuiz = onOpenQuiz)
                }
            },
        )
        AnimatedContent(
            targetState = ui,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentKey = { state ->
                when (state) {
                    is LessonUi.Working -> state.card.key
                    else -> "summary"
                }
            },
            transitionSpec = {
                val forward = true
                if (reduced) {
                    fadeIn(tween(QhMotion.Short)) togetherWith fadeOut(tween(QhMotion.Instant))
                } else {
                    val width = { full: Int -> if (forward) full / 3 else -full / 3 }
                    ContentTransform(
                        targetContentEnter = slideInHorizontally(tween(QhMotion.Long, easing = QhMotion.EmphasizedDecelerate)) { width(it) } +
                            fadeIn(tween(QhMotion.Medium, delayMillis = 60)),
                        initialContentExit = slideOutHorizontally(tween(QhMotion.Medium, easing = QhMotion.EmphasizedAccelerate)) { -width(it) } +
                            fadeOut(tween(QhMotion.Short)),
                    )
                }
            },
            label = "lesson-card",
        ) { state ->
            when (state) {
                is LessonUi.Working -> when (state.card) {
                    is LessonCard.New -> NewPassageCard(viewModel = viewModel, copy = copy, work = state)
                    is LessonCard.Review -> ReviewCard(viewModel = viewModel, copy = copy, work = state, onOpenMemory = onOpenMemory)
                }
                is LessonUi.Summary -> LessonSummary(
                    viewModel = viewModel,
                    copy = copy,
                    summary = state,
                    onHome = onHome,
                    onReadMeaning = onReadMeaning,
                )
                else -> Unit
            }
        }
    }
    if (settingsOpen) ListenSettingsHost(copy = copy, onDismiss = { settingsOpen = false })
}

@Composable
private fun LessonLoading(copy: LessonCopy, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        LessonTopBar(copy = copy, subtitle = null, onBack = onBack)
        Column(
            Modifier.padding(horizontal = QhSpacing.screen, vertical = QhSpacing.x4),
            verticalArrangement = Arrangement.spacedBy(QhSpacing.x4),
        ) {
            Skeleton(Modifier.fillMaxWidth().height(24.dp))
            Skeleton(Modifier.fillMaxWidth().height(160.dp), QhTheme.shapes.lg)
            Skeleton(Modifier.fillMaxWidth(0.6f).height(20.dp))
        }
    }
}

@Composable
private fun LessonEmpty(
    copy: LessonCopy,
    onBack: () -> Unit,
    title: String,
    actionLabel: String,
    onAction: () -> Unit,
    message: String? = null,
) {
    Column(Modifier.fillMaxSize()) {
        LessonTopBar(copy = copy, subtitle = null, onBack = onBack)
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            EmptyState(title = title, message = message, actionLabel = actionLabel, onAction = onAction)
        }
    }
}

/** "Leave the lesson? Your progress is saved." A system dialog with "Leave" and "Stay" (phase 6). */
@Composable
private fun ExitDialog(copy: LessonCopy, onStay: () -> Unit, onLeave: () -> Unit) {
    val colors = QhTheme.colors
    val listenCopy = rememberLessonListenCopy()
    AlertDialog(
        onDismissRequest = trackedDismiss("lesson_exit_dialog", onStay),
        containerColor = colors.surface,
        title = { Text(text = copy.exitTitle, style = QhTheme.type.title1, color = colors.ink) },
        text = { Text(text = listenCopy.exitProgressSaved, style = QhTheme.type.body, color = colors.inkSecondary) },
        confirmButton = {
            TextButton(onClick = tracked("exit_dialog_leave", onLeave), modifier = Modifier.heightIn(min = QhSpacing.minTouch)) {
                Text(text = copy.leave, style = QhTheme.type.label, color = colors.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = tracked("exit_dialog_stay", onStay), modifier = Modifier.heightIn(min = QhSpacing.minTouch)) {
                Text(text = copy.stay, style = QhTheme.type.label, color = colors.primary)
            }
        },
    )
}

/** The recall copy is shared with the reader; the lesson only picks it by language. */
@Composable
internal fun rememberHifzCopy(): HifzCopy {
    val language = LocalAppLanguage.current
    return remember(language) { hifzCopy(language) }
}

private const val ReviewPromptDelayMillis = 2_500L
