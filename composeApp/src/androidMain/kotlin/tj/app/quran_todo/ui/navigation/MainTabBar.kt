package tj.app.quran_todo.ui.navigation

import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.ui.unit.times
import androidx.compose.ui.unit.isSpecified
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.CompositionLocalProvider
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.ui.unit.LayoutDirection
import tj.app.quran_todo.ui.adaptive.AdaptiveWidths
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.i18n.TabsCopy
import tj.app.quran_todo.ui.i18n.homeCopy
import tj.app.quran_todo.ui.haptics.LocalHaptics
import tj.app.quran_todo.ui.today.TabConfig
import tj.app.quran_todo.ui.today.TabId
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.expandHorizontally
import androidx.compose.runtime.key
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.orSnap
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/** The height of the bar without the navigation-bar inset; every item is at least [QhSpacing.minTouch] tall inside it. */
val MainTabBarHeight = 62.dp

/** The words of the tabs: "Today" is its own word, "Quran" is the title of that screen. */
internal data class MainTabLabels(val today: String, val quran: String, val settings: String) {
    fun of(tab: TabId): String = when (tab) {
        TabId.TODAY -> today
        TabId.QURAN -> quran
        TabId.SETTINGS -> settings
    }

    companion object {
        fun of(copy: TabsCopy) = MainTabLabels(
            today = copy.tabToday,
            quran = homeCopy(copy.language).title,
            settings = copy.tabSettings,
        )
    }
}

private fun TabId.icon(): ImageVector = when (this) {
    TabId.TODAY -> Icons.Rounded.Today
    TabId.QURAN -> Icons.AutoMirrored.Rounded.MenuBook
    TabId.SETTINGS -> Icons.Rounded.Settings
}

/**
 * The bottom bar of the tabs (UX task U14, phase 2: Today, Quran, Settings by [config]): an icon over a word, the chosen tab on a soft
 * pill of the primary colour. The bar is painted under the navigation bar (the inset is padded inside). Today comes and goes with
 * shrinkHorizontally + fade (motion #9, a Light haptic); the others keep their place.
 */
@Composable
internal fun MainTabBar(
    selected: TabId,
    config: TabConfig,
    onSelect: (TabId) -> Unit,
    copy: TabsCopy,
    modifier: Modifier = Modifier,
) {
    val colors = QhTheme.colors
    val labels = remember(copy) { MainTabLabels.of(copy) }
    val reduced = LocalReducedMotion.current
    val haptics = LocalHaptics.current
    // Every tab that may be on the bar, in the order of the config (Today first or second): hidden ones are animated out.
    val slots = if (config.todayFirst) listOf(TabId.TODAY, TabId.QURAN, TabId.SETTINGS) else listOf(TabId.QURAN, TabId.TODAY, TabId.SETTINGS)
    var firstPass by remember { mutableStateOf(true) }
    LaunchedEffect(config.todayVisible) {
        if (firstPass) firstPass = false else haptics.perform(HapticKind.Tick)
    }
    val shown = config.order()
    // A floating pill as in the mockup (height 62, radius 31, 22 from the sides) on the page background; the content above it is
    // laid out in the same column, so nothing hides under it.
    val pillShape = RoundedCornerShape(31.dp)
    Column(
        modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = 22.dp, end = 22.dp, top = 4.dp, bottom = 8.dp)
            .clip(pillShape)
            .background(colors.surface)
            .border(0.5.dp, colors.hairline, pillShape)
            .semantics { contentDescription = copy.barDescription },
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = MainTabBarHeight)
                .padding(horizontal = QhSpacing.x2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            slots.forEach { tab ->
                key(tab) {
                    AnimatedVisibility(
                        visible = tab in shown,
                        modifier = Modifier.weight(1f),
                        enter = if (reduced) EnterTransition.None else expandHorizontally(QhMotion.snappy()) + fadeIn(QhMotion.snappy()),
                        exit = if (reduced) ExitTransition.None else shrinkHorizontally(QhMotion.snappy()) + fadeOut(QhMotion.snappy()),
                    ) {
                        TabItem(
                            tab = tab,
                            label = labels.of(tab),
                            selected = tab == selected,
                            onClick = tracked("main_tab_bar_select") { onSelect(tab) },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = QhSpacing.x1 / 2),
                        )
                    }
                }
            }
        }
    }
}

/**
 * The side rail of the tabs on wide windows (docs/redesign/ADAPTIVE_PLAN.md, package A): the same items as [MainTabBar], stacked
 * near the top, on the start side. The status bar, the navigation bar and the display cutout are padded inside; Today comes and goes
 * with shrinkVertically + fade.
 */
