package tj.app.quran_todo.ui.feed

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import tj.app.quran_todo.data.translation.TranslationFootnotes
import tj.app.quran_todo.data.translation.TranslationSegment
import tj.app.quran_todo.ui.translation.styleFootnoteMarks
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.koin.compose.viewmodel.koinViewModel
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.common.utils.getQuranFontFamily
import tj.app.quran_todo.ui.components.LocalToaster
import tj.app.quran_todo.ui.components.QhIconButton
import tj.app.quran_todo.ui.components.ToastKind
import tj.app.quran_todo.ui.i18n.FeedCopy
import tj.app.quran_todo.ui.i18n.readerCopy
import tj.app.quran_todo.ui.i18n.rememberFeedCopy
import tj.app.quran_todo.ui.navigation.Dest
import tj.app.quran_todo.ui.navigation.Origin
import tj.app.quran_todo.ui.reader.ayahShareText
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * The translation feed (`Dest.Feed`, task L): one ayah per screen, the pages go vertically. The translation is the big text in the middle,
 * the Arabic above it is smaller and quiet (a tap on the page shows or hides it), "2:153" is under it, only the name of the surah is on top.
 * At the right edge: the vertical khatm indicator and up to four icons (listen, listen to the translation, share, open in the reader).
 * "Listen to the translation" reads the translation with the voice of the phone and goes on to the next ayah by itself. There are no hints
 * on the screen. Where the person stopped is saved and the feed goes on from there.
 */
@Composable
fun FeedScreen(
    route: Dest.Feed,
    onBack: () -> Unit,
    onOpenReader: (Dest.Reader) -> Unit,
) {
    val viewModel = koinViewModel<FeedViewModel>()
    val language = LocalAppLanguage.current
    val copy = rememberFeedCopy(language)
    LaunchedEffect(language) { viewModel.setLanguage(language) }

    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val colors = QhTheme.colors
    val toaster = LocalToaster.current
    val context = LocalContext.current
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    val start = remember(route) {
        if (route.surah > 0 && route.ayah > 0) FeedMath.indexOf(route.surah, route.ayah) else viewModel.ui.value.index
    }
    val pagerState = rememberPagerState(initialPage = start) { FeedMath.TOTAL }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { viewModel.onPage(it) }
    }

    // "Listen to the translation": the voice of the phone, ayah after ayah.
    val speaker = remember { FeedSpeaker(context) }
    DisposableEffect(speaker) { onDispose { speaker.shutdown() } }
    var reading by rememberSaveable { mutableStateOf(false) }
    val current = ui.current
    LaunchedEffect(reading, current) {
        if (!reading) return@LaunchedEffect
        val text = current?.translation
        if (current == null) return@LaunchedEffect // not loaded yet: this runs again when it is
        if (text == null) {
            reading = false
            return@LaunchedEffect
        }
        // The voice skips the footnote marks: "[2]" is not part of what the ayah says.
        val spoken = TranslationFootnotes.split(text).filterIsInstance<TranslationSegment.Plain>().joinToString("") { it.text }
        when (speaker.speak(spoken, ui.translationLanguage ?: language)) {
            SpeakResult.Done -> if (pagerState.currentPage < FeedMath.TOTAL - 1) {
                pagerState.animateScrollToPage(pagerState.currentPage + 1)
            } else {
                reading = false
            }

            SpeakResult.VoiceMissing -> {
                reading = false
                toaster.show(copy.voiceMissing, ToastKind.Error)
            }

            SpeakResult.Failed -> reading = false
        }
    }

    var touchingEdge by remember { mutableStateOf(false) }

    Box(
        Modifier
            .fillMaxSize()
            .background(colors.bg),
    ) {
        VerticalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = topInset + TopBarHeight, bottom = NextPeek),
            beyondViewportPageCount = 1,
            key = { it },
        ) { page ->
            FeedPage(
                ayah = ui.ayahs[page],
                ui = ui,
                isCurrent = page == pagerState.currentPage,
                copy = copy,
                onToggleArabic = viewModel::toggleArabic,
                onRetry = viewModel::retry,
            )
        }

        // The name of the surah, the only line on top; the arrow back at its side.
        Row(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = QhSpacing.x2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            QhIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = copy.back,
                onClick = onBack,
                filled = false,
            )
            Text(
                text = current?.surahName.orEmpty(),
                style = QhTheme.type.callout,
                color = colors.inkSecondary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = QhSpacing.x2),
            )
            // The same width as the arrow keeps the name in the middle.
            Box(Modifier.padding(end = QhSpacing.minTouch))
        }

        // Right edge: the actions and the vertical khatm indicator.
        Row(
            Modifier
                .align(Alignment.CenterEnd)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .fillMaxHeight(0.78f)
                .padding(end = QhSpacing.x1),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                Modifier.fillMaxHeight(),
                verticalArrangement = Arrangement.Center,
            ) {
                FeedActions(
                    enabled = current != null,
                    reading = reading,
                    copy = copy,
                    onListen = { current?.let(viewModel::listen) },
                    onToggleReading = {
                        reading = !reading
                        if (!reading) speaker.stop()
                    },
                    onShare = { current?.let { context.shareText(shareTextOf(it, language)) } },
                    onOpenReader = {
                        current?.let { onOpenReader(Dest.Reader(surah = it.surah, ayah = it.ayah, origin = Origin.LIST)) }
                    },
                )
            }
            FeedEdge(ui = ui, copy = copy, onTouching = { touchingEdge = it })
        }
        if (touchingEdge) {
            FeedEdgeBubble(
                ui = ui,
                copy = copy,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = QhSpacing.x1 + 28.dp + QhSpacing.minTouch + QhSpacing.x2),
            )
        }

        // The quiet offer to mark the khatm: only with a plan, only beyond what is marked, only on a tap.
        ui.khatmOfferPage?.let { page ->
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(bottom = QhSpacing.x4)
                    .background(colors.primaryContainer, QhTheme.shapes.full)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        viewModel.markKhatm { ok ->
                            toaster.show(if (ok) copy.khatmMarked else copy.khatmFailed, if (ok) ToastKind.Success else ToastKind.Error)
                        }
                    }
                    .padding(horizontal = QhSpacing.x4, vertical = QhSpacing.x3),
            ) {
                Text(text = copy.markKhatm(page), style = QhTheme.type.callout, color = colors.onPrimaryContainer)
            }
        }
    }
}

