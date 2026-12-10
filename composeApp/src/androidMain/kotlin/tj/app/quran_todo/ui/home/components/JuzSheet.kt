package tj.app.quran_todo.ui.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import tj.app.quran_todo.common.analytics.AnalyticsValues
import tj.app.quran_todo.common.analytics.tracked
import tj.app.quran_todo.common.analytics.trackedDismiss
import tj.app.quran_todo.ui.components.QhDialogButton
import tj.app.quran_todo.ui.components.QhSheet
import tj.app.quran_todo.ui.home.JuzRowUi
import tj.app.quran_todo.ui.i18n.HomeCopy
import tj.app.quran_todo.ui.i18n.rememberKnownCopy
import tj.app.quran_todo.ui.known.JuzKnownStatus
import tj.app.quran_todo.ui.known.JuzSheetModel
import tj.app.quran_todo.ui.known.KnownController
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.common.similar.StudyScope
import tj.app.quran_todo.ui.similar.SimilarStudyEntryRow
import tj.app.quran_todo.ui.similar.StudySource
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * The juz sheet (long press or «ещё» on a juz row): «Джуз 1 · الم», the range and counts, two status cards («Не начат», «Знаю наизусть»,
 * styled like [SurahSheet]) and «Читать ›». «Знаю наизусть» marks the whole juz through [KnownController.markJuz]; the bar «Отмечено ·
 * Отменить» then shows at the root of the app. «Не начат» on a juz with covered ayahs asks first, like the surah sheet.
 * The big part-of-juz selection is stage 3 (not here).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun JuzSheet(
    row: JuzRowUi,
    copy: HomeCopy,
    arabicStyle: TextStyle,
    onRead: (JuzRowUi) -> Unit,
    onDismiss: () -> Unit,
) {
    val controller = koinInject<KnownController>()
    val known = rememberKnownCopy()
    val colors = QhTheme.colors
    val type = QhTheme.type
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val fallback = remember(row.juz) { JuzSheetModel.of(row.juz, emptyMap(), emptyMap()) }
    val model by remember(row.juz) { controller.juzSheet(row.juz) }.collectAsStateWithLifecycle(initialValue = fallback)
    var closing by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    LaunchedEffect(row.juz) { controller.logSheetOpened(AnalyticsValues.KNOWN_FROM_JUZ_SHEET) }

    fun closeThen(action: () -> Unit) {
        if (closing) return
        closing = true
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            action()
            onDismiss()
        }
    }

    fun forget() = closeThen { controller.forgetJuz(row.juz) }

    QhSheet(onDismiss = onDismiss, sheetState = sheetState, scrollable = true) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(QhSpacing.x4)) {
            Text(
                text = known.juzFullTitle(row.juz),
                style = type.title1,
                color = colors.ink,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            Text(model.arabicName, style = arabicStyle, color = colors.primary, maxLines = 1)
        }
        Text(row.subtitle, style = type.callout, color = colors.inkSecondary, modifier = Modifier.padding(top = QhSpacing.x1))
        Spacer(Modifier.height(QhSpacing.x6))
        Row(horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
            StatusCard(
                label = known.juzNotStarted,
                icon = Icons.Rounded.RadioButtonUnchecked,
                selected = model.status == JuzKnownStatus.NOT_STARTED,
                accent = colors.inkSecondary,
                container = colors.surfaceMuted,
                onClick = tracked("juz_sheet_not_started") {
                    if (!closing && model.status != JuzKnownStatus.NOT_STARTED) {
                        if (model.needsConfirmationOnForget) confirm = true else forget()
                    }
                },
                modifier = Modifier.weight(1f),
            )
            StatusCard(
                label = known.juzKnown,
                icon = Icons.Rounded.CheckCircle,
                selected = model.status == JuzKnownStatus.KNOWN,
                accent = colors.learned,
                container = colors.learnedContainer,
                onClick = tracked("juz_sheet_known") {
                    if (!closing && model.status != JuzKnownStatus.KNOWN) {
                        closeThen { controller.markJuz(row.juz, AnalyticsValues.KNOWN_FROM_JUZ_SHEET) }
                    }
                },
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(QhSpacing.x3))
        val progress = known.juzProgress(model.learnedCount, model.ayahCount)
        Text(
            text = progress,
            style = type.callout,
            color = colors.inkSecondary,
            modifier = Modifier.padding(horizontal = QhSpacing.x1),
        )
        Spacer(Modifier.height(QhSpacing.x3))
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = QhSpacing.minTouch)
                .pressable(onClick = tracked("juz_sheet_read") { closeThen { onRead(row) } }, scale = 0.99f)
                .padding(vertical = QhSpacing.x2),
            horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(known.juzRead, style = type.title2, color = colors.ink, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.inkSecondary)
        }
        // M4: "Similar places" of this juz, only when it has groups of its own.
        SimilarStudyEntryRow(
            scope = StudyScope.juz(row.juz),
            source = StudySource.JuzSheet,
            wrap = { open -> closeThen(open) },
        )
    }

    if (confirm) {
        AlertDialog(
            onDismissRequest = trackedDismiss("juz_forget_dialog", { confirm = false }),
            containerColor = colors.surface,
            title = { Text(copy.forgetTitle(model.lostAyahsOnForget), style = type.title1, color = colors.ink) },
            text = { Text(copy.forgetBody, style = type.body, color = colors.inkSecondary) },
            confirmButton = {
                QhDialogButton(text = copy.forgetConfirm, color = colors.danger, onClick = tracked("juz_forget_confirm") {
                    confirm = false
                    forget()
                })
            },
            dismissButton = {
                QhDialogButton(text = copy.cancel, color = colors.primary, onClick = tracked("juz_forget_cancel") { confirm = false })
            },
        )
    }
}
