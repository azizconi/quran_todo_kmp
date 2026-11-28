package tj.app.quran_todo.ui.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.components.QhCard
import tj.app.quran_todo.ui.components.QhRowDivider
import tj.app.quran_todo.ui.components.QhSectionHeader
import tj.app.quran_todo.ui.components.QhSheet
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.i18n.TodayCopy
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * "Add a card": the cards that are not on the screen, grouped by goal ([TodayUi.addable]), and a link to "My goals" for the cards of
 * a goal that is off. A tap adds the card at the end and the sheet stays open while something is left to add.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun AddCardSheet(
    groups: List<AddableGroup>,
    copy: TodayCopy,
    onAdd: (TodayCardId) -> Unit,
    onOpenMyGoals: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = QhTheme.colors
    QhSheet(onDismiss = onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Text(copy.addCard, style = QhTheme.type.headline, color = colors.ink)
            Spacer(Modifier.height(QhSpacing.x4))
            if (groups.isEmpty()) {
                Text(copy.addSheetEmpty, style = QhTheme.type.callout, color = colors.inkSecondary)
            }
            groups.forEach { group ->
                QhSectionHeader(title = group.goal?.let { copy.goalName(it) } ?: copy.addGroupAny)
                Spacer(Modifier.height(QhSpacing.x2))
                QhCard(contentPadding = PaddingValues(0.dp)) {
                    group.cards.forEachIndexed { index, card ->
                        if (index > 0) QhRowDivider(startIndent = QhSpacing.x4)
                        val title = copy.cardTitle(card)
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = QhSpacing.minTouch)
                                .pressable(onClick = { onAdd(card) }, haptic = HapticKind.Tick, role = Role.Button)
                                .semantics(mergeDescendants = true) { contentDescription = "${copy.addCard}: $title" }
                                .padding(horizontal = QhSpacing.x4, vertical = QhSpacing.x2),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3),
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(title, style = QhTheme.type.title2, color = colors.ink)
                                Text(copy.cardHint(card), style = QhTheme.type.callout, color = colors.inkSecondary)
                            }
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.primary)
                        }
                    }
                }
                Spacer(Modifier.height(QhSpacing.x4))
            }
            LinkRow(title = copy.addSheetGoalsLink, onClick = {
                onDismiss()
                onOpenMyGoals()
            })
        }
    }
}
