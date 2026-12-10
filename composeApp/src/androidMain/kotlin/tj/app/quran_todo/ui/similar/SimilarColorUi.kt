package tj.app.quran_todo.ui.similar

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.koin.compose.koinInject
import tj.app.quran_todo.common.analytics.tracked
import tj.app.quran_todo.common.analytics.trackedValue
import tj.app.quran_todo.common.mushaf.AyahKey
import tj.app.quran_todo.common.similar.AyahColor
import tj.app.quran_todo.common.similar.PageColoring
import tj.app.quran_todo.common.similar.SimilarMarksMode
import tj.app.quran_todo.common.similar.SimilarPalette
import tj.app.quran_todo.common.similar.similarWords
import tj.app.quran_todo.ui.components.QhRowDivider
import tj.app.quran_todo.ui.components.QhSegmentedControl
import tj.app.quran_todo.ui.components.QhSwitchRow
import tj.app.quran_todo.ui.i18n.rememberSimilarCopy
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

// M5 (section 14 of `MUTASHABIHAT_ALGORITHM.md`): the mode "Color" of the similar ayahs. The colours come from `SimilarPalette`.

/** The ink, the fill and the digit of a group colour for one theme. */
@Immutable
internal class GroupColors(val ink: Color, val fill: Color, val badgeText: Color)

internal fun groupColors(colorIndex: Int, dark: Boolean): GroupColors {
    val c = SimilarPalette.colorOf(colorIndex)
    return GroupColors(Color(c.ink(dark)), Color(c.fill(dark)), Color(c.badgeText(dark)))
}

/** The words of an ayah to tint in the list reader: char ranges in the text as drawn, the ink and the fill of the group. */
@Immutable
class SimilarTint(val ranges: List<IntRange>, val ink: Color, val fill: Color)

/** This text with the tint of the differing words; the spans of the tajweed (if any) stay, the tint goes over them. */
internal fun AnnotatedString.withSimilarTint(tint: SimilarTint?): AnnotatedString {
    if (tint == null || tint.ranges.isEmpty()) return this
    val source = this
    return buildAnnotatedString {
        append(source)
        for (range in tint.ranges) {
            val start = range.first.coerceIn(0, source.length)
            val end = (range.last + 1).coerceIn(start, source.length)
            if (end > start) addStyle(SpanStyle(color = tint.ink, background = tint.fill), start, end)
        }
    }
}

/** The char ranges of the differing words of [color] in [arabic] (the same mapping as the sheet of similar ayahs). */
internal fun similarTintOf(arabic: String, color: AyahColor, colors: GroupColors): SimilarTint? {
    if (color.differingWords.isEmpty()) return null
    val words = similarWords(arabic).ranges
    val ranges = color.differingWords.flatMap { range -> range.mapNotNull { words.getOrNull(it) } }
    return if (ranges.isEmpty()) null else SimilarTint(ranges, colors.ink, colors.fill)
}

/** The places of a group as the app writes them elsewhere ("2:144, 2:150"), the first three. */
internal fun placesText(others: List<AyahKey>): String =
    others.take(3).joinToString(", ") { "${it.surah}:${it.ayah}" } + if (others.size > 3) " …" else ""

