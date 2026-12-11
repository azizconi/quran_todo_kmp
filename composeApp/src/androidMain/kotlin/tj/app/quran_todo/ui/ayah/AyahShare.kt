package tj.app.quran_todo.ui.ayah

import tj.app.quran_todo.common.analytics.tracked
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import tj.app.quran_todo.common.analytics.AnalyticsEvents
import tj.app.quran_todo.common.analytics.AnalyticsParams
import tj.app.quran_todo.common.analytics.AnalyticsScreens
import tj.app.quran_todo.common.analytics.AppTelemetry
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.common.utils.getQuranFontFamily
import tj.app.quran_todo.ui.components.LocalToaster
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.components.QhSheet
import tj.app.quran_todo.ui.components.ToastKind
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.haptics.LocalHaptics
import tj.app.quran_todo.ui.i18n.ReadingCopy
import tj.app.quran_todo.ui.i18n.rememberShareCardCopy
import tj.app.quran_todo.ui.i18n.rememberWallpaperCopy
import tj.app.quran_todo.ui.share.ShareCardContent
import tj.app.quran_todo.ui.share.ShareTemplate
import tj.app.quran_todo.ui.theme.QhFontFamily
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

private val MenuWidth = 168.dp

/** The menu of «Поделиться»: the picture card, the text of the ayah (Arabic, the translation as stored, its source) or the link to it. */
@Composable
internal fun ShareMenu(
    expanded: Boolean,
    copy: ReadingCopy,
    onImage: () -> Unit,
    onText: () -> Unit,
    onLink: () -> Unit,
    onDismiss: () -> Unit,
    /** «Обои»: opens the screen Wallpaper on this ayah; null where there is none (the previews). */
    onWallpaper: (() -> Unit)? = null,
    /** The width of the button the menu hangs from: the menu's end edge lines up with the button's (a fixed [MenuWidth], so it does not stick to the screen edge). */
    anchorWidth: Dp = MenuWidth,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier.width(MenuWidth),
        offset = DpOffset(x = anchorWidth - MenuWidth, y = 0.dp),
    ) {
        DropdownMenuItem(text = { Text(copy.shareImage, style = QhTheme.type.body, color = QhTheme.colors.ink) }, onClick = tracked("share_menu_image", onImage))
        if (onWallpaper != null) {
            DropdownMenuItem(text = { Text(rememberWallpaperCopy().title, style = QhTheme.type.body, color = QhTheme.colors.ink) }, onClick = tracked("share_menu_wallpaper", onWallpaper))
        }
        DropdownMenuItem(text = { Text(copy.shareText, style = QhTheme.type.body, color = QhTheme.colors.ink) }, onClick = tracked("share_menu_text", onText))
        DropdownMenuItem(text = { Text(copy.shareLink, style = QhTheme.type.body, color = QhTheme.colors.ink) }, onClick = tracked("share_menu_link", onLink))
    }
}