@Composable
private fun FeedActions(
    enabled: Boolean,
    reading: Boolean,
    copy: FeedCopy,
    onListen: () -> Unit,
    onToggleReading: () -> Unit,
    onShare: () -> Unit,
    onOpenReader: () -> Unit,
) {
    val tint = QhTheme.colors.inkSecondary
    QhIconButton(Icons.Rounded.Headphones, copy.listen, onListen, filled = false, enabled = enabled, tint = tint)
    QhIconButton(
        icon = if (reading) Icons.Rounded.Stop else Icons.Rounded.RecordVoiceOver,
        contentDescription = if (reading) copy.stopTranslation else copy.listenTranslation,
        onClick = onToggleReading,
        filled = false,
        enabled = enabled,
        tint = if (reading) QhTheme.colors.primary else tint,
    )
    QhIconButton(Icons.Rounded.Share, copy.share, onShare, filled = false, enabled = enabled, tint = tint)
    QhIconButton(Icons.Rounded.MenuBook, copy.openInReader, onOpenReader, filled = false, enabled = enabled, tint = tint)
}

@Composable
private fun FeedPage(
    ayah: FeedAyah?,
    ui: FeedUi,
    isCurrent: Boolean,
    copy: FeedCopy,
    onToggleArabic: () -> Unit,
    onRetry: () -> Unit,
) {
    val colors = QhTheme.colors
    val type = QhTheme.type
    val quranFamily = getQuranFontFamily()
    Box(
        Modifier
            .fillMaxSize()
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onToggleArabic)
            .padding(start = QhSpacing.screen, end = TextEndInset),
        contentAlignment = Alignment.Center,
    ) {
        if (ayah == null) {
            // The text of this surah is not there yet (it appears in a moment), or it could not be read.
            if (isCurrent && ui.translationMissing) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = copy.loadFailed, style = type.body, color = colors.inkSecondary, textAlign = TextAlign.Center)
                    Text(
                        text = copy.retry,
                        style = type.callout,
                        color = colors.primary,
                        modifier = Modifier
                            .clickable(onClick = onRetry)
                            .padding(QhSpacing.x3),
                    )
                }
            }
            return@Box
        }
        val size = ui.textSize
        Column(
            Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) { contentDescription = copy.ayah(ayah.reference) },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (ui.showArabic) {
                Text(
                    text = ayah.arabic,
                    style = type.quranBody(quranFamily, ARABIC_SIZE.sp),
                    color = colors.ink,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            val translation = ayah.translation
            val markColor = colors.inkSecondary
            Text(
                // The QuranEnc footnote marks small and raised, as in the reader; the characters stay as they are.
                text = if (translation != null) {
                    buildAnnotatedString { append(translation); styleFootnoteMarks(translation, markColor) }
                } else {
                    buildAnnotatedString { append(copy.noTranslation) }
                },
                style = type.body.copy(fontSize = (size * 1.35f).sp, lineHeight = (size * 1.35f * 1.5f).sp),
                color = if (translation != null) colors.ink else colors.inkTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = if (ui.showArabic) QhSpacing.x6 else 0.dp),
            )
            Text(
                text = ayah.reference,
                style = type.label,
                color = colors.inkTertiary,
                modifier = Modifier.padding(top = QhSpacing.x4),
            )
        }
    }
}

private fun shareTextOf(ayah: FeedAyah, language: tj.app.quran_todo.common.i18n.AppLanguage): String =
    ayahShareText(
        arabic = ayah.arabic,
        translation = ayah.translation,
        quranLabel = readerCopy(language).quranRef,
        surahNumber = ayah.surah,
        ayahNumberInSurah = ayah.ayah,
        surahName = ayah.surahName,
    )

private fun Context.shareText(text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    val chooser = Intent.createChooser(send, null)
    if (findActivity() == null) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    startActivity(chooser)
}

private tailrec fun Context.findActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private val TopBarHeight = 56.dp
private val NextPeek = 72.dp

/** Room kept free at the right of the text for the actions (48 dp) and the khatm indicator (28 dp). */
private val TextEndInset = 84.dp
private const val ARABIC_SIZE = 26
