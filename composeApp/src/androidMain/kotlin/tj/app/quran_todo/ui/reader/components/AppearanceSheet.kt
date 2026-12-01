package tj.app.quran_todo.ui.reader.components

import tj.app.quran_todo.common.analytics.tracked
import tj.app.quran_todo.common.analytics.trackedValue
import tj.app.quran_todo.ui.translation.FootnoteText
import tj.app.quran_todo.ui.reader.ReadingLineHeights
import tj.app.quran_todo.ui.i18n.rememberReaderVoiceCopy
import tj.app.quran_todo.ui.components.QhNavRow
import tj.app.quran_todo.ui.components.QhIconButton
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Add
import tj.app.quran_todo.common.settings.ReadingSizes
import tj.app.quran_todo.common.analytics.AnalyticsValues
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.StickyNote2
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import org.koin.compose.koinInject
import tj.app.quran_todo.common.settings.LocalAppSettings
import tj.app.quran_todo.common.settings.LocalAppSettingsSetter
import tj.app.quran_todo.common.settings.SurahReaderPreferences
import tj.app.quran_todo.common.theme.LocalReadingFontStyle
import tj.app.quran_todo.common.theme.LocalReadingFontStyleSetter
import tj.app.quran_todo.common.theme.LocalThemeMode
import tj.app.quran_todo.common.theme.ReadingFontStyle
import tj.app.quran_todo.common.theme.ThemeMode
import tj.app.quran_todo.common.utils.getQuranFontFamily
import tj.app.quran_todo.ui.components.QhCard
import tj.app.quran_todo.ui.components.QhRowDivider
import tj.app.quran_todo.ui.components.QhSectionHeader
import tj.app.quran_todo.ui.components.QhSegmentedControl
import tj.app.quran_todo.ui.components.QhSheet
import tj.app.quran_todo.ui.components.QhSlider
import tj.app.quran_todo.ui.components.QhSwitchRow
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.i18n.GoToCopy
import tj.app.quran_todo.ui.i18n.ReaderCopy
import tj.app.quran_todo.ui.similar.SimilarIcon
import tj.app.quran_todo.ui.i18n.rememberGoToCopy
import tj.app.quran_todo.ui.i18n.rememberSettingsCopy
import tj.app.quran_todo.ui.motion.AnimatedCounter
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.orSnap
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.motion.rememberThemeSwitcher
import tj.app.quran_todo.ui.motion.themeRevealOriginTracker
import tj.app.quran_todo.ui.reader.BismillahText
import tj.app.quran_todo.ui.reader.ReaderView
import tj.app.quran_todo.ui.i18n.ReadingCopy
import tj.app.quran_todo.ui.i18n.rememberReadingCopy
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SwipeVertical
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import tj.app.quran_todo.ui.i18n.rememberReaderAaCopy
import androidx.compose.foundation.layout.heightIn
import tj.app.quran_todo.ui.settings.ThemeSegments
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.tajweed.TajweedSettingsRows
import tj.app.quran_todo.ui.similar.SimilarMarksSwitchRow
import tj.app.quran_todo.ui.words.WordMeaningsSwitchRow
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.translation.TranslationEditionRow
import tj.app.quran_todo.ui.theme.QhTheme
import tj.app.quran_todo.ui.settings.shortName
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.quran.displayQuranText
import tj.app.quran_todo.ui.tajweed.TajweedArabicText

private const val MinFontSize = ReadingSizes.MIN
private const val MaxFontSize = ReadingSizes.MAX

