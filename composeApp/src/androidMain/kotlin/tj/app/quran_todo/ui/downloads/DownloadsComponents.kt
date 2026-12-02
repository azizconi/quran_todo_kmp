package tj.app.quran_todo.ui.downloads

import tj.app.quran_todo.common.analytics.trackedDismiss
import tj.app.quran_todo.common.analytics.tracked
import tj.app.quran_todo.common.analytics.trackedValue
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.material3.CircularProgressIndicator
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.states.StateKind
import tj.app.quran_todo.ui.states.StateScreen
import tj.app.quran_todo.ui.states.StateView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Sd
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.haptics.LocalHaptics
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.components.QhCard
import tj.app.quran_todo.ui.components.QhIconButton
import tj.app.quran_todo.ui.components.QhIconTile
import tj.app.quran_todo.ui.components.QhLinearProgress
import tj.app.quran_todo.ui.components.QhRowDivider
import tj.app.quran_todo.ui.components.QhSwitchRow
import tj.app.quran_todo.ui.components.QhValueRow
import tj.app.quran_todo.ui.components.SurahNumberBadge
import tj.app.quran_todo.ui.i18n.DownloadsCopy
import tj.app.quran_todo.ui.i18n.ayahCountLabel
import tj.app.quran_todo.ui.i18n.pagesCopy
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.orSnap
import tj.app.quran_todo.ui.settings.nativeName
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme
import tj.app.quran_todo.ui.translation.TranslationRowState
import tj.app.quran_todo.ui.theme.tabular

/** What the buttons of a row do; the screen fills it with calls to the view model. */
internal class RowActions(
    val download: (RowUi) -> Unit,
    val pause: () -> Unit,
    val resume: () -> Unit,
    val cancel: (RowUi) -> Unit,
    val delete: (RowUi) -> Unit,
)

/** The reciter (changed in the sound settings), "Wi-Fi only" and "With translation": the options of every download. */
@Composable
internal fun OptionsCard(
    ui: DownloadsUi,
    copy: DownloadsCopy,
    language: AppLanguage,
    onWifiOnly: (Boolean) -> Unit,
    onWithTranslation: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = QhTheme.colors
    QhCard(modifier, contentPadding = PaddingValues(0.dp)) {
        QhValueRow(
            title = copy.reciter,
            value = ui.reciter.shortName(language),
            description = copy.reciterHint,
            icon = Icons.Rounded.RecordVoiceOver,
            iconTint = colors.gold,
        )
        QhRowDivider()
        QhSwitchRow(
            title = copy.wifiOnly,
            description = copy.wifiOnlyHint,
            checked = ui.wifiOnly,
            onCheckedChange = trackedValue("options_card_wifi_only", onWifiOnly),
            icon = Icons.Rounded.Wifi,
            iconTint = colors.primary,
        )
        // A bundled edition is already on the phone: there is nothing to download with the audio.
        if (TranslationRowState.showsWithTranslationSwitch(ui.chosenBundled)) {
            QhRowDivider()
            QhSwitchRow(
                title = copy.withTranslationLabel(language.nativeName()),
                description = copy.withTranslationHint,
                checked = ui.withTranslation,
                onCheckedChange = trackedValue("options_card_with_translation", onWithTranslation),
                icon = Icons.Rounded.Translate,
                iconTint = colors.due,
            )
        }
    }
}

/**
 * Everything that was asked for is one queue: what is downloading and how far, how much is left, the failures with "Retry", and
 * "Pause all" / "Resume" / "Cancel".
 */
