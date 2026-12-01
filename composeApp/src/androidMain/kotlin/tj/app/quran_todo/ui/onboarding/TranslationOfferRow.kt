package tj.app.quran_todo.ui.onboarding

import android.content.res.Resources
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.ui.draw.clip
import tj.app.quran_todo.data.translation.TranslationCatalog
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.orSnap
import tj.app.quran_todo.ui.theme.QhTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.data.translation.LanguageNames
import tj.app.quran_todo.data.translation.TranslationChoice
import tj.app.quran_todo.ui.components.QhSwitchRow
import tj.app.quran_todo.ui.i18n.rememberDownloadsCopy
import tj.app.quran_todo.ui.i18n.rememberTranslationCopy

/**
 * Stage 7 of MORE_LANGUAGES_PLAN: under the languages of the interface, one switch "Translation: Urdu" when the phone or its country
 * speaks a language the catalog has editions in. On, the ayah of the text-size page shows it; without network it turns back off and says so.
 * Nothing at all when there is no such language (the usual case). Onboarding v2: a card of its own with a translate tile that slides up
 * with a spring when it first appears; the size is left out for an edition that ships inside the app.
 */
@Composable
internal fun TranslationOfferRow(language: AppLanguage, modifier: Modifier = Modifier) {
    val device = remember {
        val locales = Resources.getSystem().configuration.locales
        val tags = (0 until locales.size()).map { locales[it].toLanguageTag() }
        tags to locales.takeIf { it.size() > 0 }?.get(0)?.country
    }
    val offer = remember(language) { FirstRunTranslationOffer.edition(language, device.first, device.second) } ?: return
    val copy = rememberTranslationCopy(language)
    val sizes = rememberDownloadsCopy(language)
    val revision by TranslationChoice.store.revision.collectAsState()
    val taken = remember(revision, language, offer.key) { FirstRunTranslationOffer.isTaken(language, offer) }
    var busy by remember(language) { mutableStateOf(false) }
    var offline by remember(language) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val name = LanguageNames.of(offer.language.code, language)
    // Isolated (FSI … PDI): a right-to-left name first would turn the whole line around ("MB 1.5 ≈ · اردو").
    val native = offer.language.nativeName.takeIf { it != name }?.let { "\u2068$it\u2069" }
    val detail = when {
        offline -> copy.needInternet
        else -> listOfNotNull(
            native,
            "≈ ${sizes.sizeLabel(offer.wireBytes)}".takeUnless { taken || offer.key in TranslationCatalog.bundledKeys },
        ).joinToString(" · ")
    }
    val colors = QhTheme.colors
    val shape = QhTheme.shapes.lg
    val reduced = LocalReducedMotion.current
    val shown = remember { MutableTransitionState(reduced) }
    shown.targetState = true
    AnimatedVisibility(
        visibleState = shown,
        modifier = modifier.fillMaxWidth(),
        enter = fadeIn(QhMotion.gentle<Float>().orSnap()) +
            slideInVertically(QhMotion.bouncy<androidx.compose.ui.unit.IntOffset>().orSnap()) { it / 2 },
    ) {
        QhSwitchRow(
            title = copy.row(name),
            description = detail.ifEmpty { null },
            icon = Icons.Rounded.Translate,
            iconTint = colors.gold,
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.surface)
                .border(androidx.compose.ui.unit.Dp(1f), if (taken) colors.primary else colors.hairline, shape),
            checked = taken,
            enabled = !busy,
            onCheckedChange = { on ->
                if (!on) {
                    FirstRunTranslationOffer.undo(language)
                } else {
                    busy = true
                    offline = false
                    scope.launch {
                        offline = !FirstRunTranslationOffer.takeWithPreview(language, offer)
                        busy = false
                    }
                }
            },
        )
    }
}
