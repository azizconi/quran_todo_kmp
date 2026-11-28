package tj.app.quran_todo.ui.update

import androidx.compose.runtime.Composable

/**
 * The place of the welcome for people who updated (phase 5, A). Package K only reserves the slot in `QuranHifzApp`: it draws nothing
 * and the screens do not change. Package AW fills it in with the four steps over [UpdateWelcomeViewModel], shown when
 * [UpdateWelcomeGate] says so.
 */
@Composable
fun UpdateWelcomeHost() {
    // Intentionally empty until package AW.
}
