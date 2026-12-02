package tj.app.quran_todo.ui.season

import tj.app.quran_todo.common.analytics.trackedValue
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import org.koin.compose.koinInject
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.season.SeasonNotifyController
import tj.app.quran_todo.season.SeasonNotifyKind
import tj.app.quran_todo.ui.components.QhRowDivider
import tj.app.quran_todo.ui.components.QhSwitchRow
import tj.app.quran_todo.ui.i18n.rememberSeasonUiCopy
import tj.app.quran_todo.ui.reminder.rememberReminderPermissionRequest
import tj.app.quran_todo.ui.settings.SettingsSection
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * "Seasonal reminders" of the settings: a switch for each kind (Ramadan is on from the start, the others are off). Local notifications
 * only; turning one on asks for the notification permission at that moment (Android 13 and later).
 */
@Composable
internal fun SeasonSection(language: AppLanguage, modifier: Modifier = Modifier, title: String? = null) {
    val controller = koinInject<SeasonNotifyController>()
    val copy = rememberSeasonUiCopy(language)
    val on by controller.notify.collectAsState()
    var pending by remember { mutableStateOf<SeasonNotifyKind?>(null) }
    val requestPermission = rememberReminderPermissionRequest { granted ->
        val kind = pending
        pending = null
        if (granted && kind != null) controller.setEnabled(kind, true)
    }
    SettingsSection(title = title, modifier = modifier) {
        SeasonNotifyKind.entries.forEachIndexed { index, kind ->
            if (index > 0) QhRowDivider()
            QhSwitchRow(
                title = copy.notifyLabel(kind),
                checked = kind in on,
                onCheckedChange = trackedValue("season_section_pending") { enable ->
                    if (enable) {
                        pending = kind
                        requestPermission()
                    } else {
                        controller.setEnabled(kind, false)
                    }
                },
                icon = Icons.Rounded.CalendarMonth,
                iconTint = QhTheme.colors.primary,
            )
        }
    }
}
