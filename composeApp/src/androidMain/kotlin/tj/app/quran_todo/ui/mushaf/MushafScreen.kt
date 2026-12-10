package tj.app.quran_todo.ui.mushaf

import tj.app.quran_todo.common.analytics.UiTelemetry
import tj.app.quran_todo.common.analytics.LocalTrackScreen
import tj.app.quran_todo.common.analytics.tracked
import tj.app.quran_todo.ui.quran.displayQuranText
import tj.app.quran_todo.ui.i18n.readerVoiceCopy
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key as keyOf
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import tj.app.quran_todo.ui.i18n.mushafViewCopy
import tj.app.quran_todo.ui.theme.QhSpacing
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.Manifest
import tj.app.quran_todo.voice.VoiceEngineHost
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.key
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import tj.app.quran_todo.voice.FollowSession
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.core.parameter.parametersOf
import tj.app.quran_todo.common.analytics.AnalyticsValues
import tj.app.quran_todo.common.analytics.AppTelemetry
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.common.mushaf.AyahKey
import tj.app.quran_todo.common.mushaf.MushafFontChoice
import tj.app.quran_todo.debug.DemoScreenshot
import tj.app.quran_todo.common.mushaf.MushafPage
import tj.app.quran_todo.common.mushaf.MushafPages
import tj.app.quran_todo.common.theme.ReadingFontStyle
import tj.app.quran_todo.common.utils.getQuranFontFamily
import org.koin.compose.koinInject
import tj.app.quran_todo.ui.components.LocalToaster
import tj.app.quran_todo.ui.components.ToastKind
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.haptics.LocalHaptics
import tj.app.quran_todo.ui.hifz.AyahMark
import tj.app.quran_todo.ui.hifz.CheckSaved
import tj.app.quran_todo.ui.hifz.HifzPhase
import tj.app.quran_todo.ui.home.components.MiniPlayerHost
import tj.app.quran_todo.ui.player.PlayerViewModel
import tj.app.quran_todo.ui.home.components.MiniPlayerMargin
import tj.app.quran_todo.ui.home.components.miniPlayerHeight
import tj.app.quran_todo.ui.i18n.hifzCopy
import tj.app.quran_todo.ui.i18n.homeCopy
import tj.app.quran_todo.ui.i18n.mushafCopy
import tj.app.quran_todo.ui.i18n.pagesCopy
import tj.app.quran_todo.ui.i18n.readerCopy
import tj.app.quran_todo.ui.mushaf.data.LoadedPage
import tj.app.quran_todo.ui.mushaf.data.font
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.orSnap
import androidx.compose.ui.unit.IntOffset
import tj.app.quran_todo.ui.i18n.goToCopy
import tj.app.quran_todo.ui.navigation.Dest
import tj.app.quran_todo.ui.reader.components.GoToSheet
import tj.app.quran_todo.ui.reader.components.GoToSurah
import tj.app.quran_todo.ui.navigation.ReaderRouting
import tj.app.quran_todo.ui.i18n.MushafCopy
import tj.app.quran_todo.ui.reader.MushafPlace
import tj.app.quran_todo.ui.reader.ayahShareText
import tj.app.quran_todo.ui.ayah.AyahSheet
import tj.app.quran_todo.ui.ayah.AyahSheetActions
import tj.app.quran_todo.ui.ayah.MemoryFromHere
import tj.app.quran_todo.ui.bookmarks.BookmarkStore
import tj.app.quran_todo.ui.i18n.rememberReadingCopy
import tj.app.quran_todo.ui.navigation.LocalTafsirOpener
import tj.app.quran_todo.ui.similar.SimilarStore
import tj.app.quran_todo.ui.reader.ReaderView
import tj.app.quran_todo.ui.reader.components.KeepScreenOnEffect
import tj.app.quran_todo.ui.reader.cutBismillah
import tj.app.quran_todo.ui.state.ReaderLayout
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.platform.SharedPreferencesStore
import tj.app.quran_todo.ui.theme.QhTheme
import tj.app.quran_todo.ui.theme.tabular
import tj.app.quran_todo.ui.theme.rememberArabicSize
import tj.app.quran_todo.ui.adaptive.LocalWindowLayout
import tj.app.quran_todo.ui.adaptive.widthDp

/** The page follows the sound only when the person has not turned a page for this long. */
private const val FollowIdleMillis = 5_000L

/** How long the ayah that "continue", a search result or the mini player pointed at stays marked. */
private const val FlashMillis = 1_500L
private const val FocusHintMillis = 2_600L

/**
 * The mushaf as pages (task F3a): the 604 pages of the Madani mushaf in the layout of quran.com, drawn with the fonts of the pages, in
 * a pager that turns as a printed mushaf does (the next page comes in from the left). The top margin names the surah of the first line
 * with its juz and hizb, the bottom margin has the page number; a tap on the page hides and shows them. A tap on an ayah marks it, a
 * long press opens its sheet (the sheet of the reader), "Check yourself" hides the ayahs of the page, the app's mini player plays
 * at the bottom and the page follows the sound.
 *
 * [onOpenText] opens the text reader (the switch of the top bar, "Open as text" of a page that is not on the phone); the navigation
 * replaces this screen with it.
 */
