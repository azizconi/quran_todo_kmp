@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package tj.app.quran_todo.ui.feed

import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.flow.distinctUntilChanged
import tj.app.quran_todo.common.analytics.AnalyticsValues
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhSearchField
import tj.app.quran_todo.ui.components.QhSheet
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.haptics.LocalHaptics
import tj.app.quran_todo.ui.i18n.FeedCopy
import tj.app.quran_todo.ui.i18n.GoToCopy
import tj.app.quran_todo.ui.i18n.ayahCountLabel
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.reader.components.rememberSheetCloser
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

private val RowHeight = 44.dp
private const val VisibleRows = 5

/**
 * The picker «Перейти» of «Листать» (mockup ScrollPicker): a search field («Сура или номер, например 2:255»), the chips «Начало суры /
 * Где остановились / Аят дня», two wheels «Сура | Аят», the line «Аль-Бакара · 286 аятов · джуз 3» and the button «Листать с 2:255».
 * It starts on [currentSurah]:[currentAyah]; the button reports the place through [onGo] and closes the sheet.
 */
@Composable
internal fun ScrollPickerSheet(
    surahNames: List<tj.app.quran_todo.ui.feed.FeedSurahName>,
    currentSurah: Int,
    currentAyah: Int,
    resumeIndex: Int?,
    copy: FeedCopy,
    goTo: GoToCopy,
    onGo: (PickerTarget) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = QhTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val close = rememberSheetCloser(sheetState, onDismiss)
    var surah by rememberSaveable { mutableIntStateOf(currentSurah.coerceIn(1, 114)) }
    var ayah by rememberSaveable { mutableIntStateOf(FeedPicker.clampAyah(currentSurah, currentAyah)) }
    // Bumped when the place is set from outside the wheels (a chip, the search), so the wheels scroll to it.
    var jump by rememberSaveable { mutableIntStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    val names = remember(surahNames) {
        surahNames.ifEmpty { (1..114).map { FeedSurahName(it, "№ $it") } }
    }
    val nameOf = { number: Int -> names.firstOrNull { it.number == number }?.name ?: "№ $number" }
    val place = remember(resumeIndex) { FeedPicker.placeOf(resumeIndex) }
    fun setPlace(target: PickerTarget) {
        surah = target.surah
        ayah = FeedPicker.clampAyah(target.surah, target.ayah)
        jump++
    }

    QhSheet(onDismiss = onDismiss, sheetState = sheetState, analyticsName = AnalyticsValues.SHEET_GO_TO) {
        Column(Modifier.imePadding().padding(bottom = QhSpacing.x2)) {
            Box(Modifier.fillMaxWidth().heightIn(min = 54.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = goTo.title,
                    style = QhTheme.type.title2,
                    color = colors.ink,
                    modifier = Modifier.semantics { heading() },
                )
                Box(
                    Modifier
                        .align(Alignment.CenterEnd)
                        .size(QhSpacing.minTouch)
                        .clip(CircleShape)
                        .pressable(onClick = tracked("set_place_close", close), shape = CircleShape, onClickLabel = copy.close)
                        .semantics { contentDescription = copy.close },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.ink, modifier = Modifier.size(20.dp))
                }
            }
            QhSearchField(
                value = query,
                onValueChange = {
                    query = it
                    FeedPicker.resolve(it, names)?.let(::setPlace)
                },
                placeholder = copy.goSearchHint,
                clearContentDescription = goTo.clearSearch,
            )
            FlowRow(
                Modifier.padding(top = QhSpacing.x2),
                horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2),
            ) {
                PickerChip(copy.chipStart, enabled = true, onClick = tracked("scroll_picker_chip_start") { setPlace(FeedPicker.startOf(surah)) })
                PickerChip(copy.chipPlace, enabled = place != null, onClick = tracked("scroll_picker_chip_place") { place?.let(::setPlace) })
                PickerChip(copy.chipDay, enabled = true, onClick = tracked("scroll_picker_chip_day") { setPlace(FeedPicker.dayAyah()) })
            }
            Row(Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, top = QhSpacing.x4)) {
                Text(goTo.surah, style = QhTheme.type.label, color = colors.inkSecondary, modifier = Modifier.weight(1f))
                Text(goTo.ayah, style = QhTheme.type.label, color = colors.inkSecondary, textAlign = TextAlign.Center, modifier = Modifier.width(96.dp))
            }
            Row(Modifier.fillMaxWidth().height(RowHeight * VisibleRows)) {
                Wheel(
                    count = 114,
                    selected = surah - 1,
                    jump = jump,
                    description = goTo.surah,
                    modifier = Modifier.weight(1f),
                    onSelect = { index ->
                        val number = index + 1
                        if (number != surah) {
                            surah = number
                            ayah = FeedPicker.clampAyah(number, ayah)
                        }
                    },
                ) { index, near ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${index + 1}", style = QhTheme.type.callout, color = colors.inkTertiary, modifier = Modifier.width(36.dp))
                        Text(
                            nameOf(index + 1),
                            style = QhTheme.type.body,
                            fontWeight = if (near == 0) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (near == 0) colors.ink else colors.inkSecondary,
                            maxLines = 1,
                        )
                    }
                }
                // The ayah wheel is rebuilt for a surah with another number of ayahs.
                key(surah) {
                    Wheel(
                        count = FeedPicker.ayahCount(surah),
                        selected = ayah - 1,
                        jump = jump,
                        description = goTo.ayah,
                        modifier = Modifier.width(96.dp),
                        onSelect = { index -> ayah = index + 1 },
                    ) { index, near ->
                        Text(
                            "${index + 1}",
                            style = QhTheme.type.body,
                            fontWeight = if (near == 0) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (near == 0) colors.ink else colors.inkSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            Text(
                text = copy.goInfo(nameOf(surah), ayahCountLabel(FeedPicker.ayahCount(surah), copy.language), FeedPicker.juzOf(surah, ayah)),
                style = QhTheme.type.callout,
                color = colors.inkSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = QhSpacing.x3),
            )
            QhButton(
                text = copy.goButton("$surah:$ayah"),
                onClick = tracked("set_place_go") {
                    onGo(PickerTarget(surah, ayah))
                    close()
                },
                modifier = Modifier.fillMaxWidth().padding(top = QhSpacing.x3),
            )
        }
    }
}

