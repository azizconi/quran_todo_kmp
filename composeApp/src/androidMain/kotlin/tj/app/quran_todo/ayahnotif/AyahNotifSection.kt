package tj.app.quran_todo.ayahnotif

import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import tj.app.quran_todo.common.analytics.AppTelemetry
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.common.reminder.ReminderSync
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.components.QhRowDivider
import tj.app.quran_todo.ui.components.QhSegmentedControl
import tj.app.quran_todo.ui.components.QhSwitchRow
import tj.app.quran_todo.ui.reminder.ReminderPermission
import tj.app.quran_todo.ui.reminder.rememberReminderPermissionRequest
import tj.app.quran_todo.ui.settings.SettingsReveal
import tj.app.quran_todo.ui.settings.SettingsSection
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * The "Ayah notification" block of Settings (plan §9.1: to be put into the reminders part of `SettingsScreen` after the merge): the switch,
 * and while it is on how often, when, the note and "Show an example". Turning it on asks the notification permission first (Android 13+);
 * a refusal leaves it off. When notifications are off in the system the block says so and opens the system settings.
 */
@Composable
fun AyahNotifSection(modifier: Modifier = Modifier, language: AppLanguage = LocalAppLanguage.current) {
    val context = LocalContext.current
    val app = context.applicationContext
    val prefs = remember { AyahNotifAndroid.prefs(app) }
    val settings by prefs.settings.collectAsState()
    val copy = remember(language) { ayahNotifCopy(language) }
    val scope = rememberCoroutineScope()
    var systemRevision by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { systemRevision++ }
    val blocked = remember(systemRevision, settings.enabled) { settings.enabled && !AyahNotifAndroid.canPost(app) }
    val afterFajr = remember { AyahNotifPlanning.morningFollowsFajr(AyahNotifAndroid.seasonPrefs()) }

    fun apply(change: () -> Unit) {
        change()
        AyahNotifAnalytics.settingsChanged(prefs.settings.value)
        scope.launch(Dispatchers.Default) {
            runCatching { ReminderSync.sync(app) }.onFailure { AppTelemetry.logError(throwable = it, context = "ayah_notif_settings_sync_failed") }
        }
    }

    val requestPermission = rememberReminderPermissionRequest { granted ->
        systemRevision++
        if (granted) apply { prefs.setEnabled(true) }
    }

    SettingsSection(title = null, modifier = modifier) {
        QhSwitchRow(
            title = copy.featureTitle,
            checked = settings.enabled,
            onCheckedChange = { on -> if (on) requestPermission() else apply { prefs.setEnabled(false) } },
            icon = Icons.AutoMirrored.Rounded.MenuBook,
            iconTint = QhTheme.colors.primary,
        )
        // The options only matter while the switch is on; they open with the gentle spring, as on iOS.
        SettingsReveal(visible = settings.enabled) {
            Column {
            QhRowDivider()
            Choice(copy.frequencyLabel, AyahFrequency.entries.map(copy::frequency), AyahFrequency.entries.indexOf(settings.frequency)) {
                apply { prefs.setFrequency(AyahFrequency.entries[it]) }
            }
            QhRowDivider()
            Choice(copy.timeLabel, AyahSlot.entries.map { copy.slot(it, afterFajr) }, AyahSlot.entries.indexOf(settings.slot)) {
                apply { prefs.setSlot(AyahSlot.entries[it]) }
            }
            QhRowDivider()
            QhSwitchRow(
                title = copy.hideOnLockScreen,
                checked = settings.hideOnLockScreen,
                onCheckedChange = { on -> apply { prefs.setHideOnLockScreen(on) } },
                icon = Icons.Rounded.Lock,
                iconTint = QhTheme.colors.primary,
            )
            QhRowDivider()
            Row(Modifier.fillMaxWidth().padding(horizontal = QhSpacing.card, vertical = QhSpacing.x3)) {
                QhButton(
                    text = copy.sample,
                    onClick = tracked("ayah_notif_sample") {
                        scope.launch {
                            val shown = runCatching { withContext(Dispatchers.Default) { AyahNotifNotifier.showSample(app) } }
                                .onFailure { AppTelemetry.logError(throwable = it, context = "ayah_notif_sample_failed") }
                            // A failure or a refusal is said, not swallowed: the button must never do nothing without a word.
                            if (shown.getOrNull() != true) {
                                Toast.makeText(context, if (shown.isFailure) copy.sampleFailed else copy.blocked, Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    variant = QhButtonVariant.Tonal,
                    size = QhButtonSize.S,
                )
            }
            }
        }
        if (blocked) {
            QhRowDivider()
            Column(
                Modifier.fillMaxWidth().padding(horizontal = QhSpacing.card, vertical = QhSpacing.x3),
                verticalArrangement = Arrangement.spacedBy(QhSpacing.x2),
            ) {
                Text(text = copy.blocked, style = QhTheme.type.callout, color = QhTheme.colors.inkSecondary)
                QhButton(
                    text = copy.openSettings,
                    onClick = tracked("ayah_notif_open_settings") { ReminderPermission.openSystemSettings(context) },
                    variant = QhButtonVariant.Tonal,
                    size = QhButtonSize.S,
                )
            }
        }
    }
}

/** A label and a segmented choice under it (the words wrap at large text sizes instead of shrinking). */
@Composable
private fun Choice(label: String, options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = QhSpacing.card, vertical = QhSpacing.x3),
        verticalArrangement = Arrangement.spacedBy(QhSpacing.x2),
    ) {
        Text(text = label, style = QhTheme.type.body, color = QhTheme.colors.ink)
        QhSegmentedControl(options = options, selectedIndex = selected, onSelect = onSelect)
    }
}
