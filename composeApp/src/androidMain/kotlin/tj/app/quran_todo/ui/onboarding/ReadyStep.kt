package tj.app.quran_todo.ui.onboarding

import tj.app.quran_todo.common.analytics.trackedValue
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tj.app.quran_todo.ui.components.QhSwitchRow
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.i18n.OnboardingCopy
import tj.app.quran_todo.ui.i18n.TabsCopy
import tj.app.quran_todo.ui.i18n.TodayCopy
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme
import tj.app.quran_todo.ui.today.GoalStrip
import tj.app.quran_todo.ui.today.TabBarPreview
import tj.app.quran_todo.ui.today.QuranStripRow
import tj.app.quran_todo.ui.today.GoalStripUi
import tj.app.quran_todo.ui.today.MockCard
import tj.app.quran_todo.ui.today.TabId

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
 * Step 4 (mockup "Your screen is ready"): the screen in a small frame (radius 26, scaled 0.55: the rings, the green Continue card,
 * the lesson and the glass tab bar; with the Today tab off, the Quran tab), the switch "Show the Today tab" and the caption that says
 * where it changes. The one button is in the footer. No switch of the statistics here: it lives in the settings.
 */
@Composable
internal fun ReadyStep(
    copy: OnboardingCopy,
    todayCopy: TodayCopy,
    tabsCopy: TabsCopy,
    ui: OnboardingUi,
    onTodayVisible: (Boolean) -> Unit,
) {
    val colors = QhTheme.colors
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
        ReadyPreview(todayCopy = todayCopy, tabsCopy = tabsCopy, preview = ui.preview, todayVisible = todayVisible, showMini = showMini, lessonMinutes = ui.minutes)
        MockCard(contentPadding = PaddingValues(0.dp)) {
            QhSwitchRow(
                title = copy.screenTodayToggle,
                checked = todayVisible,
                // Showing or hiding a tab is a light action of the grammar: a tick (not the selection feedback of a segment).
                haptic = HapticKind.Tick,
                onCheckedChange = trackedValue("ready_step_today_visible", onTodayVisible),
            )
        }
        Text(text = copy.screenFooter, style = QhTheme.type.label.copy(fontWeight = FontWeight.Normal), color = colors.inkTertiary, modifier = Modifier.padding(horizontal = QhSpacing.x2))
    }
}

/**
 * The picture of the last step: the framed mini screen. Nothing in it is clickable. With the Today tab off it shows the Quran tab, and
 * the bar has two tabs.
 */
