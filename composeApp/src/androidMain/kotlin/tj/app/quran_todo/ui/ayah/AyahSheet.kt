package tj.app.quran_todo.ui.ayah

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import tj.app.quran_todo.ui.components.QhSheet
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * The ONE sheet of an ayah for the text, the pages and «Листать» (stage 3). This is the contract stub of package K: it shows the title,
 * the Arabic and the translation as stored; package S replaces the body with the three round buttons and the rows, keeping this signature.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AyahSheet(
    surah: Int,
    ayah: Int,
    actions: AyahSheetActions,
    onDismiss: () -> Unit,
    viewModel: AyahSheetViewModel = koinViewModel(key = "ayah-$surah-$ayah") { parametersOf(surah, ayah) },
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val colors = QhTheme.colors
    QhSheet(onDismiss = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(bottom = QhSpacing.x4), verticalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
            Text(text = "${ui.surahName} · $ayah", style = QhTheme.type.title2, color = colors.ink)
            if (ui.arabic.isNotEmpty()) Text(text = ui.arabic, style = QhTheme.type.body, color = colors.ink)
            ui.translation?.let { Text(text = it, style = QhTheme.type.body, color = colors.inkSecondary) }
        }
    }
}
