package tj.app.quran_todo.ui.reader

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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import tj.app.quran_todo.common.analytics.AnalyticsValues
import tj.app.quran_todo.ui.reader.components.AyahActionRow
import androidx.compose.ui.draw.clip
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
import tj.app.quran_todo.ui.components.EmptyState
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
import tj.app.quran_todo.ui.reader.components.ReaderActionStrip
import tj.app.quran_todo.ui.reader.components.SurahMenuActions
import tj.app.quran_todo.ui.reader.components.GoToSheet
import tj.app.quran_todo.ui.reader.components.GoToSurah
import tj.app.quran_todo.ui.reader.components.LabeledAction
import tj.app.quran_todo.ui.i18n.rememberGoToCopy
import tj.app.quran_todo.ui.playback.WordFollow
import tj.app.quran_todo.ui.reader.components.AyahRow
import tj.app.quran_todo.ui.reader.components.TranslationOfferLine
import tj.app.quran_todo.ui.reader.components.AyahRowModel
import tj.app.quran_todo.ui.reader.components.AyahSheet
import tj.app.quran_todo.ui.reader.components.AyahSheetModel
import tj.app.quran_todo.ui.reader.components.DockHeaderHeight
import tj.app.quran_todo.ui.reader.components.JumpToCurrentPill
import tj.app.quran_todo.ui.reader.components.KeepScreenOnEffect
import tj.app.quran_todo.ui.reader.components.NextSurahCard
import tj.app.quran_todo.ui.reader.components.PlayerDock
import tj.app.quran_todo.ui.reader.components.PlayerDockState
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
import tj.app.quran_todo.ui.reader.components.rememberPlayerDockState
import tj.app.quran_todo.ui.reader.components.rememberReaderEnter
import tj.app.quran_todo.ui.state.ReaderLayout
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme
import tj.app.quran_todo.ui.theme.rememberArabicSize

/** Items before the first ayah in the list: the header. */
private const val HeaderItems = 1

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
            onOpenPages = { surah, ayah ->
                // The choice is remembered: the entrances of the app open the pages from now on.
                uiPrefs.setReaderLayout(ReaderLayout.MUSHAF, AnalyticsValues.SOURCE_READER_BUTTON)
                onOpenPages(surah, ayah)
            },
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
            onClick = onBack,
            filled = false,
            modifier = Modifier.padding(start = 4.dp),
        )
        if (failed) {
            EmptyState(
                title = copy.notLoaded,
                modifier = Modifier.padding(top = QhSpacing.x12),
                actionLabel = copy.retry,
                onAction = onRetry,
            )
        } else {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = QhSpacing.screen, vertical = QhSpacing.x6),
                verticalArrangement = Arrangement.spacedBy(QhSpacing.x4),
            ) {
                Skeleton(Modifier.fillMaxWidth().height(80.dp), QhTheme.shapes.lg)
                Skeleton(Modifier.fillMaxWidth(0.5f).height(20.dp))
                Skeleton(Modifier.fillMaxWidth().height(60.dp))
                Skeleton(Modifier.fillMaxWidth().height(60.dp))
                Skeleton(Modifier.fillMaxWidth(0.8f).height(60.dp))
            }
        }
    }
}

