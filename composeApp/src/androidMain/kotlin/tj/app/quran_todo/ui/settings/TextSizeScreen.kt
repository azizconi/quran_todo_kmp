package tj.app.quran_todo.ui.settings

import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.common.settings.LocalAppSettings
import tj.app.quran_todo.common.settings.LocalAppSettingsSetter
import tj.app.quran_todo.common.settings.ReadingSizes
import tj.app.quran_todo.common.theme.LocalReadingFontStyle
import tj.app.quran_todo.common.theme.LocalReadingFontStyleSetter
import tj.app.quran_todo.data.translation.TranslationChoice
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.components.QhIconButton
import tj.app.quran_todo.ui.components.QhLargeTopBar
import tj.app.quran_todo.ui.components.QhSlider
import tj.app.quran_todo.ui.components.rememberQhTopBarState
import tj.app.quran_todo.ui.i18n.SettingsFormCopy
import tj.app.quran_todo.ui.i18n.rememberSettingsCopy
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.SideEffect
import tj.app.quran_todo.ui.theme.tabular
import androidx.compose.ui.unit.IntOffset
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.haptics.LocalHaptics
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.state.UI_TEXT_STEP_MAX
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * «Text and font» (UX26-E): the size of the text of the app, of the Arabic and of the translation in one place, with a live preview
 * pinned to the top (1:2 of Al-Fatiha in the chosen face and sizes, and its translation in the person's edition from the bundled
 * QuranEnc files, offline). Three quick choices set all three sizes at once. Also reached from «Aa» in the reader (`Dest.TextSize`).
 */
@Composable
fun TextSizeScreen(onBack: () -> Unit) {
    val language = LocalAppLanguage.current
    val settingsCopy = rememberSettingsCopy(language)
    val form = settingsCopy.form
    val uiPrefs = koinInject<UiPrefs>()
    val viewModel = koinViewModel<SettingsViewModel>()
    val step by uiPrefs.uiTextStep.collectAsState()
    val translationSize by viewModel.translationTextSize.collectAsState()
    val fontStyle = LocalReadingFontStyle.current
    val setFontStyle = LocalReadingFontStyleSetter.current
    val settings = LocalAppSettings.current
    val setSettings = LocalAppSettingsSetter.current
    val arabicSize = settings.readingFontSize.coerceIn(ReadingSizes.MIN, ReadingSizes.MAX)

    // The translation in the person's edition for 1:2, from the files that ship in the app (loaded again when the edition changes).
    val revision by TranslationChoice.store.revision.collectAsState()
    var translation by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(language, revision) { translation = ReadingPreviewSource.translation(language) }

    fun setArabic(size: Int) = setSettings(settings.copy(readingFontSize = ReadingSizes.clampArabic(size)))
    fun setTranslation(size: Int) = viewModel.setTranslationTextSize(ReadingSizes.clampTranslation(size))
    val activePreset = TextPresets.match(step, arabicSize, translationSize)

    val density = LocalDensity.current
    val scrollState = rememberScrollState()
    val topBarState = rememberQhTopBarState(scrollState)
    val navigationBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val statusBarTop = WindowInsets.statusBars.getTop(density)
    val estimatedBarPx = statusBarTop + with(density) { (56.dp + QhTheme.type.display.lineHeight.toDp() + QhSpacing.x2).roundToPx() }
    var expandedBarPx by remember { mutableIntStateOf(estimatedBarPx) }
    val topPadding = with(density) { expandedBarPx.toDp() } + QhSpacing.x2

    Box(Modifier.fillMaxSize().background(QhTheme.colors.bgGrouped)) {
        Column(Modifier.fillMaxSize().padding(top = topPadding)) {
            // Pinned: stays while the sliders scroll. At large sizes it scrolls inside its own frame instead of cutting the text.
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 300.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = QhSpacing.screen, vertical = QhSpacing.x2),
            ) {
                ReaderPreviewCard(
                    caption = "Al-Fātiḥah · 1:2",
                    ayahs = listOf(FatihaSecondAyah),
                    fontStyle = fontStyle,
                    fontSize = arabicSize,
                    uiSample = form.previewUiSample,
                    translation = translation,
                    translationSize = translationSize,
                )
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .padding(horizontal = QhSpacing.screen)
                    .padding(top = QhSpacing.x2, bottom = navigationBottom + QhSpacing.x8),
                verticalArrangement = Arrangement.spacedBy(QhSpacing.section),
            ) {
                SettingsSection(form.presetsTitle) {
                    PresetButtons(form, activePreset) { preset ->
                        uiPrefs.setUiTextStep(preset.uiStep)
                        setArabic(preset.arabic)
                        setTranslation(preset.translation)
                    }
                }
                SettingsSection(form.appTextTitle, footnote = form.systemFootnoteAndroid) {
                    SizeControl(
                        valueLabel = form.stepLabel(step),
                        value = step,
                        range = 0..UI_TEXT_STEP_MAX,
                        onChange = uiPrefs::setUiTextStep,
                        title = form.appTextTitle,
                        element = "app_text_size",
                        form = form,
                    )
                }
                SettingsSection(form.arabicTitle) {
                    SizeControl(
                        valueLabel = arabicSize.toString(),
                        value = arabicSize,
                        range = ReadingSizes.MIN..ReadingSizes.MAX,
                        onChange = ::setArabic,
                        title = form.arabicTitle,
                        element = "arabic_size",
                        form = form,
                        onReset = { setArabic(ReadingSizes.DEFAULT) },
                    )
                    Text(
                        text = form.fontTitle,
                        style = QhTheme.type.title2,
                        color = QhTheme.colors.ink,
                        modifier = Modifier.padding(horizontal = QhSpacing.card),
                    )
                    FontCarousel(
                        selected = fontStyle,
                        onSelect = setFontStyle,
                        descriptions = settingsCopy.native,
                        modifier = Modifier.padding(vertical = QhSpacing.x3),
                        contentPadding = PaddingValues(horizontal = QhSpacing.card),
                    )
                }
                SettingsSection(form.translationTitle) {
                    SizeControl(
                        valueLabel = translationSize.toString(),
                        value = translationSize,
                        range = ReadingSizes.TRANSLATION_MIN..ReadingSizes.TRANSLATION_MAX,
                        onChange = ::setTranslation,
                        title = form.translationTitle,
                        element = "translation_size",
                        form = form,
                        onReset = { setTranslation(ReadingSizes.TRANSLATION_DEFAULT) },
                    )
                }
            }
        }
        QhLargeTopBar(
            backdrop = QhTheme.colors.bgGrouped,
            title = form.textAndFont,
            state = topBarState,
            modifier = Modifier.onSizeChanged { size -> if (scrollState.value == 0) expandedBarPx = size.height },
            navigation = {
                QhIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = settingsCopy.native.back,
                    onClick = tracked("set_translation_back", onBack),
                    filled = false,
                )
            },
        )
    }
}

