package tj.app.quran_todo.ui.update

import tj.app.quran_todo.ui.adaptive.readableWidth
import tj.app.quran_todo.common.analytics.tracked
import tj.app.quran_todo.common.analytics.trackedValue
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.components.QhCard
import tj.app.quran_todo.ui.components.QhSwitchRow
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.i18n.OnboardingCopy
import tj.app.quran_todo.ui.i18n.TabsCopy
import tj.app.quran_todo.ui.i18n.TodayCopy
import tj.app.quran_todo.ui.i18n.UpdateWelcomeCopy
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.orSnap
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.onboarding.HideMiniTodayFontScale
import tj.app.quran_todo.ui.onboarding.MeasureRows
import tj.app.quran_todo.ui.today.GoalStrip
import tj.app.quran_todo.ui.today.GoalStripUi
import tj.app.quran_todo.ui.today.TabBarPreview
import tj.app.quran_todo.ui.today.TabId
import tj.app.quran_todo.ui.today.TodayCardId
import tj.app.quran_todo.ui.today.todayCardIcon
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme
import tj.app.quran_todo.ui.today.Goal

private const val WideTilesFontScale = 1.3f

/** Three goal tiles side by side only up to this font scale: a word such as "Understand" must have room inside its tile. */
private const val GoalTilesRowFontScale = 1.15f

/** A page of the welcome after the demos: the title, one line, then the pictures to choose from. Scrolls at large text. */
@Composable
private fun PageColumn(title: String, hint: String?, content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .readableWidth()
            .padding(horizontal = QhSpacing.screen)
            .padding(top = QhSpacing.x2, bottom = QhSpacing.x4),
        verticalArrangement = Arrangement.spacedBy(QhSpacing.x5),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
            Text(title, style = QhTheme.type.headline, color = QhTheme.colors.ink, modifier = Modifier.semantics { heading() })
            if (hint != null) Text(hint, style = QhTheme.type.body, color = QhTheme.colors.inkSecondary)
        }
        content()
    }
}

// -- Goals: big icon tiles, several can be on ---------------------------------------------------------------------------

@Composable
internal fun GoalsPage(
    copy: UpdateWelcomeCopy,
    onboarding: OnboardingCopy,
    todayCopy: TodayCopy,
    ui: UpdateWelcomeUi,
    onToggle: (Goal) -> Unit,
    onStep: (Goal, Boolean) -> Unit,
) {
    val wide = LocalDensity.current.fontScale < GoalTilesRowFontScale
    PageColumn(copy.goalsTitle, copy.goalsHint) {
        val tiles = Goal.displayOrder.map { goal ->
            Triple(
                goal,
                when (goal) {
                    Goal.READ -> Icons.AutoMirrored.Rounded.MenuBook
                    Goal.MEANING -> Icons.Rounded.FormatQuote
                    Goal.MEMORIZE -> Icons.Rounded.School
                },
                when (goal) {
                    Goal.READ -> onboarding.goalReadTitle
                    Goal.MEANING -> onboarding.goalMeaningTitle
                    Goal.MEMORIZE -> onboarding.goalMemorizeTitle
                },
            )
        }
        if (wide) {
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
                tiles.forEach { (goal, icon, title) ->
                    GoalTile(icon, title, goal in ui.goals, tracked("update_welcome_goal_toggle") { onToggle(goal) }, Modifier.weight(1f).fillMaxHeight(), stacked = true)
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
                tiles.forEach { (goal, icon, title) ->
                    GoalTile(icon, title, goal in ui.goals, tracked("update_welcome_goal_toggle_2") { onToggle(goal) }, Modifier.fillMaxWidth(), stacked = false)
                }
            }
        }
        // The measure of a goal only while that goal is on: compact rows under the tiles.
        MeasureRows(
            copy = onboarding,
            todayCopy = todayCopy,
            goals = ui.goals,
            pages = ui.pages,
            ayahs = ui.ayahs,
            minutes = ui.minutes,
            onStep = onStep,
        )
        if (ui.goals.isEmpty()) Text(onboarding.goalsNeedOne, style = QhTheme.type.callout, color = QhTheme.colors.inkSecondary)
        // Memorize off with a plan in place: the cards go, the plan stays.
        if (ui.showKeepPlanNote) Text(copy.keepPlanNote, style = QhTheme.type.callout, color = QhTheme.colors.inkSecondary)
    }
}

