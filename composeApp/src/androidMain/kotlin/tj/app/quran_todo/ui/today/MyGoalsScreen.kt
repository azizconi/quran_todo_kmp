package tj.app.quran_todo.ui.today

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.KoinExperimentalAPI
import tj.app.quran_todo.ui.i18n.rememberTodayCopy

/**
 * "My goals and screen" (Settings, first row; `Dest.MyGoals`). STUB of package K (the signature is final); package A1 replaces the body:
 * a toggle and a stepper per goal, "Lesson ≈ N min" with "Change plan" ([TodayActions.openPlan]) for Memorize, then "Tabs" (show Today,
 * the first tab, a mini preview of the bar) and "Memorize" ([TodayActions.openMemorize]).
 */
@OptIn(KoinExperimentalAPI::class)
@Composable
fun MyGoalsScreen(
    actions: TodayActions,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TodayViewModel = koinViewModel(),
) {
    val copy = rememberTodayCopy()
    Box(modifier.fillMaxSize()) {
        Text(copy.myGoalsScreenTitle)
    }
}