@Composable
internal fun ReadyPreview(
    todayCopy: TodayCopy,
    tabsCopy: TabsCopy,
    preview: ScreenPreviewUi,
    todayVisible: Boolean,
    showMini: Boolean,
    lessonMinutes: Int = 0,
    /** The title of the first card when it differs from the card's name (the welcome: "Start with Al-Fatihah" without a reading place). */
    firstCardTitle: String? = null,
) {
    val reduced = LocalReducedMotion.current
    if (!showMini) {
        TabBarPreview(tabs = preview.tabs, today = tabsCopy.tabToday, quran = tabsCopy.tabQuran, settings = tabsCopy.tabSettings, description = tabsCopy.barDescription)
        return
    }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val frame = RoundedCornerShape(26.dp)
        Box(
            Modifier
                .size(width = 216.dp, height = 363.dp)
                .clip(frame)
                .background(QhTheme.colors.bg)
                .border(1.dp, QhTheme.colors.hairline, frame)
                .clearAndSetSemantics { contentDescription = tabsCopy.barDescription },
        ) {
            // The mini screen is drawn at phone size and scaled down; its text does not follow the font scale of the system.
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1f)) {
                Box(
                    Modifier
                        .wrapContentSize(Alignment.TopStart, unbounded = true)
                        .requiredSize(390.dp, 660.dp)
                        .graphicsLayer {
                            scaleX = 0.55f
                            scaleY = 0.55f
                            transformOrigin = TransformOrigin(0f, 0f)
                        },
                ) {
                    AnimatedContent(
                        targetState = todayVisible,
                        modifier = Modifier.fillMaxSize(),
                        transitionSpec = { fadeIn(tween(if (reduced) 150 else QhMotion.Medium)) togetherWith fadeOut(tween(if (reduced) 150 else QhMotion.Short)) },
                        label = "mini-screen",
                    ) { today ->
                        MiniScreen(today, todayCopy, tabsCopy, preview, lessonMinutes, firstCardTitle)
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniScreen(
    today: Boolean,
    todayCopy: TodayCopy,
    tabsCopy: TabsCopy,
    preview: ScreenPreviewUi,
    lessonMinutes: Int,
    firstCardTitle: String?,
) {
    val colors = QhTheme.colors
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 16.dp).padding(top = 60.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (today) {
                Text(todayCopy.title, style = QhTheme.type.display, color = colors.ink, modifier = Modifier.padding(start = 8.dp, bottom = 8.dp))
                if (preview.rings.isNotEmpty()) {
                    GoalStrip(strip = GoalStripUi(rings = preview.rings), copy = todayCopy, celebrated = true, onCelebrated = {}, onClick = {}, enabled = false)
                }
                MockCard(color = colors.primary, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp)) {
                    Text(firstCardTitle ?: todayCopy.cardTitle(tj.app.quran_todo.ui.today.TodayCardId.CONTINUE), style = QhTheme.type.title2.copy(fontSize = 20.sp), color = colors.onPrimary)
                    Text(todayCopy.continueFresh, style = QhTheme.type.callout, color = colors.onPrimary.copy(alpha = 0.9f))
                }
                MockCard(modifier = Modifier.fillMaxWidth()) {
                    Text(todayCopy.lessonCardTitle, style = QhTheme.type.label, color = colors.gold)
                    if (lessonMinutes > 0) Text(todayCopy.minutesShort(lessonMinutes), style = QhTheme.type.callout, color = colors.inkSecondary)
                }
            } else {
                Text(tabsCopy.tabQuran, style = QhTheme.type.display, color = colors.ink, modifier = Modifier.padding(start = 8.dp, bottom = 8.dp))
                preview.quranStrip.forEach { row ->
                    when (row) {
                        is QuranStripRow.Lesson -> MockCard(modifier = Modifier.fillMaxWidth()) {
                            Text(todayCopy.quranStripLesson(row.minutes), style = QhTheme.type.title2, color = colors.ink)
                        }
                    }
                }
            }
        }
        MiniGlassBar(
            order = preview.tabs.order(),
            today = tabsCopy.tabToday,
            quran = tabsCopy.tabQuran,
            settings = tabsCopy.tabSettings,
            modifier = Modifier.align(Alignment.BottomCenter).padding(start = 22.dp, end = 22.dp, bottom = 26.dp),
        )
    }
}

/** The tab bar of the mini screen: a glass pill, the first tab picked out. A picture, not a control. */
@Composable
private fun MiniGlassBar(order: List<TabId>, today: String, quran: String, settings: String, modifier: Modifier = Modifier) {
    val colors = QhTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .height(62.dp)
            .clip(RoundedCornerShape(31.dp))
            .background(colors.surface.copy(alpha = 0.85f))
            .border(0.5.dp, colors.hairline, RoundedCornerShape(31.dp)),
    ) {
        order.forEachIndexed { index, id ->
            val label = when (id) {
                TabId.TODAY -> today
                TabId.QURAN -> quran
                TabId.SETTINGS -> settings
            }
            Box(
                Modifier
                    .weight(1f)
                    .padding(4.dp)
                    .fillMaxSize()
                    .clip(RoundedCornerShape(24.dp))
                    .background(if (index == 0) colors.primary.copy(alpha = 0.12f) else androidx.compose.ui.graphics.Color.Transparent),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = QhTheme.type.overline.copy(letterSpacing = 0.sp),
                    color = if (index == 0) colors.primary else colors.inkSecondary,
                )
            }
        }
    }
}
