package tj.app.quran_todo.ui.reader

import tj.app.quran_todo.common.analytics.tracked
import tj.app.quran_todo.ui.i18n.rememberAudioCopy
import tj.app.quran_todo.ui.playback.BackgroundSoundCard
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import tj.app.quran_todo.common.analytics.AnalyticsValues
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import tj.app.quran_todo.common.analytics.AppTelemetry
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.core.parameter.parametersOf
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.common.theme.LocalReadingFontStyle
import tj.app.quran_todo.common.settings.LocalAppSettings
import tj.app.quran_todo.common.utils.getQuranFontFamily
import tj.app.quran_todo.data.database.entity.quran.AyahEntity
import tj.app.quran_todo.data.database.entity.quran.SurahWithAyahs
import tj.app.quran_todo.data.database.entity.todo.AyahTodoStatus
import tj.app.quran_todo.data.database.entity.todo.SurahTodoStatus
import tj.app.quran_todo.ui.common.SurahNames
import tj.app.quran_todo.ui.components.AyahSkeleton
import tj.app.quran_todo.ui.components.LoadingGateBox
import tj.app.quran_todo.ui.states.StateKind
import tj.app.quran_todo.ui.states.StateScreen
import tj.app.quran_todo.ui.states.StateView
import tj.app.quran_todo.ui.components.LocalToaster
import tj.app.quran_todo.ui.components.QhIconButton
import tj.app.quran_todo.ui.components.Skeleton
import tj.app.quran_todo.ui.components.ToastKind
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.hifz.HifzMode
import tj.app.quran_todo.ui.hifz.HifzOverlays
import tj.app.quran_todo.ui.hifz.HifzTopBar
import tj.app.quran_todo.ui.hifz.rememberHifzMode
import tj.app.quran_todo.ui.haptics.LocalHaptics
import tj.app.quran_todo.ui.i18n.MushafCopy
import tj.app.quran_todo.ui.i18n.ReaderCopy
import tj.app.quran_todo.ui.i18n.mushafCopy
import tj.app.quran_todo.ui.i18n.pagesCopy
import tj.app.quran_todo.ui.i18n.readerCopy
import tj.app.quran_todo.ui.i18n.rememberAyahActionsCopy
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.navigation.Dest
import tj.app.quran_todo.ui.navigation.ReaderRouting
import tj.app.quran_todo.ui.navigation.Origin
import tj.app.quran_todo.ui.reader.components.AppearanceSheet
import tj.app.quran_todo.ui.i18n.rememberReaderVoiceCopy
import tj.app.quran_todo.ui.reader.components.GoToSheet
import tj.app.quran_todo.ui.reader.components.GoToSurah
import tj.app.quran_todo.ui.i18n.rememberGoToCopy
import tj.app.quran_todo.ui.playback.WordFollow
import tj.app.quran_todo.ui.reader.components.AyahRow
import tj.app.quran_todo.ui.reader.components.TranslationOfferLine
import tj.app.quran_todo.ui.components.hints.InlineHint
import tj.app.quran_todo.ui.i18n.rememberTajweedCopy
import tj.app.quran_todo.ui.reader.components.AyahRowModel
import tj.app.quran_todo.ui.ayah.AyahSheet
import tj.app.quran_todo.ui.feed.QuranCardKeys
import tj.app.quran_todo.ui.motion.SharedResize
import tj.app.quran_todo.ui.motion.sharedBoundsKey
import tj.app.quran_todo.ui.ayah.AyahSheetActions
import tj.app.quran_todo.ui.player.ListenDock
import tj.app.quran_todo.ui.bookmarks.BookmarkStore
import tj.app.quran_todo.ui.i18n.rememberReadingCopy
import tj.app.quran_todo.ui.navigation.LocalTafsirOpener
import tj.app.quran_todo.ui.similar.SimilarStore
import tj.app.quran_todo.ui.similar.SimilarStudyStore
import tj.app.quran_todo.ui.similar.StudySource
import tj.app.quran_todo.ui.i18n.rememberSimilarCopy
import tj.app.quran_todo.common.mushaf.AyahKey
import tj.app.quran_todo.ui.reader.components.BackToPageChip
import tj.app.quran_todo.ui.reader.components.ReaderMenu
import tj.app.quran_todo.ui.reader.components.SurahScrubberBar
import tj.app.quran_todo.ui.reader.components.rememberTouchExploration
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.mutableFloatStateOf
import tj.app.quran_todo.ui.reader.components.JumpToCurrentPill
import tj.app.quran_todo.ui.reader.components.KeepScreenOnEffect
import tj.app.quran_todo.ui.reader.components.NextSurahCard
import tj.app.quran_todo.ui.reader.components.PlayingElsewhereChip
import tj.app.quran_todo.ui.reader.components.QuranFinishedCard
import tj.app.quran_todo.ui.reader.components.ReaderEnterState
import tj.app.quran_todo.ui.reader.components.ReaderHeader
import tj.app.quran_todo.ui.reader.components.ReaderHeaderData
import tj.app.quran_todo.ui.reader.components.ReaderTopBar
import tj.app.quran_todo.ui.reader.components.ReaderTopBarRowHeight
import tj.app.quran_todo.ui.reader.components.SurahSheet
import tj.app.quran_todo.ui.reader.components.SurahSheetPage
import tj.app.quran_todo.ui.reader.components.label
import tj.app.quran_todo.ui.reader.components.rangePositionOf
import tj.app.quran_todo.ui.reader.components.readerEnter
import tj.app.quran_todo.ui.reader.components.rememberReaderEnter
import tj.app.quran_todo.ui.state.ReaderLayout
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme
import tj.app.quran_todo.ui.theme.rememberArabicSize

