package tj.app.quran_todo.ui.onboarding

import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.components.InkIllustration
import tj.app.quran_todo.ui.ink.InkId

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.haptics.LocalHaptics
import tj.app.quran_todo.ui.i18n.OnboardingCopy
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme
import tj.app.quran_todo.ui.today.Goal

/** The order of the cards: the one order of the goals on every screen ([Goal.displayOrder]). */
private val GoalCards = Goal.displayOrder

/**
 * Step 2 (phase 4): what the person came for, one or more. Three outlined cards (Read, Understand, Memorize); a tap switches a goal on or
 * off with the segment haptic. "Next" (the footer) stays off until one goal is chosen.
 */
@Composable
internal fun GoalsStep(
    copy: OnboardingCopy,
    goals: Set<Goal>,
    onToggle: (Goal) -> Unit,
    // The welcome for people who updated (phase 5) has its own words and puts the measures and a note under the cards.
    title: String = copy.goalsTitle,
    subtitle: String = copy.goalsSubtitle,
    extra: @Composable () -> Unit = {},
) {
    StepColumn {
        StepHeader(title, subtitle)
        // The rehal under a mihrab arch (a line drawing, no stars); it gives way to the text at large font sizes.
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            InkIllustration(id = InkId.REHAL_ARCH, animate = false)
        }
        GoalCards.forEach { goal ->
            GoalCard(
                icon = when (goal) {
                    Goal.READ -> Icons.AutoMirrored.Rounded.MenuBook
                    Goal.MEANING -> Icons.Rounded.FormatQuote
                    Goal.MEMORIZE -> Icons.Rounded.School
                },
                title = when (goal) {
                    Goal.READ -> copy.goalReadTitle
                    Goal.MEANING -> copy.goalMeaningTitle
                    Goal.MEMORIZE -> copy.goalMemorizeTitle
                },
                hint = when (goal) {
                    Goal.READ -> copy.goalReadHint
                    Goal.MEANING -> copy.goalMeaningHint
                    Goal.MEMORIZE -> copy.goalMemorizeHint
                },
                selected = goal in goals,
                onClick = tracked("goals_step_toggle") { onToggle(goal) },
            )
        }
        AnimatedVisibility(
            visible = goals.isEmpty(),
            enter = fadeIn(tween(QhMotion.Short)),
            exit = fadeOut(tween(QhMotion.Short)),
        ) {
            Text(copy.goalsNeedOne, style = QhTheme.type.callout, color = QhTheme.colors.inkSecondary)
        }
        extra()
    }
}

@Composable
private fun GoalCard(icon: ImageVector, title: String, hint: String, selected: Boolean, onClick: () -> Unit) {
    val colors = QhTheme.colors
    val reduced = LocalReducedMotion.current
    val haptics = LocalHaptics.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    // Press squeeze 0.97 -> 1 on a spring; with reduced motion the card does not move.
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduced) 0.97f else 1f,
        animationSpec = if (reduced) snap() else if (pressed) QhMotion.press() else QhMotion.bouncy(),
        label = "goal-card-press",
    )
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(26.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 96.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(colors.surface)
            .border(if (selected) 2.dp else 0.dp, if (selected) colors.primary else androidx.compose.ui.graphics.Color.Transparent, shape)
            .clickable(interactionSource = interaction, indication = null, onClick = tracked("goal_card_click") {
                haptics.perform(HapticKind.Segment)
                onClick()
            })
            .semantics { role = Role.Checkbox; this.selected = selected },
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(QhSpacing.cardLarge),
            horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(48.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp)).background(if (selected) colors.primary else colors.primaryContainer), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = if (selected) colors.onPrimary else colors.primary, modifier = Modifier.size(26.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(QhSpacing.x1)) {
                Text(title, style = QhTheme.type.title2, color = colors.ink)
                Text(hint, style = QhTheme.type.callout, color = colors.inkSecondary)
            }
            AnimatedContent(
                targetState = selected,
                transitionSpec = {
                    if (reduced) {
                        fadeIn(tween(150)) togetherWith fadeOut(tween(150))
                    } else {
                        (fadeIn(QhMotion.snappy()) + scaleIn(QhMotion.bouncy(), initialScale = 0.5f)) togetherWith
                            (fadeOut(tween(QhMotion.Short)) + scaleOut(QhMotion.snappy(), targetScale = 0.5f))
                    }
                },
                label = "goal-check",
            ) { on ->
                if (on) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = colors.primary, modifier = Modifier.size(26.dp))
                } else {
                    Icon(Icons.Rounded.RadioButtonUnchecked, contentDescription = null, tint = colors.inkTertiary, modifier = Modifier.size(26.dp))
                }
            }
        }
    }
}
