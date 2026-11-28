package tj.app.quran_todo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.CompositionLocalProvider
import kotlinx.coroutines.delay
import tj.app.quran_todo.ui.i18n.rememberStateCopy
import tj.app.quran_todo.ui.states.LoadingGate
import tj.app.quran_todo.ui.states.LoadingPhase
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * A placeholder in the shape of the text of ayahs (phase 5, decision 7): lines that run right to left, each of a different length,
 * a small circle for the number of the ayah at the end of its last line (the left end), on "paper". It shimmers like [Skeleton]
 * (static under reduce motion). Use it through [LoadingGateBox] so it is not shown for a wait shorter than 300 ms.
 *
 * @param lines 3 to 5 lines (clamped).
 */
@Composable
fun AyahSkeleton(modifier: Modifier = Modifier, lines: Int = 4) {
    val count = lines.coerceIn(3, 5)
    // The Arabic text runs right to left whatever the language of the interface is.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier
                .fillMaxWidth()
                .background(QhTheme.colors.readerBg)
                .padding(horizontal = QhSpacing.x4, vertical = QhSpacing.x4)
                .clearAndSetSemantics { },
            verticalArrangement = Arrangement.spacedBy(QhSpacing.x3),
        ) {
            for (index in 0 until count) {
                val last = index == count - 1
                // A group of three lines is one ayah: its last line is shorter and carries the circle with the number.
                val endsAyah = last || index % 3 == 2
                val width = if (endsAyah) 0.55f else LINE_WIDTHS[index % LINE_WIDTHS.size]
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    // Right to left: the line starts at the right edge; the circle follows it, then the free rest of the width.
                    Skeleton(Modifier.weight(width).height(16.dp))
                    if (endsAyah) {
                        Spacer(Modifier.width(QhSpacing.x2))
                        Skeleton(Modifier.size(22.dp), CircleShape)
                    }
                    if (width < 1f) Spacer(Modifier.weight(1f - width))
                }
            }
        }
    }
}

private val LINE_WIDTHS = floatArrayOf(1f, 0.93f, 0.97f, 0.88f, 0.95f)

/** The phase of the rule of waiting for [loading]: nothing under 300 ms, the skeleton, and after 5 s the skeleton with a line. */
@Composable
fun rememberLoadingPhase(loading: Boolean): LoadingPhase {
    var phase by remember { mutableStateOf(LoadingPhase.NOTHING) }
    LaunchedEffect(loading) {
        if (!loading) {
            phase = LoadingPhase.NOTHING
            return@LaunchedEffect
        }
        var elapsed = 0L
        phase = LoadingGate.phase(elapsed)
        while (true) {
            val wait = LoadingGate.nextChangeInMs(elapsed) ?: break
            delay(wait)
            elapsed += wait
            phase = LoadingGate.phase(elapsed)
        }
    }
    return phase
}

/**
 * Shows [content] when [loading] is false; while it is true, follows the rule of waiting ([LoadingGate]): nothing for the first
 * 300 ms (the area stays empty), then [skeleton], and after 5 s the skeleton with the line "Loading..." under it.
 */
@Composable
fun LoadingGateBox(
    loading: Boolean,
    modifier: Modifier = Modifier,
    skeleton: @Composable () -> Unit = { AyahSkeleton() },
    content: @Composable () -> Unit,
) {
    if (!loading) {
        content()
        return
    }
    val phase = rememberLoadingPhase(loading = true)
    val copy = rememberStateCopy()
    Column(modifier.fillMaxWidth()) {
        if (phase != LoadingPhase.NOTHING) skeleton()
        if (phase == LoadingPhase.SKELETON_WITH_LINE) {
            Text(
                text = copy.loadingSlow,
                style = QhTheme.type.callout,
                color = QhTheme.colors.inkSecondary,
                modifier = Modifier.padding(horizontal = QhSpacing.x4, vertical = QhSpacing.x2).semantics { contentDescription = copy.loadingSlow },
            )
        }
    }
}
