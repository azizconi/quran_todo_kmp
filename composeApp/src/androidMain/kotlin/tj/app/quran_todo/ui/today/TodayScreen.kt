package tj.app.quran_todo.ui.today

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.KoinExperimentalAPI
import tj.app.quran_todo.ui.i18n.rememberTodayCopy

/**
 * The root of the Today tab. STUB of package K (the signature is final); package A1 replaces the body: the large title, the date line,
 * the horizon band, the goal strip, the cards in the person's order, the season card and the tip, with the edit mode.
 *
 * [contentPadding] is the space the shell reserves (the bar, the mini player); the screen is a lazy column that honors it.
 */
@OptIn(KoinExperimentalAPI::class)
@Composable
fun TodayScreen(
    actions: TodayActions,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    viewModel: TodayViewModel = koinViewModel(),
) {
    val copy = rememberTodayCopy()
    Box(modifier.fillMaxSize().padding(contentPadding)) {
        Text(copy.title)
    }
}
