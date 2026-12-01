package tj.app.quran_todo.ui.states

import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SyncProblem
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import tj.app.quran_todo.ui.components.EmptyState
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.i18n.rememberStateCopy
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/** The Material symbol of a [StateSpec.materialSymbol] (the few the catalogue uses). */
private fun materialIcon(name: String?): ImageVector? = when (name) {
    "grid_view" -> Icons.Rounded.GridView
    "wifi_off" -> Icons.Rounded.WifiOff
    "download_done" -> Icons.Rounded.DownloadDone
    "search" -> Icons.Rounded.Search
    "sync_problem" -> Icons.Rounded.SyncProblem
    "download" -> Icons.Rounded.Download
    "error" -> Icons.Rounded.Error
    else -> null
}

/**
 * One state of [screen] in [kind] from [StateCatalog] and [tj.app.quran_todo.ui.i18n.StateCopy]: the drawing (`ink`) or the symbol, the
 * title, the quiet line and the button(s). [onAction] gets the action of the button that was pressed. [title] and [message] override
 * the catalogue's words when a state needs a name in its title (the search query, the tafsir book). Draws nothing when the
 * catalogue has no such state.
 */
@Composable
fun StateView(
    screen: StateScreen,
    kind: StateKind,
    modifier: Modifier = Modifier,
    title: String? = null,
    message: String? = null,
    /** Replaces the label of the button of the catalogue (a screen whose button does something else in a variant of the state). */
    actionLabel: String? = null,
    onAction: (StateAction) -> Unit = {},
) {
    val spec = StateCatalog.spec(screen, kind) ?: return
    val text = rememberStateCopy().text(screen, kind) ?: return
    val symbol = materialIcon(spec.materialSymbol)
    val action = spec.action
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        EmptyState(
            title = title ?: text.title,
            message = message ?: text.message,
            actionLabel = if (action != null) (actionLabel ?: text.action) else null,
            onAction = if (action != null) ({ onAction(action) }) else null,
            ink = spec.ink,
            illustration = if (spec.ink == null && symbol != null) {
                { Icon(symbol, contentDescription = null, tint = QhTheme.colors.inkSecondary, modifier = Modifier.padding(top = QhSpacing.x2)) }
            } else {
                null
            },
        )
        val second = spec.secondaryAction
        val secondLabel = text.secondaryAction
        if (second != null && secondLabel != null) {
            QhButton(
                text = secondLabel,
                onClick = tracked("state_view_action") { onAction(second) },
                variant = QhButtonVariant.Ghost,
                size = QhButtonSize.M,
                maxLines = 2,
            )
        }
    }
}
