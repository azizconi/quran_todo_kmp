package tj.app.quran_todo.ui.today

import androidx.compose.ui.platform.LocalContext
import tj.app.quran_todo.ayahnotif.AyahNotifAndroid
import tj.app.quran_todo.ayahnotif.AyahNotifOffer
import tj.app.quran_todo.ayahnotif.AyahNotifOfferCard
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.KoinExperimentalAPI
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.components.QhCard
import tj.app.quran_todo.ui.components.QhLargeTopBar
import tj.app.quran_todo.ui.components.QhSwitchRow
import tj.app.quran_todo.ui.components.LoadingGateBox
import tj.app.quran_todo.ui.components.Skeleton
import tj.app.quran_todo.ui.states.StateKind
import tj.app.quran_todo.ui.states.StateScreen
import tj.app.quran_todo.ui.states.StateView
import tj.app.quran_todo.ui.undo.UndoBar
import tj.app.quran_todo.ui.undo.UndoKind
import tj.app.quran_todo.ui.undo.rememberUndoHandle
import tj.app.quran_todo.ui.components.rememberQhTopBarState
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.haptics.LocalHaptics
import tj.app.quran_todo.ui.home.HomeUi
import tj.app.quran_todo.ui.home.HomeUiViewModel
import tj.app.quran_todo.ui.i18n.TodayCopy
import tj.app.quran_todo.ui.i18n.rememberTodayCopy
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.orSnap
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * The root of the Today tab: the large title with the date line and the "Edit" action, the horizon band, the goal strip (a tap opens
 * the goals sheet), the cards in the person's order (Continue shows the real line of the mushaf), the card of the season and the
 * one-time tip. The edit mode makes the cards wiggle with a minus each, lets a long press drag them, and ends with "Add a card" and
 * the switch of the tab itself.
 *
 * [contentPadding] is the space the shell reserves (the bar, the mini player); the screen is a lazy column that honors it.
 */