@Composable
private fun GoalTile(icon: ImageVector, title: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier, stacked: Boolean) {
    val colors = QhTheme.colors
    val shape = QhTheme.shapes.lg
    val reduced = LocalReducedMotion.current
    val container by animateColorAsState(if (selected) colors.primaryContainer else colors.surface, QhMotion.snappy<Color>().orSnap(), label = "goal-tile")
    val outline by animateColorAsState(if (selected) colors.primary else colors.hairline, QhMotion.snappy<Color>().orSnap(), label = "goal-tile-outline")
    val width by animateDpAsState(if (selected) 2.5.dp else 1.dp, QhMotion.snappy<androidx.compose.ui.unit.Dp>().orSnap(), label = "goal-tile-width")
    val badge by animateColorAsState(if (selected) colors.primary else colors.surfaceMuted, QhMotion.snappy<Color>().orSnap(), label = "goal-tile-badge")
    val tint by animateColorAsState(if (selected) colors.onPrimary else colors.inkSecondary, QhMotion.snappy<Color>().orSnap(), label = "goal-tile-tint")
    val pop by animateFloatAsState(if (selected && !reduced) 1.03f else 1f, QhMotion.bouncy(), label = "goal-tile-pop")
    Box(
        modifier
            .graphicsLayer {
                scaleX = pop
                scaleY = pop
            }
            .semantics { this.selected = selected }
            .pressable(onClick = onClick, haptic = HapticKind.Segment, shape = shape, role = Role.Checkbox)
            .clip(shape)
            .background(container)
            .border(width, outline, shape),
        contentAlignment = Alignment.Center,
    ) {
        val iconCircle: @Composable () -> Unit = {
            Box(Modifier.size(56.dp).clip(QhTheme.shapes.full).background(badge), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(28.dp))
            }
        }
        if (stacked) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = QhSpacing.x3, vertical = QhSpacing.x5),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(QhSpacing.x3),
            ) {
                iconCircle()
                // Room on both sides (the word never touches the edge of the tile) and two lines if it ever needs them; no shrinking.
                Text(
                    title,
                    style = QhTheme.type.body,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                    color = colors.ink,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
            }
        } else {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(QhSpacing.cardLarge),
                horizontalArrangement = Arrangement.spacedBy(QhSpacing.x4),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                iconCircle()
                Text(title, style = QhTheme.type.title1, color = colors.ink, modifier = Modifier.weight(1f))
            }
        }
        CheckBadge(selected, Modifier.align(Alignment.TopEnd).padding(QhSpacing.x2))
    }
}

/** The round check that pops into the corner of a chosen tile. */
@Composable
private fun CheckBadge(visible: Boolean, modifier: Modifier = Modifier) {
    val reduced = LocalReducedMotion.current
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = if (reduced) fadeIn() else fadeIn(QhMotion.snappy()) + scaleIn(QhMotion.bouncy(), initialScale = 0.4f),
        exit = if (reduced) fadeOut() else fadeOut(QhMotion.snappy()) + scaleOut(QhMotion.snappy(), targetScale = 0.4f),
    ) {
        Box(Modifier.size(24.dp).clip(QhTheme.shapes.full).background(QhTheme.colors.primary), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = QhTheme.colors.onPrimary, modifier = Modifier.size(16.dp))
        }
    }
}

// -- The first tab: the Quran or Today, as two pictures ----------------------------------------------------------------

