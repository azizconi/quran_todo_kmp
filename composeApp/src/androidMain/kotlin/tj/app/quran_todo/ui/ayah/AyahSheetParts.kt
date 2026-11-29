package tj.app.quran_todo.ui.ayah

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhIconTile
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.i18n.ReaderCopy
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/** The ribbon of a bookmark (never a star) in a 24 x 24 box: a flat top and a notched tail. */
private fun ribbonPath(width: Float): Path = Path().apply {
    val u = width / 24f
    moveTo(6f * u, 3f * u)
    lineTo(18f * u, 3f * u)
    lineTo(18f * u, 21f * u)
    lineTo(12f * u, 16.5f * u)
    lineTo(6f * u, 21f * u)
    close()
}

/**
 * The bookmark ribbon: an outline that fills from the top as [filled] turns on (motion №21), and empties at once when it turns off.
 * Without a vector animation library in the build, the fill is drawn here; reduced motion swaps the state without the sweep.
 */
@Composable
internal fun BookmarkRibbon(filled: Boolean, tint: Color, modifier: Modifier = Modifier) {
    val reduced = LocalReducedMotion.current
    val fill by animateFloatAsState(
        targetValue = if (filled) 1f else 0f,
        animationSpec = if (reduced || !filled) tween(0) else tween(360, easing = QhMotion.Emphasized),
        label = "bookmark-fill",
    )
    Canvas(modifier.size(26.dp)) {
        val path = ribbonPath(size.width)
        if (fill > 0f) {
            clipRect(bottom = size.height * fill) { drawPath(path, tint) }
        }
        drawPath(path, tint, style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round))
    }
}

/** One of the three round buttons of the sheet: a 56 dp circle with a caption under it. */
@Composable
internal fun RoundAction(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    haptic: HapticKind? = null,
    content: @Composable (tint: Color) -> Unit,
) {
    val colors = QhTheme.colors
    val container = if (active) colors.primary else colors.primaryContainer
    val tint = if (active) colors.onPrimary else colors.onPrimaryContainer
    Column(
        modifier.semantics { contentDescription = label },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(QhSpacing.x2),
    ) {
        Box(
            Modifier
                .size(60.dp)
                .pressable(onClick = onClick, haptic = haptic, shape = CircleShape, role = Role.Button)
                .clip(CircleShape)
                .background(container),
            contentAlignment = Alignment.Center,
        ) { content(tint) }
        Text(
            text = label,
            style = QhTheme.type.label,
            color = colors.ink,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}

/** A row of the sheet: a tile with an icon, the title, an optional line under it and an optional text on the right. */
@Composable
internal fun SheetRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    trailing: String? = null,
) {
    val colors = QhTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .pressable(onClick = onClick, shape = QhTheme.shapes.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3),
    ) {
        QhIconTile(icon)
        Column(Modifier.weight(1f)) {
            Text(title, style = QhTheme.type.title2, color = colors.ink)
            if (detail != null) Text(detail, style = QhTheme.type.callout, color = colors.inkSecondary, maxLines = 2)
        }
        if (trailing != null) Text(trailing, style = QhTheme.type.callout, color = colors.inkSecondary)
    }
}

/** The colours of the tiles of «Листать отсюда» and «Похожие аяты» in the mockup (the other three come from the theme). */
internal val ScrollTileColor = Color(0xFF3F7F9A)
internal val SimilarTileColor = Color(0xFF6B5B95)

/** The white card that holds the rows of the sheet. */
@Composable
internal fun SheetRowsCard(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(QhTheme.shapes.xl)
            .background(QhTheme.colors.surface),
    ) { content() }
}

/** A row of [SheetRowsCard]: a 30 dp coloured tile with a white icon, the title (and a line under it) and a hairline under the row. */
@Composable
internal fun ColorRow(
    icon: ImageVector,
    tile: Color,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    last: Boolean = false,
) {
    val colors = QhTheme.colors
    Box(modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .pressable(onClick = onClick, shape = QhTheme.shapes.md, role = Role.Button)
                .padding(horizontal = QhSpacing.x4, vertical = QhSpacing.x2),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(tile),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = QhTheme.type.body, color = colors.ink)
                if (detail != null) Text(detail, style = QhTheme.type.callout, color = colors.inkSecondary)
            }
        }
        if (!last) {
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(start = 60.dp)
                    .height(1.dp)
                    .background(colors.hairline),
            )
        }
    }
}

/** The round close button at the top right of a sheet. */
@Composable
internal fun SheetCloseButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = QhTheme.colors
    Box(
        modifier
            .size(QhSpacing.minTouch)
            .clip(CircleShape)
            .background(colors.surfaceMuted)
            .pressable(onClick = onClick, shape = CircleShape, role = Role.Button, onClickLabel = label)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.ink, modifier = Modifier.size(20.dp))
    }
}

/** Shows [content] with the cascade of motion №20: fade and a short rise, [delayMillis] after the sheet; reduced motion shows it at once. */
@Composable
internal fun Cascade(delayMillis: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val reduced = LocalReducedMotion.current
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    AnimatedVisibility(
        visible = shown,
        modifier = modifier,
        enter = if (reduced) {
            fadeIn(tween(QhMotion.Short))
        } else {
            fadeIn(tween(QhMotion.Medium, delayMillis, QhMotion.EmphasizedDecelerate)) +
                slideInVertically(tween(QhMotion.Medium, delayMillis, QhMotion.EmphasizedDecelerate)) { it / 4 }
        },
        exit = fadeOut(tween(QhMotion.Short)),
    ) { content() }
}

/**
 * The note field. «Сохранить» stores the note and returns; leaving the page any other way stores a note that was changed,
 * so typed text is never lost.
 */
@Composable
internal fun NoteEditor(
    initial: String,
    copy: ReaderCopy,
    onSave: (String) -> Unit,
    onSavedAndClose: () -> Unit,
) {
    val colors = QhTheme.colors
    var text by remember { mutableStateOf(initial) }
    var saved by remember { mutableStateOf(initial) }
    val dirty = text.trim() != saved.trim()

    val latestText by rememberUpdatedState(text)
    val latestSaved by rememberUpdatedState(saved)
    val latestOnSave by rememberUpdatedState(onSave)
    DisposableEffect(Unit) {
        onDispose {
            if (latestText.trim() != latestSaved.trim()) latestOnSave(latestText)
        }
    }

    BasicTextField(
        value = text,
        onValueChange = { text = it },
        textStyle = QhTheme.type.body.copy(color = colors.ink),
        cursorBrush = SolidColor(colors.primary),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        minLines = 3,
        maxLines = 6,
        decorationBox = { inner ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(QhTheme.shapes.md)
                    .background(colors.surfaceMuted)
                    .padding(QhSpacing.x4),
            ) {
                if (text.isEmpty()) Text(copy.noteHint, style = QhTheme.type.body, color = colors.inkTertiary)
                inner()
            }
        },
    )
    AnimatedVisibility(
        visible = dirty,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
    ) {
        QhButton(
            text = copy.saveNote,
            onClick = {
                onSave(text)
                saved = text
                onSavedAndClose()
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = QhSpacing.x3),
            size = QhButtonSize.M,
        )
    }
}
