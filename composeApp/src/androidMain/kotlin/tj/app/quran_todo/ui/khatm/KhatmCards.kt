package tj.app.quran_todo.ui.khatm

import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import tj.app.quran_todo.khatm.KhatmMath
import tj.app.quran_todo.khatm.KhatmState
import tj.app.quran_todo.khatm.KhatmToday
import tj.app.quran_todo.ui.components.LocalToaster
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.components.ProgressRing
import tj.app.quran_todo.ui.components.QhCard
import tj.app.quran_todo.ui.components.QhCardStyle
import tj.app.quran_todo.ui.components.QhIconTile
import tj.app.quran_todo.ui.components.QhLinearProgress
import tj.app.quran_todo.ui.components.ToastKind
import tj.app.quran_todo.ui.i18n.KhatmCopy
import tj.app.quran_todo.ui.i18n.rememberKhatmCopy
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * The cards of the reading plan and of Ramadan under the row "Check" of the home screen (task F5b): the khatm card when there is a plan, the
 * Ramadan card within a week of Ramadan and during it. [onOpenKhatm] opens the plan screen; [onOpenMushaf] opens the pages of the mushaf at
 * a page (a khatm is read in pages, whatever mode the reader is in).
 */
@Composable
internal fun KhatmHomeCards(
    onOpenKhatm: () -> Unit,
    onOpenKhatmPicker: () -> Unit,
    onOpenMushaf: (page: Int) -> Unit,
    modifier: Modifier = Modifier,
    /** The quiet text row "Reading plan" at the end when there is no plan: the way to make one (UX task U15). */
    showReadingPlanEntry: Boolean = false,
) {
    val viewModel = koinViewModel<KhatmViewModel>()
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val copy = rememberKhatmCopy()
    val toaster = LocalToaster.current
    LaunchedEffect(viewModel, copy) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                KhatmEvent.Marked -> toaster.show(copy.markedToast, ToastKind.Success)
                KhatmEvent.MonthPlanCreated -> toaster.show(copy.monthPlanCreatedToast, ToastKind.Success)
                KhatmEvent.Created -> toaster.show(copy.createdToast, ToastKind.Success)
                KhatmEvent.Deleted -> toaster.show(copy.deletedToast, ToastKind.Info)
                KhatmEvent.Failed -> toaster.show(copy.failed, ToastKind.Error)
                KhatmEvent.ListenFailed -> toaster.show(copy.juzUnavailable, ToastKind.Error)
            }
        }
    }
    if (!ui.loaded) return
    val state = ui.state
    if (state != null) {
        KhatmCard(
            state = state,
            today = ui.today,
            readPage = ui.readPage,
            copy = copy,
            onOpen = onOpenKhatm,
            onNewTarget = onOpenKhatmPicker,
            onRead = onOpenMushaf,
            onMarkRead = viewModel::markPortionRead,
            modifier = modifier,
        )
    }
    // The card of Ramadan is the season card now (ui/season/SeasonHomeCard.kt): it opens the Ramadan section.
    if (showReadingPlanEntry && state == null) {
        ReadingPlanEntry(label = copy.screenTitle, onClick = tracked("khatm_home_cards_open_khatm", onOpenKhatm), modifier = modifier)
    }
}

