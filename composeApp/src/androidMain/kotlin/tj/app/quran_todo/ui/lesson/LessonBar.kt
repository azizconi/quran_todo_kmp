package tj.app.quran_todo.ui.lesson

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.i18n.LessonCopy
import tj.app.quran_todo.ui.i18n.rememberTabsCopy
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/** "New", "Recent", "Old" in the language of the app. */
internal fun blockName(block: LessonBlock, copy: LessonCopy): String = when (block) {
    LessonBlock.New -> copy.stepNew
    LessonBlock.Recent -> copy.stepRecent
    LessonBlock.Old -> copy.stepOld
}

/** "Step 1 of 3 · ≈6 min" for the card [work] is on; null where the day has no such step. */
internal fun barSubtitle(copy: LessonCopy, work: LessonUi.Working): String? {
    val block = work.card.block
    val number = LessonDays.stepNumber(work.steps, block)
    val minutes = LessonDays.blockMinutes(work.plan, block)
    return if (number > 0 && minutes > 0) copy.stepOf(number, work.steps.size, minutes) else null
}

/**
 * The bar of the lesson (UX26-K): close at the start (it asks first mid-block, the caller's [onClose]), the block as the title with
 * "Step 1 of 3 · ≈6 min" under it, and "⋯" at the end. When [titleMenu] is given the title is a button with a visible arrow that opens it
 * (a shortcut to the blocks and the steps; the step row of the scroll does the same). The bar grows with the font scale, so two lines
 * are never cut.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LessonTopBar(
    copy: LessonCopy,
    subtitle: String?,
    onBack: () -> Unit,
    title: String? = null,
    titleMenu: (@Composable ColumnScope.(dismiss: () -> Unit) -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = QhTheme.colors
    val shown = title ?: rememberTabsCopy().tabLesson
    val fontScale = LocalDensity.current.fontScale.coerceIn(1f, 2f)
    TopAppBar(
        title = {
            var open by remember { mutableStateOf(false) }
            Box {
                Row(
                    Modifier
                        .heightIn(min = QhSpacing.minTouch)
                        .then(
                            if (titleMenu != null) {
                                Modifier.clickable(role = Role.Button, onClickLabel = copy.menuLabel) { open = true }
                            } else {
                                Modifier
                            },
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f, fill = false)) {
                        Text(
                            text = shown,
                            style = QhTheme.type.title2,
                            color = colors.ink,
                            modifier = Modifier.semantics { heading() },
                        )
                        if (!subtitle.isNullOrEmpty()) {
                            Text(text = subtitle, style = QhTheme.type.label, color = colors.inkSecondary)
                        }
                    }
                    if (titleMenu != null) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowDropDown,
                            contentDescription = null,
                            tint = colors.inkSecondary,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
                if (titleMenu != null) {
                    DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = colors.surface) {
                        titleMenu { open = false }
                    }
                }
            }
        },
        navigationIcon = {
            IconButton(onClick = onBack, modifier = Modifier.size(QhSpacing.minTouch)) {
                Icon(Icons.Rounded.Close, contentDescription = copy.close, tint = colors.ink)
            }
        },
        actions = actions,
        expandedHeight = 64.dp * fontScale,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = colors.bg,
            scrolledContainerColor = colors.bg,
            titleContentColor = colors.ink,
            navigationIconContentColor = colors.ink,
            actionIconContentColor = colors.ink,
        ),
    )
}

/**
 * The shortcut of the title: the blocks of the day (a check when done, a filled circle for the one now) and, for the new passage, its
 * three steps. It is not the only way to move: the step row at the top of the scroll does the steps.
 */
@Composable
internal fun LessonTitleMenu(
    viewModel: LessonViewModel,
    copy: LessonCopy,
    work: LessonUi.Working,
    dismiss: () -> Unit,
) {
    val colors = QhTheme.colors
    work.steps.forEach { step ->
        val current = step.block == work.card.block
        DropdownMenuItem(
            text = {
                Text(
                    text = "${blockName(step.block, copy)} · ${copy.stepProgress(step.done, step.total)}",
                    style = QhTheme.type.body,
                    color = colors.ink,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = when {
                        step.complete -> Icons.Rounded.CheckCircle
                        current -> Icons.Rounded.RadioButtonChecked
                        else -> Icons.Rounded.RadioButtonUnchecked
                    },
                    contentDescription = null,
                    tint = if (step.complete) colors.learned else colors.primary,
                )
            },
            onClick = {
                dismiss()
                viewModel.focusBlock(step.block)
            },
            modifier = Modifier.heightIn(min = QhSpacing.minTouch),
        )
    }
    if (work.card is LessonCard.New) {
        HorizontalDivider(color = colors.hairline, modifier = Modifier.padding(vertical = 4.dp))
        listOf(
            Triple(CardPhase.Listen, copy.phaseListen, Icons.Rounded.Headphones),
            Triple(CardPhase.Read, copy.phaseRead, Icons.Rounded.MenuBook),
            Triple(CardPhase.Recall, copy.phaseRecall, Icons.Rounded.Psychology),
        ).forEach { (phase, name, icon) ->
            DropdownMenuItem(
                text = {
                    Text(
                        text = name,
                        style = QhTheme.type.body,
                        color = colors.ink,
                    )
                },
                leadingIcon = { Icon(icon, contentDescription = null, tint = colors.primary) },
                onClick = {
                    dismiss()
                    viewModel.goTo(work, phase)
                },
                modifier = Modifier.heightIn(min = QhSpacing.minTouch),
            )
        }
    }
}

/** "⋯": "Translation" (on or off), "Listening settings" (the new passage) and "How the lesson works", each with its words. */
@Composable
internal fun LessonMoreMenu(
    copy: LessonCopy,
    translationOn: Boolean,
    onTranslation: (Boolean) -> Unit,
    showListenSettings: Boolean,
    onListenSettings: () -> Unit,
    onHowItWorks: () -> Unit,
) {
    val colors = QhTheme.colors
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }, modifier = Modifier.size(QhSpacing.minTouch)) {
            Icon(Icons.Rounded.MoreVert, contentDescription = copy.menuLabel, tint = colors.ink)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = colors.surface) {
            DropdownMenuItem(
                text = { Text(copy.menuTranslation, style = QhTheme.type.body, color = colors.ink) },
                leadingIcon = { Icon(Icons.Rounded.Translate, contentDescription = null, tint = colors.primary) },
                trailingIcon = {
                    if (translationOn) Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.primary)
                },
                onClick = {
                    open = false
                    onTranslation(!translationOn)
                },
                modifier = Modifier.heightIn(min = QhSpacing.minTouch),
            )
            if (showListenSettings) {
                DropdownMenuItem(
                    text = { Text(copy.listenSettings, style = QhTheme.type.body, color = colors.ink) },
                    leadingIcon = { Icon(Icons.Rounded.Tune, contentDescription = null, tint = colors.primary) },
                    onClick = {
                        open = false
                        onListenSettings()
                    },
                    modifier = Modifier.heightIn(min = QhSpacing.minTouch),
                )
            }
            DropdownMenuItem(
                text = { Text(copy.menuHowItWorks, style = QhTheme.type.body, color = colors.ink) },
                leadingIcon = {
                    Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null, tint = colors.primary)
                },
                onClick = {
                    open = false
                    onHowItWorks()
                },
                modifier = Modifier.heightIn(min = QhSpacing.minTouch),
            )
        }
    }
}
