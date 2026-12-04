package tj.app.quran_todo.ui.lesson

import tj.app.quran_todo.ui.adaptive.readableWidth
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.platform.LocalDensity
import tj.app.quran_todo.ui.adaptive.LocalWindowLayout
import tj.app.quran_todo.ui.adaptive.widthDp
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.motion.pressable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/** The font scale from which a bar of the lesson wraps to two rows (the main button on top, the quiet actions under it). */
internal const val BarWrapFontScale = 1.3f

/**
 * The one bottom bar of the lesson (UX26-K): a solid surface over the system bar with a hairline above it, and the controls of the
 * step in it. The scroll area above it takes everything else.
 */
@Composable
internal fun LessonBottomBar(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val colors = QhTheme.colors
    val layout = LocalWindowLayout.current
    val hinge = layout.hinge
    if (layout.tabletop && hinge != null) {
        // Tabletop: the screen is bent with the hinge across. The content stays on the top half; the controls take the bottom half
        // (everything from the hinge down), with nothing of them on the fold itself.
        val fromHinge = layout.height - with(LocalDensity.current) { hinge.bounds.top.toDp() }
        Column(
            modifier
                .fillMaxWidth()
                .height(fromHinge)
                .background(colors.surface)
                .navigationBarsPadding(),
        ) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.hairline))
            Spacer(Modifier.height(hinge.widthDp()))
            Column(
                Modifier
                    .weight(1f)
                    .readableWidth()
                    .padding(horizontal = QhSpacing.screen, vertical = QhSpacing.x3),
                verticalArrangement = Arrangement.spacedBy(QhSpacing.x2, Alignment.CenterVertically),
                content = content,
            )
        }
        return
    }
    Column(
        modifier
            .fillMaxWidth()
            .background(colors.surface)
            .navigationBarsPadding()
            .animateContentSize(),
    ) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.hairline))
        Column(
            Modifier
                .readableWidth()
                .padding(horizontal = QhSpacing.screen)
                .padding(top = QhSpacing.x3, bottom = QhSpacing.x3),
            verticalArrangement = Arrangement.spacedBy(QhSpacing.x2),
            content = content,
        )
    }
}

/** A quiet action of a bar: the icon over a short name, at least 56 dp high; the name takes the lines it needs, it is never cut. */
@Composable
internal fun BarAction(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = QhTheme.colors
    val shape = QhTheme.shapes.md
    Column(
        modifier
            .heightIn(min = 56.dp)
            .pressable(onClick = onClick, haptic = HapticKind.Segment, shape = shape, role = Role.Button, onClickLabel = label)
            .clip(shape)
            .background(colors.surfaceMuted)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
        Text(text = label, style = QhTheme.type.label, color = colors.ink, textAlign = TextAlign.Center)
    }
}
