package tj.app.quran_todo.ui.onboarding

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import org.koin.compose.koinInject
import tj.app.quran_todo.common.settings.LocalAppSettings
import tj.app.quran_todo.common.settings.LocalAppSettingsSetter
import tj.app.quran_todo.common.settings.ReadingSizes
import tj.app.quran_todo.common.theme.LocalReadingFontStyle
import tj.app.quran_todo.data.translation.TranslationChoice
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.i18n.SettingsFormCopy
import tj.app.quran_todo.ui.i18n.rememberSettingsCopy
import tj.app.quran_todo.ui.settings.FatihaSecondAyah
import tj.app.quran_todo.ui.settings.ReaderPreviewCard
import tj.app.quran_todo.ui.settings.ReadingPreviewSource
import tj.app.quran_todo.ui.settings.TextPreset
import tj.app.quran_todo.ui.settings.TextPresets
import tj.app.quran_todo.ui.state.UiPrefs
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.ui.components.ArabesqueLattice
import tj.app.quran_todo.ui.components.QhSectionHeader
import tj.app.quran_todo.ui.i18n.OnboardingCopy
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.settings.LanguageCard
import tj.app.quran_todo.ui.settings.bleed
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Step 1, "Language and text" (the only setup step, UX26-I): the calligraphy bismillah on a faint lattice, the five languages, and a live
 * ayah (1:2 with its translation in the chosen language) under three big size buttons. When the phone or its country speaks another
 * language the catalog has editions in, a switch under the languages offers that translation (stage 7 of MORE_LANGUAGES_PLAN). A language applies at once (the root's setter),
 * and a size button sets the app text step and both reading sizes at once, so the ayah above changes under the finger.
 */
@Composable
internal fun LanguageStep(
    copy: OnboardingCopy,
    language: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    /** The name of Al-Fatihah in the language of the app (from the catalog); null until the names are loaded. */
    surahName: String? = null,
) {
    val colors = QhTheme.colors
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    // The size block is the last thing on the step and starts off screen on a phone. After a language is picked it scrolls into view;
    // after a size is picked it scrolls again, because the larger text pushes the buttons the person just tapped below the edge. The short
    // wait lets the new text size lay out first.
    val reveal: () -> Unit = {
        scope.launch {
            delay(180)
            scroll.animateScrollTo(scroll.maxValue)
        }
    }
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(scroll)
            .padding(horizontal = QhSpacing.screen)
            .padding(bottom = QhSpacing.x4),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // The calligraphy sits on a faint ogee lattice that fades out toward every edge.
        Box(
            Modifier
                .fillMaxWidth()
                .bleed(QhSpacing.screen),
            contentAlignment = Alignment.Center,
        ) {
            ArabesqueLattice(Modifier.matchParentSize(), alpha = 0.09f)
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0f to colors.bg,
                            0.35f to Color.Transparent,
                            0.65f to Color.Transparent,
                            1f to colors.bg,
                        ),
                    ),
            )
            Column(
                Modifier
                    .padding(horizontal = QhSpacing.screen)
                    .padding(vertical = QhSpacing.x4),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(QhSpacing.x2),
            ) {
                WelcomeCalligraphy()
                Spacer(Modifier.height(QhSpacing.x2))
                Text(
                    text = "Quran Hifz",
                    style = QhTheme.type.display,
                    color = colors.ink,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                CrossfadeText(
                    text = copy.welcomeSubtitle,
                    style = QhTheme.type.body,
                    color = colors.inkSecondary,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Spacer(Modifier.height(QhSpacing.x4))
        Crossfade(
            targetState = copy.chooseLanguage,
            modifier = Modifier.fillMaxWidth(),
            animationSpec = if (LocalReducedMotion.current) snap() else tween(QhMotion.Medium),
            label = "choose-language",
        ) { title -> QhSectionHeader(title) }
        Spacer(Modifier.height(QhSpacing.x2))
        // The hint sits above the cards: below them it ended half hidden under the main button.
        CrossfadeText(
            text = copy.chooseLanguageHint,
            style = QhTheme.type.callout,
            color = colors.inkSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(QhSpacing.x3))
        Column(verticalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
            val order = remember { tj.app.quran_todo.ui.settings.onboardingLanguageOrder(tj.app.quran_todo.common.i18n.LanguageStorage.getDeviceLanguage()) }
            order.forEach { option ->
                LanguageCard(
                    language = option,
                    selected = option == language,
                    onClick = {
                        onSelectLanguage(option)
                        reveal()
                    },
                )
            }
        }
        TranslationOfferRow(language = language, modifier = Modifier.padding(top = QhSpacing.x2))
        Spacer(Modifier.height(QhSpacing.x4))
        TextSizeSection(copy = copy, language = language, surahName = surahName, onChosen = reveal)
    }
}

/** The live ayah and the three size buttons ("Normal", "Large", "Extra large"); one tap sets the text step and both reading sizes. */
@Composable
private fun TextSizeSection(copy: OnboardingCopy, language: AppLanguage, surahName: String?, onChosen: () -> Unit = {}) {
    val colors = QhTheme.colors
    val form = rememberSettingsCopy(language).form
    val uiPrefs = koinInject<UiPrefs>()
    val step by uiPrefs.uiTextStep.collectAsState()
    val translationSize by uiPrefs.translationTextSize.collectAsState()
    val settings = LocalAppSettings.current
    val setSettings = LocalAppSettingsSetter.current
    val fontStyle = LocalReadingFontStyle.current
    val arabicSize = settings.readingFontSize.coerceIn(ReadingSizes.MIN, ReadingSizes.MAX)
    val revision by TranslationChoice.store.revision.collectAsState()
    var translation by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(language, revision) { translation = ReadingPreviewSource.translation(language) }
    val active = TextPresets.match(step, arabicSize, translationSize)

    QhSectionHeader(copy.textTitle)
    Spacer(Modifier.height(QhSpacing.x2))
    CrossfadeText(
        text = copy.textHint,
        style = QhTheme.type.callout,
        color = colors.inkSecondary,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(QhSpacing.x3))
    ReaderPreviewCard(
        caption = if (surahName == null) "1:2" else "$surahName · 1:2",
        ayahs = listOf(FatihaSecondAyah),
        fontStyle = fontStyle,
        fontSize = arabicSize,
        translation = translation,
        translationSize = translationSize,
    )
    Spacer(Modifier.height(QhSpacing.x3))
    SizeButtons(form = form, active = active) { preset ->
        uiPrefs.setUiTextStep(preset.uiStep)
        setSettings(settings.copy(readingFontSize = ReadingSizes.clampArabic(preset.arabic)))
        uiPrefs.setTranslationTextSize(ReadingSizes.clampTranslation(preset.translation))
        onChosen()
    }
}

/** The three sizes as big buttons; they stack at a large font scale. The chosen one (all three values equal) is solid. */
@Composable
private fun SizeButtons(form: SettingsFormCopy, active: TextPreset?, onChoose: (TextPreset) -> Unit) {
    // Always one under another and full width: three side-by-side pills cut "Normal / Large / Extra large" to "Обыч…" even at the normal font.
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
        TextPresets.all.forEach { preset ->
            QhButton(
                text = form.presetName(preset.id),
                onClick = { onChoose(preset) },
                modifier = Modifier.fillMaxWidth(),
                variant = if (preset.id == active?.id) QhButtonVariant.Primary else QhButtonVariant.Tonal,
                size = QhButtonSize.L,
                maxLines = 2,
            )
        }
    }
}
