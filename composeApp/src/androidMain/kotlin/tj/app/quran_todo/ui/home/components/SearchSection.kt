@file:OptIn(ExperimentalSharedTransitionApi::class)

package tj.app.quran_todo.ui.home.components

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.components.EmptyState
import tj.app.quran_todo.ui.i18n.rememberStateCopy
import tj.app.quran_todo.ui.states.StateKind
import tj.app.quran_todo.ui.states.StateScreen
import tj.app.quran_todo.ui.states.StateView
import tj.app.quran_todo.ui.components.QhCard
import tj.app.quran_todo.ui.components.QhSearchField
import tj.app.quran_todo.ui.components.QhSegmentedControl
import tj.app.quran_todo.ui.components.SurahNumberBadge
import tj.app.quran_todo.ui.home.SmartResultUi
import tj.app.quran_todo.ui.home.SurahFilter
import tj.app.quran_todo.ui.i18n.HomeCopy
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.SharedKeys
import tj.app.quran_todo.ui.motion.SharedResize
import tj.app.quran_todo.ui.motion.sharedBoundsKey
import tj.app.quran_todo.ui.motion.sharedElementKey
import tj.app.quran_todo.ui.navigation.Origin
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * The search field and the three segments. Lives in a sticky list header: [stuck] is true while it is
 * pinned under the top bar (it then gets a hairline). The segments fold away ([showFilters] = false)
 * while the person searches, because a search looks through everything.
 */