@OptIn(KoinExperimentalAPI::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun MushafScreen(
    route: Dest.Mushaf,
    onBack: () -> Unit,
    onOpenText: (Dest.Reader) -> Unit,
    /** UX26-J: «Смыслы с этого аята» in the sheet of an ayah opens `Dest.Feed(surah, ayah)`. */
    onOpenFeed: (surah: Int, ayah: Int) -> Unit = { _, _ -> },
    /** Not used since 2026-12-03: the page is printed in its own font, «Aa» has no font link (kept so the host's call stays valid). */
    onOpenTextSize: () -> Unit = {},
) {
    val viewModel = koinViewModel<MushafViewModel>(parameters = { parametersOf(route) })
    val uiPrefs = koinInject<UiPrefs>()
    val language = LocalAppLanguage.current
    val density = LocalDensity.current
    val toaster = LocalToaster.current
    val haptics = LocalHaptics.current
    val reduced = LocalReducedMotion.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val pages = remember(language) { pagesCopy(language) }
    val voice = remember(language) { readerVoiceCopy(language) }
    val reader = remember(language) { readerCopy(language) }
    val hifzText = remember(language) { hifzCopy(language) }
    val mushafText = remember(language) { mushafCopy(language) }
    val goToText = remember(language) { goToCopy(language) }
    val homeText = remember(language) { homeCopy(language) }

    LaunchedEffect(language) { viewModel.onLanguage(language) }
    DisposableEffect(viewModel) { onDispose { viewModel.flushReadingPosition() } }
    // The time on screen (reader_closed) counts only while the screen is resumed: not under another screen, not in the background.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onScreenResumed() }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { viewModel.onScreenPaused() }

    val loads by viewModel.loads.collectAsState()
    val names by viewModel.names.collectAsState()
    val arabicNames by viewModel.arabicNames.collectAsState()
    val textPages by viewModel.textPages.collectAsState()
    val playing by viewModel.playing.collectAsState()
    val playerViewModel = koinViewModel<PlayerViewModel>()
    val miniPlayer by playerViewModel.mini.collectAsState()
    val progress = playerViewModel.progress.collectAsState()
    val anythingPlaying by viewModel.anythingPlaying.collectAsState()
    val check by viewModel.check.collectAsState()
    // «По памяти»: one listening over the hidden page (MemoryRecital); it ends with the screen.
    val memory = remember { MemoryRecital(scope) }
    // How the hidden words look (kept between sessions).
    val memoryPrefs = remember { MemoryPrefs(SharedPreferencesStore(context, MemoryPrefs.PREFS_NAME)) }
    var memoryVeil by remember { mutableStateOf(memoryPrefs.veil) }
    val voiceState by memory.session.state.collectAsState()
    val voiceLevel by memory.session.level.collectAsState()
    val modelProgress by VoiceEngineHost.shared.downloadProgress.collectAsState()
    val memoryPass = memory.view(voiceState)
    val memoryState = memory.stateOf(voiceState)
    val memoryOn = memory.isOn
    DisposableEffect(memory) { onDispose { memory.stop() } }
    // «Текст виден»: the voice goes with the text that stays on the page; one voice session at a time (it stops «По памяти» and back).
    val follow = remember { FollowSession(scope) }
    val followState by follow.state.collectAsState()
    val followLevel by follow.level.collectAsState()
    // The open panel of the voice session (else the one floating mic over the page).
    var voiceOpen by remember { mutableStateOf(false) }
    DisposableEffect(follow) { onDispose { follow.stop() } }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { follow.stop() }
    val followKey = followState.takeIf { it.phase == FollowSession.Phase.Listening && !it.locating }?.key
    val followPage = followKey?.let { MushafPages.pageOf(it.surah, it.ayah) }
    var followLast by remember { mutableStateOf<Triple<AyahKey, FollowScope, Boolean>?>(null) }
    var followRequest by remember { mutableStateOf<Triple<AyahKey, FollowScope, Boolean>?>(null) }
    LaunchedEffect(followState.isOn, memoryOn) { if (!followState.isOn && !memoryOn) voiceOpen = false }
    // The microphone is let go when the screen is left for another app (it is never kept in the background).
    // Leaving the mode (or the app) with at least one ayah judged writes what was done; a finished session was written already.
    fun stopMemory() {
        if (memory.isOn) memory.saveOnce(memory.view(memory.session.state.value), viewModel)
        memory.stop()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { stopMemory() }
    var memoryRangeRequest by remember { mutableStateOf<Pair<AyahKey, AyahKey>?>(null) }
    var memoryRequest by remember { mutableStateOf<Triple<Int, AyahKey?, MemoryEnd>?>(null) }
    fun micGranted() = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    fun againMemory() {
        playerViewModel.stop()
        memory.again(micGranted())
    }
    fun beginMemory(pageNumber: Int, from: AyahKey?, end: MemoryEnd) {
        val page = (viewModel.loads.value[pageNumber] as? PageLoad.Ready)?.loaded?.page ?: return
        playerViewModel.stop()
        follow.stop()
        voiceOpen = false
        memory.start(pageNumber, from, end, viewModel.wordTexts(page), micGranted())
    }
    fun beginRange(from: AyahKey, last: AyahKey) {
        val page = (viewModel.loads.value[MushafPages.pageOf(from.surah, from.ayah)] as? PageLoad.Ready)?.loaded?.page ?: return
        playerViewModel.stop()
        follow.stop()
        voiceOpen = false
        memory.startRange(from, last, viewModel.wordTexts(page), micGranted())
    }
    fun beginFollow(from: AyahKey, followScope: FollowScope, locate: Boolean) {
        stopMemory()
        playerViewModel.stop()
        voiceOpen = false
        followLast = Triple(from, followScope, locate)
        follow.start(micGranted(), from, followScope, locate)
    }
    // An ayah with a mistake, played once with the current reciter (only when the listening is over: the mic is off).
    fun listenOne(key: AyahKey) {
        if (memoryState != MemoryRecital.State.Done) return
        viewModel.listenOnce(key)
    }
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ ->
        memoryRequest?.let { (pageNumber, from, end) -> beginMemory(pageNumber, from, end) }
        memoryRequest = null
        memoryRangeRequest?.let { (from, last) -> beginRange(from, last) }
        memoryRangeRequest = null
        followRequest?.let { (from, followScope, locate) -> beginFollow(from, followScope, locate) }
        followRequest = null
    }
    fun requestRange(from: AyahKey, last: AyahKey) {
        if (micGranted()) {
            beginRange(from, last)
        } else {
            memoryRangeRequest = from to last
            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
    // A passage of the lesson: «По памяти» starts on exactly its range as soon as its first page and words are ready.
    var rangeStarted by rememberSaveable { mutableStateOf(false) }
    val lessonRange = remember(route.memory) { parseMemoryRange(route.memory) }
    val rangeFirstPage = lessonRange?.let { MushafPages.pageOf(it.first.surah, it.first.ayah) }
    LaunchedEffect(lessonRange, rangeFirstPage?.let { it in textPages }, (loads[rangeFirstPage] as? PageLoad.Ready) != null) {
        if (lessonRange != null && !rangeStarted && rangeFirstPage != null && rangeFirstPage in textPages &&
            (loads[rangeFirstPage] as? PageLoad.Ready) != null && !memory.isOn
        ) {
            rangeStarted = true
            requestRange(lessonRange.first, lessonRange.second)
        }
    }
    fun requestMemory(pageNumber: Int, from: AyahKey?, end: MemoryEnd) {
        if (micGranted()) {
            beginMemory(pageNumber, from, end)
        } else {
            memoryRequest = Triple(pageNumber, from, end)
            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
    fun requestFollow(from: AyahKey, followScope: FollowScope, locate: Boolean) {
        if (micGranted()) {
            beginFollow(from, followScope, locate)
        } else {
            followRequest = Triple(from, followScope, locate)
            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
    // Sound that really starts (an ayah plays) ends the voice: the two never run together.
    LaunchedEffect(playing) { if (playing != null && followState.isOn) follow.stop() }
    // An ayah opened: a light tick, or the reject haptic when it has a mistake; the end of the page says how it went.
    val lastOpened = memoryPass?.lastRevealed
    LaunchedEffect(lastOpened) {
        val pass = memoryPass ?: return@LaunchedEffect
        if (lastOpened != null && memoryState == MemoryRecital.State.Listening) {
            haptics.perform(if (pass.mistakes(lastOpened).isEmpty()) HapticKind.Tick else HapticKind.Reject)
        }
    }
    // A page of the passage is done: a light tick.
    val pagesDone = memoryPass?.let { p -> (p.firstPage..p.lastPage).count { p.pageDone(it) } } ?: 0
    LaunchedEffect(pagesDone) {
        if (pagesDone > 0 && memoryState == MemoryRecital.State.Listening) haptics.perform(HapticKind.Tick)
    }
    LaunchedEffect(memoryState) {
        if (memoryState == MemoryRecital.State.Done) {
            memory.saveOnce(memoryPass, viewModel)
            haptics.perform(if ((memoryPass?.mistakeCount ?: 0) == 0) HapticKind.Success else HapticKind.Reject)
        }
    }
    // The Arabic words of the pages of the passage, as they load, name the mistakes; the pages ahead are loaded in good time.
    val wordsPass = memoryPass
    LaunchedEffect(wordsPass?.currentPage, loads, textPages) {
        val pass = wordsPass ?: return@LaunchedEffect
        val at = pass.currentPage ?: pass.firstPage
        for (n in at..minOf(at + 2, MushafPages.COUNT)) if (pass.covers(n)) viewModel.ensure(n)
        val texts = HashMap<AyahKey, List<String>>()
        for (n in pass.firstPage..minOf(pass.lastPage + 1, MushafPages.COUNT)) {
            (loads[n] as? PageLoad.Ready)?.loaded?.page?.let { texts += viewModel.wordTexts(it) }
        }
        memory.addTexts(texts)
    }
    // DEBUG screenshots: `qhDemoState=memory` opens «По памяти» on this page as a frozen picture (60 % of the words open, one wrong).
    val memoryPage = (loads[route.page] as? PageLoad.Ready)?.loaded?.page
    LaunchedEffect(memoryPage, memoryPage?.number in textPages) {
        if (DemoScreenshot.mode == "memory" && memoryPage != null && !memory.isOn) {
            memory.startFrozen(route.page, viewModel.wordTexts(memoryPage))
        } else if (DemoScreenshot.mode == "memory_done" && memoryPage != null && !memory.isOn) {
            memory.startFrozen(route.page, viewModel.wordTexts(memoryPage), done = true)
        }
    }
    val askingToLeave by viewModel.exitPrompt.collectAsState()
    val sheetAyah by viewModel.sheetAyah.collectAsState()
    var viewSheetOpen by rememberSaveable { mutableStateOf(false) }
    val reading = rememberReadingCopy()
    val bookmarkStore = koinInject<BookmarkStore>()
    val similarStore = koinInject<SimilarStore>()
    val openTafsir = LocalTafsirOpener.current
    val keepScreenOnPref by uiPrefs.keepScreenOn.collectAsState()
    KeepScreenOnEffect(enabled = keepScreenOnPref || anythingPlaying || check != null || memoryOn || followState.isOn)

    // -- The pager -----------------------------------------------------------------------------------------------
    // Adaptive layout: on a wide landscape window (a tablet, an unfolded fold) the pager turns spreads of two printed pages: spread k
    // (0-based) has page 2k+1 on the right and 2k+2 on the left. [focusPage] is the page to keep on screen when the mode changes.
    val windowLayout = LocalWindowLayout.current
    val landscape = windowLayout.width > windowLayout.height
    // Stage 2: on a wide window the mushaf has view modes («Вид»), one choice per orientation; a phone has none and behaves as before.
    val viewCopy = remember(language) { mushafViewCopy(language) }
    val storedLandscape by uiPrefs.mushafModeLandscape.collectAsState()
    val storedPortrait by uiPrefs.mushafModePortrait.collectAsState()
    val spreadFits = windowLayout.twoPane && landscape
    val viewMode: MushafViewMode? =
        if (windowLayout.wide) MushafViewMode.effective(if (landscape) storedLandscape else storedPortrait, spreadFits) else null
    val spread = viewMode == MushafViewMode.SPREAD
    var focusPage by rememberSaveable { mutableStateOf(viewModel.initialPage) }
    fun pagerIndexOf(page: Int) = if (spread) (page - 1) / 2 else page - 1
    val pagerCount = if (spread) (MushafPages.COUNT + 1) / 2 else MushafPages.COUNT
    val pagerState = key(spread) { rememberPagerState(initialPage = pagerIndexOf(focusPage)) { pagerCount } }
    // The right page of the spread on screen (the page itself in the single mode).
    val rightPage = if (spread) pagerState.currentPage * 2 + 1 else pagerState.currentPage + 1
    // The arrow keys and the buttons of a tabletop turn the page: +1 is the later page (it comes in from the left, as in a printed book).
    fun turnPage(delta: Int) {
        val target = (pagerState.settledPage + delta).coerceIn(0, pagerCount - 1)
        if (target == pagerState.settledPage) return
        scope.launch { if (reduced) pagerState.scrollToPage(target) else pagerState.animateScrollToPage(target) }
    }
    // UX26-J: the zoom of the page on screen (1-4x, by pinch, double tap or the buttons). A page is never re-flowed: it is drawn as it is and
    // scaled; a new page starts at 1x.
    var zoom by remember { mutableStateOf(MushafZoom()) }
    // The zoom is a switch of the view sheet, off by default: off means no control, no pinch, no double tap.
    val zoomOn by uiPrefs.mushafZoomOn.collectAsState()
    val mushafEdition by uiPrefs.mushafEdition.collectAsState()
    val mushafCompact by uiPrefs.mushafCompact.collectAsState()
    val mushafFullWidth by uiPrefs.mushafFullWidth.collectAsState()
    var pickerOpen by rememberSaveable { mutableStateOf(uiPrefs.mushafPickerPending()) }
    LaunchedEffect(zoomOn) { if (!zoomOn) zoom = MushafZoom() }
    LaunchedEffect(pagerState) { snapshotFlow { pagerState.settledPage }.collect { zoom = MushafZoom() } }
    LaunchedEffect(pagerState, viewModel) {
        snapshotFlow { pagerState.settledPage }.collect {
            val right = if (spread) it * 2 + 1 else it + 1
            // The page that stays on screen when the mode changes: the page itself, or the one of the spread that was looked at.
            if (!spread || focusPage !in right..right + 1) focusPage = right
            viewModel.onPageSettled(right)
        }
    }
    // A page turned by the finger (not by a jump from the menu or the player): `ui_gesture` swipe. The pager is reversed (RTL book), so
    // a later page comes in from the left: the finger moves to the right.
    val trackScreen = LocalTrackScreen.current
    LaunchedEffect(pagerState) {
        var dragged = false
        launch {
            pagerState.interactionSource.interactions.collect { if (it is DragInteraction.Start) dragged = true }
        }
        var previous = pagerState.settledPage
        snapshotFlow { pagerState.settledPage }.collect { page ->
            if (dragged && page != previous) {
                UiTelemetry.gesture(
                    trackScreen,
                    if (page > previous) UiTelemetry.Gestures.SWIPE_RIGHT else UiTelemetry.Gestures.SWIPE_LEFT,
                    "page",
                )
            }
            dragged = false
            previous = page
        }
    }

    // The tap on the page hides and shows the margins; a tap on an ayah marks it, another tap on the same ayah lets it go.
    var chromeVisible by rememberSaveable { mutableStateOf(!uiPrefs.mushafFocus.value) }
    // Focus is the choice to keep the margins hidden: it is remembered, so the page opens as it was left.
    fun showChrome(visible: Boolean) {
        chromeVisible = visible
        uiPrefs.setMushafFocus(!visible)
    }
    var hintTick by remember { mutableIntStateOf(0) }
    var hintShown by remember { mutableStateOf(false) }
    LaunchedEffect(hintTick) {
        if (hintTick == 0) return@LaunchedEffect
        hintShown = true
        delay(FocusHintMillis)
        hintShown = false
    }
    var selectedText by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = AyahKey.parse(selectedText)
    var flash by remember { mutableStateOf(viewModel.initialFlash) }
    var goToOpen by rememberSaveable { mutableStateOf(false) }
    // The page given to the margins, progress, bookmarks, the check and the sound: the right page of a spread, unless the marked,
    // playing, checked or recited ayah is on the left page.
    val leftPage = rightPage + 1
    val currentPage = if (!spread) {
        rightPage
    } else {
        val anchor = selected?.let { MushafPages.pageOf(it.surah, it.ayah) }
            ?: playing?.let { MushafPages.pageOf(it.surah, it.ayah) }
            ?: memoryPass?.currentPage
            ?: check?.page
        if (anchor == leftPage && leftPage <= MushafPages.COUNT) leftPage else rightPage
    }
    // The mark is only drawn once its page is ready, so the time of the flash counts from then (on a cold start it would be over
    // before the page is drawn); a page that is missing has nothing to mark.
    val flashLoad = flash?.let { loads[MushafPages.pageOf(it.surah, it.ayah)] }
    LaunchedEffect(flash, flashLoad is PageLoad.Ready, flashLoad is PageLoad.Missing) {
        if (flash == null) return@LaunchedEffect
        if (flashLoad is PageLoad.Missing) {
            flash = null
        } else if (flashLoad is PageLoad.Ready) {
            delay(FlashMillis)
            flash = null
        }
    }

    // The page follows the sound unless the person has turned a page in the last few seconds.
    var lastTurnAt by remember { mutableLongStateOf(0L) }
    LaunchedEffect(pagerState) {
        pagerState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start) lastTurnAt = SystemClock.uptimeMillis()
        }
    }
    val playingPage = playing?.let { MushafPages.pageOf(it.surah, it.ayah) }
    LaunchedEffect(playingPage) {
        val target = playingPage ?: return@LaunchedEffect
        val idle = SystemClock.uptimeMillis() - lastTurnAt
        if (check != null || pagerState.settledPage == pagerIndexOf(target)) return@LaunchedEffect
        if (lastTurnAt != 0L && idle < FollowIdleMillis) return@LaunchedEffect
        if (reduced) pagerState.scrollToPage(pagerIndexOf(target)) else pagerState.animateScrollToPage(pagerIndexOf(target))
    }

    // «По памяти»: the page turns by itself to the ayah being read (not for 5 s after the person turned a page by hand).
    val readingPage = memoryPass?.currentPage
    LaunchedEffect(readingPage) {
        val target = readingPage ?: return@LaunchedEffect
        if (pagerState.settledPage == pagerIndexOf(target)) return@LaunchedEffect
        if (lastTurnAt != 0L && SystemClock.uptimeMillis() - lastTurnAt < FollowIdleMillis) return@LaunchedEffect
        if (reduced) pagerState.scrollToPage(pagerIndexOf(target)) else pagerState.animateScrollToPage(pagerIndexOf(target))
    }
    // «Текст виден»: the same turn; when the five seconds after a manual turn are not over, it waits for them and turns then.
    LaunchedEffect(followPage) {
        val target = followPage ?: return@LaunchedEffect
        while (pagerState.settledPage != pagerIndexOf(target)) {
            val idle = SystemClock.uptimeMillis() - lastTurnAt
            if (lastTurnAt != 0L && idle < FollowIdleMillis) {
                delay(FollowIdleMillis - idle + 50)
                continue
            }
            if (reduced) pagerState.scrollToPage(pagerIndexOf(target)) else pagerState.animateScrollToPage(pagerIndexOf(target))
            break
        }
    }
    // The word the voice is on, for the page that draws that ayah (the phonetic word index scaled to the words the page has).
    fun voiceWordFor(page: MushafPage): Pair<AyahKey, Int>? {
        val key = followKey ?: return null
        val at = followPage ?: return null
        if (page.number != at && page.number != at - 1) return null
        val n = viewModel.wordTexts(page)[key]?.size ?: 0
        val of = followState.ayahWords
        val index = if (n == 0 || of == 0 || n == of) followState.wordInAyah else followState.wordInAyah * n / of
        return key to (index + 1)
    }

    BackHandler(enabled = check != null) { viewModel.requestExit() }
    BackHandler(enabled = memoryOn) { stopMemory() }
    LaunchedEffect(viewModel) {
        viewModel.saved.collect { saved ->
            toaster.show(if (saved == CheckSaved.Review) hifzText.savedReview else hifzText.savedCheck, ToastKind.Success)
        }
    }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                MushafEvent.StatusFailed -> {
                    haptics.perform(HapticKind.Reject)
                    toaster.show(reader.statusError, ToastKind.Error)
                }
            }
        }
    }

    // -- Layout ---------------------------------------------------------------------------------------------------
    // The check and «По памяти» both hold the page: no paging, no taps, their own panel at the foot.
    val checkShown = check != null || memoryOn
    // Focus: the margins are away and the page takes their room; a check keeps its own panel whatever the focus is.
    val focused = !chromeVisible && !checkShown
    SystemBarsFocusEffect(hidden = focused)
    val statusInset = WindowInsets.statusBarsIgnoringVisibility.asPaddingValues().calculateTopPadding()
    val topInset = statusInset
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val playerShown = miniPlayer != null && !focused
    val fontScale = density.fontScale
    // The body of a page ends above the margin, the mini player and the check panel; it gives way to them with a spring, not a jump.
    // In «Заучивание» the panels of the check and «По памяти» live in the pane, so the page does not give them room at the foot.
    val memorizePane = viewMode == MushafViewMode.MEMORIZE
    // The open panel of the voice session; listening folded into the round mic takes no room at the foot.
    val memoryPanelShown = memoryOn && !(memoryState == MemoryRecital.State.Listening && !voiceOpen && !memorizePane)
    val followPanelShown = followState.phase != FollowSession.Phase.Idle &&
        !(followState.phase == FollowSession.Phase.Listening && !voiceOpen)
    val reserved = when {
        memoryOn -> if (memorizePane || !memoryPanelShown) 0.dp else MemoryPanelReserve
        followPanelShown -> FollowPanelReserve
        checkShown -> if (memorizePane) 0.dp else CheckPanelReserve
        playerShown -> miniPlayerHeight(fontScale) + MiniPlayerGap
        else -> 0.dp
    }
    // M5 mode "Color": the strip of the groups of the page sits above the foot; the page leaves room for it in this mode (also on a page
    // without groups, so the lines do not jump while turning pages). It gives way to the player and the panels, which use that place.
    val similarColorMode by koinInject<tj.app.quran_todo.ui.similar.SimilarColorStore>().mode.collectAsState()
    val legendRoom = similarColorMode == tj.app.quran_todo.common.similar.SimilarMarksMode.Color && !focused && reserved == 0.dp
    val bottomReserve by animateDpAsState(if (legendRoom) tj.app.quran_todo.ui.similar.LegendChipHeight else reserved, label = "mushaf-bottom-reserve")
    val appContext = androidx.compose.ui.platform.LocalContext.current.applicationContext
    val fonts = remember { PageFonts(File(appContext.cacheDir, "mushaf_palette")) }
    val layouts = remember { PageLayouts() }
    val hafs = getQuranFontFamily(ReadingFontStyle.MADINAH_MUSHAF)
    val resolver = LocalFontFamilyResolver.current

    val colors = QhTheme.colors
    // Keyboard (a tablet with a keyboard, wide windows only): ← later page, → earlier page, space plays and pauses.
    val keyFocus = remember { FocusRequester() }
    LaunchedEffect(viewMode != null, sheetAyah == null, goToOpen, viewSheetOpen) {
        if (viewMode != null && sheetAyah == null && !goToOpen && !viewSheetOpen) runCatching { keyFocus.requestFocus() }
    }
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(colors.readerBg)
            .then(
                if (viewMode == null) {
                    Modifier
                } else {
                    Modifier
                        .onPreviewKeyEvent { event ->
                            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                            when (event.keyOf) {
                                Key.DirectionLeft -> { turnPage(1); true }
                                Key.DirectionRight -> { turnPage(-1); true }
                                Key.Spacebar -> {
                                    if (!checkShown) viewModel.playPage((loads[currentPage] as? PageLoad.Ready)?.loaded?.page, selected)
                                    true
                                }
                                else -> false
                            }
                        }
                        .focusRequester(keyFocus)
                        .focusable()
                },
            ),
    ) {
        val bodyTop = if (focused) statusInset + FocusTopGap else topInset + mushafBarRowHeight(fontScale)
        val footHeight = if (focused) MushafFocusFootHeight else MushafBottomBarHeight
        val bodyBottom = navInset + footHeight + bottomReserve
        val bodyAvailable = (maxHeight - bodyTop - bodyBottom).coerceAtLeast(0.dp)

        // -- Where the page and the pane stand (wide windows only) -----------------------------------------------------
        // A vertical hinge splits the window left and right (nothing under it); a tabletop fold has the page on the top half and the
        // buttons (and the pane) on the lower half; otherwise a pane sits on the right in landscape and at the bottom in portrait.
        val sideHinge = windowLayout.hinge?.takeIf { it.vertical }
        val tableHinge = windowLayout.hinge?.takeIf { viewMode != null && windowLayout.tabletop }
        val hingeLeft = sideHinge?.let { with(density) { it.bounds.left.toDp() }.coerceIn(0.dp, maxWidth) }
        val hingeRight = sideHinge?.let { with(density) { it.bounds.right.toDp() }.coerceIn(0.dp, maxWidth) }
        val tableTop = tableHinge?.let { with(density) { it.bounds.top.toDp() }.coerceIn(0.dp, maxHeight) }
        val tableBottom = tableHinge?.let { with(density) { it.bounds.bottom.toDp() }.coerceIn(0.dp, maxHeight) }
        val hasPane = viewMode?.hasPane == true
        val sidePane = hasPane && tableHinge == null && landscape
        val bottomPane = hasPane && tableHinge == null && !landscape
        // The page area: the whole window, the left of a side pane, or one side of the hinge.
        var pageLeftInset = 0.dp
        var pageRightInset = 0.dp
        var paneWidth = 0.dp
        if (!spread && viewMode != null && tableHinge == null) {
            if (sidePane) {
                if (hingeLeft != null && hingeRight != null) {
                    pageRightInset = maxWidth - hingeLeft
                    paneWidth = maxWidth - hingeRight
                } else {
                    paneWidth = maxWidth * SidePaneShare
                    pageRightInset = paneWidth
                }
            } else if (hingeRight != null) {
                // One page beside a hinge: it takes the right side (the side of the first printed page).
                pageLeftInset = hingeRight
            }
        }
        val pageAreaWidth = maxWidth - pageLeftInset - pageRightInset
        var paneShare by rememberSaveable { mutableStateOf(0.45f) }
        val clampedShare = paneShare.coerceIn(PaneShareMin, PaneShareMax)
        val bottomPaneHeight = if (bottomPane) bodyAvailable * clampedShare else 0.dp
        // The page stops above the bottom pane, or above the hinge of a tabletop.
        val pageBottom = when {
            tableTop != null -> maxOf(bodyBottom, maxHeight - tableTop)
            else -> bodyBottom + bottomPaneHeight
        }
        val widthPx = with(density) { (if (spread) maxWidth else pageAreaWidth).toPx() }
        val bodyHeightPx = with(density) { (maxHeight - bodyTop - pageBottom).coerceAtLeast(0.dp).toPx() }
        // A page of a wide window also fits the height (15 lines at the tightest slot); «Крупно» takes the width and scrolls.
        val fitBlock = bodyHeightPx / (tj.app.quran_todo.common.mushaf.MushafLayoutRules.FULL_LINES * PageGeometry.MIN_SLOT) * PageGeometry.MAX_LINE_EM * PageGeometry.FIT_MARGIN
        val blockWidth = when {
            viewMode == MushafViewMode.LARGE ->
                (widthPx - 2 * PageGeometry.sideMarginDp(mushafCompact, mushafFullWidth) * density.density).coerceAtMost(LargeMaxBlockDp * density.density).coerceAtLeast(1f)
            viewMode != null && !spread -> minOf(PageGeometry.blockWidth(widthPx, density.density, mushafCompact, mushafFullWidth), fitBlock)
            else -> PageGeometry.blockWidth(widthPx, density.density, mushafCompact, mushafFullWidth)
        }
        val glyphSize = PageGeometry.glyphSize(blockWidth, mushafCompact)
        val slot = PageGeometry.slotHeight(bodyHeightPx, glyphSize)
        val slotState = rememberUpdatedState(slot)
        // A turned phone is another page width: the zoom goes back to 1x with it.
        LaunchedEffect(widthPx) { zoom = MushafZoom() }

        // One printed page in a place of [pageBlock] px: its own load, marks and taps (the single page and each half of a spread).
        @Composable
        fun PageOf(number: Int, pageBlock: Float, pageGlyph: Float, pageSlot: State<Float>, settledHere: Boolean) {
            LaunchedEffect(number) { viewModel.ensure(number) }
            val load = loads[number]
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(top = bodyTop, bottom = pageBottom),
            ) {
                when (load) {
                    is PageLoad.Ready -> ZoomLayer(
                        zoom = if (settledHere) zoom else MushafZoom(),
                        onZoom = { if (settledHere) zoom = it },
                        enabled = zoomOn && !spread,
                    ) { onDoubleTap -> ReadyPage(
                        loaded = load.loaded,
                        fonts = fonts,
                        layouts = layouts,
                        hafs = hafs,
                        wordTexts = viewModel::wordTexts,
                        resolver = resolver,
                        arabicNames = arabicNames,
                        textReady = load.loaded.page.number in textPages,
                        blockWidth = pageBlock,
                        glyphSize = pageGlyph,
                        slot = pageSlot,
                        bodyHeightPx = bodyHeightPx,
                        marks = remember(selected, flash, playing, check, memoryPass, memoryVeil, load.loaded.page, followKey, followState.wordInAyah, followState.ayahWords) {
                            memoryPass?.takeIf { it.covers(number) }?.let { memoryMarksFor(load.loaded.page, it, playing, memoryVeil) }
                                ?: marksFor(load.loaded.page, selected ?: flash, playing ?: followKey, check, voiceWordFor(load.loaded.page))
                        },
                        interactive = !checkShown || memoryState == MemoryRecital.State.Done,
                        copy = pages,
                        onTapAyah = { key ->
                            // The listening is over: an ayah with a mistake plays (the mic is off); nothing else answers a tap.
                            if (memoryOn) {
                                if (memoryPass?.hardAyahs?.contains(key) == true) listenOne(key)
                                return@ReadyPage
                            }
                            // A tap on an ayah marks it and opens the one sheet of the ayah (stage 3); the margins come with it.
                            selectedText = key.text
                            showChrome(true)
                            // «Страница и смыслы»: the tap marks the ayah on the page and in the pane; the sheet is the long press.
                            if (viewMode != MushafViewMode.MEANINGS) viewModel.openSheet(key)
                        },
                        onLongPressAyah = { key ->
                            if (memoryOn) return@ReadyPage
                            selectedText = key.text
                            viewModel.openSheet(key)
                        },
                        onTapBlank = {
                            if (memoryOn) return@ReadyPage
                            selectedText = null
                            showChrome(!chromeVisible)
                        },
                        onDoubleTap = onDoubleTap,
                    ) }
                    PageLoad.Missing -> PageMissing(
                        copy = pages,
                        onRetry = { viewModel.retry(number) },
                        onOpenText = { onOpenText(ReaderRouting.textFor(number)) },
                    )
                    else -> PageSkeleton()
                }
            }
        }

        // The panel of «По памяти»: at the foot of the page, or in the pane of «Заучивание».
        @Composable
        fun MemoryPanelHere(modifier: Modifier) {
            MemoryPanel(
                state = memoryState,
                pass = memoryPass,
                level = voiceLevel,
                downloadProgress = modelProgress,
                copy = voice,
                reduced = reduced,
                onStop = ::stopMemory,
                saved = memory.savedAs,
                onAgain = ::againMemory,
                onOpenSettings = {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                },
                onContinue = if (memory.nextAfter != null) ({ playerViewModel.stop(); memory.continueOn(micGranted()) }) else null,
                veil = memoryVeil,
                onVeil = { level ->
                    memoryVeil = level
                    memoryPrefs.veil = level
                },
                onHint = { memory.hint(voiceState) },
                onCollapse = if (memorizePane) null else ({ voiceOpen = false }),
                onListen = ::listenOne,
                onRepeatHard = {
                    playerViewModel.stop()
                    memory.repeatHard(voiceState, micGranted())
                },
                modifier = modifier,
            )
        }

        // A spread: the half width of a page, and where the hinge is (the pages stand either side of it, never under it).
        val hinge = windowLayout.hinge?.takeIf { it.vertical }
        val hingeGap = hinge?.widthDp() ?: 0.dp
        val leftSide = if (hinge != null) with(density) { hinge.bounds.left.toDp() }.coerceIn(0.dp, maxWidth) else (maxWidth - hingeGap) / 2
        val rightSide = (maxWidth - leftSide - hingeGap).coerceAtLeast(0.dp)
        val halfWidth = if (spread) minOf(leftSide, rightSide) else maxWidth
        // A landscape half is wide but short: the block is also capped so that the 15 lines fit the height at the tightest slot (fitBlock).
        val halfBlock = PageGeometry.blockWidth(with(density) { halfWidth.toPx() }, density.density, mushafCompact, mushafFullWidth).let { if (spread) minOf(it, fitBlock) else it }
        val halfGlyph = PageGeometry.glyphSize(halfBlock, mushafCompact)
        val halfSlot = rememberUpdatedState(PageGeometry.slotHeight(bodyHeightPx, halfGlyph))
        val layoutDirection = androidx.compose.ui.platform.LocalLayoutDirection.current

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize().absolutePadding(left = pageLeftInset, right = pageRightInset),
            // A printed mushaf is turned from the left: the next page comes in from the left.
            reverseLayout = true,
            // Paging works at 1x, and at an edge of a zoomed page; elsewhere a finger moves the page (ZoomLayer).
            userScrollEnabled = check == null && (spread || !zoom.zoomed || zoom.atHorizontalEdge(widthPx)),
            beyondViewportPageCount = 1,
            key = { it },
        ) { index ->
            if (!spread) {
                PageOf(index + 1, blockWidth, glyphSize, slotState, index == pagerState.settledPage)
            } else {
                // Printed order: the odd page on the right, the even one on the left, whatever the direction of the layout.
                androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
                    Row(Modifier.fillMaxSize()) {
                        Box(Modifier.width(leftSide).fillMaxHeight(), contentAlignment = Alignment.Center) {
                            Box(Modifier.width(halfWidth).fillMaxHeight()) {
                                androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides layoutDirection) {
                                    PageOf(index * 2 + 2, halfBlock, halfGlyph, halfSlot, false)
                                }
                            }
                        }
                        if (hingeGap > 0.dp) Spacer(Modifier.width(hingeGap))
                        Box(Modifier.width(rightSide).fillMaxHeight(), contentAlignment = Alignment.Center) {
                            Box(Modifier.width(halfWidth).fillMaxHeight()) {
                                androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides layoutDirection) {
                                    PageOf(index * 2 + 1, halfBlock, halfGlyph, halfSlot, false)
                                }
                            }
                        }
                    }
                }
            }
        }

        // The margins come and go with the gentle spring (snap with reduced motion).
        val chromeFade = QhMotion.gentle<Float>().orSnap()
        val chromeSlide = QhMotion.gentle<IntOffset>().orSnap()
        // -- The margins ------------------------------------------------------------------------------------------
        val firstAyah = MushafPages.firstAyahOf(currentPage)
        AnimatedVisibility(
            visible = chromeVisible || checkShown,
            modifier = Modifier.align(Alignment.TopCenter),
            enter = fadeIn(chromeFade) + slideInVertically(chromeSlide) { -it / 3 },
            exit = fadeOut(chromeFade) + slideOutVertically(chromeSlide) { -it / 3 },
        ) {
            val playingNow = playing != null && miniPlayer?.isPlaying == true
            MushafTopBar(
                surahName = names[firstAyah.surah].orEmpty(),
                // No page here: the one quiet page number is in the foot.
                place = mushafText.juzLabel(MushafPages.juzOf(currentPage)) + MushafCopy.Separator +
                    mushafText.hizbPattern.replace("{n}", MushafPages.hizbOf(currentPage).toString()),
                playing = playingNow,
                checking = checkShown,
                backLabel = reader.back,
                listenLabel = hifzText.listen,
                pauseLabel = hifzText.listenPause,
                checkLabel = hifzText.eyeAction,
                textLabel = reader.textSettings,
                moreLabel = reader.more,
                goTo = goToText,
                onGoTo = { goToOpen = true },
                onBack = onBack,
                onPlay = { viewModel.playPage((loads[currentPage] as? PageLoad.Ready)?.loaded?.page, selected) },
                onCheck = {
                    (loads[currentPage] as? PageLoad.Ready)?.loaded?.page?.let { page ->
                        selectedText = null
                        viewModel.startCheck(page, selected)
                    }
                },
                onText = { viewSheetOpen = true },
                zoomLabel = voice.mushafZoomSwitch,
                zoomOn = zoomOn,
                onZoomToggle = { uiPrefs.setMushafZoomOn(!zoomOn) },
                followLabel = voice.textVisible,
                followEnds = FollowScope.entries.map { scope ->
                    scope to when (scope) {
                        FollowScope.Page -> voice.memoryEndPage
                        FollowScope.Surah -> voice.memoryEndSurah
                        FollowScope.Juz -> voice.memoryEndJuz
                        FollowScope.UntilStop -> voice.untilStop
                    }
                },
                onFollow = { scope ->
                    // Exactly where the person points: the picked ayah, else the first one of the page (nothing is listened for first).
                    val from = selected ?: MushafPages.firstAyahOf(currentPage)
                    selectedText = null
                    requestFollow(from, scope, false)
                },
                locateLabel = voice.locateStart,
                onLocate = {
                    val from = selected ?: MushafPages.firstAyahOf(currentPage)
                    selectedText = null
                    requestFollow(from, FollowScope.UntilStop, true)
                },
                memoryLabel = voice.memoryMode,
                memoryEnds = listOf(
                    MemoryEnd.Page to voice.memoryEndPage,
                    MemoryEnd.Surah to voice.memoryEndSurah,
                    MemoryEnd.Juz to voice.memoryEndJuz,
                ),
                onMemory = { end ->
                    val from = selected?.takeIf { MushafPages.pageOf(it.surah, it.ayah) == currentPage }
                    selectedText = null
                    requestMemory(currentPage, from, end)
                },
                noVoiceLabel = voice.memoryNoVoice,
                viewLabel = if (viewMode != null) viewCopy.menuTitle else null,
                viewModes = remember(viewCopy, spreadFits) {
                    MushafViewMode.entries.filter { it != MushafViewMode.SPREAD || spreadFits }.map { it to viewCopy.label(it) }
                },
                viewMode = viewMode,
                onViewMode = { picked -> uiPrefs.setMushafMode(landscape, picked) },
            )
        }
        AnimatedVisibility(
            visible = chromeVisible || !checkShown,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = navInset),
            enter = fadeIn(chromeFade),
            exit = fadeOut(chromeFade),
        ) {
            // The foot sits at the very bottom, under the player and the check panel; in focus it is the page number alone, smaller.
            MushafFoot(page = currentPage, height = footHeight, solid = !focused)
        }
        if (legendRoom) {
            val legendStore = koinInject<tj.app.quran_todo.ui.similar.SimilarColorStore>()
            val legendEasy by legendStore.easyOnly.collectAsState()
            val legendColoring by remember(currentPage, legendStore) { legendStore.coloringFlow(currentPage) }.collectAsState(null)
            legendColoring?.let { found ->
                tj.app.quran_todo.ui.similar.SimilarLegendStrip(
                    coloring = found,
                    easyOnly = legendEasy,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = navInset + footHeight),
                )
            }
        }
        AnimatedVisibility(
            visible = chromeVisible && !checkShown,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = navInset + 8.dp, end = 4.dp),
            enter = fadeIn(chromeFade),
            exit = fadeOut(chromeFade),
        ) {
            MushafFocusButton(
                label = mushafText.focusAction,
                onClick = tracked("show_chrome_selected_text") {
                    selectedText = null
                    showChrome(false)
                    hintTick++
                },
            )
        }
        // UX26-J: «−» / «+» zoom the page (the twin of the pinch and the double tap); with the margins, as the focus button.
        AnimatedVisibility(
            visible = chromeVisible && !checkShown && zoomOn && !spread,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(bottom = navInset + 4.dp, start = 4.dp),
            enter = fadeIn(chromeFade),
            exit = fadeOut(chromeFade),
        ) {
            ZoomControl(
                zoom = zoom,
                zoomOutLabel = voice.zoomOut,
                zoomInLabel = voice.zoomIn,
                resetLabel = voice.zoomReset,
                onZoomOut = { zoom = zoom.stepDown(widthPx, bodyHeightPx) },
                onZoomIn = { zoom = zoom.stepUp(widthPx, bodyHeightPx) },
                onReset = { zoom = MushafZoom() },
            )
        }
        FocusHint(visible = hintShown && focused, text = mushafText.focusHint, top = statusInset + 8.dp, modifier = Modifier.align(Alignment.TopCenter))

        // The mini player of the app, as on the home screen; a tap on it brings the page of the sound.
        MiniPlayerHost(
            player = if (checkShown || focused) null else miniPlayer,
            progress = progress,
            copy = homeText,
            onOpen = {
                val target = playingPage ?: return@MiniPlayerHost
                scope.launch { if (reduced) pagerState.scrollToPage(pagerIndexOf(target)) else pagerState.animateScrollToPage(pagerIndexOf(target)) }
            },
            onToggle = playerViewModel::toggle,
            onStop = playerViewModel::stop,
            // The pill stands on the page number strip, not over it.
            bottomInset = navInset + footHeight - MiniPlayerMargin,
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        // -- "Check yourself" on the page -------------------------------------------------------------------------
        AnimatedVisibility(
            visible = check != null && check?.finished == false && !memoryOn && !memorizePane,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = navInset + 8.dp),
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
        ) {
            val shown = check
            if (shown != null) {
                CheckPanel(
                    check = shown,
                    copy = hifzText,
                    onReveal = viewModel::reveal,
                    onMark = viewModel::mark,
                    onClose = viewModel::requestExit,
                )
            }
        }

        // -- «По памяти» on the page -------------------------------------------------------------------------------
        AnimatedVisibility(
            visible = memoryPanelShown && !memorizePane,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = navInset + 8.dp),
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
        ) {
            MemoryPanelHere(Modifier)
        }

        // -- «Текст виден»: its panel, and the one floating mic of both voice sessions ----------------------------------
        AnimatedVisibility(
            visible = followPanelShown && check == null,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = navInset + 8.dp),
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
        ) {
            FollowPanel(
                state = followState,
                level = followLevel,
                downloadProgress = modelProgress,
                copy = voice,
                reduced = reduced,
                onCollapse = { voiceOpen = false },
                onStop = { follow.stop() },
                onOpenSettings = {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                },
                onAgain = { followLast?.let { (from, followScope, locate) -> beginFollow(from, followScope, locate) } },
            )
        }
        val micFolded = !voiceOpen && check == null && !memorizePane &&
            (followState.phase == FollowSession.Phase.Listening || (memoryOn && memoryState == MemoryRecital.State.Listening))
        AnimatedVisibility(
            visible = micFolded,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 8.dp, bottom = navInset + 72.dp),
            enter = fadeIn() + scaleIn(initialScale = 0.6f),
            exit = fadeOut() + scaleOut(targetScale = 0.6f),
        ) {
            VoiceMic(
                level = if (memoryOn) voiceLevel else followLevel,
                description = if (memoryOn) voice.memoryMode else followTitle(followState, voice),
                reduced = reduced,
                onOpen = { voiceOpen = true },
            )
        }

        // -- The pane of the view modes (wide windows) ---------------------------------------------------------------
        val paneTopSpace = bodyTop
        val currentLoaded = (loads[currentPage] as? PageLoad.Ready)?.loaded?.page
        val paneAyahs = currentLoaded?.ayahs.orEmpty()
        val paneWords = remember(currentLoaded, currentLoaded?.number in textPages, arabicNames) {
            currentLoaded?.let { viewModel.wordTexts(it) }.orEmpty()
        }
        @Composable
        fun PaneContent(modifier: Modifier) {
            when (viewMode) {
                MushafViewMode.MEANINGS -> MeaningsPane(
                    ayahs = paneAyahs,
                    marked = selected ?: playing,
                    onSelect = { key -> selectedText = key.text },
                    wordTexts = paneWords,
                    hafs = hafs,
                    copy = viewCopy,
                    modifier = modifier,
                )
                MushafViewMode.MEMORIZE -> Box(modifier.background(colors.readerBg)) {
                    val running = check
                    when {
                        running != null && !running.finished && !memoryOn -> CheckPanel(
                            check = running,
                            copy = hifzText,
                            onReveal = viewModel::reveal,
                            onMark = viewModel::mark,
                            onClose = viewModel::requestExit,
                            modifier = Modifier.padding(vertical = QhSpacing.x3),
                        )
                        memoryOn -> Box(Modifier.verticalScroll(rememberScrollState()).padding(vertical = QhSpacing.x3)) { MemoryPanelHere(Modifier) }
                        else -> MemorizeStart(
                            voice = voice,
                            onStart = { end ->
                                val from = selected?.takeIf { MushafPages.pageOf(it.surah, it.ayah) == currentPage }
                                selectedText = null
                                requestMemory(currentPage, from, end)
                            },
                            onNoVoice = {
                                (loads[currentPage] as? PageLoad.Ready)?.loaded?.page?.let { page ->
                                    selectedText = null
                                    viewModel.startCheck(page, selected)
                                }
                            },
                        )
                    }
                }
                else -> Unit
            }
        }
        if (sidePane && paneWidth > 0.dp) {
            Box(
                Modifier
                    .align(androidx.compose.ui.AbsoluteAlignment.TopRight)
                    .padding(top = paneTopSpace, bottom = bodyBottom)
                    .width(paneWidth)
                    .fillMaxHeight(),
            ) {
                Box(Modifier.fillMaxHeight().width(1.dp).background(colors.hairline))
                PaneContent(Modifier.fillMaxSize().padding(start = 1.dp))
            }
        }
        if (bottomPane) {
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = bodyBottom)
                    .fillMaxWidth()
                    .height(bottomPaneHeight)
                    .background(colors.readerBg),
            ) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(colors.hairline))
                PaneDivider(
                    label = viewCopy.paneSize,
                    onDrag = { delta ->
                        val shareChange = with(density) { delta.toDp() } / bodyAvailable.coerceAtLeast(1.dp)
                        paneShare = (clampedShare - shareChange).coerceIn(PaneShareMin, PaneShareMax)
                    },
                )
                PaneContent(Modifier.weight(1f).fillMaxWidth())
            }
        }
        if (tableBottom != null) {
            // Tabletop: the page is on the top half; the lower half has the audio and page buttons, and the pane when the mode has one.
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(top = tableBottom, bottom = bodyBottom)
                    .fillMaxWidth()
                    .height((maxHeight - tableBottom - bodyBottom).coerceAtLeast(0.dp))
                    .background(colors.readerBg),
            ) {
                TabletopBar(
                    playing = playing != null && miniPlayer?.isPlaying == true,
                    playLabel = hifzText.listen,
                    previousLabel = viewCopy.previousPage,
                    nextLabel = viewCopy.nextPage,
                    onPlay = { viewModel.playPage((loads[currentPage] as? PageLoad.Ready)?.loaded?.page, selected) },
                    onPrevious = { turnPage(-1) },
                    onNext = { turnPage(1) },
                )
                if (hasPane) PaneContent(Modifier.weight(1f).fillMaxWidth())
            }
        }
    }

    // -- Sheets ----------------------------------------------------------------------------------------------------
    // "Go to" from the surah name: the pager turns to the page that holds the ayah and the ayah is marked for a moment.
    if (goToOpen) {
        GoToSheet(
            surahs = remember(names, arabicNames) {
                (1..114).map { GoToSurah(number = it, name = names[it].orEmpty().ifBlank { "№ $it" }, arabic = arabicNames[it].orEmpty()) }
            },
            currentSurah = MushafPages.firstAyahOf(currentPage).surah,
            copy = goToText,
            onGoTo = { target ->
                viewModel.logGoTo(target, currentPage)
                val page = MushafPages.pageOf(target.surah, target.ayah)
                val mark = AyahKey(target.surah, target.ayah)
                selectedText = null
                flash = mark
                scope.launch {
                    if (reduced) pagerState.scrollToPage(pagerIndexOf(page)) else pagerState.animateScrollToPage(pagerIndexOf(page))
                    delay(FlashMillis)
                    if (flash == mark) flash = null
                }
            },
            onDismiss = { goToOpen = false },
        )
    }
    if (pickerOpen) {
        LaunchedEffect(Unit) { uiPrefs.markMushafPickerShown() }
        MushafFontPickerSheet(
            voice = voice,
            choice = MushafFontChoice.of(mushafEdition, mushafCompact),
            fullWidth = mushafFullWidth,
            onDone = { picked, wide ->
                uiPrefs.setMushafChoice(picked)
                uiPrefs.setMushafFullWidth(wide)
                pickerOpen = false
            },
            onDismiss = { pickerOpen = false },
        )
    }
    if (viewSheetOpen) {
        MushafViewSheet(
            copy = reading,
            zoomLabel = voice.mushafZoomSwitch,
            zoomOn = zoomOn,
            onZoomChange = uiPrefs::setMushafZoomOn,
            voice = voice,
            choice = MushafFontChoice.of(mushafEdition, mushafCompact),
            onChoice = uiPrefs::setMushafChoice,
            fullWidth = mushafFullWidth,
            onFullWidth = uiPrefs::setMushafFullWidth,
            onPick = { picked ->
                viewSheetOpen = false
                if (picked != ReaderView.PAGES) {
                    // A text view: the text reader replaces the pages on the first ayah of this page.
                    uiPrefs.setReaderView(picked, AnalyticsValues.SOURCE_MUSHAF_SWITCH)
                    onOpenText(ReaderRouting.textFor(currentPage))
                }
            },
            onOneByOne = {
                viewSheetOpen = false
                val first = MushafPages.firstAyahOf(currentPage)
                onOpenFeed(first.surah, first.ayah)
            },
            onDismiss = { viewSheetOpen = false },
        )
    }
    val key = sheetAyah
    if (key != null) {
        AyahSheet(
            surah = key.surah,
            ayah = key.ayah,
            actions = AyahSheetActions(
                onListenFrom = { s, a -> viewModel.listenFrom(AyahKey(s, a)) },
                onScrollFrom = { s, a -> onOpenFeed(s, a) },
                onOpenTafsir = { s, a -> openTafsir?.invoke(s, a) },
                onOpenSimilar = { s, a -> similarStore.openSheet(AyahKey(s, a)) },
                onCheckFromHere = { s, a ->
                    // Voice «По памяти» from this ayah to the end of the surah (the pages have the voice on Android).
                    selectedText = null
                    requestMemory(MushafPages.pageOf(s, a), AyahKey(s, a), MemoryEnd.Surah)
                },
                memoryFromHere = MemoryFromHere(
                    label = voice.memoryFromHere,
                    ends = listOf(
                        MemoryEnd.Page to voice.memoryEndPage,
                        MemoryEnd.Surah to voice.memoryEndSurah,
                        MemoryEnd.Juz to voice.memoryEndJuz,
                    ),
                    start = { s, a, end ->
                        selectedText = null
                        requestMemory(MushafPages.pageOf(s, a), AyahKey(s, a), end)
                    },
                ),
                checkFromHereLabel = voice.memoryFromHere,
                checkFromHereEvent = "ayah_memory_from_here",
            ),
            onDismiss = viewModel::closeSheet,
        )
    }

    val running = check
    if (running != null && askingToLeave && !running.finished) {
        CheckLeaveSheet(running, hifzText, onKeepGoing = viewModel::dismissExitPrompt, onLeave = viewModel::exitCheck)
    }
    // The grade follows from the answers by the rule of the lesson (RecallGrading): no sheet. It is written a moment after the last
    // answer, once the last ayah has been shown again.
    val finished = running?.finished == true
    LaunchedEffect(finished) {
        if (finished) {
            if (!reduced) delay(GradeDelayMillis)
            val done = viewModel.check.value
            if (done != null && done.finished) viewModel.finishCheck(done.suggestedGrade, done.hardAyahs)
        }
    }
}

