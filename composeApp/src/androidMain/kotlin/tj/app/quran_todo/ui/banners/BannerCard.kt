package tj.app.quran_todo.ui.banners

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import tj.app.quran_todo.banners.BannerChoice
import tj.app.quran_todo.banners.BannerCopy
import tj.app.quran_todo.banners.BannerViewModel
import tj.app.quran_todo.common.analytics.tracked
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.components.QhCard
import tj.app.quran_todo.ui.navigation.DeepLinkRequests
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * The banner of Today (PROMO_BANNERS_PLAN): an icon of the app, the title, one line, one button, the cross. The text comes from
 * `banners.json`; the icon is always one of ours (`art`), never an image from the network. Android has no Hifz+, so `hasPlus` is false.
 */
@Composable
internal fun TodayBannerCard(modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<BannerViewModel>()
    val language = LocalAppLanguage.current
    LaunchedEffect(language) { viewModel.bind(BannerCopy.code(language), hasPlus = false) }
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val choice = ui.choice ?: return
    LaunchedEffect(choice.banner.id) { viewModel.shown() }
    val context = LocalContext.current
    val colors = QhTheme.colors
    val open: () -> Unit = {
        viewModel.tapped()?.let { tapped -> openBannerLink(tapped) { url -> openWeb(context, url) } }
    }
    if (choice.hasPhoto) {
        BannerPhotoCard(choice, showText = true, onOpen = tracked("banner_open", open), onDismiss = tracked("banner_dismiss", viewModel::dismiss), modifier = modifier)
        return
    }
    QhCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = QhSpacing.card, top = QhSpacing.card, end = QhSpacing.x1, bottom = QhSpacing.card),
    ) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
            Box(
                Modifier.size(40.dp).background(colors.primary.copy(alpha = 0.12f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(iconOf(choice.banner.art), contentDescription = null, tint = colors.primary, modifier = Modifier.size(22.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(choice.text.title, style = QhTheme.type.title2, color = colors.ink)
                if (choice.text.body.isNotBlank()) Text(choice.text.body, style = QhTheme.type.callout, color = colors.inkSecondary)
                Spacer(Modifier.height(QhSpacing.x3))
                QhButton(
                    text = choice.text.button,
                    onClick = tracked("banner_open", open),
                    variant = QhButtonVariant.Tonal,
                    size = QhButtonSize.M,
                )
            }
            IconButton(onClick = tracked("banner_dismiss", viewModel::dismiss), modifier = Modifier.size(QhSpacing.minTouch)) {
                Icon(Icons.Rounded.Close, contentDescription = BannerCopy.hide(language), tint = colors.inkTertiary, modifier = Modifier.size(20.dp))
            }
        }
    }
}

/**
 * The banner as one thin row over the surah list, while the Today tab is hidden: the icon, the title, a chevron, the cross. The whole
 * row is the button. The same banner, rules and memory as [TodayBannerCard].
 */
@Composable
internal fun QuranBannerStrip(modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<BannerViewModel>()
    val language = LocalAppLanguage.current
    LaunchedEffect(language) { viewModel.bind(BannerCopy.code(language), hasPlus = false) }
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val choice = ui.choice ?: return
    LaunchedEffect(choice.banner.id) { viewModel.shown() }
    val context = LocalContext.current
    val colors = QhTheme.colors
    val open: () -> Unit = {
        viewModel.tapped()?.let { tapped -> openBannerLink(tapped) { url -> openWeb(context, url) } }
    }
    if (choice.hasPhoto) {
        // A photo banner keeps its photo here too, without the words under it.
        BannerPhotoCard(choice, showText = false, onOpen = tracked("quran_banner_open", open), onDismiss = tracked("quran_banner_dismiss", viewModel::dismiss), modifier = modifier)
        return
    }
    QhCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = QhSpacing.x3, top = QhSpacing.x1, end = QhSpacing.x1, bottom = QhSpacing.x1),
        onClick = tracked("quran_banner_open", open),
    ) {
        Row(Modifier.heightIn(min = QhSpacing.minTouch), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(32.dp).background(colors.primary.copy(alpha = 0.12f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(iconOf(choice.banner.art), contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(QhSpacing.x3))
            Text(
                choice.text.title,
                style = QhTheme.type.callout.copy(fontWeight = FontWeight.SemiBold),
                color = colors.ink,
                maxLines = 2,
                modifier = Modifier.weight(1f),
            )
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = choice.text.button, tint = colors.inkTertiary, modifier = Modifier.size(20.dp))
            IconButton(onClick = tracked("quran_banner_dismiss", viewModel::dismiss), modifier = Modifier.size(QhSpacing.minTouch)) {
                Icon(Icons.Rounded.Close, contentDescription = BannerCopy.hide(language), tint = colors.inkTertiary, modifier = Modifier.size(20.dp))
            }
        }
    }
}

