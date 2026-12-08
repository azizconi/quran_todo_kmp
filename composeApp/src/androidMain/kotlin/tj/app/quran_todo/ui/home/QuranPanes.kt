package tj.app.quran_todo.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import org.koin.compose.koinInject
import tj.app.quran_todo.common.analytics.SurahOpenLog
import tj.app.quran_todo.ui.adaptive.KeyedViewModelOwner
import tj.app.quran_todo.ui.adaptive.ListPaneWidth
import tj.app.quran_todo.ui.adaptive.LocalPaneListButton
import tj.app.quran_todo.ui.adaptive.LocalSearchRequests
import tj.app.quran_todo.ui.adaptive.LocalSelectedSurah
import tj.app.quran_todo.ui.adaptive.LocalWindowLayout
import tj.app.quran_todo.ui.adaptive.PaneScope
import tj.app.quran_todo.ui.adaptive.landscape
import tj.app.quran_todo.ui.adaptive.rememberPaneSplit
import tj.app.quran_todo.ui.i18n.rememberPanesCopy
import tj.app.quran_todo.ui.mushaf.MushafScreen
import tj.app.quran_todo.ui.navigation.Dest
import tj.app.quran_todo.ui.navigation.Origin
import tj.app.quran_todo.ui.navigation.ReaderRouting
import tj.app.quran_todo.ui.reader.ReaderScreen
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/** What the detail pane of the Quran tab shows: the text of a surah, or a page of the mushaf. Saved, so a rotation and a fold keep it. */
internal data class PaneTarget(
    val mushaf: Boolean,
    val surah: Int,
    val ayah: Int,
    val page: Int,
    val ayahKey: String,
    val origin: String,
    /** The text reader shows the translation on this visit whatever the saved view is ([Dest.Reader.withTranslation]). */
    val withTranslation: Boolean = false,
) {
    val reader: Dest.Reader get() = Dest.Reader(surah = surah, ayah = ayah.takeIf { it > 0 }, origin = origin, withTranslation = withTranslation)
    val mushafRoute: Dest.Mushaf get() = Dest.Mushaf(page = page, ayahKey = ayahKey.ifEmpty { null })

    /** The part of the target that makes a new screen: the same surah at another ayah is another reader too. */
    val key: String get() = "$mushaf/$surah/$ayah/$page/$ayahKey/$withTranslation"

    companion object {
        fun of(dest: Dest): PaneTarget? = when (dest) {
            is Dest.Reader -> PaneTarget(false, dest.surah, dest.ayah ?: 0, 0, "", dest.origin, dest.withTranslation)
            is Dest.Mushaf -> PaneTarget(true, 0, 0, dest.page, dest.ayahKey.orEmpty(), Origin.LIST)
            else -> null
        }

        val Saver: Saver<PaneTarget?, Any> = listSaver(
            save = { t -> if (t == null) emptyList() else listOf(t.mushaf, t.surah, t.ayah, t.page, t.ayahKey, t.origin, t.withTranslation) },
            restore = { list ->
                if (list.isEmpty()) null
                else PaneTarget(list[0] as Boolean, list[1] as Int, list[2] as Int, list[3] as Int, list[4] as String, list[5] as String, list.getOrNull(6) as? Boolean ?: false)
            },
        )
    }
}

/**
 * The Quran tab on a wide window (ADAPTIVE_PLAN stage 2): the list of surahs and the opened surah in one screen.
 *
 * Landscape (or a book-posture fold): the list on the start side (360dp, or exactly the half left of the hinge) and the surah beside
 * it; choosing a surah in the list changes the detail, it does not push a screen. Portrait wide: the surah fills the screen and the
 * list slides in from the start over a scrim, by «Суры» in the top bar or by a swipe from the edge.
 *
 * The list is the Quran tab itself, laid out like a phone (the pane is its window); the detail is the text reader or the pages of the
 * mushaf in the mode the person chose, with its own view model per surah.
 */
