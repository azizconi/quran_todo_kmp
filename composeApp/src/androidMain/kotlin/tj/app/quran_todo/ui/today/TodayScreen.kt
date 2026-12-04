package tj.app.quran_todo.ui.today

import tj.app.quran_todo.ui.adaptive.landscape
import tj.app.quran_todo.common.analytics.tracked
import tj.app.quran_todo.common.analytics.trackedValue
import androidx.compose.ui.platform.LocalContext
import tj.app.quran_todo.ayahnotif.AyahNotifAndroid
import tj.app.quran_todo.ayahnotif.AyahNotifOffer
import tj.app.quran_todo.ayahnotif.AyahNotifOfferCard
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.rounded.MoreHoriz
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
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
    LaunchedEffect(language) {
        homeViewModel.setLanguage(language)
        // The ayah of the day and the card "Browse the meanings" read the translation of this language, not a cached one.
        viewModel.setLanguage(language)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { homeViewModel.onResume() }
    // Frozen while another screen is on top, so the cards do not change under a shared element animation.
    val home by homeViewModel.ui.collectAsStateWithLifecycle(minActiveState = Lifecycle.State.RESUMED)

    val colors = QhTheme.colors
    val haptics = LocalHaptics.current
    val density = LocalDensity.current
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

    // Wide windows: the list scrolls over the whole tab, the cards sit in a centred readable column.
    // Landscape: two columns in a column of at most 1100dp; portrait wide: one column of 640dp with the small cards in pairs.
    val windowLayout = tj.app.quran_todo.ui.adaptive.LocalWindowLayout.current
    val twoColumns = windowLayout.landscape && !editing
    val side = maxOf(
        QhSpacing.screen,
        tj.app.quran_todo.ui.navigation.tabColumnSidePadding(if (twoColumns) TodayTwoColumnsMax else tj.app.quran_todo.ui.adaptive.AdaptiveWidths.content),
    )
    // Today v2: what the plan's rows and the hero do (the existing actions of the old cards).
    val plan = ui.plan
    val surahName: (Int) -> String = { surah -> surahNameOf(home, surah) }
    val openContinue: () -> Unit = { home.continueItem?.let(actions.openReader) }
    val onStep: (DayStepKind) -> Unit = { kind ->
        when (kind) {
            DayStepKind.NEW, DayStepKind.REVIEW -> {
                haptics.perform(HapticKind.Tick)
                homeViewModel.onLessonCardTap()
                actions.openLesson()
            }
            DayStepKind.READ -> openContinue()
            DayStepKind.MEANING -> actions.openFeed(0, 0)
            DayStepKind.MAKE_PLAN -> {
                homeViewModel.onLessonCardPlanTap()
                actions.openPlan()
            }
        }
    }
    // The celebration of a finished day: the success tick, once a day.
    LaunchedEffect(plan.allDone, ui.allDoneCelebrated) {
        if (plan.allDone && !ui.allDoneCelebrated) {
            haptics.perform(HapticKind.Success)
            viewModel.markAllDoneCelebrated()
        }
    }
    Box(modifier.fillMaxSize().background(colors.bg)) {
        LazyColumn(
            state = listState,
            userScrollEnabled = !dragging,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = side,
                end = side,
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
            // The goal strip (the rings) and the empty state, shared by the one-column and the two-column arrangements.
            val stripContent: @Composable () -> Unit = {
                if (editing) {
                    EditRow(
                        title = copy.stripRowTitle,
                        subtitle = copy.stripRowHint,
                        icon = Icons.Rounded.DonutLarge,
                        accent = TileAccent.Soft,
                        modifier = Modifier.padding(start = 6.dp, top = 6.dp),
                    )
                }
            }
            val emptyContent: @Composable () -> Unit = {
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
            // One group of cards: a single card or a pair of half-width cards.
            val groupContent: @Composable androidx.compose.foundation.lazy.LazyItemScope.(List<TodayCardId>) -> Unit = { group ->
                if (group.size == 2) {
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
                        group.forEach { id ->
                            TodayCardFrame(
                                id = id, index = displayed.indexOf(id), count = displayed.size, ui = ui, home = home, homeViewModel = homeViewModel,
                                actions = actions, copy = copy, viewModel = viewModel, reorder = reorder, order = displayed, onRemove = removeWithUndo,
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                        }
                    }
                } else {
                    val id = group.first()
                    TodayCardFrame(
                        id = id, index = displayed.indexOf(id), count = displayed.size, ui = ui, home = home, homeViewModel = homeViewModel,
                        actions = actions, copy = copy, viewModel = viewModel, reorder = reorder, order = displayed, onRemove = removeWithUndo,
                    )
                }
            }
            if (editing) {
                // The edit mode is the list of every card, as before.
                item(key = "strip") { stripContent() }
                if (ui.empty) item(key = "empty") { emptyContent() }
                items(displayed.map { listOf(it) }, key = { it.first().key }) { group -> groupContent(group) }
            } else {
                // Today v2 (docs/redesign/TODAY_V2_PLAN.md): the hero, the plan of the day, the week, the ayah of the day, then the person's cards.
                val showAyah = TodayCardId.DAY_AYAH in ui.cards
                val listed = ui.cards.filter { it !in PlanReplaced }
                val heroContent: @Composable () -> Unit = {
                    TodayHero(
                        plan = plan, copy = copy, surahName = surahName, continueName = home.continueItem?.name,
                        onStep = onStep, onContinue = openContinue,
                    )
                }
                val planContent: @Composable () -> Unit = {
                    if (plan.steps.isNotEmpty()) {
                        DayPlanCard(plan, copy, surahName, actions, onStep, onOpenGoals = { goalsOpen = true })
                    } else TodaySeasonCard(actions)
                }
                val weekContent: @Composable () -> Unit = { WeekCard(plan.week, copy) }
                if (twoColumns) {
                    // Landscape: the hero and the plan on the start side; the week, the ayah, the cards and the banners on the other.
                    item(key = "columns") {
                        val groups = pairedGroups(listed)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(QhSpacing.x4)) {
                            Column(Modifier.weight(1.1f), verticalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
                                heroContent()
                                if (plan.allDone && showAyah) groupContent(listOf(TodayCardId.DAY_AYAH))
                                planContent()
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
                                weekContent()
                                if (!plan.allDone && showAyah) groupContent(listOf(TodayCardId.DAY_AYAH))
                                if (ui.empty) emptyContent()
                                groups.forEach { group -> groupContent(group) }
                                if (ayahNotifOffer) AyahNotifOfferCard(onDone = { ayahNotifOffer = false })
                                tj.app.quran_todo.ui.banners.BannerCarousel(place = "today", frameHeight = BannerHeight)
                            }
                        }
                    }
                } else {
                    item(key = "hero") { heroContent() }
                    if (plan.allDone && showAyah) item(key = "ayah-slot-top") { groupContent(listOf(TodayCardId.DAY_AYAH)) }
                    item(key = "plan") { planContent() }
                    item(key = "week") { weekContent() }
                    if (!plan.allDone && showAyah) item(key = "ayah-slot") { groupContent(listOf(TodayCardId.DAY_AYAH)) }
                    if (ui.empty) item(key = "empty") { emptyContent() }
                    val groups = if (windowLayout.wide) wideGroups(listed) else pairedGroups(listed)
                    items(groups, key = { it.first().key }) { group -> groupContent(group) }
                    if (ayahNotifOffer) {
                        item(key = "ayah-notif-offer") { AyahNotifOfferCard(onDone = { ayahNotifOffer = false }) }
                    }
                    item(key = "banner") { tj.app.quran_todo.ui.banners.BannerCarousel(place = "today", frameHeight = BannerHeight) }
                }
            }
            if (editing) {
                item(key = "add-card") {
                    QhButton(
                        text = copy.addCard,
                        onClick = tracked("today_screen_add_open") { addOpen = true },
                        modifier = Modifier.fillMaxWidth(),
                        variant = QhButtonVariant.Tonal,
                        size = QhButtonSize.L,
                        haptic = HapticKind.Tick,
                    )
                }
                item(key = "tab-toggle") {
                    MockCard(contentPadding = PaddingValues(0.dp)) {
                        QhSwitchRow(
                            title = copy.showTabToggle,
                            checked = ui.tabs.todayVisible,
                            haptic = HapticKind.Tick,
                            onCheckedChange = trackedValue("today_screen_set_today_tab_visible") { visible ->
                                viewModel.setTodayTabVisible(visible, SourceEdit)
                                actions.todayTabVisibleChanged(visible)
                            },
                        )
                    }
                }
                item(key = "tab-caption") {
                    Text(
                        text = copy.showTabCaption,
                        style = QhTheme.type.label.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal),
                        color = colors.inkTertiary,
                        modifier = Modifier.padding(horizontal = QhSpacing.x4),
                    )
                }
            }
        }

        QhLargeTopBar(
            title = copy.title,
            state = topBarState,
            overline = ui.date?.let { date -> copy.dateLine(date.weekday, date.hijri) },
            navigation = if (editing) {
                { GlassRoundButton(Icons.Rounded.Add, copy.addCard, tracked("today_add_card") { addOpen = true }) }
            } else null,
            modifier = Modifier.onSizeChanged { size ->
                // Only an unscrolled bar is fully expanded.
                if (listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0) expandedBarPx = size.height
            },
            titleTrailing = if (!editing && LocalDensity.current.fontScale < 1.5f) ({ HorizonArch(ui.horizon) }) else null,
            actions = {
                if (editing) {
                    Box(
                        Modifier
                            .heightIn(min = QhSpacing.minTouch)
                            .clip(QhTheme.shapes.full)
                            .pressable(
                                onClick = tracked("today_screen_toggle_editing") { viewModel.toggleEditing() },
                                shape = QhTheme.shapes.full,
                            )
                            .padding(horizontal = QhSpacing.x4),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(text = copy.done, style = QhTheme.type.title2, color = colors.primary)
                    }
                } else {
                    var moreOpen by remember { mutableStateOf(false) }
                    Box {
                        Box(
                            Modifier
                                .size(QhSpacing.minTouch)
                                .pressable(onClick = tracked("today_more_open") { moreOpen = true }, shape = CircleShape)
                                .semantics { contentDescription = copy.moreDescription },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(Modifier.size(40.dp).clip(CircleShape).background(colors.surfaceMuted), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.MoreHoriz, contentDescription = null, tint = colors.ink, modifier = Modifier.size(22.dp))
                            }
                        }
                        DropdownMenu(expanded = moreOpen, onDismissRequest = { moreOpen = false }) {
                            DropdownMenuItem(
                                text = { Text(copy.moreEdit) },
                                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                onClick = tracked("today_more_edit") {
                                    moreOpen = false
                                    viewModel.startEditing()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(copy.moreGoals) },
                                leadingIcon = { Icon(Icons.Rounded.DonutLarge, contentDescription = null) },
                                onClick = tracked("today_more_goals") {
                                    moreOpen = false
                                    goalsOpen = true
                                },
                            )
                        }
                    }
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
            shown = ui.cards,
            goals = ui.goals.enabled,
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
        QhButton(copy.emptyHide, onClick = tracked("empty_today_hide", onHide), variant = QhButtonVariant.Ghost, size = QhButtonSize.M, maxLines = 2)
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
    modifier: Modifier = Modifier,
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

    // A removed card leaves to the trailing edge and fades (iOS: move(.trailing) + opacity); under reduced motion it only fades.
    val leave = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    fun remove(source: String) {
        if (leave.targetValue != 0f) return
        scope.launch {
            leave.animateTo(1f, if (reduced) tween(QhMotion.Short) else QhMotion.emphasized(QhMotion.Medium))
            onRemove(id, source)
        }
    }

    Box(
        modifier
            .then(if (editing) Modifier.padding(start = 6.dp, top = 6.dp) else Modifier)
            .then(if (held) Modifier.zIndex(1f) else Modifier.animateItem())
            .graphicsLayer {
                translationY = reorder.translationOf(id)
                if (!reduced) translationX = leave.value * size.width * (if (rtl) -1f else 1f)
                alpha = 1f - leave.value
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
                    add(CustomAccessibilityAction(copy.removeCard) { remove(SourceMenu); true })
                    if (index > 0) add(CustomAccessibilityAction(copy.moveUpAction) { viewModel.moveCardUp(id, SourceMenu); true })
                    if (index < count - 1) add(CustomAccessibilityAction(copy.moveDownAction) { viewModel.moveCardDown(id, SourceMenu); true })
                    if (index > 0) add(CustomAccessibilityAction(copy.moveFirstAction) { viewModel.moveCardFirst(id, SourceMenu); true })
                }
            },
    ) {
        // The edit mode shows every card as one collapsed row (tile, name, caption, handle); the drag lives on the handle only.
        if (editing) {
            EditRow(
                title = title,
                subtitle = editCaption(id, ui, home, copy),
                icon = todayCardIcon(id),
                accent = if (id == TodayCardId.CONTINUE) TileAccent.Solid else if (id == TodayCardId.KHATM) TileAccent.Gold else TileAccent.Soft,
                modifier = Modifier.semantics { contentDescription = title },
            )
        } else {
            // One filled button on the screen: the first card's. The others are tonal.
            androidx.compose.runtime.CompositionLocalProvider(LocalFirstCard provides (index == 0)) {
                TodayCardBody(
                    id = id,
                    ui = ui,
                    home = home,
                    homeViewModel = homeViewModel,
                    actions = actions,
                    copy = copy,
                    modifier = if (modifier == Modifier) Modifier else Modifier.fillMaxSize(),
                )
            }
        }

        if (editing) {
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
                    .offset(x = (-12).dp, y = (-12).dp)
                    .size(QhSpacing.minTouch)
                    .pressable(
                        // No feedback: removing a card is not a "light" action of the grammar of phase 0.
                        onClick = tracked("remove_remove") { remove(SourceEdit) },
                        shape = CircleShape,
                        highlight = false,
                    )
                    .semantics { contentDescription = copy.removeCardDescription(title) },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.size(24.dp).clip(CircleShape).background(colors.bg).padding(2.dp).clip(CircleShape).background(colors.ink),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = null, tint = colors.bg, modifier = Modifier.size(14.dp))
                }
            }
        }

        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(
                text = { Text(copy.editScreen) },
                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                onClick = tracked("remove_menu") {
                    menu = false
                    viewModel.startEditing()
                },
            )
            DropdownMenuItem(
                text = { Text(copy.moveUpAction) },
                leadingIcon = { Icon(Icons.Rounded.ArrowUpward, contentDescription = null) },
                enabled = index > 0,
                onClick = tracked("remove_menu_2") {
                    menu = false
                    viewModel.moveCardUp(id, SourceMenu)
                },
            )
            DropdownMenuItem(
                text = { Text(copy.moveDownAction) },
                leadingIcon = { Icon(Icons.Rounded.ArrowDownward, contentDescription = null) },
                enabled = index < count - 1,
                onClick = tracked("remove_menu_3") {
                    menu = false
                    viewModel.moveCardDown(id, SourceMenu)
                },
            )
            DropdownMenuItem(
                text = { Text(copy.moveFirstAction) },
                leadingIcon = { Icon(Icons.Rounded.VerticalAlignTop, contentDescription = null) },
                enabled = index > 0,
                onClick = tracked("remove_menu_4") {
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
                onClick = tracked("remove_menu_5") {
                    menu = false
                    remove(SourceMenu)
                },
            )
        }
    }
}


/** A card taken off the screen: where it was, so "Undo" puts it back in the same place. */
private data class RemovedCard(val id: TodayCardId, val index: Int, val source: String)

// The analytics `source` of the edits of the cards: the edit mode, the long-press menu (and the accessibility actions), the "+" sheet, the empty state.
private const val SourceEdit = "edit"
private const val SourceMenu = "menu"
private const val SourceSheet = "sheet"
private const val SourceEmpty = "empty"

/** The widest the two columns of Today in landscape grow. */
private val TodayTwoColumnsMax = 1100.dp

/** The cards the hero and the plan of the day replace (outside the edit mode); the ayah of the day has its own place. */
private val PlanReplaced = setOf(TodayCardId.LESSON, TodayCardId.CONTINUE, TodayCardId.REVIEW, TodayCardId.DAY_AYAH)

/** The banners at the foot of Today are low (112-120 dp). */
private val BannerHeight = 116.dp