/**
 * A photo banner: the photo (its own width / height, so nothing jumps), the cross on it, and under it the title, a line and the button
 * when the file has them. The photo itself opens the link too. The photo is a file on the device (downloaded before the banner shows).
 */
@Composable
private fun BannerPhotoCard(choice: BannerChoice, showText: Boolean, onOpen: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val colors = QhTheme.colors
    val language = LocalAppLanguage.current
    val path = choice.imagePath ?: return
    val bitmap = remember(path) { runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull() } ?: return
    val text = choice.text
    val shape = RoundedCornerShape(26.dp)
    Column(modifier.fillMaxWidth().clip(shape).background(colors.surface)) {
        Box {
            Image(
                bitmap = bitmap,
                contentDescription = choice.label.ifBlank { null },
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(choice.banner.imageRatio.coerceAtLeast(0.5f))
                    .clickable(role = Role.Button, onClick = onOpen),
            )
            IconButton(onClick = onDismiss, modifier = Modifier.align(Alignment.TopEnd).padding(QhSpacing.x1).size(QhSpacing.minTouch)) {
                Box(Modifier.size(30.dp).background(Color.Black.copy(alpha = 0.45f), CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Close, contentDescription = BannerCopy.hide(language), tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }
        if (showText && text.title.isNotBlank()) {
            Column(Modifier.padding(QhSpacing.card)) {
                Text(text.title, style = QhTheme.type.title2, color = colors.ink)
                if (text.body.isNotBlank()) Text(text.body, style = QhTheme.type.callout, color = colors.inkSecondary)
                if (text.button.isNotBlank()) {
                    Spacer(Modifier.height(QhSpacing.x3))
                    QhButton(text = text.button, onClick = onOpen, variant = QhButtonVariant.Tonal, size = QhButtonSize.M)
                }
            }
        }
    }
}

/** A `quranhifz://` link goes to the navigation (as a link from outside would); an `https://` page opens in the browser. */
private fun openBannerLink(choice: BannerChoice, web: (String) -> Unit) {
    val target = choice.target
    if (target != null) DeepLinkRequests.post(target) else web(choice.link)
}

private fun openWeb(context: android.content.Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
    }
}

/** The icon of a banner's `art` (the same keys as iOS); an unknown key gets the lamp. No star shapes (owner rule). */
private fun iconOf(art: String?): ImageVector = when (art) {
    "memory_mode" -> Icons.Rounded.RecordVoiceOver
    "tarawih", "ramadan" -> Icons.Rounded.DarkMode
    "wallpaper" -> Icons.Rounded.Wallpaper
    "khatm" -> Icons.Rounded.MenuBook
    "drill", "quiz" -> Icons.Rounded.School
    "tafsir" -> Icons.Rounded.FormatQuote
    "listen" -> Icons.Rounded.Headphones
    "hifz_plus" -> Icons.Rounded.AddCircle
    "news" -> Icons.Rounded.Info
    else -> Icons.Rounded.Lightbulb
}