@Composable
internal fun QueueCard(
    queue: QueueUi,
    wifiOnly: Boolean,
    copy: DownloadsCopy,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancelAll: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = QhTheme.colors
    val failure = listOf(
        copy.failureLabel(queue.failedAyahs, queue.failedTranslations),
        pagesCopy(copy.language).failedPages(queue.failedPages),
    ).filter { it.isNotEmpty() }.joinToString(" · ")
    val status = when {
        !queue.hasActive -> null
        queue.paused -> copy.queuePaused
        queue.phase == WorkPhase.WAITING -> if (wifiOnly) copy.queueWaitingWifi else copy.queueWaitingNetwork
        else -> null
    }
    QhCard(modifier.animateContentSize(QhMotion.gentle<IntSize>().orSnap())) {
        Column(verticalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
            if (queue.hasActive) {
                Text(
                    text = copy.queueTitleLabel(queue.title, queue.done, queue.total),
                    style = QhTheme.type.title2.tabular(),
                    color = colors.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                QhLinearProgress(progress = if (queue.total > 0) queue.done.toFloat() / queue.total else 0f)
                val details = listOfNotNull(
                    status,
                    queue.remainingBytes?.let { copy.queueRemainingLabel(it) },
                    queue.waiting.takeIf { it > 0 }?.let { copy.queueWaitingLabel(it) },
                ).joinToString(" · ")
                if (details.isNotEmpty()) {
                    Text(text = details, style = QhTheme.type.callout, color = colors.inkSecondary)
                }
            }
            if (failure.isNotEmpty() && !queue.hasActive) {
                // Everything left in the queue failed: the state "Error" of the downloads, with "Retry".
                StateView(StateScreen.DOWNLOADS, StateKind.ERROR, message = failure) { onRetry() }
            } else if (failure.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
                    Text(
                        text = failure,
                        style = QhTheme.type.callout,
                        color = colors.danger,
                        modifier = Modifier.weight(1f),
                    )
                    QhButton(text = copy.retry, onClick = tracked("queue_card_retry", onRetry), variant = QhButtonVariant.Tonal, size = QhButtonSize.S)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2), verticalAlignment = Alignment.CenterVertically) {
                if (queue.hasActive) {
                    QhButton(
                        text = if (queue.paused) copy.resume else copy.pauseAll,
                        onClick = if (queue.paused) tracked("downloads_resume_all", onResume) else tracked("downloads_pause_all", onPause),
                        variant = QhButtonVariant.Tonal,
                        size = QhButtonSize.S,
                        icon = if (queue.paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                    )
                }
                QhButton(text = copy.cancelAll, onClick = tracked("queue_card_cancel_all", onCancelAll), variant = QhButtonVariant.Ghost, size = QhButtonSize.S)
            }
        }
    }
}

/** "Downloads · 54 MB" with "Delete all downloads", "Listening cache · 230 MB" with "Clear", and the free space of the phone. */
@Composable
internal fun StorageCard(
    storage: StorageUi,
    copy: DownloadsCopy,
    onDeleteAll: () -> Unit,
    onClearCache: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = QhTheme.colors
    QhCard(modifier, contentPadding = PaddingValues(0.dp)) {
        StorageLine(
            title = copy.storageDownloads,
            value = copy.sizeLabel(storage.downloadsBytes),
            hint = copy.storageDownloadsHint,
            action = copy.storageDeleteAll,
            actionEnabled = storage.downloadsBytes > 0L,
            icon = Icons.Rounded.Download,
            tint = colors.primary,
            onAction = onDeleteAll,
        )
        QhRowDivider()
        StorageLine(
            title = copy.storageCache,
            value = copy.sizeLabel(storage.cacheBytes),
            hint = copy.storageCacheHint,
            action = copy.storageClear,
            actionEnabled = storage.cacheBytes > 0L,
            icon = Icons.Rounded.DeleteSweep,
            tint = colors.gold,
            onAction = onClearCache,
        )
        QhRowDivider()
        QhValueRow(
            title = copy.storageFree,
            value = copy.sizeLabel(storage.freeBytes),
            icon = Icons.Rounded.Sd,
            iconTint = colors.learned,
        )
    }
}

@Composable
private fun StorageLine(
    title: String,
    value: String,
    hint: String,
    action: String,
    actionEnabled: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onAction: () -> Unit,
) {
    val colors = QhTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = QhSpacing.card, vertical = QhSpacing.x3),
        verticalArrangement = Arrangement.spacedBy(QhSpacing.x2),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3), verticalAlignment = Alignment.CenterVertically) {
            QhIconTile(icon, tint = tint)
            Column(Modifier.weight(1f)) {
                Text(text = title, style = QhTheme.type.title2, color = colors.ink)
                Text(text = hint, style = QhTheme.type.callout, color = colors.inkSecondary)
            }
            Text(text = value, style = QhTheme.type.title2.tabular(), color = colors.ink, maxLines = 1)
        }
        QhButton(
            text = action,
            onClick = tracked("storage_line_action", onAction),
            variant = QhButtonVariant.Tonal,
            size = QhButtonSize.S,
            enabled = actionEnabled,
            modifier = Modifier.padding(start = 32.dp + QhSpacing.x3),
        )
    }
}

