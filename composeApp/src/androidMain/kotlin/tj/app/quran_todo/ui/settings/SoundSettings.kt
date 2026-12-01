package tj.app.quran_todo.ui.settings

import tj.app.quran_todo.common.analytics.tracked
import tj.app.quran_todo.ui.components.QhRowDivider
import tj.app.quran_todo.ui.playback.rememberBackgroundSoundAllowed
import tj.app.quran_todo.ui.playback.BackgroundSound
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.ui.platform.LocalContext
import tj.app.quran_todo.common.analytics.AnalyticsValues
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.koin.compose.koinInject
import tj.app.quran_todo.common.audio.Reciter
import tj.app.quran_todo.common.audio.ReciterGroup
import tj.app.quran_todo.common.audio.Reciters
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.ui.components.DotSpinner
import tj.app.quran_todo.ui.components.LocalToaster
import tj.app.quran_todo.ui.components.QhSectionHeader
import tj.app.quran_todo.ui.components.QhSheet
import tj.app.quran_todo.ui.components.QhNavRow
import tj.app.quran_todo.ui.components.QhValueRow
import tj.app.quran_todo.ui.components.ToastKind
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.i18n.AudioCopy
import tj.app.quran_todo.ui.i18n.rememberAudioCopy
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.orSnap
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.playback.PreviewState
import tj.app.quran_todo.ui.playback.rememberReciterPreview
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * The reciter row of the "Sound" section. It keeps its own state (the reciter sheet) so the settings screen only places it. The
 * audio on the phone (downloads and the listening cache) moved to "Downloads and storage".
 *
 * @param reciterTitle the title of the reciter row ("Reciter") in the language of the screen.
 */
@Composable
internal fun SoundVoiceRows(language: AppLanguage, reciterTitle: String) {
    val prefs = koinInject<UiPrefs>()
    val reciter by prefs.reciter.collectAsState()
    var sheetOpen by remember { mutableStateOf(false) }

    QhValueRow(
        title = reciterTitle,
        value = reciter.shortName(language),
        onClick = tracked("sound_voice_rows_sheet_open") { sheetOpen = true },
        icon = Icons.Rounded.RecordVoiceOver,
        iconTint = QhTheme.colors.gold,
    )

    if (sheetOpen) {
        ReciterPickerSheet(title = reciterTitle, language = language, onDismiss = { sheetOpen = false })
    }

    // UX26-J: «Звук при выключенном экране»: allowed or limited by the system, and the same action as the card of the reader.
    val audio = rememberAudioCopy(language)
    val context = LocalContext.current
    QhRowDivider()
    // Not a status row: a button that helps when the sound breaks off with the screen off; it opens the system battery screen.
    QhNavRow(
        title = audio.backgroundHelp,
        onClick = tracked("sound_voice_rows_open_settings") { BackgroundSound.openSettings(context) },
        icon = Icons.Rounded.BatteryChargingFull,
        iconTint = QhTheme.colors.gold,
    )
    // Some makers keep the switch elsewhere: one line says where.
    Text(
        text = audio.backgroundVendorHint,
        style = QhTheme.type.callout,
        color = QhTheme.colors.inkSecondary,
        modifier = Modifier.padding(horizontal = QhSpacing.card, vertical = QhSpacing.x2),
    )
}

/**
 * The reciter sheet bound to the saved reciter. The settings row and the expanded player dock both open it, so the list, the samples
 * and the storage are the same in both places.
 */
@Composable
internal fun ReciterPickerSheet(title: String, language: AppLanguage, onDismiss: () -> Unit) {
    val prefs = koinInject<UiPrefs>()
    val reciter by prefs.reciter.collectAsState()
    ReciterSheet(
        title = title,
        copy = rememberAudioCopy(language),
        language = language,
        selected = reciter,
        onSelect = prefs::setReciter,
        onDismiss = onDismiss,
    )
}