@Composable
internal fun ScreenPage(copy: UpdateWelcomeCopy, tabsCopy: TabsCopy, ui: UpdateWelcomeUi, viewModel: UpdateWelcomeViewModel) {
    val wide = LocalDensity.current.fontScale < WideTilesFontScale
    // Without Today on the bar the Quran is the main tab whatever the choice says.
    val todayMain = ui.todayVisible && ui.todayFirst
    PageColumn(copy.screenTitle, null) {
        val quran: @Composable (Modifier) -> Unit = { m ->
            ScreenTile(
                kind = TileKind.Quran,
                title = copy.tabQuran,
                hint = copy.tabQuranHint,
                selected = !todayMain,
                enabled = true,
                onClick = tracked("screen_page_set_today_first") { viewModel.setTodayFirst(false) },
                modifier = m,
            )
        }
        val today: @Composable (Modifier) -> Unit = { m ->
            ScreenTile(
                kind = TileKind.Today,
                title = copy.tabToday,
                hint = copy.tabTodayHint,
                selected = todayMain,
                enabled = ui.todayVisible,
                onClick = tracked("screen_page_set_today_first_2") { viewModel.setTodayFirst(true) },
                modifier = m,
            )
        }
        if (wide) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
                quran(Modifier.weight(1f))
                today(Modifier.weight(1f))
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
                quran(Modifier.fillMaxWidth())
                today(Modifier.fillMaxWidth())
            }
        }
        // The bar as it will be.
        TabBarPreview(
            tabs = ui.preview.tabs,
            today = tabsCopy.tabToday,
            quran = tabsCopy.tabQuran,
            settings = tabsCopy.tabSettings,
            description = tabsCopy.barDescription,
        )
        QhCard(contentPadding = PaddingValues(0.dp)) {
            QhSwitchRow(
                title = copy.showToday,
                checked = ui.todayVisible,
                // Showing or hiding a tab is a light action of the grammar: a tick.
                haptic = HapticKind.Tick,
                onCheckedChange = trackedValue("screen_page_set_today_visible", viewModel::setTodayVisible),
            )
        }
    }
}

private enum class TileKind { Quran, Today }

@Composable
private fun ScreenTile(
    kind: TileKind,
    title: String,
    hint: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val colors = QhTheme.colors
    val shape = QhTheme.shapes.xl
    val reduced = LocalReducedMotion.current
    val container by animateColorAsState(if (selected) colors.primaryContainer else colors.surface, QhMotion.snappy<Color>().orSnap(), label = "screen-tile")
    val outline by animateColorAsState(if (selected) colors.primary else colors.hairline, QhMotion.snappy<Color>().orSnap(), label = "screen-tile-outline")
    val width by animateDpAsState(if (selected) 3.dp else 1.dp, QhMotion.snappy<androidx.compose.ui.unit.Dp>().orSnap(), label = "screen-tile-width")
    val pop by animateFloatAsState(if (selected && !reduced) 1.035f else 1f, QhMotion.bouncy(), label = "screen-tile-pop")
    Box(
        modifier
            .graphicsLayer {
                scaleX = pop
                scaleY = pop
                alpha = if (enabled) 1f else 0.5f
            }
            .semantics {
                this.selected = selected
                contentDescription = "$title. $hint"
            }
            .pressable(onClick = onClick, haptic = HapticKind.Segment, enabled = enabled, shape = shape, role = Role.RadioButton)
            .clip(shape)
            .background(container)
            .border(width, outline, shape),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(QhSpacing.x3),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(QhSpacing.x3),
        ) {
            TilePicture(kind, container, Modifier.size(width = 120.dp, height = 112.dp))
            Text(title, style = QhTheme.type.title1, color = colors.ink, textAlign = TextAlign.Center, modifier = Modifier.clearAndSetSemantics { })
        }
        CheckBadge(selected, Modifier.align(Alignment.TopEnd).padding(QhSpacing.x3))
    }
}

