package tj.app.quran_todo.ui.feed

import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.invisibleToUser
import androidx.compose.ui.text.style.TextOverflow
import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.ui.i18n.ayahCountLabel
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
 * The page after the last ayah of a surah (mockup ScrollEnd): the chip «✓ Аль-Фатиха прочитана», the name of the NEXT surah in the font
 * of the Quran between two gold lines, «Следующая сура · Аль-Бакара · 286 аятов». Swiping on goes to the next surah; the block with its name does the same by a tap. When the plan of a
 * khatm has something to mark, the offer «Отметить хатм до стр. N» stands under it.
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
    val name = ui.surahNames.firstOrNull { it.number == surah }?.name ?: "№ $surah"
    val nextInfo = next?.let { number -> ui.surahNames.firstOrNull { it.number == number } }
    val nextName = next?.let { number -> nextInfo?.name ?: "№ $number" }
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SideInset)
                .padding(top = topSpace, bottom = bottomSpace),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Row(
                Modifier
                    .clip(QhTheme.shapes.full)
                    .background(colors.primaryContainer)
                    .padding(start = QhSpacing.x2, end = QhSpacing.x3, top = 5.dp, bottom = 5.dp)
                    .semantics { heading() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2),
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.onPrimaryContainer, modifier = Modifier.size(16.dp))
                Text(text = copy.endRead(name), style = type.label, color = colors.onPrimaryContainer, textAlign = TextAlign.Center)
            }
            if (next != null && nextName != null) {
                Column(
                    Modifier
                        .padding(top = QhSpacing.x8)
                        .pressable(onClick = tracked("surah_end_page_open_next") { onOpenNext(next) }, shape = QhTheme.shapes.md)
                        .padding(horizontal = QhSpacing.x4, vertical = QhSpacing.x2),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(Modifier.width(48.dp).height(1.dp).background(colors.gold))
                        val arabic = nextInfo?.arabic.orEmpty()
                        if (arabic.isNotBlank()) {
                            Text(
                                text = arabic,
                                style = type.quranBody(family, 48.sp),
                                color = colors.ink,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f, fill = false).semantics { invisibleToUser() },
                            )
                        }
                        Box(Modifier.width(48.dp).height(1.dp).background(colors.gold))
                    }
                    Text(
                        text = copy.endNext,
                        style = type.label,
                        color = colors.inkSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = QhSpacing.x2),
                    )
                    Text(
                        text = copy.endNextLine(nextName, ayahCountLabel(QuranFacts.ayahCount(next), copy.language)),
                        style = type.title1,
                        color = colors.ink,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = QhSpacing.x1),
                    )
                }
            }
            val khatm = ui.khatmOfferPage
            if (khatm != null) {
                Text(
                    text = copy.markKhatm(khatm),
                    style = type.callout,
                    color = colors.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .padding(top = QhSpacing.x4)
                        .pressable(onClick = tracked("surah_end_page_mark_khatm", onMarkKhatm), shape = QhTheme.shapes.md)
                        .padding(horizontal = QhSpacing.x4, vertical = QhSpacing.x3),
                )
            }
        }
    }
}

/**
 * The side margin of the text, the same on the left and the right (owner 2026-12-01: the text stands in the middle of the screen and must be wide enough to read). On the
 * right it keeps the scale line (24 dp) and a gap free; the left takes the same, so the text is centred. The actions stand in a row at
 * the bottom (not at the sides), so the text gets the width: 36 dp each side.
 */
internal val SideInset = 36.dp
