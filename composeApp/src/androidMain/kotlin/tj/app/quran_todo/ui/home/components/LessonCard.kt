@file:OptIn(ExperimentalSharedTransitionApi::class)

package tj.app.quran_todo.ui.home.components

import tj.app.quran_todo.common.analytics.trackedDismiss
import tj.app.quran_todo.common.analytics.tracked
import tj.app.quran_todo.ui.haptics.HapticKind
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.components.QhCard
import tj.app.quran_todo.ui.components.QhCardStyle
import tj.app.quran_todo.ui.components.QhDialogButton
import tj.app.quran_todo.ui.home.LessonCardState
import tj.app.quran_todo.ui.home.LessonCardUi
import tj.app.quran_todo.ui.home.LessonLineKind
import tj.app.quran_todo.ui.home.LessonLineUi
import tj.app.quran_todo.ui.home.ListeningUi
import tj.app.quran_todo.ui.home.OldListenUi
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.ui.i18n.HomeCopy
import tj.app.quran_todo.ui.i18n.LessonCardCopy
import tj.app.quran_todo.ui.i18n.LessonCopy
import tj.app.quran_todo.ui.i18n.lessonCopy
import tj.app.quran_todo.ui.lesson.LessonBlock
import tj.app.quran_todo.ui.lesson.blockName
import tj.app.quran_todo.ui.lesson.LessonDayBlock
import tj.app.quran_todo.ui.i18n.rememberLessonCardCopy
import tj.app.quran_todo.ui.i18n.rememberPauseCopy
import tj.app.quran_todo.ui.i18n.welcomeBackCopy
import tj.app.quran_todo.ui.lesson.formatDay
import tj.app.quran_todo.ui.i18n.ListenCopy
import tj.app.quran_todo.ui.i18n.rememberListenCopy
import tj.app.quran_todo.ui.i18n.passageRangeLabel
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.SharedKeys
import tj.app.quran_todo.ui.motion.SharedResize
import tj.app.quran_todo.ui.motion.orSnap
import tj.app.quran_todo.ui.motion.sharedBoundsKey
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * The lesson of the day on the Lesson tab (UX26-K, mirrors the iOS `LessonCardView`): the three blocks of today each with a concrete range
 * and minutes ("New · Al-Mulk 1-5 · ≈6 min"), a finished block keeps its check, ONE main button named by the action ("Start the
 * lesson", then "Continue: Recent"), and under it "Short on time? Short lesson". When the day is done the button goes and the card says
 * "That's all for today" with one line about tomorrow. With no plan it invites to make one, with a finished plan it offers a new one.
 *
 * Opening the lesson grows the lesson screen out of the card (`SharedKeys.LessonCard`). No long press: "My plan" is a row of the tab.
 */
@Composable
internal fun LessonCard(
    card: LessonCardUi,
    copy: HomeCopy,
    onOpenLesson: () -> Unit,
    onOpenPlan: () -> Unit,
    modifier: Modifier = Modifier,
    /** "Listen to the old": opens the queue; the button shows only when today's portion of the circle has passages. */
    onListenOld: () -> Unit = {},
    listening: ListeningUi? = null,
    /** "Continue now" of a paused plan (asked to confirm first). */
    onResumePlan: () -> Unit = {},
    /** "Short on time? Short lesson" (UX26-D): turns it on for today; the caller then opens the lesson. */
    onShortLesson: () -> Unit = {},
    /** "Bring back Recent": turns the short lesson off. */
    onFullLesson: () -> Unit = {},
    /**
     * The shared element key of the card's body (the lesson screen grows out of it). The card of the Today tab keeps the default;
     * the "Memorize" screen, which can sit over Today, passes null so that two cards never share one key.
     */
    sharedKey: String? = SharedKeys.LessonCard,
) {
    when (card.state) {
        LessonCardState.Paused -> PausedCard(card = card, onResume = onResumePlan, onOpenPlan = onOpenPlan, modifier = modifier)

        // The goal "read and listen": one calm line and a secondary button, not a call to action.
        LessonCardState.NoPlan -> if (card.quietInvite) {
            PlanInvitation(
                icon = Icons.Rounded.School,
                title = null,
                body = rememberLessonCardCopy().quietInvite,
                action = copy.lessonMakePlan,
                onAction = onOpenPlan,
                modifier = modifier,
                primary = false,
            )
        } else {
            PlanInvitation(
                icon = Icons.Rounded.School,
                title = copy.lessonInviteTitle,
                body = copy.lessonInviteBody,
                action = copy.lessonMakePlan,
                onAction = onOpenPlan,
                modifier = modifier,
            )
        }

        LessonCardState.PlanFinished -> PlanInvitation(
            icon = Icons.Rounded.Eco,
            title = copy.lessonPlanFinished,
            body = copy.lessonPlanFinishedBody,
            action = copy.lessonNewPlan,
            onAction = onOpenPlan,
            modifier = modifier,
        )

        LessonCardState.Start, LessonCardState.Continue, LessonCardState.Done, LessonCardState.Returning ->
            LessonBody(card, copy, onOpenLesson, onShortLesson, onFullLesson, modifier, onListenOld, listening, sharedKey)
    }
}

/**
 * The card of a paused plan (task F2b): "Plan paused until 11 November", when the lessons return, and "Continue now" (which asks to
 * confirm: it moves the calendar back). A tap on the card opens "My plan" (where the pause is extended). The quiz row stays under
 * it: checking yourself is possible during a pause.
 */
@Composable
private fun PausedCard(card: LessonCardUi, onResume: () -> Unit, onOpenPlan: () -> Unit, modifier: Modifier = Modifier) {
    val pause = rememberPauseCopy()
    val language = LocalAppLanguage.current
    val colors = QhTheme.colors
    var confirm by rememberSaveable { mutableStateOf(false) }
    PlanInvitation(
        icon = Icons.Rounded.Pause,
        title = pause.cardTitle(formatDay(card.pausedUntilEpochDay, language)),
        body = pause.cardBody(formatDay(card.pausedUntilEpochDay + 1, language)),
        action = pause.resumeNow,
        onAction = { confirm = true },
        modifier = modifier,
        // A tap on the card leads to "My plan", where the pause can be extended.
        onClick = tracked("paused_card_open_plan", onOpenPlan),
    )
    if (confirm) {
        AlertDialog(
            onDismissRequest = trackedDismiss("lesson_resume_dialog", { confirm = false }),
            containerColor = colors.surface,
            title = { Text(pause.resumeTitle, style = QhTheme.type.title1, color = colors.ink) },
            text = { Text(pause.resumeBody, style = QhTheme.type.body, color = colors.inkSecondary) },
            confirmButton = {
                QhDialogButton(text = pause.resumeConfirm, color = colors.primary, onClick = tracked("paused_card_confirm") {
                    confirm = false
                    onResume()
                })
            },
            dismissButton = {
                QhDialogButton(text = pause.cancel, color = colors.inkSecondary, onClick = tracked("paused_card_confirm_2") { confirm = false })
            },
        )
    }
}

@Composable
private fun LessonBody(
    card: LessonCardUi,
    copy: HomeCopy,
    onOpenLesson: () -> Unit,
    onShortLesson: () -> Unit,
    onFullLesson: () -> Unit,
    modifier: Modifier,
    onListenOld: () -> Unit,
    listening: ListeningUi?,
    sharedKey: String?,
) {
    val colors = QhTheme.colors
    val type = QhTheme.type
    val listen = rememberListenCopy()
    val cc = rememberLessonCardCopy()
    val language = LocalAppLanguage.current
    val lc = remember(language) { lessonCopy(language) }
    val welcome = remember(language) { welcomeBackCopy(language) }
    val done = card.state == LessonCardState.Done
    val day = card.day ?: return
    // UX26-D: the day is a short finite list. The three blocks with ranges and minutes, ONE main button named by the action, a quiet text
    // button for the short lesson. No long press, no scheduler counts. The card itself is not a button: the button is.
    QhCard(
        modifier = modifier
            .fillMaxWidth()
            .then(if (sharedKey != null) Modifier.sharedBoundsKey(sharedKey, SharedResize.Remeasure) else Modifier),
        style = QhCardStyle.Hero,
        contentPadding = PaddingValues(QhSpacing.cardLarge),
        // Done: the whole card opens the summary (no separate summary button, no repeat of the checked blocks).
        onClick = if (done) tracked("lesson_card_summary", onOpenLesson) else null,
    ) {
        if (done) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) { contentDescription = lc.allDone },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2),
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.learned, modifier = Modifier.size(24.dp))
                Text(lc.allDone, style = type.title1, color = colors.ink, modifier = Modifier.semantics { heading() })
            }
            card.tomorrow?.let { tomorrow ->
                Spacer(Modifier.height(QhSpacing.x1))
                val range = if (tomorrow.hasNew) passageRangeLabel(tomorrow.surahName, tomorrow.startAyah, tomorrow.endAyah) else null
                Text(lc.tomorrow(range, tomorrow.dueCount), style = type.body, color = colors.inkSecondary)
            }
        } else {
            Text(
                text = cc.header(day.blocks.size, day.totalMinutes),
                style = type.title2,
                color = colors.ink,
                modifier = Modifier.semantics { heading() },
            )
            if (day.reviewFirst && !day.started && day.blocks.any { it.block != LessonBlock.New }) {
                // After a break (or while review is behind) the day starts with review; one calm line says so.
                Text(
                    text = if (card.state == LessonCardState.Returning) welcome.returnLine else cc.reviewFirstLine,
                    style = type.callout,
                    color = colors.inkSecondary,
                    modifier = Modifier.padding(top = QhSpacing.x1),
                )
            }
        }
        if (!done) {
            Spacer(Modifier.height(QhSpacing.x2))
            day.blocks.forEach { block ->
                BlockRow(block = block, isNext = block.block == day.next, lc = lc, cc = cc)
            }
        }
        if (card.catchingUp) {
            Text(lc.catchingUp, style = type.callout, color = colors.inkSecondary, modifier = Modifier.padding(top = QhSpacing.x2))
        }
        card.lighterUntilEpochDay?.let { until ->
            Text(
                text = welcome.lighterLine(formatDay(until, language)),
                style = type.callout,
                color = colors.inkSecondary,
                modifier = Modifier.padding(top = QhSpacing.x2),
            )
        }
        if (day.shortActive && !done) {
            Text(cc.shortLessonOn, style = type.callout, color = colors.inkSecondary, modifier = Modifier.padding(top = QhSpacing.x2))
            QhButton(
                text = cc.fullLesson,
                onClick = tracked("lesson_body_full_lesson", onFullLesson),
                modifier = Modifier.fillMaxWidth(),
                variant = QhButtonVariant.Ghost,
                size = QhButtonSize.M,
            )
        }
        if (!done) {
            Spacer(Modifier.height(QhSpacing.x3))
            QhButton(
                text = day.next?.takeIf { day.started }?.let { cc.continueBlock(blockName(it, lc)) } ?: cc.startLesson,
                onClick = tracked("lesson_body_open_lesson", onOpenLesson),
                modifier = Modifier.fillMaxWidth(),
                variant = if (tj.app.quran_todo.ui.today.LocalFirstCard.current) QhButtonVariant.Primary else QhButtonVariant.Tonal,
                size = QhButtonSize.L,
                icon = Icons.Rounded.PlayArrow,
                haptic = HapticKind.Tick,
            )
            if (day.shortAvailable && !day.started) {
                QhButton(
                    text = cc.shortLesson(day.shortBlocks.map { blockName(it, lc) }),
                    onClick = tracked("lesson_body_short_lesson", onShortLesson),
                    modifier = Modifier.fillMaxWidth(),
                    variant = QhButtonVariant.Ghost,
                    size = QhButtonSize.M,
                )
            }
        }
        card.oldListen?.let { old -> ListenOldButton(old, listening, listen, tracked("lesson_card_listen_old", onListenOld)) }
    }
}

