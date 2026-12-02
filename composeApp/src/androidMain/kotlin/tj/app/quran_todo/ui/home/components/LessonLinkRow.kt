package tj.app.quran_todo.ui.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import tj.app.quran_todo.ui.components.QhCard
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * A row of the Lesson tab that opens something (UX26-K, like the iOS `LessonLinkRow`): an icon, the name in the user's word, an optional
 * line under it and a chevron. At least 48 dp high; the text wraps at large sizes, it is never cut.
 */
/** Tile colours of the rows of the Memorize list (Memorize.dc.html). */
internal object LessonTile {
    val Green = Color(0xFF0E6B52)
    val Blue = Color(0xFF3F7F9A)
    val Gold = Color(0xFFA97B2C)
    val Red = Color(0xFFB4442E)
}

@Composable
internal fun LessonLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** The solid colour of the 30dp tile (the mockup gives each row its own: green, blue, gold, red). */
    tile: Color = LessonTile.Green,
) {
    val colors = QhTheme.colors
    val description = if (subtitle.isNullOrBlank()) title else "$title. $subtitle"
    QhCard(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { contentDescription = description },
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = QhSpacing.card, vertical = QhSpacing.x3),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = QhSpacing.minTouch),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3),
        ) {
            Box(
                Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(tile),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = QhTheme.type.title2, color = colors.ink)
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, style = QhTheme.type.callout, color = colors.inkSecondary)
                }
            }
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.inkTertiary,
                modifier = Modifier.size(QhSpacing.iconBar),
            )
        }
    }
}
