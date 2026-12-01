package tj.app.quran_todo.ui.feed

import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.animation.AnimatedContent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Rect
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.IntOffset
import androidx.compose.runtime.rememberUpdatedState
import kotlin.math.roundToInt
import tj.app.quran_todo.ui.reader.SurahScrubber
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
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

/** The row at the top: close, the pill «Аль-Бакара · 2:255 ▾» (name, surah number, ayah) that opens the picker, and «⋯». */
@Composable
internal fun ScrollTopBar(
    surahName: String,
    surah: Int,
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
        GlassIconButton(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, copy.backToQuran, tracked("scroll_close", onClose))
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Row(
                Modifier
                    .widthIn(max = 280.dp)
                    .scrollGlass(QhTheme.shapes.full)
                    .pressable(onClick = tracked("scroll_top_bar_pick", onPick), shape = QhTheme.shapes.full, onClickLabel = copy.choosePlace)
                    .heightIn(min = QhSpacing.minTouch)
                    .padding(start = QhSpacing.x4, end = QhSpacing.x2),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(Modifier.weight(1f, fill = false), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "$surahName · $surah:",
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
            GlassIconButton(Icons.Rounded.MoreVert, copy.menu, onClick = tracked("scroll_top_bar_menu") { onMenu(true) })
            DropdownMenu(expanded = menuOpen, onDismissRequest = { onMenu(false) }) {
                DropdownMenuItem(
                    text = { Text(reading.scrollArabic, style = QhTheme.type.body) },
                    onClick = tracked("scroll_top_bar_toggle_arabic", onToggleArabic),
                    trailingIcon = { if (showArabic) Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.primary) },
                )
                // «Размер текста»: the size of the translation, stepped here (the same setting as in «Текст и оформление»).
                DropdownMenuItem(
                    text = { Text("${reading.scrollTextSize} · $textSize", style = QhTheme.type.body) },
                    onClick = {},
                    trailingIcon = {
                        Row {
                            StepButton(Icons.Rounded.Remove, "${reading.scrollTextSize} −", tracked("scroll_text_smaller", onSmaller))
                            StepButton(Icons.Rounded.Add, "${reading.scrollTextSize} +", tracked("scroll_text_bigger", onBigger))
                        }
                    },
                )
                DropdownMenuItem(
                    text = { Text(reading.openInReader, style = QhTheme.type.body) },
                    onClick = tracked("scroll_top_bar_menu_2") {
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

/**
 * The three actions in a row at the bottom, centred (owner 2026-12-01: the column on the right made the text too narrow): round glass
 * buttons of 48 dp with 20 dp between them, icons only (the icons say it). The names «Слушать», «Сохранить», «Поделиться» are what TalkBack reads (and the click label). The text of the page
 * keeps [SideInset] free on both sides; the row is narrow (184 dp) and never meets the scale at the right edge.
 */
@Composable
internal fun ScrollActionRow(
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
        modifier,
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ActionItem(
            icon = if (listening) Icons.Rounded.Pause else Icons.Rounded.Headphones,
            label = if (listening) stopLabel else listenLabel,
            enabled = enabled,
            active = listening,
            haptic = HapticKind.Tick,
            onClick = tracked("scroll_action_row_listen", onListen),
        )
        ActionItem(
            icon = if (bookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
            label = if (bookmarked) savedLabel else saveLabel,
            enabled = enabled,
            active = bookmarked,
            haptic = null,
            onClick = tracked("scroll_action_row_save", onSave),
            state = if (bookmarked) bookmarkedLabel else null,
        )
        ActionItem(
            icon = Icons.Rounded.Share,
            label = reading.scrollShare,
            enabled = enabled,
            active = false,
            haptic = null,
            onClick = tracked("scroll_action_row_share", onShare),
        )
    }
}

@Composable
private fun ActionItem(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    active: Boolean,
    haptic: HapticKind?,
    onClick: () -> Unit,
    state: String? = null,
) {
    val colors = QhTheme.colors
    val tint = when {
        !enabled -> colors.inkTertiary
        active -> colors.primary
        else -> colors.ink
    }
    Column(
        Modifier.semantics(mergeDescendants = true) {
            contentDescription = label
            if (state != null) stateDescription = state
        },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Box(
            Modifier
                .size(ActionButtonSize)
                .scrollGlass(CircleShape)
                .pressable(onClick = onClick, haptic = haptic, enabled = enabled, shape = CircleShape, onClickLabel = label),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
        }
    }
}

/** The size of an action button; the page keeps this much (plus a gap) free at the bottom for the row. */
internal val ActionButtonSize = 48.dp

/**
 * The scale of the surah at the right edge, a scrubber (owner 2026-12-01: it was hard to grab and it jumped). A thin line with the part
 * read filled and a pill handle on it. The grab zone is [ScaleGrab] wide (the touch minimum), the line stays at the edge; the strip is
 * clear of the row of buttons, which is centred. Around the handle the system Back swipe of the right edge is switched off, so
 * a drag is not taken for Back.
 *
 * Moves: while the pages are swiped the handle slides with the finger ([drift] is how far the pager is from the page of [ayah], in pages),
 * no spring after the page settles. Dragging the handle shows a bubble «2:255» and ticks per ayah; on release the pager jumps and the
 * handle stays where it was let go until the page arrives (no going back first). A new surah fades the line in afresh.
 * A tap shows «Аят 255 из 286 · джуз 3» for a moment. For TalkBack the line is adjustable: one ayah up or down.
 */
@Composable
internal fun SurahScale(
    surah: Int,
    ayah: Int,
    total: Int,
    description: String,
    drift: () -> Float,
    onScrubTick: () -> Unit,
    onScrubStart: () -> Unit,
    onScrubEnd: (Int) -> Unit,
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
    // The ayah under the finger while dragging, null otherwise; then the ayah let go at, until the pager is there.
    var scrubAyah by remember { mutableStateOf<Int?>(null) }
    var pendingAyah by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(ayah, pendingAyah) {
        val pending = pendingAyah ?: return@LaunchedEffect
        if (pending == ayah) pendingAyah = null else {
            delay(1_500)
            pendingAyah = null
        }
    }
    // A new surah: the line fades in afresh instead of the fill running from full to empty.
    val fade = remember { Animatable(1f) }
    var lastSurah by remember { mutableStateOf(surah) }
    LaunchedEffect(surah) {
        if (surah != lastSurah) {
            lastSurah = surah
            if (!reduced) {
                fade.snapTo(0f)
                fade.animateTo(1f, tween(QhMotion.Medium))
            }
        }
    }
    var heightPx by remember { mutableStateOf(0) }
    val currentTotal by rememberUpdatedState(total)
    val currentAyah by rememberUpdatedState(ayah)
    val currentDrift by rememberUpdatedState(drift)
    val tick by rememberUpdatedState(onScrubTick)
    val start by rememberUpdatedState(onScrubStart)
    val end by rememberUpdatedState(onScrubEnd)
    val dragging = scrubAyah != null
    // Where the handle is, 0..1 down the line. Read in layout and draw only, so the swipe of the pages does not recompose the screen.
    fun fraction(): Float {
        val held = scrubAyah ?: pendingAyah
        val a = held?.toFloat() ?: (currentAyah + currentDrift().coerceIn(-1f, 1f))
        return if (currentTotal <= 1) 0f else ((a - 1f) / (currentTotal - 1f)).coerceIn(0f, 1f)
    }
    val shownAyah = scrubAyah ?: pendingAyah ?: ayah
    val exclusionHalf = with(LocalDensity.current) { 100.dp.toPx() }
    Box(modifier.width(ScaleGrab).onSizeChanged { heightPx = it.height }, contentAlignment = Alignment.CenterEnd) {
        AnimatedVisibility(
            visible = tooltip && !dragging,
            // The tooltip is measured at its own width and hangs out to the left of the line.
            modifier = Modifier.align(Alignment.CenterEnd).wrapContentWidth(Alignment.End, unbounded = true).padding(end = ScaleTouch + 8.dp),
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
        // The bubble with the ayah number next to the handle while dragging.
        AnimatedVisibility(
            visible = dragging,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .wrapContentWidth(Alignment.End, unbounded = true)
                .padding(end = ScaleTouch + 8.dp)
                .offset { IntOffset(0, (heightPx * fraction() - 18.dp.toPx()).toInt().coerceIn(0, (heightPx - 36.dp.roundToPx()).coerceAtLeast(0))) },
            enter = fadeIn(tween(QhMotion.Short)),
            exit = fadeOut(tween(QhMotion.Short)),
        ) {
            Text(
                text = "$surah:$shownAyah",
                style = QhTheme.type.title2,
                color = colors.ink,
                maxLines = 1,
                modifier = Modifier
                    .scrollGlass(QhTheme.shapes.full)
                    .padding(horizontal = QhSpacing.x4, vertical = QhSpacing.x2),
            )
        }
        Box(
            Modifier
                .fillMaxHeight()
                .width(ScaleGrab)
                // Back is a swipe from the right edge: around the handle (the system grants 200 dp per edge) it is off.
                .systemGestureExclusion { coords ->
                    val h = coords.size.height.toFloat()
                    val y = h * fraction()
                    val half = exclusionHalf
                    Rect(0f, (y - half).coerceAtLeast(0f), coords.size.width.toFloat(), (y + half).coerceAtMost(h))
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClickLabel = description,
                    onClick = tracked("fraction_tooltip") { tooltip = !tooltip })
                .pointerInput(Unit) {
                    fun ayahAtY(y: Float): Int = SurahScrubber.ayahAt(y / size.height.coerceAtLeast(1), currentTotal)
                    detectVerticalDragGestures(
                        onDragStart = { offset ->
                            tooltip = false
                            pendingAyah = null
                            start()
                            scrubAyah = ayahAtY(offset.y)
                        },
                        onDragEnd = {
                            scrubAyah?.let { target ->
                                if (target != currentAyah) pendingAyah = target
                                end(target)
                            }
                            scrubAyah = null
                        },
                        onDragCancel = { scrubAyah = null },
                        onVerticalDrag = { change, _ ->
                            change.consume()
                            val next = ayahAtY(change.position.y)
                            if (next != scrubAyah) {
                                scrubAyah = next
                                tick()
                            }
                        },
                    )
                }
                .semantics {
                    contentDescription = description
                    progressBarRangeInfo = ProgressBarRangeInfo(ayah.toFloat(), 1f..total.coerceAtLeast(2).toFloat(), (total - 2).coerceAtLeast(0))
                    setProgress { value ->
                        val next = value.roundToInt().coerceIn(1, currentTotal)
                        if (next != currentAyah) end(next)
                        true
                    }
                },
            contentAlignment = Alignment.CenterEnd,
        ) {
            val track = colors.hairline
            val fill = colors.primary
            val handleColor = colors.surface
            Canvas(Modifier.fillMaxHeight().width(ScaleTouch).graphicsLayer { alpha = fade.value }) {
                val line = 3.dp.toPx()
                val x = size.width - line - 4.dp.toPx()
                val cx = x + line / 2f
                drawRoundRect(track, Offset(x, 0f), Size(line, size.height), CornerRadius(line / 2f))
                val filled = size.height * fraction()
                if (filled > 0f) drawRoundRect(fill, Offset(x, 0f), Size(line, filled), CornerRadius(line / 2f))
                // The handle: a pill on the line, larger while it is held, with a light rim so it reads on the text.
                val w = (if (dragging) 10.dp else 8.dp).toPx()
                val h = (if (dragging) 40.dp else 30.dp).toPx()
                val top = (filled - h / 2f).coerceIn(0f, (size.height - h).coerceAtLeast(0f))
                val rim = 2.dp.toPx()
                drawRoundRect(handleColor, Offset(cx - w / 2f - rim, top - rim), Size(w + rim * 2, h + rim * 2), CornerRadius(w / 2f + rim))
                drawRoundRect(fill, Offset(cx - w / 2f, top), Size(w, h), CornerRadius(w / 2f))
            }
        }
    }
}

/** The width of the strip at the right edge where the line of the scale is drawn (the text stands left of it). */
internal val ScaleTouch = 24.dp

/** The width of the zone that grabs the scale: the touch minimum. It stays at the right edge, clear of the row of buttons. */
internal val ScaleGrab = 48.dp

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
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClickLabel = closeLabel, onClick = tracked("share_preview_dismiss", onDismiss)),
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
                onClick = tracked("share_preview_share", onShare),
                modifier = Modifier.fillMaxWidth(),
                size = tj.app.quran_todo.ui.components.QhButtonSize.M,
                icon = Icons.Rounded.Share,
            )
        }
    }
}