/** "Al-Mulk 1-5 · ≈6 min"; for Old only the name of the surah (the portion is not one range). */
internal fun blockDetail(block: LessonDayBlock, minutes: String): String {
    val range = if (block.block == LessonBlock.Old) block.surahName else passageRangeLabel(block.surahName, block.startAyah, block.endAyah)
    val more = if (block.moreSurahs > 0) " +${block.moreSurahs}" else ""
    return "$range$more · $minutes"
}

/** "New" and under it "Al-Mulk 1-5 · ≈6 min", with a check dot; the next block is a little stronger. Reads as one sentence to TalkBack. */
@Composable
private fun BlockRow(block: LessonDayBlock, isNext: Boolean, lc: LessonCopy, cc: LessonCardCopy) {
    val colors = QhTheme.colors
    val name = blockName(block.block, lc)
    val detail = blockDetail(block, cc.minutes(block.minutes))
    val description = "$name · $detail" + if (block.done) " · ${lc.done}" else ""
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = QhSpacing.minTouch)
            .padding(vertical = QhSpacing.x1)
            .semantics(mergeDescendants = true) {
                contentDescription = description
                if (isNext) selected = true
            },
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3),
    ) {
        Box(Modifier.padding(top = 2.dp)) { CheckDot(done = block.done) }
        Column(Modifier.weight(1f)) {
            Text(
                text = name,
                style = QhTheme.type.title2,
                color = if (block.done) colors.inkSecondary else colors.ink,
            )
            Text(text = detail, style = QhTheme.type.callout, color = colors.inkSecondary)
        }
    }
}