/** `"2:3-2:9"` to its two ayahs; null when [text] is absent or not of that form. */
private fun parseMemoryRange(text: String?): Pair<AyahKey, AyahKey>? {
    val parts = text?.split('-') ?: return null
    if (parts.size != 2) return null
    val from = AyahKey.parse(parts[0]) ?: return null
    val last = AyahKey.parse(parts[1]) ?: return null
    return from to last
}

/** Landscape: the pane takes this share of the width; portrait: the share of the body is draggable between these two. */
private const val SidePaneShare = 0.4f
private const val PaneShareMin = 0.25f
private const val PaneShareMax = 0.7f

/** «Крупно»: the page is as wide as the window, but never wider than this (dp). */
private const val LargeMaxBlockDp = 900f

/** The result is written this long after the last answer. */
private const val GradeDelayMillis = 480L

/** Room the panel of «По памяти» takes at the foot of the body. */
private val MemoryPanelReserve = 190.dp
private val FollowPanelReserve = 150.dp

/**
 * The marks of «По памяти» on [page]: the ayahs of the passage hidden until read (the current one with the underlay), the words
 * already read open one by one, the wrong ones in the colour of a mistake. A mistake is placed on a word of the page only when the
 * page has as many words for the ayah as the check knows (otherwise the panel names them and the page stays plain).
 */
