@file:OptIn(ExperimentalSharedTransitionApi::class)

package tj.app.quran_todo.ui.home.components

import tj.app.quran_todo.ui.adaptive.LocalSelectedSurah
import tj.app.quran_todo.common.analytics.tracked
import tj.app.quran_todo.common.analytics.trackedLongPress
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.data.database.entity.todo.SurahTodoStatus
import tj.app.quran_todo.ui.components.SurahNumberBadge
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.haptics.LocalHaptics
import tj.app.quran_todo.ui.home.SurahRowUi
import tj.app.quran_todo.ui.i18n.HomeCopy
import tj.app.quran_todo.ui.i18n.ayahCountLabel
import tj.app.quran_todo.ui.motion.CelebrationBurst
import tj.app.quran_todo.ui.motion.SharedKeys
import tj.app.quran_todo.ui.motion.SharedResize
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.motion.sharedBoundsKey
import tj.app.quran_todo.ui.motion.sharedElementKey
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/** The few strings a row needs, so the rows do not depend on the whole [HomeCopy]. */
@Immutable
internal class RowTexts(
    val language: AppLanguage,
    val open: String,
    val notStarted: String,
    val learning: String,
    val learned: String,
    val learningPercentPattern: String,
    val pinned: String,
    val inPlan: String,
    /** The spoken label of the visible "..." button that opens the surah sheet (the twin of the long press). */
    val actions: String,
) {
    /**
     * What a screen reader says about the status of a row: "Not started", "Memorizing, 40% memorized"
     * (just "Memorizing" while nothing is memorized yet) or "Memorized".
     */
    fun stateOf(status: SurahTodoStatus?, learnedFraction: Float): String = when (status) {
        null -> notStarted
        SurahTodoStatus.LEARNED -> learned
        SurahTodoStatus.LEARNING -> {
            val percent = progressPercent(learnedFraction)
            if (percent <= 0) learning else learningPercentPattern.replace("{n}", percent.toString())
        }
    }

    companion object {
        fun of(copy: HomeCopy) = RowTexts(
            language = copy.language,
            open = copy.open,
            notStarted = copy.statusNotStarted,
            learning = copy.statusLearning,
            learned = copy.statusLearned,
            learningPercentPattern = copy.learningPercentPattern,
            pinned = copy.pinned,
            inPlan = copy.inPlan,
            actions = copy.surahActions,
        )
    }
}

/** Above this font scale the line under a surah name may take a second line instead of being cut off. */
internal const val LargeFontScale = 1.15f

/** One line with an ellipsis at the usual size, two lines for large text ("Opening · 7 ayahs" must stay readable). */
internal fun subtitleMaxLines(fontScale: Float): Int = when {
    // From 1.3 nothing is cut: at 200% the line wraps as far as it needs.
    fontScale >= 1.3f -> Int.MAX_VALUE
    fontScale > LargeFontScale -> 2
    else -> 1
}

/**
 * A surah row: the numbered round badge (its shape and fill carry the status, its arc the progress), the
 * name, "meaning · N ayahs" and the Arabic name. No status pill: long press opens the surah sheet.
 * [origin] is `Origin.LIST` or `Origin.SEARCH` and feeds the shared element keys, so the reader's
 * header can grow out of this row. [celebration] != 0 plays a burst over the badge.
 */
