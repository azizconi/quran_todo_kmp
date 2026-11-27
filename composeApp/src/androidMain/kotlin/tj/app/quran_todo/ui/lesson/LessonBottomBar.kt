package tj.app.quran_todo.ui.lesson

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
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
                .fillMaxWidth()
                .padding(horizontal = QhSpacing.screen)
                .padding(top = QhSpacing.x3, bottom = QhSpacing.x3),
            verticalArrangement = Arrangement.spacedBy(QhSpacing.x2),
            content = content,
        )
    }
}
