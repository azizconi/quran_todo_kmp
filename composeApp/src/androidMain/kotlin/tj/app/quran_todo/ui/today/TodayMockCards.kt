@file:OptIn(ExperimentalSharedTransitionApi::class)

package tj.app.quran_todo.ui.today

import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.common.utils.getQuranFontFamily
import tj.app.quran_todo.ui.components.ProgressRing
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.haptics.LocalHaptics
import tj.app.quran_todo.ui.home.ContinueUi
import tj.app.quran_todo.ui.home.HomeUi
import tj.app.quran_todo.ui.home.HomeUiViewModel
import tj.app.quran_todo.ui.home.LessonCardState
import tj.app.quran_todo.ui.home.LessonCardUi
import tj.app.quran_todo.ui.home.LessonLineKind
import tj.app.quran_todo.ui.i18n.TodayCopy
import tj.app.quran_todo.ui.i18n.ayahShareLabel
import tj.app.quran_todo.ui.i18n.progressCopy
import tj.app.quran_todo.ui.khatm.KhatmViewModel
import tj.app.quran_todo.khatm.KhatmMath
import tj.app.quran_todo.ui.motion.SharedKeys
import tj.app.quran_todo.ui.motion.SharedResize
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.motion.sharedBoundsKey
import tj.app.quran_todo.ui.navigation.Origin
import tj.app.quran_todo.ui.quran.displayQuranText
import tj.app.quran_todo.ui.theme.QhTheme
import kotlin.math.roundToInt

/** The mockups' card: radius 26, no hairline, the surface colour of the theme. */
internal val MockCardShape = RoundedCornerShape(26.dp)

@Composable
internal fun MockCard(
    modifier: Modifier = Modifier,
    color: Color = QhTheme.colors.surface,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .then(if (onClick != null) Modifier.pressable(onClick = onClick, shape = MockCardShape) else Modifier)
            .clip(MockCardShape)
            .background(color)
            .padding(contentPadding),
        content = content,
    )
}

/**
 * "Continue reading" as the mockup draws it: a solid green card, the surah and the place, one line of the ayah,. No listen button (the reader and the mini player listen). Grows into the reader like the old card.
 */
@Composable
internal fun ContinueGreenCard(item: ContinueUi, arabic: String?, copy: TodayCopy, actions: TodayActions, modifier: Modifier) {
    val colors = QhTheme.colors
    val type = QhTheme.type
    val quranFont = getQuranFontFamily()
    val origin = Origin.TODAY
    val on = colors.onPrimary
    val title = if (item.isFresh) item.name else "${item.name} · ${item.surah}:${item.ayah}"
    MockCard(
        modifier = modifier
            .fillMaxWidth()
            .sharedBoundsKey(SharedKeys.surahContainer(origin, item.surah), SharedResize.Remeasure),
        color = colors.primary,
        onClick = tracked("continue_green_card_open_reader") { actions.openReader(item) },
        contentPadding = PaddingValues(start = 18.dp, top = 16.dp, end = 18.dp, bottom = 18.dp),
    ) {
        Text(copy.cardTitle(TodayCardId.CONTINUE), style = type.label, color = on.copy(alpha = 0.78f))
        Text(
            text = title,
            style = type.title2.copy(fontSize = 20.sp),
            color = on,
            modifier = Modifier.sharedBoundsKey(SharedKeys.surahTitle(origin, item.surah), SharedResize.Scale),
        )
        if (!arabic.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            // One line, clipped at the edge (never an ellipsis in the middle of the ayah).
            Text(
                text = displayQuranText(arabic),
                style = type.quranBody(quranFont, 24.sp),
                color = on,
                maxLines = 1,
                overflow = TextOverflow.Clip,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (item.isFresh) {
            Spacer(Modifier.height(6.dp))
            Text(copy.continueFresh, style = type.label, color = on.copy(alpha = 0.9f))
        }
    }
}

/**
 * The lesson as one row (mockup): "Today's lesson", "An-Naba 1-5 · ≈6 min" and a tonal "Start". Only while a lesson waits; the other
 * faces of the card (done, no plan, paused, returning) stay with the full lesson card.
 */
@Composable
internal fun LessonRowCard(
    card: LessonCardUi,
    homeViewModel: HomeUiViewModel,
    actions: TodayActions,
    copy: TodayCopy,
    modifier: Modifier,
) {
    val colors = QhTheme.colors
    val type = QhTheme.type
    val haptics = LocalHaptics.current
    val line = card.lines.firstOrNull { it.kind == LessonLineKind.New } ?: card.lines.firstOrNull()
    val place = line?.let {
        if (it.startAyah == it.endAyah) "${it.surahName} ${it.startAyah}" else "${it.surahName} ${it.startAyah}–${it.endAyah}"
    }
    val subtitle = listOfNotNull(place, if (card.minutes > 0) "≈${copy.minutesShort(card.minutes)}" else null).joinToString(" · ")
    MockCard(
        modifier = modifier.fillMaxWidth().sharedBoundsKey(SharedKeys.LessonCard, SharedResize.Remeasure),
        onClick = tracked("lesson_row_card_lesson_card_tap") {
            haptics.perform(HapticKind.Tick)
            homeViewModel.onLessonCardTap()
            actions.openLesson()
        },
        contentPadding = PaddingValues(start = 16.dp, top = 14.dp, end = 14.dp, bottom = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(copy.cardTitle(TodayCardId.LESSON), style = type.title2, color = colors.ink)
                if (subtitle.isNotEmpty()) Text(subtitle, style = type.callout, color = colors.inkSecondary)
            }
            Box(
                Modifier
                    .heightIn(min = 36.dp)
                    .clip(QhTheme.shapes.full)
                    .background(colors.primaryContainer)
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(copy.lessonStart, style = type.callout.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), color = colors.primary)
            }
        }
    }
}