/**
 * "Aa": a live preview of the text, its size (22-40, the list behind the sheet changes as the thumb
 * moves), a carousel of Arabic fonts, the translation, word highlight, tajweed colours (with "What the colours mean"), light/dark and
 * keep-screen-on. Everything applies at once through the app root's setters.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearanceSheet(
    previewArabic: String,
    prefs: SurahReaderPreferences,
    copy: ReaderCopy,
    /** The view of the reading (stage 3): the four stored ones and, as the fifth row, «По одному аяту» (a jump into «Листать»). */
    view: ReaderView,
    onView: (ReaderView) -> Unit,
    onOneByOne: () -> Unit,
    onDismiss: () -> Unit,
    /** UX26-J: the translation of the same ayah as [previewArabic] (null: none yet), shown under it at its own size. */
    previewTranslation: String? = null,
    /** UX26-J: «Текст и шрифт…» opens the screen of E (`Dest.TextSize`); the sheet closes first. */
    onOpenTextSize: () -> Unit = {},
    /** Where the preview ayah sits, so the preview can colour it with tajweed like the list does (0: unknown, plain text). */
    previewSurah: Int = 0,
    previewAyah: Int = 0,
) {
    val voice = rememberReaderVoiceCopy()
    val reading = rememberReadingCopy()
    val colors = QhTheme.colors
    val settings = LocalAppSettings.current
    val setSettings = LocalAppSettingsSetter.current
    val themeMode = LocalThemeMode.current
    val themeSwitcher = rememberThemeSwitcher()
    val uiPrefs = koinInject<UiPrefs>()
    val followsSystem by uiPrefs.themeFollowsSystem.collectAsState()
    val settingsCopy = rememberSettingsCopy()
    val goTo = rememberGoToCopy()
    val keepScreenOn by uiPrefs.keepScreenOn.collectAsState()
    val highlightWords by uiPrefs.highlightWords.collectAsState()
    val translationSize by uiPrefs.translationTextSize.collectAsState()
    var translationSlider by remember { mutableFloatStateOf(translationSize.toFloat()) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Everything on the main page is a draft until «Готово» (as on iOS): the sliders and the view tile only change the preview.
    // A swipe down or Back throws the draft away, so nothing behind the sheet moves while the thumb does.
    var sliderValue by remember { mutableFloatStateOf(settings.readingFontSize.coerceIn(MinFontSize, MaxFontSize).toFloat()) }
    val size = sliderValue.roundToInt().coerceIn(MinFontSize, MaxFontSize)
    var draftView by remember { mutableStateOf<ReaderView?>(null) }
    val shownView = draftView ?: view
    val draftTranslationSize = translationSlider.roundToInt()

    val aa = rememberReaderAaCopy()
    val close = rememberSheetCloser(sheetState, onDismiss)
    // Two pages: the main one is what the mockup shows; «Шрифт и тема» opens the page with everything else.
    var morePage by remember { mutableStateOf(false) }

    // «Готово»: the draft is written once. «Страницы» leaves for the mushaf, the caller closes the sheet then.
    val apply = {
        if (size != settings.readingFontSize) setSettings(settings.copy(readingFontSize = size))
        if (draftTranslationSize != translationSize) uiPrefs.setTranslationTextSize(draftTranslationSize)
        if (shownView != view) onView(shownView)
        if (shownView != ReaderView.PAGES || shownView == view) close()
    }
    // One fixed height that holds every control, so the sheet never jumps when the draft changes.
    val sheetHeight = (LocalConfiguration.current.screenHeightDp * 0.88f).dp

    QhSheet(onDismiss = onDismiss, sheetState = sheetState, analyticsName = AnalyticsValues.SHEET_APPEARANCE) {
        Column(Modifier.height(sheetHeight)) {
        Column(
            Modifier
                .weight(1f)
                // The sheet is its own window: the root never sees the finger that hits the theme control.
                .themeRevealOriginTracker()
                .padding(top = QhSpacing.x1)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(QhSpacing.x4),
        ) {
            if (!morePage) {
                AaHeader(title = aa.title, closeLabel = aa.close, onClose = close)

                // The view of the reading: four tiles and a wide row that leaves for «Листать».
                ViewTiles(view = shownView, copy = reading, oneByOneLabel = aa.oneByOneRow, onView = { draftView = it }, onOneByOne = onOneByOne)

                // Both rows always stay (the sheet does not jump); the one that does not apply to the draft view is dimmed and locked.
                Column(verticalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
                    val arabicOn = shownView != ReaderView.PAGES
                    SizeRow(
                        label = aa.arabicShort,
                        description = reading.arabicSize,
                        value = size,
                        range = MinFontSize..MaxFontSize,
                        sliderValue = sliderValue,
                        onSliderValue = { sliderValue = it },
                        onChange = {},
                        enabled = arabicOn,
                        modifier = Modifier.alpha(if (arabicOn) 1f else 0.4f),
                        element = "appearance_arabic_size_slider",
                    )
                    val translationOn = shownView.showsTranslation
                    SizeRow(
                        label = aa.translationShort,
                        description = reading.translationSize,
                        value = draftTranslationSize,
                        range = UiPrefs.MIN_TRANSLATION_TEXT_SIZE..UiPrefs.MAX_TRANSLATION_TEXT_SIZE,
                        sliderValue = translationSlider,
                        onSliderValue = { translationSlider = it },
                        onChange = {},
                        enabled = translationOn,
                        modifier = Modifier.alpha(if (translationOn) 1f else 0.4f),
                        element = "appearance_translation_size_slider",
                    )
                }
                AaPreview(
                    view = shownView,
                    arabic = previewArabic,
                    surah = previewSurah,
                    ayah = previewAyah,
                    arabicSize = size,
                    translation = previewTranslation,
                    translationSize = draftTranslationSize,
                )

                // Everything else lives one step further.
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = QhSpacing.minTouch)
                        .pressable(onClick = tracked("appearance_sheet_more_page") { morePage = true }, shape = QhTheme.shapes.md, role = Role.Button)
                        .padding(horizontal = QhSpacing.x1),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(aa.fontAndTheme, style = QhTheme.type.body, color = colors.ink, modifier = Modifier.weight(1f))
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.inkTertiary, modifier = Modifier.size(24.dp))
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    QhIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = copy.back,
                        onClick = tracked("appearance_sheet_more_page_2") { morePage = false },
                        filled = false,
                        modifier = Modifier.offset(x = (-12).dp),
                    )
                    SheetTitle(aa.fontAndTheme, Modifier.weight(1f))
                }

                // Font
                Column(verticalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
                    QhSectionHeader(copy.fontStyle)
                    FontCarousel()
                }

                // The edition of the translation (F4a): "Translation: Kuliev" opens the sheet of editions.
                QhCard(contentPadding = PaddingValues(0.dp)) {
                    TranslationEditionRow()
                }

                // The one place where the text of the whole app is set (E): the same sizes, the three quick choices, the font.
                QhCard(contentPadding = PaddingValues(0.dp)) {
                    QhNavRow(
                        title = reading.fontLink,
                        onClick = tracked("appearance_sheet_dismiss") {
                            onDismiss()
                            onOpenTextSize()
                        },
                        icon = Icons.Rounded.TextFields,
                    )
                }

                QhCard(contentPadding = PaddingValues(0.dp)) {
                    QhSwitchRow(
                        title = copy.highlightWords,
                        checked = highlightWords,
                        onCheckedChange = trackedValue("appearance_sheet_set_highlight_words", uiPrefs::setHighlightWords),
                    )
                    QhRowDivider(startIndent = QhSpacing.card)
                    // Tajweed colours (F3b): the switch, the state of the markup file and "What the colours mean".
                    TajweedSettingsRows()
                    QhRowDivider(startIndent = QhSpacing.card)
                    WordMeaningsSwitchRow() // F4b: "Word meanings (English)", off by default.
                    QhRowDivider(startIndent = QhSpacing.card)
                    SimilarMarksSwitchRow() // F6: "Similar verse marks", on by default.
                    QhRowDivider(startIndent = QhSpacing.card)
                    QhSwitchRow(
                        title = copy.keepScreenOn,
                        checked = keepScreenOn,
                        onCheckedChange = trackedValue("appearance_sheet_set_keep_screen_on", uiPrefs::setKeepScreenOn),
                    )
                }

                // Theme
                Column(verticalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
                    QhSectionHeader(copy.theme)
                    // The same Light / Dark / System control and preference as the settings screen.
                    ThemeSegments(
                        copy = settingsCopy,
                        selectedIndex = when {
                            followsSystem -> 2
                            themeMode == ThemeMode.DARK -> 1
                            else -> 0
                        },
                        onSelect = { index ->
                            when (index) {
                                0 -> themeSwitcher.switch(ThemeMode.LIGHT)
                                1 -> themeSwitcher.switch(ThemeMode.DARK)
                                else -> themeSwitcher.reveal { uiPrefs.setThemeFollowsSystem(true) }
                            }
                        },
                    )
                }

                MarksLegend(goTo)
            }
        }
        QhButton(
            text = aa.done,
            onClick = tracked("appearance_sheet_apply", apply),
            modifier = Modifier.fillMaxWidth().padding(top = QhSpacing.x2),
            haptic = HapticKind.Step,
        )
        }
    }
}

