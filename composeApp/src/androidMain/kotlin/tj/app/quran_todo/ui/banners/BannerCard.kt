package tj.app.quran_todo.ui.banners

import android.content.ActivityNotFoundException
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.delay
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.koin.compose.koinInject
import tj.app.quran_todo.ui.features.FeatureDetailSheet
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import android.content.Intent
import android.net.Uri
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import tj.app.quran_todo.ui.adaptive.readableWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import tj.app.quran_todo.banners.BannerChoice
import tj.app.quran_todo.banners.BannerCopy
import tj.app.quran_todo.banners.BannerViewModel
import tj.app.quran_todo.common.analytics.tracked
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.ui.navigation.DeepLinkRequests
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * The carousel of banners (PROMO_BANNERS_PLAN, owner 2026-12-03): at the very top of Today and of the Quran tab. Every page has the
 * same 2:1 frame: a photo banner fills it, a banner without a photo is drawn as a card in it. A tap opens the link and the banner
 * stays; there is no cross (owner 2026-12-03). More than one banner: dots under it and a turn to the next page while nobody touches it.
 * Android has no Hifz+, so `hasPlus` is false. [place] names the screen in the tap analytics (`today`, `quran`).
 */
@Composable
internal fun BannerCarousel(place: String, modifier: Modifier = Modifier, frameHeight: Dp? = null) {
    val viewModel = koinViewModel<BannerViewModel>()
    val language = LocalAppLanguage.current
    LaunchedEffect(language) { viewModel.bind(BannerCopy.code(language), hasPlus = false) }
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val banners = ui.banners
    if (banners.isEmpty()) return
    val context = LocalContext.current
    val colors = QhTheme.colors
    val pager = rememberPagerState { banners.size }
    val reducedMotion = LocalReducedMotion.current
    val dragged by pager.interactionSource.collectIsDraggedAsState()
    // The page on screen counts as shown (once a day per banner).
    LaunchedEffect(pager, banners) {
        snapshotFlow { pager.settledPage }.collect { page -> banners.getOrNull(page)?.let { viewModel.shown(it.banner.id) } }
    }
    LaunchedEffect(banners.size, dragged, reducedMotion) {
        if (banners.size < 2 || dragged || reducedMotion) return@LaunchedEffect
        while (true) {
            delay(AUTO_TURN_MS)
            pager.animateScrollToPage((pager.currentPage + 1) % banners.size)
        }
    }
    // A banner whose feature intro is open; «Начать» opens its link.
    var intro by remember { mutableStateOf<BannerChoice?>(null) }
    val uiPrefs = koinInject<UiPrefs>()
    val openLink: (BannerChoice) -> Unit = { tapped -> openBannerLink(tapped) { url -> openWeb(context, url) } }
    intro?.let { shown ->
        val id = shown.intro ?: return@let
        val hero = remember(shown.imagePath) { shown.imagePath?.let { runCatching { BitmapFactory.decodeFile(it)?.asImageBitmap() }.getOrNull() } }
        FeatureDetailSheet(
            id = id,
            hero = hero,
            onDismiss = { intro = null },
            onStart = tracked("${place}_banner_intro_start") {
                uiPrefs.markFeatureIntroSeen(id.key)
                intro = null
                openLink(shown)
            },
        )
    }
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        HorizontalPager(
            state = pager,
            pageSpacing = QhSpacing.x3,
            key = { banners.getOrNull(it)?.banner?.id ?: it },
            // On a tablet the banner keeps a card's size (the reading column) instead of filling the screen.
            modifier = Modifier.readableWidth(tj.app.quran_todo.ui.adaptive.AdaptiveWidths.content)
                .then(if (frameHeight != null) Modifier.height(frameHeight) else Modifier.aspectRatio(FRAME_RATIO)),
        ) { page ->
            val choice = banners.getOrNull(page) ?: return@HorizontalPager
            val open = tracked("${place}_banner_open") {
                // The feature intro first when this person has not seen it, then the feature.
                viewModel.tapped(choice.banner.id)?.let { tapped ->
                    val id = tapped.intro
                    if (id != null && !uiPrefs.isFeatureIntroSeen(id.key)) intro = tapped else openLink(tapped)
                }
            }
            BannerPage(choice, compact = frameHeight != null, onOpen = open)
        }
        if (banners.size > 1) {
            Row(Modifier.padding(top = QhSpacing.x2), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(banners.size) { index ->
                    val on = index == pager.currentPage
                    Box(
                        Modifier
                            .size(width = if (on) 16.dp else 6.dp, height = 6.dp)
                            .clip(CircleShape)
                            .background(if (on) colors.primary else colors.inkTertiary.copy(alpha = 0.35f)),
                    )
                }
            }
        }
    }
}

/** One page: the photo (or the card of a banner without a photo) in the 2:1 frame; the whole page is the button. */
@Composable
private fun BannerPage(choice: BannerChoice, compact: Boolean, onOpen: () -> Unit) {
    val colors = QhTheme.colors
    val shape = RoundedCornerShape(26.dp)
    val path = choice.imagePath
    val bitmap = remember(path) { path?.let { runCatching { BitmapFactory.decodeFile(it)?.asImageBitmap() }.getOrNull() } }
    Box(Modifier.fillMaxSize().clip(shape).background(colors.surface).clickable(role = Role.Button, onClick = onOpen)) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = choice.label.ifBlank { null },
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else if (compact) {
            // A low frame (Today): the icon at the start, the text beside it.
            Row(Modifier.fillMaxSize().padding(QhSpacing.card), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
                Box(
                    Modifier.size(40.dp).background(colors.primary.copy(alpha = 0.12f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(iconOf(choice.banner.art), contentDescription = null, tint = colors.primary, modifier = Modifier.size(22.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(choice.text.title, style = QhTheme.type.title2, color = colors.ink, maxLines = 2)
                    if (choice.text.body.isNotBlank()) Text(choice.text.body, style = QhTheme.type.callout, color = colors.inkSecondary, maxLines = 1)
                }
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
            }
        } else {
            Column(Modifier.fillMaxSize().padding(QhSpacing.card)) {
                Box(
                    Modifier.size(40.dp).background(colors.primary.copy(alpha = 0.12f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(iconOf(choice.banner.art), contentDescription = null, tint = colors.primary, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.weight(1f))
                Text(choice.text.title, style = QhTheme.type.title2, color = colors.ink, maxLines = 2)
                if (choice.text.body.isNotBlank()) {
                    Text(choice.text.body, style = QhTheme.type.callout, color = colors.inkSecondary, maxLines = 2)
                }
                if (choice.text.button.isNotBlank()) {
                    Row(Modifier.padding(top = QhSpacing.x1), verticalAlignment = Alignment.CenterVertically) {
                        Text(choice.text.button, style = QhTheme.type.callout.copy(fontWeight = FontWeight.SemiBold), color = colors.primary)
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

private const val FRAME_RATIO = 2f
private const val AUTO_TURN_MS = 3_500L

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