/** The round badge with the number of a group: the ink circle, the digit in the badge colour. */
@Composable
internal fun SimilarGroupBadge(number: Int, colors: GroupColors, modifier: Modifier = Modifier, size: Dp = 22.dp) {
    Box(
        modifier
            .size(size)
            .background(colors.ink, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = number.toString(),
            style = QhTheme.type.label.copy(fontSize = 12.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold),
            color = colors.badgeText,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Under a coloured ayah of the list reader: the button "[badge] Similar to 2:144, 2:150 >" in the colour of its group. A tap opens
 * the sheet of similar ayahs.
 */
@Composable
internal fun SimilarColorChip(key: AyahKey, color: AyahColor, modifier: Modifier = Modifier) {
    val store = koinInject<SimilarColorStore>()
    val copy = rememberSimilarCopy()
    val colors = groupColors(color.colorIndex, QhTheme.colors.isDark)
    val label = copy.colorChip(placesText(color.others))
    val description = copy.a11yAyah(key.ayah, color.number) + ". " + label
    Row(
        modifier
            .heightIn(min = QhSpacing.minTouch)
            .pressable(onClick = tracked("similar_color_chip_open") { store.openFromColor(key, ColorSource.Chip) }, shape = QhTheme.shapes.full, role = Role.Button)
            .semantics { contentDescription = description }
            .padding(vertical = QhSpacing.x1),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier
                .background(colors.fill, CircleShape)
                .padding(start = 4.dp, end = QhSpacing.x3, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2),
        ) {
            SimilarGroupBadge(color.number, colors)
            Text(text = "$label ›", style = QhTheme.type.label, color = colors.ink, maxLines = 1)
        }
    }
}

/**
 * The strip of the groups of a mushaf page at the foot: a title and one chip per group, "[badge] 146" or "[badge] 149 · 150", in a row
 * that scrolls sideways. A tap on a chip opens the sheet of the first ayah of the group.
 */
@Composable
internal fun SimilarLegendStrip(coloring: PageColoring, easyOnly: Boolean, modifier: Modifier = Modifier) {
    if (coloring.isEmpty) return
    val store = koinInject<SimilarColorStore>()
    val copy = rememberSimilarCopy()
    val dark = QhTheme.colors.isDark
    Row(
        modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = QhSpacing.screen),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2),
    ) {
        Text(text = copy.colorLegend(easyOnly), style = QhTheme.type.label, color = QhTheme.colors.inkSecondary, maxLines = 1)
        for (group in coloring.groups) {
            val colors = groupColors(group.colorIndex, dark)
            val numbers = group.ayahsOnPage.joinToString(" · ") { it.ayah.toString() }
            val first = group.ayahsOnPage.first()
            val description = copy.a11yGroup(group.number) + ": " + numbers
            Row(
                Modifier
                    .heightIn(min = LegendChipHeight)
                    .pressable(onClick = tracked("similar_color_strip_open") { store.openFromColor(first, ColorSource.Strip) }, shape = QhTheme.shapes.full, role = Role.Button)
                    .semantics { contentDescription = description }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    Modifier
                        .background(colors.fill, CircleShape)
                        .padding(start = 4.dp, end = QhSpacing.x3, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2),
                ) {
                    SimilarGroupBadge(group.number, colors)
                    Text(text = numbers, style = QhTheme.type.label, color = colors.ink, maxLines = 1)
                }
            }
        }
    }
}

/** The height of a chip of the strip, and the room the page leaves for the strip at its foot. */
internal val LegendChipHeight = 44.dp

/** "Similar verse marks" in the sheet "Aa": Off / Marks / Color with the hint under it, and "easy to mix up only" when it is Color. */
@Composable
fun SimilarMarksModeControl() {
    val store = koinInject<SimilarColorStore>()
    val copy = rememberSimilarCopy()
    val mode by store.mode.collectAsState()
    val easyOnly by store.easyOnly.collectAsState()
    val modes = remember { SimilarMarksMode.entries.toList() }
    val labels = modes.map { copy.modeLabel(it) }
    Column {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = QhSpacing.card, vertical = QhSpacing.x3),
            verticalArrangement = Arrangement.spacedBy(QhSpacing.x2),
        ) {
            Text(text = copy.switchTitle, style = QhTheme.type.body, color = QhTheme.colors.ink)
            QhSegmentedControl(
                options = labels,
                selectedIndex = modes.indexOf(mode),
                onSelect = trackedValue("similar_marks_mode_set") { index: Int -> store.setMode(modes[index]) },
            )
            Text(text = copy.modeHint(mode), style = QhTheme.type.callout, color = QhTheme.colors.inkSecondary)
        }
        if (mode == SimilarMarksMode.Color) {
            QhRowDivider(startIndent = QhSpacing.card)
            QhSwitchRow(
                title = copy.easyOnlyTitle,
                checked = easyOnly,
                onCheckedChange = trackedValue("similar_color_easy_only_set", store::setEasyOnly),
                description = copy.easyOnlyHint,
            )
        }
    }
}
