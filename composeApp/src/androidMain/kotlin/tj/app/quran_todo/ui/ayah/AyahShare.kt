package tj.app.quran_todo.ui.ayah

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import tj.app.quran_todo.ui.i18n.ReadingCopy
import tj.app.quran_todo.ui.theme.QhTheme

/** The menu of «Поделиться»: the text of the ayah (Arabic, the translation as stored, its source) or the link to it. */
@Composable
internal fun ShareMenu(
    expanded: Boolean,
    copy: ReadingCopy,
    onText: () -> Unit,
    onLink: () -> Unit,
    onDismiss: () -> Unit,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(text = { Text(copy.shareText, style = QhTheme.type.body, color = QhTheme.colors.ink) }, onClick = onText)
        DropdownMenuItem(text = { Text(copy.shareLink, style = QhTheme.type.body, color = QhTheme.colors.ink) }, onClick = onLink)
    }
}

/** Hands [text] to the system share sheet. */
internal fun Context.shareAyahText(text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    val chooser = Intent.createChooser(send, null)
    if (findComponentActivity() == null) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    startActivity(chooser)
}

private tailrec fun Context.findComponentActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.findComponentActivity()
    else -> null
}