/** Items before the first ayah in the list: the header. */
private const val HeaderItems = 1

/** The room at the foot of the list for «Слушать с аята N» (or the mini player in its place). */
private val ListenReserve = 72.dp

/** The playing ayah is kept at this fraction of the visible list height. */
private const val FollowFraction = 0.3f

/**
 * The reader: the surah as a list (header with the cartouche, Bismillah, ayahs, the next surah), a compact
 * top bar that takes over when the header scrolls away and the player dock. Audio belongs to the shared
 * [tj.app.quran_todo.ui.playback.PlaybackController], so leaving the screen never interrupts it.
 */
@OptIn(KoinExperimentalAPI::class)
@Composable
fun ReaderScreen(
    route: Dest.Reader,
    onBack: () -> Unit,
    onOpenReader: (Dest.Reader) -> Unit,
    /** "Go to" another surah: the reader of that surah replaces this one (no new back-stack entry). */
    onReplaceReader: (Dest.Reader) -> Unit = onOpenReader,
    /** The switch "Text / Pages" (F3a): opens the page of the ayah on top (surah, ayah) in place of the reader. */
    onOpenPages: (surah: Int, ayah: Int) -> Unit = { _, _ -> },
    /** UX26-J: «Текст и шрифт…» in the «Aa» sheet opens `Dest.TextSize`. */
    onOpenTextSize: () -> Unit = {},
    /** UX26-J: «Смыслы с этого места / аята» opens `Dest.Feed(surah, ayah)`. */
    onOpenFeed: (surah: Int, ayah: Int) -> Unit = { _, _ -> },
) {
    val viewModel = koinViewModel<ReaderViewModel>(parameters = { parametersOf(route) })
    val language = LocalAppLanguage.current
    val copy = remember(language) { readerCopy(language) }
    val uiPrefs = koinInject<UiPrefs>()
    val surah by viewModel.surah.collectAsState()

    LaunchedEffect(language, viewModel) { viewModel.onLanguage(language) }
    // Settings may have changed the player preferences, and another reader may have replaced the shared
    // translations while this one was behind it.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onScreenResumed()
        viewModel.reloadPrefs()
        viewModel.ensureTranslations()
    }
    // The time on screen (reader_closed) counts only while the screen is resumed: not under another screen, not in the background.
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { viewModel.onScreenPaused() }
    DisposableEffect(viewModel) {
        onDispose { viewModel.flushReadingPosition() }
    }

    val keepScreenOnPref by uiPrefs.keepScreenOn.collectAsState()
    val anythingPlaying by viewModel.anythingPlaying.collectAsState()
    KeepScreenOnEffect(enabled = keepScreenOnPref || anythingPlaying)

    val loaded = surah
    if (loaded == null) {
        val failed by viewModel.loadFailed.collectAsState()
        ReaderLoading(copy = copy, failed = failed, onRetry = viewModel::retryLoading, onBack = onBack)
    } else {
        ReaderContent(
            viewModel = viewModel,
            surah = loaded,
            route = route,
            copy = copy,
            onBack = onBack,
            onOpenReader = onOpenReader,
            onReplaceReader = onReplaceReader,
            onOpenTextSize = onOpenTextSize,
            onOpenFeed = onOpenFeed,
            // The choice «Страницы» of «Aa» is remembered by the view (`setView`), so the entrances of the app open the pages from now on.
            onOpenPages = onOpenPages,
        )
    }
}

/** What is open on top of the reader. */
private sealed interface ReaderSheet {
    data class Surah(val page: SurahSheetPage) : ReaderSheet
    data class Ayah(val index: Int) : ReaderSheet
    data object Appearance : ReaderSheet
    data object GoTo : ReaderSheet
}

@Composable
private fun ReaderLoading(copy: ReaderCopy, failed: Boolean, onRetry: () -> Unit, onBack: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(QhTheme.colors.readerBg)
            .statusBarsPadding(),
    ) {
        QhIconButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = copy.back,
            onClick = tracked("reader_loading_back", onBack),
            filled = false,
            modifier = Modifier.padding(start = 4.dp),
        )
        if (failed) {
            // A reading error gets a symbol, never a drawing.
            StateView(
                StateScreen.GENERAL,
                StateKind.ERROR,
                modifier = Modifier.padding(top = QhSpacing.x12),
                title = copy.notLoaded,
            ) { onRetry() }
        } else {
            // Ayahs on paper after 300 ms, "Loading..." after 5 s; still under reduced motion.
            LoadingGateBox(loading = true, modifier = Modifier.padding(top = QhSpacing.x6), skeleton = { AyahSkeleton(lines = 5) }) {}
        }
    }
}

