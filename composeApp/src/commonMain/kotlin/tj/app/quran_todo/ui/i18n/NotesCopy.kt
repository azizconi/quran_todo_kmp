package tj.app.quran_todo.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage

/**
 * The teaching empty state of "My notes" (UX26-I): what a note is and how to make the first one, with a button to the place where it
 * is made. The lead line of the screen is `FeaturesCopy.oneLine(NOTES)`; the rest of the screen's words live in [AnalyticsCopy].
 * The Tajik, Uzbek and Turkish texts are to be checked by native speakers.
 */
@Immutable
data class NotesCopy(
    val language: AppLanguage,
    val emptyTitle: String,
    val emptyBody: String,
    /** The button of the empty state: goes to the Quran, where an ayah is tapped. */
    val emptyAction: String,
)

@Composable
fun rememberNotesCopy(language: AppLanguage = LocalAppLanguage.current): NotesCopy = remember(language) { notesCopy(language) }

fun notesCopy(language: AppLanguage): NotesCopy = when (language) {
    AppLanguage.RU -> NotesCopy(
        language = language,
        emptyTitle = "Заметок пока нет",
        emptyBody = "Нажмите на номер аята и выберите «Заметка». Ваша мысль появится здесь.",
        emptyAction = "Открыть Коран",
    )
    AppLanguage.EN -> NotesCopy(
        language = language,
        emptyTitle = "No notes yet",
        emptyBody = "Tap an ayah number and choose “Note”. Your thought will appear here.",
        emptyAction = "Open the Quran",
    )
    AppLanguage.TG -> NotesCopy(
        language = language,
        emptyTitle = "Ҳоло ёддошт нест",
        emptyBody = "Рақами оятро пахш кунед ва «Ёддошт»-ро интихоб кунед. Фикри шумо дар ин ҷо пайдо мешавад.",
        emptyAction = "Кушодани Қуръон",
    )
    AppLanguage.UZ -> NotesCopy(
        language = language,
        emptyTitle = "Hozircha eslatma yo‘q",
        emptyBody = "Oyat raqamini bosing va «Eslatma»ni tanlang. Fikringiz shu yerda ko‘rinadi.",
        emptyAction = "Qur’onni ochish",
    )
    AppLanguage.TR -> NotesCopy(
        language = language,
        emptyTitle = "Henüz not yok",
        emptyBody = "Ayet numarasına dokunun ve «Not»u seçin. Düşünceniz burada görünür.",
        emptyAction = "Kur’an’ı aç",
    )
}