@Composable
internal fun SearchHeader(
    query: String,
    onQueryChange: (String) -> Unit,
    filter: SurahFilter,
    onFilterChange: (SurahFilter) -> Unit,
    showFilters: Boolean,
    copy: HomeCopy,
    focusRequester: FocusRequester,
    onFocusChange: (Boolean) -> Unit,
    stuck: () -> Boolean,
    modifier: Modifier = Modifier,
    /** The hint of the field; null is the surah hint (the "Juz" tab says "Juz number or name"). */
    placeholder: String? = null,
    /**
     * While the person searches the tabs above the list have folded away, and the filters ([showFilters]) have no meaning:
     * the "Surahs / Juz" switch takes their place under the field ([showTabs]), so a query can be tried on both lists.
     */
    showTabs: Boolean = false,
    tabs: @Composable () -> Unit = {},
) {
    val colors = QhTheme.colors
    val keyboard = LocalSoftwareKeyboardController.current
    val reduced = LocalReducedMotion.current
    val labels = listOf(copy.filterAll, copy.filterLearning, copy.filterLearned)
    Column(
        modifier
            .fillMaxWidth()
            .drawBehind {
                drawRect(colors.bg)
                if (stuck()) {
                    drawLine(
                        color = colors.hairline,
                        start = Offset(0f, size.height - 0.5.dp.toPx()),
                        end = Offset(size.width, size.height - 0.5.dp.toPx()),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
            }
            .padding(start = QhSpacing.screen, end = QhSpacing.screen, top = QhSpacing.x2, bottom = QhSpacing.x3),
    ) {
        QhSearchField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = placeholder ?: copy.searchPlaceholder,
            clearContentDescription = copy.clearSearch,
            focusRequester = focusRequester,
            onFocusChange = onFocusChange,
            onSearch = { keyboard?.hide() },
        )
        AnimatedVisibility(
            visible = showFilters,
            enter = if (reduced) {
                EnterTransition.None
            } else {
                expandVertically(QhMotion.gentle<IntSize>()) + fadeIn(QhMotion.snappy())
            },
            exit = if (reduced) {
                ExitTransition.None
            } else {
                shrinkVertically(QhMotion.gentle<IntSize>()) + fadeOut(QhMotion.snappy())
            },
        ) {
            Column {
                Spacer(Modifier.height(QhSpacing.x3))
                FilterMenu(
                    labels = labels,
                    selected = filter.ordinal,
                    pattern = copy,
                    onSelect = { onFilterChange(SurahFilter.entries[it]) },
                )
            }
        }
        AnimatedVisibility(
            visible = showTabs,
            enter = if (reduced) {
                EnterTransition.None
            } else {
                expandVertically(QhMotion.gentle<IntSize>()) + fadeIn(QhMotion.snappy())
            },
            exit = if (reduced) {
                ExitTransition.None
            } else {
                shrinkVertically(QhMotion.gentle<IntSize>()) + fadeOut(QhMotion.snappy())
            },
        ) {
            Column {
                Spacer(Modifier.height(QhSpacing.x3))
                tabs()
            }
        }
    }
}

/**
 * The status filter as a labelled menu button, "Filter: All": the choice is named on the button itself, the three choices open under it.
 */
@Composable
private fun FilterMenu(labels: List<String>, selected: Int, pattern: HomeCopy, onSelect: (Int) -> Unit) {
    val colors = QhTheme.colors
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier
                .heightIn(min = 48.dp)
                .clip(QhTheme.shapes.full)
                .clickable(role = Role.Button) { open = true }
                .padding(horizontal = QhSpacing.x2),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(QhSpacing.x1),
        ) {
            Icon(Icons.Rounded.FilterList, contentDescription = null, tint = colors.primary, modifier = Modifier.size(QhSpacing.iconBar))
            Text(
                pattern.filterMenu(labels[selected]),
                style = QhTheme.type.callout,
                color = colors.primary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = colors.primary, modifier = Modifier.size(QhSpacing.iconBar))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            labels.forEachIndexed { index, label ->
                DropdownMenuItem(
                    text = { Text(label, style = QhTheme.type.body, color = colors.ink) },
                    leadingIcon = {
                        if (index == selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.primary)
                    },
                    onClick = {
                        open = false
                        onSelect(index)
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
    }
}

/**
 * The first result for `2:255`: "Al-Baqarah · ayah 255 -> Open". Opens the reader scrolled to that
 * ayah. Takes part in the shared element transition only when no row of the same surah does.
 */
@Composable
internal fun SmartResultCard(
    result: SmartResultUi,
    copy: HomeCopy,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = QhTheme.colors
    val row = result.row
    val origin = Origin.SEARCH
    val title = copy.smartTitle(row.name, result.ayah)
    QhCard(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { contentDescription = "$title. ${copy.smartOpen}" }
            .then(
                if (result.sharesElements) {
                    Modifier.sharedBoundsKey(SharedKeys.surahContainer(origin, row.number), SharedResize.Remeasure)
                } else {
                    Modifier
                },
            ),
        onClick = onOpen,
        contentPadding = PaddingValues(horizontal = QhSpacing.card, vertical = QhSpacing.x3),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
            SurahNumberBadge(
                number = row.number,
                status = row.status,
                learnedFraction = row.learnedFraction,
                modifier = if (result.sharesElements) {
                    Modifier.sharedElementKey(SharedKeys.surahBadge(origin, row.number))
                } else {
                    Modifier
                },
            )
            Column(Modifier.weight(1f)) {
                Text(title, style = QhTheme.type.title2, color = colors.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(copy.smartOpen, style = QhTheme.type.callout, color = colors.primary, maxLines = 1)
            }
            Icon(
                Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(QhSpacing.iconBar),
            )
        }
    }
}

/** What the list says when nothing is in it: no search result, or no surah with the chosen status. */
@Composable
internal fun ListEmptyState(
    isSearching: Boolean,
    filter: SurahFilter,
    copy: HomeCopy,
    modifier: Modifier = Modifier,
    /** Replaces the hint of an empty search (the "Juz" tab hints at juz numbers, not at surah names). */
    searchBody: String? = null,
    /** What was typed: the title of the empty search names it. */
    query: String = "",
    /** The button "Clear search" of the empty search. */
    onClearSearch: () -> Unit = {},
) {
    if (isSearching) {
        // The state "Search, empty": a symbol (never a drawing), the query in the title, one button.
        StateView(
            StateScreen.SEARCH,
            StateKind.EMPTY,
            modifier = modifier.padding(top = QhSpacing.x8),
            title = rememberStateCopy().searchEmpty(query.trim()),
            message = searchBody ?: copy.noResultsBody,
        ) { onClearSearch() }
        return
    }
    val (title, body) = when (filter) {
        SurahFilter.Learning -> copy.emptyLearningTitle to copy.emptyLearningBody
        else -> copy.emptyLearnedTitle to copy.emptyLearnedBody
    }
    EmptyState(title = title, message = body, modifier = modifier.padding(top = QhSpacing.x8))
}
