package tj.app.quran_todo.ui.wallpaper

import tj.app.quran_todo.ui.adaptive.readableWidth
import tj.app.quran_todo.common.analytics.tracked
import android.content.Context
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.mp.KoinPlatform
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.common.utils.getQuranFontFamily
import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.ui.ayah.startChooser
import tj.app.quran_todo.ui.components.LocalToaster
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.components.QhIconButton
import tj.app.quran_todo.ui.components.QhSheet
import tj.app.quran_todo.ui.components.ToastKind
import tj.app.quran_todo.ui.feed.FeedSurah
import tj.app.quran_todo.ui.feed.FeedSurahName
import tj.app.quran_todo.ui.feed.QuranFeedSource
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.haptics.LocalHaptics
import tj.app.quran_todo.ui.i18n.WallpaperCopy
import tj.app.quran_todo.ui.i18n.readerCopy
import tj.app.quran_todo.ui.i18n.rememberGoToCopy
import tj.app.quran_todo.ui.i18n.rememberWallpaperCopy
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.reader.components.GoToSheet
import tj.app.quran_todo.ui.reader.components.GoToSurah
import tj.app.quran_todo.ui.reminder.ReminderSurahNames
import tj.app.quran_todo.ui.share.ShareCardContent
import tj.app.quran_todo.ui.share.ShareTemplate
import tj.app.quran_todo.ui.theme.QhFontFamily
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme
import tj.app.quran_todo.ui.theme.tabular

private const val LargePreviewWidthPx = 600
private const val ThumbWidthPx = 160
private val ThumbWidth = 54.dp

/**
 * Draws one look off the main thread (the measurer is made here: it is not shared between threads). The fonts are loaded first: a fresh
 * resolver loads the Quran face in the background, and a picture drawn before it is ready had no Arabic at all (seen on the first preview).
 */
private suspend fun renderLook(
    context: Context,
    content: ShareCardContent,
    template: ShareTemplate,
    quranLabel: String,
    arabicFont: FontFamily,
    widthPx: Int,
    heightPx: Int,
): ImageBitmap = withContext(Dispatchers.Default) {
    val resolver = createFontFamilyResolver(context)
    resolver.preload(arabicFont)
    resolver.preload(QhFontFamily)
    val measurer = TextMeasurer(resolver, Density(1f, 1f), LayoutDirection.Ltr)
    WallpaperRenderer.render(content, template, quranLabel, arabicFont, QhFontFamily, measurer, widthPx, heightPx)
}

private fun heightFor(widthPx: Int): Int = (widthPx / WallpaperRenderer.CardRatio).toInt()

