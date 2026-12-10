package tj.app.quran_todo.ui.mushaf

import tj.app.quran_todo.ui.i18n.mushafFont
import tj.app.quran_todo.common.analytics.tracked
import tj.app.quran_todo.common.analytics.trackedValue
import androidx.compose.ui.input.pointer.pointerInput
import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import tj.app.quran_todo.ui.motion.orSnap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import tj.app.quran_todo.ui.adaptive.AdaptiveWidths
import tj.app.quran_todo.ui.adaptive.readableWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material3.Icon
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.Check
import androidx.compose.ui.semantics.selected
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.components.QhIconButton
import tj.app.quran_todo.ui.components.Skeleton
import tj.app.quran_todo.ui.i18n.GoToCopy
import tj.app.quran_todo.ui.i18n.PagesCopy
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.reader.components.AdaptiveActionBar
import tj.app.quran_todo.ui.reader.components.LabeledAction
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.components.AyahSkeleton
import tj.app.quran_todo.ui.components.LoadingGateBox
import tj.app.quran_todo.ui.states.StateAction
import tj.app.quran_todo.ui.states.StateKind
import tj.app.quran_todo.ui.states.StateScreen
import tj.app.quran_todo.ui.states.StateView
import tj.app.quran_todo.ui.theme.QhTheme
import tj.app.quran_todo.ui.theme.tabular

/** Height of the button row of the top margin, below the status bar, at the normal text size. */
internal val MushafBarRowHeight = 64.dp

/**
 * The button row grows with the text size: its two lines (the surah name in title2, 25 sp a line, and the place in callout, 21 sp)
 * and 8 dp above and below must fit, or the place line ran into the first line of the page at the largest sizes. 64 dp at the
 * normal size. The page starts under this height ([MushafScreen]).
 */
internal fun mushafBarRowHeight(fontScale: Float): Dp = maxOf(MushafBarRowHeight, ((25f + 21f) * fontScale + 16f).dp)

/** Height of the bottom margin (the page number), above the navigation bar. */
internal val MushafFootHeight = 40.dp

/** The solid bottom bar with the margins on (UX26 P0-6): zoom, the page number and the focus button sit in it, never over the page. */
internal val MushafBottomBarHeight = 56.dp

/** Height of the bottom margin in focus: just the page number. */
internal val MushafFocusFootHeight = 28.dp

/** The gap above a page in focus, under the status bar. */
internal val FocusTopGap = 4.dp

/**
 * The top margin of a page of the mushaf: back, the surah of the first line with "Juz 2 · Hizb 3" under it, and the actions: listen,
 * "Check yourself", and the switch to the text. It is paper (the colour of the page), so the page never shows through; the tap on
 * the page hides it and shows it again.
 */
