package tj.app.quran_todo.ui.feed

import tj.app.quran_todo.ui.quran.displayQuranText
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.common.settings.LocalAppSettings
import tj.app.quran_todo.common.utils.getQuranFontFamily
import tj.app.quran_todo.data.translation.TranslationFootnotes
import tj.app.quran_todo.data.translation.TranslationSegment
import tj.app.quran_todo.ui.components.LocalToaster
import tj.app.quran_todo.ui.components.QhIconButton
import tj.app.quran_todo.ui.components.ToastKind
import tj.app.quran_todo.ui.features.FeatureDetailSheet
import tj.app.quran_todo.ui.features.FeatureId
import tj.app.quran_todo.ui.i18n.FeedCopy
import tj.app.quran_todo.ui.i18n.readerCopy
import tj.app.quran_todo.ui.i18n.rememberFeedCopy
import tj.app.quran_todo.ui.i18n.rememberGoToCopy
import tj.app.quran_todo.ui.navigation.Dest
import tj.app.quran_todo.ui.navigation.Origin
import tj.app.quran_todo.ui.reader.ayahShareText
import tj.app.quran_todo.ui.reader.components.GoToSheet
import tj.app.quran_todo.ui.reader.components.GoToSurah
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme
import tj.app.quran_todo.ui.translation.styleFootnoteMarks

/**
 * «Meanings: ayah by ayah» (`Dest.Feed`, the former translation feed): one ayah per screen, the pages go vertically.
 *
 * The screen says where it is and what it can do, so it needs no explanation sheet:
 * - the title is a button with the surah name and the place under it («2:255 · juz 3 · 12 %»); it opens the picker of the surah and
 *   the ayah (the same sheet as «Go to» of the reader), and opens it at once when the route asks for it (`Dest.Feed.pick`);
 * - the bar at the bottom has four labelled actions: listen, the translation aloud, share, and «in the text» (the reader);
 * - «⋯» has «mark the khatm up to page N» and «how it works»;
 * - two buttons do what the swipe does.
 *
 * It starts on the ayah of the route, or where the person stopped last time, or at 1:1 on a first use ([FeedViewModel.start]).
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
    LaunchedEffect(route) { viewModel.start(route.surah.takeIf { it > 0 }, route.ayah.takeIf { it > 0 }, route.pick) }

    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val colors = QhTheme.colors
    val toaster = LocalToaster.current
    val context = LocalContext.current
    val place = ui.place

    val start = remember(route) {
        if (route.surah > 0) FeedMath.indexOf(route.surah, route.ayah.coerceAtLeast(1)) else viewModel.ui.value.index
    }
    val pagerState = rememberPagerState(initialPage = start) { FeedMath.TOTAL }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { viewModel.onPage(it) }
    }
    // The picker (or a link) moved the place: the pager follows.
    LaunchedEffect(ui.index) {
        if (pagerState.currentPage != ui.index && !pagerState.isScrollInProgress) pagerState.scrollToPage(ui.index)
    }

    // "Translation aloud": the voice of the phone, ayah after ayah.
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

    var menuOpen by rememberSaveable { mutableStateOf(false) }
    var showHow by rememberSaveable { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .background(colors.bg),
    ) {
        FeedTopBar(
            copy = copy,
            surahName = place.surahName,
            placeLine = copy.place(place.reference, place.juz, place.percent),
            menuOpen = menuOpen,
            khatmPage = ui.khatmOfferPage,
            showArabic = ui.showArabic,
            onToggleArabic = {
                menuOpen = false
                viewModel.toggleArabic()
            },
            onClose = onBack,
            onPick = viewModel::openPicker,
            onMenu = { menuOpen = it },
            onMarkKhatm = {
                menuOpen = false
                viewModel.markKhatm { ok ->
                    toaster.show(if (ok) copy.khatmMarked else copy.khatmFailed, if (ok) ToastKind.Success else ToastKind.Error)
                }
            },
            onHow = {
                menuOpen = false
                showHow = true
            },
        )

        Box(Modifier.weight(1f)) {
            VerticalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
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
            // What the swipe does, as buttons.
            Column(Modifier.align(Alignment.CenterEnd).padding(end = QhSpacing.x1)) {
                QhIconButton(
                    icon = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = copy.previousAyah,
                    onClick = { goBy(viewModel, ui.index - 1) },
                    filled = false,
                    enabled = ui.index > 0,
                    tint = colors.inkSecondary,
                )
                QhIconButton(
                    icon = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = copy.nextAyah,
                    onClick = { goBy(viewModel, ui.index + 1) },
                    filled = false,
                    enabled = ui.index < FeedMath.TOTAL - 1,
                    tint = colors.inkSecondary,
                )
            }
        }

        FeedBottomBar(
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

    if (ui.picking) {
        val goToCopy = rememberGoToCopy(language)
        val surahs = remember(ui.surahNames) {
            ui.surahNames.map { GoToSurah(number = it.number, name = it.name, alternatives = it.alternatives, arabic = it.arabic) }
        }
        GoToSheet(
            surahs = surahs.ifEmpty { (1..114).map { GoToSurah(number = it, name = "№ $it") } },
            currentSurah = place.surah,
            copy = goToCopy,
            onGoTo = { target -> viewModel.onPicked(target.surah, target.ayah) },
            onDismiss = viewModel::closePicker,
        )
    }
    if (showHow) {
        FeatureDetailSheet(id = FeatureId.MEANINGS, onDismiss = { showHow = false }, onOpen = null)
    }
}

/** Moves the feed to the ayah at [index]; the pager follows [FeedUi.index]. */
private fun goBy(viewModel: FeedViewModel, index: Int) {
    val position = FeedMath.positionOf(index)
    viewModel.jumpTo(position.surah, position.ayah)
}