/**
 * The little picture of a tab: the top of the list of surahs, or of the rings and cards of the day. Drawn in a 120 x 112 box; the screen
 * goes on below the box, so it is cut by the bottom edge and melts into the colour of the tile ([floor]) instead of ending hard.
 */
@Composable
private fun TilePicture(kind: TileKind, floor: Color, modifier: Modifier) {
    val c = QhTheme.colors
    Canvas(modifier.clipToBounds()) {
        val k = size.width / 120f
        fun u(v: Float) = v * k
        fun rr(x: Float, y: Float, w: Float, h: Float, r: Float, color: Color) =
            drawRoundRect(color, Offset(u(x), u(y)), Size(u(w), u(h)), CornerRadius(u(r), u(r)))
        fun outline(x: Float, y: Float, w: Float, h: Float, r: Float) =
            drawRoundRect(c.hairline, Offset(u(x), u(y)), Size(u(w), u(h)), CornerRadius(u(r), u(r)), style = Stroke(u(1f)))
        // The screen, taller than the box.
        rr(10f, 4f, 100f, 150f, 16f, c.bg)
        outline(10f, 4f, 100f, 150f, 16f)
        when (kind) {
            TileKind.Quran -> {
                for (i in 0..4) {
                    val y = 14f + i * 24f
                    rr(18f, y, 84f, 19f, 7f, c.surface)
                    outline(18f, y, 84f, 19f, 7f)
                    drawCircle(c.primaryContainer, u(5.5f), Offset(u(28f), u(y + 9.5f)))
                    rr(38f, y + 5.5f, 34f - (i % 4) * 4f, 4f, 2f, c.ink.copy(alpha = 0.6f))
                    rr(38f, y + 12f, 20f, 3f, 1.5f, c.surfaceStrong)
                    rr(80f, y + 6f, 14f, 7f, 3f, c.inkTertiary.copy(alpha = 0.55f))
                }
            }

            TileKind.Today -> {
                rr(18f, 14f, 84f, 42f, 10f, c.surface)
                outline(18f, 14f, 84f, 42f, 10f)
                val tints = listOf(c.primary, c.gold, c.learned)
                val goals = listOf(0.75f, 0.5f, 1f)
                for (i in 0..2) {
                    val cx = 34f + i * 26f
                    drawCircle(c.surfaceStrong, u(9f), Offset(u(cx), u(35f)), style = Stroke(u(3.6f)))
                    drawArc(tints[i], -90f, 360f * goals[i], false, Offset(u(cx - 9f), u(26f)), Size(u(18f), u(18f)), style = Stroke(u(3.6f), cap = StrokeCap.Round))
                }
                for (j in 0..2) {
                    val y = 62f + j * 25f
                    rr(18f, y, 84f, 20f, 7f, c.surface)
                    outline(18f, y, 84f, 20f, 7f)
                    drawCircle(if (j == 1) c.goldContainer else c.primaryContainer, u(6f), Offset(u(30f), u(y + 10f)))
                    rr(42f, y + 5f, 40f - j * 8f, 4f, 2f, c.ink.copy(alpha = 0.6f))
                    rr(42f, y + 12f, 24f, 3f, 1.5f, c.surfaceStrong)
                }
            }
        }
        // The soft fade over the last third of the box: the screen goes on below it.
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, floor), startY = u(66f), endY = u(112f)), Offset(0f, u(66f)), Size(size.width, size.height - u(66f)))
    }
}

// -- Ready: the screen as a small phone, the translation and the statistics ----------------------------------------------

