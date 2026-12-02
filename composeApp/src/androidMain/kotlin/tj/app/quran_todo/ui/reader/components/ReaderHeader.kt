package tj.app.quran_todo.ui.reader.components

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.data.database.entity.todo.SurahTodoStatus
import tj.app.quran_todo.ui.components.SurahCartouche
import tj.app.quran_todo.ui.motion.CelebrationBurst
import tj.app.quran_todo.ui.motion.SharedKeys
import tj.app.quran_todo.ui.motion.SharedResize
import tj.app.quran_todo.ui.motion.sharedBoundsKey
import tj.app.quran_todo.ui.motion.sharedElementKey
import tj.app.quran_todo.ui.reader.BismillahText
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/** What the header shows about the surah. */
class ReaderHeaderData(
    val surahNumber: Int,
    val origin: String,
    val arabicName: String,
    val showBismillah: Boolean,
    /** False when the header scrolls away at once (audio is playing here); it then takes no part in shared transitions. */
    val sharesElements: Boolean = true,
)

/**
 * First item of the list: the cartouche with the Arabic name and (for most surahs) the
 * Bismillah on its own line. The name in Latin letters, the meaning, the place and the count of ayahs, and the status are in the
 * surah sheet, so the first ayah is high on the screen. The cartouche is a shared element of the transition
 * from the surah row/card; the Bismillah enters with the rest of the content.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalSharedTransitionApi::class)
@Composable
fun ReaderHeader(
    data: ReaderHeaderData,
    status: SurahTodoStatus?,
    learnedFraction: Float,
    headerStyle: TextStyle,
    bismillahStyle: TextStyle,
    enter: ReaderEnterState,
    modifier: Modifier = Modifier,
    /** Bumped when the surah has just been marked learned: a burst of particles around the cartouche. */
    celebration: Int = 0,
) {
    val colors = QhTheme.colors
    val type = QhTheme.type
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = QhSpacing.screen)
            .padding(top = QhSpacing.x2, bottom = QhSpacing.x2),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Only the cartouche and the Bismillah, as on iOS: the number and the status live in the surah sheet.
        Box(Modifier.fillMaxWidth()) {
            SurahCartouche(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (data.sharesElements) {
                            Modifier.sharedBoundsKey(SharedKeys.surahContainer(data.origin, data.surahNumber), SharedResize.Remeasure)
                        } else {
                            Modifier
                        },
                    ),
            ) {
                // Wrap-content bounds on purpose: the row's Arabic name is as wide as its letters, and a text that
                // fills the cartouche would make the Scale transition blow the small name up to that width.
                // The cartouche centers it.
                Text(
                    text = data.arabicName,
                    style = headerStyle,
                    color = colors.ink,
                    textAlign = TextAlign.Center,
                    modifier = if (data.sharesElements) {
                        Modifier.sharedBoundsKey(SharedKeys.surahArabic(data.origin, data.surahNumber), SharedResize.Scale)
                    } else {
                        Modifier
                    },
                )
            }
            CelebrationBurst(trigger = celebration, modifier = Modifier.matchParentSize(), radius = 90.dp)
        }
        Spacer(Modifier.height(QhSpacing.x4))
        Column(
            Modifier
                .fillMaxWidth()
                .readerEnter(enter),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (data.showBismillah) {
                Text(
                    text = BismillahText,
                    style = bismillahStyle,
                    color = colors.ink,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = QhSpacing.x2),
                )
            }
        }
    }
}