@Composable
internal fun MushafTopBar(
    surahName: String,
    place: String,
    playing: Boolean,
    checking: Boolean,
    backLabel: String,
    listenLabel: String,
    pauseLabel: String,
    checkLabel: String,
    textLabel: String,
    moreLabel: String,
    goTo: GoToCopy,
    onBack: () -> Unit,
    onPlay: () -> Unit,
    onCheck: () -> Unit,
    onText: () -> Unit,
    /** The zoom switch is in «⋯» too (as on iOS): its label, state and toggle. */
    zoomLabel: String,
    zoomOn: Boolean,
    onZoomToggle: () -> Unit,
    /** «По памяти»: read aloud from memory, the ayahs hidden (null: not offered); the ends to choose from, with their labels. */
    memoryLabel: String? = null,
    /** «Текст виден»: the voice goes with the text that stays (null: not offered); the ends to choose from, and the entry that first finds the place. */
    followLabel: String? = null,
    followEnds: List<Pair<FollowScope, String>> = emptyList(),
    onFollow: (FollowScope) -> Unit = {},
    locateLabel: String? = null,
    onLocate: () -> Unit = {},
    memoryEnds: List<Pair<MemoryEnd, String>> = emptyList(),
    onMemory: (MemoryEnd) -> Unit = {},
    /** «Без голоса» under the ends: starts the tap check ([onCheck]); null hides it. */
    noVoiceLabel: String? = null,
    /** The tap on the surah name: opens the sheet "Go to". */
    onGoTo: () -> Unit,
    /** «Вид» (wide windows only): the modes offered with their labels, the one on screen and what a pick does; null label hides the menu. */
    viewLabel: String? = null,
    viewModes: List<Pair<MushafViewMode, String>> = emptyList(),
    viewMode: MushafViewMode? = null,
    onViewMode: (MushafViewMode) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = QhTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            // The bar sits over the page: a touch on its empty part must not reach the page behind it.
            .pointerInput(Unit) { }
            .drawBehind {
                drawRect(colors.readerBg)
                drawLine(
                    color = colors.hairline,
                    start = Offset(0f, size.height - 0.5.dp.toPx()),
                    end = Offset(size.width, size.height - 0.5.dp.toPx()),
                    strokeWidth = 1.dp.toPx(),
                )
            }
            .statusBarsPadding(),
    ) {
        // On a narrow phone or with a large font the labels under the icons give way to the surah name (AdaptiveActionBar).
        AdaptiveActionBar(
            modifier = Modifier
                // The bar spans the window; on a wide one its controls stay grouped in a reading-width row.
                .readableWidth(AdaptiveWidths.reading)
                .height(mushafBarRowHeight(LocalDensity.current.fontScale))
                .padding(horizontal = 4.dp),
            leading = {
                val embedded = tj.app.quran_todo.ui.adaptive.LocalPaneEmbedded.current
                val listButton = tj.app.quran_todo.ui.adaptive.LocalPaneListButton.current
                when {
                    // A pane of the Quran tab: «Суры» slides the list in (tablet upright); beside the list there is no way back.
                    embedded && listButton != null -> tj.app.quran_todo.ui.reader.components.SurahsButton(
                        label = tj.app.quran_todo.ui.i18n.rememberPanesCopy().surahsButton,
                        onClick = tracked("mushaf_top_bar_surahs", listButton),
                    )
                    embedded -> androidx.compose.foundation.layout.Spacer(Modifier.size(4.dp))
                    else -> QhIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = backLabel,
                        onClick = tracked("mushaf_top_bar_back", onBack),
                        filled = false,
                    )
                }
            },
            title = {
            Column(
                Modifier
                    .padding(start = QhSpacing.x1),
                verticalArrangement = Arrangement.Center,
            ) {
                Row(
                    Modifier
                        .pressable(onClick = tracked("mushaf_top_bar_go_to", onGoTo), shape = RoundedCornerShape(8.dp), onClickLabel = goTo.title, enabled = !checking),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = surahName,
                        style = QhTheme.type.title2,
                        color = colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .semantics { heading() },
                    )
                    Icon(
                        imageVector = Icons.Rounded.ArrowDropDown,
                        contentDescription = null,
                        tint = colors.inkSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Text(
                    text = place,
                    style = QhTheme.type.callout.tabular(),
                    color = colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            },
            actions = {
                // As on iOS: «Aa» (the view of the reading) and «⋯»; listen and «by heart» are in the menu.
                if (viewLabel != null && viewModes.isNotEmpty()) {
                    var viewOpen by remember { mutableStateOf(false) }
                    Box {
                        QhIconButton(
                            icon = Icons.Rounded.ViewColumn,
                            contentDescription = viewLabel,
                            onClick = tracked("mushaf_top_bar_view_open") { viewOpen = true },
                            filled = false,
                            enabled = !checking,
                        )
                        DropdownMenu(expanded = viewOpen, onDismissRequest = { viewOpen = false }) {
                            for ((mode, label) in viewModes) {
                                val chosen = mode == viewMode
                                DropdownMenuItem(
                                    text = { Text(label, style = QhTheme.type.body, color = colors.ink) },
                                    trailingIcon = if (chosen) {
                                        { Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp)) }
                                    } else {
                                        null
                                    },
                                    modifier = Modifier.semantics { selected = chosen },
                                    onClick = tracked("mushaf_view_mode_" + mode.name.lowercase()) { viewOpen = false; onViewMode(mode) },
                                )
                            }
                        }
                    }
                }
                Box(
                    Modifier
                        .size(QhSpacing.minTouch)
                        .pressable(onClick = tracked("mushaf_top_bar_text", onText), enabled = !checking, shape = CircleShape)
                        .semantics { contentDescription = textLabel },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = "Aa", style = QhTheme.type.title2, color = colors.ink, maxLines = 1, modifier = Modifier.clearAndSetSemantics { })
                }
                var menuOpen by remember { mutableStateOf(false) }
                Box {
                    QhIconButton(
                        icon = Icons.Rounded.MoreVert,
                        contentDescription = moreLabel,
                        onClick = tracked("mushaf_top_bar_menu_open") { menuOpen = true },
                        filled = false,
                        enabled = !checking,
                    )
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(if (playing) pauseLabel else listenLabel, style = QhTheme.type.body, color = colors.ink) },
                            leadingIcon = {
                                Icon(
                                    if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = colors.inkSecondary,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            onClick = tracked("mushaf_top_bar_menu_open_2") { menuOpen = false; onPlay() },
                        )
                        DropdownMenuItem(
                            text = { Text(zoomLabel, style = QhTheme.type.body, color = colors.ink) },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.ZoomIn,
                                    contentDescription = null,
                                    tint = if (zoomOn) colors.primary else colors.inkSecondary,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            trailingIcon = if (zoomOn) {
                                { Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp)) }
                            } else {
                                null
                            },
                            modifier = Modifier.semantics { selected = zoomOn },
                            onClick = tracked("mushaf_top_bar_menu_open_4") { menuOpen = false; onZoomToggle() },
                        )
                        if (followLabel != null) {
                            Row(
                                Modifier.padding(horizontal = 12.dp).padding(top = 8.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(Icons.Rounded.Mic, contentDescription = null, tint = colors.inkSecondary, modifier = Modifier.size(20.dp))
                                Text(followLabel, style = QhTheme.type.label, color = colors.inkSecondary)
                            }
                            for ((scope, label) in followEnds) {
                                DropdownMenuItem(
                                    text = { Text(label, style = QhTheme.type.body, color = colors.ink) },
                                    modifier = Modifier.padding(start = 32.dp),
                                    onClick = tracked("mushaf_start_follow_" + scope.name.lowercase()) { menuOpen = false; onFollow(scope) },
                                )
                            }
                            if (locateLabel != null) {
                                DropdownMenuItem(
                                    text = { Text(locateLabel, style = QhTheme.type.body, color = colors.ink) },
                                    modifier = Modifier.padding(start = 32.dp),
                                    onClick = tracked("mushaf_start_follow_locate") { menuOpen = false; onLocate() },
                                )
                            }
                        }
                        if (memoryLabel != null) {
                            // A header and the ends to choose from under it.
                            Row(
                                Modifier.padding(horizontal = 12.dp).padding(top = 8.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(Icons.Rounded.Mic, contentDescription = null, tint = colors.inkSecondary, modifier = Modifier.size(20.dp))
                                Text(memoryLabel, style = QhTheme.type.label, color = colors.inkSecondary)
                            }
                            for ((end, label) in memoryEnds) {
                                DropdownMenuItem(
                                    text = { Text(label, style = QhTheme.type.body, color = colors.ink) },
                                    modifier = Modifier.padding(start = 32.dp),
                                    onClick = tracked(
                                        when (end) {
                                            MemoryEnd.Page -> "mushaf_start_memory_page"
                                            MemoryEnd.Surah -> "mushaf_start_memory_surah"
                                            MemoryEnd.Juz -> "mushaf_start_memory_juz"
                                        },
                                    ) { menuOpen = false; onMemory(end) },
                                )
                            }
                            // The tap check, without the microphone: the same mode, only the answers are given by touch.
                            if (noVoiceLabel != null) {
                                DropdownMenuItem(
                                    text = { Text(noVoiceLabel, style = QhTheme.type.body, color = colors.ink) },
                                    modifier = Modifier.padding(start = 32.dp),
                                    onClick = tracked("mushaf_memory_no_voice") { menuOpen = false; onCheck() },
                                )
                            }
                        }
                    }
                }
            },
        )
    }
}

