package tj.app.quran_todo.ui.lesson

import tj.app.quran_todo.ui.adaptive.readableWidth
import tj.app.quran_todo.common.analytics.tracked
import tj.app.quran_todo.ui.quran.displayQuranText
import tj.app.quran_todo.ui.haptics.HapticKind
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.common.utils.getQuranFontFamily
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.components.QhCard
import tj.app.quran_todo.ui.components.QhCardStyle
import tj.app.quran_todo.hifz.schedule.HifzConstants
import tj.app.quran_todo.ui.i18n.LessonCopy
import tj.app.quran_todo.hifz.model.AyahRange
import tj.app.quran_todo.ui.i18n.readerVoiceCopy
import tj.app.quran_todo.ui.i18n.rememberLessonCardCopy
import tj.app.quran_todo.ui.i18n.rememberListenCopy
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme
import tj.app.quran_todo.ui.theme.rememberArabicSize

/**
 * One repetition of the Recent or Old block ("2 of 5"): first the card of the passage with "listen first", then
 * "Recall". Grading it writes the repetition and the lesson moves to the next card.
 */
@Composable
internal fun ReviewCard(viewModel: LessonViewModel, copy: LessonCopy, work: LessonUi.Working, onOpenMemory: ((AyahRange) -> Unit)? = null) {
    val card = work.card as LessonCard.Review
    if (work.progress.phase == CardPhase.Recall) {
        // The surah, its range and "Recent · 2 of 5" scroll with the ayahs (RecallStage draws them).
        RecallStage(viewModel, copy, work)
    } else {
        ReviewIntro(viewModel = viewModel, copy = copy, work = work, card = card, onOpenMemory = onOpenMemory)
    }
}

/**
 * The title of a repetition (phase 6): "Recent · Al-Mulk 1-15 · ≈4 min", "Yesterday's · ..." for the passage learned yesterday, and
 * "Old · p. 562-563 · ≈5 min" for the Old block (the pages of the passage; the surah when its pages are not known).
 */
@Composable
internal fun rememberReviewTitle(viewModel: LessonViewModel, copy: LessonCopy, card: LessonCard.Review): String {
    val language = LocalAppLanguage.current
    val cardCopy = rememberLessonCardCopy()
    val names by viewModel.chapterNames.collectAsState()
    val item = card.item
    val surahName = viewModel.surahTitle(item.surah, language, names)
    return remember(card.key, card.block, item, cardCopy, copy, surahName) {
        val name = when {
            card.block == LessonBlock.Old -> copy.stepOld
            item.yesterday -> cardCopy.yesterdayTitle
            else -> copy.stepRecent
        }
        val first = item.firstPage
        val last = item.lastPage
        val detail = if (card.block == LessonBlock.Old && first != null && last != null) {
            cardCopy.pages((minOf(first, last)..maxOf(first, last)).toList())
        } else {
            LessonSummaryBuilder.rangeText(surahName, item.startAyah, item.endAyah)
        }
        cardCopy.blockTitle(name, detail, HifzConstants.minutes(item.estimateSeconds).coerceAtLeast(1))
    }
}

@Composable
private fun ReviewIntro(viewModel: LessonViewModel, copy: LessonCopy, work: LessonUi.Working, card: LessonCard.Review, onOpenMemory: ((AyahRange) -> Unit)?) {
    val appLanguage = LocalAppLanguage.current
    val voiceCopy = remember(appLanguage) { readerVoiceCopy(appLanguage) }
    val colors = QhTheme.colors
    val type = QhTheme.type
    val language = LocalAppLanguage.current
    val names by viewModel.chapterNames.collectAsState()
    val audio by viewModel.audioState.collectAsState()
    val listenCopy = rememberListenCopy()
    val listenedToday by viewModel.listenedToday.collectAsState()
    val range = card.range
    val title = viewModel.surahTitle(range.surah, language, names)
    val arabic = viewModel.surahArabicName(range.surah, names)
    val family = getQuranFontFamily()
    val arabicSize = rememberArabicSize(38f)
    val arabicStyle = remember(type, family, arabicSize) { type.quranHeader(family, arabicSize) }
    val item = card.item

    Column(Modifier.fillMaxSize()) {
    Column(
        Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .readableWidth()
            .padding(horizontal = QhSpacing.screen)
            .padding(top = QhSpacing.x4, bottom = QhSpacing.x3),
        verticalArrangement = Arrangement.spacedBy(QhSpacing.x5),
    ) {
        QhCard(
            modifier = Modifier.fillMaxWidth(),
            style = QhCardStyle.Hero,
            contentPadding = PaddingValues(QhSpacing.cardLarge),
        ) {
            // Sentence case, the secondary ink (the gold on the mint card is under 4.5:1); "1 of 1" is not said.
            Text(text = rememberReviewTitle(viewModel, copy, card), style = type.label, color = colors.inkSecondary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            if (card.total > 1) {
                Text(
                    text = copy.stepProgress(card.position, card.total),
                    style = type.callout,
                    color = colors.inkSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = QhSpacing.x1),
                )
            }
            if (arabic.isNotEmpty()) {
                Text(
                    text = displayQuranText(arabic),
                    style = arabicStyle,
                    color = colors.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = QhSpacing.x4),
                )
            }
            Text(
                text = title,
                style = type.headline,
                color = colors.ink,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = QhSpacing.x2)
                    .semantics { heading() },
            )
            // The title line above already names the ayahs; only the Old block (named by pages) needs the range.
            if (card.block == LessonBlock.Old) {
                Text(
                    text = copy.range(range.startAyah, range.endAyah),
                    style = type.body,
                    color = colors.inkSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (card.block == LessonBlock.Old && item.passageId in listenedToday) {
                // Listening is a help: the card is still to be recalled, it only says the passage was heard today.
                Text(
                    text = listenCopy.listenedBadge,
                    style = type.callout,
                    color = colors.learned,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = QhSpacing.x3),
                )
            }
            // No count of overdue days here (UX26): never "you missed N days".
            if (item.hardAyahs.isNotEmpty()) {
                Text(
                    text = copy.hardCount(item.hardAyahs.size),
                    style = type.callout,
                    color = colors.inkSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = QhSpacing.x3),
                )
            }
        }
    }
    // The one bottom bar: listen first (quiet) and the main button.
    LessonBottomBar {
        QhButton(
            text = if (audio.playing) copy.listenPause else copy.listenFirst,
            onClick = tracked("review_intro_toggle_listen_once") { viewModel.toggleListenOnce(work) },
            modifier = Modifier.fillMaxWidth(),
            variant = QhButtonVariant.Tonal,
            size = QhButtonSize.M,
            icon = if (audio.playing) Icons.Rounded.Pause else Icons.Rounded.Headphones,
            haptic = HapticKind.Tick,
        )
        // «По памяти»: the mushaf opens on the passage and the voice session starts on exactly its ayahs.
        if (onOpenMemory != null) {
            QhButton(
                text = voiceCopy.memoryMode,
                onClick = tracked("lesson_memory_start") { onOpenMemory(range) },
                modifier = Modifier.fillMaxWidth(),
                variant = QhButtonVariant.Tonal,
                size = QhButtonSize.M,
                icon = Icons.Rounded.Mic,
            )
        }
        QhButton(
            text = copy.startRecall,
            onClick = tracked("review_intro_next") { viewModel.next(work) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
    }
}