/**
 * A short preview of the draft, in a box of a fixed height (so the sheet never jumps): one line of the ayah in the reader's own face and
 * tajweed colours at the draft size, faded out at its end when it is cut; one line of its translation. A line the draft view does not show
 * is left out, «Страницы» shows a page icon.
 */
@Composable
private fun AaPreview(
    view: ReaderView,
    arabic: String,
    surah: Int,
    ayah: Int,
    arabicSize: Int,
    translation: String?,
    translationSize: Int,
) {
    val colors = QhTheme.colors
    val face = LocalReadingFontStyle.current
    val lineHeight = (arabicSize * ReadingLineHeights.factor(face)).sp
    val pages = view == ReaderView.PAGES
    Column(
        Modifier
            .fillMaxWidth()
            .height(132.dp)
            .clip(QhTheme.shapes.md)
            .background(colors.surfaceMuted)
            .padding(horizontal = QhSpacing.card, vertical = QhSpacing.x3),
        verticalArrangement = Arrangement.spacedBy(QhSpacing.x1, if (pages) Alignment.CenterVertically else Alignment.Top),
        horizontalAlignment = if (pages) Alignment.CenterHorizontally else Alignment.Start,
    ) {
        if (pages) {
            Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = colors.primary, modifier = Modifier.size(40.dp))
        } else {
            if (view.showsArabic) {
                val style = QhTheme.type.quranBody(getQuranFontFamily(), arabicSize.sp).copy(lineHeight = lineHeight)
                val text = arabic.ifBlank { BismillahText }
                // One line; a longer ayah is cut and fades at its end, the reader behind the sheet shows all of it.
                val fade = Modifier
                    .fillMaxWidth()
                    .heightIn(max = with(LocalDensity.current) { lineHeight.toDp() })
                    .clipToBounds()
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            // Arabic runs right to left: the line is cut, and fades, at its left end.
                            brush = Brush.horizontalGradient(0f to Color.Transparent, 0.15f to Color.Black),
                            blendMode = BlendMode.DstIn,
                        )
                    }
                if (surah > 0 && ayah > 0) {
                    TajweedArabicText(surah = surah, ayahInSurah = ayah, text = text, style = style, color = colors.ink, modifier = fade)
                } else {
                    Text(text = displayQuranText(text, face), style = style, color = colors.ink, modifier = fade)
                }
            }
            if (view.showsTranslation && !translation.isNullOrBlank()) {
                FootnoteText(
                    text = translation,
                    footnotes = null,
                    style = QhTheme.type.body.copy(fontSize = translationSize.sp, lineHeight = (translationSize * 1.4f).sp),
                    color = colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** The title of the sheet in the middle and the round close button on the right (the mockup). */
@Composable
private fun AaHeader(title: String, closeLabel: String, onClose: () -> Unit) {
    val colors = QhTheme.colors
    Box(Modifier.fillMaxWidth().heightIn(min = QhSpacing.minTouch), contentAlignment = Alignment.Center) {
        SheetTitle(title, Modifier.padding(horizontal = QhSpacing.minTouch))
        Box(Modifier.align(Alignment.CenterEnd)) {
            Box(
                Modifier
                    .size(QhSpacing.minTouch)
                    .clip(CircleShape)
                    .background(colors.surfaceMuted)
                    .pressable(onClick = tracked("aa_header_close", onClose), shape = CircleShape, role = Role.Button, onClickLabel = closeLabel)
                    .semantics { contentDescription = closeLabel },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.ink, modifier = Modifier.size(20.dp))
            }
        }
    }
}

/**
 * The four views as tiles in two columns (icon over a caption, the chosen one green) and under them the wide row «По одному аяту · Листать»,
 * which is not a view but a jump into «Листать».
 */
@Composable
private fun ViewTiles(
    view: ReaderView,
    copy: ReadingCopy,
    oneByOneLabel: String,
    onView: (ReaderView) -> Unit,
    onOneByOne: () -> Unit,
) {
    val colors = QhTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ReaderView.Offered.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { option ->
                    ViewTile(
                        option = option,
                        label = copy.view(option),
                        selected = option == view,
                        onClick = tracked("view_tiles_view") { onView(option) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(QhTheme.shapes.lg)
                .background(colors.surfaceMuted)
                .pressable(onClick = tracked("view_tiles_one_by_one", onOneByOne), shape = QhTheme.shapes.lg, role = Role.Button)
                .padding(horizontal = QhSpacing.x4, vertical = QhSpacing.x2),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3),
        ) {
            Icon(Icons.Rounded.SwipeVertical, contentDescription = null, tint = colors.primary, modifier = Modifier.size(24.dp))
            Text(oneByOneLabel, style = QhTheme.type.body, fontWeight = FontWeight.SemiBold, color = colors.ink)
        }
    }
}

@Composable
private fun ViewTile(option: ReaderView, label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = QhTheme.colors
    val shape = QhTheme.shapes.lg
    val tint = if (selected) colors.primary else colors.inkSecondary
    Column(
        modifier
            .heightIn(min = 84.dp)
            .clip(shape)
            .background(if (selected) colors.primaryContainer else colors.surfaceMuted)
            .border(2.dp, if (selected) colors.primary else Color.Transparent, shape)
            .pressable(onClick = onClick, haptic = HapticKind.Segment, shape = shape, role = Role.RadioButton)
            .semantics { this.selected = selected }
            .padding(horizontal = QhSpacing.x2, vertical = QhSpacing.x2),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(QhSpacing.x1, Alignment.CenterVertically),
    ) {
        Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
            when (option) {
                ReaderView.ARABIC_TRANSLATION -> Icon(Icons.Rounded.Translate, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
                ReaderView.TRANSLATION -> Icon(Icons.AutoMirrored.Rounded.Notes, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
                ReaderView.ARABIC -> Text("ع", style = QhTheme.type.title1, color = tint, maxLines = 1)
                ReaderView.PAGES -> Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
            }
        }
        Text(label, style = QhTheme.type.label, color = colors.ink, textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold)
    }
}

/** "Арабский  ——o——  24": the label, a slider and the number; the name of the slider for a screen reader is [description]. */
@Composable
private fun SizeRow(
    label: String,
    description: String,
    value: Int,
    range: IntRange,
    sliderValue: Float,
    onSliderValue: (Float) -> Unit,
    onChange: (Int) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    element: String = "size",
) {
    val colors = QhTheme.colors
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
        Text(label, style = QhTheme.type.body, color = colors.ink, modifier = Modifier.widthIn(min = 76.dp, max = 120.dp))
        QhSlider(
            value = sliderValue,
            onValueChange = { raw ->
                onSliderValue(raw)
                onChange(raw.roundToInt().coerceIn(range.first, range.last))
            },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            steps = range.last - range.first - 1,
            enabled = enabled,
            element = element,
            modifier = Modifier
                .weight(1f)
                .semantics { contentDescription = description },
        )
        AnimatedCounter(value = value, style = QhTheme.type.title2, color = colors.ink)
    }
}

@Composable
internal fun ViewRow(text: String, selected: Boolean, onClick: () -> Unit) {
    val colors = QhTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .pressable(onClick = onClick, haptic = HapticKind.Segment, role = Role.RadioButton)
            .semantics { this.selected = selected }
            .padding(horizontal = QhSpacing.card),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = QhTheme.type.body, color = colors.ink, modifier = Modifier.weight(1f))
        if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.primary, modifier = Modifier.size(22.dp))
    }
}