@Composable
fun QuranPanes(
    onOpenFeed: (Dest.Feed) -> Unit,
    onOpenCatalog: (() -> Unit)?,
    onOpenLesson: () -> Unit,
    onOpenMemorize: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenTextSize: () -> Unit,
) {
    val layout = LocalWindowLayout.current
    val uiPrefs = koinInject<UiPrefs>()
    val colors = QhTheme.colors
    val copy = rememberPanesCopy()
    // The movable panes below are made once: they read the latest callbacks through these.
    val feed by rememberUpdatedState(onOpenFeed)
    val catalog by rememberUpdatedState(onOpenCatalog)
    val lesson by rememberUpdatedState(onOpenLesson)
    val memorize by rememberUpdatedState(onOpenMemorize)
    val bookmarks by rememberUpdatedState(onOpenBookmarks)
    val notes by rememberUpdatedState(onOpenNotes)
    val downloads by rememberUpdatedState(onOpenDownloads)
    val textSize by rememberUpdatedState(onOpenTextSize)

    var target by rememberSaveable(stateSaver = PaneTarget.Saver) { mutableStateOf<PaneTarget?>(null) }
    var listOpen by rememberSaveable { mutableStateOf(false) }
    /** The target the pane opened by itself (not counted as a surah the person opened). */
    var quietKey by rememberSaveable { mutableStateOf("") }

    val select: (Dest.Reader) -> Unit = { dest ->
        // The same routing as a full-screen open: the text or the page, by the mode the person chose.
        val routed = SurahOpenLog.route(dest, uiPrefs.readerLayout.value, uiPrefs.lastReadPosition.value)
        PaneTarget.of(routed)?.let { target = it }
        listOpen = false
    }
    val showText: (Dest.Reader) -> Unit = { dest ->
        PaneTarget.of(dest)?.let { target = it }
        listOpen = false
    }

    // The pane is never empty: the place of reading (or Al-Fatiha) opens by itself the first time, as on the iPad.
    LaunchedEffect(Unit) {
        if (target != null) return@LaunchedEffect
        val last = uiPrefs.lastReadPosition.value
        val dest = Dest.Reader(surah = last?.surah ?: 1, ayah = last?.ayahInSurah, origin = Origin.LIST)
        PaneTarget.of(ReaderRouting.route(dest, uiPrefs.readerLayout.value, last))?.let {
            quietKey = it.key
            target = it
        }
    }

    // Ctrl+F: upright, the list slides in first; the search field of the list takes the focus once it is there.
    val globalSearch = LocalSearchRequests.current
    val listSearch = remember { MutableSharedFlow<Unit>(extraBufferCapacity = 1) }
    val isLandscape by rememberUpdatedState(layout.landscape)
    LaunchedEffect(globalSearch) {
        globalSearch?.collect {
            if (!isLandscape) {
                listOpen = true
                delay(350)
            }
            listSearch.tryEmit(Unit)
        }
    }

    // The list and the detail keep their state when the window turns or folds: they move between the two arrangements.
    val list = remember {
        movableContentOf<Dp> { width ->
            PaneScope(width) {
                CompositionLocalProvider(
                    LocalSelectedSurah provides (target?.takeIf { !it.mushaf }?.surah ?: 0),
                    LocalSearchRequests provides listSearch,
                ) {
                    QuranTab(
                        onOpenReader = select,
                        onOpenFeed = { feed(it) },
                        onOpenCatalog = catalog?.let { { catalog?.invoke() } },
                        onOpenLesson = { lesson() },
                        onOpenMemorize = { memorize() },
                        onOpenBookmarks = { bookmarks() },
                        onOpenNotes = { notes() },
                        onOpenDownloads = { downloads() },
                    )
                }
            }
        }
    }
    val detail = remember {
        movableContentOf<Pair<Dp, Boolean>> { (width, landscape) ->
            PaneScope(width) {
                CompositionLocalProvider(LocalPaneListButton provides if (landscape) null else ({ listOpen = true })) {
                    PaneDetail(
                        target = target,
                        quietKey = quietKey,
                        emptyText = rememberPanesCopy().chooseSurah,
                        onReader = showText,
                        onTarget = { target = it },
                        onBack = { if (!landscape) listOpen = true },
                        onOpenFeed = { surah, ayah -> feed(Dest.Feed(surah = surah, ayah = ayah)) },
                        onOpenTextSize = { textSize() },
                    )
                }
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(colors.bg)) {
        val available = maxWidth
        if (layout.landscape) {
            val split = rememberPaneSplit(available)
            Row(Modifier.fillMaxSize()) {
                Box(Modifier.width(split.start).fillMaxHeight()) { list(split.start) }
                // The hinge (or a hairline): nothing of the content is under it.
                Spacer(
                    Modifier
                        .width(if (split.gap > 0.dp) split.gap else 1.dp)
                        .fillMaxHeight()
                        .background(if (split.gap > 0.dp) colors.bgGrouped else colors.hairline),
                )
                val detailWidth = available - split.start - split.gap.coerceAtLeast(1.dp)
                Box(Modifier.weight(1f).fillMaxHeight()) { detail(detailWidth to true) }
            }
        } else {
            val listWidth = min(ListPaneWidth, available * 0.85f)
            Box(Modifier.fillMaxSize()) {
                detail(available to false)

                // A swipe from the start edge slides the list in.
                val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
                Box(
                    Modifier
                        .align(Alignment.CenterStart)
                        .width(EdgeSwipeWidth)
                        .fillMaxHeight(0.6f)
                        .systemGestureExclusion()
                        .pointerInput(rtl) {
                            var drag = 0f
                            detectHorizontalDragGestures(
                                onDragStart = { drag = 0f },
                                onDragEnd = { drag = 0f },
                                onDragCancel = { drag = 0f },
                            ) { change, amount ->
                                change.consume()
                                drag += if (rtl) -amount else amount
                                if (drag > 48.dp.toPx()) {
                                    listOpen = true
                                    drag = 0f
                                }
                            }
                        },
                )

                AnimatedVisibility(visible = listOpen, enter = fadeIn(), exit = fadeOut()) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(colors.scrim)
                            .clickable(onClickLabel = copy.closeList) { listOpen = false },
                    )
                }
                AnimatedVisibility(
                    visible = listOpen,
                    modifier = Modifier.align(Alignment.CenterStart),
                    enter = slideInHorizontally { -it },
                    exit = slideOutHorizontally { -it },
                ) {
                    Box(
                        Modifier
                            .width(listWidth)
                            .fillMaxHeight()
                            .shadow(12.dp)
                            .background(colors.bg),
                    ) { list(listWidth) }
                }
                BackHandler(enabled = listOpen) { listOpen = false }
            }
        }
    }
}

