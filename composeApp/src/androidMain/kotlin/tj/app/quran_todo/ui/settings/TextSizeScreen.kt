package tj.app.quran_todo.ui.settings

import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import org.koin.compose.koinInject
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.ui.about.AboutScaffold
import tj.app.quran_todo.ui.i18n.rememberFeaturesCopy
import tj.app.quran_todo.ui.i18n.rememberSettingsCopy
import tj.app.quran_todo.ui.state.UI_TEXT_SCALES
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.state.uiTextStepCount
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * A placeholder of "Text and font" (`Dest.TextSize`, UX26 package A): only the slider of the text size of the app. Package E replaces
 * this screen with the live preview, the Arabic and the translation sizes.
 */
@Composable
fun TextSizeScreen(onBack: () -> Unit) {
    val uiPrefs = koinInject<UiPrefs>()
    val step by uiPrefs.uiTextStep.collectAsState()
    val language = LocalAppLanguage.current
    val copy = rememberFeaturesCopy()
    AboutScaffold(
        title = copy.textAndFont,
        backLabel = rememberSettingsCopy(language).native.back,
        onBack = onBack,
    ) {
        Text("${(UI_TEXT_SCALES[step] * 100).toInt()}%", style = QhTheme.type.title2, color = QhTheme.colors.ink)
        Slider(
            value = step.toFloat(),
            onValueChange = { uiPrefs.setUiTextStep(it.toInt()) },
            valueRange = 0f..(uiTextStepCount() - 1).toFloat(),
            steps = uiTextStepCount() - 2,
        )
    }
}
