package tj.app.quran_todo.ui.today

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/** The colour of the tile of a collapsed row of the edit mode (mockup): solid green for "Continue", gold for "Khatm", soft green for the rest. */
internal enum class TileAccent { Soft, Solid, Gold }

/**
 * One collapsed row of the edit mode (mockup): at least 58dp, a 36dp tile with the icon, the name and a caption. The handle and the
 * "−" badge are drawn by the frame that owns the drag. The end is left free for the 48dp handle.
 */
@Composable
internal fun EditRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: TileAccent,
    modifier: Modifier = Modifier,
) {
    val colors = QhTheme.colors
    val (tileBg, tileFg) = when (accent) {
        TileAccent.Soft -> colors.primaryContainer to colors.primary
        TileAccent.Solid -> colors.primary to colors.onPrimary
        TileAccent.Gold -> (if (colors.isDark) colors.surfaceMuted else Color(0xFFF6EEDD)) to (if (colors.isDark) colors.gold else Color(0xFF7A5A1E))
    }
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(colors.surface)
            .padding(start = 18.dp, end = QhSpacing.minTouch + 2.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(tileBg), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = tileFg, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = QhTheme.type.callout.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), color = colors.ink)
            Text(
                subtitle,
                style = QhTheme.type.label.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal),
                color = colors.inkSecondary,
            )
        }
    }
}

/** The round glass button at the top left of the edit mode ("+": add a card). 44dp drawn, 48dp to touch. */
@Composable
internal fun GlassRoundButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    val colors = QhTheme.colors
    Box(
        Modifier
            .padding(start = 12.dp)
            .size(QhSpacing.minTouch)
            .pressable(onClick = onClick, shape = CircleShape)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(colors.surface.copy(alpha = 0.85f))
                .border(0.5.dp, colors.hairline, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = colors.ink, modifier = Modifier.size(22.dp))
        }
    }
}

/** Adjacent "Khatm" and "My plan" stand together as one pair; every other card is a group of one. */
internal fun pairedGroups(cards: List<TodayCardId>): List<List<TodayCardId>> {
    val result = mutableListOf<List<TodayCardId>>()
    var i = 0
    while (i < cards.size) {
        val a = cards[i]
        val b = cards.getOrNull(i + 1)
        val pair = b != null && ((a == TodayCardId.KHATM && b == TodayCardId.PLAN) || (a == TodayCardId.PLAN && b == TodayCardId.KHATM))
        if (pair && b != null) {
            result.add(listOf(a, b))
            i += 2
        } else {
            result.add(listOf(a))
            i += 1
        }
    }
    return result
}

/**
 * A wide window upright: the cards that are big stay alone ("Continue", the lesson, the ayah of the day and the meanings); every
 * other (small) card joins the next small one in a pair of half-width cards.
 */
internal fun wideGroups(cards: List<TodayCardId>): List<List<TodayCardId>> {
    val big = setOf(TodayCardId.CONTINUE, TodayCardId.LESSON, TodayCardId.DAY_AYAH, TodayCardId.MEANING_FEED)
    val result = mutableListOf<List<TodayCardId>>()
    var i = 0
    while (i < cards.size) {
        val a = cards[i]
        val b = cards.getOrNull(i + 1)
        if (a !in big && b != null && b !in big) {
            result.add(listOf(a, b))
            i += 2
        } else {
            result.add(listOf(a))
            i += 1
        }
    }
    return result
}

/** The caption of a collapsed row of the edit mode: the place, the lesson line or the hint of the card. */
internal fun editCaption(id: TodayCardId, ui: TodayUi, home: tj.app.quran_todo.ui.home.HomeUi, copy: tj.app.quran_todo.ui.i18n.TodayCopy): String = when (id) {
    TodayCardId.CONTINUE -> home.continueItem?.let { if (it.isFresh) it.name else "${it.name} · ${it.surah}:${it.ayah}" } ?: copy.cardHint(id)
    TodayCardId.LESSON -> home.lesson?.takeIf { it.isCompact() }?.let { card ->
        val line = card.lines.firstOrNull { it.kind == tj.app.quran_todo.ui.home.LessonLineKind.New } ?: card.lines.first()
        val place = if (line.startAyah == line.endAyah) "${line.surahName} ${line.startAyah}" else "${line.surahName} ${line.startAyah}–${line.endAyah}"
        copy.lessonLine(place, card.minutes)
    } ?: copy.cardHint(id)
    TodayCardId.MEANING_FEED -> copy.meaningToday(ui.goals.ayahs)
    else -> copy.cardHint(id)
}
