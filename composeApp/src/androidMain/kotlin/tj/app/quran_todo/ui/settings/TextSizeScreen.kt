package tj.app.quran_todo.ui.settings

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import tj.app.quran_todo.common.analytics.tracked
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.common.settings.LocalAppSettings
import tj.app.quran_todo.common.settings.LocalAppSettingsSetter
import tj.app.quran_todo.common.settings.ReadingSizes
import tj.app.quran_todo.common.theme.LocalReadingFontStyle
import tj.app.quran_todo.common.theme.LocalReadingFontStyleSetter
import tj.app.quran_todo.common.theme.ReadingFontStyle
import tj.app.quran_todo.common.utils.getQuranFontFamily
import tj.app.quran_todo.data.translation.TranslationChoice
import tj.app.quran_todo.ui.adaptive.AdaptiveWidths
import tj.app.quran_todo.ui.components.QhIconButton
import tj.app.quran_todo.ui.components.QhSlider
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.haptics.LocalHaptics
import tj.app.quran_todo.ui.i18n.SettingsFormCopy
import tj.app.quran_todo.ui.i18n.rememberSettingsCopy
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.orSnap
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.state.UI_TEXT_STEP_MAX
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme
import tj.app.quran_todo.ui.theme.tabular
import kotlin.math.roundToInt

/** What «Reset» puts back, and what «Undo» restores. */
private data class TextSnapshot(val uiStep: Int, val arabic: Int, val translation: Int, val font: ReadingFontStyle)

private val DefaultFont = ReadingFontStyle.MADINAH_MUSHAF
private const val UndoWindowMs = 5000L
private const val PanelMaxShare = 0.6f

