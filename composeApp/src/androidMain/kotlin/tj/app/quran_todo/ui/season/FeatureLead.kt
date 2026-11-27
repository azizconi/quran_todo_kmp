package tj.app.quran_todo.ui.season

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.koin.compose.koinInject
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.features.FeatureDetailSheet
import tj.app.quran_todo.ui.features.FeatureId
import tj.app.quran_todo.ui.i18n.rememberFeaturesCopy
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * The top of a feature screen (UX26-I): one plain line that says what the feature is (`FeaturesCopy.oneLine`) and a visible
 * "How it works" button that opens the intro of the feature again, with the same texts as the catalog and as iOS. [autoIntro] shows that
 * intro by itself the first time the person opens the screen; it is meant only for the features whose first screen depends on something
 * the person does elsewhere (the khatm by prayers), and the seen flag is `UiPrefs.featureIntrosSeen` (reset by "Show tips again").
 */
@Composable
internal fun FeatureLead(id: FeatureId, modifier: Modifier = Modifier, autoIntro: Boolean = false) {
    val features = rememberFeaturesCopy()
    val colors = QhTheme.colors
    var sheet by rememberSaveable { mutableStateOf(false) }
    if (autoIntro) {
        val uiPrefs = koinInject<UiPrefs>()
        LaunchedEffect(id) {
            if (!uiPrefs.isFeatureIntroSeen(id.key)) {
                uiPrefs.markFeatureIntroSeen(id.key)
                sheet = true
            }
        }
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(QhSpacing.x1), horizontalAlignment = Alignment.Start) {
        Text(features.oneLine(id), style = QhTheme.type.body, color = colors.inkSecondary)
        QhButton(
            text = features.howItWorks,
            onClick = { sheet = true },
            variant = QhButtonVariant.Ghost,
            size = QhButtonSize.M,
        )
    }
    if (sheet) FeatureDetailSheet(id = id, onDismiss = { sheet = false }, onOpen = null)
}