@Composable
@OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)
private fun ReaderContent(
    viewModel: ReaderViewModel,
    surah: SurahWithAyahs,
    route: Dest.Reader,
    copy: ReaderCopy,
    onBack: () -> Unit,
    onOpenReader: (Dest.Reader) -> Unit,
    onReplaceReader: (Dest.Reader) -> Unit,
    onOpenPages: (surah: Int, ayah: Int) -> Unit,
    onOpenTextSize: () -> Unit,
    onOpenFeed: (surah: Int, ayah: Int) -> Unit,
) {
    val uiPrefs = koinInject<UiPrefs>()
    val voice = rememberReaderVoiceCopy()
    val colors = QhTheme.colors
    val density = LocalDensity.current
    val settings = LocalAppSettings.current
    val toaster = LocalToaster.current
    val haptics = LocalHaptics.current
    val reduced = LocalReducedMotion.current
    val scope = rememberCoroutineScope()
    val reading = rememberReadingCopy()
    val view by viewModel.view.collectAsState()
    val revealed by viewModel.revealedArabic.collectAsState()
    val bookmarkStore = koinInject<BookmarkStore>()
    val similarStore = koinInject<SimilarStore>()
    // M4: the menu item "Similar in this surah" only when the surah has groups of its own (the index is read).
    val similarStudyStore = koinInject<SimilarStudyStore>()
    val similarIndexReady by similarStudyStore.indexReady.collectAsState()
    val similarLanguage = LocalAppLanguage.current
    val similarStudyCopy = rememberSimilarCopy()
    val openTafsir = LocalTafsirOpener.current
    val bookmarks by bookmarkStore.bookmarks.collectAsState()
    val touchExploration = rememberTouchExploration()

    val ayahs = surah.ayahs
    val total = ayahs.size
    val surahNumber = surah.surah.number

    val prefs by viewModel.prefs.collectAsState()
    val practice by viewModel.practice.collectAsState()
    val player by viewModel.player.collectAsState()
    val status by viewModel.surahStatus.collectAsState()
    val chapterNames by viewModel.chapterNames.collectAsState()
    val russianNames by viewModel.russianNames.collectAsState()
    val language = LocalAppLanguage.current
    val statuses by viewModel.ayahStatuses.collectAsState()
    val notes by viewModel.notes.collectAsState()
    val weak by viewModel.weakAyahs.collectAsState()
    val coverage by viewModel.coverage.collectAsState()
    val translations by viewModel.translations.collectAsState()
    val footnotes by viewModel.footnotes.collectAsState()
    val translationMissing by viewModel.translationMissing.collectAsState()

    // -- Text ------------------------------------------------------------------------------------------
    val quranFamily = getQuranFontFamily()
    val fontSize = settings.readingFontSize
    val type = QhTheme.type
    val readingFace = LocalReadingFontStyle.current
    val arabicStyle = remember(type, quranFamily, fontSize, readingFace) {
        // UX26-J: the line height is the one measured for this face (1.9 to 2.6 times the size), the same numbers as iOS.
        type.quranBody(quranFamily, fontSize.sp).copy(
            lineHeight = (fontSize * ReadingLineHeights.factor(readingFace)).sp,
            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
        )
    }
    val headerStyle = remember(type, quranFamily) { type.quranHeader(quranFamily, 34.sp) }
    val nextNameStyle = remember(type, quranFamily) { type.quranInline(quranFamily, 22.sp) }
    // The size of the translation (13..26 sp, 16 is the old fixed body style); the line height keeps the 24/16 ratio of that style.
    val translationSize by uiPrefs.translationTextSize.collectAsState()
    val translationStyle = remember(type, translationSize) {
        type.body.copy(fontSize = translationSize.sp, lineHeight = (translationSize * 1.5f).sp)
    }

    val goToText = rememberGoToCopy()
    val goToSurahs = remember(chapterNames, russianNames, language) {
        (1..114).map { number ->
            val chapter = chapterNames[number]
            GoToSurah(
                number = number,
                name = SurahNames.displayName(
                    language = language,
                    russianName = russianNames[number],
                    transliteration = chapter?.transliteration,
                    fallback = "№ $number",
                ),
                alternatives = listOfNotNull(chapter?.transliteration, chapter?.translated).filter { it.isNotBlank() },
                arabic = chapter?.arabic.orEmpty(),
            )
        }
    }

    val names = chapterNames[surahNumber]
    val title = SurahNames.displayName(
        language = language,
        russianName = russianNames[surahNumber],
        transliteration = names?.transliteration,
        fallback = surah.surah.englishName,
    )
    val meaning = names?.translated ?: surah.surah.englishNameTranslation
    val arabicName = names?.arabic ?: surah.surah.name
    // Audio already playing here: the list follows the ayah at once and carries the header away, so the
    // header must not be a shared-element target (the origin card would chase it off the screen).
    val headerShares = remember { !(player.active && (player.isPlaying || player.isPreparing)) }
    val headerData = remember(surahNumber, route.origin, arabicName, total) {
        ReaderHeaderData(
            surahNumber = surahNumber,
            origin = route.origin,
            arabicName = arabicName,
            showBismillah = hasBismillahLine(surahNumber),
            sharesElements = headerShares,
        )
    }

    // -- List and scrolling ------------------------------------------------------------------------------
    val initialIndex = viewModel.initialAyahIndex
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = if (initialIndex > 0) initialIndex + HeaderItems else 0,
    )
    val enter = rememberReaderEnter()

    // The ayah "Go to" has just brought up counts as the one being read until the person drags the list (a short ayah may end above the
    // reading line, and then the next one would be counted).
    var goToPinned by remember { mutableStateOf<Int?>(null) }
    // The index of the ayah being read (ReadingLine.kt); see ReaderViewModel.NotMeasured and HeaderOnTop for the other values.
    val firstVisibleAyah = remember(listState, total) {
        derivedStateOf {
            goToPinned?.let { return@derivedStateOf it }
            val info = listState.layoutInfo
            ayahOnReadingLine(
                items = info.visibleItemsInfo.map { ListItemSpan(it.index, it.offset, it.size) },
                visibleHeight = info.viewportSize.height - info.beforeContentPadding - info.afterContentPadding,
                atEnd = !listState.canScrollForward && listState.canScrollBackward,
                total = total,
            )
        }
    }
    val ayahNumber = remember(firstVisibleAyah) { derivedStateOf { firstVisibleAyah.value.coerceAtLeast(0) + 1 } }
    // The mushaf marks (D1) were worked out once when the surah arrived..
    val mushaf = remember(language) { mushafCopy(language) }
    val pagesText = remember(language) { pagesCopy(language) }
    val marks = viewModel.marks
    LaunchedEffect(listState, viewModel) {
        snapshotFlow { firstVisibleAyah.value }
            .distinctUntilChanged()
            .collect { index -> viewModel.onVisibleAyah(index) }
    }
    LaunchedEffect(viewModel) { viewModel.onOpened() }

    // Following the playing ayah: paused as soon as the person drags the list themselves.
    var following by remember { mutableStateOf(true) }
    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start) {
                following = false
                goToPinned = null
            }
        }
    }
    LaunchedEffect(following) { if (following) goToPinned = null }
    val playingHere = player.active && (player.isPlaying || player.isPreparing)
    val followTarget = if (following && playingHere) player.index else null
    LaunchedEffect(followTarget) {
        val target = followTarget ?: return@LaunchedEffect
        goToPinned = null
        listState.bringAyahTo(target + HeaderItems, fraction = FollowFraction, animate = !reduced, onlyIfHidden = false)
    }
    // Previous/next while nothing plays moves the picked ayah: make sure it can be seen.
    LaunchedEffect(player.index, player.selected, player.active) {
        if (!player.active && player.selected) {
            listState.bringAyahTo(player.index + HeaderItems, fraction = FollowFraction, animate = !reduced, onlyIfHidden = true)
        }
    }
    val currentItem by rememberUpdatedState(player.index + HeaderItems)
    val trackingPlayback by rememberUpdatedState(playingHere)
    val followingNow by rememberUpdatedState(following)
    val showJumpPill by remember(listState) {
        derivedStateOf {
            !followingNow && trackingPlayback &&
                listState.layoutInfo.visibleItemsInfo.none { it.index == currentItem }
        }
    }
    val pillPointsUp by remember(listState) { derivedStateOf { listState.firstVisibleItemIndex > currentItem } }

    // The ayah a search result or "continue" pointed at is marked for a moment.
    var flashIndex by rememberSaveable { mutableStateOf(viewModel.initialFlashIndex) }
    LaunchedEffect(Unit) {
        if (flashIndex != null) {
            delay(1_500)
            flashIndex = null
        }
    }

    // -- Sheets, events ------------------------------------------------------------------------------------
    var celebration by remember { mutableIntStateOf(0) }
    val latestTitle by rememberUpdatedState(title)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                ReaderEvent.SurahLearned -> {
                    celebration++
                    toaster.show(copy.learnedToast(latestTitle), ToastKind.Success)
                }
                ReaderEvent.StatusFailed -> {
                    haptics.perform(HapticKind.Reject)
                    toaster.show(copy.statusError, ToastKind.Error)
                }
            }
        }
    }
    LaunchedEffect(player.hasError) {
        if (player.hasError) haptics.perform(HapticKind.Reject)
    }

    // -- Layout ----------------------------------------------------------------------------------------------
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // The room the button «Слушать с аята N» (or the mini player in its place) takes at the foot.
    // Tabletop (the fold bent with the hinge across): the text ends at the hinge, the dock and the player have the bottom half.
    val windowLayout = tj.app.quran_todo.ui.adaptive.LocalWindowLayout.current
    val tabletopHinge = windowLayout.hinge?.takeIf { windowLayout.tabletop }
    val bottomHalf = tabletopHinge?.let { windowLayout.height - with(LocalDensity.current) { it.bounds.top.toDp() } }
    val dockVisibleHeight = bottomHalf ?: (ListenReserve + navInset)
    val learnedFraction = remember(statuses, total) {
        statuses.values.count { it == AyahTodoStatus.LEARNED }.toFloat() / total.coerceAtLeast(1)
    }

    var goToJob by remember { mutableStateOf<Job?>(null) }
    fun scrollToAyah(index: Int) {
        goToPinned = index
        goToJob?.cancel()
        // Above the reading line (ReadingLine.kt), so the ayah that was asked for is the one that is counted and saved.
        // The pin is released by the first scroll after the go-to animation ends (drag, TalkBack, keyboard, following).
        goToJob = scope.launch {
            listState.bringAyahTo(index + HeaderItems, fraction = GoToFraction, animate = !reduced, onlyIfHidden = false)
            snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }.drop(1).first()
            goToPinned = null
        }
    }

    // The memorize mode (ui/hifz) owns all of its logic; the reader hands it the list and gives it its hooks.
    val hifz = rememberHifzMode(
        route = route,
        surah = surah,
        surahName = title,
        listState = listState,
        headerItems = HeaderItems,
        bringToFocus = { ayahIndex ->
            goToPinned = null
            listState.bringAyahTo(ayahIndex + HeaderItems, fraction = FollowFraction, animate = !reduced, onlyIfHidden = false)
        },
        startIndex = { player.highlightIndex(prefs.highlightPlayingAyah) ?: firstVisibleAyah.value.coerceAtLeast(0) },
        rangeEndIndex = { if (practice.rangeEnabled) practice.endAyah - 1 else null },
    )

    // The header goes away while the person reads down and comes back when they read up, at the start of the surah, on a tap on the
    // text and always under TalkBack, reduced motion, a sheet or the recall mode (the rules are `HeaderAutoHide`).
    var headerVisible by remember { mutableStateOf(true) }
    var sheet by remember { mutableStateOf<ReaderSheet?>(null) }
    var menuOpen by remember { mutableStateOf(false) }
    val headerLocked by rememberUpdatedState(touchExploration || reduced || sheet != null || hifz.active)
    val densityValue by rememberUpdatedState(density.density)
    val headerScroll = remember(listState) {
        object : NestedScrollConnection {
            private var accumulated = 0f
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val dy = -available.y
                if (dy != 0f) {
                    if ((dy > 0f) != (accumulated > 0f)) accumulated = 0f
                    accumulated += dy
                    val next = HeaderAutoHide.next(
                        visible = headerVisible,
                        accumulatedDy = accumulated / densityValue,
                        atTop = listState.firstVisibleItemIndex == 0,
                        locked = headerLocked,
                    )
                    if (next != headerVisible) headerVisible = next
                }
                return Offset.Zero
            }
        }
    }
    LaunchedEffect(headerLocked) { if (headerLocked) headerVisible = true }

    // The jump of the scrubber (or «Перейти») leaves a chip that takes the person back; it goes by itself.
    var jumpBack by remember { mutableStateOf<JumpBack?>(null) }
    var scrubJob by remember { mutableStateOf<Job?>(null) }

    // U22: the question about the translation, once; with the translation already on there is nothing to ask.
    val offerAnswered by uiPrefs.translationOfferAnswered.collectAsState()
    LaunchedEffect(prefs.showTranslation, offerAnswered) {
        if (prefs.showTranslation && !offerAnswered) uiPrefs.setTranslationOfferAnswered(true)
    }

    Box(
        Modifier
            .fillMaxSize()
            // The card «Читать» of the Quran tab zooms into the reader (no-op under reduced motion).
            .sharedBoundsKey(QuranCardKeys.Read, SharedResize.Remeasure)
            .background(colors.readerBg)
            .nestedScroll(headerScroll),
    ) {
        ReaderList(
            listState = listState,
            surah = surah,
            contentPadding = PaddingValues(
                top = topInset + ReaderTopBarRowHeight + 2.dp,
                bottom = dockVisibleHeight + QhSpacing.x8,
            ),
            headerData = headerData,
            celebration = celebration,
            status = status,
            learnedFraction = learnedFraction,
            headerStyle = headerStyle,
            arabicStyle = arabicStyle,
            translationStyle = translationStyle,
            nextNameStyle = nextNameStyle,
            copy = copy,
            enter = enter,
            statuses = statuses,
            notes = notes.keys,
            weak = weak,
            translations = if (view.showsTranslation) translations else emptyMap(),
            footnotes = footnotes,
            translationMissing = translationMissing,
            onRetryTranslation = viewModel::retryTranslation,
            markedIndex = if (hifz.active) hifz.currentIndex else player.highlightIndex(prefs.highlightPlayingAyah),
            hifz = hifz,
            flashIndex = flashIndex,
            marks = marks,
            mushaf = mushaf,
            passage = if (practice.rangeEnabled) (practice.startAyah - 1)..(practice.endAyah - 1) else null,
            nextSurah = if (surahNumber < 114) viewModel.nextSurahDisplay(surahNumber + 1, language, chapterNames, russianNames) else null,
            // A tap on an ayah opens the one sheet of the ayah; a tap on the text also brings the header back.
            onSelect = { index ->
                following = true
                headerVisible = true
                sheet = ReaderSheet.Ayah(index)
            },
            view = view,
            revealedArabic = revealed,
            tapToShowArabic = reading.tapToShowArabic,
            onToggleArabic = { index ->
                headerVisible = true
                viewModel.toggleArabic(index)
            },
            offerTranslation = !prefs.showTranslation && !offerAnswered && !view.showsTranslation,
            onOfferAnswer = { yes ->
                AppTelemetry.logEvent("translation_offer_answer", mapOf("answer" to if (yes) "yes" else "no"))
                uiPrefs.setTranslationOfferAnswered(true)
                if (yes) viewModel.setShowTranslation(true)
            },
            followIndex = if (hifz.active) null else player.followIndex,
            followPlaying = player.active && player.isPlaying,
            onWordTap = { index, startMs ->
                following = true
                viewModel.onWordTap(index, startMs)
            },
            onMore = { index -> sheet = ReaderSheet.Ayah(index) },
            onOpenNext = { onOpenReader(Dest.Reader(surah = surahNumber + 1, origin = Origin.NEXT, withTranslation = viewModel.carriesTranslation)) },
            onStartOver = { onOpenReader(Dest.Reader(surah = 1, origin = Origin.NEXT, withTranslation = viewModel.carriesTranslation)) },
        )

        AnimatedVisibility(
            visible = headerVisible,
            modifier = Modifier.align(Alignment.TopCenter),
            enter = if (reduced) fadeIn(tween(150)) else fadeIn(tween(160)) + slideInVertically(tween(220)) { -it },
            exit = if (reduced) fadeOut(tween(150)) else fadeOut(tween(140)) + slideOutVertically(tween(200)) { -it },
        ) {
            ReaderTopBar(
                surahName = title,
                copy = copy,
                goTo = goToText,
                onBack = onBack,
                onTextSettings = { sheet = ReaderSheet.Appearance },
                onMore = { menuOpen = true },
                onGoTo = { sheet = ReaderSheet.GoTo },
                moreMenu = {
                    ReaderMenu(
                        expanded = menuOpen,
                        copy = reading,
                        bookmarked = bookmarks.any { it.surah == surahNumber && it.ayah == ayahNumber.value },
                        onDismiss = { menuOpen = false },
                        onGoTo = { sheet = ReaderSheet.GoTo },
                        onCheck = hifz::start,
                        onSurahTafsir = { openTafsir?.invoke(surahNumber, ayahNumber.value) },
                        onBookmark = {
                            // «Успех» only when the ribbon is set; taking it off is silent.
                            if (bookmarkStore.toggle(surahNumber, ayahNumber.value)) haptics.perform(HapticKind.Success)
                        },
                        surahStatusLabel = copy.surahStatusTitle,
                        onSurahStatus = { sheet = ReaderSheet.Surah(SurahSheetPage.Menu) },
                        similarLabel = if (similarIndexReady && similarStudyStore.studyCountSurah(surahNumber) > 0) similarStudyCopy.studyReaderMenu else null,
                        onSimilar = { similarStudyStore.openSurah(surahNumber, StudySource.ReaderMenu, similarLanguage) },
                    )
                },
            )
        }
        HifzTopBar(hifz, Modifier.align(Alignment.TopCenter))

        // The scrubber along the surah (the text views only, not while the recall is open).
        if (!hifz.active) {
            SurahScrubberBar(
                surah = surahNumber,
                ayahCount = total,
                currentAyah = { ayahNumber.value },
                copy = reading,
                onSeek = { ayah ->
                    following = false
                    val index = (ayah - 1).coerceIn(0, total - 1)
                    goToPinned = index
                    scrubJob?.cancel()
                    scrubJob = scope.launch {
                        listState.bringAyahTo(index + HeaderItems, fraction = GoToFraction, animate = false, onlyIfHidden = false)
                    }
                },
                onJumped = { from, to -> jumpBack = SurahScrubber.jumpBack(surahNumber, from, to) },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxSize()
                    .padding(top = topInset + ReaderTopBarRowHeight + QhSpacing.x4, bottom = dockVisibleHeight + QhSpacing.x4),
            )
        }

        // A soft edge: the text fades out into the page colour under the listen dock / mini player instead of being cut by it.
        if (!hifz.active) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(if (bottomHalf != null) bottomHalf else dockVisibleHeight + 24.dp)
                    .background(if (bottomHalf != null) Brush.verticalGradient(listOf(QhTheme.colors.bg, QhTheme.colors.bg)) else Brush.verticalGradient(listOf(Color.Transparent, QhTheme.colors.bg))),
            )
        }

        // Chips above the button «Слушать с аята N».
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = dockVisibleHeight + QhSpacing.x3),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(QhSpacing.x2),
        ) {
            // UX26-J: after the system killed the sound, once, on the next open: how to let the app work in the background.
            if (!hifz.active) BackgroundSoundCard(copy = rememberAudioCopy())
            BackToPageChip(
                jump = jumpBack,
                label = reading::backToPage,
                onBack = { back ->
                    jumpBack = null
                    scrollToAyah((back.ayah - 1).coerceIn(0, total - 1))
                },
                onExpire = { jumpBack = null },
            )
            AnimatedVisibility(
                visible = player.elsewhereSurah != null,
                // A snappy spring (the app's chip motion), not a stiff tween; under reduced motion it only fades.
                enter = fadeIn(QhMotion.snappy()) + slideInVertically(QhMotion.snappy()) { if (reduced) 0 else it / 2 },
                exit = fadeOut(tween(120)) + slideOutVertically(tween(160)) { it / 2 },
            ) {
                val elsewhere = player.elsewhereSurah
                if (elsewhere != null) {
                    val name = viewModel.surahDisplayName(elsewhere, language, chapterNames, russianNames)
                    PlayingElsewhereChip(
                        label = copy.playingElsewhere(name),
                        onClick = tracked("pre_scroll_route_to_playing_surah") { viewModel.routeToPlayingSurah()?.let(onOpenReader) },
                    )
                }
            }
            AnimatedVisibility(
                visible = showJumpPill,
                // A snappy spring (the app's chip motion), not a stiff tween; under reduced motion it only fades.
                enter = fadeIn(QhMotion.snappy()) + slideInVertically(QhMotion.snappy()) { if (reduced) 0 else it / 2 },
                exit = fadeOut(tween(120)) + slideOutVertically(tween(160)) { it / 2 },
            ) {
                JumpToCurrentPill(
                    pointsUp = pillPointsUp,
                    label = copy.jumpToCurrent,
                    onClick = tracked("pre_scroll_following") {
                        following = true
                        scope.launch {
                            listState.bringAyahTo(currentItem, fraction = FollowFraction, animate = !reduced, onlyIfHidden = false)
                        }
                    },
                )
            }
        }

        // «Слушать с аята N»; while the sound is on, the mini player of the app in its place.
        if (!hifz.active) {
            ListenDock(
                surah = surahNumber,
                currentAyah = { ayahNumber.value },
                onOpenReader = onOpenReader,
                barVisible = headerVisible,
                modifier = Modifier.align(Alignment.BottomCenter),
                bottomInset = navInset + QhSpacing.x2,
            )
        }

        when (val open = sheet) {
            null -> Unit
            is ReaderSheet.Surah -> SurahSheet(
                initialPage = open.page,
                surahName = title,
                meaning = meaning,
                meta = "${copy.revelationPlace(surah.surah.revelationType)} · ${copy.ayahCount(total)}",
                status = status,
                learnedAyahs = coverage?.coveredAyahs?.size ?: 0,
                surahNumber = surahNumber,
                ayahCount = total,
                coveredAyahs = coverage?.coveredAyahs.orEmpty(),
                copy = copy,
                onChoice = viewModel::chooseSurah,
                onGoTo = { sheet = ReaderSheet.GoTo },
                onDismiss = { sheet = null },
            )
            ReaderSheet.GoTo -> GoToSheet(
                surahs = goToSurahs,
                currentSurah = surahNumber,
                copy = goToText,
                onGoTo = { target ->
                    viewModel.logGoTo(target)
                    if (target.surah == surahNumber) {
                        val index = (target.ayah - 1).coerceIn(0, total - 1)
                        jumpBack = SurahScrubber.jumpBack(surahNumber, ayahNumber.value, index + 1)
                        flashIndex = index
                        scrollToAyah(index)
                        scope.launch {
                            delay(1_500)
                            if (flashIndex == index) flashIndex = null
                        }
                    } else {
                        // Another surah: the normal open-at-ayah request, replacing this reader.
                        onReplaceReader(ReaderRouting.goTo(target.surah, target.ayah, viewModel.carriesTranslation))
                    }
                },
                onDismiss = { sheet = null },
            )
            is ReaderSheet.Ayah -> {
                val number = ayahs.getOrNull(open.index)?.numberInSurah
                if (number != null) {
                    AyahSheet(
                        surah = surahNumber,
                        ayah = number,
                        actions = AyahSheetActions(
                            onListenFrom = { _, a ->
                                following = true
                                viewModel.listenFrom(a - 1)
                            },
                            onScrollFrom = { s, a -> onOpenFeed(s, a) },
                            onOpenTafsir = { s, a -> openTafsir?.invoke(s, a) },
                            onOpenSimilar = { s, a -> similarStore.openSheet(AyahKey(s, a)) },
                            onCheckFromHere = { _, a -> hifz.startAt(a - 1) },
                        ),
                        onDismiss = { sheet = null },
                    )
                } else {
                    sheet = null
                }
            }
            ReaderSheet.Appearance -> AppearanceSheet(
                previewArabic = ayahs.firstOrNull { it.numberInSurah == (firstVisibleAyah.value.coerceAtLeast(0) + 1) }
                    ?.let { splitBismillah(surahNumber, it.numberInSurah, it.text) }
                    ?: ayahs.firstOrNull()?.text?.let(::hideRubSign).orEmpty(),
                prefs = prefs,
                copy = copy,
                view = view,
                onView = { picked ->
                    viewModel.setView(picked)
                    if (picked == ReaderView.PAGES) {
                        // The pages replace this reader on the same ayah.
                        sheet = null
                        onOpenPages(surahNumber, ayahNumber.value)
                    }
                },
                onOneByOne = {
                    sheet = null
                    onOpenFeed(surahNumber, ayahNumber.value)
                },
                onDismiss = { sheet = null },
                previewTranslation = ayahs.firstOrNull { it.numberInSurah == (firstVisibleAyah.value.coerceAtLeast(0) + 1) }
                    ?.let { translations[it.number] },
                onOpenTextSize = onOpenTextSize,
                previewSurah = surahNumber,
                previewAyah = firstVisibleAyah.value.coerceAtLeast(0) + 1,
            )
        }

        HifzOverlays(hifz)
    }
}