/**
 * «Text and font»: the page of the reader (1:2 of Al-Fatiha, in the person's face, sizes and translation) fills the free height, and
 * a fixed panel below holds two tabs: «Size» (one 9-step scale for the app text, the Arabic and the translation together, with the
 * three sizes apart behind «Separately») and «Font» (a grid of the seven faces). One «Reset» in the bar, with an undo.
 * Also reached from «Aa» in the reader (`Dest.TextSize`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TextSizeScreen(onBack: () -> Unit) {
    val language = LocalAppLanguage.current
    val settingsCopy = rememberSettingsCopy(language)
    val form = settingsCopy.form
    val colors = QhTheme.colors
    val uiPrefs = koinInject<UiPrefs>()
    val viewModel = koinViewModel<SettingsViewModel>()
    val step by uiPrefs.uiTextStep.collectAsState()
    val translationSize by viewModel.translationTextSize.collectAsState()
    val fontStyle = LocalReadingFontStyle.current
    val setFontStyle = LocalReadingFontStyleSetter.current
    val settings = LocalAppSettings.current
    val setSettings = LocalAppSettingsSetter.current
    val arabicSize = settings.readingFontSize.coerceIn(ReadingSizes.MIN, ReadingSizes.MAX)
    val haptics = LocalHaptics.current

    // The translation in the person's edition for 1:2, from the files that ship in the app (loaded again when the edition changes).
    val revision by TranslationChoice.store.revision.collectAsState()
    var translation by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(language, revision) { translation = ReadingPreviewSource.translation(language) }

    fun setArabic(size: Int) = setSettings(settings.copy(readingFontSize = ReadingSizes.clampArabic(size)))
    fun setTranslation(size: Int) = viewModel.setTranslationTextSize(ReadingSizes.clampTranslation(size))
    fun apply(snapshot: TextSnapshot) {
        uiPrefs.setUiTextStep(snapshot.uiStep)
        setArabic(snapshot.arabic)
        setTranslation(snapshot.translation)
        setFontStyle(snapshot.font)
    }

    val matched = TextPresets.ladder
        .indexOfFirst { it.uiStep == step && it.arabic == arabicSize && it.translation == translationSize }
        .takeIf { it >= 0 }
    val ladderIndex = TextPresets.ladderIndex(step, arabicSize, translationSize)
    val sizeName = if (matched != null) form.ladderName(matched) else form.customSize
    fun applyLadder(index: Int) {
        val preset = TextPresets.ladder[index.coerceIn(0, TextPresets.ladder.lastIndex)]
        uiPrefs.setUiTextStep(preset.uiStep)
        setArabic(preset.arabic)
        setTranslation(preset.translation)
    }

    val normal = TextPresets.NORMAL
    val changed = step != normal.uiStep || arabicSize != normal.arabic || translationSize != normal.translation || fontStyle != DefaultFont

    var tab by rememberSaveable { mutableStateOf(0) }
    var fineOpen by rememberSaveable { mutableStateOf(false) }

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val undoTapped = tracked("text_size_undo") {}
    val resetTapped = tracked("text_size_reset") {}
    fun reset() {
        val before = TextSnapshot(step, arabicSize, translationSize, fontStyle)
        resetTapped()
        apply(TextSnapshot(normal.uiStep, normal.arabic, normal.translation, DefaultFont))
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val result = withTimeoutOrNull(UndoWindowMs) {
                snackbar.showSnackbar(form.resetDone, actionLabel = form.undo, duration = SnackbarDuration.Indefinite)
            }
            if (result == SnackbarResult.ActionPerformed) {
                undoTapped()
                apply(before)
            }
        }
    }

    // The translation size glides with the Arabic one (the Arabic one animates inside the card).
    val shownTranslation by animateFloatAsState(
        targetValue = translationSize.toFloat(),
        animationSpec = QhMotion.snappy<Float>().orSnap(),
        label = "preview-translation-size",
    )

    BoxWithConstraints(Modifier.fillMaxSize().background(colors.bgGrouped)) {
        val panelMax = maxHeight * PanelMaxShare
        Column(Modifier.fillMaxSize()) {
            TopAppBar(
                title = {
                    Text(form.textAndFont, style = QhTheme.type.title1, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                navigationIcon = {
                    QhIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = settingsCopy.native.back,
                        onClick = tracked("set_translation_back", onBack),
                        filled = false,
                    )
                },
                actions = {
                    TextButton(
                        onClick = { reset() },
                        enabled = changed,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = colors.primary,
                            disabledContentColor = colors.inkTertiary,
                        ),
                        modifier = Modifier.heightIn(min = QhSpacing.minTouch),
                    ) { Text(form.reset, style = QhTheme.type.callout.copy(fontWeight = FontWeight.SemiBold)) }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.bgGrouped,
                    scrolledContainerColor = colors.bgGrouped,
                ),
            )

            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                val pageMinHeight = (maxHeight - QhSpacing.x4).coerceAtLeast(0.dp)
                val previewScroll = rememberScrollState()
                val fade = previewScroll.canScrollForward
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            if (fade) {
                                drawRect(
                                    brush = Brush.verticalGradient(0.82f to Color.Black, 1f to Color.Transparent),
                                    blendMode = BlendMode.DstIn,
                                )
                            }
                        }
                        .verticalScroll(previewScroll)
                        .padding(horizontal = QhSpacing.card, vertical = QhSpacing.x2),
                ) {
                    ReaderPreviewCard(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .widthIn(max = AdaptiveWidths.reading)
                            .fillMaxWidth()
                            .heightIn(min = pageMinHeight),
                        caption = "Al-Fātiḥah · 1:2",
                        ayahs = listOf(FatihaSecondAyah),
                        fontStyle = fontStyle,
                        fontSize = arabicSize,
                        translation = translation,
                        translationSize = shownTranslation.roundToInt(),
                    )
                }
                SnackbarHost(
                    snackbar,
                    Modifier.align(Alignment.BottomCenter).padding(horizontal = QhSpacing.x4, vertical = QhSpacing.x2),
                ) { data ->
                    Snackbar(
                        action = {
                            TextButton(
                                onClick = { data.performAction() },
                                colors = ButtonDefaults.textButtonColors(contentColor = colors.bg),
                            ) { Text(data.visuals.actionLabel.orEmpty()) }
                        },
                        containerColor = colors.ink,
                        contentColor = colors.bg,
                    ) { Text(data.visuals.message) }
                }
            }

            val panelShape = QhTheme.shapes.xlTop
            Column(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .widthIn(max = AdaptiveWidths.content)
                    .fillMaxWidth()
                    .then(
                        if (colors.isDark) {
                            Modifier.border(1.dp, colors.hairline, panelShape)
                        } else {
                            Modifier.shadow(
                                12.dp,
                                panelShape,
                                ambientColor = colors.ink.copy(alpha = 0.25f),
                                spotColor = colors.ink.copy(alpha = 0.25f),
                            )
                        },
                    )
                    .background(colors.surface, panelShape)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(start = QhSpacing.screen, end = QhSpacing.screen, top = QhSpacing.x4, bottom = QhSpacing.x2),
            ) {
                TabSwitch(selected = tab, labels = listOf(form.sizeTab, form.fontTitle)) {
                    if (it != tab) {
                        haptics.perform(HapticKind.Segment)
                        tab = it
                    }
                }
                Column(
                    Modifier
                        .padding(top = QhSpacing.x3)
                        .fillMaxWidth()
                        .heightIn(max = panelMax)
                        .animateContentSize(QhMotion.gentle<IntSize>().orSnap())
                        .verticalScroll(rememberScrollState()),
                ) {
                    if (tab == 0) {
                        SizeTab(
                            form = form,
                            name = sizeName,
                            index = ladderIndex,
                            custom = matched == null,
                            onLadder = ::applyLadder,
                            fineOpen = fineOpen,
                            onFineToggle = { fineOpen = !fineOpen },
                            step = step,
                            arabic = arabicSize,
                            translation = translationSize,
                            onStep = uiPrefs::setUiTextStep,
                            onArabic = ::setArabic,
                            onTranslation = ::setTranslation,
                        )
                    } else {
                        FontTab(form = form, selected = fontStyle, onSelect = setFontStyle)
                    }
                }
            }
        }
    }
}

/** M3 segmented control with two tabs: «Size» and «Font». */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TabSwitch(selected: Int, labels: List<String>, onSelect: (Int) -> Unit) {
    val colors = QhTheme.colors
    val tabTracked = tracked("text_size_tab") {}
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        labels.forEachIndexed { index, label ->
            SegmentedButton(
                selected = selected == index,
                onClick = {
                    if (index != selected) tabTracked()
                    onSelect(index)
                },
                shape = SegmentedButtonDefaults.itemShape(index, labels.size),
                modifier = Modifier.heightIn(min = 40.dp),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = colors.primaryContainer,
                    activeContentColor = colors.onPrimaryContainer,
                    activeBorderColor = colors.primary,
                    inactiveContainerColor = colors.surface,
                    inactiveContentColor = colors.ink,
                    inactiveBorderColor = colors.hairline,
                ),
            ) {
                Text(label, style = QhTheme.type.callout.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun SizeTab(
    form: SettingsFormCopy,
    name: String,
    index: Int,
    custom: Boolean,
    onLadder: (Int) -> Unit,
    fineOpen: Boolean,
    onFineToggle: () -> Unit,
    step: Int,
    arabic: Int,
    translation: Int,
    onStep: (Int) -> Unit,
    onArabic: (Int) -> Unit,
    onTranslation: (Int) -> Unit,
) {
    val colors = QhTheme.colors
    val haptics = LocalHaptics.current
    val last = TextPresets.ladder.lastIndex
    val stepTracked = tracked("text_size_step") {}
    val fineTracked = tracked("text_size_fine_open") {}
    Column(Modifier.fillMaxWidth()) {
        Text(
            text = name,
            style = QhTheme.type.title1.copy(fontWeight = FontWeight.SemiBold),
            color = colors.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(Modifier.fillMaxWidth().padding(top = QhSpacing.x2), verticalAlignment = Alignment.CenterVertically) {
            LetterButton(
                letterSize = 15,
                description = form.smaller,
                enabled = index > 0,
                onClick = { stepTracked(); haptics.perform(HapticKind.Step); onLadder(index - 1) },
            )
            QhSlider(
                value = index.toFloat(),
                onValueChange = { v ->
                    val target = v.roundToInt().coerceIn(0, last)
                    if (target != index || custom) onLadder(target)
                },
                valueRange = 0f..last.toFloat(),
                steps = last - 1,
                element = "text_size_step",
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = QhSpacing.x1)
                    .semantics {
                        contentDescription = form.textAndFont
                        stateDescription = name
                    },
            )
            LetterButton(
                letterSize = 26,
                description = form.larger,
                enabled = index < last,
                onClick = { stepTracked(); haptics.perform(HapticKind.Step); onLadder(index + 1) },
            )
        }
        TextButton(
            onClick = {
                if (!fineOpen) fineTracked()
                onFineToggle()
            },
            modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = QhSpacing.minTouch),
        ) {
            Text(form.separately, style = QhTheme.type.callout.copy(fontWeight = FontWeight.SemiBold), color = colors.primary)
            val turn by animateFloatAsState(if (fineOpen) 180f else 0f, QhMotion.snappy<Float>().orSnap(), label = "fine-chevron")
            Icon(
                Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.padding(start = QhSpacing.x1).size(QhSpacing.iconInline).rotate(turn),
            )
        }
        if (fineOpen) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = QhSpacing.x2)
                    .clip(QhTheme.shapes.md)
                    .background(colors.surfaceMuted),
            ) {
                StepperRow(
                    title = form.arabicTitle,
                    percent = arabic * 100 / ReadingSizes.DEFAULT,
                    canLess = arabic > ReadingSizes.MIN,
                    canMore = arabic < ReadingSizes.MAX,
                    onLess = { onArabic(arabic - 2) },
                    onMore = { onArabic(arabic + 2) },
                    form = form,
                    element = "text_size_arabic",
                )
                StepperRow(
                    title = form.translationTitle,
                    percent = translation * 100 / ReadingSizes.TRANSLATION_DEFAULT,
                    canLess = translation > ReadingSizes.TRANSLATION_MIN,
                    canMore = translation < ReadingSizes.TRANSLATION_MAX,
                    onLess = { onTranslation(translation - 1) },
                    onMore = { onTranslation(translation + 1) },
                    form = form,
                    element = "text_size_translation",
                )
                StepperRow(
                    title = form.menusTitle,
                    percent = 100 + step * 10,
                    canLess = step > 0,
                    canMore = step < UI_TEXT_STEP_MAX,
                    onLess = { onStep(step - 1) },
                    onMore = { onStep(step + 1) },
                    form = form,
                    element = "text_size_menus",
                )
            }
        }
    }
}