/**
 * "Wallpaper" (`Dest.Wallpaper`, iOS `WallpaperScreen`): a big live preview of an ayah (up to eight) on a phone screen, the six looks
 * under it, the row that picks the ayah, and the actions: set as wallpaper, save to the gallery, share. Everything is free on Android.
 * The text is what the reader shows, never edited; a long text makes the type smaller. Deep link: `quranhifz://wallpaper/94/5`.
 */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun WallpaperScreen(surah: Int, ayah: Int, onBack: () -> Unit) {
    val context = LocalContext.current
    val language = LocalAppLanguage.current
    val copy = rememberWallpaperCopy(language)
    val colors = QhTheme.colors
    val haptics = LocalHaptics.current
    val toaster = LocalToaster.current
    val scope = rememberCoroutineScope()
    val arabicFont = getQuranFontFamily()
    val quranLabel = remember(language) { readerCopy(language).quranRef }
    val source = remember {
        val koin = KoinPlatform.getKoin()
        val chapterNames = koin.get<tj.app.quran_todo.domain.use_case.GetChapterNamesUseCase>()
        val chapterNameDao = koin.get<tj.app.quran_todo.data.database.dao.ChapterNameDao>()
        QuranFeedSource(
            quranText = koin.get(),
            reference = koin.get(),
            names = ReminderSurahNames(chapterNames, chapterNameDao),
            chapterNames = chapterNames,
            chapterNameDao = chapterNameDao,
        )
    }

    val startSurah = surah.coerceIn(1, 114)
    var curSurah by rememberSaveable { mutableIntStateOf(startSurah) }
    var from by rememberSaveable { mutableIntStateOf(ayah.coerceIn(1, maxOf(1, QuranFacts.ayahCount(startSurah)))) }
    var to by rememberSaveable { mutableIntStateOf(tj.app.quran_todo.debug.DemoScreenshot.wallpaperTo?.coerceIn(from, from + ShareCardContent.MAX_AYAHS - 1) ?: from) } // DEBUG screenshots: qhWallpaperTo
    var templateKey by rememberSaveable { mutableStateOf(tj.app.quran_todo.debug.DemoScreenshot.wallpaperStyle ?: ShareTemplate.DARK.key) } // DEBUG screenshots: qhWallpaperStyle
    var picking by rememberSaveable { mutableStateOf(false) }
    var choosing by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val template = ShareTemplate.fromKey(templateKey) ?: ShareTemplate.DARK

    val count = maxOf(1, QuranFacts.ayahCount(curSurah))
    val maxTo = minOf(count, from + ShareCardContent.MAX_AYAHS - 1)

    var loaded by remember { mutableStateOf<FeedSurah?>(null) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(curSurah, language) {
        failed = false
        val result = try {
            source.load(curSurah, language)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
        loaded = result
        failed = result == null
    }
    val names by produceState(initialValue = emptyList<FeedSurahName>(), language) {
        value = try {
            source.surahNames(language)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            emptyList()
        }
    }
    fun nameOf(number: Int): String = names.getOrNull(number - 1)?.name ?: "№ $number"

    // The text of the range: the Arabic and the translation as the reader has them, joined with a space.
    val content = remember(loaded, curSurah, from, to) {
        val surahText = loaded?.takeIf { it.number == curSurah }
        val picked = surahText?.ayahs?.filter { it.ayah in from..to }.orEmpty()
        if (picked.isEmpty()) {
            null
        } else {
            val translations = picked.mapNotNull { it.translation }
            ShareCardContent(
                surah = curSurah,
                from = from,
                to = to,
                arabic = picked.joinToString(" ") { it.arabic },
                translation = translations.takeIf { it.isNotEmpty() }?.joinToString(" "),
                source = null,
            )
        }
    }

    // The big preview keeps the last picture while the next one is drawn.
    var large by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(content, template, arabicFont, quranLabel) {
        val c = content ?: return@LaunchedEffect
        try {
            large = renderLook(context, c, template, quranLabel, arabicFont, LargePreviewWidthPx, heightFor(LargePreviewWidthPx))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // The previous picture stays.
        }
    }
    val thumbs = remember(content) { mutableStateMapOf<ShareTemplate, ImageBitmap>() }
    LaunchedEffect(content, arabicFont, quranLabel) {
        val c = content ?: return@LaunchedEffect
        ShareTemplate.entries.forEach { look ->
            try {
                thumbs[look] = renderLook(context, c, look, quranLabel, arabicFont, ThumbWidthPx, heightFor(ThumbWidthPx))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // A thumbnail that cannot be drawn stays an empty frame.
            }
        }
    }

    /** The picture at the resolution of this screen. */
    suspend fun fullImage(c: ShareCardContent): ImageBitmap {
        val (width, height) = portraitWallpaperSize(context)
        return renderLook(context, c, template, quranLabel, arabicFont, width, height)
    }

    fun launchWork(block: suspend (ShareCardContent) -> Unit) {
        val c = content ?: return
        if (busy) return
        busy = true
        scope.launch {
            try {
                block(c)
            } finally {
                busy = false
            }
        }
    }

    fun save() = launchWork { c ->
        val image = try {
            fullImage(c)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            toaster.show(copy.saveFailed, ToastKind.Error)
            return@launchWork
        }
        when (WallpaperOutput.saveToGallery(context, image, c.reference("-"))) {
            WallpaperOutput.SaveResult.Saved -> {
                haptics.perform(HapticKind.Success)
                toaster.show(copy.saved, ToastKind.Success)
            }
            WallpaperOutput.SaveResult.Unsupported -> toaster.show(copy.saveUnsupported, ToastKind.Info)
            WallpaperOutput.SaveResult.Failed -> {
                haptics.perform(HapticKind.Reject)
                toaster.show(copy.saveFailed, ToastKind.Error)
            }
        }
    }

    fun setAs(target: WallpaperOutput.Target) = launchWork { c ->
        val ok = try {
            WallpaperOutput.setWallpaper(context, fullImage(c), target)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            false
        }
        if (ok) {
            haptics.perform(HapticKind.Success)
            toaster.show(copy.wallpaperSet, ToastKind.Success)
        } else {
            haptics.perform(HapticKind.Reject)
            toaster.show(copy.setFailed, ToastKind.Error)
        }
    }

    fun share() = launchWork { c ->
        val intent = try {
            WallpaperOutput.shareIntent(context, fullImage(c), c.reference("-"), copy.chooserTitle)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
        if (intent == null) toaster.show(copy.shareFailed, ToastKind.Error) else context.startChooser(intent)
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(colors.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .readableWidth(),
    ) {
        // The bar: back and the title.
        Box(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = QhSpacing.x2), contentAlignment = Alignment.Center) {
            QhIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = copy.back,
                onClick = tracked("share_back", onBack),
                modifier = Modifier.align(Alignment.CenterStart),
                filled = false,
            )
            Text(
                copy.title,
                style = QhTheme.type.title2,
                color = colors.ink,
                modifier = Modifier.semantics { heading() },
            )
        }

        Preview(large = large, failed = failed && content == null, copy = copy, modifier = Modifier.weight(1f).fillMaxWidth())

        Spacer(Modifier.height(QhSpacing.x3))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = QhSpacing.screen),
            horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3),
        ) {
            ShareTemplate.entries.forEach { look ->
                LookTile(
                    look = look,
                    name = copy.styleName(look),
                    image = thumbs[look],
                    selected = look == template,
                    onClick = tracked("share_template_key") { templateKey = look.key },
                )
            }
        }

        Spacer(Modifier.height(QhSpacing.x3))
        // The ayah and its last ayah in one card; the first row opens the picker of the place.
        Column(
            Modifier
                .padding(horizontal = QhSpacing.screen)
                .fillMaxWidth()
                .clip(QhTheme.shapes.md)
                .background(colors.surface),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .pressable(onClick = tracked("share_picking") { picking = true }, haptic = HapticKind.Tick, shape = RectangleShape)
                    .padding(horizontal = QhSpacing.x4, vertical = QhSpacing.x2),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(copy.ayahRow, style = QhTheme.type.body, color = colors.ink, modifier = Modifier.weight(1f))
                Text(
                    "${nameOf(curSurah)} · ${(content?.reference() ?: "$curSurah:$from")}",
                    style = QhTheme.type.body,
                    color = colors.inkSecondary,
                )
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = colors.inkTertiary,
                    modifier = Modifier.size(24.dp),
                )
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.hairline))
            Row(
                Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(start = QhSpacing.x4, end = QhSpacing.x1),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(copy.toAyah, style = QhTheme.type.body, color = colors.ink, modifier = Modifier.weight(1f))
                QhIconButton(
                    icon = Icons.Rounded.Remove,
                    contentDescription = copy.less,
                    onClick = tracked("share_to") { to = maxOf(from, to - 1) },
                    filled = false,
                    enabled = to > from,
                )
                Text(
                    "$to",
                    style = QhTheme.type.body.tabular(),
                    color = colors.ink,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(36.dp),
                )
                QhIconButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = copy.more,
                    onClick = tracked("share_to_2") { to = minOf(maxTo, to + 1) },
                    filled = false,
                    enabled = to < maxTo,
                )
            }
        }

        Spacer(Modifier.height(QhSpacing.x3))
        Column(
            Modifier.padding(horizontal = QhSpacing.screen).padding(bottom = QhSpacing.x3),
            verticalArrangement = Arrangement.spacedBy(QhSpacing.x2),
        ) {
            QhButton(
                text = copy.setWallpaper,
                onClick = tracked("share_choosing") { choosing = true },
                modifier = Modifier.fillMaxWidth(),
                size = QhButtonSize.M,
                icon = Icons.Rounded.Wallpaper,
                enabled = content != null && !busy,
                loading = busy,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
                QhButton(
                    text = copy.save,
                    onClick = tracked("share_save", ::save),
                    modifier = Modifier.weight(1f),
                    variant = QhButtonVariant.Tonal,
                    size = QhButtonSize.M,
                    icon = Icons.Rounded.Download,
                    enabled = content != null && !busy,
                    maxLines = 2,
                )
                QhButton(
                    text = copy.share,
                    onClick = tracked("share_share", ::share),
                    modifier = Modifier.weight(1f),
                    variant = QhButtonVariant.Tonal,
                    size = QhButtonSize.M,
                    icon = Icons.Rounded.Share,
                    enabled = content != null && !busy,
                    maxLines = 2,
                )
            }
        }
    }

    if (picking) {
        val goToCopy = rememberGoToCopy(language)
        val surahs = remember(names) {
            (1..114).map { n ->
                val entry = names.getOrNull(n - 1)
                GoToSurah(number = n, name = entry?.name ?: "№ $n", alternatives = entry?.alternatives.orEmpty(), arabic = entry?.arabic.orEmpty())
            }
        }
        GoToSheet(
            surahs = surahs,
            currentSurah = curSurah,
            copy = goToCopy,
            onGoTo = { target ->
                curSurah = target.surah
                from = target.ayah
                to = target.ayah
            },
            onDismiss = { picking = false },
        )
    }

    if (choosing) {
        QhSheet(onDismiss = { choosing = false }, title = copy.chooseTitle, scrollable = true) {
            Column(Modifier.padding(top = QhSpacing.x3), verticalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
                listOf(
                    copy.home to WallpaperOutput.Target.Home,
                    copy.lock to WallpaperOutput.Target.Lock,
                    copy.both to WallpaperOutput.Target.Both,
                ).forEach { (label, target) ->
                    QhButton(
                        text = label,
                        onClick = tracked("share_choosing_2") {
                            choosing = false
                            setAs(target)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        variant = QhButtonVariant.Tonal,
                        size = QhButtonSize.M,
                    )
                }
            }
        }
    }
}