@Composable
internal fun ReadyPage(
    copy: UpdateWelcomeCopy,
    onboarding: OnboardingCopy,
    error: String?,
    ui: UpdateWelcomeUi,
    todayCopy: TodayCopy,
    tabsCopy: TabsCopy,
    viewModel: UpdateWelcomeViewModel,
) {
    val colors = QhTheme.colors
    val showMini = LocalDensity.current.fontScale < HideMiniTodayFontScale
    PageColumn(copy.readyTitle, if (showMini) copy.readyHint else null) {
        if (showMini) {
            PhoneFrame(
                description = copy.previewDescription,
                bar = { MiniTabBar(ui.preview.tabs.order(), tabsCopy) },
            ) {
                // The screen the person will see first: the Quran list when the Quran is first, Today only when Today is.
                if (ui.preview.tabs.launchTab() == TabId.TODAY) {
                    MiniToday(ui, todayCopy, if (ui.readingStarted) null else onboarding.startReadFromStart)
                } else {
                    MiniQuran(tabsCopy.tabQuran, if (ui.readingStarted) todayCopy.cardTitle(TodayCardId.CONTINUE) else onboarding.startReadFromStart)
                }
            }
        }
        // Showing Today is the one choice left of the dropped step «What to open first».
        QhCard(contentPadding = PaddingValues(0.dp)) {
            QhSwitchRow(
                title = copy.showToday,
                checked = ui.todayVisible,
                haptic = HapticKind.Tick,
                onCheckedChange = trackedValue("ready_page_set_today_visible", viewModel::setTodayVisible),
            )
        }
        ui.translation?.let { offer ->
            QhCard(contentPadding = PaddingValues(0.dp)) {
                Column {
                    Text(
                        text = copy.translationNow(offer.newEditionName),
                        style = QhTheme.type.body,
                        color = colors.ink,
                        modifier = Modifier.padding(horizontal = QhSpacing.card, vertical = QhSpacing.x3),
                    )
                    if (offer.canKeepPrevious) {
                        val previous = offer.previousEditionName ?: offer.previousKey.orEmpty()
                        QhSwitchRow(
                            title = copy.keepPrevious(previous),
                            checked = ui.keepPreviousTranslation,
                            onCheckedChange = trackedValue("ready_page_keep_previous_translation", viewModel::keepPreviousTranslation),
                        )
                    }
                }
            }
        }
        if (error != null) Text(error, style = QhTheme.type.callout, color = colors.danger)
    }
}

/** The mini Today: the rings of the goals and the names of the first cards. */
@Composable
private fun MiniToday(ui: UpdateWelcomeUi, todayCopy: TodayCopy, firstCardTitle: String?) {
    Column(verticalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
        if (ui.preview.rings.isNotEmpty()) {
            GoalStrip(
                strip = GoalStripUi(rings = ui.preview.rings),
                copy = todayCopy,
                celebrated = true,
                onCelebrated = {},
                onClick = {},
                enabled = false,
            )
        }
        ui.preview.cards.forEach { card ->
            val title = if (card == TodayCardId.CONTINUE && firstCardTitle != null) firstCardTitle else todayCopy.cardTitle(card)
            if (card == TodayCardId.CONTINUE) {
                // The solid green card of the mockup.
                tj.app.quran_todo.ui.today.MockCard(
                    color = QhTheme.colors.primary,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                ) { Text(title, style = QhTheme.type.title2, color = QhTheme.colors.onPrimary) }
            } else {
                MiniRow(todayCardIcon(card), title)
            }
        }
    }
}

/** The mini Quran tab: its name, the line that continues (or starts) the reading and the first surahs. */
@Composable
private fun MiniQuran(title: String, firstLine: String) {
    val colors = QhTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
        Text(title, style = QhTheme.type.headline, color = colors.ink)
        MiniRow(Icons.AutoMirrored.Rounded.MenuBook, firstLine, highlighted = true)
        for (i in 0..3) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(QhTheme.shapes.md)
                    .background(colors.surface)
                    .border(1.dp, colors.hairline, QhTheme.shapes.md)
                    .padding(horizontal = QhSpacing.x3, vertical = QhSpacing.x2),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3),
            ) {
                Box(Modifier.size(24.dp).clip(QhTheme.shapes.full).background(colors.primaryContainer), contentAlignment = Alignment.Center) {
                    Text((i + 1).toString(), style = QhTheme.type.overline, color = colors.primary, maxLines = 1)
                }
                Box(Modifier.weight(1f).height(5.dp).clip(QhTheme.shapes.full).background(colors.surfaceStrong))
                Text(SurahNames[i], style = QhTheme.type.body, color = colors.ink, maxLines = 1)
            }
        }
    }
}