@OptIn(KoinExperimentalAPI::class)
@Composable
fun TodayScreen(
    actions: TodayActions,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    viewModel: TodayViewModel = koinViewModel(),
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val copy = rememberTodayCopy()
    val language = LocalAppLanguage.current
    val homeViewModel = koinViewModel<HomeUiViewModel>()
    LaunchedEffect(language) { homeViewModel.setLanguage(language) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { homeViewModel.onResume() }
    // Frozen while another screen is on top, so the cards do not change under a shared element animation.
    val home by homeViewModel.ui.collectAsStateWithLifecycle(minActiveState = Lifecycle.State.RESUMED)

    val colors = QhTheme.colors
    val haptics = LocalHaptics.current
    val density = LocalDensity.current
    val stackedText = density.fontScale >= 1.5f
    val editing = ui.editing

    val listState = rememberLazyListState()
    val topBarState = rememberQhTopBarState(listState)
    val statusBarTop = WindowInsets.statusBars.getTop(density)
    val estimatedBarPx = statusBarTop + with(density) { (56.dp + QhTheme.type.display.lineHeight.toDp() + QhSpacing.x2).roundToPx() }
    var expandedBarPx by remember { mutableIntStateOf(estimatedBarPx) }
    val topPadding = with(density) { expandedBarPx.toDp() } + contentPadding.calculateTopPadding() + QhSpacing.x2

    // "Card removed · Undo" (movement no. 29): the card goes at once and can be taken back until the window ends.
    val undo = rememberUndoHandle<RemovedCard>(UndoKind.CARD, onRestore = { viewModel.restoreCard(it.id, it.index, it.source) })
    val removeWithUndo: (TodayCardId, String) -> Unit = { id, source ->
        val index = ui.cards.indexOf(id).coerceAtLeast(0)
        viewModel.removeCard(id, source)
        undo.offer(RemovedCard(id, index, source), source)
    }

    var goalsOpen by rememberSaveable { mutableStateOf(false) }
    // The one offer of the ayah notifications (AYAH_NOTIFICATIONS_PLAN §4, §9.2): right after a goal of the day is met, from the third open day.
    val appContext = LocalContext.current.applicationContext
    val ayahNotifPrefs = remember { AyahNotifAndroid.prefs(appContext) }
    var ayahNotifOffer by rememberSaveable { mutableStateOf(false) }
    val goalMetToday = ui.strip.rings.any { it.satisfied && it.current > 0 }
    LaunchedEffect(goalMetToday) {
        if (goalMetToday && !ayahNotifOffer) {
            ayahNotifOffer = AyahNotifOffer.shouldOffer(
                settings = ayahNotifPrefs.settings.value,
                offerAnswered = ayahNotifPrefs.offerAnswered,
                openDays = ayahNotifPrefs.openDays,
                justFinished = true,
                onboardingDone = true,
                lessonReminderAskedToday = false,
                language = language,
            )
        }
    }
    var addOpen by rememberSaveable { mutableStateOf(false) }

    val reorder = rememberTodayReorder(listState, ui.cards) { from, to -> viewModel.moveCard(from, to, SourceEdit) }
    val displayed = reorder.order(ui.cards)
    val dragging = reorder.dragged != null
    LaunchedEffect(dragging) { if (dragging) reorder.autoScroll(expandedBarPx.toFloat()) }

    // Motion 7: a tick on entering the edit mode, however it was entered (the button, the long-press menu, the accessibility action).
    var wasEditing by remember { mutableStateOf(editing) }
    LaunchedEffect(editing) {
        if (editing && !wasEditing) haptics.perform(HapticKind.Tick)
        wasEditing = editing
    }

    BackHandler(enabled = editing) { viewModel.finishEditing() }
    // Nothing left to add: the sheet closes by itself.
    LaunchedEffect(ui.addable.isEmpty(), addOpen) { if (addOpen && ui.addable.isEmpty() && ui.cards.isNotEmpty()) addOpen = false }

    Box(modifier.fillMaxSize().background(colors.bg)) {
        LazyColumn(
            state = listState,
            userScrollEnabled = !dragging,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = QhSpacing.screen,
                end = QhSpacing.screen,
                top = topPadding,
                bottom = contentPadding.calculateBottomPadding() + QhSpacing.x6,
            ),
            verticalArrangement = Arrangement.spacedBy(QhSpacing.x3),
        ) {
            if (!ui.loaded) {
                item(key = "loading") {
                    // The rule of waiting: nothing for 300 ms, then the placeholder, after 5 s the line "Loading...".
                    LoadingGateBox(loading = true, skeleton = { Skeleton(Modifier.fillMaxWidth().height(120.dp), QhTheme.shapes.lg) }) {}
                }
                return@LazyColumn
            }
            // The date sits under the large title and scrolls with the list; it may wrap at large text sizes.
            ui.date?.let { date ->
                item(key = "date") {
                    Text(
                        text = copy.dateLine(date.weekday, date.hijri),
                        style = QhTheme.type.callout,
                        color = colors.inkSecondary,
                        modifier = Modifier.padding(horizontal = QhSpacing.x1),
                    )
                }
            }
            item(key = "strip") {
                GoalStrip(
                    strip = ui.strip,
                    copy = copy,
                    celebrated = ui.allDoneCelebrated,
                    onCelebrated = viewModel::markAllDoneCelebrated,
                    onClick = {
                        haptics.perform(HapticKind.Tick)
                        goalsOpen = true
                    },
                    enabled = !editing,
                )
            }
            if (ui.empty) {
                item(key = "empty") {
                    EmptyToday(
                        copy = copy,
                        onHide = {
                            haptics.perform(HapticKind.Tick)
                            viewModel.setTodayTabVisible(false, SourceEmpty)
                            actions.todayTabVisibleChanged(false)
                        },
                        onAdd = { addOpen = true },
                    )
                }
            }
            items(displayed, key = { it.key }) { id ->
                TodayCardFrame(
                    id = id,
                    index = displayed.indexOf(id),
                    count = displayed.size,
                    ui = ui,
                    home = home,
                    homeViewModel = homeViewModel,
                    actions = actions,
                    copy = copy,
                    viewModel = viewModel,
                    reorder = reorder,
                    order = displayed,
                    onRemove = removeWithUndo,
                )
            }
            if (editing) {
                item(key = "add-card") {
                    QhButton(
                        text = copy.addCard,
                        onClick = { addOpen = true },
                        modifier = Modifier.fillMaxWidth(),
                        variant = QhButtonVariant.Tonal,
                        size = QhButtonSize.M,
                        icon = Icons.Rounded.Add,
                        haptic = HapticKind.Tick,
                    )
                }
                item(key = "tab-toggle") {
                    QhCard(contentPadding = PaddingValues(0.dp)) {
                        QhSwitchRow(
                            title = copy.showTabToggle,
                            checked = ui.tabs.todayVisible,
                            haptic = HapticKind.Tick,
                            onCheckedChange = { visible ->
                                viewModel.setTodayTabVisible(visible, SourceEdit)
                                actions.todayTabVisibleChanged(visible)
                            },
                        )
                    }
                }
            } else {
                if (ayahNotifOffer) {
                    item(key = "ayah-notif-offer") { AyahNotifOfferCard(onDone = { ayahNotifOffer = false }) }
                }
                item(key = "season") { TodaySeasonCard(actions) }
                if (ui.tipVisible) {
                    item(key = "tip") { TodayTip(copy = copy, onClose = viewModel::dismissTip) }
                }
            }
        }

        QhLargeTopBar(
            title = copy.title,
            state = topBarState,
            modifier = Modifier.onSizeChanged { size ->
                // Only an unscrolled bar is fully expanded.
                if (listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0) expandedBarPx = size.height
            },
            actions = {
                Box(
                    Modifier
                        .heightIn(min = QhSpacing.minTouch)
                        .clip(QhTheme.shapes.full)
                        .pressable(
                            onClick = { viewModel.toggleEditing() },
                            shape = QhTheme.shapes.full,
                        )
                        .padding(horizontal = QhSpacing.x4),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (editing) copy.done else copy.editScreen,
                        style = QhTheme.type.title2,
                        color = colors.primary,
                    )
                }
            },
        )

        UndoBar(
            handle = undo,
            kind = UndoKind.CARD,
            modifier = Modifier.align(Alignment.BottomCenter),
            itemName = { copy.cardTitle(it.id) },
            bottom = contentPadding.calculateBottomPadding() + QhSpacing.x2,
        )
    }

    if (goalsOpen) {
        GoalsSheet(
            ui = ui,
            copy = copy,
            viewModel = viewModel,
            onChangePlan = actions.openPlan,
            onOpenMyGoals = actions.openMyGoals,
            onMakeKhatm = actions.openKhatm,
            onDismiss = { goalsOpen = false },
        )
    }
    if (addOpen) {
        AddCardSheet(
            groups = ui.addable,
            copy = copy,
            onAdd = { viewModel.addCard(it, SourceSheet) },
            onOpenMyGoals = actions.openMyGoals,
            onDismiss = { addOpen = false },
        )
    }
}

