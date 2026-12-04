package tj.app.quran_todo.ui.lesson

import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import tj.app.quran_todo.common.analytics.tracked
import tj.app.quran_todo.data.database.entity.quran.AyahEntity
import tj.app.quran_todo.ui.adaptive.AdaptiveWidths
import tj.app.quran_todo.ui.adaptive.LocalWindowLayout
import tj.app.quran_todo.ui.adaptive.landscape
import tj.app.quran_todo.ui.adaptive.readableWidth
import tj.app.quran_todo.ui.adaptive.rememberPaneSplit
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.i18n.LessonCopy
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.playback.WordFollow
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * Stage 2 (ADAPTIVE_PLAN, package G): the steps "Listen" and "Read" of a new passage on a wide window.
 *
 * Landscape (or a book-posture fold, split exactly at the hinge): the ayah that sounds, big, with its controls on the start side; on the
 * other the steps as a list and the whole passage with the ayah marked. Upright: the ayah on top, the strip of the steps under it and
 * the passage in a rounded panel at the bottom, then the controls.
 *
 * [passage] draws the list of the ayahs (the caller's [PassageList] with its own arguments); [controls] is the content of the bottom bar.
 */
@Composable
internal fun WideLessonLayout(
    viewModel: LessonViewModel,
    copy: LessonCopy,
    work: LessonUi.Working,
    big: AyahEntity?,
    follow: WordFollow?,
    translation: PassageTranslation?,
    hint: String?,
    passage: @Composable (Modifier, (@Composable () -> Unit)?) -> Unit,
    controls: @Composable ColumnScope.() -> Unit,
) {
    val layout = LocalWindowLayout.current
    val colors = QhTheme.colors
    if (layout.landscape) {
        val split = rememberPaneSplit(available = layout.width, offset = 0.dp, preferred = layout.width * 0.58f)
        Row(Modifier.fillMaxSize()) {
            Column(Modifier.width(split.start).fillMaxHeight()) {
                BigAyah(big, follow, translation, Modifier.weight(1f))
                LessonBottomBar { controls() }
            }
            // The hinge, or a hairline: no content under it.
            Spacer(
                Modifier
                    .width(if (split.gap > 0.dp) split.gap else 1.dp)
                    .fillMaxHeight()
                    .background(if (split.gap > 0.dp) colors.bgGrouped else colors.hairline),
            )
            Column(Modifier.weight(1f).fillMaxHeight()) {
                StepList(viewModel, copy, work, Modifier.padding(horizontal = QhSpacing.screen, vertical = QhSpacing.x2))
                passage(Modifier.weight(1f)) {
                    Column {
                        PassageHeader(viewModel, copy, work, overline = null)
                        if (hint != null) PhaseHint(text = hint)
                    }
                }
            }
        }
    } else {
        Column(Modifier.fillMaxSize()) {
            BigAyah(big, follow, translation, Modifier.weight(1f))
            Box(Modifier.readableWidth()) { StepBar(viewModel, copy, work) }
            // The passage in a rounded panel under the strip, like a sheet that rests on the controls.
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(top = QhSpacing.x2)
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .background(colors.surface),
            ) {
                passage(Modifier.weight(1f)) {
                    Column {
                        PassageHeader(viewModel, copy, work, overline = null)
                        if (hint != null) PhaseHint(text = hint)
                    }
                }
            }
            LessonBottomBar { controls() }
        }
    }
}

/** The ayah that sounds (or the first one), at a big size in the middle, with its translation under it while the chip is on. */
@Composable
private fun BigAyah(ayah: AyahEntity?, follow: WordFollow?, translation: PassageTranslation?, modifier: Modifier) {
    val base = rememberLessonArabicStyle()
    val style = remember(base) {
        base.copy(
            fontSize = base.fontSize * 1.45f,
            lineHeight = if (base.lineHeight.isSpecified) base.lineHeight * 1.45f else base.lineHeight,
        )
    }
    val translationStyle = rememberLessonTranslationStyle()
    Column(
        modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center,
    ) {
        if (ayah != null) {
            // Right to left, like the ayah itself: the number stands beside the start of the Arabic line, not across the wide pane
            // from a short ayah (the translation under it keeps its own direction).
            Box(Modifier.readableWidth(AdaptiveWidths.reading)) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    PassageRow(
                        ayah = ayah,
                        marked = false,
                        arabicStyle = style,
                        onTap = null,
                        follow = follow,
                        translation = translation?.byAyah?.get(ayah.number),
                        footnotes = translation?.footnotes?.get(ayah.number),
                        translationStyle = translationStyle,
                    )
                }
            }
        }
    }
}

/** The steps of the passage as a list: the ones done have a check, the one now is bold; a step is a button that jumps to it. */
@Composable
internal fun StepList(viewModel: LessonViewModel, copy: LessonCopy, work: LessonUi.Working, modifier: Modifier = Modifier) {
    val colors = QhTheme.colors
    val steps = lessonSteps(work)
    val current = steps.indexOfFirst { it.first == work.progress.phase }.coerceAtLeast(0)
    val onWhole = work.progress.phase == CardPhase.Whole
    val label = copy.stepsLabel
    Column(modifier.fillMaxWidth().semantics { contentDescription = label }) {
        steps.forEachIndexed { index, (phase, name) ->
            val isCurrent = index == current
            val jumps = phase != CardPhase.Whole && !onWhole
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = QhSpacing.minTouch)
                    .clip(QhTheme.shapes.sm)
                    .semantics { selected = isCurrent }
                    .then(
                        if (jumps) {
                            Modifier.pressable(
                                onClick = tracked("step_list_go_to") { viewModel.goTo(work, phase) },
                                haptic = HapticKind.Segment,
                                shape = QhTheme.shapes.sm,
                                role = Role.Button,
                                onClickLabel = name,
                            )
                        } else {
                            Modifier
                        },
                    )
                    .padding(horizontal = QhSpacing.x2),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3),
            ) {
                Box(
                    Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                index < current -> colors.learned
                                isCurrent -> colors.primary
                                else -> colors.hairline
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (index < current) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.onLearned, modifier = Modifier.size(16.dp))
                    } else {
                        Text(text = (index + 1).toString(), style = QhTheme.type.label, color = if (isCurrent) colors.onPrimary else colors.inkSecondary)
                    }
                }
                Text(
                    text = name,
                    style = QhTheme.type.title2,
                    color = if (isCurrent) colors.primary else colors.inkSecondary,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                )
            }
        }
    }
}
