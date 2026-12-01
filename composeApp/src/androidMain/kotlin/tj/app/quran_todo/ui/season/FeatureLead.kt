package tj.app.quran_todo.ui.season

import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.features.FeatureDetailSheet
import tj.app.quran_todo.ui.features.FeatureId
import tj.app.quran_todo.ui.i18n.rememberFeaturesCopy
import tj.app.quran_todo.ui.theme.QhSpacing

/**
 * The on-demand entry of a feature screen: only the "How it works" button that opens the intro of the feature (the same texts as iOS).
 * The permanent "what this is" sentence and the auto-opening intro are gone (minimal round, 2026-11-29).
 */
@Composable
internal fun FeatureLead(id: FeatureId, modifier: Modifier = Modifier) {
    val features = rememberFeaturesCopy()
    var sheet by rememberSaveable { mutableStateOf(false) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(QhSpacing.x1), horizontalAlignment = Alignment.Start) {
        QhButton(
            text = features.howItWorks,
            onClick = tracked("feature_lead_sheet") { sheet = true },
            variant = QhButtonVariant.Ghost,
            size = QhButtonSize.M,
        )
    }
    if (sheet) FeatureDetailSheet(id = id, onDismiss = { sheet = false })
}
