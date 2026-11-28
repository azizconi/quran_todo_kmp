package tj.app.quran_todo.ui.feed

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tj.app.quran_todo.common.utils.getQuranFontFamily
import tj.app.quran_todo.ui.i18n.FeedCopy
import tj.app.quran_todo.ui.i18n.ReadingCopy
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * The page after the last ayah of a surah (§3.7): the name of the surah in the font of the Quran, what comes next («Следующая: Аль-Имран»)
 * and, when the plan of a khatm has something to mark, the offer «Отметить хатм до стр. N». Swiping on goes to the next surah; the line
 * with its name does the same by a tap.
 */
@Composable
internal fun SurahEndPage(
    surah: Int,
    next: Int?,
    ui: FeedUi,
    copy: FeedCopy,
    reading: ReadingCopy,
    topSpace: Dp,
    bottomSpace: Dp,
    onOpenNext: (Int) -> Unit,
    onMarkKhatm: () -> Unit,
) {
    val colors = QhTheme.colors
    val type = QhTheme.type
    val family = getQuranFontFamily()
    val arabicName = ui.surahNames.firstOrNull { it.number == surah }?.arabic.orEmpty()
    val name = ui.surahNames.firstOrNull { it.number == surah }?.name ?: "№ $surah"
    val nextName = next?.let { number -> ui.surahNames.firstOrNull { it.number == number }?.name ?: "№ $number" }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = QhSpacing.screen, end = EndInset)
            .padding(top = topSpace, bottom = bottomSpace),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .width(48.dp)
                .height(2.dp)
                .clip(QhTheme.shapes.full)
                .background(colors.hairline),
        )
        Text(
            text = reading.surahEndTitle,
            style = type.callout,
            color = colors.inkSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = QhSpacing.x4),
        )
        if (arabicName.isNotBlank()) {
            Text(
                text = arabicName,
                style = type.quranBody(family, 44.sp),
                color = colors.ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = QhSpacing.x6),
            )
        }
        Text(
            text = name,
            style = type.title2,
            color = colors.inkSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = QhSpacing.x2).semantics { heading() },
        )
        if (next != null && nextName != null) {
            Text(
                text = reading.surahEnd(nextName),
                style = type.title2,
                color = colors.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(top = QhSpacing.x8)
                    .pressable(onClick = { onOpenNext(next) }, shape = QhTheme.shapes.md)
                    .padding(horizontal = QhSpacing.x4, vertical = QhSpacing.x3),
            )
        }
        val khatm = ui.khatmOfferPage
        if (khatm != null) {
            Text(
                text = copy.markKhatm(khatm),
                style = type.callout,
                color = colors.inkSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(top = QhSpacing.x4)
                    .pressable(onClick = onMarkKhatm, shape = QhTheme.shapes.md)
                    .padding(horizontal = QhSpacing.x4, vertical = QhSpacing.x3),
            )
        }
    }
}

/** Room kept free at the right of the text for the scale of the surah. */
internal val EndInset = 32.dp
