package tj.app.quran_todo.ui.player

import tj.app.quran_todo.common.analytics.tracked
import tj.app.quran_todo.common.analytics.trackedValue
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tj.app.quran_todo.common.audio.RepeatMode
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.common.settings.SurahReaderPreferences
import tj.app.quran_todo.ui.components.AyahWheel
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.components.QhCard
import tj.app.quran_todo.ui.components.QhChip
import tj.app.quran_todo.ui.components.QhIconButton
import tj.app.quran_todo.ui.components.QhSectionHeader
import tj.app.quran_todo.ui.components.QhSegmentedControl
import tj.app.quran_todo.ui.components.QhSwitchRow
import tj.app.quran_todo.ui.components.QhValueRow
import tj.app.quran_todo.ui.components.DotSpinner
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.i18n.homeCopy
import tj.app.quran_todo.ui.i18n.rememberPlayerRepeatCopy
import tj.app.quran_todo.ui.i18n.rememberReadingCopy
import tj.app.quran_todo.ui.i18n.readerCopy
import tj.app.quran_todo.ui.motion.AnimatedCounter
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.playPauseTransition
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.playback.SleepTimer
import tj.app.quran_todo.ui.reader.formatAudioTime
import tj.app.quran_todo.ui.settings.ReciterPickerSheet
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

private val SpeedChoices = listOf(0.75f, 1f, 1.25f, 1.5f, 2f)
private val RepeatCounts = listOf(1, 3, 5, SurahReaderPreferences.RepeatForever)

private fun speedText(speed: Float): String = "${speed.toString().removeSuffix(".0")}×"

private fun countText(count: Int): String = if (count == SurahReaderPreferences.RepeatForever) "∞" else "$count×"

/**
 * The body of the player sheet: the ayah that sounds with the transport, then speed, repeat (ayah, passage, N times), the sleep timer,
 * the reciter, «after an ayah read the translation» and «open in the reader». Every setting is the one the reader had; the sheet only
 * calls [PlayerViewModel].
 */
@Composable
internal fun PlayerSheetBody(
    viewModel: PlayerViewModel,
    bottomInset: Dp,
    onOpenReader: () -> Unit,
    onCollapse: () -> Unit,
) {
    val ui by viewModel.sheet.collectAsStateWithLifecycle()
    val current = ui ?: return
    val language = LocalAppLanguage.current
    val reading = rememberReadingCopy(language)
    val reader = remember(language) { readerCopy(language) }
    val repeatCopy = rememberPlayerRepeatCopy(language)
    val colors = QhTheme.colors
    var reciterOpen by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = QhSpacing.x4)
            .padding(top = QhSpacing.x2, bottom = bottomInset + QhSpacing.x6),
        verticalArrangement = Arrangement.spacedBy(QhSpacing.x4),
    ) {
        // The ayah that sounds.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(current.surahName, style = QhTheme.type.title1, color = colors.ink, maxLines = 1)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${reader.ayah} ", style = QhTheme.type.callout, color = colors.inkSecondary)
                    AnimatedCounter(value = current.ayah, style = QhTheme.type.callout, color = colors.inkSecondary)
                    Text(" ${reader.ofWord} ${current.total}", style = QhTheme.type.callout, color = colors.inkSecondary)
                    val progress = current.repeatProgress
                    if (progress != null && progress.total > 1) {
                        Text(
                            "  ·  ${reading.playerRepeat} ${progress.done} ${reader.ofWord} ${progress.total}",
                            style = QhTheme.type.callout,
                            color = colors.primary,
                        )
                    }
                }
            }
            QhIconButton(icon = Icons.Rounded.KeyboardArrowDown, contentDescription = reader.collapsePlayer, onClick = tracked("player_sheet_body_collapse", onCollapse), filled = false)
        }

        TransportRow(viewModel = viewModel, ui = current)

        Section(reading.playerSpeed) {
            Chips(
                options = SpeedChoices.map { it to speedText(it) },
                selected = current.speed,
                onSelect = viewModel::setSpeed,
            )
        }

        Section(reading.playerRepeat) {
            RepeatBlock(viewModel = viewModel, ui = current)
        }

        Section(reading.sleepTimer) {
            val options = listOf(
                SleepTimer.Off to reader.sleepOff,
                SleepTimer.EndOfSurah to reader.sleepEndOfSurah,
                SleepTimer.Minutes(15) to reader.sleepMinutes(15),
                SleepTimer.Minutes(30) to reader.sleepMinutes(30),
            )
            Chips(options = options, selected = current.sleep, onSelect = viewModel::setSleep)
            if (current.sleep is SleepTimer.Minutes && current.sleepRemainingSeconds > 0) {
                Text(
                    reader.sleepLeft(formatAudioTime(current.sleepRemainingSeconds)),
                    style = QhTheme.type.callout,
                    color = colors.inkSecondary,
                )
            }
        }

        QhCard(contentPadding = PaddingValues(0.dp)) {
            QhValueRow(
                title = reading.reciter,
                value = current.reciterName,
                onClick = tracked("player_sheet_body_reciter_open") { reciterOpen = true },
                icon = Icons.Rounded.RecordVoiceOver,
                iconTint = colors.gold,
                valueMaxLines = 1,
            )
            // «After an ayah read the translation»: the phone's voice; without a voice for the language the row is dimmed and says so.
            val voiceMissing = current.voiceMissing
            QhSwitchRow(
                title = reading.readTranslationAfter,
                checked = current.readTranslation && !voiceMissing,
                onCheckedChange = trackedValue("player_sheet_body_set_read_translation", viewModel::setReadTranslation),
                description = if (voiceMissing) reading.voiceMissing else null,
                icon = Icons.Rounded.Translate,
                iconTint = colors.gold,
                enabled = !voiceMissing,
                modifier = Modifier.alpha(if (voiceMissing) 0.5f else 1f),
            )
        }

        QhButton(
            text = reading.openInReader,
            onClick = tracked("player_sheet_body_open_reader", onOpenReader),
            modifier = Modifier.fillMaxWidth(),
            variant = QhButtonVariant.Tonal,
            size = QhButtonSize.M,
            icon = Icons.AutoMirrored.Rounded.MenuBook,
        )
    }

    if (reciterOpen) {
        ReciterPickerSheet(title = repeatCopy.reciterRow, language = language, onDismiss = { reciterOpen = false })
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
        QhSectionHeader(title)
        content()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> Chips(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2),
        verticalArrangement = Arrangement.spacedBy(QhSpacing.x1),
    ) {
        options.forEach { (value, label) -> QhChip(label = label, selected = value == selected, onClick = tracked("chips_select") { onSelect(value) }) }
    }
}