/** The phone-shaped card: the biggest 430:932 box that fits, with the picture fading when the look or the text changes. */
@Composable
private fun Preview(large: ImageBitmap?, failed: Boolean, copy: WallpaperCopy, modifier: Modifier) {
    val colors = QhTheme.colors
    val shape = QhTheme.shapes.lg
    BoxWithConstraints(modifier.padding(horizontal = QhSpacing.screen), contentAlignment = Alignment.Center) {
        val width = minOf(maxWidth, maxHeight * WallpaperRenderer.CardRatio)
        if (large == null) {
            if (failed) {
                Text(copy.loadFailed, style = QhTheme.type.callout, color = colors.inkSecondary, textAlign = TextAlign.Center)
            } else {
                CircularProgressIndicator(color = colors.primary, modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
            }
        } else {
            Box(
                Modifier
                    .width(width)
                    .aspectRatio(WallpaperRenderer.CardRatio)
                    .shadow(12.dp, shape, ambientColor = Color.Black.copy(alpha = 0.18f), spotColor = Color.Black.copy(alpha = 0.18f))
                    .clip(shape)
                    .border(1.dp, colors.hairline, shape),
            ) {
                // Under reduced motion the change is a plain fade (no motion in the picture).
                Crossfade(targetState = large, animationSpec = QhMotion.fade(), label = "wallpaper-preview") { image ->
                    Image(
                        bitmap = image,
                        contentDescription = copy.title,
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

/** One look of the row under the preview: a small copy of the card and its name; the chosen one has a ring. */
@Composable
private fun LookTile(look: ShareTemplate, name: String, image: ImageBitmap?, selected: Boolean, onClick: () -> Unit) {
    val colors = QhTheme.colors
    val shape = QhTheme.shapes.xs
    val reduced = LocalReducedMotion.current
    val ring by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.hairline,
        animationSpec = if (reduced) QhMotion.fade() else QhMotion.standard(),
        label = "look-ring",
    )
    Column(
        Modifier
            // At least 72 dp; with a large text size the tile grows with its name instead of breaking a word in two («Emer ald»).
            .widthIn(min = 72.dp)
            .pressable(onClick = onClick, haptic = HapticKind.Segment, shape = shape)
            .semantics(mergeDescendants = true) { this.selected = selected; contentDescription = name },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            Modifier
                .width(ThumbWidth)
                .aspectRatio(WallpaperRenderer.CardRatio)
                .clip(shape)
                .background(colors.surfaceMuted)
                .border(if (selected) 2.dp else 1.dp, ring, shape),
        ) {
            if (image != null) Image(bitmap = image, contentDescription = null, contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
        }
        Text(
            name,
            style = QhTheme.type.overline.copy(letterSpacing = 0.sp),
            color = if (selected) colors.ink else colors.inkSecondary,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}

/**
 * The size of a phone wallpaper, always upright: the physical display of the device (not the window, which a rotation, split screen or
 * a tablet window change), the long side as the height. The wallpaper the system keeps is cropped from this shape anyway.
 */
private fun portraitWallpaperSize(context: Context): Pair<Int, Int> {
    val bounds = runCatching {
        context.getSystemService(android.view.WindowManager::class.java).maximumWindowMetrics.bounds
    }.getOrNull()
    val (a, b) = if (bounds != null && !bounds.isEmpty) {
        bounds.width() to bounds.height()
    } else {
        val metrics = context.resources.displayMetrics
        metrics.widthPixels to metrics.heightPixels
    }
    return minOf(a, b) to maxOf(a, b)
}