/**
 * The picker of the card (phase 5, decision 12): the six looks as small previews of this very ayah, all free; one button makes the
 * full picture off the main thread and hands it to the system share sheet as a PNG through the FileProvider. [onText] (when given) adds
 * a quiet second button that shares the plain text instead.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ShareCardSheet(
    content: ShareCardContent,
    onDismiss: () -> Unit,
    onText: (() -> Unit)? = null,
    textLabel: String = "",
) {
    val context = LocalContext.current
    val language = LocalAppLanguage.current
    val copy = rememberShareCardCopy(language)
    val haptics = LocalHaptics.current
    val toaster = LocalToaster.current
    val scope = rememberCoroutineScope()
    val arabicFont = getQuranFontFamily()
    val colors = QhTheme.colors
    var selectedKey by rememberSaveable { mutableStateOf(ShareTemplate.DARK.key) }
    val selected = ShareTemplate.fromKey(selectedKey) ?: ShareTemplate.DARK
    var sharing by remember { mutableStateOf(false) }
    val previews = remember(content, language) { mutableStateMapOf<ShareTemplate, ImageBitmap>() }
    // The large live preview of the selected look: made again when the look changes (the small ones above are only its placeholder).
    var large by remember(content, language) { mutableStateOf<Pair<ShareTemplate, ImageBitmap>?>(null) }

    LaunchedEffect(Unit) { AppTelemetry.logScreen(AnalyticsScreens.SHARE_CARD) }
    LaunchedEffect(content, language, arabicFont) {
        ShareTemplate.entries.forEach { template ->
            try {
                previews[template] = ShareCardShare.preview(context, content, template, copy, arabicFont, QhFontFamily, PreviewWidthPx)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // A preview that cannot be drawn stays a grey square; the card itself is made again by the button.
            }
        }
    }

    LaunchedEffect(content, language, arabicFont, selected) {
        try {
            large = selected to ShareCardShare.preview(context, content, selected, copy, arabicFont, QhFontFamily, LargePreviewWidthPx)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // The small preview stays in its place.
        }
    }

    QhSheet(onDismiss = onDismiss, scrollable = true) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = QhSpacing.screen)
                .padding(bottom = QhSpacing.x4),
            verticalArrangement = Arrangement.spacedBy(QhSpacing.x3),
        ) {
            Text(
                text = copy.title,
                style = QhTheme.type.headline,
                color = colors.ink,
                textAlign = TextAlign.Start,
                modifier = Modifier.semantics { heading() },
            )
            val shown = large?.takeIf { it.first == selected }?.second ?: previews[selected]
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                val shape = QhTheme.shapes.md
                if (shown != null) {
                    Image(
                        bitmap = shown,
                        contentDescription = copy.cardDescription(content.reference()),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .heightIn(max = LargePreviewMaxHeightDp.dp)
                            .clip(shape)
                            .border(1.dp, colors.hairline, shape),
                    )
                } else {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = LargePreviewMaxHeightDp.dp)
                            .aspectRatio(1f)
                            .clip(shape)
                            .background(colors.surfaceMuted),
                    )
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
                items(ShareTemplate.entries.toList(), key = { it.key }) { template ->
                    val isSelected = template == selected
                    val name = copy.templateName(template)
                    Column(
                        Modifier
                            .width(PreviewWidthDp.dp)
                            .semantics(mergeDescendants = true) {
                                role = Role.RadioButton
                                this.selected = isSelected
                                contentDescription = "$name. ${copy.cardDescription(content.reference())}"
                            }
                            .clickable(onClick = tracked("share_card_sheet_selected_key") {
                                if (!isSelected) haptics.perform(HapticKind.Segment)
                                selectedKey = template.key
                            }),
                        verticalArrangement = Arrangement.spacedBy(QhSpacing.x1),
                    ) {
                        val shape = QhTheme.shapes.md
                        val image = previews[template]
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .border(if (isSelected) 3.dp else 1.dp, if (isSelected) colors.primary else colors.hairline, shape)
                                .then(if (image == null) Modifier.aspectRatio(0.85f).background(colors.surfaceMuted) else Modifier),
                        ) {
                            if (image != null) {
                                Image(bitmap = image, contentDescription = null, contentScale = ContentScale.FillWidth, modifier = Modifier.fillMaxWidth())
                            }
                        }
                        Text(
                            text = name,
                            style = QhTheme.type.callout,
                            color = if (isSelected) colors.primary else colors.inkSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            QhButton(
                text = copy.share,
                onClick = tracked("share_card_sheet_sharing") {
                    if (sharing) return@tracked
                    sharing = true
                    scope.launch {
                        try {
                            val uri = ShareCardShare.create(context, content, selected, copy, arabicFont, QhFontFamily)
                            AppTelemetry.logEvent(AnalyticsEvents.SHARE_CARD, mapOf(AnalyticsParams.TEMPLATE to selected.analyticsName))
                            context.startChooser(ShareCardShare.intent(uri, copy.chooserTitle))
                            onDismiss()
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (error: Exception) {
                            AppTelemetry.logError(throwable = error, context = "share_card_failed")
                            toaster.show(copy.failed, ToastKind.Error)
                        } finally {
                            sharing = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                loading = sharing,
                haptic = HapticKind.Step,
                maxLines = 2,
            )
            if (onText != null && textLabel.isNotEmpty()) {
                QhButton(
                    text = textLabel,
                    onClick = tracked("share_card_sheet_dismiss") { onDismiss(); onText() },
                    modifier = Modifier.fillMaxWidth(),
                    variant = QhButtonVariant.Ghost,
                    size = QhButtonSize.M,
                )
            }
        }
    }
}

private const val PreviewWidthDp = 84
private const val PreviewWidthPx = 252
private const val LargePreviewWidthPx = 900
private const val LargePreviewMaxHeightDp = 360

/** Hands [text] to the system share sheet. */
internal fun Context.shareAyahText(text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    startChooser(Intent.createChooser(send, null))
}

/** Starts a chooser from any context (a service or an application context needs the new-task flag). */
internal fun Context.startChooser(chooser: Intent) {
    if (findComponentActivity() == null) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    startActivity(chooser)
}

private tailrec fun Context.findComponentActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.findComponentActivity()
    else -> null
}