private val EdgeSwipeWidth = 24.dp

/** The reader or the page of the mushaf for [target], with a view model of its own per target; a quiet note while nothing is chosen
 * (only for a moment: the place of reading opens by itself). [quietKey] is the target opened by itself, not logged as an open. */
@Composable
private fun PaneDetail(
    target: PaneTarget?,
    quietKey: String,
    emptyText: String,
    onReader: (Dest.Reader) -> Unit,
    onTarget: (PaneTarget) -> Unit,
    onBack: () -> Unit,
    onOpenFeed: (surah: Int, ayah: Int) -> Unit,
    onOpenTextSize: () -> Unit,
) {
    val colors = QhTheme.colors
    if (target == null) {
        Box(Modifier.fillMaxSize().background(colors.bgGrouped), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
                Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = colors.inkTertiary, modifier = Modifier.size(48.dp))
                Text(text = emptyText, style = QhTheme.type.title2, color = colors.inkSecondary, textAlign = TextAlign.Center)
            }
        }
        return
    }
    LaunchedEffect(target.key) {
        if (target.key == quietKey) return@LaunchedEffect
        if (target.mushaf) SurahOpenLog.mushaf(target.mushafRoute) else SurahOpenLog.reader(target.reader)
    }
    KeyedViewModelOwner(target.key) {
        if (target.mushaf) {
            MushafScreen(
                route = target.mushafRoute,
                onBack = onBack,
                onOpenText = onReader,
                onOpenFeed = onOpenFeed,
                onOpenTextSize = onOpenTextSize,
            )
        } else {
            ReaderScreen(
                route = target.reader,
                onBack = onBack,
                onOpenReader = onReader,
                onReplaceReader = onReader,
                onOpenPages = { surah, ayah -> onTarget(PaneTarget.of(ReaderRouting.pagesFor(surah, ayah))!!) },
                onOpenTextSize = onOpenTextSize,
                onOpenFeed = onOpenFeed,
            )
        }
    }
}
