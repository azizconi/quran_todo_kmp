package tj.app.quran_todo.ui.home.components

import tj.app.quran_todo.common.analytics.trackedDismiss
import tj.app.quran_todo.common.analytics.tracked
import tj.app.quran_todo.common.analytics.AnalyticsValues
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.animateColorAsState
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import org.koin.compose.koinInject
import tj.app.quran_todo.hifz.known.KnownQuick
import tj.app.quran_todo.ui.components.AyahWheel
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.i18n.rememberKnownCopy
import tj.app.quran_todo.ui.known.KnownController
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import tj.app.quran_todo.ui.components.QhDialogButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import tj.app.quran_todo.data.database.entity.todo.SurahTodoStatus
import tj.app.quran_todo.hifz.model.SurahCoverage
import tj.app.quran_todo.hifz.model.SurahHifzStatus
import tj.app.quran_todo.ui.components.QhIconTile
import tj.app.quran_todo.ui.components.QhSectionHeader
import tj.app.quran_todo.ui.components.QhSheet
import tj.app.quran_todo.ui.components.SurahNumberBadge
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.home.SurahRowUi
import tj.app.quran_todo.ui.home.SurahStatusChange
import tj.app.quran_todo.ui.home.SurahTarget
import tj.app.quran_todo.ui.i18n.HomeCopy
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.orSnap
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.common.similar.StudyScope
import tj.app.quran_todo.ui.similar.SimilarStudyEntryRow
import tj.app.quran_todo.ui.similar.StudySource
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * The surah sheet (long press on a row or a chip): three big status cards (circle, half circle, check),
 * the line "Memorized 23 of 40 ayahs - 2 hard", pin / unpin and "Listen to surah". Choosing a status lights
 * up the card ([onPicked], at the tap), slides the sheet away and then applies it ([onApply]); the status is
 * the one derived from the passages of the hifz model, so [row] is the live row and the selected card
 * follows it. Taking memorized ayahs out of the repetitions ("Not started" on a surah with memorized ayahs,
 * or "Memorizing" on a memorized one) asks first: "Remove N memorized ayahs from your reviews?".
 *
 * [coverage] is the live coverage of this surah (null until it is loaded).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SurahSheet(
    row: SurahRowUi,
    coverage: SurahCoverage?,
    copy: HomeCopy,
    arabicStyle: TextStyle,
    onPicked: (SurahTarget) -> Unit,
    onApply: (SurahTarget) -> Unit,
    onTogglePin: () -> Unit,
    onListen: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val colors = QhTheme.colors
    val type = QhTheme.type
    // The choice the person tapped: its card lights up at once, before the change is applied.
    var picked by remember { mutableStateOf<Picked?>(null) }
    var closing by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf<Confirm?>(null) }
    val currentStatus: SurahHifzStatus? = when (row.status) {
        null -> null
        SurahTodoStatus.LEARNING -> SurahHifzStatus.LEARNING
        SurahTodoStatus.LEARNED -> SurahHifzStatus.LEARNED
    }
    val shownTarget = picked?.target ?: SurahStatusChange.targetOf(currentStatus)
    val learnedCount = coverage?.learnedAyahs?.size ?: Math.round(row.learnedFraction * row.ayahCount)
    // What leaves the repetitions is everything covered, learned or not.
    val coveredCount = coverage?.coveredAyahs?.size ?: learnedCount

    /**
     * Slides the sheet away, then runs [action]: the row behind it changes (the badge pops, the burst
     * plays) once the person can see it, not under the scrim. Ignores a second tap while closing.
     */
    fun closeThen(action: () -> Unit) {
        if (closing) return
        closing = true
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            action()
            onDismiss()
        }
    }

    fun commit(target: SurahTarget) {
        if (closing) return
        picked = Picked(target)
        onPicked(target)
        closeThen { onApply(target) }
    }

    /** A tap on a status card: asks first when memorized ayahs would leave the repetitions, else applies it. */
    fun choose(target: SurahTarget) {
        if (closing || shownTarget == target) return
        val lost = SurahStatusChange.lostAyahs(currentStatus, coveredCount, target)
        if (lost > 0) confirm = Confirm(target, lost) else commit(target)
    }

    QhSheet(onDismiss = onDismiss, sheetState = sheetState, analyticsName = AnalyticsValues.SHEET_SURAH_ACTIONS, scrollable = true) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(QhSpacing.x4),
        ) {
            SurahNumberBadge(
                number = row.number,
                status = row.status,
                learnedFraction = row.learnedFraction,
                size = 48.dp,
            )
            Column(Modifier.weight(1f)) {
                Text(row.name, style = type.title1, color = colors.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val subtitle = listOf(row.translatedName, copy.ayahCount(row.ayahCount)).filter { it.isNotBlank() }.joinToString(" · ")
                Text(subtitle, style = type.callout, color = colors.inkSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (row.arabicName.isNotBlank()) {
                Text(row.arabicName, style = arabicStyle, color = colors.primary, maxLines = 1)
            }
        }
        Spacer(Modifier.height(QhSpacing.x6))
        QhSectionHeader(copy.sheetStatus)
        Spacer(Modifier.height(QhSpacing.x3))
        Row(horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
            StatusCard(
                label = copy.statusNotStarted,
                icon = Icons.Rounded.RadioButtonUnchecked,
                selected = shownTarget == SurahTarget.NotStarted,
                accent = colors.inkSecondary,
                container = colors.surfaceMuted,
                onClick = tracked("choose_choose") { choose(SurahTarget.NotStarted) },
                modifier = Modifier.weight(1f),
            )
            StatusCard(
                label = copy.sheetLearning,
                icon = Icons.Rounded.Contrast,
                selected = shownTarget == SurahTarget.Learning,
                accent = colors.learning,
                container = colors.learningContainer,
                onClick = tracked("choose_choose_2") { choose(SurahTarget.Learning) },
                modifier = Modifier.weight(1f),
            )
            StatusCard(
                label = copy.sheetKnown,
                icon = Icons.Rounded.CheckCircle,
                selected = shownTarget == SurahTarget.Known,
                accent = colors.learned,
                container = colors.learnedContainer,
                onClick = tracked("choose_choose_3") { choose(SurahTarget.Known) },
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(QhSpacing.x3))
        // Where the surah stands now: memorized ayahs of all, and the ones marked difficult.
        Text(
            text = copy.coverageLine(coveredCount, row.ayahCount, coverage?.hardAyahs?.size ?: 0, learned = learnedCount),
            style = type.callout,
            color = colors.inkSecondary,
            modifier = Modifier.padding(horizontal = QhSpacing.x1),
        )
        Spacer(Modifier.height(QhSpacing.x3))
        PartOfSurah(
            surah = row.number,
            ayahCount = row.ayahCount,
            covered = coverage?.coveredAyahs.orEmpty(),
            onMarked = { closeThen {} },
        )
        SheetAction(
            icon = Icons.Rounded.PushPin,
            title = if (row.isPinned) copy.unpin else copy.pin,
            tint = colors.gold,
            onClick = tracked("choose_close_then") { closeThen(onTogglePin) },
        )
        SheetAction(
            icon = Icons.Rounded.Headphones,
            title = copy.listenSurah,
            tint = colors.primary,
            enabled = row.canOpen,
            onClick = tracked("choose_close_then_2") { closeThen(onListen) },
        )
        // M4: "Similar places" of this surah, only when it has groups of its own.
        SimilarStudyEntryRow(
            scope = StudyScope.surah(row.number),
            source = StudySource.SurahSheet,
            wrap = { open -> closeThen(open) },
        )
    }

    confirm?.let { pending ->
        AlertDialog(
            onDismissRequest = trackedDismiss("surah_forget_dialog", { confirm = null }),
            containerColor = colors.surface,
            title = { Text(copy.forgetTitle(pending.lostAyahs), style = type.title1, color = colors.ink) },
            text = { Text(copy.forgetBody, style = type.body, color = colors.inkSecondary) },
            confirmButton = {
                QhDialogButton(text = copy.forgetConfirm, color = colors.danger, onClick = tracked("choose_confirm") {
                        confirm = null
                        commit(pending.target)
                    })
            },
            dismissButton = {
                QhDialogButton(text = copy.cancel, color = colors.primary, onClick = tracked("choose_confirm_2") { confirm = null })
            },
        )
    }
}

/**
 * «Только часть ›» under the status cards: opens the wheel «До аята N» and one button «Отметить N аятов» (bulk «Знаю наизусть» up to
 * ayah N, `KnownController.markSurahUpTo`). The bar «Отмечено · Отменить» then shows at the root of the app.
 * Also on the status page of the reader's surah sheet (`ui/reader/components/SurahSheet.kt`), as on iOS.
 */
@Composable
internal fun PartOfSurah(surah: Int, ayahCount: Int, covered: Set<Int>, onMarked: () -> Unit) {
    val known = rememberKnownCopy()
    val controller = koinInject<KnownController>()
    val colors = QhTheme.colors
    var open by rememberSaveable { mutableStateOf(false) }
    var last by rememberSaveable { mutableStateOf(maxOf(1, ayahCount / 2)) }
    val chevron by animateFloatAsState(
        targetValue = if (open) 90f else 0f,
        animationSpec = QhMotion.snappy<Float>().orSnap(),
        label = "part-chevron",
    )
    LaunchedEffect(open) { if (open) controller.logSheetOpened(AnalyticsValues.KNOWN_FROM_SURAH_SHEET) }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = QhSpacing.minTouch)
            .pressable(onClick = tracked("surah_sheet_part_row") { open = !open }, scale = 0.99f, role = Role.Button)
            .padding(vertical = QhSpacing.x2),
        horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(known.partRow, style = QhTheme.type.title2, color = colors.ink, modifier = Modifier.weight(1f))
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.inkSecondary,
            modifier = Modifier.graphicsLayer { rotationZ = chevron },
        )
    }
    AnimatedVisibility(
        visible = open,
        enter = if (LocalReducedMotion.current) EnterTransition.None else expandVertically(QhMotion.gentle()) + fadeIn(QhMotion.snappy()),
        exit = if (LocalReducedMotion.current) ExitTransition.None else shrinkVertically(QhMotion.gentle()) + fadeOut(QhMotion.snappy()),
    ) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
            AyahWheel(
                label = known.untilAyah,
                minimum = 1,
                maximum = ayahCount,
                value = last.coerceIn(1, ayahCount),
                onValueChange = { last = it },
                modifier = Modifier.fillMaxWidth(),
            )
            val newAyahs = KnownQuick.newAyahsUpTo(surah, last, covered)
            QhButton(
                text = known.markAyahs(newAyahs),
                onClick = tracked("surah_sheet_part_mark") {
                    controller.markSurahUpTo(surah, last, AnalyticsValues.KNOWN_FROM_SURAH_SHEET)
                    onMarked()
                },
                enabled = newAyahs > 0,
                modifier = Modifier.fillMaxWidth(),
                maxLines = 2,
            )
            Spacer(Modifier.height(QhSpacing.x2))
        }
    }
}