private fun memoryMarksFor(page: MushafPage, pass: MemoryPass, playing: AyahKey?, level: MemoryVeil): PageMarks {
    val looks = HashMap<AyahKey, AyahLook>()
    for ((key, look) in pass.looks()) {
        looks[key] = when (look) {
            MemoryLook.Open -> AyahLook.Normal
            MemoryLook.Current -> AyahLook.Hidden
            MemoryLook.Waiting -> AyahLook.Waiting
        }
    }
    val counts = page.wordLines.flatMap { it.words }.filterNot { it.isAyahEnd }.groupingBy { it.key }.eachCount()
    val flagged = buildMap {
        for ((key, wrong) in pass.flagged()) {
            if (counts[key] == wrong.second) put(key, wrong.first.map { it + 1 }.toSet())
        }
    }
    val open = pass.openWords().filterKeys { counts[it] == pass.items.firstOrNull { item -> item.key == it }?.count }
    // The words «Подсказка» opened (and that are not mistakes) show in gold, also after their ayah is open.
    val hinted = buildMap {
        for (item in pass.items) {
            val words = pass.hints(item.key)
            if (words.isNotEmpty() && counts[item.key] == item.count) put(item.key, words.map { it + 1 }.toSet())
        }
    }
    return PageMarks(
        selected = null, playing = playing, current = pass.current?.key, looks = looks, openWords = open, flagged = flagged,
        veil = true, level = level, hinted = hinted,
    )
}