/**
 * "Listen to the old - about 10 min" (task F1b): today's portion of the circle as audio, for the road or with the screen off. It is
 * a help, not a repetition: it never moves the lesson or the circle. While the queue plays it says where it is.
 */
@Composable
private fun ListenOldButton(old: OldListenUi, listening: ListeningUi?, listen: ListenCopy, onClick: () -> Unit) {
    Spacer(Modifier.height(QhSpacing.x2))
    QhButton(
        text = if (listening != null) listen.oldPlaying(listening.position, listening.total) else listen.oldButton(old.minutes),
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        variant = QhButtonVariant.Ghost,
        size = QhButtonSize.M,
        icon = Icons.Rounded.Headphones,
    )
}


/** A 22dp circle: empty until the line is done, then solid with a checkmark (shape and fill, not only color). */
@Composable
private fun CheckDot(done: Boolean) {
    val colors = QhTheme.colors
    val fill by animateColorAsState(
        targetValue = if (done) colors.learned else Color.Transparent,
        animationSpec = QhMotion.snappy<Color>().orSnap(),
        label = "lesson-dot-fill",
    )
    val outline by animateColorAsState(
        targetValue = if (done) colors.learned else colors.inkTertiary,
        animationSpec = QhMotion.snappy<Color>().orSnap(),
        label = "lesson-dot-outline",
    )
    Box(
        Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(fill)
            .border(1.5.dp, outline, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (done) Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.onLearned, modifier = Modifier.size(14.dp))
    }
}