/**
 * The twelve reciters as cards in three groups (for memorizing, murattal, mujawwad): name, a short line about the style and tempo, a
 * sample button (Surah 112, ayah 1) and a check on the chosen one. The choice applies at once; the sheet stays open so the voices can be
 * compared.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReciterSheet(
    title: String,
    copy: AudioCopy,
    language: AppLanguage,
    selected: Reciter,
    onSelect: (Reciter) -> Unit,
    onDismiss: () -> Unit,
) {
    val toaster = LocalToaster.current
    val preview = rememberReciterPreview()
    val previewState by preview.state.collectAsState()
    LaunchedEffect(preview) {
        preview.failures.collect { toaster.show(copy.sampleFailed, ToastKind.Error) }
    }
    QhSheet(
        onDismiss = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        analyticsName = AnalyticsValues.SHEET_RECITER_PICKER,
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(QhSpacing.x2),
        ) {
            Text(text = title, style = QhTheme.type.title1, color = QhTheme.colors.ink)
            Text(text = copy.reciterSheetHint, style = QhTheme.type.callout, color = QhTheme.colors.inkSecondary)
            // The list is in groups: for learning by heart first, then murattal, then mujawwad.
            ReciterGroup.entries.forEach { group ->
                val members = Reciters.inGroup(group)
                if (members.isEmpty()) return@forEach
                Spacer(Modifier.height(QhSpacing.x2))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    QhSectionHeader(copy.groupTitle(group))
                    if (group == ReciterGroup.Teaching) {
                        Text(text = copy.groupTeachingHint, style = QhTheme.type.callout, color = QhTheme.colors.inkSecondary)
                    }
                }
                members.forEach { reciter ->
                    ReciterCard(
                        reciter = reciter,
                        language = language,
                        copy = copy,
                        selected = reciter == selected,
                        sample = previewState.glyphFor(reciter),
                        onSelect = { onSelect(reciter) },
                        onSample = { preview.toggle(reciter) },
                    )
                }
            }
        }
    }
}

private enum class SampleGlyph { Play, Loading, Stop }

private fun PreviewState.glyphFor(reciter: Reciter): SampleGlyph = when (this) {
    is PreviewState.Loading -> if (reciterId == reciter.id) SampleGlyph.Loading else SampleGlyph.Play
    is PreviewState.Playing -> if (reciterId == reciter.id) SampleGlyph.Stop else SampleGlyph.Play
    PreviewState.Idle -> SampleGlyph.Play
}

@Composable
private fun ReciterCard(
    reciter: Reciter,
    language: AppLanguage,
    copy: AudioCopy,
    selected: Boolean,
    sample: SampleGlyph,
    onSelect: () -> Unit,
    onSample: () -> Unit,
) {
    val colors = QhTheme.colors
    val shape = QhTheme.shapes.lg
    val container by animateColorAsState(
        targetValue = if (selected) colors.primaryContainer else colors.surface,
        animationSpec = QhMotion.snappy<Color>().orSnap(),
        label = "reciter-container",
    )
    val outline by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.hairline,
        animationSpec = QhMotion.snappy<Color>().orSnap(),
        label = "reciter-outline",
    )
    val badgeIn = QhMotion.bouncy<Float>().orSnap()
    val badgeOut = QhMotion.snappy<Float>().orSnap()

    Row(
        Modifier
            .fillMaxWidth()
            .pressable(onClick = tracked("reciter_card_select", onSelect), haptic = HapticKind.Segment, shape = shape, role = Role.RadioButton)
            .semantics { this.selected = selected }
            .clip(shape)
            .background(container)
            .border(if (selected) 1.5.dp else 1.dp, outline, shape)
            .heightIn(min = 72.dp)
            .padding(horizontal = QhSpacing.x3, vertical = QhSpacing.x2),
        horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SampleButton(glyph = sample, copy = copy, onClick = tracked("reciter_card_sample", onSample))
        Column(Modifier.weight(1f)) {
            Text(
                text = reciter.name(language),
                style = QhTheme.type.title2,
                color = if (selected) colors.onPrimaryContainer else colors.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = copy.styleOf(reciter),
                style = QhTheme.type.callout,
                color = colors.inkSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        AnimatedVisibility(
            visible = selected,
            enter = scaleIn(badgeIn, initialScale = 0.2f) + fadeIn(badgeOut),
            exit = scaleOut(badgeOut, targetScale = 0.2f) + fadeOut(badgeOut),
        ) {
            Icon(
                Icons.Rounded.Check,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(QhSpacing.iconBar + 2.dp),
            )
        }
    }
}

/** The round "play sample" button of a reciter: play, three dots while it loads, stop while it plays. */
@Composable
private fun SampleButton(glyph: SampleGlyph, copy: AudioCopy, onClick: () -> Unit) {
    val colors = QhTheme.colors
    val label = if (glyph == SampleGlyph.Play) copy.playSample else copy.stopSample
    Box(
        Modifier
            .size(QhSpacing.minTouch)
            .pressable(onClick = onClick, haptic = HapticKind.Tick, shape = CircleShape, onClickLabel = label)
            .clip(CircleShape)
            .background(colors.primary)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        when (glyph) {
            SampleGlyph.Loading -> DotSpinner(colors.onPrimary)
            SampleGlyph.Stop -> Icon(Icons.Rounded.Stop, null, tint = colors.onPrimary, modifier = Modifier.size(22.dp))
            SampleGlyph.Play -> Icon(Icons.Rounded.PlayArrow, null, tint = colors.onPrimary, modifier = Modifier.size(24.dp))
        }
    }
}
