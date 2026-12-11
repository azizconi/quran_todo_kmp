package tj.app.quran_todo.ui.ayah

import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwipeVertical
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import tj.app.quran_todo.common.analytics.AnalyticsValues
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.common.utils.getQuranFontFamily
import tj.app.quran_todo.ui.components.LocalToaster
import tj.app.quran_todo.ui.components.QhIconButton
import tj.app.quran_todo.ui.components.QhSheet
import tj.app.quran_todo.ui.components.ToastKind
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.haptics.LocalHaptics
import tj.app.quran_todo.ui.i18n.rememberReadingCopy
import tj.app.quran_todo.ui.i18n.readerCopy
import tj.app.quran_todo.ui.i18n.rememberReaderAaCopy
import tj.app.quran_todo.ui.i18n.rememberAyahActionsCopy
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.navigation.LocalWallpaperOpener
import tj.app.quran_todo.ui.quran.displayQuranText
import tj.app.quran_todo.ui.reader.components.SheetTitle
import tj.app.quran_todo.ui.reader.components.rememberSheetCloser
import tj.app.quran_todo.ui.i18n.rememberTranslationCopy
import tj.app.quran_todo.ui.settings.openLink
import tj.app.quran_todo.ui.similar.SimilarIcon
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme
import tj.app.quran_todo.ui.theme.rememberArabicSize

/** The pages of the sheet: the ayah with its actions, «Учить этот аят» and the note. */
private enum class AyahPage { Main, Learn, Note, Compare }

