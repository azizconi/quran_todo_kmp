package tj.app.quran_todo.ui.home.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.ui.home.MiniPlayerUi
import tj.app.quran_todo.ui.i18n.HomeCopy
import tj.app.quran_todo.ui.i18n.readerCopy
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.player.MiniPlayerBar
import tj.app.quran_todo.ui.player.PlayerSurface
import tj.app.quran_todo.ui.player.PlayerViewModel
import tj.app.quran_todo.ui.player.rememberPlayerSheetState

/** Height of the floating pill: 64dp, taller when the system font is large so two lines of text fit. */
internal fun miniPlayerHeight(fontScale: Float): Dp = max(64f, 40f * fontScale + 16f).dp

/** Gap between the pill and the screen edges (and the navigation bar). */
internal val MiniPlayerMargin = 12.dp

/** Room kept below the last row of the list, and above the mini player when it is shown. */
private val ListEndSpace = 24.dp

/**
 * Bottom padding of the list: the navigation bar, plus the pill with its margins while the mini
 * player is visible, plus [ListEndSpace]. The last surah can then scroll fully above the pill.
 */
internal fun listBottomPadding(navigationInset: Dp, playerVisible: Boolean, fontScale: Float): Dp =
    navigationInset +
        (if (playerVisible) miniPlayerHeight(fontScale) + MiniPlayerMargin * 2 else 0.dp) +
        ListEndSpace

/** Distance from the screen bottom to the top edge of the mini player pill. */
internal fun miniPlayerTop(navigationInset: Dp, fontScale: Float): Dp =
    navigationInset + MiniPlayerMargin + miniPlayerHeight(fontScale)

/**
 * The floating mini player of the tabs and the mushaf (stage 3): the shared mini player bar of the app ([MiniPlayerBar]: play / pause in a
 * ring, the surah with the live ayah, next, stop). A tap on it grows it into the same sheet of the player as the one of the reader
 * (motion №18, in the window); «open in the reader» of the sheet calls [onOpen]. Slides up with a spring when audio starts, down when it
 * stops.
 *
 * [progress] is read only inside the play button ring. Place the host with [modifier] in a `Box` over the screen (bottom center): it is
 * as tall as the open sheet and sits low by itself. [bottomInset] is the bar below it.
 */
@Composable
internal fun MiniPlayerHost(
    player: MiniPlayerUi?,
    progress: State<Float>,
    copy: HomeCopy,
    onOpen: (MiniPlayerUi) -> Unit,
    onToggle: () -> Unit,
    onStop: () -> Unit,
    bottomInset: Dp,
    modifier: Modifier = Modifier,
) {
    // Keep drawing the last player while it slides out.
    val held = remember { arrayOfNulls<MiniPlayerUi>(1) }
    if (player != null) held[0] = player
    val shown = player ?: held[0]
    val reduced = LocalReducedMotion.current
    val viewModel = koinViewModel<PlayerViewModel>()
    val state = rememberPlayerSheetState()
    val scope = rememberCoroutineScope()
    val language = LocalAppLanguage.current
    val reader = remember(language) { readerCopy(language) }
    LaunchedEffect(player == null) { if (player == null) state.collapse() }
    AnimatedVisibility(
        visible = player != null,
        modifier = modifier,
        enter = if (reduced) {
            fadeIn(tween(QhMotion.Short))
        } else {
            slideInVertically(QhMotion.bounds()) { it } + fadeIn(tween(QhMotion.Short))
        },
        exit = if (reduced) {
            fadeOut(tween(QhMotion.Short))
        } else {
            slideOutVertically(QhMotion.exit(QhMotion.Medium)) { it } + fadeOut(tween(QhMotion.Short))
        },
    ) {
        if (shown != null) {
            PlayerSurface(
                state = state,
                viewModel = viewModel,
                bottomInset = bottomInset,
                onOpenReader = {
                    scope.launch { state.collapse() }
                    onOpen(shown)
                },
            ) { headerModifier ->
                MiniPlayerBar(
                    player = shown,
                    progress = progress,
                    copy = copy,
                    nextLabel = reader.next,
                    onOpen = { scope.launch { state.expand() } },
                    onToggle = onToggle,
                    onNext = viewModel::next,
                    onStop = onStop,
                    modifier = headerModifier,
                    swipeStopEnabled = { state.progress < 0.01f },
                )
            }
        }
    }
}