/** A round 48 dp tonal button with the letter «A» at [letterSize] sp: smaller / larger. */
@Composable
private fun LetterButton(letterSize: Int, description: String, enabled: Boolean, onClick: () -> Unit) {
    val colors = QhTheme.colors
    Box(
        Modifier
            .size(QhSpacing.minTouch)
            .pressable(onClick = onClick, enabled = enabled, shape = CircleShape, role = Role.Button)
            .clip(CircleShape)
            .background(colors.surfaceMuted)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "A",
            style = TextStyle(fontSize = letterSize.sp, fontWeight = FontWeight.SemiBold),
            color = if (enabled) colors.ink else colors.inkTertiary,
        )
    }
}

/** A label and a pill stepper `[−] 100% [+]` (48 dp touch targets). */
@Composable
private fun StepperRow(
    title: String,
    percent: Int,
    canLess: Boolean,
    canMore: Boolean,
    onLess: () -> Unit,
    onMore: () -> Unit,
    form: SettingsFormCopy,
    element: String,
) {
    val colors = QhTheme.colors
    val haptics = LocalHaptics.current
    val lessTracked = tracked("${element}_minus") {}
    val moreTracked = tracked("${element}_plus") {}
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = QhSpacing.card, end = QhSpacing.x2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = QhTheme.type.body, color = colors.ink, modifier = Modifier.weight(1f))
        Row(
            Modifier.clip(QhTheme.shapes.full).background(colors.surface),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            QhIconButton(
                icon = Icons.Rounded.Remove,
                contentDescription = "$title: ${form.smaller}",
                onClick = { lessTracked(); haptics.perform(HapticKind.Step); onLess() },
                filled = false,
                enabled = canLess,
            )
            Text(
                text = "$percent%",
                style = QhTheme.type.callout.copy(fontWeight = FontWeight.SemiBold).tabular(),
                color = colors.ink,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.widthIn(min = 56.dp),
            )
            QhIconButton(
                icon = Icons.Rounded.Add,
                contentDescription = "$title: ${form.larger}",
                onClick = { moreTracked(); haptics.perform(HapticKind.Step); onMore() },
                filled = false,
                enabled = canMore,
            )
        }
    }
}