/** Room the check panel takes at the foot of the body. */
private val CheckPanelReserve = 132.dp

/** The gap between the mini player and the margin under it. */
private val MiniPlayerGap = 16.dp

/**
 * What marks the ayahs of [page]: the picked ayah, the ayah that sounds, and the looks of the check when it runs on this page (the
 * ayahs it did not take are dimmed, the ones it did are hidden until their turn).
 */
private fun marksFor(page: MushafPage, picked: AyahKey?, playing: AyahKey?, check: PageCheck?, voiceWord: Pair<AyahKey, Int>? = null): PageMarks {
    val running = check?.takeIf { it.page == page.number } ?: return PageMarks(selected = picked, playing = playing, voiceWord = voiceWord)
    val looks = HashMap<AyahKey, AyahLook>()
    for (key in page.ayahs) {
        looks[key] = when (running.phaseOf(key)) {
            HifzPhase.Current -> if (running.revealed) AyahLook.Normal else AyahLook.Hidden
            HifzPhase.Upcoming -> AyahLook.Waiting
            HifzPhase.Done -> if (running.markOf(key) == AyahMark.HARD) AyahLook.Hard else AyahLook.Normal
            HifzPhase.Outside -> AyahLook.Dimmed
        }
    }
    return PageMarks(selected = null, playing = playing, current = running.current?.key, looks = looks)
}

