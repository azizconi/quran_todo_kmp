package tj.app.quran_todo.ui.bookmarks

import tj.app.quran_todo.ui.components.readableSidePadding
import tj.app.quran_todo.common.analytics.tracked
import tj.app.quran_todo.common.analytics.trackedLongPress
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.KoinExperimentalAPI
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.ui.components.QhIconButton
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.haptics.LocalHaptics
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.components.QhLargeTopBar
import tj.app.quran_todo.ui.components.rememberQhTopBarState
import tj.app.quran_todo.ui.i18n.analyticsCopy
import tj.app.quran_todo.ui.i18n.rememberReadingCopy
import tj.app.quran_todo.ui.navigation.Dest
import tj.app.quran_todo.ui.states.StateKind
import tj.app.quran_todo.ui.states.StateScreen
import tj.app.quran_todo.ui.states.StateView
import tj.app.quran_todo.ui.undo.UndoBar
import tj.app.quran_todo.ui.undo.undoRowMotion
import tj.app.quran_todo.ui.undo.UndoKind
import tj.app.quran_todo.ui.undo.rememberUndoHandle
import tj.app.quran_todo.ui.navigation.Origin
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/** Lines of the translation a row shows: the text itself is whole in the data, the row only limits how much of it is drawn. */
private const val PreviewLines = 2

/**
 * «Закладки» (`Dest.Bookmarks`, stage 3): the ayahs marked with the ribbon, newest first. A tap opens the reader at the ayah (through the
 * single entry point that knows the reading mode); a swipe or the delete button removes the bookmark and offers «Отменить» for 10 seconds.
 */
@OptIn(KoinExperimentalAPI::class)
@Composable
fun BookmarksScreen(
    onBack: () -> Unit,
    onOpenReader: (Dest.Reader) -> Unit,
) {
    val viewModel = koinViewModel<BookmarksViewModel>()
    val language = LocalAppLanguage.current
    val copy = rememberReadingCopy()
    val deleteLabel = copy.deleteBookmark
    val backLabel = remember(language) { analyticsCopy(language).back }
    LaunchedEffect(viewModel, language) { viewModel.setLanguage(language) }
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    // The row is removed at once; "Undo" writes the same bookmark back (movement no. 29).
    val store = koinInject<BookmarkStore>()
    val undo = rememberUndoHandle<Bookmark>(UndoKind.BOOKMARK, onRestore = { store.restore(it) })

    val density = LocalDensity.current
    val listState = rememberLazyListState()
    val topBarState = rememberQhTopBarState(listState)
    val statusBarTop = WindowInsets.statusBars.getTop(density)
    val estimatedBarPx = statusBarTop + with(density) { (56.dp + QhTheme.type.display.lineHeight.toDp() + QhSpacing.x2).roundToPx() }
    var expandedBarPx by remember { mutableIntStateOf(estimatedBarPx) }
    val topPadding = with(density) { expandedBarPx.toDp() } + QhSpacing.x2
    val navigationBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(Modifier.fillMaxSize().background(QhTheme.colors.bg)) {
        if (ui.rows.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(top = topPadding), contentAlignment = Alignment.Center) {
                StateView(StateScreen.BOOKMARKS, StateKind.EMPTY) {
                    onOpenReader(Dest.Reader(surah = 1, ayah = 1, origin = Origin.SEARCH))
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = topPadding,
                    bottom = navigationBottom + QhSpacing.x8 + 64.dp,
                    start = readableSidePadding(),
                    end = readableSidePadding(),
                ),
            ) {
                items(ui.rows, key = { "${it.surah}:${it.ayah}" }) { row ->
                    BookmarkItem(
                        modifier = undoRowMotion(),
                        row = row,
                        deleteLabel = deleteLabel,
                        // The row shows the translation of the ayah, so the reader opens with it for this visit (owner decision 2026-12-08).
                        onOpen = { onOpenReader(Dest.Reader(surah = row.surah, ayah = row.ayah, origin = Origin.SEARCH, withTranslation = true)) },
                        onDelete = { store.remove(row.surah, row.ayah)?.let { undo.offer(it) } },
                    )
                }
            }
        }
        QhLargeTopBar(
            title = copy.bookmarksTitle,
            state = topBarState,
            modifier = Modifier.onSizeChanged { size ->
                if (listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0) expandedBarPx = size.height
            },
            navigation = {
                QhIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = backLabel,
                    onClick = tracked("bookmarks_screen_back", onBack),
                    filled = false,
                )
            },
        )
        UndoBar(
            handle = undo,
            kind = UndoKind.BOOKMARK,
            modifier = Modifier.align(Alignment.BottomCenter),
            itemName = { "${it.surah}:${it.ayah}" },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BookmarkItem(
    modifier: Modifier = Modifier,
    row: BookmarkRow,
    deleteLabel: String,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = QhTheme.colors
    val haptics = LocalHaptics.current
    var menuOpen by remember { mutableStateOf(false) }
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                haptics.perform(HapticKind.Tick)
                onDelete()
                true
            } else {
                false
            }
        },
    )
    SwipeToDismissBox(
        modifier = modifier,
        state = state,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(QhTheme.shapes.lg)
                    .background(colors.danger),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = null,
                    tint = colors.onDanger,
                    modifier = Modifier.padding(end = QhSpacing.x5),
                )
            }
        },
    ) {
        // A plain list row like iOS: a gold bookmark, "Surah · 2:255", a chevron and two lines of the text, a hairline under it.
        // Delete is a swipe or the long-press menu; the row has no delete button.
        Column(Modifier.fillMaxWidth().background(colors.bg)) {
        Box {
            Column(
                Modifier
                    .fillMaxWidth()
                    .pressable(onClick = tracked("bookmark_item_open", onOpen), onLongClick = trackedLongPress("bookmark_item_menu_open") { menuOpen = true })
                    .padding(vertical = QhSpacing.x3),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Bookmark,
                        contentDescription = null,
                        tint = colors.gold,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "${row.surahName} · ${row.reference}",
                        style = QhTheme.type.title2,
                        color = colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = QhSpacing.x2),
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colors.inkTertiary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                row.preview?.takeIf { it.isNotEmpty() }?.let { text ->
                    // The data keeps the whole text of the translation; the row draws its first lines.
                    Text(
                        text = text,
                        style = QhTheme.type.body,
                        color = colors.inkSecondary,
                        maxLines = PreviewLines,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = QhSpacing.x1),
                    )
                }
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(text = deleteLabel, style = QhTheme.type.body, color = colors.danger) },
                    leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = colors.danger) },
                    onClick = tracked("bookmark_item_menu_open_2") {
                        menuOpen = false
                        haptics.perform(HapticKind.Tick)
                        onDelete()
                    },
                )
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.hairline))
        }
    }
}
