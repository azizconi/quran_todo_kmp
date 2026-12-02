package tj.app.quran_todo.ui.features

import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.ui.about.AboutScaffold
import tj.app.quran_todo.ui.components.QhCard
import tj.app.quran_todo.ui.components.QhNavRow
import tj.app.quran_todo.ui.components.QhRowDivider
import tj.app.quran_todo.ui.i18n.rememberFeaturesCopy
import tj.app.quran_todo.ui.i18n.rememberSettingsCopy
import tj.app.quran_todo.ui.i18n.rememberSettingsHubCopy
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * The features that exist on Android, in the order a person meets them. The Hifz+ features of iOS (voice check, the teacher's report,
 * iCloud, the backup intro that names it) and the ones without a screen here (wallpaper, taraweeh) are not listed.
 */
private val AndroidFeatures = listOf(
    FeatureId.LESSON, FeatureId.MEANINGS, FeatureId.PLAN, FeatureId.LISTEN_OLD, FeatureId.QUIZ, FeatureId.CHECK,
    FeatureId.HARD_PLACES, FeatureId.SIMILAR, FeatureId.READER, FeatureId.MUSHAF, FeatureId.FOLLOW, FeatureId.TAFSIR,
    FeatureId.TAJWEED, FeatureId.WORD_MEANINGS, FeatureId.NOTES, FeatureId.KHATM, FeatureId.RAMADAN, FeatureId.TEN_NIGHTS,
    FeatureId.KHATM_PRAYERS, FeatureId.RAMADAN_SUMMARY, FeatureId.SEASONS, FeatureId.RECITERS, FeatureId.DOWNLOADS,
    FeatureId.REMINDERS, FeatureId.WIDGETS,
)

/** «Все возможности» (the page of Settings → Features): every feature in a line; a tap opens its three steps. */
@Composable
internal fun FeaturesScreen(onBack: () -> Unit) {
    val language = LocalAppLanguage.current
    val hub = rememberSettingsHubCopy()
    val features = rememberFeaturesCopy()
    val back = rememberSettingsCopy(language).native.back
    var opened by rememberSaveable { mutableStateOf<String?>(null) }

    AboutScaffold(title = hub.featuresPageTitle, backLabel = back, onBack = onBack) {
        Text(
            text = hub.featuresIntro,
            style = QhTheme.type.callout,
            color = QhTheme.colors.inkSecondary,
            modifier = Modifier.padding(horizontal = QhSpacing.x1),
        )
        QhCard(contentPadding = PaddingValues(0.dp)) {
            AndroidFeatures.forEachIndexed { index, id ->
                if (index > 0) QhRowDivider()
                QhNavRow(
                    title = features.title(id),
                    description = features.oneLine(id),
                    onClick = tracked("features_screen_opened") { opened = id.key },
                    icon = Icons.Rounded.Lightbulb,
                    iconTint = QhTheme.colors.gold,
                )
            }
        }
    }
    opened?.let { key ->
        FeatureId.fromKey(key)?.let { id -> FeatureDetailSheet(id = id, onDismiss = { opened = null }) }
    }
}
