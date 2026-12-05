package tj.app.quran_todo.ui.mushaf

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import tj.app.quran_todo.common.analytics.tracked
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.i18n.ReaderVoiceCopy
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme
import tj.app.quran_todo.voice.FollowSession

/**
 * The one floating mic of every voice session over the mushaf («Текст виден» and «По памяти»): a round button with a pulse that swells
 * with the voice, dragged anywhere; a tap opens the panel of the session (the follow panel, or the panel of «По памяти»).
 */
@Composable
internal fun VoiceMic(
    level: Float,
    description: String,
    reduced: Boolean,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = QhTheme.colors
    var drag by remember { mutableStateOf(Offset.Zero) }
    val swell = if (reduced) 0f else level.coerceIn(0f, 1f)
    Box(
        modifier
            .offset { IntOffset(drag.x.roundToInt(), drag.y.roundToInt()) }
            .pointerInput(Unit) {
                detectDragGestures { change, amount ->
                    change.consume()
                    drag += amount
                }
            }
            .size(76.dp)
            .semantics { role = Role.Button; contentDescription = description }
            .clickable(onClick = tracked("voice_mic_open", onOpen)),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(70.dp).scale(0.8f + swell * 0.2f).clip(CircleShape).background(colors.primary.copy(alpha = 0.2f)))
        Box(Modifier.size(58.dp).clip(CircleShape).background(colors.primary), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Mic, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(24.dp))
        }
    }
}

/** The mic with the pulse, in a panel row (the same shape as the one of «По памяти»). */
@Composable
internal fun PulseMic(level: Float, reduced: Boolean) {
    val colors = QhTheme.colors
    Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(48.dp)
                .scale(1f + (if (reduced) 0f else level.coerceIn(0f, 1f)) * 0.3f)
                .clip(CircleShape)
                .background(colors.primaryContainer.copy(alpha = 0.6f)),
        )
        Box(Modifier.size(42.dp).clip(CircleShape).background(colors.primary), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Mic, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(20.dp))
        }
    }
}

/**
 * The panel of «Текст виден»: what it hears, a line when something is wrong (read louder, the place was not heard), fold into the
 * round mic, stop. It also has the other states (the model downloads, the microphone is not allowed, it failed, the passage is done).
 */
@Composable
internal fun FollowPanel(
    state: FollowSession.State,
    level: Float,
    downloadProgress: Float?,
    copy: ReaderVoiceCopy,
    reduced: Boolean,
    onCollapse: () -> Unit,
    onStop: () -> Unit,
    onOpenSettings: () -> Unit,
    onAgain: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = QhTheme.colors
    val shape = QhTheme.shapes.xl
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = QhSpacing.x3)
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.hairline, shape)
            .padding(QhSpacing.x4),
        verticalArrangement = Arrangement.spacedBy(QhSpacing.x2),
    ) {
        when (state.phase) {
            FollowSession.Phase.Idle -> Unit
            FollowSession.Phase.Preparing -> {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = colors.primary)
                    Text(
                        text = downloadProgress?.let { copy.voiceDownloading((it * 100).toInt()) } ?: copy.voicePreparing,
                        style = QhTheme.type.callout,
                        color = colors.inkSecondary,
                    )
                }
                StopRow(copy, onStop)
            }
            FollowSession.Phase.Listening, FollowSession.Phase.Interrupted -> {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
                    PulseMic(level, reduced)
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = followTitle(state, copy),
                            style = QhTheme.type.title2,
                            color = colors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val line = when {
                            state.phase == FollowSession.Phase.Interrupted -> copy.voiceInterrupted
                            state.quiet -> copy.louder
                            state.fellBack && state.ayahsDone == 0 -> copy.locateFallback
                            else -> null
                        }
                        if (line != null) Text(line, style = QhTheme.type.label, color = colors.inkSecondary)
                    }
                    Box(
                        Modifier.size(48.dp).clickable(onClick = tracked("follow_collapse", onCollapse)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.ExpandMore, contentDescription = copy.collapse, tint = colors.inkSecondary)
                    }
                }
                StopRow(copy, onStop)
            }
            FollowSession.Phase.PermissionDenied -> {
                Text(copy.micDeniedTitle, style = QhTheme.type.title2, color = colors.ink)
                Text(copy.micDeniedBody, style = QhTheme.type.callout, color = colors.inkSecondary)
                QhButton(text = copy.openSettings, onClick = tracked("follow_open_settings", onOpenSettings), icon = Icons.Rounded.Settings, modifier = Modifier.fillMaxWidth())
                StopRow(copy, onStop)
            }
            FollowSession.Phase.Failed -> {
                Text(copy.voiceFailed, style = QhTheme.type.callout, color = colors.inkSecondary)
                QhButton(text = copy.againAction, onClick = tracked("follow_again", onAgain), icon = Icons.Rounded.Refresh, modifier = Modifier.fillMaxWidth())
                StopRow(copy, onStop)
            }
            FollowSession.Phase.Done -> {
                Text(copy.memoryDone, style = QhTheme.type.title2, color = colors.ink)
                QhButton(
                    text = copy.doneAction,
                    onClick = tracked("follow_done", onStop),
                    variant = QhButtonVariant.Tonal,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** What the session says now: that it looks for the place, or the ayah being read. */
internal fun followTitle(state: FollowSession.State, copy: ReaderVoiceCopy): String =
    if (state.locating) copy.findingPlace else copy.listening(state.ayah)

@Composable
private fun StopRow(copy: ReaderVoiceCopy, onStop: () -> Unit) {
    QhButton(
        text = copy.stop,
        onClick = tracked("follow_stop", onStop),
        icon = Icons.Rounded.Stop,
        variant = QhButtonVariant.Tonal,
        modifier = Modifier.fillMaxWidth(),
    )
}
