package tj.app.quran_todo.ui.reader.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.i18n.ReadingCopy
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * The «⋯» menu of the reader (stage 3): «Перейти к аяту», «Проверьте себя», «Тафсир суры» and «Закладка» (the bookmark of the ayah on
 * the reading line). A real menu, not a sheet: four short lines do not need a screen.
 */
@Composable
fun ReaderMenu(
    expanded: Boolean,
    copy: ReadingCopy,
    bookmarked: Boolean,
    onDismiss: () -> Unit,
    onGoTo: () -> Unit,
    onCheck: () -> Unit,
    onSurahTafsir: () -> Unit,
    onBookmark: () -> Unit,
    /** «Статус суры»: opens the surah sheet (its meaning, place, ayah count and status), which left the header. */
    surahStatusLabel: String? = null,
    onSurahStatus: (() -> Unit)? = null,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        MenuLine(Icons.Rounded.Tag, copy.menuGoTo) { onDismiss(); onGoTo() }
        MenuLine(Icons.Rounded.Visibility, copy.menuCheck) { onDismiss(); onCheck() }
        MenuLine(Icons.AutoMirrored.Rounded.MenuBook, copy.menuSurahTafsir) { onDismiss(); onSurahTafsir() }
        MenuLine(Icons.Rounded.Bookmark, if (bookmarked) copy.bookmarked else copy.menuBookmark) { onDismiss(); onBookmark() }
        if (surahStatusLabel != null && onSurahStatus != null) {
            HorizontalDivider(color = QhTheme.colors.hairline)
            MenuLine(Icons.Rounded.DataUsage, surahStatusLabel) { onDismiss(); onSurahStatus() }
        }
    }
}

@Composable
private fun MenuLine(icon: ImageVector, text: String, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(text, style = QhTheme.type.body, color = QhTheme.colors.ink) },
        leadingIcon = { Icon(icon, contentDescription = null, tint = QhTheme.colors.inkSecondary, modifier = Modifier.size(20.dp)) },
        onClick = onClick,
    )
}
