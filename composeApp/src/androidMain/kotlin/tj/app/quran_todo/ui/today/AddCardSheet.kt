package tj.app.quran_todo.ui.today

import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.components.QhSegmentedControl
import tj.app.quran_todo.ui.components.QhSheet
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.i18n.TodayCopy
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/** The order of the library in the sheet (the mockup: Khatm, Ayah of the day, Notes, Review, My surahs, Progress, Listen, then the rest). */
private val LibraryOrder = listOf(
    TodayCardId.KHATM, TodayCardId.DAY_AYAH, TodayCardId.NOTES, TodayCardId.REVIEW, TodayCardId.MY_SURAHS, TodayCardId.PROGRESS,
    TodayCardId.LISTEN, TodayCardId.CONTINUE, TodayCardId.MEANING_FEED, TodayCardId.LESSON, TodayCardId.PLAN,
)

/**
 * "Add a card" (mockup): the segments All / Read / Understand / Memorize, then one row per card with a small preview, the name, the
 * hint and a round "+" (a check for a card that is on the screen already). A tap adds the card at the end; the sheet stays open.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun AddCardSheet(
    shown: List<TodayCardId>,
    goals: Set<Goal>,
    copy: TodayCopy,
    onAdd: (TodayCardId) -> Unit,
    onOpenMyGoals: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = QhTheme.colors
    var segment by rememberSaveable { mutableIntStateOf(0) }
    val segments = listOf<Goal?>(null) + Goal.displayOrder
    val labels = listOf(copy.addAll) + Goal.displayOrder.map { copy.goalName(it) }
    val cards = LibraryOrder.filter { TodayLayout.allowed(it, goals) }.filter { card ->
        val goal = segments[segment]
        goal == null || card.goal == goal
    }
    QhSheet(onDismiss = onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Text(copy.addCard, style = QhTheme.type.title2, color = colors.ink, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Spacer(Modifier.height(QhSpacing.x4))
            QhSegmentedControl(options = labels, selectedIndex = segment, onSelect = { segment = it })
            Spacer(Modifier.height(QhSpacing.x3))
            if (cards.isEmpty()) {
                Text(copy.addSheetEmpty, style = QhTheme.type.callout, color = colors.inkSecondary)
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                cards.forEach { card -> AddCardRow(card, added = card in shown, copy = copy, onAdd = { onAdd(card) }) }
            }
            Spacer(Modifier.height(QhSpacing.x4))
            LinkRow(title = copy.addSheetGoalsLink, onClick = tracked("add_card_sheet_dismiss") {
                onDismiss()
                onOpenMyGoals()
            })
        }
    }
}

@Composable
private fun AddCardRow(card: TodayCardId, added: Boolean, copy: TodayCopy, onAdd: () -> Unit) {
    val colors = QhTheme.colors
    val title = copy.cardTitle(card)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .heightIn(min = 62.dp)
            .padding(start = 10.dp, end = 12.dp, top = 8.dp, bottom = 8.dp)
            .semantics(mergeDescendants = true) { contentDescription = if (added) "$title. ${copy.addAlready}" else "${copy.addCard}: $title" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CardPreview(card)
        Column(Modifier.weight(1f)) {
            Text(title, style = QhTheme.type.callout.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), color = colors.ink)
            Text(
                copy.cardHint(card),
                style = QhTheme.type.label.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal),
                color = colors.inkSecondary,
            )
        }
        if (added) {
            Box(Modifier.size(34.dp).clip(CircleShape).background(colors.primaryContainer), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
            }
        } else {
            // 34dp drawn, 48dp to touch.
            Box(
                Modifier
                    .size(QhSpacing.minTouch)
                    .pressable(onClick = tracked("add_card_row_add", onAdd), haptic = HapticKind.Tick, shape = CircleShape, role = Role.Button),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(34.dp).clip(CircleShape).background(colors.primary), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

/** The small picture of a card (84x46): a few bars and tiles that look like the card, never text. */
@Composable
private fun CardPreview(card: TodayCardId) {
    val colors = QhTheme.colors
    val shape = RoundedCornerShape(12.dp)
    val bar = colors.inkTertiary.copy(alpha = 0.55f)
    val soft = colors.hairline
    Box(
        Modifier
            .size(width = 84.dp, height = 46.dp)
            .clip(shape)
            .background(colors.bg)
            .border(0.5.dp, colors.hairline, shape),
        contentAlignment = Alignment.Center,
    ) {
        when (card) {
            TodayCardId.CONTINUE -> Box(Modifier.size(width = 60.dp, height = 28.dp).clip(RoundedCornerShape(8.dp)).background(colors.primary))
            TodayCardId.KHATM -> Box(Modifier.size(28.dp).border(5.dp, colors.gold, CircleShape))
            TodayCardId.MEANING_FEED, TodayCardId.NOTES -> Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                PreviewBar(56, 5, bar)
                PreviewBar(40, 5, soft)
                PreviewBar(48, 5, soft)
            }
            TodayCardId.DAY_AYAH -> Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.width(60.dp)) {
                PreviewBar(60, 4, colors.ink)
                PreviewBar(44, 4, colors.ink)
                PreviewBar(52, 3, bar)
            }
            TodayCardId.LESSON -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PreviewBar(34, 5, bar)
                Box(Modifier.size(width = 16.dp, height = 10.dp).clip(CircleShape).background(colors.primaryContainer))
            }
            TodayCardId.PLAN -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PreviewBar(40, 5, bar)
                Box(Modifier.size(width = 52.dp, height = 4.dp).clip(CircleShape).background(soft)) {
                    Box(Modifier.size(width = 14.dp, height = 4.dp).background(colors.primary))
                }
            }
            TodayCardId.REVIEW -> PreviewBar(30, 5, soft)
            TodayCardId.MY_SURAHS -> Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.size(width = 16.dp, height = 20.dp).clip(RoundedCornerShape(5.dp)).background(colors.primaryContainer))
                Box(Modifier.size(width = 16.dp, height = 20.dp).clip(RoundedCornerShape(5.dp)).background(colors.primary))
                Box(Modifier.size(width = 16.dp, height = 20.dp).clip(RoundedCornerShape(5.dp)).background(colors.primaryContainer))
            }
            TodayCardId.PROGRESS -> Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.height(26.dp)) {
                listOf(10, 16, 12, 22, 18).forEachIndexed { i, h ->
                    Box(Modifier.size(width = 8.dp, height = h.dp).clip(RoundedCornerShape(3.dp)).background(colors.primary.copy(alpha = if (i % 2 == 0) 0.35f else 0.6f)))
                }
            }
            TodayCardId.LISTEN -> Icon(Icons.Rounded.Headphones, contentDescription = null, tint = colors.primary, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
private fun PreviewBar(width: Int, height: Int, color: Color) {
    Box(Modifier.size(width = width.dp, height = height.dp).clip(CircleShape).background(color))
}