@Composable
internal fun SurahListRow(
    row: SurahRowUi,
    origin: String,
    texts: RowTexts,
    arabicStyle: TextStyle,
    celebration: Int,
    onOpen: (surah: Int) -> Unit,
    onLongPress: (surah: Int) -> Unit,
    modifier: Modifier = Modifier,
    /** The visible twin of the long press: opens the surah sheet (status, pin, listen). */
    onMore: (surah: Int) -> Unit = onLongPress,
    /** The quick actions (swipe and the long-press menu); null keeps the long press going straight to [onLongPress]. */
    quick: SurahQuickActions? = null,
    copy: HomeCopy? = null,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val haptics = LocalHaptics.current
    val colors = QhTheme.colors
    val type = QhTheme.type
    val subtitle = remember(row.translatedName, row.ayahCount, texts.language) {
        listOf(row.translatedName, ayahCountLabel(row.ayahCount, texts.language))
            .filter { it.isNotBlank() }
            .joinToString(" · ")
    }
    val statusLabel = texts.stateOf(row.status, row.learnedFraction)
    val subtitleLines = subtitleMaxLines(LocalDensity.current.fontScale)
    val selected = LocalSelectedSurah.current == row.number
    Column(modifier.fillMaxWidth().then(if (selected) Modifier.background(colors.primaryContainer.copy(alpha = 0.55f)) else Modifier)) {
      SurahSwipeRow(row, if (copy != null) quick else null) {
      Box {
      Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier
                .weight(1f)
                .sharedBoundsKey(SharedKeys.surahContainer(origin, row.number), SharedResize.Remeasure)
                .pressable(
                    onClick = tracked("surah_list_row_open") { onOpen(row.number) },
                    onLongClick = trackedLongPress("surah_list_row_menu_open") {
                        if (quick != null && copy != null) {
                            haptics.perform(HapticKind.LongPress)
                            menuOpen = true
                        } else {
                            onLongPress(row.number)
                        }
                    },
                    scale = RowPressScale,
                    enabled = row.canOpen,
                    onClickLabel = texts.open,
                )
                .padding(start = QhSpacing.screen, top = QhSpacing.x3, bottom = QhSpacing.x3)
                .semantics(mergeDescendants = true) {
                    // The «⋯» button is gone from the row: TalkBack reaches the same actions by a custom action.
                    customActions = listOf(CustomAccessibilityAction("${texts.actions}: ${row.name}") { onMore(row.number); true })
                    contentDescription = buildString {
                        append(row.name)
                        if (subtitle.isNotEmpty()) append(", ").append(subtitle)
                        if (row.isPinned) append(", ").append(texts.pinned)
                        if (row.inPlan) append(", ").append(texts.inPlan)
                    }
                    stateDescription = statusLabel
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(BadgeSize), contentAlignment = Alignment.Center) {
                SurahNumberBadge(
                    number = row.number,
                    status = row.status,
                    learnedFraction = row.learnedFraction,
                    size = BadgeSize,
                    modifier = Modifier.sharedElementKey(SharedKeys.surahBadge(origin, row.number)),
                )
                if (celebration != 0) Celebration(token = celebration)
            }
            Spacer(Modifier.width(BadgeGap))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = row.name,
                        style = type.title2,
                        color = colors.ink,
                        maxLines = if (LocalDensity.current.fontScale >= 1.3f) Int.MAX_VALUE else 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .sharedBoundsKey(SharedKeys.surahTitle(origin, row.number), SharedResize.Scale),
                    )
                    StatusMark(row.status, texts)
                    if (row.isPinned) {
                        Icon(Icons.Rounded.PushPin, contentDescription = null, tint = colors.gold, modifier = Modifier.size(14.dp))
                    }
                    if (row.inPlan) InPlanLabel(texts.inPlan)
                }
                if (subtitle.isNotEmpty()) {
                    Text(
                        text = subtitle,
                        style = type.callout,
                        color = colors.inkSecondary,
                        maxLines = subtitleLines,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (row.arabicName.isNotBlank()) {
                Spacer(Modifier.width(QhSpacing.x3))
                Text(
                    text = row.arabicName,
                    style = arabicStyle,
                    color = colors.primary,
                    maxLines = 1,
                    modifier = Modifier.sharedBoundsKey(SharedKeys.surahArabic(origin, row.number), SharedResize.Scale),
                )
            }
        }
        Spacer(Modifier.width(QhSpacing.screen))
      }
      if (quick != null && copy != null) {
          SurahQuickMenu(expanded = menuOpen, row = row, copy = copy, actions = quick, onDismiss = { menuOpen = false })
      }
      }
      }
        // The hairline starts under the name, not under the badge.
        Box(
            Modifier
                .padding(start = QhSpacing.screen + BadgeSize + BadgeGap)
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.hairline),
        )
    }
}

/** The text mark after the name (mockup Quran): «✓ выучено» in green, «• учу» in amber; nothing for a surah not started. */
@Composable
private fun StatusMark(status: SurahTodoStatus?, texts: RowTexts) {
    val colors = QhTheme.colors
    val (text, color) = when (status) {
        SurahTodoStatus.LEARNED -> "\u2713 ${texts.learned.lowercase()}" to colors.learned
        SurahTodoStatus.LEARNING -> "\u2022 ${texts.learning.lowercase()}" to colors.learning
        null -> return
    }
    Text(text = text, style = QhTheme.type.label, color = color)
}

/** A small gold label for the surah the plan is learning now. */
@Composable
private fun InPlanLabel(text: String) {
    val colors = QhTheme.colors
    Text(
        text = text,
        style = QhTheme.type.label,
        color = colors.gold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .clip(QhTheme.shapes.full)
            .background(colors.goldContainer)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

/**
 * The burst over the badge of the row that was just memorized. Composed only for that row, and
 * started one frame after it appears because the burst fires on a change of its trigger.
 */
@Composable
private fun Celebration(token: Int) {
    var trigger by remember(token) { mutableIntStateOf(0) }
    LaunchedEffect(token) { trigger = token }
    CelebrationBurst(
        trigger = trigger,
        modifier = Modifier.fillMaxSize(),
        radius = 44.dp,
        // The screen plays the success haptic itself so it also works when the row is off screen.
        haptic = null,
    )
}

private val BadgeSize = 40.dp
private val BadgeGap = 14.dp
private const val RowPressScale = 0.985f