@Composable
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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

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
    val headerData = remember(surahNumber, route.origin, arabicName, title, meaning, copy, total) {
        ReaderHeaderData(
            surahNumber = surahNumber,
            origin = route.origin,
            arabicName = arabicName,
            title = title,
            meaning = meaning,
            meta = "${copy.revelationPlace(surah.surah.revelationType)} · ${copy.ayahCount(total)}",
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
    val dockState = rememberPlayerDockState()

    val collapsedStart = with(density) { 72.dp.toPx() }
    val collapsedEnd = with(density) { 132.dp.toPx() }
    val collapsed = remember(listState) {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) {
                1f
            } else {
                ((listState.firstVisibleItemScrollOffset - collapsedStart) / (collapsedEnd - collapsedStart)).coerceIn(0f, 1f)
            }
        }
    }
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
    // The mushaf marks (D1) were worked out once when the surah arrived. The place in the top bar ("Juz 2 · Hizb 3 · p. 22") is
    // derived from the ayah on top: it only changes when the juz, hizb or page really changes (a data class compares equal).
    val mushaf = remember(language) { mushafCopy(language) }
    val pagesText = remember(language) { pagesCopy(language) }
    val marks = viewModel.marks
    val places = viewModel.places
    val place = remember(firstVisibleAyah, places) {
        derivedStateOf { places.getOrNull(firstVisibleAyah.value.coerceAtLeast(0)) }
    }
    val readingProgress = remember(firstVisibleAyah, total) {
        derivedStateOf {
            val index = firstVisibleAyah.value
            if (index < 0) 0f else (index + 1f) / total
        }
    }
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
    var sheet by remember { mutableStateOf<ReaderSheet?>(null) }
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
    val screenHeight = with(density) { LocalWindowInfo.current.containerSize.height.toDp() }
    val dockVisibleHeight = maxOf(DockHeaderHeight + navInset, with(density) { dockState.collapsedHeightPx.toDp() })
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

    // «Слушать»: pauses while this surah plays, otherwise starts from the ayah on top (the strip and the «⋯» menu share it).
    val listenAction: () -> Unit = {
        following = true
        if (playingHere) viewModel.togglePlayback() else viewModel.listenFrom(firstVisibleAyah.value.coerceAtLeast(0))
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

    // The row of actions under a tapped ayah (U19): one at a time, closed by a second tap, by scrolling far away and by the memorize mode.
    var actionRow by remember { mutableStateOf(AyahActionRowState()) }
    LaunchedEffect(hifz.active) { if (hifz.active) actionRow = actionRow.closed() }
    LaunchedEffect(listState) {
        snapshotFlow {
            val shown = listState.layoutInfo.visibleItemsInfo
            if (shown.isEmpty()) null else (shown.first().index - HeaderItems) to (shown.last().index - HeaderItems)
        }.collect { range -> if (range != null) actionRow = actionRow.scrolledAway(range.first, range.second) }
    }
    // Once the row has opened, make sure it is not hidden behind the player dock.
    LaunchedEffect(actionRow.openIndex) {
        val open = actionRow.openIndex ?: return@LaunchedEffect
        delay(QhMotion.Short.toLong() + 40)
        val info = listState.layoutInfo
        val item = info.visibleItemsInfo.firstOrNull { it.index == open + HeaderItems } ?: return@LaunchedEffect
        val bottom = info.viewportSize.height - info.afterContentPadding
        val overflow = (item.offset + item.size - bottom).toFloat()
        if (overflow > 0f && item.size < bottom - info.beforeContentPadding) {
            if (reduced) listState.scrollBy(overflow) else listState.animateScrollBy(overflow)
        }
    }
    // An ayah taller than the screen (2:255 with its translation, 2:282) cannot be scrolled whole into view: while the row under it
    // is below the dock, the same row stands above the dock instead.
    val dockTopGapPx = with(density) { QhSpacing.x8.roundToPx() }
    val pinnedActionIndex by remember(listState) {
        derivedStateOf {
            val open = actionRow.openIndex ?: return@derivedStateOf null
            val info = listState.layoutInfo
            val item = info.visibleItemsInfo.firstOrNull { it.index == open + HeaderItems } ?: return@derivedStateOf null
            val dockTop = info.viewportSize.height - (info.afterContentPadding - dockTopGapPx)
            if (item.offset + item.size > dockTop) open else null
        }
    }

    // U22: the question about the translation, once; with the translation already on there is nothing to ask.
    val offerAnswered by uiPrefs.translationOfferAnswered.collectAsState()
    LaunchedEffect(prefs.showTranslation, offerAnswered) {
        if (prefs.showTranslation && !offerAnswered) uiPrefs.setTranslationOfferAnswered(true)
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(colors.readerBg),
    ) {
        ReaderList(
            listState = listState,
            surah = surah,
            contentPadding = PaddingValues(
                top = topInset + ReaderTopBarRowHeight + 2.dp,
                bottom = dockVisibleHeight + QhSpacing.x8,
            ),
            headerData = headerData,
            status = status,
            statusLabel = status.label(copy),
            learnedFraction = learnedFraction,
            celebration = celebration,
            headerStyle = headerStyle,
            arabicStyle = arabicStyle,
            translationStyle = translationStyle,
            nextNameStyle = nextNameStyle,
            copy = copy,
            enter = enter,
            statuses = statuses,
            notes = notes.keys,
            weak = weak,
            translations = if (prefs.showTranslation) translations else emptyMap(),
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
            onSelect = { index ->
                following = true
                actionRow = actionRow.tapped(index)
                viewModel.selectAyah(index)
            },
            actionsOpenIndex = if (hifz.active) null else actionRow.openIndex,
            onListen = { index ->
                following = true
                actionRow = actionRow.closed()
                viewModel.listenFrom(index)
            },
            onRepeat = { index ->
                following = true
                actionRow = actionRow.closed()
                viewModel.repeatAyah(index)
            },
            offerTranslation = !prefs.showTranslation && !offerAnswered,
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
            onOpenStatus = { sheet = ReaderSheet.Surah(SurahSheetPage.Status) },
            onOpenGoTo = { sheet = ReaderSheet.GoTo },
            headerStrip = {
                ReaderActionStrip(
                    playing = playingHere,
                    listenLabel = voice.listenAction,
                    pauseLabel = copy.pause,
                    checkLabel = voice.checkYourself,
                    pagesLabel = voice.pagesAction,
                    onListen = listenAction,
                    onCheck = hifz::start,
                    onPages = { onOpenPages(surahNumber, ayahNumber.value) },
                )
            },
            onOpenNext = { onOpenReader(Dest.Reader(surah = surahNumber + 1, origin = Origin.NEXT)) },
            onStartOver = { onOpenReader(Dest.Reader(surah = 1, origin = Origin.NEXT)) },
        )

        ReaderTopBar(
            surahName = title,
            totalAyahs = total,
            collapsed = collapsed,
            ayahNumber = ayahNumber,
            place = place,
            progress = readingProgress,
            copy = copy,
            mushaf = mushaf,
            goTo = goToText,
            onBack = onBack,
            onTextSettings = { sheet = ReaderSheet.Appearance },
            onMore = { sheet = ReaderSheet.Surah(SurahSheetPage.Menu) },
            onGoTo = { sheet = ReaderSheet.GoTo },
            modifier = Modifier.align(Alignment.TopCenter),
        )
        HifzTopBar(hifz, Modifier.align(Alignment.TopCenter))

        // Chips above the dock; they fade as the dock is pulled up.
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = dockVisibleHeight + QhSpacing.x3)
                .graphicsLayer { alpha = 1f - (dockState.progress * 3f).coerceIn(0f, 1f) },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(QhSpacing.x2),
        ) {
            // UX26-J: after the system killed the sound, once, on the next open: how to let the app work in the background.
            if (!hifz.active) BackgroundSoundCard(copy = rememberAudioCopy())
            val pinned = if (hifz.active) null else pinnedActionIndex
            AyahActionRow(
                visible = pinned != null,
                copy = rememberAyahActionsCopy(),
                onListen = {
                    val index = pinned ?: return@AyahActionRow
                    following = true
                    actionRow = actionRow.closed()
                    viewModel.listenFrom(index)
                },
                onRepeat = {
                    val index = pinned ?: return@AyahActionRow
                    following = true
                    actionRow = actionRow.closed()
                    viewModel.repeatAyah(index)
                },
                onMore = { pinned?.let { sheet = ReaderSheet.Ayah(it) } },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = QhSpacing.screen)
                    .shadow(QhSpacing.x2, QhTheme.shapes.lg)
                    .clip(QhTheme.shapes.lg)
                    .background(colors.surface)
                    .padding(start = QhSpacing.x3, end = QhSpacing.x3, bottom = QhSpacing.x3),
            )
            AnimatedVisibility(
                visible = player.elsewhereSurah != null,
                enter = fadeIn(tween(160)) + slideInVertically(tween(220)) { it / 2 },
                exit = fadeOut(tween(120)) + slideOutVertically(tween(160)) { it / 2 },
            ) {
                val elsewhere = player.elsewhereSurah
                if (elsewhere != null) {
                    val name = viewModel.surahDisplayName(elsewhere, language, chapterNames, russianNames)
                    PlayingElsewhereChip(
                        label = copy.playingElsewhere(name),
                        onClick = { viewModel.routeToPlayingSurah()?.let(onOpenReader) },
                    )
                }
            }
            AnimatedVisibility(
                visible = showJumpPill,
                enter = fadeIn(tween(160)) + slideInVertically(tween(220)) { it / 2 },
                exit = fadeOut(tween(120)) + slideOutVertically(tween(160)) { it / 2 },
            ) {
                JumpToCurrentPill(
                    pointsUp = pillPointsUp,
                    label = copy.jumpToCurrent,
                    onClick = {
                        following = true
                        scope.launch {
                            listState.bringAyahTo(currentItem, fraction = FollowFraction, animate = !reduced, onlyIfHidden = false)
                        }
                    },
                )
            }
        }

        DockScrim(dockState = dockState, collapseLabel = copy.collapsePlayer, onClick = { scope.launch { dockState.collapse() } })

        PlayerDock(
            state = dockState,
            viewModel = viewModel,
            ui = player,
            prefs = prefs,
            practice = practice,
            surah = surah,
            showTranslation = prefs.showTranslation,
            copy = copy,
            origin = route.origin,
            screenHeight = screenHeight,
            onPlay = {
                following = true
                viewModel.togglePlayback()
            },
            modifier = Modifier.align(Alignment.BottomCenter),
            expandable = !hifz.active,
        )

        when (val open = sheet) {
            null -> Unit
            is ReaderSheet.Surah -> SurahSheet(
                initialPage = open.page,
                surahName = title,
                status = status,
                learnedAyahs = coverage?.coveredAyahs?.size ?: 0,
                copy = copy,
                onChoice = viewModel::chooseSurah,
                onGoTo = { sheet = ReaderSheet.GoTo },
                onDismiss = { sheet = null },
                actions = SurahMenuActions(
                    playing = playingHere,
                    listenLabel = voice.listenAction,
                    checkLabel = voice.checkYourself,
                    pagesLabel = voice.pagesAction,
                    feedLabel = voice.feedFromPlace,
                    goToLabel = voice.goToAyahMenu,
                    onListen = {
                        sheet = null
                        listenAction()
                    },
                    onCheck = {
                        sheet = null
                        hifz.start()
                    },
                    onPages = {
                        sheet = null
                        onOpenPages(surahNumber, ayahNumber.value)
                    },
                    onFeed = {
                        sheet = null
                        onOpenFeed(surahNumber, ayahNumber.value)
                    },
                ),
            )
            ReaderSheet.GoTo -> GoToSheet(
                surahs = goToSurahs,
                currentSurah = surahNumber,
                copy = goToText,
                onGoTo = { target ->
                    viewModel.logGoTo(target)
                    if (target.surah == surahNumber) {
                        val index = (target.ayah - 1).coerceIn(0, total - 1)
                        flashIndex = index
                        scrollToAyah(index)
                        scope.launch {
                            delay(1_500)
                            if (flashIndex == index) flashIndex = null
                        }
                    } else {
                        // Another surah: the normal open-at-ayah request, replacing this reader.
                        onReplaceReader(ReaderRouting.goTo(target.surah, target.ayah))
                    }
                },
                onDismiss = { sheet = null },
            )
            is ReaderSheet.Ayah -> {
                val ayah = ayahs.getOrNull(open.index)
                if (ayah != null) {
                    val arabic = splitBismillah(surahNumber, ayah.numberInSurah, ayah.text)
                    val translation = translations[ayah.number]
                    val sheetModel = AyahSheetModel(
                        ayah = ayah,
                        index = open.index,
                        surahName = title,
                        arabic = arabic,
                        translation = translation,
                        learned = ayah.number in statuses,
                        status = statuses[ayah.number],
                        hard = ayah.number in weak,
                        schedule = viewModel.scheduleOf(ayah.numberInSurah),
                        note = notes[ayah.number]?.note.orEmpty(),
                    )
                    // Copy and share carry the text of the database (the rub el hizb sign stays), the sheet draws the cleaned one.
                    val shareText = ayahShareText(
                        cutBismillah(surahNumber, ayah.numberInSurah, ayah.text),
                        translation,
                        copy.quranRef,
                        surahNumber,
                        ayah.numberInSurah,
                        surahName = title,
                    )
                    val sheetArabicSize = rememberArabicSize(24f)
                    AyahSheet(
                        model = sheetModel,
                        arabicStyle = remember(type, quranFamily, sheetArabicSize) { type.quranBody(quranFamily, sheetArabicSize) },
                        copy = copy,
                        onListenFromHere = {
                            following = true
                            viewModel.listenFrom(open.index)
                        },
                        onRepeat = {
                            following = true
                            viewModel.repeatAyah(open.index)
                        },
                        onCheckFromHere = {
                            viewModel.logAyahAction(AnalyticsValues.AYAH_CHECK_FROM_HERE)
                            hifz.startAt(open.index)
                        },
                        onMarkKnown = { viewModel.markAyahKnown(ayah) },
                        onForget = { viewModel.forgetAyah(ayah) },
                        onSaveNote = { text ->
                            viewModel.saveNote(ayah, text)
                            toaster.show(if (text.isBlank()) copy.noteRemoved else copy.noteSaved, ToastKind.Success)
                        },
                        onCopy = {
                            viewModel.logAyahAction(AnalyticsValues.AYAH_COPY)
                            context.copyToClipboard(shareText)
                            toaster.show(copy.copied, ToastKind.Success)
                        },
                        onShare = {
                            viewModel.logAyahAction(AnalyticsValues.AYAH_SHARE)
                            context.shareText(shareText)
                        },
                        onTafsir = { viewModel.logAyahAction(AnalyticsValues.AYAH_TAFSIR) },
                        onSimilar = { viewModel.logAyahAction(AnalyticsValues.AYAH_SIMILAR) },
                        feedLabel = voice.feedFromAyah,
                        onFeed = { onOpenFeed(surahNumber, ayah.numberInSurah) },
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
                onTranslation = viewModel::setShowTranslation,
                onDismiss = { sheet = null },
                previewTranslation = ayahs.firstOrNull { it.numberInSurah == (firstVisibleAyah.value.coerceAtLeast(0) + 1) }
                    ?.let { translations[it.number] },
                onOpenTextSize = onOpenTextSize,
            )
        }

        HifzOverlays(hifz)
    }
}

