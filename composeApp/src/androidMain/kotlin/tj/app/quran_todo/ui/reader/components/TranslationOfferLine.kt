package tj.app.quran_todo.ui.reader.components

import tj.app.quran_todo.common.analytics.tracked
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
 * The one-time hint between the surah header and the first ayah: where the translation is turned on («Aa»), with one button to dismiss
 * it. An inline line, not a dialog and not a question; it folds away once [visible] turns false.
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
            // A one-time hint, not a question: the translation is a setting of «Aa», and the line only says where it is.
            QhButton(
                text = copy.yes,
                onClick = tracked("translation_offer_line_answer") { onAnswer(false) },
                variant = QhButtonVariant.Ghost,
                size = QhButtonSize.S,
            )
        }
    }
}
