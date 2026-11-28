package tj.app.quran_todo.ui.bookmarks

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.KoinExperimentalAPI
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.ui.components.EmptyState
import tj.app.quran_todo.ui.components.QhCard
import tj.app.quran_todo.ui.components.QhIconButton
import tj.app.quran_todo.ui.components.QhLargeTopBar
import tj.app.quran_todo.ui.components.rememberQhTopBarState
import tj.app.quran_todo.ui.i18n.ReadingCopy
import tj.app.quran_todo.ui.i18n.analyticsCopy
import tj.app.quran_todo.ui.i18n.downloadsCopy
import tj.app.quran_todo.ui.i18n.rememberReadingCopy
import tj.app.quran_todo.ui.navigation.Dest
import tj.app.quran_todo.ui.navigation.Origin
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/** Lines of the translation a row shows: the text itself is whole in the data, the row only limits how much of it is drawn. */
private const val PreviewLines = 3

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
    val deleteLabel = remember(language) { downloadsCopy(language).actionDelete }
    val backLabel = remember(language) { analyticsCopy(language).back }
    LaunchedEffect(viewModel, language) { viewModel.setLanguage(language) }
    val ui by viewModel.ui.collectAsStateWithLifecycle()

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
                EmptyState(title = copy.bookmarksTitle, message = copy.bookmarksEmpty)
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = topPadding,
                    bottom = navigationBottom + QhSpacing.x8 + 64.dp,
                    start = QhSpacing.screen,
                    end = QhSpacing.screen,
                ),
                verticalArrangement = Arrangement.spacedBy(QhSpacing.x3),
            ) {
                items(ui.rows, key = { "${it.surah}:${it.ayah}" }) { row ->
                    BookmarkItem(
                        row = row,
                        deleteLabel = deleteLabel,
                        onOpen = { onOpenReader(Dest.Reader(surah = row.surah, ayah = row.ayah, origin = Origin.SEARCH)) },
                        onDelete = { viewModel.remove(row.surah, row.ayah) },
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
                    onClick = onBack,
                    filled = false,
                )
            },
        )
        UndoBar(
            visible = ui.canUndo,
            copy = copy,
            onUndo = viewModel::undo,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = navigationBottom + QhSpacing.x4, start = QhSpacing.screen, end = QhSpacing.screen),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BookmarkItem(
    row: BookmarkRow,
    deleteLabel: String,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = QhTheme.colors
    val shape = QhTheme.shapes.lg
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onDelete()
                true
            } else {
                false
            }
        },
    )
    SwipeToDismissBox(
        state = state,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(shape)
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
        Row(verticalAlignment = Alignment.CenterVertically) {
            QhCard(
                modifier = Modifier
                    .weight(1f)
                    .semantics(mergeDescendants = true) {
                        contentDescription = listOfNotNull("${row.surahName}, ${row.reference}", row.preview).joinToString(". ")
                    },
                onClick = onOpen,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = row.surahName,
                        style = QhTheme.type.title2,
                        color = colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = row.reference,
                        style = QhTheme.type.label,
                        color = colors.inkSecondary,
                        modifier = Modifier.padding(start = QhSpacing.x2),
                    )
                }
                row.preview?.let { text ->
                    Spacer(Modifier.height(QhSpacing.x1))
                    // The data keeps the whole text of the translation; the row draws its first lines.
                    Text(
                        text = text,
                        style = QhTheme.type.body,
                        color = colors.inkSecondary,
                        maxLines = PreviewLines,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            QhIconButton(
                icon = Icons.Rounded.Delete,
                contentDescription = "$deleteLabel: ${row.reference}",
                onClick = onDelete,
                filled = false,
                tint = colors.inkSecondary,
            )
        }
    }
}

@Composable
private fun UndoBar(
    visible: Boolean,
    copy: ReadingCopy,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = QhTheme.colors
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .semantics { liveRegion = LiveRegionMode.Polite }
                .clip(RoundedCornerShape(QhSpacing.x4))
                .background(colors.ink)
                .padding(start = QhSpacing.x4, end = QhSpacing.x2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = copy.bookmarkRemoved,
                style = QhTheme.type.callout,
                color = colors.bg,
                modifier = Modifier.weight(1f).padding(vertical = QhSpacing.x3),
            )
            TextButton(onClick = onUndo) { Text(text = copy.undo, style = QhTheme.type.label, color = colors.gold) }
        }
    }
}