/** The dimmed layer behind the expanded dock; a tap folds the dock back down. */
@Composable
private fun DockScrim(
    dockState: PlayerDockState,
    collapseLabel: String,
    onClick: () -> Unit,
) {
    val scrim = QhTheme.colors.scrim
    val active by remember { derivedStateOf { dockState.progress > 0.02f } }
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = dockState.progress }
            .background(scrim)
            .then(
                if (active) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClickLabel = collapseLabel,
                        role = Role.Button,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            ),
    )
}

@Composable
private fun ReaderList(
    listState: LazyListState,
    surah: SurahWithAyahs,
    contentPadding: PaddingValues,
    headerData: ReaderHeaderData,
    status: SurahTodoStatus?,
    statusLabel: String,
    learnedFraction: Float,
    celebration: Int,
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
    actionsOpenIndex: Int?,
    onListen: (Int) -> Unit,
    onRepeat: (Int) -> Unit,
    offerTranslation: Boolean,
    onOfferAnswer: (yes: Boolean) -> Unit,
    followIndex: Int?,
    followPlaying: Boolean,
    onWordTap: (index: Int, startMs: Int) -> Unit,
    onMore: (Int) -> Unit,
    onOpenStatus: () -> Unit,
    onOpenGoTo: () -> Unit,
    onOpenNext: () -> Unit,
    onStartOver: () -> Unit,
    headerStrip: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ayahs = surah.ayahs
    val surahNumber = surah.surah.number
    LazyColumn(
        state = listState,
        contentPadding = contentPadding,
        modifier = modifier.fillMaxSize(),
    ) {
        item(key = "header", contentType = "header") {
            // The question about the translation sits inside the header item: the list indexes of the ayahs count one header item.
            Column {
                ReaderHeader(
                    data = headerData,
                    status = status,
                    statusLabel = statusLabel,
                    learnedFraction = learnedFraction,
                    celebration = celebration,
                    headerStyle = headerStyle,
                    bismillahStyle = arabicStyle,
                    enter = enter,
                    onStatusClick = onOpenStatus,
                    onTitleClick = onOpenGoTo,
                    goToLabel = rememberGoToCopy().title,
                    strip = headerStrip,
                )
                TranslationOfferLine(
                    visible = offerTranslation,
                    copy = rememberAyahActionsCopy(),
                    onAnswer = onOfferAnswer,
                )
            }
        }
        itemsIndexed(ayahs, key = { _, ayah -> ayah.number }, contentType = { _, _ -> "ayah" }) { index, ayah ->
            val hifzRow = hifz.rowState(index)
            val model = AyahRowModel(
                ayah = ayah,
                index = index,
                arabic = remember(ayah) { splitBismillah(surahNumber, ayah.numberInSurah, ayah.text) },
                translation = translations[ayah.number],
                footnotes = footnotes[ayah.number],
                status = statuses[ayah.number],
                weak = ayah.number in weak,
                hasNote = ayah.number in notes,
                current = markedIndex == index,
                flash = flashIndex == index,
                range = rangePositionOf(index, passage),
                marks = marks.getOrElse(index) { AyahMarks.None },
            )
            AyahRow(
                model = model,
                arabicStyle = arabicStyle,
                translationStyle = translationStyle,
                copy = copy,
                mushaf = mushaf,
                // The line of a juz / hizb / page mark above the next ayah is its own separator: no second hairline before it.
                showDivider = index != ayahs.lastIndex && marks.getOrNull(index + 1)?.hasLine != true,
                enter = enter,
                onSelect = onSelect,
                onMore = onMore,
                actionsOpen = actionsOpenIndex == index,
                onListen = onListen,
                onRepeat = onRepeat,
                hifz = hifzRow,
                hifzControls = if (hifzRow != null) hifz.controlsFor(index) else null,
                translationMissing = translationMissing && index == 0,
                onRetryTranslation = onRetryTranslation,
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
                    onClick = onOpenNext,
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

private fun Context.copyToClipboard(text: String) {
    val manager = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    manager.setPrimaryClip(ClipData.newPlainText("ayah", text))
}

private fun Context.shareText(text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    val chooser = Intent.createChooser(send, null)
    if (findActivity() == null) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    startActivity(chooser)
}

private tailrec fun Context.findActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