/** A card of a mini screen: an icon and its name, which takes two lines instead of being cut. */
@Composable
private fun MiniRow(icon: ImageVector, title: String, highlighted: Boolean = false) {
    val colors = QhTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(QhTheme.shapes.md)
            .background(if (highlighted) colors.primaryContainer else colors.surface)
            .border(1.dp, if (highlighted) colors.primary else colors.hairline, QhTheme.shapes.md)
            .padding(horizontal = QhSpacing.x3, vertical = QhSpacing.x2),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2),
    ) {
        Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
        Text(title, style = QhTheme.type.callout, color = colors.ink, maxLines = 2, modifier = Modifier.weight(1f))
    }
}

/** The bar of the phone as it will be: the real icons, the first tab lit. */
@Composable
private fun MiniTabBar(order: List<TabId>, tabsCopy: TabsCopy) {
    val colors = QhTheme.colors
    val density = LocalDensity.current
    // A picture of the bar: its text does not grow with the text size of the system.
    CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = minOf(density.fontScale, 1.0f))) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(colors.surface)
                .border(0.5.dp, colors.hairline)
                .padding(horizontal = QhSpacing.x2, vertical = QhSpacing.x1),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            order.forEachIndexed { index, id ->
                val on = index == 0
                val tint = if (on) colors.primary else colors.inkTertiary
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier
                            .clip(QhTheme.shapes.full)
                            .background(if (on) colors.primaryContainer else Color.Transparent)
                            .padding(horizontal = 14.dp, vertical = 2.dp),
                    ) {
                        Icon(
                            when (id) {
                                TabId.TODAY -> Icons.Rounded.Today
                                TabId.QURAN -> Icons.AutoMirrored.Rounded.MenuBook
                                TabId.SETTINGS -> Icons.Rounded.Settings
                            },
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Text(
                        when (id) {
                            TabId.TODAY -> tabsCopy.tabToday
                            TabId.QURAN -> tabsCopy.tabQuran
                            TabId.SETTINGS -> tabsCopy.tabSettings
                        },
                        style = QhTheme.type.overline,
                        color = if (on) colors.primary else colors.inkSecondary,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/** A phone: rounded bezel, the camera pill, the screen with its [bar] at the foot and the lower part of the content fading out. */
@Composable
private fun PhoneFrame(description: String, bar: @Composable () -> Unit, content: @Composable () -> Unit) {
    val colors = QhTheme.colors
    val bezel = if (colors.isDark) colors.inkTertiary.copy(alpha = 0.7f) else colors.ink.copy(alpha = 0.92f)
    val shape = RoundedCornerShape(34.dp)
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Box(
            Modifier
                .width(250.dp)
                .height(340.dp)
                .clearAndSetSemantics { contentDescription = description }
                .clip(shape)
                .background(bezel)
                .padding(5.dp)
                .clip(RoundedCornerShape(29.dp))
                .background(colors.bg),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = QhSpacing.x3)
                    .padding(top = 30.dp),
            ) { content() }
            // The content goes on under the bar: it melts away above it.
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 50.dp)
                    .fillMaxWidth()
                    .height(64.dp)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, colors.bg))),
            )
            Box(Modifier.align(Alignment.BottomCenter)) { bar() }
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 9.dp)
                    .size(width = 56.dp, height = 14.dp)
                    .clip(QhTheme.shapes.full)
                    .background(bezel),
            )
        }
    }
}
