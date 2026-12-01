package tj.app.quran_todo.ui.onboarding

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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import tj.app.quran_todo.common.i18n.LanguageStorage
import tj.app.quran_todo.ui.components.ArabesqueLattice
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.i18n.OnboardingCopy
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.orSnap
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.settings.bleed
import tj.app.quran_todo.ui.settings.monogram
import tj.app.quran_todo.ui.settings.nativeName
import tj.app.quran_todo.ui.settings.onboardingLanguageOrder
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * Page 1 (onboarding v2): only the language of the app. The bismillah on a faint lattice, the name, one line, and five big tiles:
 * the phone's language as a wide tile on top, the other four in a 2x2 grid. A tap applies the language at once (every text on the page
 * crossfades), with a selection tick, a spring bump of the tile and a check that pops in. When the phone speaks another language the
 * catalog has an edition in, the translation card slides up under the tiles. The text size is the next page.
 */
@Composable
internal fun LanguageStep(
    copy: OnboardingCopy,
    language: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
) {
    val colors = QhTheme.colors
    val order = remember { onboardingLanguageOrder(LanguageStorage.getDeviceLanguage()) }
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
        Column(verticalArrangement = Arrangement.spacedBy(TileGap)) {
            LanguageTile(
                language = order.first(),
                selected = order.first() == language,
                wide = true,
                onClick = { onSelectLanguage(order.first()) },
            )
            order.drop(1).chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(TileGap)) {
                    pair.forEach { option ->
                        LanguageTile(
                            language = option,
                            selected = option == language,
                            wide = false,
                            onClick = { onSelectLanguage(option) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        TranslationOfferRow(language = language, modifier = Modifier.padding(top = QhSpacing.x3))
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
private fun LanguageTile(
    language: AppLanguage,
    selected: Boolean,
    wide: Boolean,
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
    val discSize = if (wide) 48.dp else 42.dp
    Box(
        modifier
            .fillMaxWidth()
            .scale(bump.value)
            .pressable(onClick = onClick, haptic = HapticKind.Segment, shape = shape, role = Role.RadioButton, scale = 0.96f)
            .semantics { this.selected = selected }
            .clip(shape)
            .background(container)
            .border(border, outline, shape)
            .heightIn(min = if (wide) 80.dp else 104.dp),
    ) {
        if (wide) {
            Row(
                Modifier
                    .align(Alignment.CenterStart)
                    .padding(horizontal = QhSpacing.x4, vertical = QhSpacing.x3),
                horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Monogram(language, discSize, discFill, discInk)
                LanguageName(language, selected, Modifier.padding(end = 36.dp))
            }
        } else {
            Column(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(QhSpacing.x4),
                verticalArrangement = Arrangement.spacedBy(QhSpacing.x3),
            ) {
                Monogram(language, discSize, discFill, discInk)
                LanguageName(language, selected)
            }
        }
        AnimatedVisibility(
            visible = selected,
            modifier = Modifier
                .align(if (wide) Alignment.CenterEnd else Alignment.TopEnd)
                .padding(QhSpacing.x3),
            enter = scaleIn(QhMotion.bouncy<Float>().orSnap(), initialScale = 0.2f) + fadeIn(QhMotion.snappy<Float>().orSnap()),
            exit = scaleOut(QhMotion.snappy<Float>().orSnap(), targetScale = 0.2f) + fadeOut(QhMotion.snappy<Float>().orSnap()),
        ) {
            Box(
                Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(colors.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun Monogram(language: AppLanguage, size: androidx.compose.ui.unit.Dp, fill: Color, ink: Color) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(fill),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = language.monogram(),
            style = QhTheme.type.title2,
            fontWeight = FontWeight.Bold,
            color = ink,
            maxLines = 1,
        )
    }
}

@Composable
private fun LanguageName(language: AppLanguage, selected: Boolean, modifier: Modifier = Modifier) {
    val colors = QhTheme.colors
    Text(
        text = language.nativeName(),
        style = QhTheme.type.title2,
        color = if (selected) colors.onPrimaryContainer else colors.ink,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}
