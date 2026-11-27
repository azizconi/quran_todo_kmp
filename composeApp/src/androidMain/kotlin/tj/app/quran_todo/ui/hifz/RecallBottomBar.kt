package tj.app.quran_todo.ui.hifz

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.lesson.BarWrapFontScale
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.orSnap
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.state.HifzHintMode
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * The controls of the lesson's "Recall", pinned to the bottom of the screen above the system bar (task U6), so the answer is always
 * where the thumb is, whatever the list does:
 *
 * - the ayah being recalled is hidden: the main button "Reveal" (or "Hide more" of the progressive hint) and above it one row of the
 *   quieter actions: "Listen", "Hint";
 * - the ayah is revealed: the line "The answer decides when the passage comes back" and two large answers, "I remember" and "Hard";
 * - every ayah is answered (task U5): the result row (the grade, when the passage comes back, "Change") and the button [nextLabel].
 *
 * The same controls under the ayah (for the reader and the drill) are `RecallControlsHost`.
 *
 * [result] is the grade that is about to be written (null while ayahs are left); [returnDays] says when the passage comes back (null: leave
 * it out). [onChange] the grade sheet, [onNext] writes the grade and goes on; [saving] holds the button.
 */
@Composable
fun RecallBottomBar(
    host: RecallHost,
    session: HifzSession,
    result: RecallResult?,
    returnDays: Int?,
    onChange: () -> Unit,
    nextLabel: String,
    onNext: () -> Unit,
    saving: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = QhTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .background(colors.surface)
            .navigationBarsPadding()
            .animateContentSize(QhMotion.gentle<IntSize>().orSnap()),
    ) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.hairline))
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = QhSpacing.screen)
                .padding(top = QhSpacing.x3, bottom = QhSpacing.x3),
            verticalArrangement = Arrangement.spacedBy(QhSpacing.x2),
        ) {
            when {
                result != null -> ResultBar(host, result, returnDays, onChange, nextLabel, onNext, saving)
                session.revealed -> AnswerBar(host, session)
                else -> RevealBar(host, session)
            }
        }
    }
}

// -- Every ayah answered ------------------------------------------------------------------------------------

@Composable
private fun ResultBar(
    host: RecallHost,
    result: RecallResult,
    returnDays: Int?,
    onChange: () -> Unit,
    nextLabel: String,
    onNext: () -> Unit,
    saving: Boolean,
) {
    val copy = host.copy
    val colors = QhTheme.colors
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(text = copy.result(result.grade), style = QhTheme.type.title2, color = colors.ink)
            if (returnDays != null) {
                Text(text = copy.returns(returnDays), style = QhTheme.type.callout, color = colors.inkSecondary)
            }
        }
        Box(
            Modifier
                .heightIn(min = QhSpacing.minTouch)
                .pressable(onClick = onChange, shape = QhTheme.shapes.full, role = Role.Button, onClickLabel = copy.change)
                .clip(QhTheme.shapes.full)
                .padding(horizontal = QhSpacing.x3),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = copy.change, style = QhTheme.type.label, color = colors.primary)
        }
    }
    QhButton(
        text = nextLabel,
        onClick = onNext,
        modifier = Modifier.fillMaxWidth(),
        loading = saving,
        enabled = !saving,
    )
}

// -- The ayah is revealed -----------------------------------------------------------------------------------

@Composable
private fun AnswerBar(host: RecallHost, session: HifzSession) {
    val copy = host.copy
    val item = session.current ?: return
    if (item.suggestsHard) {
        Text(text = copy.peeked(item.peeks), style = QhTheme.type.label, color = QhTheme.colors.inkSecondary)
    }
    AnswerPills(host = host, item = item, position = session.index, early = false)
}

// -- The ayah is hidden -------------------------------------------------------------------------------------

/**
 * The text is hidden by default; ONE row: "Hint", "Listen" and the prominent "Show". Each "Hint" or "Show" counts as a peek (the shared
 * recall logic). At large font scales the row wraps to two: "Show" on top, the two quiet actions under it. Nothing is timed.
 */
@Composable
private fun RevealBar(host: RecallHost, session: HifzSession) {
    val copy = host.copy
    val listening by host.listening.collectAsState()
    val item = session.current
    val mode = host.hintMode
    val words = item?.let { host.words(it.inSurah) }
    var hintOpen by remember { mutableStateOf(false) }
    val wrapped = LocalDensity.current.fontScale >= BarWrapFontScale

    if (item != null && item.suggestsHard) {
        Text(text = copy.peeked(item.peeks), style = QhTheme.type.label, color = QhTheme.colors.inkSecondary)
    }
    val hint: @Composable (Modifier) -> Unit = { modifier ->
        BarAction(icon = Icons.Rounded.Lightbulb, label = copy.hintTitle, onClick = { hintOpen = true }, modifier = modifier)
    }
    val listen: @Composable (Modifier) -> Unit = { modifier ->
        BarAction(
            icon = if (listening) Icons.Rounded.Pause else Icons.Rounded.Headphones,
            label = if (listening) copy.listenPause else copy.listen,
            onClick = host::toggleListen,
            modifier = modifier,
        )
    }
    val show: @Composable (Modifier) -> Unit = { modifier ->
        QhButton(text = copy.reveal, onClick = host::reveal, modifier = modifier, size = QhButtonSize.L, icon = Icons.Rounded.Visibility)
    }
    if (wrapped) {
        show(Modifier.fillMaxWidth())
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
            hint(Modifier.weight(1f))
            listen(Modifier.weight(1f))
        }
    } else {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2), verticalAlignment = Alignment.CenterVertically) {
            hint(Modifier.width(88.dp))
            listen(Modifier.width(88.dp))
            show(Modifier.weight(1f))
        }
    }
    if (hintOpen) {
        HintSheet(copy = copy, current = mode, ayah = words, onPick = host::setHintMode, onDismiss = { hintOpen = false })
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
        Text(
            text = label,
            style = QhTheme.type.label,
            color = colors.ink,
            textAlign = TextAlign.Center,
        )
    }
}
