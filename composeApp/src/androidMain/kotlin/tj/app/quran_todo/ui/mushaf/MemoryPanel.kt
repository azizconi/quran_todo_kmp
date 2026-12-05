package tj.app.quran_todo.ui.mushaf

import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.common.mushaf.AyahKey
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.hifz.CheckSaved
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.components.QhChip
import tj.app.quran_todo.ui.components.QhIconButton
import tj.app.quran_todo.ui.i18n.ReaderVoiceCopy
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * The bottom panel of «По памяти»: the voice pulse, which ayah is read now, the result of the ayah that opened last (no mistakes, or
 * the words that were missed or not exact), and at the end of the passage its result with «Дальше» / «Ещё раз» / «Готово».
 */
@Composable
internal fun MemoryPanel(
    state: MemoryRecital.State,
    pass: MemoryPass?,
    level: Float,
    downloadProgress: Float?,
    copy: ReaderVoiceCopy,
    reduced: Boolean,
    onStop: () -> Unit,
    onAgain: () -> Unit,
    onOpenSettings: () -> Unit,
    /** Starts the next passage of the same kind; null at the end of the Quran. */
    onContinue: (() -> Unit)?,
    veil: MemoryVeil,
    onVeil: (MemoryVeil) -> Unit,
    /** «Подсказка»: opens the next word. */
    onHint: () -> Unit,
    /** Plays one ayah that had a mistake (only when the listening is over). */
    onListen: (AyahKey) -> Unit,
    /** «Повторить трудные»: a new session over the ayahs with a mistake or a hint. */
    onRepeatHard: () -> Unit,
    /** What the finished session was written as (a quiet line in the end panel); null: nothing to say. */
    saved: CheckSaved? = null,
    /** Folds the panel into the floating mic (while it listens); null: no such button. */
    onCollapse: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = QhTheme.colors
    val shape = QhTheme.shapes.xl
    // «Подсказка» is offered when no new word was heard for a while; it stays until the next word is heard.
    val canHint = pass?.nextHint != null
    var hintOffered by remember { mutableStateOf(false) }
    LaunchedEffect(pass?.shown, canHint, state) {
        hintOffered = false
        if (state == MemoryRecital.State.Listening && canHint) {
            delay(MemoryPass.HintAfterMillis)
            hintOffered = true
        }
    }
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
        AnimatedContent(targetState = state, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "memory-panel") { shown ->
            Column(verticalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
                when (shown) {
                    MemoryRecital.State.Idle -> Unit
                    MemoryRecital.State.Preparing -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
                            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = colors.primary)
                            Text(
                                text = downloadProgress?.let { copy.voiceDownloading((it * 100).toInt()) } ?: copy.voicePreparing,
                                style = QhTheme.type.callout,
                                color = colors.inkSecondary,
                            )
                        }
                        Text(copy.memoryIntro, style = QhTheme.type.callout, color = colors.inkSecondary)
                        VeilChooser(veil, copy, onVeil)
                        StopButton(copy, onStop)
                    }
                    MemoryRecital.State.Listening, MemoryRecital.State.Interrupted -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
                            Pulse(level = if (reduced) 0f else level)
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = pass?.current?.let { listeningLabel(copy, pass, it.key) } ?: copy.memoryMode,
                                    style = QhTheme.type.title2,
                                    color = colors.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (shown == MemoryRecital.State.Interrupted) {
                                    Text(copy.voiceInterrupted, style = QhTheme.type.label, color = colors.inkSecondary)
                                } else {
                                    pass?.lastRevealed?.let { ResultLine(pass, it, copy) }
                                }
                            }
                        }
                        VeilChooser(veil, copy, onVeil)
                        Row(horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
                            AnimatedVisibility(
                                visible = hintOffered && shown == MemoryRecital.State.Listening,
                                enter = fadeIn() + expandHorizontally(),
                                exit = fadeOut() + shrinkHorizontally(),
                            ) {
                                QhButton(
                                    text = copy.memoryHint,
                                    onClick = tracked("memory_hint", onHint),
                                    icon = Icons.Rounded.Lightbulb,
                                    variant = QhButtonVariant.Tonal,
                                    modifier = Modifier.width(IntrinsicSize.Max),
                                )
                            }
                            StopButton(copy, onStop, Modifier.weight(1f))
                            if (onCollapse != null && shown == MemoryRecital.State.Listening) {
                                Box(
                                    Modifier.size(48.dp).clickable(onClick = tracked("memory_collapse", onCollapse)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.ExpandMore, contentDescription = copy.collapse, tint = colors.inkSecondary)
                                }
                            }
                        }
                    }
                    MemoryRecital.State.MicDenied -> {
                        Text(copy.micDeniedTitle, style = QhTheme.type.title2, color = colors.ink)
                        Text(copy.micDeniedBody, style = QhTheme.type.callout, color = colors.inkSecondary)
                        QhButton(text = copy.openSettings, onClick = tracked("memory_panel_open_settings", onOpenSettings), icon = Icons.Rounded.Settings, modifier = Modifier.fillMaxWidth())
                        StopButton(copy, onStop)
                    }
                    MemoryRecital.State.Failed -> {
                        Text(copy.voiceFailed, style = QhTheme.type.callout, color = colors.inkSecondary)
                        QhButton(text = copy.againAction, onClick = tracked("memory_panel_again", onAgain), icon = Icons.Rounded.Refresh, modifier = Modifier.fillMaxWidth())
                        StopButton(copy, onStop)
                    }
                    MemoryRecital.State.Checking -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2),
                    ) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = colors.primary)
                        Text(copy.memoryChecking, style = QhTheme.type.callout, color = colors.inkSecondary)
                    }
                    MemoryRecital.State.Done -> Done(pass, copy, veil, onVeil, onAgain, onStop, onContinue, onListen, onRepeatHard, saved)
                }
            }
        }
    }
}

