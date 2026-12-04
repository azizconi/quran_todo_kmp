package tj.app.quran_todo.ui.settings

import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.KoinExperimentalAPI
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.ui.adaptive.readableWidth
import tj.app.quran_todo.ui.components.QhCard
import tj.app.quran_todo.ui.components.QhLargeTopBar
import tj.app.quran_todo.ui.components.QhRowDivider
import tj.app.quran_todo.ui.components.rememberQhTopBarState
import tj.app.quran_todo.ui.i18n.rememberSettingsCopy
import tj.app.quran_todo.ui.i18n.rememberSettingsHubCopy
import tj.app.quran_todo.ui.i18n.rememberTodayCopy
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.navigation.SettingsPageId
import tj.app.quran_todo.ui.reminder.formatReminderTime
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme
import tj.app.quran_todo.ui.today.GoalRings
import tj.app.quran_todo.ui.today.TodayViewModel
import tj.app.quran_todo.ui.translation.rememberChosenEdition

/**
 * The root of the Settings tab, minimal: the large title, one card with the features (the best of the app first), and one rounded
 * group of six rows (colored tile, title, the current value, chevron). Everything else lives one tap down, on the pages
 * [SettingsPageId] and `Dest.MyGoals`. From a font scale of 1.3 the value goes under the title, so nothing is cut.
 */
@OptIn(KoinExperimentalAPI::class)
@Composable
fun SettingsScreen(
    onOpenMyGoals: () -> Unit,
    onOpenPage: (SettingsPageId) -> Unit,
    /** The bottom space of the list as a tab: the mini player is the only thing over it (the bar owns the navigation inset). Null: a pushed screen. */
    tabBottomSpace: Dp? = null,
    /** List-detail (wide windows): the page open beside the list; its row is marked. */
    selected: SettingsPageId? = null,
) {
    val language = LocalAppLanguage.current
    val copy = rememberSettingsCopy(language)
    val hub = rememberSettingsHubCopy()
    val context = LocalContext.current
    val density = LocalDensity.current
    val prefs = koinInject<UiPrefs>()

    // The values on the right: the active goals, the translation, the reminder time.
    val todayCopy = rememberTodayCopy()
    val goalsUi by koinViewModel<TodayViewModel>().ui.collectAsState()
    // One goal by name, several by count (a list of names was cut off with an ellipsis), none as a dash.
    val activeGoals = GoalRings.Order.filter { it in goalsUi.goals.enabled }
    val goalsValue = when (activeGoals.size) {
        0 -> "\u2014"
        1 -> todayCopy.goalName(activeGoals[0])
        else -> activeGoals.size.toString()
    }
    val edition = rememberChosenEdition(language)
    val reminderOn by prefs.reminderEnabled.collectAsState()
    val reminderMinute by prefs.reminderMinuteOfDay.collectAsState()
    val reminderValue = if (reminderOn) {
        formatReminderTime(reminderMinute, android.text.format.DateFormat.is24HourFormat(context))
    } else {
        hub.off
    }

    val scrollState = rememberScrollState()
    val topBarState = rememberQhTopBarState(scrollState)
    val statusBarTop = WindowInsets.statusBars.getTop(density)
    val estimatedBarPx = statusBarTop + with(density) {
        (56.dp + QhTheme.type.display.lineHeight.toDp() + QhSpacing.x2).roundToPx()
    }
    var expandedBarPx by remember { mutableIntStateOf(estimatedBarPx) }
    val navigationBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val stacked = density.fontScale >= StackedValueFontScale

    Box(
        Modifier
            .fillMaxSize()
            .background(QhTheme.colors.bgGrouped),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(
                    top = with(density) { expandedBarPx.toDp() } + QhSpacing.x2,
                    bottom = tabBottomSpace ?: (navigationBottom + QhSpacing.x8),
                )
        ) {
          Column(
            Modifier.readableWidth().padding(horizontal = QhSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(QhSpacing.x5),
          ) {
            FeaturesCard(
                title = hub.featuresTitle,
                subtitle = hub.featuresSubtitle,
                onClick = tracked("settings_screen_open_page") { onOpenPage(SettingsPageId.Features) },
                selected = selected == SettingsPageId.Features,
            )
            QhCard(contentPadding = PaddingValues(0.dp)) {
                HubRow(hub.rowGoals, goalsValue, Icons.Rounded.TrackChanges, TileGoals, stacked, tracked("settings_hub_goals", onOpenMyGoals), false)
                QhRowDivider()
                HubRow(
                    hub.rowReading, hub.translationValue(edition.name.of(language)), Icons.Rounded.MenuBook, TileReading, stacked,
                    tracked("settings_hub_reading") { onOpenPage(SettingsPageId.Reading) }, selected == SettingsPageId.Reading,
                )
                QhRowDivider()
                HubRow(hub.rowLook, null, Icons.Rounded.TextFields, TileLook, stacked, tracked("settings_hub_look") { onOpenPage(SettingsPageId.Look) }, selected == SettingsPageId.Look)
                QhRowDivider()
                HubRow(hub.rowReminders, reminderValue, Icons.Rounded.Alarm, TileReminders, stacked, tracked("settings_hub_reminders") { onOpenPage(SettingsPageId.Reminders) }, selected == SettingsPageId.Reminders)
                QhRowDivider()
                HubRow(hub.rowData, null, Icons.Rounded.Storage, TileData, stacked, tracked("settings_hub_data") { onOpenPage(SettingsPageId.Data) }, selected == SettingsPageId.Data)
                QhRowDivider()
                HubRow(hub.rowAbout, null, Icons.Rounded.Info, TileAbout, stacked, tracked("settings_hub_about") { onOpenPage(SettingsPageId.About) }, selected == SettingsPageId.About)
            }
          }
        }
        QhLargeTopBar(
            backdrop = QhTheme.colors.bgGrouped,
            title = copy.native.settingsTitle,
            state = topBarState,
            modifier = Modifier.onSizeChanged { size ->
                // Only an unscrolled bar is fully expanded.
                if (scrollState.value == 0) expandedBarPx = size.height
            },
        )
    }
}

