package tj.app.quran_todo.ui.feed

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Canvas
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.i18n.FeedCopy
import tj.app.quran_todo.ui.i18n.ReadingCopy
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/** A glass surface: the page colour a little see-through with a hairline, so the text under it stays a hint. */
@androidx.compose.runtime.Composable
internal fun Modifier.scrollGlass(shape: Shape): Modifier {
    val colors = QhTheme.colors
    return this
        .clip(shape)
        .background(colors.surface.copy(alpha = 0.92f))
        .border(1.dp, colors.hairline, shape)
}

/** The row at the top: close, the pill «Аль-Бакара · 255 ▾» that opens the picker, and «⋯». */
@Composable
internal fun ScrollTopBar(
    surahName: String,
    ayah: Int,
    copy: FeedCopy,
    reading: ReadingCopy,
    menuOpen: Boolean,
    showArabic: Boolean,
    textSize: Int,
    onClose: () -> Unit,
    onPick: () -> Unit,
    onMenu: (Boolean) -> Unit,
    onToggleArabic: () -> Unit,
    onSmaller: () -> Unit,
    onBigger: () -> Unit,
    onOpenInReader: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = QhTheme.colors
    Row(modifier.fillMaxWidth().padding(horizontal = QhSpacing.x2, vertical = QhSpacing.x2), verticalAlignment = Alignment.CenterVertically) {
        GlassIconButton(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, copy.backToQuran, onClose)
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Row(
                Modifier
                    .widthIn(max = 280.dp)
                    .scrollGlass(QhTheme.shapes.full)
                    .pressable(onClick = onPick, shape = QhTheme.shapes.full, onClickLabel = copy.choosePlace)
                    .heightIn(min = QhSpacing.minTouch)
                    .padding(start = QhSpacing.x4, end = QhSpacing.x2),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(Modifier.weight(1f, fill = false), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "$surahName · ",
                        style = QhTheme.type.title2,
                        color = colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    // The number rolls in the pill (mockup MotionScroll): the new one comes from below, the old one leaves upwards.
                    val reduced = LocalReducedMotion.current
                    AnimatedContent(
                        targetState = ayah,
                        transitionSpec = {
                            if (reduced) {
                                fadeIn(tween(QhMotion.Short)) togetherWith fadeOut(tween(QhMotion.Short))
                            } else {
                                val up = targetState > initialState
                                (slideInVertically(QhMotion.snappy()) { if (up) it else -it } + fadeIn(tween(QhMotion.Short))) togetherWith
                                    (slideOutVertically(QhMotion.snappy()) { if (up) -it else it } + fadeOut(tween(QhMotion.Short)))
                            }
                        },
                        label = "pill-ayah",
                    ) { number ->
                        Text(text = number.toString(), style = QhTheme.type.title2, color = colors.ink, maxLines = 1)
                    }
                }
                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = colors.inkSecondary, modifier = Modifier.size(24.dp))
            }
        }
        Box {
            GlassIconButton(Icons.Rounded.MoreVert, copy.menu, onClick = { onMenu(true) })
            DropdownMenu(expanded = menuOpen, onDismissRequest = { onMenu(false) }) {
                DropdownMenuItem(
                    text = { Text(reading.scrollArabic, style = QhTheme.type.body) },
                    onClick = onToggleArabic,
                    trailingIcon = { if (showArabic) Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.primary) },
                )
                // «Размер текста»: the size of the translation, stepped here (the same setting as in «Текст и оформление»).
                DropdownMenuItem(
                    text = { Text("${reading.scrollTextSize} · $textSize", style = QhTheme.type.body) },
                    onClick = {},
                    trailingIcon = {
                        Row {
                            StepButton(Icons.Rounded.Remove, "${reading.scrollTextSize} −", onSmaller)
                            StepButton(Icons.Rounded.Add, "${reading.scrollTextSize} +", onBigger)
                        }
                    },
                )
                DropdownMenuItem(
                    text = { Text(reading.openInReader, style = QhTheme.type.body) },
                    onClick = {
                        onMenu(false)
                        onOpenInReader()
                    },
                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = colors.inkSecondary) },
                )
            }
        }
    }
}

@Composable
private fun StepButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(QhSpacing.minTouch)
            .pressable(onClick = onClick, haptic = HapticKind.Step, shape = CircleShape, onClickLabel = label)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = QhTheme.colors.ink, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun GlassIconButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(QhSpacing.minTouch)
            .scrollGlass(CircleShape)
            .pressable(onClick = onClick, shape = CircleShape, onClickLabel = label)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = QhTheme.colors.ink, modifier = Modifier.size(QhSpacing.iconBar))
    }
}

