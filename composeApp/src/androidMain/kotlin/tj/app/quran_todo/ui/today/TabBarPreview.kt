package tj.app.quran_todo.ui.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/** A small picture of the tab bar in its current order; a tab that is switched off shrinks away (motion 9). */
@Composable
internal fun TabBarPreview(
    tabs: TabConfig,
    today: String,
    quran: String,
    settings: String,
    description: String,
) {
    // The picture of the bar is not a control that grows with the text: the real bar does not, so its labels are capped and never cut ("Н").
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = minOf(density.fontScale, MaxPreviewFontScale))) {
        TabBarPreviewRow(tabs, today, quran, settings, description)
    }
}

/** The largest text scale of the preview of the bar. */
private const val MaxPreviewFontScale = 1.2f

@Composable
private fun TabBarPreviewRow(tabs: TabConfig, today: String, quran: String, settings: String, description: String) {
    val colors = QhTheme.colors
    val order = tabs.order()
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = QhSpacing.x4, vertical = QhSpacing.x2)
            .clip(QhTheme.shapes.full)
            .background(colors.surface)
            .border(0.5.dp, colors.hairline, QhTheme.shapes.full)
            .heightIn(min = 62.dp)
            .padding(horizontal = 4.dp)
            .clearAndSetSemantics {
                contentDescription = description + ": " + order.joinToString(", ") {
                    when (it) {
                        TabId.TODAY -> today
                        TabId.QURAN -> quran
                        TabId.SETTINGS -> settings
                    }
                }
            },
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Every tab stays in the tree: a hidden one animates out instead of jumping.
        val all = listOf(TabId.TODAY, TabId.QURAN, TabId.SETTINGS)
        val shown = all.filter { it in order }.sortedBy { order.indexOf(it) }
        (shown + all.filter { it !in order }).forEach { id ->
            val icon: ImageVector = when (id) {
                TabId.TODAY -> Icons.Rounded.Today
                TabId.QURAN -> Icons.AutoMirrored.Rounded.MenuBook
                TabId.SETTINGS -> Icons.Rounded.Settings
            }
            val label = when (id) {
                TabId.TODAY -> today
                TabId.QURAN -> quran
                TabId.SETTINGS -> settings
            }
            AnimatedVisibility(
                visible = id in order,
                enter = expandHorizontally(QhMotion.snappy()) + fadeIn(),
                exit = shrinkHorizontally(QhMotion.snappy()) + fadeOut(),
            ) {
                // The first tab is picked out, as the selected one of the real bar.
                val first = id == order.first()
                Column(
                    Modifier
                        .clip(QhTheme.shapes.full)
                        .background(if (first) colors.primary.copy(alpha = 0.12f) else androidx.compose.ui.graphics.Color.Transparent)
                        .padding(horizontal = QhSpacing.x4, vertical = QhSpacing.x2),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(icon, contentDescription = null, tint = if (first) colors.primary else colors.inkSecondary)
                    Text(label, style = QhTheme.type.overline.copy(letterSpacing = 0.sp), color = if (first) colors.primary else colors.inkSecondary, textAlign = TextAlign.Center, maxLines = 2)
                }
            }
        }
    }
}