@Composable
private fun Done(
    pass: MemoryPass?,
    copy: ReaderVoiceCopy,
    veil: MemoryVeil,
    onVeil: (MemoryVeil) -> Unit,
    onAgain: () -> Unit,
    onDone: () -> Unit,
    onContinue: (() -> Unit)?,
    onListen: (AyahKey) -> Unit,
    onRepeatHard: () -> Unit,
    saved: CheckSaved?,
) {
    val colors = QhTheme.colors
    val count = pass?.mistakeCount ?: 0
    val hints = pass?.hintCount ?: 0
    val hard = pass?.hardAyahs.orEmpty()
    val summary = buildList {
        add(if (count == 0) copy.pageClean else copy.pageMistakes(count))
        if (hints > 0) add(copy.memoryHintsPattern.replace("{n}", hints.toString()))
    }.joinToString(" · ")
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2),
            modifier = Modifier.weight(1f).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        ) {
            Icon(
                if (count == 0) Icons.Rounded.Check else Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = if (count == 0) colors.primary else colors.due,
                modifier = Modifier.size(22.dp),
            )
            Column {
                Text(copy.memoryDone, style = QhTheme.type.title2, color = colors.ink)
                Text(summary, style = QhTheme.type.callout, color = colors.inkSecondary)
            }
        }
        if (hard.isNotEmpty()) {
            QhIconButton(icon = Icons.Rounded.Close, contentDescription = copy.doneAction, onClick = tracked("memory_done_done", onDone), filled = false)
        }
    }
    // The ayahs with a mistake or a hint, at most two lines (the pages show the rest in red and gold); a tap plays that ayah.
    pass?.items?.filter { it.key in hard }?.take(2)?.forEach { item ->
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = tracked("memory_listen") { onListen(item.key) })
                .heightIn(min = 40.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2),
        ) {
            Box(Modifier.weight(1f)) { ResultLine(pass, item.key, copy) }
            Text(copy.memoryListen, style = QhTheme.type.label, color = colors.primary)
        }
    }
    if (saved != null) {
        Text(
            text = if (saved == CheckSaved.Review) copy.memorySavedLesson else copy.memorySaved,
            style = QhTheme.type.label,
            color = colors.inkSecondary,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
    VeilChooser(veil, copy, onVeil)
    if (hard.isNotEmpty()) {
        QhButton(
            text = copy.memoryRepeatPattern.replace("{n}", hard.size.toString()),
            onClick = tracked("memory_repeat_hard", onRepeatHard),
            icon = Icons.Rounded.Refresh,
            modifier = Modifier.fillMaxWidth(),
            maxLines = 2,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
            if (onContinue != null) {
                QhButton(text = copy.memoryContinue, onClick = tracked("memory_done_continue", onContinue), icon = Icons.Rounded.ChevronLeft, variant = QhButtonVariant.Tonal, size = QhButtonSize.M, modifier = Modifier.weight(1f))
            }
            QhButton(text = copy.againAction, onClick = tracked("memory_done_again", onAgain), variant = QhButtonVariant.Tonal, size = QhButtonSize.M, modifier = Modifier.weight(1f))
        }
    } else {
        if (onContinue != null) {
            QhButton(text = copy.memoryContinue, onClick = tracked("memory_done_continue", onContinue), icon = Icons.Rounded.ChevronLeft, modifier = Modifier.fillMaxWidth())
        }
        Row(horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
            QhButton(text = copy.againAction, onClick = tracked("memory_done_again", onAgain), variant = QhButtonVariant.Tonal, size = QhButtonSize.M, modifier = Modifier.weight(1f))
            QhButton(text = copy.doneAction, onClick = tracked("memory_done_done", onDone), variant = QhButtonVariant.Tonal, size = QhButtonSize.M, modifier = Modifier.weight(1f))
        }
    }
}

/** «Как скрыть: Контур»: one chip with a menu of the three looks of the hidden words; the one chosen is kept for the next time. */
@Composable
private fun VeilChooser(veil: MemoryVeil, copy: ReaderVoiceCopy, onVeil: (MemoryVeil) -> Unit) {
    var open by remember { mutableStateOf(false) }
    fun nameOf(level: MemoryVeil) = when (level) {
        MemoryVeil.Outline -> copy.memoryVeilOutline
        MemoryVeil.FirstLetters -> copy.memoryVeilLetters
        MemoryVeil.Blank -> copy.memoryVeilBlank
    }
    Box {
        QhChip(
            label = "${copy.memoryVeilTitle}: ${nameOf(veil)}",
            selected = false,
            onClick = tracked("memory_veil_open") { open = true },
            leadingIcon = Icons.Rounded.VisibilityOff,
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            for (level in MemoryVeil.entries) {
                DropdownMenuItem(
                    text = { Text(nameOf(level), style = QhTheme.type.body) },
                    trailingIcon = if (level == veil) ({ Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }) else null,
                    onClick = tracked("memory_veil_${level.key}") {
                        open = false
                        onVeil(level)
                    },
                )
            }
        }
    }
}

/** "Ayah 4 — no mistakes", or "Ayah 4: missed «…» · not exact «…»". */
@Composable
private fun ResultLine(pass: MemoryPass, key: AyahKey, copy: ReaderVoiceCopy) {
    val colors = QhTheme.colors
    val wrong = pass.mistakes(key)
    val hinted = pass.hints(key).sorted()
    val texts = pass.items.firstOrNull { it.key == key }?.texts.orEmpty()
    val text = when {
        wrong.isEmpty() && hinted.isEmpty() -> copy.memoryCleanPattern.replace("{n}", ayahLabel(pass, key))
        texts.isNotEmpty() -> {
            fun named(words: List<Int>) = words.take(3).mapNotNull { texts.getOrNull(it)?.let { w -> "«$w»" } }.joinToString(" ")
            val missed = wrong.filter { it.missed }.map { it.word }
            val other = wrong.filterNot { it.missed }.map { it.word }
            val parts = buildList {
                if (missed.isNotEmpty()) add("${copy.memoryMissed} ${named(missed)}")
                if (other.isNotEmpty()) add("${copy.memoryNotExact} ${named(other)}")
                if (hinted.isNotEmpty()) add("${copy.memoryHinted} ${named(hinted)}")
            }
            // "Ayah 4: mistakes" gives the head "Ayah 4" (each language puts the number in its own place).
            copy.memoryMistakesPattern.substringBefore(":").replace("{n}", ayahLabel(pass, key)) + ": " + parts.joinToString(" · ")
        }
        else -> copy.memoryMistakesPattern.replace("{n}", ayahLabel(pass, key))
    }
    val clean = wrong.isEmpty() && hinted.isEmpty()
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(
            when {
                clean -> Icons.Rounded.Check
                wrong.isEmpty() -> Icons.Rounded.Lightbulb
                else -> Icons.Rounded.PriorityHigh
            },
            contentDescription = null,
            tint = when {
                clean -> colors.primary
                wrong.isEmpty() -> colors.gold
                else -> colors.due
            },
            modifier = Modifier.size(16.dp).padding(top = 2.dp),
        )
        Text(text, style = QhTheme.type.label, color = if (wrong.isEmpty()) colors.inkSecondary else colors.due, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/** "5", or "2:5" when the passage runs over more than one surah (only then the surah is named). */
private fun ayahLabel(pass: MemoryPass, key: AyahKey): String =
    if (pass.items.any { it.key.surah != key.surah }) "${key.surah}:${key.ayah}" else key.ayah.toString()

private fun listeningLabel(copy: ReaderVoiceCopy, pass: MemoryPass, key: AyahKey): String =
    copy.memoryListeningPattern.replace("{n}", ayahLabel(pass, key))

/** The "I hear you" pulse: a halo that grows with the voice around the closed eye of the mode. */
@Composable
private fun Pulse(level: Float) {
    val colors = QhTheme.colors
    Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(48.dp)
                .scale(1f + level.coerceIn(0f, 1f) * 0.3f)
                .clip(CircleShape)
                .background(colors.primaryContainer.copy(alpha = 0.6f)),
        )
        Box(Modifier.size(42.dp).clip(CircleShape).background(colors.primary), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.VisibilityOff, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun StopButton(copy: ReaderVoiceCopy, onStop: () -> Unit, modifier: Modifier = Modifier.fillMaxWidth()) {
    QhButton(text = copy.stop, onClick = tracked("stop_button_stop", onStop), icon = Icons.Rounded.Stop, variant = QhButtonVariant.Tonal, modifier = modifier)
}