private enum class SheetGlyph { Preparing, Error, Playing, Paused }

/** Previous, play / pause (the glyph flows from one to the other, №19) and next. */
@Composable
private fun TransportRow(viewModel: PlayerViewModel, ui: PlayerSheetUi) {
    val colors = QhTheme.colors
    val reduced = LocalReducedMotion.current
    val language = LocalAppLanguage.current
    val reader = remember(language) { readerCopy(language) }
    val home = remember(language) { homeCopy(language) }
    val glyph = when {
        ui.error -> SheetGlyph.Error
        ui.preparing -> SheetGlyph.Preparing
        ui.playing -> SheetGlyph.Playing
        else -> SheetGlyph.Paused
    }
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        QhIconButton(icon = Icons.Rounded.SkipPrevious, contentDescription = reader.previous, onClick = tracked("transport_row_previous", viewModel::previous), filled = false, iconSize = 28.dp)
        Spacer(Modifier.size(QhSpacing.x4))
        val label = if (ui.playing) reader.pause else reader.play
        Box(
            Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(colors.primary)
                .pressable(onClick = tracked("transport_row_toggle", viewModel::toggle), haptic = HapticKind.Tick, shape = CircleShape, onClickLabel = label)
                .semantics { contentDescription = label; stateDescription = if (ui.error) home.audioError else "" },
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(targetState = glyph, transitionSpec = { playPauseTransition(reduced) }, label = "sheet-play") { target ->
                when (target) {
                    SheetGlyph.Preparing -> DotSpinner(colors.onPrimary)
                    SheetGlyph.Error -> Icon(Icons.Rounded.Refresh, null, tint = colors.onPrimary, modifier = Modifier.size(30.dp))
                    SheetGlyph.Playing -> Icon(Icons.Rounded.Pause, null, tint = colors.onPrimary, modifier = Modifier.size(30.dp))
                    SheetGlyph.Paused -> Icon(Icons.Rounded.PlayArrow, null, tint = colors.onPrimary, modifier = Modifier.size(30.dp))
                }
            }
        }
        Spacer(Modifier.size(QhSpacing.x4))
        QhIconButton(icon = Icons.Rounded.SkipNext, contentDescription = reader.next, onClick = tracked("transport_row_next", viewModel::next), filled = false, iconSize = 28.dp)
    }
}