/** The page number in the bottom margin, between two thin lines (a printed mushaf has it there). */
@Composable
internal fun MushafFoot(page: Int, modifier: Modifier = Modifier, height: Dp = MushafFootHeight, solid: Boolean = false) {
    val colors = QhTheme.colors
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .then(
                if (solid) {
                    Modifier
                        .background(colors.readerBg)
                        .drawBehind { drawLine(colors.hairline, Offset(0f, 0.5.dp.toPx()), Offset(size.width, 0.5.dp.toPx()), strokeWidth = 1.dp.toPx()) }
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
            Box(Modifier.width(28.dp).height(1.dp).background(colors.gold.copy(alpha = 0.6f)))
            // The number changes with a 0.2 s cross-fade (snap with reduced motion).
            Crossfade(targetState = page, animationSpec = tween<Float>(200).orSnap(), label = "page number") { number ->
                Text(text = number.toString(), style = QhTheme.type.callout.tabular(), color = colors.inkSecondary)
            }
            Box(Modifier.width(28.dp).height(1.dp).background(colors.gold.copy(alpha = 0.6f)))
        }
    }
}

/** What a page shows while its layout and font are on the way: the skeleton of ayahs, after the rule of waiting. */
@Composable
internal fun PageSkeleton(modifier: Modifier = Modifier) {
    // The rule of waiting: nothing for 300 ms (a page that is ready at once never flashes), then lines of ayahs on paper.
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        LoadingGateBox(loading = true, skeleton = { AyahSkeleton(lines = 5) }) {}
    }
}

