package tj.app.quran_todo.ui.reader.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.i18n.AyahActionsCopy
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * The one-time question between the surah header and the first ayah (UX_PLAN U22): "Show the translation under the ayahs?" with
 * "Yes" and "No". An inline line, not a dialog; it folds away once [visible] turns false.
 */
@Composable
fun TranslationOfferLine(
    visible: Boolean,
    copy: AyahActionsCopy,
    onAnswer: (yes: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduced = LocalReducedMotion.current
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = if (reduced) fadeIn(tween(0)) else fadeIn(tween(QhMotion.Short)) + expandVertically(tween(QhMotion.Medium)),
        exit = if (reduced) fadeOut(tween(0)) else fadeOut(tween(QhMotion.Short)) + shrinkVertically(tween(QhMotion.Medium)),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = QhSpacing.screen),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(QhSpacing.x1),
        ) {
            Text(
                text = copy.offerQuestion,
                style = QhTheme.type.callout,
                color = QhTheme.colors.inkSecondary,
                modifier = Modifier.weight(1f),
            )
            QhButton(
                text = copy.yes,
                onClick = { onAnswer(true) },
                variant = QhButtonVariant.Tonal,
                size = QhButtonSize.S,
            )
            QhButton(
                text = copy.no,
                onClick = { onAnswer(false) },
                variant = QhButtonVariant.Ghost,
                size = QhButtonSize.S,
            )
        }
    }
}
