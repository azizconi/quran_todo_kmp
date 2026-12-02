package tj.app.quran_todo.ui.settings

import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.components.QhCard
import tj.app.quran_todo.ui.components.QhIconTile
import tj.app.quran_todo.ui.components.QhChip
import tj.app.quran_todo.ui.components.QhSectionHeader
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme
import tj.app.quran_todo.ui.theme.tabular

/**
 * A titled group: an overline header, then one card of rows (zero padding; rows bring their own), and
 * an optional [footnote] in small type under the card.
 */
@Composable
internal fun SettingsSection(
    title: String?,
    modifier: Modifier = Modifier,
    footnote: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxWidth()) {
        // A null title is a list with no header (the page title already says what it is).
        if (title != null) {
            QhSectionHeader(title)
            Spacer(Modifier.height(QhSpacing.x2))
        }
        QhCard(contentPadding = PaddingValues(0.dp), content = content)
        if (footnote != null) {
            Text(
                text = footnote,
                style = QhTheme.type.callout,
                color = QhTheme.colors.inkSecondary,
                modifier = Modifier.padding(top = QhSpacing.x2),
            )
        }
    }
}

/**
 * A settings row with a header (icon tile, [title], an optional [value] on the right) and free
 * [content] below it, for controls too wide for the right side of a row: segments, swatches, chips.
 */
@Composable
internal fun SettingsBlock(
    title: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    value: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = QhSpacing.card, vertical = QhSpacing.x3),
        verticalArrangement = Arrangement.spacedBy(QhSpacing.x3),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            QhIconTile(icon, tint = tint)
            Text(
                text = title,
                style = QhTheme.type.title2,
                color = QhTheme.colors.ink,
                modifier = Modifier.weight(1f),
            )
            if (value != null) {
                val reduced = LocalReducedMotion.current
                Crossfade(
                    targetState = value,
                    animationSpec = if (reduced) snap() else tween(QhMotion.Short),
                    label = "block-value",
                ) { shown ->
                    Text(
                        text = shown,
                        style = QhTheme.type.callout.tabular(),
                        color = QhTheme.colors.primary,
                        maxLines = 1,
                    )
                }
            }
        }
        content()
    }
}

/**
 * A row of choice chips right inside the settings card (speed, repeat count): no sheet, one tap.
 * The chosen option's [labelOf] also shows in the block header.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun <T> ChipChoiceBlock(
    title: String,
    icon: ImageVector,
    tint: Color,
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsBlock(
        title = title,
        icon = icon,
        tint = tint,
        modifier = modifier,
        value = labelOf(selected),
    ) {
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            options.forEach { option ->
                QhChip(
                    label = labelOf(option),
                    selected = option == selected,
                    onClick = tracked("chip_choice_block_select") { onSelect(option) },
                )
            }
        }
    }
}

/**
 * A row with a stepper on the right. The description sits under the whole header row, so the title
 * keeps room next to the 136dp stepper.
 */
@Composable
internal fun StepperRow(
    title: String,
    description: String?,
    icon: ImageVector,
    tint: Color,
    value: Int,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    canDecrease: Boolean,
    canIncrease: Boolean,
    decreaseLabel: String,
    increaseLabel: String,
    modifier: Modifier = Modifier,
    element: String = "stepper_row",
) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = QhSpacing.card)
            .padding(top = QhSpacing.x2, bottom = QhSpacing.x3),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            QhIconTile(icon, tint = tint)
            Text(
                text = title,
                style = QhTheme.type.title2,
                color = QhTheme.colors.ink,
                modifier = Modifier.weight(1f),
            )
            ValueStepper(
                value = value,
                onDecrease = onDecrease,
                onIncrease = onIncrease,
                canDecrease = canDecrease,
                canIncrease = canIncrease,
                decreaseLabel = decreaseLabel,
                increaseLabel = increaseLabel,
                element = element,
            )
        }
        if (description != null) {
            Text(
                text = description,
                style = QhTheme.type.callout,
                color = QhTheme.colors.inkSecondary,
                modifier = Modifier.padding(start = 32.dp + QhSpacing.x3, end = QhSpacing.x1),
            )
        }
    }
}
