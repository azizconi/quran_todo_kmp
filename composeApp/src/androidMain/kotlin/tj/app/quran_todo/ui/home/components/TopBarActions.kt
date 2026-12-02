@file:OptIn(ExperimentalSharedTransitionApi::class)

package tj.app.quran_todo.ui.home.components

import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.components.QhIconButton
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import tj.app.quran_todo.ui.components.RoundMark
import tj.app.quran_todo.ui.components.ProgressRing
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.SharedKeys
import tj.app.quran_todo.ui.motion.SharedResize
import tj.app.quran_todo.ui.motion.orSnap
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.motion.rememberSharedSettled
import tj.app.quran_todo.ui.motion.sharedBoundsKey
import tj.app.quran_todo.ui.motion.sharedElementKey
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme
import tj.app.quran_todo.ui.theme.tabular

/** Whole percent for the ring: 0 only when nothing is memorized, otherwise at least 1. */
internal fun progressPercent(progress: Float): Int =
    if (progress <= 0f) 0 else (progress * 100).roundToInt().coerceIn(1, 100)


/** The labels of the menu «⋯» of the Quran tab: «Закладки», «Заметки», «Загрузки» (stage 3), and the spoken name of the button. */
internal class QuranMoreLabels(val more: String, val bookmarks: String, val notes: String, val downloads: String)

/**
 * The «⋯» of the Quran tab: a menu of the three lists that have no tab of their own. Each item opens its screen; the menu closes first.
 */
@Composable
internal fun QuranMoreMenu(
    labels: QuranMoreLabels,
    onOpenBookmarks: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenDownloads: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val colors = QhTheme.colors
    Box {
        QhIconButton(
            icon = Icons.Rounded.MoreVert,
            contentDescription = labels.more,
            onClick = tracked("quran_more_menu_open") { open = true },
            filled = false,
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            listOf(
                labels.bookmarks to onOpenBookmarks,
                labels.notes to onOpenNotes,
                labels.downloads to onOpenDownloads,
            ).forEach { (label, action) ->
                DropdownMenuItem(
                    text = { Text(label, style = QhTheme.type.body, color = colors.ink) },
                    onClick = tracked("quran_more_menu_open_2") {
                        open = false
                        action()
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
    }
}