/**
 * A page that is loaded: its layout is measured off the main thread (the glyph of every word, [PageLayout]) and drawn as soon as it is
 * ready; the pages next to the one on screen are measured in advance by the pager, so a turn finds them done. A page that does not fit
 * the body (a phone held sideways) scrolls.
 */
@Composable
private fun ReadyPage(
    loaded: LoadedPage,
    fonts: PageFonts,
    layouts: PageLayouts,
    hafs: FontFamily,
    wordTexts: (MushafPage) -> Map<AyahKey, List<String>>,
    resolver: FontFamily.Resolver,
    arabicNames: Map<Int, String>,
    /** The words of the bundled text of this page are read ([MushafViewModel.textPages]). */
    textReady: Boolean,
    blockWidth: Float,
    glyphSize: Float,
    slot: State<Float>,
    bodyHeightPx: Float,
    marks: PageMarks,
    interactive: Boolean,
    copy: tj.app.quran_todo.ui.i18n.PagesCopy,
    onTapAyah: (AyahKey) -> Unit,
    onLongPressAyah: (AyahKey) -> Unit,
    onTapBlank: () -> Unit,
    onDoubleTap: ((Offset) -> Unit)? = null,
) {
    // M5 mode "Color": the colours of this page (null in the other modes); a tap on a coloured circle opens the sheet of similar ayahs.
    val colorStore = koinInject<tj.app.quran_todo.ui.similar.SimilarColorStore>()
    val coloring by remember(loaded.page.number, colorStore) { colorStore.coloringFlow(loaded.page.number) }.collectAsState(null)
    val similarCopy = tj.app.quran_todo.ui.i18n.rememberSimilarCopy()
    // Until the text of the page is read it would be drawn in the glyphs of its own font: wait (the skeleton) instead.
    if (!textReady) {
        // Nothing for the first 300 ms (the rule of waiting), then the skeleton.
        tj.app.quran_todo.ui.components.LoadingGateBox(loading = true, modifier = Modifier.fillMaxSize(), skeleton = { PageSkeleton() }) {}
        return
    }
    val density = LocalDensity.current
    // The digits of the ayah-end circle are those of the number ring of the list.
    val markerStyle = QhTheme.type.label.tabular().copy(fontWeight = FontWeight.Bold)
    // A colour font (the tajweed one) in the palette of the theme: its file is a copy whose first palette is the chosen one.
    val palette = loaded.edition.palette(QhTheme.colors.isDark)
    val fontFile = remember(loaded.font, palette) { fonts.fileFor(loaded.font, palette) }
    val family = remember(loaded.page.number, fontFile) { fonts.familyFor(loaded.page.number, fontFile) }
    // A page that comes back (the pager lets go of the pages away from the one on screen) finds its measured layout again.
    // The words of the bundled text, for a page in the reading font (empty while the text is loading: the page then shows the skeleton).
    // The page is printed: the glyphs of its own KFGQPC font, as on paper (owner 2026-12-03: the reading font left wide gaps on the
    // mushaf lines and small letters; the font of the settings is for the list reader only). The bundled text only feeds the
    // first-letter veil of «По памяти», drawn in the Madinah face.
    val texts = remember(loaded.page, arabicNames) { wordTexts(loaded.page) }
    val layoutKey = PageLayouts.Key(
        loaded.page.number, blockWidth, glyphSize, System.identityHashCode(arabicNames), fontFile.path,
    )
    val layout by produceState<PageLayout?>(layouts.get(layoutKey), layoutKey, family) {
        val known = layouts.get(layoutKey)
        if (known != null) {
            value = known
            return@produceState
        }
        // Another width (the phone was turned) cannot be drawn with the old measures; new names only change the headers, so the page
        // stays on screen until they are laid out.
        if (value?.let { it.blockWidth != blockWidth || it.glyphSize != glyphSize } == true) value = null
        value = try {
            withContext(Dispatchers.Default) {
                buildPageLayout(
                    loaded.page, family, hafs, glyphSize, blockWidth, { arabicNames[it].orEmpty() }, density, resolver,
                    // The Madinah face draws the round zero (U+06DF) as a dotted circle: it takes the sukun in its place, as the iOS page does.
                    wordText = { word -> texts[word.key]?.getOrNull(word.position - 1)?.let { displayQuranText(it, ReadingFontStyle.MADINAH_MUSHAF) } },
                    markerStyle = markerStyle,
                )
            }.also { layouts.put(layoutKey, it) }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            // A font that cannot be read: the page stays quiet (the switch to the text is in the top bar) and the cause is reported.
            AppTelemetry.logError(e, context = "mushaf_page_layout_failed")
            null
        }
    }
    val ready = layout
    // Until the bundled text is there the page would be drawn in the glyphs of its own font: wait (the skeleton) instead.
    if (ready == null || arabicNames.isEmpty()) {
        PageSkeleton()
        return
    }
    val scroll = rememberScrollState()
    val lineCount = ready.page.lineCount
    // A body shorter than the lines need (a phone held sideways) scrolls.
    val contentHeight = maxOf(bodyHeightPx, slot.value * lineCount)
    val pageOf = copy.pageOf(loaded.page.number)
    // TalkBack: the coloured ayahs of the page (the circles are drawn on the canvas) are said after the page.
    val description = remember(pageOf, coloring) {
        val colored = coloring?.byAyah?.takeIf { it.isNotEmpty() }
        if (colored == null) pageOf else pageOf + ". " + colored.entries.joinToString(". ") { (key, color) -> similarCopy.a11yAyah(key.ayah, color.number) }
    }
    Box(
        Modifier
            .fillMaxSize()
            .verticalScroll(scroll),
    ) {
        PageBody(
            layout = ready,
            colored = loaded.edition.colored,
            marks = marks,
            slot = slot,
            modifier = Modifier
                .fillMaxWidth()
                .height(with(density) { contentHeight.toDp() })
                .semantics { contentDescription = description },
            interactive = interactive,
            onTapAyah = onTapAyah,
            onLongPressAyah = onLongPressAyah,
            onTapBlank = onTapBlank,
            onDoubleTap = onDoubleTap,
            coloring = coloring,
            onTapColor = { key -> colorStore.openFromColor(key, tj.app.quran_todo.ui.similar.ColorSource.Badge) },
        )
    }
}