/** "Reading plan" as one quiet row of text with the book icon: no card, at least 48dp tall. */
@Composable
private fun ReadingPlanEntry(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = QhTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = QhSpacing.minTouch)
            .pressable(onClick = onClick, shape = QhTheme.shapes.md)
            .padding(horizontal = QhSpacing.x2),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2),
    ) {
        Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = colors.inkSecondary, modifier = Modifier.size(20.dp))
        Text(text = label, style = QhTheme.type.callout, color = colors.inkSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** "Khatm: today pages 121–140 · ~25 min", the bar of the whole plan, "Read" and "Mark as read". */
@Composable
private fun KhatmCard(
    state: KhatmState,
    today: Int,
    readPage: Int?,
    copy: KhatmCopy,
    onOpen: () -> Unit,
    onNewTarget: () -> Unit,
    onRead: (Int) -> Unit,
    onMarkRead: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = QhTheme.colors
    val status = KhatmMath.status(state, today)
    val headline = when (status) {
        is KhatmToday.Pending -> copy.cardPending(status.portion.firstPage, status.portion.lastPage, status.minutes)
        is KhatmToday.Overdue -> copy.overdueTitle
        is KhatmToday.DoneToday -> status.next?.let { copy.cardDone(it.firstPage, it.lastPage) } ?: copy.cardCompleteTitle
        KhatmToday.Complete -> copy.cardCompleteTitle
    }
    val overdue = status is KhatmToday.Overdue
    // Overdue: no "behind" count, the plan is simply past its end day.
    val delta = if (overdue) 0 else KhatmMath.deltaPages(state, today)
    val progress = buildString {
        append(
            if (status == KhatmToday.Complete) copy.cardCompleteBody
            else copy.progress(KhatmMath.pagesRead(state), state.plan.totalPages),
        )
        if (status != KhatmToday.Complete) {
            when {
                delta < 0 -> append(" · ").append(copy.behind(-delta))
                delta > 0 -> append(" · ").append(copy.ahead(delta))
            }
        }
    }
    QhCard(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = false) { contentDescription = "$headline. $progress" },
        onClick = tracked("khatm_card_open", onOpen),
        contentPadding = PaddingValues(horizontal = QhSpacing.card, vertical = QhSpacing.x3),
    ) {
        // The ring is the card: the share of the plan that is read, and «N pages left» beside it. Nothing is cut at a large font.
        val left = (state.plan.totalPages - KhatmMath.pagesRead(state)).coerceAtLeast(0)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
            ProgressRing(progress = KhatmMath.fraction(state), size = 56.dp, strokeWidth = 5.dp) {
                Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = colors.primary, modifier = Modifier.size(22.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(headline, style = QhTheme.type.title2, color = colors.ink)
                Text(
                    if (status == KhatmToday.Complete) progress else "${copy.pagesLeft(left)}${progress.substringAfter(copy.progress(KhatmMath.pagesRead(state), state.plan.totalPages), "")}",
                    style = QhTheme.type.callout,
                    color = colors.inkSecondary,
                )
            }
        }
        if (status is KhatmToday.Overdue) {
            Spacer(Modifier.height(QhSpacing.x3))
            Row(horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2), modifier = Modifier.fillMaxWidth()) {
                QhButton(
                    text = copy.readButton,
                    onClick = tracked("khatm_card_read") { onRead(status.nextPage) },
                    modifier = Modifier.weight(1f),
                    size = QhButtonSize.M,
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                )
                QhButton(
                    text = copy.newTarget,
                    onClick = tracked("khatm_card_new_target", onNewTarget),
                    modifier = Modifier.weight(1f),
                    variant = QhButtonVariant.Tonal,
                    size = QhButtonSize.M,
                    icon = Icons.Rounded.Edit,
                )
            }
        }
        if (status is KhatmToday.Pending) {
            // The person read on to the end of today's portion in the pages: ask softly, never decide.
            if (KhatmMath.portionReachedBy(state, today, readPage)) {
                Spacer(Modifier.height(QhSpacing.x3))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
                    Text(copy.reachedPrompt, style = QhTheme.type.callout, color = colors.ink, modifier = Modifier.weight(1f))
                    QhButton(copy.reachedConfirm, onClick = tracked("khatm_card_mark_read", onMarkRead), size = QhButtonSize.S, icon = Icons.Rounded.Check)
                }
            }
            Spacer(Modifier.height(QhSpacing.x3))
            Row(horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2), modifier = Modifier.fillMaxWidth()) {
                QhButton(
                    text = copy.readButton,
                    onClick = tracked("khatm_card_read_2") { onRead(status.portion.firstPage) },
                    modifier = Modifier.weight(1f),
                    size = QhButtonSize.M,
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                )
                QhButton(
                    text = copy.markReadButton,
                    onClick = tracked("khatm_card_mark_read_2", onMarkRead),
                    modifier = Modifier.weight(1f),
                    variant = QhButtonVariant.Tonal,
                    size = QhButtonSize.M,
                    icon = Icons.Rounded.Check,
                )
            }
        }
    }
}
