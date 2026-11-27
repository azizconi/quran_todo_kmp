package tj.app.quran_todo.ui.feed

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.ui.home.components.FeedEntryRow
import tj.app.quran_todo.ui.i18n.feedCopy
import tj.app.quran_todo.ui.navigation.Dest

/**
 * The «Смыслы: аят за аятом» card of the Quran tab. A placeholder from the UX26 base commit: package G builds the real card
 * («Продолжить · <place>» opens `Dest.Feed()`, «Выбрать суру» opens `Dest.Feed(pick = true)`); package H places it on the Quran tab
 * and passes [onOpen] through to the navigation. Keep this signature.
 */
@Composable
fun FeedEntryCard(onOpen: (Dest.Feed) -> Unit, modifier: Modifier = Modifier) {
    val language = LocalAppLanguage.current
    val text = remember(language) { feedCopy(language) }
    FeedEntryRow(text = text.entry, onClick = { onOpen(Dest.Feed()) }, modifier = modifier)
}