/** From this font scale the value of a row goes under its title (the settings of the app are read at 2.0 too). */
private const val StackedValueFontScale = 1.3f

// The tiles of the six rows (docs: owner's canvas). Solid colors with a white icon read on every palette and in the dark theme.
private val TileGoals = Color(0xFF0E6B52)
private val TileReading = Color(0xFF3F7F9A)
private val TileLook = Color(0xFF5B6660)
private val TileReminders = Color(0xFF6A7F3A)
private val TileData = Color(0xFF7B6A58)
private val TileAbout = Color(0xFF2F4A42)
private val TileFeatures = Color(0xFFA97B2C)

@Composable
private fun SolidTile(icon: ImageVector, color: Color, size: Dp, iconSize: Dp, radius: Dp) {
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(radius))
            .background(color),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(iconSize))
    }
}

/** The big card on top: what the app can do. It opens the page of the features. */
@Composable
private fun FeaturesCard(title: String, subtitle: String, onClick: () -> Unit, selected: Boolean = false) {
    val colors = QhTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(QhTheme.shapes.xl)
            .background(if (selected) colors.primaryContainer else colors.surface)
            .pressable(onClick = onClick, shape = QhTheme.shapes.xl, role = Role.Button)
            .heightIn(min = 72.dp)
            .padding(QhSpacing.x4),
        horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3 + 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SolidTile(Icons.Rounded.GridView, TileFeatures, size = 52.dp, iconSize = 28.dp, radius = 14.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, style = QhTheme.type.title1, color = colors.ink)
            Text(text = subtitle, style = QhTheme.type.callout, color = colors.inkSecondary)
        }
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.inkTertiary,
            modifier = Modifier.size(QhSpacing.iconBar),
        )
    }
}

/** One row of the group: a 30dp tile, the title, the short current value (right of the title, or under it from font scale 1.3), a chevron. */
@Composable
private fun HubRow(
    title: String,
    value: String?,
    icon: ImageVector,
    tile: Color,
    stacked: Boolean,
    onClick: () -> Unit,
    selected: Boolean,
) {
    val colors = QhTheme.colors
    val shownValue = value?.takeIf { it.isNotBlank() }
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (selected) colors.primaryContainer.copy(alpha = 0.55f) else Color.Transparent)
            .pressable(onClick = onClick, scale = 0.99f, role = Role.Button)
            .heightIn(min = 56.dp)
            .padding(horizontal = QhSpacing.card, vertical = QhSpacing.x3),
        horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SolidTile(icon, tile, size = 30.dp, iconSize = 18.dp, radius = 8.dp)
        // The title is measured first (it never gets squeezed by the value); the value takes what is left, right-aligned, and
        // truncates first. From font scale 1.3 the value goes under the title.
        val inline = !stacked && shownValue != null
        Column(if (inline) Modifier.widthIn(max = 240.dp) else Modifier.weight(1f)) {
            Text(text = title, style = QhTheme.type.title2, color = colors.ink)
            if (stacked && shownValue != null) {
                Text(text = shownValue, style = QhTheme.type.callout, color = colors.inkSecondary)
            }
        }
        if (inline) {
            Text(
                text = shownValue!!,
                style = QhTheme.type.callout,
                color = colors.inkSecondary,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.width(0.dp))
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.inkTertiary,
            modifier = Modifier.size(QhSpacing.iconBar),
        )
    }
}