@Composable
private fun ReaderList(
    listState: LazyListState,
    surah: SurahWithAyahs,
    contentPadding: PaddingValues,
    headerData: ReaderHeaderData,
    celebration: Int,
    status: SurahTodoStatus?,
    learnedFraction: Float,
    headerStyle: TextStyle,
    arabicStyle: TextStyle,
    translationStyle: TextStyle,
    nextNameStyle: TextStyle,
    copy: ReaderCopy,
    enter: ReaderEnterState,
    statuses: Map<Int, AyahTodoStatus>,
    notes: Set<Int>,
    weak: Set<Int>,
    translations: Map<Int, String>,
    footnotes: Map<Int, String>,
    translationMissing: Boolean,
    onRetryTranslation: () -> Unit,
    markedIndex: Int?,
    hifz: HifzMode,
    flashIndex: Int?,
    marks: List<AyahMarks>,
    mushaf: MushafCopy,
    passage: IntRange?,
    nextSurah: NextSurahDisplay?,
    onSelect: (Int) -> Unit,
    view: ReaderView,
    revealedArabic: Set<Int>,
    tapToShowArabic: String,
    onToggleArabic: (Int) -> Unit,
    offerTranslation: Boolean,
    onOfferAnswer: (yes: Boolean) -> Unit,
    followIndex: Int?,
    followPlaying: Boolean,
    onWordTap: (index: Int, startMs: Int) -> Unit,
    onMore: (Int) -> Unit,
    onOpenNext: () -> Unit,
    onStartOver: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ayahs = surah.ayahs
    val surahNumber = surah.surah.number
    // The settings of the rows are read once here, not by every visible row.
    val rowPrefs = tj.app.quran_todo.ui.reader.components.rememberAyahRowPrefs()
    // «Следующая сура» as a continuing list (as on iOS): the end of the surah rides up (0.55 s) until the card is at the top, where the
    // next header will stand, the card dissolves (0.18 s), and only then the next reader opens, so the step reads as one scroll.
    val scope = rememberCoroutineScope()
    val haptics = LocalHaptics.current
    val reducedMotion = LocalReducedMotion.current
    var leaving by remember { mutableStateOf(false) }
    var dissolve by remember { mutableStateOf(false) }
    val cardAlpha by animateFloatAsState(if (dissolve) 0f else 1f, tween(180), label = "next-card")
    val goNext = {
        if (!leaving) {
            haptics.perform(HapticKind.Step)
            if (reducedMotion) {
                onOpenNext()
            } else {
                leaving = true
                scope.launch {
                    launch {
                        delay(450)
                        dissolve = true
                    }
                    val end = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == "end" }
                    if (end != null && end.offset > 0) listState.animateScrollBy(end.offset.toFloat(), tween(550, easing = FastOutSlowInEasing))
                    delay(110)
                    onOpenNext()
                }
            }
        }
    }
    // On a wide window the rows keep a reading width, centred; the list itself (scroll area) spans the window.
    val sidePad = ((tj.app.quran_todo.ui.adaptive.LocalWindowLayout.current.width - tj.app.quran_todo.ui.adaptive.AdaptiveWidths.reading) / 2)
        .coerceAtLeast(0.dp)
    val listPadding = if (sidePad > 0.dp) {
        PaddingValues(start = sidePad, end = sidePad, top = contentPadding.calculateTopPadding(), bottom = contentPadding.calculateBottomPadding())
    } else {
        contentPadding
    }
    LazyColumn(
        state = listState,
        contentPadding = listPadding,
        modifier = modifier.fillMaxSize(),
    ) {
        item(key = "header", contentType = "header") {
            // The question about the translation sits inside the header item: the list indexes of the ayahs count one header item.
            Column {
                ReaderHeader(
                    data = headerData,
                    status = status,
                    learnedFraction = learnedFraction,
                    headerStyle = headerStyle,
                    bismillahStyle = arabicStyle,
                    enter = enter,
                    celebration = celebration,
                )
                if (rowPrefs.tajweed.enabled) {
                    InlineHint(
                        id = "tajweed_colours_first",
                        text = rememberTajweedCopy().firstHint,
                        modifier = Modifier.padding(horizontal = QhSpacing.screen),
                    )
                }
                TranslationOfferLine(
                    visible = offerTranslation,
                    copy = rememberAyahActionsCopy(),
                    onAnswer = onOfferAnswer,
                )
            }
        }
        itemsIndexed(ayahs, key = { _, ayah -> ayah.number }, contentType = { _, _ -> "ayah" }) { index, ayah ->
            val hifzRow = hifz.rowState(index)
            val arabic = remember(ayah) { splitBismillah(surahNumber, ayah.numberInSurah, ayah.text) }
            val translation = translations[ayah.number]
            val footnote = footnotes[ayah.number]
            val status = statuses[ayah.number]
            val isWeak = ayah.number in weak
            val hasNote = ayah.number in notes
            val isCurrent = markedIndex == index
            val isFlash = flashIndex == index
            val range = rangePositionOf(index, passage)
            val rowMarks = marks.getOrElse(index) { AyahMarks.None }
            // The model is built again only when something it holds changes (not on every change of the maps).
            val model = remember(ayah, index, arabic, translation, footnote, status, isWeak, hasNote, isCurrent, isFlash, range, rowMarks) {
                AyahRowModel(
                    ayah = ayah,
                    index = index,
                    arabic = arabic,
                    translation = translation,
                    footnotes = footnote,
                    status = status,
                    weak = isWeak,
                    hasNote = hasNote,
                    current = isCurrent,
                    flash = isFlash,
                    range = range,
                    marks = rowMarks,
                )
            }
            AyahRow(
                model = model,
                arabicStyle = arabicStyle,
                translationStyle = translationStyle,
                copy = copy,
                mushaf = mushaf,
                enter = enter,
                onSelect = onSelect,
                onMore = onMore,
                arabicHidden = !view.showsArabic && hifzRow == null && index !in revealedArabic && !translations[ayah.number].isNullOrBlank(),
                tapReveals = !view.showsArabic,
                tapToShowArabic = tapToShowArabic,
                onToggleArabic = onToggleArabic,
                hifz = hifzRow,
                hifzControls = if (hifzRow != null) hifz.controlsFor(index) else null,
                translationMissing = translationMissing && index == 0,
                onRetryTranslation = onRetryTranslation,
                rowPrefs = rowPrefs,
                ayahLabel = if (view.showsAyahLabel) ReaderView.ayahLabel(ayah.surahNumber, ayah.numberInSurah) else null,
                follow = if (index == followIndex) {
                    remember(index, followPlaying, onWordTap) { WordFollow(followPlaying) { startMs -> onWordTap(index, startMs) } }
                } else {
                    null
                },
            )
        }
        item(key = "end", contentType = "end") {
            if (nextSurah != null) {
                NextSurahCard(
                    title = nextSurah.title,
                    meaning = nextSurah.meaning,
                    arabicName = nextSurah.arabicName,
                    arabicStyle = nextNameStyle,
                    copy = copy,
                    enter = enter,
                    onClick = tracked("reader_list_go_next", goNext),
                    modifier = Modifier.graphicsLayer { alpha = cardAlpha },
                )
            } else {
                QuranFinishedCard(copy = copy, enter = enter, onStartOver = onStartOver)
            }
            Spacer(Modifier.height(QhSpacing.x4))
        }
    }
}

