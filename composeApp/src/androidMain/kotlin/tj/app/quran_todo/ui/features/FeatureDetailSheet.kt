package tj.app.quran_todo.ui.features

import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhSheet
import tj.app.quran_todo.ui.i18n.rememberFeaturesCopy
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/** The intro of one feature: what it is in a line, three steps and, for the voice ones, an honest note. Opened by "How it works". */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeatureDetailSheet(id: FeatureId, onDismiss: () -> Unit) {
    val colors = QhTheme.colors
    val features = rememberFeaturesCopy()
    QhSheet(onDismiss = onDismiss) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(bottom = QhSpacing.x4),
            verticalArrangement = Arrangement.spacedBy(QhSpacing.x4),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.size(72.dp).clip(QhTheme.shapes.full).background(colors.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = colors.primary, modifier = Modifier.size(30.dp))
            }
            Text(features.title(id), style = QhTheme.type.title1, color = colors.ink, textAlign = TextAlign.Center)
            Text(features.oneLine(id), style = QhTheme.type.body, color = colors.inkSecondary, textAlign = TextAlign.Center)
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
                Text(features.howItWorks, style = QhTheme.type.title2, color = colors.ink)
                features.steps(id).take(3).forEachIndexed { index, step ->
                    Row(
                        Modifier.semantics(mergeDescendants = true) {},
                        horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            Modifier.size(28.dp).clip(QhTheme.shapes.full).background(colors.primary).clearAndSetSemantics { },
                            contentAlignment = Alignment.Center,
                        ) { Text("${index + 1}", style = QhTheme.type.label, color = colors.onPrimary) }
                        Text(step, style = QhTheme.type.body, color = colors.ink, modifier = Modifier.weight(1f))
                    }
                }
            }
            features.note(id)?.let { Text(it, style = QhTheme.type.callout, color = colors.inkSecondary, modifier = Modifier.fillMaxWidth()) }
            QhButton(text = features.gotIt, onClick = tracked("feature_detail_sheet_dismiss", onDismiss), modifier = Modifier.fillMaxWidth())
        }
    }
}