@Composable
private fun FeedTopBar(
    copy: FeedCopy,
    surahName: String,
    placeLine: String,
    menuOpen: Boolean,
    khatmPage: Int?,
    showArabic: Boolean,
    onToggleArabic: () -> Unit,
    onClose: () -> Unit,
    onPick: () -> Unit,
    onMenu: (Boolean) -> Unit,
    onMarkKhatm: () -> Unit,
    onHow: () -> Unit,
) {
    val colors = QhTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = QhSpacing.x2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        QhIconButton(icon = Icons.Rounded.Close, contentDescription = copy.close, onClick = onClose, filled = false)
        // The place and the way to change it: a button with the name of the surah, never a bare title.
        Column(
            Modifier
                .weight(1f)
                .padding(horizontal = QhSpacing.x1)
                .clip(QhTheme.shapes.md)
                .clickable(role = Role.Button, onClickLabel = copy.choosePlace, onClick = onPick)
                .heightIn(min = QhSpacing.minTouch)
                .padding(horizontal = QhSpacing.x2, vertical = QhSpacing.x1),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = surahName,
                    style = QhTheme.type.title2,
                    color = colors.ink,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = colors.inkSecondary, modifier = Modifier.size(24.dp))
            }
            Text(text = placeLine, style = QhTheme.type.label, color = colors.inkSecondary, textAlign = TextAlign.Center)
        }
        Box {
            QhIconButton(icon = Icons.Rounded.MoreVert, contentDescription = copy.menu, onClick = { onMenu(true) }, filled = false)
            DropdownMenu(expanded = menuOpen, onDismissRequest = { onMenu(false) }) {
                if (khatmPage != null) {
                    DropdownMenuItem(text = { Text(copy.markKhatm(khatmPage), style = QhTheme.type.body) }, onClick = onMarkKhatm)
                }
                DropdownMenuItem(
                    text = { Text(copy.arabicText, style = QhTheme.type.body) },
                    onClick = onToggleArabic,
                    trailingIcon = { if (showArabic) Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.primary) },
                )
                DropdownMenuItem(text = { Text(copy.howItWorks, style = QhTheme.type.body) }, onClick = onHow)
            }
        }
    }
}

/** The four actions with their names; they replace the column of bare icons. */
@Composable
private fun FeedBottomBar(
    enabled: Boolean,
    reading: Boolean,
    copy: FeedCopy,
    onListen: () -> Unit,
    onToggleReading: () -> Unit,
    onShare: () -> Unit,
    onOpenReader: () -> Unit,
) {
    val colors = QhTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .background(colors.surface),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.hairline),
        )
        Row(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = QhSpacing.x1),
        ) {
            BarAction(Icons.Rounded.Headphones, copy.listen, enabled, false, onListen, Modifier.weight(1f))
            BarAction(
                icon = if (reading) Icons.Rounded.Stop else Icons.Rounded.RecordVoiceOver,
                label = if (reading) copy.stopTranslation else copy.listenTranslation,
                enabled = enabled,
                active = reading,
                onClick = onToggleReading,
                modifier = Modifier.weight(1f),
            )
            BarAction(Icons.Rounded.Share, copy.share, enabled, false, onShare, Modifier.weight(1f))
            BarAction(Icons.AutoMirrored.Rounded.MenuBook, copy.openInReader, enabled, false, onOpenReader, Modifier.weight(1f))
        }
    }
}

@Composable
private fun BarAction(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = QhTheme.colors
    val tint = when {
        !enabled -> colors.inkTertiary
        active -> colors.primary
        else -> colors.inkSecondary
    }
    Column(
        modifier
            .heightIn(min = 56.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = QhSpacing.x1, vertical = QhSpacing.x2),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
        Text(text = label, style = QhTheme.type.label, color = tint, textAlign = TextAlign.Center)
    }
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
    val arabicSize = LocalAppSettings.current.readingFontSize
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
                            .heightIn(min = QhSpacing.minTouch)
                            .padding(QhSpacing.x3),
                    )
                }
            }
            return@Box
        }
        val size = ui.textSize
        // A long ayah at a large size scrolls inside its page instead of being cut.
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .semantics(mergeDescendants = true) { contentDescription = copy.ayah(ayah.reference) },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (ui.showArabic) {
                Text(
                    text = displayQuranText(ayah.arabic),
                    style = type.quranBody(quranFamily, arabicSize.sp),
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
                modifier = Modifier.padding(top = QhSpacing.x4, bottom = QhSpacing.x4),
            )
        }
    }
}

private fun shareTextOf(ayah: FeedAyah, language: AppLanguage): String =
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

/** Room kept free at the right of the text for the two buttons of the swipe (48 dp). */
private val TextEndInset = 56.dp