/** The three quick choices as big buttons; they stack at a large font scale. The chosen one (all three values equal) is solid. */
@Composable
private fun PresetButtons(form: SettingsFormCopy, active: TextPreset?, onChoose: (TextPreset) -> Unit) {
    val stacked = LocalDensity.current.fontScale > 1.3f
    val haptics = LocalHaptics.current
    val buttons: @Composable (Modifier) -> Unit = { modifier ->
        TextPresets.all.forEach { preset ->
            QhButton(
                text = form.presetName(preset.id),
                onClick = tracked("preset_buttons_id") {
                    if (preset.id != active?.id) haptics.perform(HapticKind.Segment)
                    onChoose(preset)
                },
                modifier = modifier,
                variant = if (preset.id == active?.id) QhButtonVariant.Primary else QhButtonVariant.Tonal,
                size = QhButtonSize.L,
            )
        }
    }
    if (stacked) {
        Column(Modifier.padding(QhSpacing.card), verticalArrangement = Arrangement.spacedBy(QhSpacing.x2)) { buttons(Modifier.fillMaxWidth()) }
    } else {
        Row(Modifier.padding(QhSpacing.card), horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2)) { buttons(Modifier.weight(1f)) }
    }
}

/**
 * The value, a slider with a visible «−» at the left end and «+» at the right (the thumb is not the only way), and, where there is a
 * default, «Reset».
 */
@Composable
private fun SizeControl(
    valueLabel: String,
    value: Int,
    range: IntRange,
    onChange: (Int) -> Unit,
    title: String,
    form: SettingsFormCopy,
    onReset: (() -> Unit)? = null,
    element: String = "size",
) {
    val haptics = LocalHaptics.current
    Column(
        Modifier.padding(horizontal = QhSpacing.card, vertical = QhSpacing.x3),
        verticalArrangement = Arrangement.spacedBy(QhSpacing.x2),
    ) {
        RollingValue(label = valueLabel, value = value)
        Row(verticalAlignment = Alignment.CenterVertically) {
            QhIconButton(
                icon = Icons.Rounded.Remove,
                contentDescription = form.smaller,
                onClick = tracked("${element}_minus") {
                    haptics.perform(HapticKind.Step)
                    onChange((value - 1).coerceAtLeast(range.first))
                },
                enabled = value > range.first,
            )
            QhSlider(
                value = value.toFloat(),
                onValueChange = { onChange(it.toInt().coerceIn(range.first, range.last)) },
                valueRange = range.first.toFloat()..range.last.toFloat(),
                steps = (range.last - range.first - 1).coerceAtLeast(0),
                element = "${element}_slider",
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = QhSpacing.x1)
                    .semantics {
                        contentDescription = title
                        stateDescription = valueLabel
                    },
            )
            QhIconButton(
                icon = Icons.Rounded.Add,
                contentDescription = form.larger,
                onClick = tracked("${element}_plus") {
                    haptics.perform(HapticKind.Step)
                    onChange((value + 1).coerceAtMost(range.last))
                },
                enabled = value < range.last,
            )
        }
        if (onReset != null) {
            QhButton(
                text = form.reset,
                onClick = tracked("${element}_reset", onReset),
                variant = QhButtonVariant.Ghost,
                size = QhButtonSize.M,
            )
        }
    }
}

/**
 * The number of a size control. When it changes it rolls like iOS `.numericText`: up when it grows, down when it shrinks (the label
 * is a word for the app text, "Step 2", so the whole label rolls, not one digit). With reduced motion it is plain text.
 */
@Composable
private fun RollingValue(label: String, value: Int) {
    val style = QhTheme.type.title2.tabular()
    val color = QhTheme.colors.primary
    if (LocalReducedMotion.current) {
        Text(text = label, style = style, color = color)
        return
    }
    // A plain holder, not state: the direction is read when the new value arrives.
    val previous = remember { intArrayOf(value) }
    val growing = value >= previous[0]
    SideEffect { previous[0] = value }
    AnimatedContent(
        targetState = label,
        transitionSpec = {
            val move = tween<IntOffset>(QhMotion.Medium, easing = QhMotion.Emphasized)
            val fade = tween<Float>(QhMotion.Short)
            val sign = if (growing) 1 else -1
            (slideInVertically(move) { sign * it / 2 } + fadeIn(fade)) togetherWith
                (slideOutVertically(move) { -sign * it / 2 } + fadeOut(fade)) using SizeTransform(clip = false)
        },
        label = "size-value",
    ) { text ->
        Text(text = text, style = style, color = color)
    }
}