/**
 * The last few fonts of pages as `FontFamily` objects, so turning back to a page does not make its family again. The copies of a
 * colour font in another palette ([fileFor]) are kept in [paletteDir], the last [paletteFiles] of them.
 */
internal class PageFonts(private val paletteDir: File? = null, private val limit: Int = 6, private val paletteFiles: Int = 24) {
    private val families = LinkedHashMap<Int, Pair<String, FontFamily>>()

    /**
     * The file that draws [font] in [palette]: the file itself for palette 0, else a copy made once ([MushafFontPalette.select]; the
     * glyphs are untouched). The file itself when the copy cannot be made (the page is then drawn in the light colours).
     */
    @Synchronized
    fun fileFor(font: File, palette: Int): File {
        val dir = paletteDir
        if (palette == 0 || dir == null) return font
        val copy = File(dir, "${font.nameWithoutExtension}_pal$palette.ttf")
        if (copy.isFile && copy.lastModified() >= font.lastModified()) {
            copy.setLastModified(System.currentTimeMillis())
            return copy
        }
        return try {
            val bytes = tj.app.quran_todo.common.mushaf.MushafFontPalette.select(font.readBytes(), palette) ?: return font
            dir.mkdirs()
            val part = File(dir, copy.name + ".part")
            part.writeBytes(bytes)
            copy.delete()
            if (!part.renameTo(copy)) return font
            dir.listFiles { f -> f.isFile && f.name.endsWith(".ttf") }?.sortedByDescending { it.lastModified() }
                ?.drop(paletteFiles)?.forEach { it.delete() }
            copy
        } catch (_: Exception) {
            font
        }
    }

    @Synchronized
    fun familyFor(page: Int, file: File): FontFamily {
        val known = families.remove(page)
        val family = if (known != null && known.first == file.path) known.second else FontFamily(androidx.compose.ui.text.font.Font(file))
        families[page] = file.path to family
        while (families.size > limit) families.remove(families.keys.first())
        return family
    }
}

/** The last few measured pages ([PageLayout]), so a page that the pager had let go of is not measured again when it comes back. */
internal class PageLayouts(private val limit: Int = 5) {
    internal data class Key(
        val page: Int,
        val blockWidth: Float,
        val glyphSize: Float,
        val names: Int,
        val font: String,
        /** The reading font the words are drawn in, or null for the glyphs of the page font. */
        val textFont: String? = null,
    )

    private val map = LinkedHashMap<Key, PageLayout>()

    @Synchronized
    fun get(key: Key): PageLayout? {
        val found = map.remove(key) ?: return null
        map[key] = found
        return found
    }

    @Synchronized
    fun put(key: Key, layout: PageLayout) {
        map.remove(key)
        map[key] = layout
        while (map.size > limit) map.remove(map.keys.first())
    }
}