@Composable
internal fun MainTabRail(
    selected: TabId,
    config: TabConfig,
    onSelect: (TabId) -> Unit,
    copy: TabsCopy,
    modifier: Modifier = Modifier,
) {
    val colors = QhTheme.colors
    val labels = remember(copy) { MainTabLabels.of(copy) }
    val reduced = LocalReducedMotion.current
    val haptics = LocalHaptics.current
    val slots = if (config.todayFirst) listOf(TabId.TODAY, TabId.QURAN, TabId.SETTINGS) else listOf(TabId.QURAN, TabId.TODAY, TabId.SETTINGS)
    var firstPass by remember { mutableStateOf(true) }
    LaunchedEffect(config.todayVisible) {
        if (firstPass) firstPass = false else haptics.perform(HapticKind.Tick)
    }
    val shown = config.order()
    Column(
        modifier
            .fillMaxHeight()
            .width(AdaptiveWidths.rail)
            .background(colors.bg)
            .drawBehind {
                // A hairline on the end side, as the border of the bar.
                val x = if (layoutDirection == LayoutDirection.Rtl) 0f else size.width
                drawLine(colors.hairline, Offset(x, 0f), Offset(x, size.height), strokeWidth = 0.5.dp.toPx())
            }
            .windowInsetsPadding(
                WindowInsets.displayCutout.union(WindowInsets.statusBars).union(WindowInsets.navigationBars)
                    .only(WindowInsetsSides.Vertical + WindowInsetsSides.Start),
            )
            .padding(horizontal = QhSpacing.x1, vertical = QhSpacing.x3)
            .semantics { contentDescription = copy.barDescription },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(QhSpacing.x2),
    ) {
        slots.forEach { tab ->
            key(tab) {
                AnimatedVisibility(
                    visible = tab in shown,
                    enter = if (reduced) EnterTransition.None else expandVertically(QhMotion.snappy()) + fadeIn(QhMotion.snappy()),
                    exit = if (reduced) ExitTransition.None else shrinkVertically(QhMotion.snappy()) + fadeOut(QhMotion.snappy()),
                ) {
                    TabItem(
                        tab = tab,
                        label = labels.of(tab),
                        selected = tab == selected,
                        onClick = tracked("main_tab_rail_select") { onSelect(tab) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun TabItem(
    tab: TabId,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = QhTheme.colors
    val tint by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.inkSecondary,
        animationSpec = QhMotion.snappy<Color>().orSnap(),
        label = "tab-tint",
    )
    val pill by animateColorAsState(
        targetValue = if (selected) colors.primaryContainer else Color.Transparent,
        animationSpec = QhMotion.snappy<Color>().orSnap(),
        label = "tab-pill",
    )
    // Motion #10: the icon of a tab that has just been selected bounces 1 -> 1.15 -> 1 (not on first composition, not with reduced motion).
    val reduced = LocalReducedMotion.current
    val bounce = remember { Animatable(1f) }
    var firstPass by remember { mutableStateOf(true) }
    LaunchedEffect(selected) {
        if (firstPass) {
            firstPass = false
        } else if (selected && !reduced) {
            bounce.animateTo(TabBounceScale, tween(QhMotion.Instant))
            bounce.animateTo(1f, QhMotion.bouncy())
        } else {
            bounce.snapTo(1f)
        }
    }
    Column(
        modifier
            .heightIn(min = MainTabBarHeight)
            .pressable(
                onClick = onClick,
                haptic = if (selected) null else HapticKind.Segment,
                shape = RoundedCornerShape(QhSpacing.x4),
                role = Role.Tab,
            )
            .semantics(mergeDescendants = true) {
                this.selected = selected
                contentDescription = label
            }
            .padding(vertical = QhSpacing.x2),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .width(56.dp)
                .height(28.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(pill),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                tab.icon(),
                contentDescription = null,
                tint = tint,
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer {
                        scaleX = bounce.value
                        scaleY = bounce.value
                    },
            )
        }
        // The word under the icon grows with the system font only up to 1.5x; a single word never breaks in the middle: when it still
        // does not fit the quarter of the bar (e.g. «Sozlamalar»), it is shrunk step by step. A label with two words may take two lines.
        val density = LocalDensity.current
        val capped = remember(density) { Density(density.density, fontScale = minOf(density.fontScale, TabLabelMaxFontScale)) }
        val singleWord = !label.contains(' ')
        var shrink by remember(label, capped.fontScale) { mutableFloatStateOf(1f) }
        val base = QhTheme.type.label
        CompositionLocalProvider(LocalDensity provides capped) {
            Text(
                text = label,
                style = if (shrink < 1f && base.fontSize.isSpecified) base.copy(fontSize = base.fontSize * shrink) else base,
                color = tint,
                textAlign = TextAlign.Center,
                maxLines = if (singleWord) 1 else 2,
                softWrap = !singleWord,
                overflow = TextOverflow.Clip,
                onTextLayout = { layout ->
                    if (singleWord && layout.didOverflowWidth && shrink > TabLabelMinShrink) shrink = maxOf(TabLabelMinShrink, shrink * 0.92f)
                },
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

/** How far the icon of a newly selected tab swells before it settles back to 1. */
private const val TabBounceScale = 1.15f

/** The largest font scale of the tab words. */
private const val TabLabelMaxFontScale = 1.5f

/** The smallest share of its size a single-word tab label is shrunk to so it fits without breaking. */
private const val TabLabelMinShrink = 0.7f