/** The bar at the bottom: «Слушать», «Сохранить», «Поделиться», each with its name. */
@Composable
internal fun ScrollBottomBar(
    listening: Boolean,
    bookmarked: Boolean,
    enabled: Boolean,
    listenLabel: String,
    stopLabel: String,
    reading: ReadingCopy,
    saveLabel: String,
    savedLabel: String,
    bookmarkedLabel: String,
    onListen: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .scrollGlass(QhTheme.shapes.xl)
            .padding(horizontal = QhSpacing.x1),
    ) {
        BarButton(
            icon = if (listening) Icons.Rounded.Pause else Icons.Rounded.Headphones,
            label = if (listening) stopLabel else listenLabel,
            enabled = enabled,
            active = listening,
            haptic = HapticKind.Tick,
            onClick = onListen,
            modifier = Modifier.weight(1f),
        )
        BarButton(
            icon = if (bookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
            label = if (bookmarked) savedLabel else saveLabel,
            enabled = enabled,
            active = bookmarked,
            haptic = null,
            onClick = onSave,
            modifier = Modifier.weight(1f),
            state = if (bookmarked) bookmarkedLabel else null,
        )
        BarButton(
            icon = Icons.Rounded.Share,
            label = reading.scrollShare,
            enabled = enabled,
            active = false,
            haptic = null,
            onClick = onShare,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun BarButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    active: Boolean,
    haptic: HapticKind?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    state: String? = null,
) {
    val colors = QhTheme.colors
    val tint = when {
        !enabled -> colors.inkTertiary
        active -> colors.primary
        else -> colors.inkSecondary
    }
    Column(
        modifier
            .heightIn(min = 60.dp)
            .pressable(onClick = onClick, haptic = haptic, enabled = enabled, shape = QhTheme.shapes.lg)
            .padding(horizontal = QhSpacing.x1, vertical = QhSpacing.x2)
            .semantics(mergeDescendants = true) { if (state != null) stateDescription = state },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
        Text(text = label, style = QhTheme.type.label, color = tint, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * The thin scale of the surah at the right edge: the part that is read is filled; a tap shows «Аят 255 из 286 · джуз 3» for a moment.
 * The whole line is one button for TalkBack, which reads the same words.
 */
@Composable
internal fun SurahScale(
    fraction: Float,
    description: String,
    modifier: Modifier = Modifier,
) {
    val colors = QhTheme.colors
    val reduced = LocalReducedMotion.current
    var tooltip by remember { mutableStateOf(false) }
    LaunchedEffect(tooltip) {
        if (tooltip) {
            delay(2_400)
            tooltip = false
        }
    }
    val shown by animateFloatAsState(fraction.coerceIn(0f, 1f), if (reduced) tween(0) else QhMotion.gentle(), label = "scale")
    val track = colors.hairline
    val fill = colors.primary
    Box(modifier.fillMaxHeight(0.5f), contentAlignment = Alignment.CenterEnd) {
        AnimatedVisibility(
            visible = tooltip,
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 36.dp),
            enter = if (reduced) fadeIn(tween(QhMotion.Short)) else fadeIn(tween(QhMotion.Short)) + scaleIn(QhMotion.snappy(), initialScale = 0.9f),
            exit = fadeOut(tween(QhMotion.Short)) + if (reduced) fadeOut() else scaleOut(targetScale = 0.9f),
        ) {
            Text(
                text = description,
                style = QhTheme.type.label,
                color = colors.ink,
                modifier = Modifier
                    .scrollGlass(QhTheme.shapes.full)
                    .padding(horizontal = QhSpacing.x3, vertical = QhSpacing.x2),
            )
        }
        Box(
            Modifier
                .fillMaxHeight()
                .width(QhSpacing.minTouch)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClickLabel = description,
                ) { tooltip = !tooltip }
                .semantics { contentDescription = description },
            contentAlignment = Alignment.CenterEnd,
        ) {
            Canvas(Modifier.fillMaxHeight().width(12.dp)) {
                val line = 3.dp.toPx()
                val x = size.width - line - 4.dp.toPx()
                drawRoundRect(track, Offset(x, 0f), Size(line, size.height), CornerRadius(line / 2f))
                val filled = size.height * shown
                if (filled > 0f) drawRoundRect(fill, Offset(x, 0f), Size(line, filled), CornerRadius(line / 2f))
                // The thumb says where the person is on the line.
                drawCircle(fill, radius = 4.5.dp.toPx(), center = Offset(x + line / 2f, filled.coerceIn(4.5.dp.toPx(), size.height - 4.5.dp.toPx())))
            }
        }
    }
}

/**
 * The preview that a long press opens: the card that «Поделиться» would send, in this window, with the button to send it. A tap outside
 * closes it.
 */
@Composable
internal fun SharePreview(
    ayah: FeedAyah,
    shareLabel: String,
    closeLabel: String,
    showArabic: Boolean,
    onShare: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = QhTheme.colors
    Box(
        modifier
            .fillMaxSize()
            .background(colors.scrim)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClickLabel = closeLabel, onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .padding(horizontal = QhSpacing.x6)
                .widthIn(max = 420.dp)
                .heightIn(max = 600.dp)
                .clip(QhTheme.shapes.xl)
                .background(colors.surface)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
                .padding(QhSpacing.x5),
            verticalArrangement = Arrangement.spacedBy(QhSpacing.x3),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // The whole text, never cut: a long ayah scrolls inside the card.
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(androidx.compose.foundation.rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(QhSpacing.x3),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (showArabic) {
                    Text(
                        text = tj.app.quran_todo.ui.quran.displayQuranText(ayah.arabic),
                        style = QhTheme.type.quranBody(tj.app.quran_todo.common.utils.getQuranFontFamily(), androidx.compose.ui.unit.TextUnit(22f, androidx.compose.ui.unit.TextUnitType.Sp)),
                        color = colors.ink,
                        textAlign = TextAlign.Center,
                    )
                }
                ayah.translation?.let {
                    Text(text = it, style = QhTheme.type.body, color = colors.ink, textAlign = TextAlign.Center)
                }
                Text(text = "${ayah.surahName} · ${ayah.reference}", style = QhTheme.type.label, color = colors.inkSecondary)
            }
            tj.app.quran_todo.ui.components.QhButton(
                text = shareLabel,
                onClick = onShare,
                modifier = Modifier.fillMaxWidth(),
                size = tj.app.quran_todo.ui.components.QhButtonSize.M,
                icon = Icons.Rounded.Share,
            )
        }
    }
}