/**
 * One surah, juz or "everything in my plan": the size before downloading ("≈ 54 MB"), then what is on the device ("Downloaded 120 of
 * 564 · 12 MB", "Downloaded · 54 MB") or where it is in the queue, and the button that fits the state: download, pause, resume,
 * remove from the queue, delete.
 */
@Composable
private fun DownloadRowContent(
    rowUi: RowUi,
    copy: DownloadsCopy,
    language: AppLanguage,
    arabicStyle: TextStyle,
    actions: RowActions,
    /** "Waiting for Wi-Fi" while the queue waits for the network: the row that is next shows only this, no bar and no ring. */
    waitingLine: String? = null,
    modifier: Modifier = Modifier,
) {
    val colors = QhTheme.colors
    // Waiting for the network: the row is in the queue and says so, with neither the bar nor the ring of a download that moves.
    val waiting = waitingLine != null && rowUi.queue is RowQueue.Active
    val row = if (waiting) rowUi.copy(queue = RowQueue.Waiting, ring = null) else rowUi
    val title = rowTitle(row, copy)
    val line = if (waiting) RowLine(waitingLine.orEmpty()) else rowLine(row, copy, language)
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(start = QhSpacing.screen, end = QhSpacing.x2, top = QhSpacing.x2, bottom = QhSpacing.x2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RowBadge(row)
            Spacer(Modifier.width(QhSpacing.x3))
            Column(
                Modifier
                    .weight(1f)
                    .semantics(mergeDescendants = true) { contentDescription = "$title, ${line.text}" },
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
                    Text(
                        text = title,
                        style = QhTheme.type.title2,
                        color = colors.ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (row.arabicName.isNotBlank()) {
                        Text(text = row.arabicName, style = arabicStyle, color = colors.primary, maxLines = 1)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = line.text,
                        style = QhTheme.type.callout.tabular(),
                        color = if (line.failed) colors.danger else colors.inkSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                line.progress?.let { progress ->
                    Spacer(Modifier.height(QhSpacing.x1))
                    QhLinearProgress(progress = progress, height = 4.dp)
                }
            }
            RowStatusMark(row)
            RowButtons(row, copy, title, actions)
        }
        QhRowDivider(startIndent = QhSpacing.screen + 40.dp + QhSpacing.x3)
    }
}

private class RowLine(val text: String, val done: Boolean = false, val failed: Boolean = false, val progress: Float? = null)

internal fun rowTitle(row: RowUi, copy: DownloadsCopy): String = when (row.kind) {
    DownloadKind.SURAH -> row.name
    DownloadKind.JUZ -> copy.juzTitleLabel(row.number)
    DownloadKind.PLAN -> copy.planAll
    // Made in the language of the app by the view model (a juz of pages, or all of them).
    DownloadKind.PAGES -> row.name
    DownloadKind.TRANSLATION -> row.name
}

private fun rowLine(row: RowUi, copy: DownloadsCopy, language: AppLanguage): RowLine {
    fun fraction(done: Int, total: Int) = if (total > 0) done.toFloat() / total else 0f
    // What is known without the files: "≈ 54 MB · 564 ayahs".
    val about = when (row.kind) {
        DownloadKind.SURAH -> ayahCountLabel(row.ayahCount, language)
        DownloadKind.JUZ -> copy.juzSurahsLabel(row.firstSurah, row.lastSurah)
        DownloadKind.PLAN -> copy.planAllSubtitleLabel(row.surahCount)
        DownloadKind.PAGES -> pagesCopy(language).pagesCount(row.pageCount)
        DownloadKind.TRANSLATION -> ""
    }
    val untouched = listOfNotNull(row.estimateBytes?.let(copy::estimateLabel), about).joinToString(" · ")
    val onDevice = when (val state = row.state) {
        is RowState.Complete -> RowLine(copy.rowCompleteLabel(state.bytes), done = true)
        is RowState.Partial -> RowLine(copy.rowPartialLabel(state.done, state.total, state.bytes))
        RowState.NotDownloaded -> RowLine(untouched)
    }
    return when (val queue = row.queue) {
        RowQueue.None -> onDevice
        RowQueue.Waiting -> RowLine(copy.rowQueued)
        is RowQueue.Active -> RowLine(copy.rowDownloadingLabel(queue.done, queue.total), progress = fraction(queue.done, queue.total))
        is RowQueue.Paused -> RowLine(
            "${copy.queuePaused} · ${copy.rowDownloadingLabel(queue.done, queue.total)}",
            progress = fraction(queue.done, queue.total),
        )
        RowQueue.Failed -> RowLine(onDevice.text, failed = true)
    }
}

/** What the trailing mark of a row shows (movement no. 30). */
private enum class Mark { None, Ring, Check }

/**
 * Movement no. 30: while the row downloads its ring fills ([RowUi.ring]); when the download is complete the ring turns into a check
 * ([AnimatedContent]). The "Success" haptic is not played here but once by the screen, from [DownloadsViewModel.completed]. Under
 * reduce motion the check replaces the ring at once. A row that was complete before shows the check without any movement.
 */
@Composable
private fun RowStatusMark(row: RowUi) {
    val colors = QhTheme.colors
    val reduced = LocalReducedMotion.current
    val mark = when {
        row.ring != null -> Mark.Ring
        row.state is RowState.Complete && row.queue == RowQueue.None -> Mark.Check
        else -> Mark.None
    }
    val progress = row.ring ?: 0f
    Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
        AnimatedContent(
            targetState = mark,
            transitionSpec = {
                if (reduced) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    (fadeIn(tween(200)) + scaleIn(tween(250), initialScale = 0.6f)) togetherWith fadeOut(tween(120))
                }
            },
            label = "download-mark",
        ) { shown ->
            when (shown) {
                Mark.Ring -> CircularProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.size(24.dp),
                    color = colors.primary,
                    trackColor = colors.hairline,
                    strokeWidth = 3.dp,
                )
                Mark.Check -> Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = colors.learned,
                    modifier = Modifier.size(24.dp),
                )
                Mark.None -> Spacer(Modifier.size(24.dp))
            }
        }
    }
}