/** The seven faces as equal tiles (four columns, two at a large font scale) and one line about the chosen face. */
@Composable
private fun FontTab(form: SettingsFormCopy, selected: ReadingFontStyle, onSelect: (ReadingFontStyle) -> Unit) {
    val colors = QhTheme.colors
    val columns = if (LocalDensity.current.fontScale > 1.3f) 2 else 4
    val styleTracked = tracked("settings_set_style") {}
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
        ReadingFontStyle.entries.chunked(columns).forEach { rowFonts ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
                rowFonts.forEach { font ->
                    FontTile(
                        name = form.fontName(font),
                        font = font,
                        selected = font == selected,
                        onClick = {
                            if (font != selected) {
                                styleTracked()
                                onSelect(font)
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(columns - rowFonts.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Crossfade(
            targetState = selected,
            animationSpec = if (LocalReducedMotion.current) snap() else tween(QhMotion.Short),
            label = "font-hint",
        ) { style ->
            Text(
                text = form.fontHint(style),
                style = QhTheme.type.callout,
                color = colors.inkSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = QhSpacing.x2),
            )
        }
    }
}

@Composable
private fun FontTile(font: ReadingFontStyle, name: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = QhTheme.colors
    val haptics = LocalHaptics.current
    val shape = QhTheme.shapes.md
    // The sample is a picture of the face, not reading text: it keeps its size when the system font scale grows (the name does grow).
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val container by animateColorAsState(
        if (selected) colors.primaryContainer else colors.surfaceMuted,
        QhMotion.snappy<Color>().orSnap(),
        label = "font-tile-container",
    )
    Column(
        modifier
            .fillMaxHeight()
            .heightIn(min = 86.dp)
            .clip(shape)
            .background(container)
            .then(if (selected) Modifier.border(2.dp, colors.primary, shape) else Modifier)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = {
                    if (!selected) haptics.perform(HapticKind.Segment)
                    onClick()
                },
            )
            .padding(horizontal = QhSpacing.x1, vertical = QhSpacing.x2),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.fillMaxWidth().height(50.dp), contentAlignment = Alignment.Center) {
            Text(
                text = "بِسْمِ",
                style = TextStyle(fontFamily = getQuranFontFamily(font), fontSize = (26f / fontScale).sp, lineHeight = (44f / fontScale).sp),
                color = colors.ink,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.Center,
            )
        }
        Text(
            text = name,
            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
            color = if (selected) colors.primary else colors.inkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