/** A status choice waiting for the sheet to close. */
private class Picked(val target: SurahTarget)

/** A choice that takes [lostAyahs] memorized ayahs out of the repetitions and waits for a yes. */
private class Confirm(val target: SurahTarget, val lostAyahs: Int)

/**
 * One of the three status choices. The selected one is tinted with the status color, gets a thicker
 * outline (not only color: the shape of the icon differs too) and its icon pops with `bouncy()`.
 */
@Composable
internal fun StatusCard(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    container: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = QhTheme.colors
    val shape = QhTheme.shapes.md
    val background by animateColorAsState(
        targetValue = if (selected) container else colors.surface,
        animationSpec = QhMotion.snappy<Color>().orSnap(),
        label = "status-card-background",
    )
    val outline by animateColorAsState(
        targetValue = if (selected) accent else colors.hairline,
        animationSpec = QhMotion.snappy<Color>().orSnap(),
        label = "status-card-outline",
    )
    val tint by animateColorAsState(
        targetValue = if (selected) accent else colors.inkSecondary,
        animationSpec = QhMotion.snappy<Color>().orSnap(),
        label = "status-card-tint",
    )
    val pop by animateFloatAsState(
        targetValue = if (selected) 1.18f else 1f,
        animationSpec = QhMotion.bouncy<Float>().orSnap(),
        label = "status-card-pop",
    )
    Column(
        modifier
            .heightIn(min = 96.dp)
            .pressable(onClick = onClick, haptic = HapticKind.Segment, shape = shape, role = Role.RadioButton)
            .semantics { this.selected = selected }
            .clip(shape)
            .background(background)
            .border(if (selected) 2.dp else 1.dp, outline, shape)
            .padding(horizontal = QhSpacing.x2, vertical = QhSpacing.x3),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(QhSpacing.x2, Alignment.CenterVertically),
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier
                .size(30.dp)
                .graphicsLayer {
                    scaleX = pop
                    scaleY = pop
                },
        )
        Text(
            text = label,
            style = QhTheme.type.label,
            color = if (selected) colors.ink else colors.inkSecondary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SheetAction(
    icon: ImageVector,
    title: String,
    tint: Color,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = QhSpacing.x12 + QhSpacing.x2)
            .pressable(onClick = onClick, enabled = enabled, scale = 0.99f)
            .padding(vertical = QhSpacing.x2),
        horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        QhIconTile(icon, tint = if (enabled) tint else QhTheme.colors.inkTertiary)
        Text(
            text = title,
            style = QhTheme.type.title2,
            color = if (enabled) QhTheme.colors.ink else QhTheme.colors.inkTertiary,
            modifier = Modifier.weight(1f),
        )
    }
}