/**
 * Scrolls so that the list item [itemIndex] sits [fraction] of the visible height below the top bar.
 * With [onlyIfHidden] nothing happens while the item is already fully on screen. Items already within a
 * few dp of their place are left alone, so following the audio does not twitch.
 */
private suspend fun LazyListState.bringAyahTo(
    itemIndex: Int,
    fraction: Float,
    animate: Boolean,
    onlyIfHidden: Boolean,
) {
    // At the very first frame nothing has been measured yet.
    if (layoutInfo.viewportSize.height <= 0) snapshotFlow { layoutInfo.viewportSize.height }.first { it > 0 }
    val info = layoutInfo
    val viewport = info.viewportSize.height - info.beforeContentPadding - info.afterContentPadding
    if (viewport <= 0) return
    val visible = info.visibleItemsInfo.firstOrNull { it.index == itemIndex }
    val wanted = viewport * fraction
    if (visible != null) {
        val fullyVisible = visible.offset >= 0 && visible.offset + visible.size <= viewport
        if (onlyIfHidden && fullyVisible) return
        if (!onlyIfHidden && abs(visible.offset - wanted) < 16f) return
    }
    val offset = -wanted.roundToInt()
    try {
        if (animate) animateScrollToItem(itemIndex, offset) else scrollToItem(itemIndex, offset)
    } catch (e: IllegalArgumentException) {
        // A scroll offset the list does not accept: bring the item to the top instead.
        if (animate) animateScrollToItem(itemIndex) else scrollToItem(itemIndex)
    }
}
