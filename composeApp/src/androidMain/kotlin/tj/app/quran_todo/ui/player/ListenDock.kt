package tj.app.quran_todo.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.home.MiniPlayerUi
import tj.app.quran_todo.ui.i18n.homeCopy
import tj.app.quran_todo.ui.i18n.readerCopy
import tj.app.quran_todo.ui.i18n.rememberReadingCopy
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.navigation.Dest
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * «Слушать с аята N» of the reader and the pages (stage 3), the one listen control of the reading screens.
 *
 * Silent: a glass bar with one labelled action; it always starts from [currentAyah] (the ayah on the reading line) and goes to the end of
 * the surah. While the sound is on: the mini player (the surah, the live ayah, play / pause, next), and a tap on it grows the bar into the
 * sheet of the player in this window (speed, repeat, sleep timer, reciter, «after an ayah read the translation», «open in the reader»).
 *
 * Place it in a `Box` over the whole screen with `Modifier.align(Alignment.BottomCenter)`: it is as tall as the open sheet and sits low
 * by itself. [bottomInset] is the navigation bar under it; the bar floats 12 dp above it.
 */
@Composable
fun ListenDock(
    surah: Int,
    currentAyah: () -> Int,
    onOpenReader: (Dest.Reader) -> Unit,
    modifier: Modifier = Modifier,
    bottomInset: Dp = 0.dp,
) {
    val viewModel = koinViewModel<PlayerViewModel>()
    val mini by viewModel.mini.collectAsStateWithLifecycle()
    val progress = viewModel.progress.collectAsStateWithLifecycle()
    val language = LocalAppLanguage.current
    val reading = rememberReadingCopy(language)
    val home = remember(language) { homeCopy(language) }
    val reader = remember(language) { readerCopy(language) }
    val reduced = LocalReducedMotion.current
    val state = rememberPlayerSheetState()
    val scope = rememberCoroutineScope()

    // Keep drawing the last player while it leaves.
    val held = remember { arrayOfNulls<MiniPlayerUi>(1) }
    mini?.let { held[0] = it }
    val shown = mini ?: held[0]
    LaunchedEffect(mini == null) { if (mini == null) state.collapse() }

    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(
            visible = mini == null,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = if (reduced) fadeIn(tween(QhMotion.Short)) else fadeIn(tween(QhMotion.Short)) + slideInVertically(QhMotion.bounds()) { it / 2 },
            exit = fadeOut(tween(QhMotion.Instant)),
        ) {
            ListenBar(
                label = reading.listenFrom(currentAyah()),
                bottomInset = bottomInset,
                onClick = { viewModel.listenFrom(surah, currentAyah()) },
            )
        }
        AnimatedVisibility(
            visible = mini != null,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = if (reduced) fadeIn(tween(QhMotion.Short)) else slideInVertically(QhMotion.bounds()) { it } + fadeIn(tween(QhMotion.Short)),
            exit = if (reduced) fadeOut(tween(QhMotion.Short)) else slideOutVertically(QhMotion.exit(QhMotion.Medium)) { it } + fadeOut(tween(QhMotion.Short)),
        ) {
            if (shown != null) {
                PlayerSurface(
                    state = state,
                    viewModel = viewModel,
                    bottomInset = bottomInset,
                    onOpenReader = {
                        scope.launch { state.collapse() }
                        viewModel.readerRoute()?.let(onOpenReader)
                    },
                ) { headerModifier ->
                    MiniPlayerBar(
                        player = shown,
                        progress = progress,
                        copy = home,
                        nextLabel = reader.next,
                        onOpen = { scope.launch { state.expand() } },
                        onToggle = viewModel::toggle,
                        onNext = viewModel::next,
                        onStop = viewModel::stop,
                        modifier = headerModifier,
                    )
                }
            }
        }
    }
}

/** The silent state: one glass pill with the labelled action «Слушать с аята N». */
@Composable
private fun ListenBar(label: String, bottomInset: Dp, onClick: () -> Unit) {
    val colors = QhTheme.colors
    val shape = QhTheme.shapes.full
    Row(
        Modifier
            .padding(horizontal = PlayerBarMargin)
            .padding(bottom = bottomInset + PlayerBarMargin)
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .height(56.dp)
            .clip(shape)
            .background(colors.surface.copy(alpha = 0.94f))
            .border(1.dp, colors.hairline, shape)
            .pressable(onClick = onClick, haptic = HapticKind.Tick, shape = shape, onClickLabel = label)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Headphones, contentDescription = null, tint = colors.primary, modifier = Modifier.size(QhSpacing.iconInline))
        Text(
            text = label,
            style = QhTheme.type.title2,
            color = colors.ink,
            maxLines = 1,
            modifier = Modifier.padding(start = QhSpacing.x2),
        )
    }
}
