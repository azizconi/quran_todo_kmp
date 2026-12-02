package tj.app.quran_todo.ui.feed

import tj.app.quran_todo.common.analytics.UiTelemetry
import tj.app.quran_todo.common.analytics.LocalTrackScreen
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.view.accessibility.AccessibilityManager
import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.semantics.clearAndSetSemantics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import tj.app.quran_todo.ui.motion.rememberSharedSettled
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.abs
import kotlinx.coroutines.flow.drop
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.common.settings.ReadingSizes
import tj.app.quran_todo.ui.components.LocalToaster
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.haptics.LocalHaptics
import tj.app.quran_todo.ui.i18n.homeCopy
import tj.app.quran_todo.ui.i18n.readerCopy
import tj.app.quran_todo.ui.ayah.ShareCardSheet
import tj.app.quran_todo.ui.ayah.translationSourceLine
import tj.app.quran_todo.ui.share.ShareCardContent
import tj.app.quran_todo.ui.i18n.rememberFeedCopy
import tj.app.quran_todo.ui.i18n.rememberGoToCopy
import tj.app.quran_todo.ui.i18n.rememberReadingCopy
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.SharedResize
import tj.app.quran_todo.ui.motion.sharedBoundsKey
import tj.app.quran_todo.ui.navigation.Dest
import tj.app.quran_todo.ui.reader.ayahShareText
import tj.app.quran_todo.ui.reader.components.GoToSheet
import tj.app.quran_todo.ui.reader.components.GoToSurah
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * «Листать» (`Dest.Feed`, stage 3): one ayah per screen, the pages go vertically (a `VerticalPager` over [ScrollPages]: every ayah and an
 * end page after every surah). It starts on the ayah of the route, or on the one place of reading ([FeedViewModel.start]).
 *
 * The screen says what it can do in words:
 * - the glass pill at the top, «Аль-Бакара · 255 ▾», opens the picker of the surah and the ayah (the sheet of «Go to»), and «⋯» has
 *   «Арабский текст», «Размер текста» and «Открыть в чтении»;
 * - the thin scale at the right edge shows how far the surah is read, a tap tells «Аят 255 из 286 · джуз 3»;
 * - the glass bar at the bottom has three named buttons: «Слушать», «Сохранить», «Поделиться»;
 * - a tap hides or shows the bars, a double tap sets the bookmark (a pen draws the ribbon), a long press opens the preview of «Поделиться»;
 * - the sound goes on from ayah to ayah and the pager follows it with the same spring; on the end page of a surah it stops.
 */
@OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)
@Composable
fun FeedScreen(
    route: Dest.Feed,
    onBack: () -> Unit,
    onOpenReader: (Dest.Reader) -> Unit,
) {
    val viewModel = koinViewModel<FeedViewModel>()
    val language = LocalAppLanguage.current
    val copy = rememberFeedCopy(language)
    val reading = rememberReadingCopy(language)
    LaunchedEffect(language) { viewModel.setLanguage(language) }
    // A link into the feed (a place in the route) is taken once per route, also when the model already lives with another place;
    // the saved flag keeps a rotation from sending the person back to the place of the link.
    val routeKey = "${route.surah}:${route.ayah}:${route.pick}"
    var handledRoute by rememberSaveable { mutableStateOf<String?>(null) }
    val firstTime = handledRoute == null
    LaunchedEffect(routeKey) {
        viewModel.start(route.surah.takeIf { it > 0 }, route.ayah.takeIf { it > 0 }, route.pick)
        if (handledRoute != routeKey && route.surah > 0) viewModel.jumpTo(route.surah, route.ayah.coerceAtLeast(1))
        handledRoute = routeKey
    }

    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val colors = QhTheme.colors
    val context = LocalContext.current
    val haptics = LocalHaptics.current
    val reduced = LocalReducedMotion.current
    val toaster = LocalToaster.current
    val prefs = koinInject<UiPrefs>()
    val place = ui.place

    // The first page is known before the first frame, from the link or the one saved place (as on iOS), so the pager never starts on
    // a neighbour and slides or flashes it: the model's own page may still be the one of an older place.
    val start = remember(route) {
        FeedStart.page(route.surah.takeIf { it > 0 && firstTime }, route.ayah, prefs.readingPlace.value?.feedIndex)
    }
    val pagerState = rememberPagerState(initialPage = start) { ScrollPages.COUNT }
    val scope = rememberCoroutineScope()

    // On a link the pager opens on the place of the route before the model has taken it (its page is still the saved one for a moment):
    // the pager waits until the model says the same page, so the saved place never pulls it back.
    var synced by remember { mutableStateOf(!(route.surah > 0 && firstTime)) }

    // The page that the screen moved by itself (the sound, the picker): no click for it, and it is not «the first swipe».
    var autoTarget by remember { mutableIntStateOf(-1) }
    // The pages the pager reported to the model since the model last moved it: the model's later echo of one of them is not a jump.
    val reportedSinceJump = remember { mutableSetOf<Int>() }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect {
            if (synced) {
                reportedSinceJump += it
                viewModel.onPagerPage(it)
            }
        }
    }
    // «Selection» when a swipe of the person rests on a page; the first swipe also ends the hint «Листайте вверх» (motion №13).
    val trackScreen = LocalTrackScreen.current
    LaunchedEffect(pagerState) {
        var previousPage = pagerState.settledPage
        snapshotFlow { pagerState.settledPage }.drop(1).collect { page ->
            val before = previousPage
            previousPage = page
            if (page == autoTarget) {
                autoTarget = -1
            } else {
                UiTelemetry.gesture(
                    trackScreen,
                    if (page > before) UiTelemetry.Gestures.SWIPE_UP else UiTelemetry.Gestures.SWIPE_DOWN,
                    "page",
                )
                haptics.perform(HapticKind.Segment)
                viewModel.hintDone()
            }
        }
    }
    // The model moved the place (the sound, the picker, a link): the pager follows it, with the spring when it is a step. Only a change
    // of the model's page counts: the model hears of a swipe a frame later, so its old page at the end of a swipe is not a jump (the pager
    // would bounce back). A jump that comes while the pager moves is kept and runs when it rests, unless it is only the echo of a page the
    // pager itself reported.
    var firstJump by remember { mutableStateOf(true) }
    var pendingJump by remember { mutableIntStateOf(-1) }
    suspend fun follow(target: Int) {
        autoTarget = target
        reportedSinceJump.clear()
        if (firstJump || reduced || abs(target - pagerState.settledPage) > 1) {
            firstJump = false
            pagerState.scrollToPage(target)
            // A far jump into the pager can land between two pages while the screen is still opening: snap again, as iOS does.
            for (wait in longArrayOf(50, 400)) {
                delay(wait)
                if (pagerState.isScrollInProgress || ui.page != target) break
                if (pagerState.currentPage != target || pagerState.currentPageOffsetFraction != 0f) pagerState.scrollToPage(target)
            }
        } else {
            pagerState.animateScrollToPage(target, animationSpec = QhMotion.snappy())
        }
    }
    LaunchedEffect(ui.page) {
        val target = ui.page
        if (!synced) {
            if (target == start) {
                synced = true
                viewModel.onPagerPage(pagerState.settledPage)
            }
            return@LaunchedEffect
        }
        if (pagerState.settledPage == target) {
            pendingJump = -1
            return@LaunchedEffect
        }
        if (pagerState.isScrollInProgress) {
            pendingJump = target
            return@LaunchedEffect
        }
        follow(target)
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.isScrollInProgress }.collect { moving ->
            if (moving || pendingJump < 0) return@collect
            val target = pendingJump
            pendingJump = -1
            if (target == ui.page && target != pagerState.settledPage && target !in reportedSinceJump) follow(target)
        }
    }

    var menuOpen by rememberSaveable { mutableStateOf(false) }
    var chromeShown by rememberSaveable { mutableStateOf(true) }
    var preview by remember { mutableStateOf<FeedAyah?>(null) }
    // The picture card of the ayah on the page (phase 5): the picker of the six looks.
    var cardAyah by remember { mutableStateOf<FeedAyah?>(null) }
    // With TalkBack the bars stay: a tap there is an activation, not «hide».
    val touchExploration = remember(context) {
        (context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager)?.isTouchExplorationEnabled == true
    }
    val chromeVisible = chromeShown || touchExploration || preview != null

    val statusInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val topSpace = statusInset + 64.dp
    // The page fills the screen to the bottom (no peek of the next ayah); the buttons stand in a column at the right edge.
    val density = LocalDensity.current
    val barSpace = navInset + 16.dp
    // The bars of «Листать» stop growing at 1.3 of the font scale (the text of the pages follows its own size).
    val barDensity = Density(density.density, density.fontScale.coerceAtMost(1.3f))
    var pen by remember { mutableIntStateOf(0) }
    val current = ui.current
    val home = remember(language) { homeCopy(language) }

    val setBookmark: () -> Unit = {
        if (viewModel.toggleBookmark()) haptics.perform(HapticKind.Success)
    }
    // The double tap only ever adds: on a saved ayah the ribbon is drawn again with «Успех» and nothing is removed.
    val addBookmark: () -> Unit = {
        if (ui.bookmarked) {
            haptics.perform(HapticKind.Success)
            pen++
        } else {
            setBookmark()
        }
    }

    // While the screen opens or closes as a card the pager is card-sized and a neighbour page could show at its edge: no neighbour is
    // composed until the transition has settled, and everything is clipped to the box.
    val settled = rememberSharedSettled()
    // The room under the text for the first-time hint: the same on every page while the hint is on, so the text does not jump when it ends.
    val hintSpace = if (ui.hintVisible && tj.app.quran_todo.debug.DemoScreenshot.mode != "feed") 48.dp else 0.dp // DEBUG screenshots: qhDemoState=feed hides the hint
    val pageBottom = barSpace + ActionButtonSize + 16.dp + hintSpace
    Box(Modifier.fillMaxSize().sharedBoundsKey(QuranCardKeys.Scroll, SharedResize.Remeasure).background(colors.bg).clipToBounds()) {
        VerticalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize().clipToBounds(),
            beyondViewportPageCount = if (settled) 1 else 0,
            key = { it },
            flingBehavior = PagerDefaults.flingBehavior(state = pagerState, snapPositionalThreshold = 0.25f, snapAnimationSpec = if (reduced) tween(150) else QhMotion.snappy()),
        ) { page ->
          // A calm hand-over that follows the finger (as on iOS): the page that leaves fades to 0.3 and shrinks a little, nothing else moves;
          // under reduced motion: fade only.
          Box(
            Modifier.fillMaxSize().graphicsLayer {
                val away = abs(page - pagerState.currentPage - pagerState.currentPageOffsetFraction).coerceIn(0f, 1f)
                alpha = 1f - away * 0.7f
                if (!reduced) {
                    val scale = 1f - 0.03f * away
                    scaleX = scale
                    scaleY = scale
                }
            },
          ) {
            when (val item = ScrollPages.itemAt(page)) {
                is ScrollItem.Ayah -> {
                    ScrollPage(
                        ayah = ui.ayahs[item.index],
                        showArabic = ui.showArabic,
                        textSize = ui.textSize,
                        translationMissing = ui.translationMissing,
                        isCurrent = page == pagerState.settledPage,
                        onStep = { dir -> stepPage(scope, pagerState, page + dir) },
                        onAdjust = { dir -> stepPage(scope, pagerState, page + dir) },
                        pagerPull = { ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction) * pagerState.layoutInfo.pageSize },
                        copy = copy,
                        reading = reading,
                        topSpace = topSpace,
                        bottomSpace = pageBottom,
                        onTap = { chromeShown = !chromeShown },
                        onDoubleTap = addBookmark,
                        onLongPress = {
                            val ayah = ui.ayahs[item.index]
                            if (ayah != null) {
                                haptics.perform(HapticKind.LongPress)
                                preview = ayah
                            }
                        },
                        onRetry = viewModel::retry,
                    )
                }

                is ScrollItem.SurahEnd -> SurahEndPage(
                    surah = item.surah,
                    next = item.next,
                    ui = ui,
                    copy = copy,
                    reading = reading,
                    topSpace = topSpace,
                    bottomSpace = pageBottom,
                    onOpenNext = { number -> viewModel.jumpTo(number, 1) },
                    onMarkKhatm = {
                        viewModel.markKhatm { ok ->
                            toaster.show(
                                if (ok) copy.khatmMarked else copy.khatmFailed,
                                if (ok) tj.app.quran_todo.ui.components.ToastKind.Success else tj.app.quran_todo.ui.components.ToastKind.Error,
                            )
                        }
                    },
                )
            }
          }
        }

        // The ribbon of the bookmark, drawn by the pen at the corner, under the pill (it stays when the bars are hidden).
        androidx.compose.runtime.key(ui.index) {
            BookmarkPen(
                bookmarked = ui.bookmarked,
                label = reading.bookmarked,
                replay = pen,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = topSpace - 8.dp, end = QhSpacing.x4),
            )
        }

        val barEnter = if (reduced) fadeIn(tween(QhMotion.Short)) else slideInVertically(QhMotion.snappy()) { -it } + fadeIn(tween(QhMotion.Short))
        val barExit = if (reduced) fadeOut(tween(QhMotion.Short)) else slideOutVertically(QhMotion.snappy()) { -it } + fadeOut(tween(QhMotion.Short))
        AnimatedVisibility(
            visible = chromeVisible,
            modifier = Modifier.align(Alignment.TopCenter),
            enter = barEnter,
            exit = barExit,
        ) {
            CompositionLocalProvider(LocalDensity provides barDensity) {
                ScrollTopBar(
                    surahName = place.surahName,
                    surah = place.surah,
                    ayah = place.ayah,
                    copy = copy,
                    reading = reading,
                    menuOpen = menuOpen,
                    showArabic = ui.showArabic,
                    textSize = ui.textSize,
                    onClose = onBack,
                    onPick = viewModel::openPicker,
                    onMenu = { menuOpen = it },
                    onToggleArabic = {
                        menuOpen = false
                        viewModel.toggleArabic()
                    },
                    onSmaller = { prefs.setTranslationTextSize((ui.textSize - 1).coerceAtLeast(ReadingSizes.TRANSLATION_MIN)) },
                    onBigger = { prefs.setTranslationTextSize((ui.textSize + 1).coerceAtMost(ReadingSizes.TRANSLATION_MAX)) },
                    onOpenInReader = { onOpenReader(viewModel.openInReader()) },
                    modifier = Modifier.padding(top = statusInset),
                )
            }
        }

        AnimatedVisibility(
            visible = chromeVisible,
            modifier = Modifier.align(Alignment.CenterEnd),
            enter = fadeIn(tween(QhMotion.Short)),
            exit = fadeOut(tween(QhMotion.Short)),
        ) {
            val progress = ui.surahProgress
            // The page of the ayah the scale names: the handle is drawn that far plus how far the pager is from it right now.
            val namedPage = remember(place.surah, progress.ayah) { ScrollPages.pageOfIndex(FeedMath.indexOf(place.surah, progress.ayah)) }
            SurahScale(
                surah = place.surah,
                ayah = progress.ayah,
                total = progress.total,
                description = reading.ayahOf(progress.ayah, progress.total, progress.juz),
                drift = { pagerState.currentPage + pagerState.currentPageOffsetFraction - namedPage },
                onScrubStart = { haptics.perform(HapticKind.LongPress) },
                onScrubTick = { haptics.perform(HapticKind.Step) },
                onScrubEnd = { ayah -> if (ayah != progress.ayah) viewModel.jumpTo(place.surah, ayah) },
                modifier = Modifier.fillMaxHeight().padding(top = topSpace, bottom = barSpace),
            )
        }

        // The first-time chip stands in the chrome just above the row of actions: it fades with a tap and does not hop.
        AnimatedVisibility(
            visible = chromeVisible && ui.hintVisible && tj.app.quran_todo.debug.DemoScreenshot.mode != "feed" && pagerState.settledPage + 1 < ScrollPages.COUNT,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = barSpace + ActionButtonSize + 12.dp),
            enter = fadeIn(tween(QhMotion.Short)),
            exit = fadeOut(tween(QhMotion.Short)),
        ) {
            CompositionLocalProvider(LocalDensity provides barDensity) {
                SwipeHint(hint = reading.scrollHint, modifier = Modifier.clearAndSetSemantics {})
            }
        }

        AnimatedVisibility(
            visible = chromeVisible,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = barSpace),
            // Like the top bar but from below: a small slide up with the fade; under reduced motion: fade only.
            enter = if (reduced) fadeIn(tween(QhMotion.Short)) else slideInVertically(QhMotion.snappy()) { it / 4 } + fadeIn(tween(QhMotion.Short)),
            exit = if (reduced) fadeOut(tween(QhMotion.Short)) else slideOutVertically(QhMotion.snappy()) { it / 4 } + fadeOut(tween(QhMotion.Short)),
        ) {
            CompositionLocalProvider(LocalDensity provides barDensity) {
                ScrollActionRow(
                    listening = ui.listening,
                    bookmarked = ui.bookmarked,
                    enabled = current != null || ui.item is ScrollItem.SurahEnd,
                    listenLabel = reading.scrollListen,
                    stopLabel = readerCopy(language).pause,
                    reading = reading,
                    saveLabel = copy.save,
                    savedLabel = copy.saved,
                    bookmarkedLabel = copy.saved,
                    onListen = { if (ui.listening) viewModel.stopListening() else viewModel.listenFromCurrent() },
                    onSave = setBookmark,
                    onShare = { current?.let { cardAyah = it } },
                )
            }
        }

        cardAyah?.let { ayah ->
            ShareCardSheet(
                content = ShareCardContent(
                    surah = ayah.surah,
                    from = ayah.ayah,
                    to = ayah.ayah,
                    arabic = ayah.arabic,
                    translation = ayah.translation?.takeIf { it.isNotBlank() },
                    source = ayah.translation?.takeIf { it.isNotBlank() }?.let { translationSourceLine(language) }?.takeIf { it.isNotBlank() },
                    surahName = ayah.surahName.takeIf { it.isNotBlank() },
                ),
                onDismiss = { cardAyah = null },
                onText = { context.shareText(shareTextOf(ayah, language)) },
                textLabel = reading.shareText,
            )
        }

        preview?.let { ayah ->
            SharePreview(
                ayah = ayah,
                shareLabel = reading.scrollShare,
                closeLabel = copy.close,
                showArabic = true,
                onShare = {
                    preview = null
                    context.shareText(shareTextOf(ayah, language))
                },
                onDismiss = { preview = null },
            )
        }
    }

    if (ui.picking) {
        val goToCopy = rememberGoToCopy(language)
        ScrollPickerSheet(
            surahNames = ui.surahNames,
            currentSurah = place.surah,
            currentAyah = place.ayah,
            resumeIndex = ui.resumeIndex,
            copy = copy,
            goTo = goToCopy,
            onGo = { target -> viewModel.onPicked(target.surah, target.ayah) },
            onDismiss = viewModel::closePicker,
        )
    }
}

/** One ayah up or down for TalkBack and for a pull past the end of a page; a page outside the pager is ignored. */
private fun stepPage(scope: kotlinx.coroutines.CoroutineScope, state: androidx.compose.foundation.pager.PagerState, target: Int) {
    if (target !in 0 until ScrollPages.COUNT) return
    scope.launch { state.animateScrollToPage(target, animationSpec = QhMotion.snappy()) }
}

private fun shareTextOf(ayah: FeedAyah, language: AppLanguage): String =
    ayahShareText(
        arabic = ayah.arabic,
        translation = ayah.translation,
        quranLabel = readerCopy(language).quranRef,
        surahNumber = ayah.surah,
        ayahNumberInSurah = ayah.ayah,
        surahName = ayah.surahName,
    )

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
