package tj.app.quran_todo.ui.features

import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.remember
import tj.app.quran_todo.ui.update.DemoPicture
import tj.app.quran_todo.ui.update.sceneOf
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

/**
 * The intro of one feature: its looping demo on top ([FeatureDemo], the owner 2026-12-03: an intro shows the feature), what it is in a
 * line, three steps and, for the voice ones, an honest note. Opened by "How it works", and by a banner before its feature: then [hero]
 * (the banner's photo) stands on top when the feature has no demo, and [onStart] makes the button «Начать», which opens it. The sheet
 * opens fully at the height of its content (no half state).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeatureDetailSheet(id: FeatureId, onDismiss: () -> Unit, hero: ImageBitmap? = null, onStart: (() -> Unit)? = null) {
    val colors = QhTheme.colors
    val features = rememberFeaturesCopy()
    val demo = remember(id) { FeatureDemo.of(id) }
    QhSheet(onDismiss = onDismiss) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(bottom = QhSpacing.x4),
            verticalArrangement = Arrangement.spacedBy(QhSpacing.x5),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when {
                demo != null -> DemoPicture(
                    durationMs = demo.durationMs,
                    posterT = demo.posterT,
                    active = true,
                    description = features.title(id),
                    modifier = Modifier.height(280.dp).clearAndSetSemantics { },
                    scene = sceneOf(demo),
                )
                hero != null -> Image(
                    bitmap = hero,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().aspectRatio(2f).clip(RoundedCornerShape(24.dp)),
                )
                else -> Box(
                    Modifier.padding(top = QhSpacing.x4).size(72.dp).clip(QhTheme.shapes.full).background(colors.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = colors.primary, modifier = Modifier.size(30.dp))
                }
            }
            Column(
                Modifier.padding(horizontal = QhSpacing.x2),
                verticalArrangement = Arrangement.spacedBy(QhSpacing.x2),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(features.title(id), style = QhTheme.type.title1, color = colors.ink, textAlign = TextAlign.Center)
                Text(features.oneLine(id), style = QhTheme.type.body, color = colors.inkSecondary, textAlign = TextAlign.Center)
            }
            // The steps as one quiet card: a number in a small disc, one short line each, hairlines between.
            val steps = features.steps(id).take(3)
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(colors.surfaceMuted)) {
                steps.forEachIndexed { index, step ->
                    Row(
                        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.padding(horizontal = QhSpacing.x4, vertical = QhSpacing.x3),
                        horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier.size(28.dp).clip(QhTheme.shapes.full).background(colors.primaryContainer).clearAndSetSemantics { },
                            contentAlignment = Alignment.Center,
                        ) { Text("${index + 1}", style = QhTheme.type.label, color = colors.primary) }
                        Text(step, style = QhTheme.type.body, color = colors.ink, modifier = Modifier.weight(1f))
                    }
                    if (index < steps.lastIndex) {
                        Box(Modifier.padding(start = QhSpacing.x4 + 28.dp + QhSpacing.x3).fillMaxWidth().height(1.dp).background(colors.hairline))
                    }
                }
            }
            features.note(id)?.let {
                Text(it, style = QhTheme.type.callout, color = colors.inkTertiary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
            if (onStart != null) {
                QhButton(text = features.start, onClick = tracked("feature_detail_sheet_start", onStart), modifier = Modifier.fillMaxWidth())
            } else {
                QhButton(text = features.gotIt, onClick = tracked("feature_detail_sheet_dismiss", onDismiss), modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
