package tj.app.quran_todo.ui.onboarding

import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import android.content.res.Resources
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.common.i18n.AppLanguage
import kotlinx.coroutines.launch
import tj.app.quran_todo.data.translation.TranslationChoice
import tj.app.quran_todo.ui.components.ArabesqueLattice
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.i18n.OnboardingCopy
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.orSnap
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.settings.bleed
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * Page 1 (onboarding v2): the language. The bismillah on a faint lattice, the name, one line, and equal tiles in two columns: the popular
 * languages first (owner 2026-12-01: no tile bigger than the others, Tajik among the popular), then every other language the app has a
 * translation in ([OnboardingLanguages]). A tap applies the language at once (every text on the page crossfades), with a tick, a spring
 * bump of the tile and a check that pops in; a language without an interface keeps English and downloads its translation (a spinner on
 * the tile; without network a line says so). The text size is the next page.
 */
@Composable
internal fun LanguageStep(
    copy: OnboardingCopy,
    language: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
) {
    val colors = QhTheme.colors
    val deviceTags = remember {
        val locales = Resources.getSystem().configuration.locales
        (0 until locales.size()).map { locales[it].toLanguageTag() }
    }
    val popular = remember { OnboardingLanguages.popular(deviceTags) }
    val others = remember { OnboardingLanguages.others(deviceTags) }
    val revision by TranslationChoice.store.revision.collectAsState()
    val chosen = remember(language, revision) { OnboardingLanguages.chosenCode(language) }
    var busy by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val onTap: (OnboardingLanguages.Option) -> Unit = { option ->
        if (busy == null) {
            offline = false
            if (option.needsDownload) busy = option.code
            scope.launch {
                offline = !OnboardingLanguages.choose(option, onSelectLanguage)
                busy = null
            }
        }
    }
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = QhSpacing.screen)
            .padding(bottom = QhSpacing.x4),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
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
                    .padding(top = QhSpacing.x3, bottom = QhSpacing.x4),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(QhSpacing.x2),
            ) {
                WelcomeCalligraphy()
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
        CrossfadeText(
            text = copy.chooseLanguage,
            style = QhTheme.type.headline,
            color = colors.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(QhSpacing.x3))
        TileGrid(popular, chosen, busy, onTap)
        AnimatedVisibility(visible = offline) {
            Text(
                text = copy.languageNeedsInternet,
                style = QhTheme.type.callout,
                color = colors.danger,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = QhSpacing.x3),
            )
        }
        if (others.isNotEmpty()) {
            Spacer(Modifier.height(QhSpacing.x5))
            CrossfadeText(
                text = copy.otherLanguages,
                style = QhTheme.type.title2,
                color = colors.ink,
                modifier = Modifier.fillMaxWidth().semantics { heading() },
            )
            Spacer(Modifier.height(QhSpacing.x1))
            CrossfadeText(
                text = copy.otherLanguagesHint,
                style = QhTheme.type.callout,
                color = colors.inkSecondary,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(QhSpacing.x3))
            TileGrid(others, chosen, busy, onTap)
        }
        Spacer(Modifier.height(QhSpacing.x3))
        CrossfadeText(
            text = copy.chooseLanguageHint,
            style = QhTheme.type.callout,
            color = colors.inkTertiary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private val TileGap = 10.dp

/**
 * One language: a monogram disc and the native name. Selected, the tile tints to `primaryContainer` with a primary outline, the disc
 * turns solid, a check pops in at the top end and the tile gives a small spring bump.
 */
@Composable
private fun TileGrid(
    options: List<OnboardingLanguages.Option>,
    chosen: String,
    busy: String?,
    onTap: (OnboardingLanguages.Option) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(TileGap)) {
        options.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(TileGap)) {
                pair.forEach { option ->
                    LanguageTile(
                        option = option,
                        selected = option.code == chosen,
                        loading = option.code == busy,
                        onClick = tracked("tile_grid_tap") { onTap(option) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun LanguageTile(
    option: OnboardingLanguages.Option,
    selected: Boolean,
    loading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = QhTheme.colors
    val shape = QhTheme.shapes.lg
    val reduced = LocalReducedMotion.current
    val container by animateColorAsState(
        if (selected) colors.primaryContainer else colors.surface,
        QhMotion.snappy<Color>().orSnap(),
        label = "tile-container",
    )
    val outline by animateColorAsState(
        if (selected) colors.primary else colors.hairline,
        QhMotion.snappy<Color>().orSnap(),
        label = "tile-outline",
    )
    val discFill by animateColorAsState(
        if (selected) colors.primary else colors.surfaceMuted,
        QhMotion.snappy<Color>().orSnap(),
        label = "tile-disc",
    )
    val discInk by animateColorAsState(
        if (selected) colors.onPrimary else colors.ink,
        QhMotion.snappy<Color>().orSnap(),
        label = "tile-disc-ink",
    )
    val border by animateDpAsState(if (selected) 2.dp else 1.dp, QhMotion.snappy<androidx.compose.ui.unit.Dp>().orSnap(), label = "tile-border")
    // The bump plays when the tile becomes the chosen one, not on the first frame.
    val bump = remember { Animatable(1f) }
    val first = remember { booleanArrayOf(true) }
    LaunchedEffect(selected) {
        if (first[0]) {
            first[0] = false
            return@LaunchedEffect
        }
        if (selected && !reduced) {
            bump.snapTo(0.95f)
            bump.animateTo(1f, QhMotion.bouncy())
        }
    }
    Box(
        modifier
            .fillMaxWidth()
            .scale(bump.value)
            .pressable(onClick = onClick, haptic = HapticKind.Segment, shape = shape, role = Role.RadioButton, scale = 0.96f)
            .semantics { this.selected = selected }
            .clip(shape)
            .background(container)
            .border(border, outline, shape)
            .heightIn(min = 64.dp),
    ) {
        Row(
            Modifier
                .align(Alignment.CenterStart)
                .padding(start = QhSpacing.x3, end = if (selected || loading) 40.dp else QhSpacing.x3, top = QhSpacing.x2, bottom = QhSpacing.x2),
            horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Monogram(option.monogram, 36.dp, discFill, discInk)
            LanguageName(option.name, selected)
        }
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = QhSpacing.x3).size(20.dp),
                strokeWidth = 2.dp,
                color = colors.primary,
            )
        }
        AnimatedVisibility(
            visible = selected && !loading,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = QhSpacing.x3),
            enter = scaleIn(QhMotion.bouncy<Float>().orSnap(), initialScale = 0.2f) + fadeIn(QhMotion.snappy<Float>().orSnap()),
            exit = scaleOut(QhMotion.snappy<Float>().orSnap(), targetScale = 0.2f) + fadeOut(QhMotion.snappy<Float>().orSnap()),
        ) {
            Box(
                Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(colors.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun Monogram(text: String, size: androidx.compose.ui.unit.Dp, fill: Color, ink: Color) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(fill),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = QhTheme.type.callout,
            fontWeight = FontWeight.Bold,
            color = ink,
            maxLines = 1,
        )
    }
}

@Composable
private fun LanguageName(name: String, selected: Boolean, modifier: Modifier = Modifier) {
    val colors = QhTheme.colors
    Text(
        text = name,
        style = QhTheme.type.body,
        fontWeight = FontWeight.Medium,
        color = if (selected) colors.onPrimaryContainer else colors.ink,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}