/** Seven cards, each with "بِسْمِ ٱللَّهِ" in its own font; the chosen one is raised. Snaps to a card. */
@Composable
private fun FontCarousel() {
    val current = LocalReadingFontStyle.current
    val setStyle = LocalReadingFontStyleSetter.current
    val entries = ReadingFontStyle.entries
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = entries.indexOf(current).coerceAtLeast(0))
    LazyRow(
        state = listState,
        flingBehavior = rememberSnapFlingBehavior(listState),
        horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3),
        contentPadding = PaddingValues(vertical = QhSpacing.x2),
    ) {
        items(entries, key = { it.storageValue }) { style ->
            FontCard(
                style = style,
                // The short family name ("Amiri", "Naskh"), as on iOS: the full one does not fit a 132 dp card and was cut.
                label = style.shortName(),
                selected = style == current,
                onClick = tracked("font_carousel_set_style") { if (style != current) setStyle(style) },
            )
        }
    }
}

@Composable
private fun FontCard(style: ReadingFontStyle, label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = QhTheme.colors
    val shape = QhTheme.shapes.lg
    val lift by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = QhMotion.snappy<Float>().orSnap(),
        label = "font-card",
    )
    Column(
        Modifier
            .width(132.dp)
            .graphicsLayer {
                val scale = 1f + 0.05f * lift
                scaleX = scale
                scaleY = scale
            }
            .pressable(onClick = onClick, haptic = HapticKind.Segment, shape = shape, role = Role.RadioButton)
            .semantics { this.selected = selected }
            .clip(shape)
            .background(if (selected) colors.primaryContainer else colors.readerBg)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) colors.primary else colors.hairline, shape)
            .padding(horizontal = QhSpacing.x3, vertical = QhSpacing.x3),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "بِسْمِ ٱللَّهِ",
            style = QhTheme.type.quranInline(getQuranFontFamily(style), 22.sp),
            color = colors.ink,
            maxLines = 1,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(QhSpacing.x1))
        Text(
            text = label,
            style = QhTheme.type.label,
            color = if (selected) colors.onPrimaryContainer else colors.inkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * "Ayah marks" (Ч8): what the small signs next to an ayah in the list mean. The signs are drawn the way the rows draw them: the
 * terracotta dot of a hard ayah, the two rings of similar ayahs and the gold note mark.
 */
@Composable
private fun MarksLegend(copy: GoToCopy) {
    val colors = QhTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
        QhSectionHeader(copy.legendTitle)
        LegendRow(copy.legendHard) {
            Box(Modifier.size(10.dp).background(colors.due, CircleShape))
        }
        LegendRow(copy.legendSimilar) {
            Icon(SimilarIcon, contentDescription = null, tint = colors.inkSecondary, modifier = Modifier.size(22.dp))
        }
        LegendRow(copy.legendNote) {
            Icon(Icons.AutoMirrored.Rounded.StickyNote2, contentDescription = null, tint = colors.gold, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun LegendRow(text: String, mark: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(36.dp), contentAlignment = Alignment.Center) { mark() }
        Text(text, style = QhTheme.type.body, color = QhTheme.colors.inkSecondary, modifier = Modifier.padding(start = QhSpacing.x2))
    }
}

/** Fades the last third of the content out when [cut]: the sign that the preview shows only the start of the ayah. */
private fun Modifier.fadeBottomWhen(cut: Boolean): Modifier = if (!cut) this else this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        drawRect(
            brush = Brush.verticalGradient(0.65f to Color.Black, 1f to Color.Transparent),
            blendMode = BlendMode.DstIn,
        )
    }