/** The invitation to make a plan, and the "plan complete" card: an icon, a title, a line and one button. */
@Composable
private fun PlanInvitation(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String?,
    body: String,
    action: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    /** False: the button is secondary (tonal), for an invitation that must stay calm. */
    primary: Boolean = true,
) {
    val colors = QhTheme.colors
    QhCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        style = QhCardStyle.Hero,
        contentPadding = PaddingValues(QhSpacing.cardLarge),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(QhSpacing.x4)) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(colors.goldContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = colors.gold, modifier = Modifier.size(26.dp))
            }
            Column(Modifier.weight(1f)) {
                if (title != null) {
                    Text(title, style = QhTheme.type.title1, color = colors.ink)
                    Spacer(Modifier.height(QhSpacing.x1))
                }
                Text(body, style = QhTheme.type.callout, color = colors.inkSecondary)
            }
        }
        Spacer(Modifier.height(QhSpacing.x4))
        QhButton(
            text = action,
            onClick = tracked("plan_invitation_action", onAction),
            modifier = Modifier.fillMaxWidth(),
            variant = if (primary) QhButtonVariant.Primary else QhButtonVariant.Tonal,
        )
    }
}

/** "New: An-Naba 1–5", "Recent: 3 passages", "Old: Al-Mulk 1–15 +2": the one-line form of a line of the card model. */
internal fun lineText(line: LessonLineUi, copy: HomeCopy): String {
    val range = passageRangeLabel(line.surahName, line.startAyah, line.endAyah)
    return when (line.kind) {
        LessonLineKind.New -> copy.lessonNew(range)
        LessonLineKind.Recent -> copy.lessonRecent(line.count, line.doneCount)
        LessonLineKind.Old -> copy.lessonOld(if (line.count > 1) "$range +${line.count - 1}" else range)
    }
}
