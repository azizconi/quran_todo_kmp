package tj.app.quran_todo.ui.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import tj.app.quran_todo.ui.today.todayCardIcon
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.components.QhCard
import tj.app.quran_todo.ui.components.QhSwitchRow
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.i18n.OnboardingCopy
import tj.app.quran_todo.ui.i18n.TabsCopy
import tj.app.quran_todo.ui.i18n.TodayCopy
import tj.app.quran_todo.ui.i18n.TrustCopy
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.orSnap
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme
import tj.app.quran_todo.ui.today.GoalStrip
import tj.app.quran_todo.ui.today.GoalStripUi
import tj.app.quran_todo.ui.today.QuranStripRow
import tj.app.quran_todo.ui.today.TabBarPreview
import tj.app.quran_todo.ui.today.TodayCardId

/** From this font scale on the mini-Today is hidden: the tab bar preview stays, nothing is cut. */
internal const val HideMiniTodayFontScale = 1.8f

/** The label of the one button of the last step, by the first action. */
internal fun firstActionLabel(copy: OnboardingCopy, ui: OnboardingUi): String = when (ui.firstAction) {
    FirstAction.LESSON -> copy.readyStart
    FirstAction.READ_FROM_START -> copy.startReadFromStart
    FirstAction.CONTINUE_READING -> ui.continuePlace?.let { copy.continueReading(it.surah, it.ayahInSurah ?: 1) } ?: copy.startReadFromStart
    FirstAction.SCROLL -> copy.startScroll
}

/**
 * Step 5 (phase 4): "Your screen is ready". A read-only mini Today (the goal rings at zero and the names of the first three cards) or, with the
 * Today tab switched off, the Quran tab with its lesson row; the tab bar as it will be; the switch "Show the Today tab"; the caption. The one
 * button is in the footer of the screen. The switch of the anonymous statistics closes the step.
 */
@Composable
internal fun ReadyStep(
    copy: OnboardingCopy,
    todayCopy: TodayCopy,
    tabsCopy: TabsCopy,
    trustCopy: TrustCopy,
    ui: OnboardingUi,
    analyticsEnabled: Boolean,
    onAnalytics: (Boolean) -> Unit,
    onTodayVisible: (Boolean) -> Unit,
) {
    val colors = QhTheme.colors
    val reduced = LocalReducedMotion.current
    val showMini = LocalDensity.current.fontScale < HideMiniTodayFontScale
    val todayVisible = ui.todayVisible
    StepColumn {
        // Without the small picture (large text) the subtitle must not point at it: it speaks of the bar only.
        StepHeader(
            copy.screenTitle,
            when {
                !showMini -> copy.screenSubtitleNoPreview
                todayVisible -> copy.screenSubtitle
                else -> copy.screenSubtitleQuran
            },
        )
        ReadyPreview(todayCopy = todayCopy, tabsCopy = tabsCopy, preview = ui.preview, todayVisible = todayVisible, showMini = showMini)
        QhCard(contentPadding = PaddingValues(0.dp)) {
            QhSwitchRow(
                title = copy.screenTodayToggle,
                checked = todayVisible,
                // Showing or hiding a tab is a light action of the grammar: a tick (not the selection feedback of a segment).
                haptic = HapticKind.Tick,
                onCheckedChange = onTodayVisible,
            )
        }
        Text(text = copy.screenFooter, style = QhTheme.type.callout, color = colors.inkSecondary)
        QhCard(contentPadding = PaddingValues(0.dp)) {
            QhSwitchRow(
                title = trustCopy.analyticsTitle,
                description = trustCopy.analyticsDescription,
                checked = analyticsEnabled,
                onCheckedChange = onAnalytics,
                icon = Icons.Rounded.Shield,
                iconTint = colors.inkSecondary,
            )
        }
    }
}

/**
 * The picture of the last step: the mini Today (or the Quran tab), the tab bar as it will be and the caption under it. Shared by the first
 * run and the welcome for people who updated. Nothing in it is clickable.
 */
@Composable
internal fun ReadyPreview(
    todayCopy: TodayCopy,
    tabsCopy: TabsCopy,
    preview: ScreenPreviewUi,
    todayVisible: Boolean,
    showMini: Boolean,
    /** The title of the first card when it differs from the card's name (the welcome: "Start with Al-Fatihah" without a reading place). */
    firstCardTitle: String? = null,
) {
    val colors = QhTheme.colors
    val reduced = LocalReducedMotion.current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(QhSpacing.x4)) {
        if (showMini) {
            AnimatedContent(
                targetState = todayVisible,
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(QhMotion.gentle<IntSize>().orSnap()),
                transitionSpec = { fadeIn(tween(if (reduced) 150 else QhMotion.Medium)) togetherWith fadeOut(tween(if (reduced) 150 else QhMotion.Short)) },
                label = "mini-screen",
            ) { today ->
                // A picture, not a control: nothing in it is clickable or read twice by a screen reader.
                Column(
                    Modifier.clearAndSetSemantics { },
                    verticalArrangement = Arrangement.spacedBy(QhSpacing.x3),
                ) {
                    if (today) {
                        if (preview.rings.isNotEmpty()) {
                            GoalStrip(
                                strip = GoalStripUi(rings = preview.rings),
                                copy = todayCopy,
                                celebrated = true,
                                onCelebrated = {},
                                onClick = {},
                                enabled = false,
                            )
                        }
                        // One full-width row with its icon per card, as on the real screen (and on iOS).
                        preview.cards.forEach { card ->
                            PreviewRow(icon = todayCardIcon(card), title = if (card == TodayCardId.CONTINUE && firstCardTitle != null) firstCardTitle else todayCopy.cardTitle(card))
                        }
                    } else {
                        Text(text = tabsCopy.tabQuran, style = QhTheme.type.title1, color = colors.ink)
                        preview.quranStrip.forEach { row ->
                            when (row) {
                                is QuranStripRow.Lesson -> PreviewRow(icon = todayCardIcon(TodayCardId.LESSON), title = todayCopy.quranStripLesson(row.minutes))
                            }
                        }
                    }
                }
            }
        }
        TabBarPreview(
            tabs = preview.tabs,
            today = tabsCopy.tabToday,
            quran = tabsCopy.tabQuran,
            settings = tabsCopy.tabSettings,
            description = tabsCopy.barDescription,
        )
        // The bar is a picture too: a visible line says so (the screen reader gets the description of the bar itself).
        if (showMini) Text(text = todayCopy.tabsPreviewCaption, style = QhTheme.type.callout, color = colors.inkSecondary)
    }
}

/** A card of the picture of the Today screen: the icon of the card and its name on a full-width row. */
@Composable
private fun PreviewRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String) {
    val colors = QhTheme.colors
    QhCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = QhSpacing.cardLarge, vertical = QhSpacing.x3)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
            Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(QhSpacing.iconBar))
            Text(text = title, style = QhTheme.type.title2, color = colors.ink, modifier = Modifier.weight(1f))
        }
    }
}