/**
 * The page is not on the phone and cannot be fetched: "Page not loaded. The internet is needed once", with "Retry" and "Open as text"
 * (the text of the Quran is always there).
 */
@Composable
internal fun PageMissing(
    copy: PagesCopy,
    onRetry: () -> Unit,
    onOpenText: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // A reading error gets a symbol, never a drawing (the reader has none): "The pages did not load" with "Retry" and "Read as text".
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        StateView(StateScreen.MUSHAF, StateKind.ERROR) { action ->
            if (action == StateAction.RETRY) onRetry() else onOpenText()
        }
    }
}

/** The small muted button of the foot that gives the page more room (focus); it sits on the line of the page number. */
@Composable
internal fun MushafFocusButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(MushafFootHeight)
            .pressable(onClick = onClick, shape = RoundedCornerShape(20.dp), onClickLabel = label),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.OpenInFull,
            contentDescription = label,
            tint = QhTheme.colors.inkSecondary.copy(alpha = 0.7f),
            modifier = Modifier.size(18.dp),
        )
    }
}

/** The faint pill that tells how to bring the bar back; it fades in and out and lets every touch through. */
@Composable
internal fun FocusHint(visible: Boolean, text: String, top: Dp, modifier: Modifier = Modifier) {
    val colors = QhTheme.colors
    AnimatedVisibility(
        visible = visible,
        modifier = modifier.padding(top = top, start = QhSpacing.screen, end = QhSpacing.screen),
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        Text(
            text = text,
            style = QhTheme.type.label,
            color = colors.inkSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .background(colors.surface, RoundedCornerShape(50))
                .border(1.dp, colors.hairline, RoundedCornerShape(50))
                .padding(horizontal = 14.dp, vertical = 6.dp),
        )
    }
}