/**
 * The ONE sheet of an ayah for the text, the pages and «Листать» (stage 3): «Аль-Бакара · 255» with one line of the Arabic, three round buttons — «Слушать отсюда», «Закладка» (the ribbon fills, a success tick) and «Поделиться» (text, link) — and the
 * rows «Смысл и тафсир», «Учить этот аят», «Листать отсюда», «Заметка», «Похожие аяты». The sheet never navigates by itself: every
 * jump is a closure of [actions].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AyahSheet(
    surah: Int,
    ayah: Int,
    actions: AyahSheetActions,
    onDismiss: () -> Unit,
    viewModel: AyahSheetViewModel = koinViewModel(key = "ayah-$surah-$ayah") { parametersOf(surah, ayah) },
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val language = LocalAppLanguage.current
    val copy = rememberReadingCopy()
    val translationText = rememberTranslationCopy(language)
    val reader = remember(language) { readerCopy(language) }
    val colors = QhTheme.colors
    val haptics = LocalHaptics.current
    val toaster = LocalToaster.current
    val context = LocalContext.current
    val reduced = LocalReducedMotion.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val close = rememberSheetCloser(sheetState, onDismiss)
    var page by remember { mutableStateOf(AyahPage.Main) }
    var shareOpen by remember { mutableStateOf(false) }
    var cardOpen by rememberSaveable { mutableStateOf(false) }
    val aa = rememberReaderAaCopy()
    val compare = rememberAyahActionsCopy()
    val openWallpaper = LocalWallpaperOpener.current

    val arabicSize = rememberArabicSize(24f)
    val quranFamily = getQuranFontFamily()
    val type = QhTheme.type
    val arabicStyle = remember(type, quranFamily, arabicSize) { type.quranBody(quranFamily, arabicSize) }

    // The share card replaces this sheet (no sheet on a sheet): this one is taken off while the card is open, and closing the card ends both.
    if (!cardOpen) QhSheet(onDismiss = onDismiss, sheetState = sheetState, analyticsName = AnalyticsValues.SHEET_AYAH_ACTIONS) {
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                if (reduced) {
                    fadeIn(tween(150)) togetherWith fadeOut(tween(150))
                } else {
                    val forward = targetState.ordinal > initialState.ordinal
                    val shift: (Int) -> Int = { width -> if (forward) width / 5 else -width / 5 }
                    (slideInHorizontally(tween(260)) { shift(it) } + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(tween(200)) { -shift(it) } + fadeOut(tween(120)))
                }
            },
            label = "ayah-sheet-page",
        ) { current ->
            Column(
                Modifier
                    .heightIn(max = 640.dp)
                    .imePadding()
                    .verticalScroll(rememberScrollState()),
            ) {
                if (current == AyahPage.Main) {
                    // -- The ayah: «Аль-Бакара · 255» and one line of its Arabic; the whole text is in the reader ----------
                    Box(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(end = 48.dp)) {
                            SheetTitle(aa.ayahSheetTitle(ui.surahName, ayah))
                            if (ui.arabic.isNotEmpty()) {
                                Text(
                                    text = displayQuranText(ui.arabic),
                                    style = arabicStyle.copy(fontSize = 20.sp, lineHeight = 40.sp),
                                    color = colors.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                        SheetCloseButton(label = aa.close, onClick = tracked("ayah_sheet_close", close), modifier = Modifier.align(Alignment.TopEnd))
                    }

                    // -- Three round buttons, one after another (№20) -------------------------------------------------
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(top = QhSpacing.x4),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        Cascade(0) {
                            RoundAction(
                                label = copy.listenHere,
                                haptic = HapticKind.Tick,
                                onClick = tracked("ayah_sheet_log") {
                                    viewModel.log(AnalyticsValues.AYAH_LISTEN_FROM_HERE)
                                    actions.onListenFrom(surah, ayah)
                                    close()
                                },
                            ) { tint -> Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = tint, modifier = Modifier.size(28.dp)) }
                        }
                        Cascade(40) {
                            RoundAction(
                                label = if (ui.bookmarked) copy.bookmarked else copy.bookmark,
                                active = ui.bookmarked,
                                onClick = tracked("ayah_sheet_silent") {
                                    // «Успех» only when the ribbon is set; taking it off is silent.
                                    if (viewModel.toggleBookmark()) haptics.perform(HapticKind.Success)
                                },
                            ) { tint -> BookmarkRibbon(filled = ui.bookmarked, tint = tint) }
                        }
                        Cascade(80) {
                            val density = androidx.compose.ui.platform.LocalDensity.current
                            var shareAnchor by remember { mutableStateOf(60.dp) }
                            Box(Modifier.onSizeChanged { shareAnchor = with(density) { it.width.toDp() } }) {
                                RoundAction(
                                    label = copy.share,
                                    onClick = tracked("ayah_sheet_share_open") { shareOpen = true },
                                ) { tint -> Icon(Icons.Rounded.Share, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp)) }
                                ShareMenu(
                                    expanded = shareOpen,
                                    anchorWidth = shareAnchor,
                                    copy = copy,
                                    onImage = {
                                        shareOpen = false
                                        viewModel.log(AnalyticsValues.AYAH_SHARE)
                                        cardOpen = true
                                    },
                                    onText = {
                                        shareOpen = false
                                        viewModel.log(AnalyticsValues.AYAH_SHARE)
                                        context.shareAyahText(viewModel.shareText(language))
                                    },
                                    onLink = {
                                        shareOpen = false
                                        viewModel.log(AnalyticsValues.AYAH_SHARE)
                                        context.shareAyahText(viewModel.shareLink())
                                    },
                                    onDismiss = { shareOpen = false },
                                    onWallpaper = openWallpaper?.let { open ->
                                        {
                                            shareOpen = false
                                            viewModel.log(AnalyticsValues.AYAH_SHARE)
                                            open(surah, ayah)
                                            close()
                                        }
                                    },
                                )
                            }
                        }
                    }

                    // -- The rows: a white card, one calm tile colour for all rows (the order of the mockup) ---------------------------
                    Spacer(Modifier.height(QhSpacing.x1))
                    SheetRowsCard {
                        ColorRow(Icons.AutoMirrored.Rounded.MenuBook, copy.meaningTafsir, onClick = tracked("ayah_sheet_log_2") {
                            viewModel.log(AnalyticsValues.AYAH_TAFSIR)
                            actions.onOpenTafsir(surah, ayah)
                            close()
                        })
                        ColorRow(Icons.Rounded.Translate, compare.compareTranslations, onClick = tracked("ayah_sheet_compare") { page = AyahPage.Compare })
                        ColorRow(
                            Icons.Rounded.School, copy.learnThis,
                            detail = ui.stateLine.takeIf { ui.learn != LearnState.NOT_IN_PLAN },
                            onClick = tracked("ayah_sheet_page") { page = AyahPage.Learn },
                        )
                        ColorRow(Icons.Rounded.SwipeVertical, copy.scrollFrom, onClick = tracked("ayah_sheet_scroll_from") {
                            actions.onScrollFrom(surah, ayah)
                            close()
                        })
                        actions.memoryFromHere?.let { memory ->
                            // «По памяти отсюда»: starts at exactly this ayah; the end (page, surah, juz) is the person's pick.
                            var endsOpen by remember { mutableStateOf(false) }
                            Box {
                                ColorRow(Icons.Rounded.VisibilityOff, memory.label, onClick = tracked("ayah_memory_from_here") { endsOpen = true })
                                DropdownMenu(expanded = endsOpen, onDismissRequest = { endsOpen = false }) {
                                    memory.ends.forEach { (end, label) ->
                                        DropdownMenuItem(
                                            text = { Text(label) },
                                            onClick = tracked("ayah_memory_" + end.name.lowercase()) {
                                                endsOpen = false
                                                memory.start(surah, ayah, end)
                                                close()
                                            },
                                        )
                                    }
                                }
                            }
                        }
                        ColorRow(
                            icon = Icons.AutoMirrored.Rounded.StickyNote2,
                                            title = copy.note,
                            detail = ui.note.takeIf { it.isNotBlank() },
                            onClick = tracked("ayah_sheet_page_2") { page = AyahPage.Note },
                            last = ui.similarCount <= 0 && ui.reportUrl == null,
                        )
                        if (ui.similarCount > 0) {
                            ColorRow(SimilarIcon, copy.similar(ui.similarCount), onClick = tracked("ayah_sheet_log_3") {
                                viewModel.log(AnalyticsValues.AYAH_SIMILAR)
                                actions.onOpenSimilar(surah, ayah)
                                close()
                            }, last = ui.reportUrl == null)
                        }
                        // Only for a QuranEnc edition: its page of this ayah has QuranEnc's own form for remarks.
                        ui.reportUrl?.let { url ->
                            ColorRow(Icons.Rounded.Flag, translationText.reportError, onClick = tracked("ayah_sheet_log_4") {
                                viewModel.log(AnalyticsValues.AYAH_REPORT_TRANSLATION)
                                openLink(context, url)
                            }, last = true)
                        }
                    }
                } else {
                    // -- A page: back arrow and its title -------------------------------------------------------------
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        QhIconButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = reader.back,
                            onClick = tracked("ayah_sheet_page_3") { page = AyahPage.Main },
                            filled = false,
                            modifier = Modifier.offset(x = (-12).dp),
                        )
                        Text(
                            text = when (current) {
                                AyahPage.Learn -> copy.learnThis
                                AyahPage.Compare -> compare.compareTranslations
                                else -> copy.note
                            },
                            style = QhTheme.type.title1,
                            color = colors.ink,
                            modifier = Modifier.semantics { heading() },
                        )
                    }
                    Spacer(Modifier.height(QhSpacing.x2))
                    if (current == AyahPage.Compare) {
                        CompareTranslationsPage(surah = surah, ayah = ayah, copy = compare, onUsed = close)
                    } else if (current == AyahPage.Learn) {
                        if (ui.learn == LearnState.NOT_IN_PLAN) {
                            androidx.compose.runtime.LaunchedEffect(Unit) { viewModel.logKnownSheetOpened() }
                        }
                        AyahLearnPage(
                            ui = ui,
                            copy = copy,
                            onLearnFromSurah = {
                                viewModel.learnFromSurah()
                                close()
                            },
                            onMarkKnown = {
                                viewModel.markKnown()
                                close()
                            },
                            onMarkKnownUpTo = {
                                viewModel.markKnownUpTo()
                                close()
                            },
                            surah = surah,
                            ayah = ayah,
                            onForget = {
                                viewModel.forget()
                                close()
                            },
                            onCheckFromHere = actions.onCheckFromHere?.let { check ->
                                {
                                    viewModel.log(AnalyticsValues.AYAH_CHECK_FROM_HERE)
                                    check(surah, ayah)
                                    close()
                                }
                            },
                            checkFromHereLabel = actions.checkFromHereLabel,
                            checkFromHereEvent = actions.checkFromHereEvent,
                        )
                    } else {
                        androidx.compose.runtime.key(ui.loaded) { NoteEditor(
                            initial = ui.note,
                            copy = reader,
                            onSave = { text ->
                                viewModel.saveNote(text)
                                toaster.show(if (text.isBlank()) reader.noteRemoved else reader.noteSaved, ToastKind.Success)
                            },
                            onSavedAndClose = close,
                        ) }
                    }
                }
            }
        }
    }

    if (cardOpen) {
        // The card needs the Arabic of the ayah; until it is loaded the picker has nothing to draw, so it does not open.
        val content = viewModel.shareCardContent()
        if (content == null) {
            cardOpen = false
        } else {
            ShareCardSheet(
                content = content,
                onDismiss = {
                    cardOpen = false
                    onDismiss()
                },
                onText = {
                    viewModel.log(AnalyticsValues.AYAH_SHARE)
                    context.shareAyahText(viewModel.shareText(language))
                },
                textLabel = copy.shareText,
            )
        }
    }
}
