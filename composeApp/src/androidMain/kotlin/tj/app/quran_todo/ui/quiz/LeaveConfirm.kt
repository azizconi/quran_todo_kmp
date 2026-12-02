package tj.app.quran_todo.ui.quiz

import tj.app.quran_todo.common.analytics.trackedDismiss
import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import tj.app.quran_todo.ui.components.QhDialogButton
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * The question asked when a full-screen task (the test, the practice of the hard places) is closed in the middle (UX26-I): one
 * calm dialog with two buttons that say what they do. Shared by the test and the practice.
 */
@Composable
internal fun LeaveConfirmDialog(
    title: String,
    body: String,
    stay: String,
    leave: String,
    onStay: () -> Unit,
    onLeave: () -> Unit,
) {
    val colors = QhTheme.colors
    AlertDialog(
        onDismissRequest = trackedDismiss("quiz_leave_dialog", onStay),
        containerColor = colors.surface,
        title = { Text(title, style = QhTheme.type.title1, color = colors.ink) },
        text = { Text(body, style = QhTheme.type.body, color = colors.inkSecondary) },
        confirmButton = { QhDialogButton(text = stay, color = colors.primary, onClick = tracked("leave_confirm_dialog_stay", onStay)) },
        dismissButton = { QhDialogButton(text = leave, color = colors.inkSecondary, onClick = tracked("leave_confirm_dialog_leave", onLeave)) },
    )
}
