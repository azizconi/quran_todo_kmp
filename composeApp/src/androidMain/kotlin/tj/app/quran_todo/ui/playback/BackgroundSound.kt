package tj.app.quran_todo.ui.playback

import tj.app.quran_todo.common.analytics.tracked
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.app.Activity
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.i18n.AudioCopy
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * UX26-J: «Звук при выключенном экране». The app does not ask for `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` (the store treats it as a risk);
 * it opens the system list of apps that are exempt from battery optimization, where the person picks the app, and falls back to the
 * details screen of the app when a phone has no such list.
 */
internal object BackgroundSound {
    /** True when the system lets the app work in the background without limits (the answer of `PowerManager`). */
    fun isAllowed(context: Context): Boolean {
        val power = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return power.isIgnoringBatteryOptimizations(context.packageName)
    }

    /** Opens the list of battery optimization; on a phone that has none, the details screen of the app. */
    fun openSettings(context: Context) {
        val list = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        val details = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
        for (intent in listOf(list, details)) {
            if (context.findActivity() == null) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                context.startActivity(intent)
                return
            } catch (_: ActivityNotFoundException) {
                // The next one.
            } catch (_: SecurityException) {
                // Some makers close the screen to apps: the next one.
            }
        }
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}

/** Whether the app may run in the background, read again each time the screen comes back (the person may have changed it in Settings). */
@Composable
internal fun rememberBackgroundSoundAllowed(): Boolean {
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(BackgroundSound.isAllowed(context)) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) allowed = BackgroundSound.isAllowed(context)
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    return allowed
}

/**
 * The card above the player after the system killed the sound: «Звук остановился, когда погас экран? Разрешите приложению работать в
 * фоне.» with «Открыть настройки» and «Не сейчас». It appears only when [PlaybackKillTracker.shouldShowCard] says so, counts itself as
 * shown, and at most twice in all. It sits above the dock of the reader, among the chips.
 */
@Composable
fun BackgroundSoundCard(copy: AudioCopy, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val tracker = remember { PlaybackKillTracker.get(context) }
    var visible by remember { mutableStateOf(tracker.shouldShowCard(BackgroundSound.isAllowed(context))) }
    // One showing is counted when it first reaches the screen, not on every recomposition.
    LaunchedEffect(Unit) { if (visible) tracker.onCardShown() }
    if (!visible) return
    val colors = QhTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = QhSpacing.screen),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(colors.surface, QhTheme.shapes.lg)
                .padding(QhSpacing.card),
            verticalArrangement = Arrangement.spacedBy(QhSpacing.x3),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3), verticalAlignment = Alignment.Top) {
                Icon(Icons.Rounded.BatteryAlert, contentDescription = null, tint = colors.gold, modifier = Modifier.size(24.dp))
                Text(copy.backgroundCard, style = QhTheme.type.body, color = colors.ink)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2), modifier = Modifier.fillMaxWidth()) {
                QhButton(
                    text = copy.backgroundOpenSettings,
                    onClick = tracked("background_sound_card_card_answered") {
                        tracker.onCardAnswered()
                        visible = false
                        BackgroundSound.openSettings(context)
                    },
                    modifier = Modifier.weight(1f),
                    variant = QhButtonVariant.Primary,
                    size = QhButtonSize.M,
                )
                QhButton(
                    text = copy.backgroundNotNow,
                    onClick = tracked("background_sound_card_card_answered_2") {
                        tracker.onCardAnswered()
                        visible = false
                    },
                    modifier = Modifier.weight(1f),
                    variant = QhButtonVariant.Tonal,
                    size = QhButtonSize.M,
                )
            }
        }
    }
}