@Composable
private fun RowBadge(row: RowUi) {
    val colors = QhTheme.colors
    when (row.kind) {
        // The plain round badge: the filled one means "memorized" on the home screen, and downloaded is not that.
        DownloadKind.SURAH -> SurahNumberBadge(number = row.number, status = null, learnedFraction = 0f, size = 40.dp)
        DownloadKind.JUZ -> Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .border(1.5.dp, colors.gold.copy(alpha = 0.7f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = row.number.toString(), style = QhTheme.type.label.tabular(), color = colors.ink, textAlign = TextAlign.Center)
        }
        DownloadKind.PLAN -> QhIconTile(Icons.Rounded.Download, tint = colors.primary, modifier = Modifier.size(40.dp))
        DownloadKind.TRANSLATION -> QhIconTile(Icons.Rounded.Translate, tint = colors.primary, modifier = Modifier.size(40.dp))
        // "All pages" has the book, the pages of a juz have the number of the juz in the ring of the juz rows.
        DownloadKind.PAGES -> if (row.number == 0) {
            QhIconTile(Icons.Rounded.MenuBook, tint = colors.primary, modifier = Modifier.size(40.dp))
        } else {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, colors.gold.copy(alpha = 0.7f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = row.number.toString(), style = QhTheme.type.label.tabular(), color = colors.ink, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun RowButtons(row: RowUi, copy: DownloadsCopy, title: String, actions: RowActions) {
    val colors = QhTheme.colors
    @Composable
    fun button(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, tint: Color = colors.ink, onClick: () -> Unit) {
        QhIconButton(
            icon = icon,
            contentDescription = "$label: $title",
            onClick = onClick,
            filled = false,
            tint = tint,
        )
    }
    when (row.queue) {
        is RowQueue.Active -> button(Icons.Rounded.Pause, copy.actionPause, colors.primary, actions.pause)
        is RowQueue.Paused -> {
            button(Icons.Rounded.PlayArrow, copy.actionResume, colors.primary, actions.resume)
            button(Icons.Rounded.Close, copy.actionCancel, colors.inkSecondary) { actions.cancel(row) }
        }
        RowQueue.Waiting -> button(Icons.Rounded.Close, copy.actionCancel, colors.inkSecondary) { actions.cancel(row) }
        RowQueue.Failed -> button(Icons.Rounded.Download, copy.actionDownload, colors.danger) { actions.download(row) }
        RowQueue.None -> when (row.state) {
            RowState.NotDownloaded -> button(Icons.Rounded.Download, copy.actionDownload, colors.primary) { actions.download(row) }
            is RowState.Partial -> {
                button(Icons.Rounded.Download, copy.actionDownload, colors.primary) { actions.download(row) }
                button(Icons.Rounded.Delete, copy.actionDelete, colors.inkSecondary) { actions.delete(row) }
            }
            is RowState.Complete -> button(Icons.Rounded.Delete, copy.actionDelete, colors.inkSecondary) { actions.delete(row) }
        }
    }
}

/**
 * A row of the list. A row with files on the phone (done or partly done, not in the queue) can be swiped to the left to delete it, as
 * on iOS: a Tick, the row leaves to the trailing edge, and the bar of "Undo" is the way back. The row itself stays in the list (it is
 * a catalogue entry), so it comes back in its new state, "not downloaded", once the swipe has finished.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DownloadRow(
    rowUi: RowUi,
    copy: DownloadsCopy,
    language: AppLanguage,
    arabicStyle: TextStyle,
    actions: RowActions,
    waitingLine: String? = null,
    modifier: Modifier = Modifier,
) {
    val hasFiles = rowUi.queue == RowQueue.None && (rowUi.state is RowState.Complete || rowUi.state is RowState.Partial)
    if (!hasFiles) {
        DownloadRowContent(rowUi, copy, language, arabicStyle, actions, waitingLine, modifier)
        return
    }
    val colors = QhTheme.colors
    val haptics = LocalHaptics.current
    val currentRow by rememberUpdatedState(rowUi)
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                haptics.perform(HapticKind.Tick)
                actions.delete(currentRow)
                true
            } else {
                false
            }
        },
    )
    // The files are hidden at once, so the row changes state: it comes back to its place, as a row without files.
    LaunchedEffect(rowUi.state) {
        if (state.currentValue != SwipeToDismissBoxValue.Settled) state.snapTo(SwipeToDismissBoxValue.Settled)
    }
    SwipeToDismissBox(
        modifier = modifier,
        state = state,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            // The red shows only while the row is being swiped, never at rest.
            val swiping = state.dismissDirection == SwipeToDismissBoxValue.EndToStart && state.progress > 0.01f
            Box(
                Modifier.fillMaxSize().then(if (swiping) Modifier.background(colors.danger) else Modifier),
                contentAlignment = Alignment.CenterEnd,
            ) {
                if (swiping) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = null,
                        tint = colors.onDanger,
                        modifier = Modifier.padding(end = QhSpacing.x5),
                    )
                }
            }
        },
    ) {
        // The row has its own background so that it covers the red while it is at rest.
        DownloadRowContent(rowUi, copy, language, arabicStyle, actions, waitingLine, Modifier.background(colors.bgGrouped))
    }
}

/** A question with one danger button on top and a quiet cancel under it. */
@Composable
internal fun ConfirmDialog(
    title: String,
    message: String,
    confirm: String,
    cancel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = QhTheme.colors
    val shape = QhTheme.shapes.xl
    Dialog(onDismissRequest = trackedDismiss("downloads_dialog", onDismiss)) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.surface)
                .border(1.dp, colors.hairline, shape)
                .padding(QhSpacing.x6),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(QhSpacing.x3),
        ) {
            QhIconTile(Icons.Rounded.DeleteSweep, tint = colors.danger)
            Text(text = title, style = QhTheme.type.title1, color = colors.ink, textAlign = TextAlign.Center)
            Text(text = message, style = QhTheme.type.body, color = colors.inkSecondary, textAlign = TextAlign.Center)
            Spacer(Modifier.height(QhSpacing.x1))
            QhButton(
                text = confirm,
                onClick = tracked("confirm_dialog_confirm", onConfirm),
                modifier = Modifier.fillMaxWidth(),
                variant = QhButtonVariant.Danger,
                size = QhButtonSize.M,
            )
            QhButton(
                text = cancel,
                onClick = tracked("confirm_dialog_dismiss", onDismiss),
                modifier = Modifier.fillMaxWidth(),
                variant = QhButtonVariant.Ghost,
                size = QhButtonSize.M,
            )
        }
    }
}