/** No card is left: the state "Today, empty" (a symbol, never a drawing) with "Change the screen", and the quiet "Hide the Today tab". */
@Composable
private fun EmptyToday(copy: TodayCopy, onHide: () -> Unit, onAdd: () -> Unit) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        StateView(StateScreen.TODAY, StateKind.EMPTY) { onAdd() }
        QhButton(copy.emptyHide, onClick = onHide, variant = QhButtonVariant.Ghost, size = QhButtonSize.M, maxLines = 2)
    }
}

/**
 * One card of the list with everything the edit mode adds: the wiggle (an outline under reduced motion), the minus, the drag by long
 * press (scale 1.03 and a shadow while held), and, outside the edit mode, the long-press menu. The same actions are accessibility
 * actions of the card.
 */
@Composable
private fun LazyItemScope.TodayCardFrame(
    id: TodayCardId,
    index: Int,
    count: Int,
    ui: TodayUi,
    home: HomeUi,
    homeViewModel: HomeUiViewModel,
    actions: TodayActions,
    copy: TodayCopy,
    viewModel: TodayViewModel,
    reorder: TodayReorderState,
    order: List<TodayCardId>,
    onRemove: (TodayCardId, String) -> Unit,
) {
    val colors = QhTheme.colors
    val haptics = LocalHaptics.current
    val reduced = LocalReducedMotion.current
    val editing = ui.editing
    val held = reorder.dragged == id
    val shape = QhTheme.shapes.lg
    var menu by remember { mutableStateOf(false) }
    val title = copy.cardTitle(id)

    val lift by animateFloatAsState(if (held && !reduced) 1.03f else 1f, QhMotion.snappy<Float>().orSnap(), label = "card-lift")
    val elevation by animateDpAsState(if (held) 14.dp else 0.dp, QhMotion.snappy<androidx.compose.ui.unit.Dp>().orSnap(), label = "card-elevation")

    Box(
        Modifier
            .then(if (held) Modifier.zIndex(1f) else Modifier.animateItem())
            .graphicsLayer {
                translationY = reorder.translationOf(id)
                scaleX = lift
                scaleY = lift
                shadowElevation = elevation.toPx()
                this.shape = shape
                clip = false
            }
            .wiggle(enabled = editing && !held, phase = index)
            .then(if (editing && reduced) Modifier.border(2.dp, colors.primary, shape) else Modifier)
            .onLongPressMenu(enabled = !editing) {
                haptics.perform(HapticKind.LongPress)
                menu = true
            }
            .semantics {
                customActions = buildList {
                    if (!editing) add(CustomAccessibilityAction(copy.editScreen) { viewModel.startEditing(); true })
                    add(CustomAccessibilityAction(copy.removeCard) { onRemove(id, SourceMenu); true })
                    if (index > 0) add(CustomAccessibilityAction(copy.moveUpAction) { viewModel.moveCardUp(id, SourceMenu); true })
                    if (index < count - 1) add(CustomAccessibilityAction(copy.moveDownAction) { viewModel.moveCardDown(id, SourceMenu); true })
                    if (index > 0) add(CustomAccessibilityAction(copy.moveFirstAction) { viewModel.moveCardFirst(id, SourceMenu); true })
                }
            },
    ) {
        // In the edit mode the content is inset: the badge "−" sits in the corner and the drag handle in its own column to the right,
        // so neither covers a title, a chevron, a button or the Arabic text.
        // One filled button on the screen: the first card's. The others are tonal.
        androidx.compose.runtime.CompositionLocalProvider(LocalFirstCard provides (index == 0)) {
            TodayCardBody(
                id = id,
                ui = ui,
                home = home,
                homeViewModel = homeViewModel,
                actions = actions,
                copy = copy,
                modifier = if (editing) Modifier.padding(start = EditInsetStart, top = EditInsetTop, end = QhSpacing.minTouch) else Modifier,
            )
        }

        if (editing) {
            // The overlay takes every touch, so a card cannot be opened in the edit mode; the drag lives on the handle only.
            Box(
                Modifier
                    .matchParentSize()
                    .pointerInput(Unit) { detectTapGestures { } }
                    .semantics { contentDescription = title },
            )
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .size(QhSpacing.minTouch)
                    .reorderHandle(reorder, id, immediate = true) { order }
                    .semantics { contentDescription = "${copy.move}: $title" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.DragHandle, contentDescription = null, tint = colors.inkSecondary, modifier = Modifier.size(28.dp))
            }
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .offset(x = (-10).dp, y = (-10).dp)
                    .size(QhSpacing.minTouch)
                    .pressable(
                        // No feedback: removing a card is not a "light" action of the grammar of phase 0.
                        onClick = { onRemove(id, SourceEdit) },
                        shape = CircleShape,
                        highlight = false,
                    )
                    .semantics { contentDescription = copy.removeCardDescription(title) },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.size(24.dp).clip(CircleShape).background(colors.danger),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = null, tint = colors.onDanger, modifier = Modifier.size(16.dp))
                }
            }
        }

        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(
                text = { Text(copy.editScreen) },
                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                onClick = {
                    menu = false
                    viewModel.startEditing()
                },
            )
            DropdownMenuItem(
                text = { Text(copy.moveUpAction) },
                leadingIcon = { Icon(Icons.Rounded.ArrowUpward, contentDescription = null) },
                enabled = index > 0,
                onClick = {
                    menu = false
                    viewModel.moveCardUp(id, SourceMenu)
                },
            )
            DropdownMenuItem(
                text = { Text(copy.moveDownAction) },
                leadingIcon = { Icon(Icons.Rounded.ArrowDownward, contentDescription = null) },
                enabled = index < count - 1,
                onClick = {
                    menu = false
                    viewModel.moveCardDown(id, SourceMenu)
                },
            )
            DropdownMenuItem(
                text = { Text(copy.moveFirstAction) },
                leadingIcon = { Icon(Icons.Rounded.VerticalAlignTop, contentDescription = null) },
                enabled = index > 0,
                onClick = {
                    menu = false
                    viewModel.moveCardFirst(id, SourceMenu)
                },
            )
            // The destructive item is last, set apart and in the error colour (M3 menus).
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text(copy.removeCard) },
                leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null) },
                colors = MenuDefaults.itemColors(textColor = colors.danger, leadingIconColor = colors.danger),
                onClick = {
                    menu = false
                    onRemove(id, SourceMenu)
                },
            )
        }
    }
}

/** The inset of the content of a card in the edit mode: the "−" badge in the corner, the drag handle in the column on the right. */
private val EditInsetStart = 8.dp
private val EditInsetTop = 8.dp

/** A card taken off the screen: where it was, so "Undo" puts it back in the same place. */
private data class RemovedCard(val id: TodayCardId, val index: Int, val source: String)

// The analytics `source` of the edits of the cards: the edit mode, the long-press menu (and the accessibility actions), the "+" sheet, the empty state.
private const val SourceEdit = "edit"
private const val SourceMenu = "menu"
private const val SourceSheet = "sheet"
private const val SourceEmpty = "empty"