/** Repeat: off / the ayah N times / a passage N times. The mode is derived from what is stored; the tab just chosen stays shown. */
@Composable
private fun RepeatBlock(viewModel: PlayerViewModel, ui: PlayerSheetUi) {
    val repeatCopy = rememberPlayerRepeatCopy()
    val reading = rememberReadingCopy()
    val colors = QhTheme.colors
    val modes = remember { listOf(RepeatMode.None, RepeatMode.Ayah, RepeatMode.Passage) }
    var chosen by remember { mutableStateOf(ui.repeatMode) }
    LaunchedEffect(ui.repeatMode) { if (ui.repeatMode != RepeatMode.None) chosen = ui.repeatMode }
    Column(verticalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
        QhSegmentedControl(
            options = listOf(repeatCopy.modeNone, reading.repeatAyah, reading.repeatPassage),
            selectedIndex = modes.indexOf(chosen),
            onSelect = {
                chosen = modes[it]
                viewModel.selectRepeat(modes[it])
            },
        )
        when (chosen) {
            RepeatMode.None -> Unit
            RepeatMode.Ayah -> {
                Text(repeatCopy.ayahHint, style = QhTheme.type.callout, color = colors.inkSecondary)
                QhSegmentedControl(
                    options = RepeatCounts.map(::countText),
                    selectedIndex = RepeatCounts.indexOf(ui.ayahRepeat).coerceAtLeast(0),
                    onSelect = { viewModel.setAyahRepeat(RepeatCounts[it]) },
                )
            }
            RepeatMode.Passage -> PassageRepeat(viewModel = viewModel, ui = ui, hint = repeatCopy.passageHint)
        }
    }
}

@Composable
private fun PassageRepeat(viewModel: PlayerViewModel, ui: PlayerSheetUi, hint: String) {
    val colors = QhTheme.colors
    val language = LocalAppLanguage.current
    val reader = remember(language) { readerCopy(language) }
    val total = ui.total.coerceAtLeast(1)
    val passage = ui.passage
    var from by remember { mutableIntStateOf(passage?.first ?: ui.ayah.coerceIn(1, total)) }
    var to by remember { mutableIntStateOf(passage?.last ?: ui.ayah.coerceIn(1, total)) }
    var count by remember { mutableIntStateOf(5) }
    LaunchedEffect(passage) {
        if (passage != null) {
            from = passage.first
            to = passage.last
        }
    }
    val applied = passage != null && passage.first == from && passage.last == to
    Column(verticalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
        Text(hint, style = QhTheme.type.callout, color = colors.inkSecondary)
        Row(
            Modifier
                .fillMaxWidth()
                .nestedScroll(PlayerConsumeLeftover),
            horizontalArrangement = Arrangement.spacedBy(QhSpacing.x6),
        ) {
            AyahWheel(
                label = reader.fromAyah,
                minimum = 1,
                maximum = total,
                value = from,
                onValueChange = {
                    from = it
                    if (to < it) to = it
                },
                modifier = Modifier.weight(1f),
            )
            AyahWheel(
                label = reader.toAyah,
                minimum = from,
                maximum = total,
                value = to.coerceAtLeast(from),
                onValueChange = { to = it },
                modifier = Modifier.weight(1f),
            )
        }
        Text(
            text = "${reader.ayah} $from–${to.coerceAtLeast(from)}",
            style = QhTheme.type.title2,
            color = colors.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        QhSegmentedControl(
            options = RepeatCounts.map(::countText),
            selectedIndex = RepeatCounts.indexOf(count).coerceAtLeast(0),
            onSelect = { count = RepeatCounts[it] },
        )
        QhButton(
            text = if (applied) reader.stopRepeat else reader.startRepeat,
            onClick = tracked("passage_repeat_ayah") {
                // «Stop» turns the passage off by going back to repeating the ayah; «start» plays the passage from its first ayah.
                if (applied) viewModel.selectRepeat(RepeatMode.None) else viewModel.setPassage(from, to.coerceAtLeast(from), count)
            },
            modifier = Modifier.fillMaxWidth(),
            variant = if (applied) QhButtonVariant.Tonal else QhButtonVariant.Primary,
            size = QhButtonSize.M,
        )
    }
}

/** Swallows what a nested wheel could not use, so it does not drag the sheet. */
private object PlayerConsumeLeftover : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
    override fun onPostScroll(
        consumed: androidx.compose.ui.geometry.Offset,
        available: androidx.compose.ui.geometry.Offset,
        source: androidx.compose.ui.input.nestedscroll.NestedScrollSource,
    ): androidx.compose.ui.geometry.Offset = available

    override suspend fun onPostFling(consumed: androidx.compose.ui.unit.Velocity, available: androidx.compose.ui.unit.Velocity): androidx.compose.ui.unit.Velocity = available
}
