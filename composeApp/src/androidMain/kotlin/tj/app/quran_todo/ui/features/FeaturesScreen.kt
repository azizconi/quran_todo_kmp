package tj.app.quran_todo.ui.features

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.ui.about.AboutScaffold
import tj.app.quran_todo.ui.i18n.rememberFeaturesCopy
import tj.app.quran_todo.ui.i18n.rememberSettingsCopy
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.navigation.DeepLinkTarget
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * A placeholder of the "Features" catalog (`Dest.Features`, UX26 package A): every Android feature with its one line; a row that has a
 * place of its own opens it through [onOpen]. Package E replaces this screen.
 */
@Composable
fun FeaturesScreen(onBack: () -> Unit, onOpen: (DeepLinkTarget) -> Unit) {
    val language = LocalAppLanguage.current
    val copy = rememberFeaturesCopy()
    val backLabel = rememberSettingsCopy(language).native.back
    AboutScaffold(title = copy.catalogTitle, backLabel = backLabel, onBack = onBack) {
        FeatureCatalog.forAndroid().forEach { feature ->
            val link = feature.link
            Column(
                Modifier
                    .fillMaxWidth()
                    .then(if (link != null) Modifier.pressable(onClick = { onOpen(link) }, onClickLabel = copy.open) else Modifier)
                    .padding(vertical = QhSpacing.x2),
            ) {
                Text(copy.title(feature.id), style = QhTheme.type.title2, color = QhTheme.colors.ink)
                Text(copy.oneLine(feature.id), style = QhTheme.type.callout, color = QhTheme.colors.inkSecondary)
            }
        }
    }
}