/** True when the lesson card has a lesson waiting, so the compact row can show it. */
internal fun LessonCardUi.isCompact(): Boolean =
    (state == LessonCardState.Start || state == LessonCardState.Continue) && lines.isNotEmpty()

/** "Browse the meanings": the title with a chevron, the meaning of the ayah of the shared place in large type, "94:5" and the count of the day. */
@Composable
internal fun MeaningFeedCard(ui: TodayUi, copy: TodayCopy, actions: TodayActions, modifier: Modifier) {
    val colors = QhTheme.colors
    val type = QhTheme.type
    val feed = ui.feedAyah
    MockCard(modifier = modifier.fillMaxWidth(), onClick = tracked("meaning_feed_card_open_feed") { actions.openFeed(0, 0) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(copy.cardTitle(TodayCardId.MEANING_FEED), style = type.title2, color = colors.ink, modifier = Modifier.weight(1f))
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.inkTertiary, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (feed != null) "«${feed.translation.trim()}»" else copy.meaningFeedFallback,
            style = type.body.copy(fontSize = 20.sp, lineHeight = 27.sp),
            color = colors.ink,
        )
        if (feed != null) {
            Spacer(Modifier.height(8.dp))
            Text("${feed.surah}:${feed.ayah}", style = type.label.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal), color = colors.inkTertiary)
        }
    }
}

/** The Khatm half card: the ring with the share, the title and "Reading 2 p. a day". Without a plan it is the way to make one. */
@Composable
internal fun KhatmHalfCard(ui: TodayUi, copy: TodayCopy, actions: TodayActions, modifier: Modifier) {
    val colors = QhTheme.colors
    val type = QhTheme.type
    val viewModel = koinViewModel<KhatmViewModel>()
    val khatm by viewModel.ui.collectAsStateWithLifecycle()
    val state = khatm.state
    val fraction = if (state != null) KhatmMath.fraction(state).coerceIn(0f, 1f) else 0f
    val percent = (fraction * 100f).roundToInt()
    val goldTrack = if (colors.isDark) colors.surfaceMuted else Color(0xFFF6EEDD)
    MockCard(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = copy.cardTitle(TodayCardId.KHATM) + if (state != null) " $percent %" else ""
        },
        onClick = tracked("today_khatm_card_open", actions.openKhatm),
    ) {
        ProgressRing(progress = fraction, size = 56.dp, strokeWidth = 6.dp, color = colors.gold, trackColor = goldTrack) {
            if (state != null) Text("$percent %", style = type.label.copy(fontSize = 13.sp), color = colors.gold)
        }
        Spacer(Modifier.height(10.dp))
        Text(copy.cardTitle(TodayCardId.KHATM), style = type.title2, color = colors.ink)
        Text(
            text = if (state != null) copy.khatmDaily(ui.goals.pages) else copy.pathMakeKhatm,
            style = type.label.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal),
            color = colors.inkSecondary,
        )
    }
}

/** The "My plan" half card: the name of the plan, a thin bar and "41 of 564 ayahs". Without a plan it opens the plan to make one. */
@Composable
internal fun PlanHalfCard(home: HomeUi, copy: TodayCopy, actions: TodayActions, modifier: Modifier) {
    val colors = QhTheme.colors
    val type = QhTheme.type
    val language = LocalAppLanguage.current
    val row = home.planRow
    val name = remember(row, language) { row?.let { progressCopy(language).scopeName(it.scope) } }
    MockCard(modifier = modifier, onClick = tracked("plan_half_card_open_plan", actions.openPlan)) {
        Text(copy.cardTitle(TodayCardId.PLAN), style = type.label, color = colors.inkSecondary)
        Spacer(Modifier.height(10.dp))
        if (row != null && name != null) {
            Text(name, style = type.title2, color = colors.ink)
            Spacer(Modifier.height(10.dp))
            val share = if (row.total > 0) (row.covered.toFloat() / row.total).coerceIn(0f, 1f) else 0f
            Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(colors.hairline)) {
                Box(Modifier.fillMaxWidth(share).height(4.dp).background(colors.primary))
            }
            Spacer(Modifier.height(10.dp))
            Text(
                ayahShareLabel(row.covered, row.total, language),
                style = type.label.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal),
                color = colors.inkSecondary,
            )
        } else {
            Text(copy.makePlan, style = type.title2, color = colors.primary)
        }
    }
}
