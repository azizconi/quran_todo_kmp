@file:OptIn(ExperimentalSharedTransitionApi::class)

package tj.app.quran_todo.ui.home.components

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

/**
 * The mini progress ring in the top bar: memorized ayahs of the Quran. Inside it is the percentage
 * once there is any progress, and a small gold round badge with a soft fill before that (a bare outline
 * read as a brightness icon). Opens the progress screen; the ring flies into the big ring there
 * (`SharedKeys.ProgressRing`). [description] is the spoken label ("Progress: 3%").
 */
@Composable
internal fun ProgressAction(
    progress: Float,
    description: String,
    onClick: () -> Unit,
) {
    val colors = QhTheme.colors
    val percent = progressPercent(progress)
    // Part of the ornament, like the badge numerals: it does not grow with the system font.
    val percentSize = with(LocalDensity.current) { 10.dp.toSp() }
    Box(
        Modifier
            .size(QhSpacing.minTouch)
            .pressable(onClick = onClick, shape = CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        // Back from the progress screen the ring starts at its value (the big one it flies from is full), not from 0.
        val settledAtFirstFrame = rememberSharedSettled()
        val startFull = remember { !settledAtFirstFrame }
        ProgressRing(
            progress = progress,
            startFull = startFull,
            size = 36.dp,
            strokeWidth = 3.5.dp,
            modifier = Modifier
                // Scale, not remeasure: the stroke and the percentage are fixed in dp, so the ring has to grow
                // as a picture (cross-fading with the big ring) instead of being squeezed into smaller bounds.
                .sharedBoundsKey(SharedKeys.ProgressRing, SharedResize.Scale, zIndexInOverlay = 1f)
                .semantics { contentDescription = description },
        ) {
            if (percent > 0) {
                Text(
                    text = "$percent%",
                    style = QhTheme.type.label.tabular(),
                    fontSize = percentSize,
                    fontWeight = FontWeight.Bold,
                    color = colors.ink,
                    maxLines = 1,
                )
            } else {
                RoundMark(
                    size = 15.dp,
                    color = colors.gold,
                    strokeWidth = 1.25.dp,
                    fill = colors.gold.copy(alpha = 0.3f),
                )
            }
        }
    }
}

/** Whole percent for the ring: 0 only when nothing is memorized, otherwise at least 1. */
internal fun progressPercent(progress: Float): Int =
    if (progress <= 0f) 0 else (progress * 100).roundToInt().coerceIn(1, 100)

/**
 * The gear: turns 90 degrees under the finger before the settings open (its eight teeth make the
 * quarter turn look identical to the resting gear, so it lands seamlessly in the settings header).
 * The icon alone is the shared element (`SharedKeys.SettingsIcon`).
 */
@Composable
internal fun SettingsAction(
    label: String,
    onClick: () -> Unit,
) {
    val reduced = LocalReducedMotion.current
    val scope = rememberCoroutineScope()
    var turned by remember { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (turned) 90f else 0f,
        animationSpec = QhMotion.snappy<Float>().orSnap(),
        label = "gear-rotation",
    )
    Box(
        Modifier
            .size(QhSpacing.minTouch)
            .pressable(
                onClick = {
                    if (reduced) {
                        onClick()
                    } else if (!turned) {
                        turned = true
                        scope.launch {
                            delay(GearTurnMillis)
                            onClick()
                            // If the navigation was ignored, let the gear rest again.
                            delay(GearRestMillis)
                            turned = false
                        }
                    }
                },
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Rounded.Settings,
            contentDescription = label,
            tint = QhTheme.colors.ink,
            modifier = Modifier
                .size(QhSpacing.iconBar + 2.dp)
                .sharedElementKey(SharedKeys.SettingsIcon)
                .graphicsLayer { rotationZ = rotation },
        )
    }
}

private const val GearTurnMillis = 110L
private const val GearRestMillis = 700L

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
            onClick = { open = true },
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
                    onClick = {
                        open = false
                        action()
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
    }
}