/** A tonal chip of the row under the field; the visible pill is 40 dp, the touch target 48 dp. */
@Composable
private fun PickerChip(text: String, enabled: Boolean, onClick: () -> Unit) {
    val colors = QhTheme.colors
    Box(
        Modifier
            .heightIn(min = QhSpacing.minTouch)
            .pressable(onClick = onClick, enabled = enabled, shape = QhTheme.shapes.full, highlight = false),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = QhTheme.type.callout.copy(fontWeight = FontWeight.SemiBold),
            color = if (enabled) colors.primary else colors.inkTertiary,
            modifier = Modifier
                .clip(QhTheme.shapes.full)
                .background(if (enabled) colors.primaryContainer else colors.surfaceMuted)
                .padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}

/**
 * One wheel: a snapping list of [count] rows of 44 dp with the chosen one in the middle band; the rows above and below fade out.
 * [selected] (0-based) is the value; [onSelect] is called when a scroll comes to rest on another row. [jump] changes when the value
 * was set from outside, so the wheel scrolls to it.
 */
@Composable
private fun Wheel(
    count: Int,
    selected: Int,
    jump: Int,
    description: String,
    modifier: Modifier,
    onSelect: (Int) -> Unit,
    row: @Composable (index: Int, near: Int) -> Unit,
) {
    val colors = QhTheme.colors
    val haptics = LocalHaptics.current
    val state = rememberLazyListState(initialFirstVisibleItemIndex = selected.coerceIn(0, (count - 1).coerceAtLeast(0)))
    val pad = RowHeight * (VisibleRows / 2)
    val centered by remember(state) { derivedStateOf { state.centeredIndex(count) } }
    // The value set from outside: scroll to it (the wheel itself reports back only when its own scroll comes to rest).
    LaunchedEffect(jump, selected) {
        if (!state.isScrollInProgress && centered != selected) state.animateScrollToItem(selected.coerceIn(0, count - 1))
    }
    LaunchedEffect(state) {
        snapshotFlow { state.isScrollInProgress to centered }
            .distinctUntilChanged()
            .collect { (moving, index) ->
                if (!moving && index != selected) onSelect(index)
            }
    }
    LaunchedEffect(state) {
        snapshotFlow { centered }.distinctUntilChanged().collect { if (state.isScrollInProgress) haptics.perform(HapticKind.Tick) }
    }
    Box(modifier.semantics { this.contentDescription = description; stateDescription = "${selected + 1}" }) {
        Box(
            Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .height(RowHeight)
                .clip(QhTheme.shapes.md)
                .background(colors.surfaceMuted),
        )
        LazyColumn(
            state = state,
            modifier = Modifier
                .fillMaxWidth()
                .height(RowHeight * VisibleRows)
                .nestedScroll(ConsumeWheelScroll)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(
                        Brush.verticalGradient(0f to Color.Transparent, 0.22f to Color.Black, 0.78f to Color.Black, 1f to Color.Transparent),
                        blendMode = BlendMode.DstIn,
                    )
                },
            contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = pad),
            flingBehavior = rememberSnapFlingBehavior(state),
        ) {
            itemsIndexed(List(count) { it }) { index, _ ->
                val near = kotlin.math.abs(index - centered)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(RowHeight)
                        .alpha(if (near == 0) 1f else if (near == 1) 0.6f else 0.32f),
                    contentAlignment = Alignment.CenterStart,
                ) { row(index, near) }
            }
        }
    }
}

/** The row nearest to the middle of the wheel. */
private fun LazyListState.centeredIndex(count: Int): Int {
    val info = layoutInfo
    val middle = (info.viewportStartOffset + info.viewportEndOffset) / 2
    val nearest = info.visibleItemsInfo.minByOrNull { kotlin.math.abs(it.offset + it.size / 2 - middle) }
    return (nearest?.index ?: firstVisibleItemIndex).coerceIn(0, (count - 1).coerceAtLeast(0))
}

/** A fling at the end of a wheel must not pass on to the sheet and dismiss it. */
private val ConsumeWheelScroll = object : NestedScrollConnection {
    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity = available
}