/** Hides the status bar while the page is in focus; it comes back when focus ends and when the screen goes. A swipe shows it for a moment. */
@Composable
internal fun SystemBarsFocusEffect(hidden: Boolean) {
    val view = LocalView.current
    DisposableEffect(hidden, view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        if (hidden && controller != null) {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.statusBars())
        }
        onDispose { controller?.show(WindowInsetsCompat.Type.statusBars()) }
    }
}

/**
 * «Aa» of the pages (stage 3): the same five rows of the view of reading as in the text reader, with «Страницы» ticked, and the zoom
 * switch. A text view hands over to the text reader; «По одному аяту» to «Листать». The page is printed in its own font, so the link
 * «Шрифт и оформление» is not here (owner 2026-12-03); the printed font itself is chosen here ([MushafEdition], owner 2026-12-03:
 * like Tarteel), applied at once: the open page is drawn again in it as soon as its font is there.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun MushafViewSheet(
    copy: tj.app.quran_todo.ui.i18n.ReadingCopy,
    zoomLabel: String,
    zoomOn: Boolean,
    onZoomChange: (Boolean) -> Unit,
    voice: tj.app.quran_todo.ui.i18n.ReaderVoiceCopy,
    choice: tj.app.quran_todo.common.mushaf.MushafFontChoice,
    onChoice: (tj.app.quran_todo.common.mushaf.MushafFontChoice) -> Unit,
    fullWidth: Boolean,
    onFullWidth: (Boolean) -> Unit,
    onPick: (tj.app.quran_todo.ui.reader.ReaderView) -> Unit,
    onOneByOne: () -> Unit,
    onDismiss: () -> Unit,
) {
    tj.app.quran_todo.ui.components.QhSheet(onDismiss = onDismiss, scrollable = true) {
        Column(verticalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
            tj.app.quran_todo.ui.reader.components.SheetTitle(copy.viewTitle)
            tj.app.quran_todo.ui.components.QhCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                tj.app.quran_todo.ui.reader.ReaderView.Offered.forEachIndexed { index, option ->
                    if (index > 0) tj.app.quran_todo.ui.components.QhRowDivider(startIndent = QhSpacing.card)
                    tj.app.quran_todo.ui.reader.components.ViewRow(
                        text = copy.view(option),
                        selected = option == tj.app.quran_todo.ui.reader.ReaderView.PAGES,
                        onClick = tracked("mushaf_view_sheet_pick") { onPick(option) },
                    )
                }
                tj.app.quran_todo.ui.components.QhRowDivider(startIndent = QhSpacing.card)
                tj.app.quran_todo.ui.reader.components.ViewRow(text = copy.viewOneByOne, selected = false, onClick = tracked("mushaf_view_sheet_one_by_one", onOneByOne))
            }
            Column(verticalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
                tj.app.quran_todo.ui.components.QhSectionHeader(voice.mushafFontTitle, Modifier.padding(horizontal = QhSpacing.x1))
                MushafFontCards(voice, choice, onChoice)
                androidx.compose.material3.Text(
                    voice.mushafFontNote,
                    style = QhTheme.type.callout,
                    color = QhTheme.colors.inkSecondary,
                    modifier = Modifier.padding(horizontal = QhSpacing.x1),
                )
            }
            tj.app.quran_todo.ui.components.QhCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                tj.app.quran_todo.ui.components.QhSwitchRow(title = zoomLabel, checked = zoomOn, onCheckedChange = trackedValue("mushaf_view_sheet_zoom_change", onZoomChange))
                tj.app.quran_todo.ui.components.QhRowDivider(startIndent = QhSpacing.card)
                tj.app.quran_todo.ui.components.QhSwitchRow(title = voice.mushafFullWidth, checked = fullWidth, onCheckedChange = trackedValue("mushaf_full_width", onFullWidth))
            }
            // M5: the similar marks live here too, so the colour mode can be turned on from the pages.
            tj.app.quran_todo.ui.components.QhCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                tj.app.quran_todo.ui.similar.SimilarMarksModeControl()
            }
        }
    }
}
