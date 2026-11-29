package tj.app.quran_todo.ui.today

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.components.QhIconButton
import tj.app.quran_todo.ui.components.QhRowDivider
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.haptics.LocalHaptics
import tj.app.quran_todo.ui.i18n.TabsCopy
import tj.app.quran_todo.ui.i18n.TodayCopy
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * "Tabs" (mockup): the preview of the bar at the top ("This is how it looks at the bottom"), one row per tab with a switch (the Quran
 * is always on, the Settings are always last), "First tab" and the caption, and "Reset". It lives inside "My goals and screen" (no
 * destination of its own): the system back and the arrow return there.
 */
@Composable
internal fun TabsScreen(
    ui: TodayUi,
    copy: TodayCopy,
    tabsCopy: TabsCopy,
    backLabel: String,
    onSetTodayVisible: (Boolean) -> Unit,
    onSetTodayFirst: (Boolean) -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = QhTheme.colors
    val haptics = LocalHaptics.current
    BackHandler(onBack = onBack)
    val tabs = ui.tabs
    val firstName = when (tabs.launchTab()) {
        TabId.TODAY -> tabsCopy.tabToday
        TabId.QURAN -> tabsCopy.tabQuran
        TabId.SETTINGS -> tabsCopy.tabSettings
    }
    // Today and the Quran can swap places; a hidden Today stays at the top of the list with its switch off.
    val rows = buildList {
        if (tabs.todayVisible && !tabs.todayFirst) {
            add(TabId.QURAN)
            add(TabId.TODAY)
        } else {
            add(TabId.TODAY)
            add(TabId.QURAN)
        }
        add(TabId.SETTINGS)
    }
    Box(modifier.fillMaxSize().background(colors.bg)) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(horizontal = QhSpacing.screen)
                .padding(bottom = QhSpacing.x8),
        ) {
            Box(Modifier.fillMaxWidth().heightIn(min = 56.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.align(Alignment.CenterStart)) {
                    QhIconButton(icon = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = backLabel, onClick = onBack, filled = false)
                }
                Text(copy.tabsSection, style = QhTheme.type.title2, color = colors.ink)
            }
            Spacer(Modifier.height(QhSpacing.x2))
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(colors.bg).padding(vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                TabBarPreview(tabs, tabsCopy.tabToday, tabsCopy.tabQuran, tabsCopy.tabSettings, tabsCopy.barDescription)
            }
            Text(
                copy.tabsPreviewBelow,
                style = QhTheme.type.label.copy(fontWeight = FontWeight.Normal),
                color = colors.inkTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
            )
            Spacer(Modifier.height(22.dp))
            TabsCard {
                rows.forEachIndexed { index, id ->
                    if (index > 0) QhRowDivider(startIndent = QhSpacing.x4)
                    val movable = id != TabId.SETTINGS && tabs.todayVisible
                    TabRow(
                        icon = when (id) {
                            TabId.TODAY -> Icons.Rounded.Today
                            TabId.QURAN -> Icons.AutoMirrored.Rounded.MenuBook
                            TabId.SETTINGS -> Icons.Rounded.Settings
                        },
                        title = when (id) {
                            TabId.TODAY -> tabsCopy.tabToday
                            TabId.QURAN -> tabsCopy.tabQuran
                            TabId.SETTINGS -> tabsCopy.tabSettings
                        },
                        hint = when (id) {
                            TabId.TODAY -> copy.tabTodayHint
                            TabId.QURAN -> copy.tabQuranHint
                            TabId.SETTINGS -> copy.tabSettingsHint
                        },
                        on = id != TabId.TODAY || tabs.todayVisible,
                        locked = id != TabId.TODAY,
                        movable = movable,
                        moveLabel = copy.move,
                        onToggle = { visible ->
                            haptics.perform(HapticKind.Tick)
                            onSetTodayVisible(visible)
                        },
                        onMove = {
                            haptics.perform(HapticKind.Segment)
                            // Today moves to the other side of the Quran.
                            onSetTodayFirst(!tabs.todayFirst)
                        },
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            TabsCard {
                Row(Modifier.fillMaxWidth().heightIn(min = 54.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(copy.firstTab, style = QhTheme.type.body, color = colors.ink, modifier = Modifier.weight(1f))
                    Text(firstName, style = QhTheme.type.body, color = colors.inkSecondary)
                }
            }
            Text(
                copy.tabsFirstCaption,
                style = QhTheme.type.label.copy(fontWeight = FontWeight.Normal),
                color = colors.inkTertiary,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
            )
            Box(
                Modifier
                    .padding(top = 18.dp)
                    .fillMaxWidth()
                    .heightIn(min = QhSpacing.minTouch)
                    .pressable(onClick = onReset, role = Role.Button),
                contentAlignment = Alignment.Center,
            ) {
                Text(copy.tabsReset, style = QhTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = colors.primary)
            }
        }
    }
}

@Composable
private fun TabsCard(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(MockCardShape).background(QhTheme.colors.surface)) { content() }
}

@Composable
private fun TabRow(
    icon: ImageVector,
    title: String,
    hint: String,
    on: Boolean,
    locked: Boolean,
    movable: Boolean,
    moveLabel: String,
    onToggle: (Boolean) -> Unit,
    onMove: () -> Unit,
) {
    val colors = QhTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 66.dp)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // The handle: a tap moves the tab one place (there are only two that move); the locked ones leave the slot empty.
        Box(Modifier.size(QhSpacing.minTouch), contentAlignment = Alignment.Center) {
            if (movable) {
                Box(
                    Modifier
                        .size(QhSpacing.minTouch)
                        .pressable(onClick = onMove, shape = RoundedCornerShape(12.dp), role = Role.Button)
                        .semantics { contentDescription = "$moveLabel: $title" },
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.DragHandle, contentDescription = null, tint = colors.inkTertiary, modifier = Modifier.size(22.dp)) }
            }
        }
        Box(Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(colors.primaryContainer), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
        }
        Column(Modifier.weight(1f).padding(start = 8.dp)) {
            Text(title, style = QhTheme.type.body, color = colors.ink)
            Text(hint, style = QhTheme.type.label.copy(fontWeight = FontWeight.Normal), color = colors.inkSecondary)
        }
        Switch(
            checked = on,
            onCheckedChange = if (locked) null else onToggle,
            enabled = !locked,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onPrimary,
                checkedTrackColor = colors.primary,
                checkedBorderColor = colors.primary,
                uncheckedThumbColor = colors.inkTertiary,
                uncheckedTrackColor = colors.surfaceStrong,
                uncheckedBorderColor = colors.inkTertiary,
                disabledCheckedThumbColor = colors.onPrimary,
                disabledCheckedTrackColor = colors.primary.copy(alpha = 0.45f),
                disabledCheckedBorderColor = colors.primary.copy(alpha = 0f),
            ),
            modifier = Modifier.padding(end = 8.dp),
        )
    }
}
