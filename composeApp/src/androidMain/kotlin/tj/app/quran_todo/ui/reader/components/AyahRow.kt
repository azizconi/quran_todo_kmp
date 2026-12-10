package tj.app.quran_todo.ui.reader.components

import tj.app.quran_todo.common.analytics.tracked
import tj.app.quran_todo.common.analytics.trackedLongPress
import tj.app.quran_todo.ui.quran.displayQuranText
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import tj.app.quran_todo.common.utils.getQuranFontFamily
import tj.app.quran_todo.ui.motion.orSnap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import tj.app.quran_todo.common.mushaf.AyahKey
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.StickyNote2
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.koin.compose.koinInject
import tj.app.quran_todo.common.audio.timing.wordRanges
import tj.app.quran_todo.data.database.entity.quran.AyahEntity
import tj.app.quran_todo.data.database.entity.todo.AyahTodoStatus
import tj.app.quran_todo.ui.hifz.HifzAyahContent
import tj.app.quran_todo.ui.hifz.HifzNumberRing
import tj.app.quran_todo.ui.hifz.HifzRowState
import tj.app.quran_todo.ui.hifz.hifzRow
import tj.app.quran_todo.ui.i18n.MushafCopy
import tj.app.quran_todo.ui.i18n.ReaderCopy
import tj.app.quran_todo.ui.i18n.rememberAyahActionsCopy
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.playback.FollowedArabicText
import tj.app.quran_todo.ui.playback.WordFollow
import tj.app.quran_todo.ui.reader.AyahMarks
import tj.app.quran_todo.ui.reader.AyahWords
import tj.app.quran_todo.common.similar.SimilarMarksMode
import tj.app.quran_todo.ui.similar.SimilarColorChip
import tj.app.quran_todo.ui.similar.SimilarColorStore
import tj.app.quran_todo.ui.similar.SimilarGroupBadge
import tj.app.quran_todo.ui.similar.SimilarMark
import tj.app.quran_todo.ui.similar.SimilarStore
import tj.app.quran_todo.ui.similar.groupColors
import tj.app.quran_todo.ui.similar.similarTintOf
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.tajweed.TajweedArabicText
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme
import tj.app.quran_todo.ui.translation.FootnoteText
import tj.app.quran_todo.ui.words.WordMeaningSelection

/** Where an ayah sits inside the passage that is being repeated (it draws a gold bracket on the right). */
enum class RangePosition { None, Single, Start, Middle, End }

fun rangePositionOf(index: Int, range: IntRange?): RangePosition = when {
    range == null || index !in range -> RangePosition.None
    range.first == range.last -> RangePosition.Single
    index == range.first -> RangePosition.Start
    index == range.last -> RangePosition.End
    else -> RangePosition.Middle
}

/** Everything one ayah row needs besides the callbacks. All of it is cheap to compare. */
@Immutable
data class AyahRowModel(
    val ayah: AyahEntity,
    val index: Int,
    /** Arabic text without the Bismillah that the header shows on its own line. */
    val arabic: String,
    val translation: String?,
    /** QuranEnc footnotes of this ayah (task F4b): the string of the API, null when there are none. */
    val footnotes: String? = null,
    val status: AyahTodoStatus?,
    val weak: Boolean,
    val hasNote: Boolean,
    /** The playing or picked ayah: tinted background and gold bar. */
    val current: Boolean,
    /** Briefly marked when the reader opened on this ayah. */
    val flash: Boolean,
    val range: RangePosition,
    /** Where a juz, a quarter of a hizb or a page starts, and the sajda sign (D1); worked out once per surah. */
    val marks: AyahMarks = AyahMarks.None,
)

/** The settings every visible row would otherwise read on its own; the list reads them once and hands them down. */
@Immutable
internal data class AyahRowPrefs(
    val meaningsOn: Boolean,
    /** Null: the marks are off, or the index is not read yet. */
    val similarIndex: tj.app.quran_todo.common.similar.SimilarIndex?,
    val tajweed: tj.app.quran_todo.ui.tajweed.TajweedUi,
    /** M5: the mode of the similar ayahs and "easy to mix up only"; with [SimilarMarksMode.Color] the index is given too. */
    val similarMode: SimilarMarksMode = SimilarMarksMode.Off,
    val similarEasyOnly: Boolean = true,
)

@Composable
internal fun rememberAyahRowPrefs(): AyahRowPrefs {
    val meaningsOn by koinInject<UiPrefs>().wordMeanings.collectAsState()
    val mode by koinInject<UiPrefs>().similarMarksMode.collectAsState()
    val easyOnly by koinInject<UiPrefs>().similarColorEasyOnly.collectAsState()
    val index by koinInject<tj.app.quran_todo.ui.similar.SimilarStore>().index.collectAsState()
    val tajweed = tj.app.quran_todo.ui.tajweed.rememberTajweedUi()
    return remember(meaningsOn, mode, easyOnly, index, tajweed) {
        AyahRowPrefs(meaningsOn, if (mode != SimilarMarksMode.Off) index else null, tajweed, mode, easyOnly)
    }
}

/**
 * One ayah, as in the mushaf: the Arabic text right-aligned in the reading size with a generous line height and the sign
 * ﴿٢٥٥﴾ at the end of it, then the translation; no number ring and no separators. The current ayah gets a rounded
 * [readerHighlight] wash that fades in; a repeated passage is marked with a thin gold bracket on the right.
 */
@Composable
internal fun AyahRow(
    model: AyahRowModel,
    arabicStyle: TextStyle,
    translationStyle: TextStyle,
    copy: ReaderCopy,
    mushaf: MushafCopy,
    enter: ReaderEnterState,
    onSelect: (Int) -> Unit,
    onMore: (Int) -> Unit,
    modifier: Modifier = Modifier,
    /** Memorize mode: how this ayah is drawn in it. Null outside the mode, and the row is then as it always was. */
    hifz: HifzRowState? = null,
    /** Memorize mode: what sits under the text of the ayah (listen, reveal, ratings). */
    hifzControls: (@Composable () -> Unit)? = null,
    /** The translation could not be loaded: "Translation not loaded · Retry" takes its place (first ayah only). */
    translationMissing: Boolean = false,
    onRetryTranslation: () -> Unit = {},
    /**
     * Word by word (F1a): given to the ayah that sounds, is paused halfway or was picked, and to no other. The word being recited gets
     * a wash and the words can be tapped to play from them. Null for every other row, which is then drawn exactly as before.
     */
    follow: WordFollow? = null,
    /** The view «Только перевод»: the Arabic is not shown until a tap, and the tap on the ayah shows or hides it instead of opening the sheet. */
    arabicHidden: Boolean = false,
    tapReveals: Boolean = false,
    tapToShowArabic: String = "",
    onToggleArabic: (Int) -> Unit = {},
    /** Read once by the list ([rememberAyahRowPrefs]); null: the row reads the settings itself. */
    rowPrefs: AyahRowPrefs? = null,
    /** The place in plain digits ("94:5") shown above the text in the views that show the translation (`ReaderView.showsAyahLabel`); null: none. */
    ayahLabel: String? = null,
) {
    val colors = QhTheme.colors
    val reduced = LocalReducedMotion.current
    val marked = model.current || model.flash
    val highlight by animateFloatAsState(
        targetValue = if (marked) 1f else 0f,
        // Motion №17: the wash of the ayah that sounds takes 200 ms (150 ms under reduced motion).
        animationSpec = if (reduced) tween(150) else tween(200),
        label = "ayah-highlight",
    )
    val index = model.index
    val number = model.ayah.numberInSurah
    // Word meanings (F4b): with the setting on, a tap on a word of the text shows its meaning (and no longer seeks to it).
    val meaningsOn = if (rowPrefs != null) rowPrefs.meaningsOn else koinInject<UiPrefs>().wordMeanings.collectAsState().value
    val meaningSelection = remember(model.ayah.surahNumber, number) { WordMeaningSelection(model.ayah.surahNumber, number) }
    LaunchedEffect(meaningsOn) { if (!meaningsOn) meaningSelection.word = null }
    // M5 mode "Color": the colour of the group of this ayah (null: not coloured, or another mode) and the tint of its differing words.
    val colorStore = koinInject<SimilarColorStore>()
    val similarMode = rowPrefs?.similarMode ?: colorStore.mode.collectAsState().value
    val similarEasyOnly = rowPrefs?.similarEasyOnly ?: colorStore.easyOnly.collectAsState().value
    val similarIndex = if (similarMode == SimilarMarksMode.Color) (rowPrefs?.similarIndex ?: koinInject<SimilarStore>().index.collectAsState().value) else null
    val ayahColor = remember(similarMode, similarEasyOnly, similarIndex, model.ayah.surahNumber, number) {
        if (similarMode == SimilarMarksMode.Color && similarIndex != null) colorStore.ayahColor(AyahKey(model.ayah.surahNumber, number)) else null
    }
    val groupColors = ayahColor?.let { groupColors(it.colorIndex, colors.isDark) }
    val similarTint = remember(ayahColor, model.arabic, groupColors) { if (ayahColor != null && groupColors != null) similarTintOf(model.arabic, ayahColor, groupColors) else null }
    // The sign ﴿٢٥٥﴾ closes the Arabic text of the ayah; its number carries the status (learned / learning), a dot marks a weak ayah.
    val endMark = remember(number, model.status, model.weak, arabicStyle.fontSize, colors, groupColors) {
        ayahEndMark(
            number = number,
            bracketColor = colors.gold,
            numberColor = when (model.status) {
                AyahTodoStatus.LEARNED -> colors.learned
                AyahTodoStatus.LEARNING -> colors.learning
                null -> colors.primary
            },
            weak = model.weak,
            weakColor = colors.due,
            fontSize = arabicStyle.fontSize * 0.72f,
            similarInk = groupColors?.ink,
            similarFill = groupColors?.fill,
        )
    }

    // The same sign at 28 sp, alone, for the view «Только перевод» (a ring of the size of the Arabic would shout in a page of translation).
    val hiddenEndMark = remember(number, model.status, model.weak, colors, groupColors) {
        ayahEndMark(
            number = number,
            bracketColor = colors.gold,
            numberColor = when (model.status) {
                AyahTodoStatus.LEARNED -> colors.learned
                AyahTodoStatus.LEARNING -> colors.learning
                null -> colors.primary
            },
            weak = model.weak,
            weakColor = colors.due,
            fontSize = 28.sp,
            similarInk = groupColors?.ink,
            similarFill = groupColors?.fill,
        )
    }

    val ayahActions = remember(copy.ayahActions, index, onMore) {
        listOf(CustomAccessibilityAction(copy.ayahActions) { onMore(index); true })
    }
    Column(
        modifier
            .fillMaxWidth()
            .readerEnter(enter)
            .hifzRow(hifz)
            .then(
                if (hifz == null) {
                    Modifier.pressable(
                        onClick = tracked("ayah_row_toggle_arabic") { if (tapReveals) onToggleArabic(index) else onSelect(index) },
                        onLongClick = trackedLongPress("ayah_row_more") { onMore(index) },
                        scale = 0.995f,
                        onClickLabel = if (arabicHidden && tapToShowArabic.isNotEmpty()) tapToShowArabic else copy.selectAyah(number),
                    )
                } else {
                    // In the memorize mode only the controls under the current ayah and its text (hold to peek) react.
                    Modifier
                },
            )
            .semantics {
                selected = model.current
                if (hifz == null) customActions = ayahActions
            }
            .drawBehind { drawAyahDecoration(highlight, model.range, colors.readerHighlight, colors.gold) },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                // Screen inset + one step, as on iOS: the text sits a little inside the wash.
                .padding(horizontal = QhSpacing.screen + QhSpacing.x1)
                .padding(top = QhSpacing.x3, bottom = QhSpacing.x4),
        ) {
            // Where a juz, a hizb quarter or a page begins: one quiet line above the number (the hairline under the previous
            // ayah gives way to it).
            // Only where the juz or the hizb changes, with no page; never above the first ayah of a surah (the bar says where it is),
            // unless a juz or a hizb starts there and the surah is not Al-Fatiha.
            val marked = model.marks.juz != null || model.marks.hizbQuarter != null
            if (marked && (model.ayah.numberInSurah > 1 || model.ayah.surahNumber != 1)) {
                MushafMarkLine(line = remember(model.marks, mushaf) { mushaf.markLine(model.marks.copy(page = null)) })
            }
            if (hifz == null && ayahLabel != null) {
                // The place in plain digits above the text, like the verse key of other Quran apps; the end sign keeps the mushaf form.
                // The dot of a weak ayah belongs to the end sign; the label takes it over only while the Arabic (and its sign) is hidden.
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
                    AyahLabel(
                        text = ayahLabel,
                        status = model.status,
                        weak = model.weak && arabicHidden,
                        similarInk = groupColors?.ink,
                        similarFill = groupColors?.fill,
                    )
                    if (ayahColor != null && groupColors != null) {
                        SimilarGroupBadge(ayahColor.number, groupColors)
                    }
                }
                Spacer(Modifier.height(QhSpacing.x2))
            }
            if (hifz != null) {
                // Memorize mode keeps its own number ring with the status (the recall controls hang under the text).
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(QhSpacing.minTouch),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HifzNumberRing(number = number, status = model.status, weak = model.weak, state = hifz)
                    if (model.hasNote) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.StickyNote2,
                            contentDescription = copy.hasNote,
                            tint = colors.gold,
                            modifier = Modifier
                                .padding(start = QhSpacing.x2)
                                .size(18.dp),
                        )
                    }
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        val sajda = model.marks.sajda
                        if (sajda != null) SajdaSign(sajda = sajda, mushaf = mushaf, modifier = Modifier.padding(start = QhSpacing.x2))
                    }
                }
            }
            if (hifz == null) {
                // «Только перевод»: only the sign with the number stays in the place of the Arabic (the person chose this view; a tap on the
                // ayah still shows the Arabic, TalkBack says so). The two cross-fade gently instead of swapping.
                Crossfade(
                    targetState = arabicHidden,
                    modifier = Modifier.animateContentSize(QhMotion.gentle<IntSize>().orSnap()),
                    animationSpec = if (reduced) tween(150) else tween(260),
                    label = "ayah-arabic",
                ) { hidden ->
                    if (hidden && ayahLabel != null) {
                        // The label above stands in place of the lone sign: nothing is drawn here.
                        Spacer(Modifier.fillMaxWidth().height(0.dp))
                    } else if (hidden) {
                        Text(
                            text = hiddenEndMark,
                            style = QhTheme.type.quranInline(getQuranFontFamily(), 28.sp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else if (follow != null || meaningsOn) {
                        FollowedArabicText(
                            surah = model.ayah.surahNumber,
                            ayahInSurah = number,
                            words = remember(model.arabic) { AyahWords(model.arabic, wordRanges(model.arabic)) },
                            follow = follow,
                            style = arabicStyle,
                            color = colors.ink,
                            textAlign = TextAlign.Start,
                            modifier = Modifier.fillMaxWidth(),
                            meaning = if (meaningsOn) meaningSelection else null,
                            suffix = endMark,
                            similarTint = similarTint,
                        )
                    } else {
                        // Tajweed (F3b): the colours of the rules over this very text when the setting is on, the plain text when it is off.
                        TajweedArabicText(
                            surah = model.ayah.surahNumber,
                            ayahInSurah = number,
                            text = model.arabic,
                            style = arabicStyle,
                            color = colors.ink,
                            textAlign = TextAlign.Start,
                            modifier = Modifier.fillMaxWidth(),
                            suffix = endMark,
                            tajweed = rowPrefs?.tajweed,
                            similarTint = similarTint,
                        )
                    }
                }
                if (!model.translation.isNullOrBlank()) {
                    FootnoteText(
                        text = model.translation,
                        footnotes = model.footnotes,
                        style = translationStyle,
                        color = colors.inkSecondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            // Under the label alone the 8 dp below it are the whole gap.
                            .padding(top = if (arabicHidden && ayahLabel != null) 0.dp else QhSpacing.x3),
                    )
                } else if (translationMissing) {
                    TranslationMissingNote(copy = copy, onRetry = onRetryTranslation)
                }
                // Quiet extras, only when the ayah has them: a note, a sajda, similar ayahs.
                AyahExtras(model = model, copy = copy, mushaf = mushaf, rowPrefs = rowPrefs, similarMode = similarMode, ayahColor = ayahColor)
            } else {
                HifzAyahContent(
                    state = hifz,
                    arabic = displayQuranText(model.arabic),
                    arabicStyle = arabicStyle,
                    translation = model.translation,
                    translationStyle = translationStyle,
                )
                hifzControls?.invoke()
            }
        }
    }
}

/** A note mark, the sajda sign and the «Similar» chip under an ayah; nothing at all (no height) when it has none of them. */
@Composable
private fun AyahExtras(
    model: AyahRowModel,
    copy: ReaderCopy,
    mushaf: MushafCopy,
    rowPrefs: AyahRowPrefs?,
    similarMode: SimilarMarksMode,
    ayahColor: tj.app.quran_todo.common.similar.AyahColor?,
) {
    val colors = QhTheme.colors
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (model.hasNote) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.StickyNote2,
                contentDescription = copy.hasNote,
                tint = colors.gold,
                modifier = Modifier
                    .padding(end = QhSpacing.x2)
                    .size(18.dp),
            )
        }
        // The order of iOS: note, similar, sajda.
        if (similarMode == SimilarMarksMode.Color) {
            // M5: a coloured ayah has the chip of its group; an ayah that is not coloured shows nothing.
            if (ayahColor != null) SimilarColorChip(key = AyahKey(model.ayah.surahNumber, model.ayah.numberInSurah), color = ayahColor)
        } else if (rowPrefs != null) {
            SimilarMark(surah = model.ayah.surahNumber, ayah = model.ayah.numberInSurah, current = rowPrefs.similarIndex)
        } else if (similarMode == SimilarMarksMode.Marks) {
            SimilarMark(surah = model.ayah.surahNumber, ayah = model.ayah.numberInSurah)
        }
        val sajda = model.marks.sajda
        if (sajda != null) SajdaSign(sajda = sajda, mushaf = mushaf, modifier = Modifier.padding(start = QhSpacing.x2))
    }
}

/** "Translation not loaded · Retry": the retry part is a button (a 48 dp touch target without a visible box). */
@Composable
internal fun TranslationMissingNote(
    copy: ReaderCopy,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = QhTheme.colors
    val type = QhTheme.type
    Row(
        modifier
            .fillMaxWidth()
            .padding(top = QhSpacing.x1),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "${copy.translationNotLoaded} · ",
            style = type.callout,
            color = colors.inkSecondary,
        )
        Box(
            Modifier
                .heightIn(min = QhSpacing.minTouch)
                .pressable(onClick = tracked("translation_missing_note_retry", onRetry), shape = QhTheme.shapes.sm, onClickLabel = copy.retry)
                .padding(horizontal = QhSpacing.x1),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = copy.retry,
                style = type.callout,
                color = colors.primary,
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawAyahDecoration(
    highlight: Float,
    range: RangePosition,
    wash: Color,
    gold: Color,
) {
    if (highlight > 0f) {
        // The mockup: a soft rounded card, no bar.
        val inset = 8.dp.toPx()
        drawRoundRect(
            color = wash.copy(alpha = wash.alpha * highlight),
            topLeft = Offset(inset, 0f),
            size = Size(size.width - inset * 2, size.height),
            cornerRadius = CornerRadius(16.dp.toPx()),
        )
    }
    if (range != RangePosition.None) {
        val line = 1.5.dp.toPx()
        val x = size.width - 8.dp.toPx()
        val tick = 6.dp.toPx()
        val inset = 6.dp.toPx()
        val top = if (range == RangePosition.Start || range == RangePosition.Single) inset else 0f
        val bottom = if (range == RangePosition.End || range == RangePosition.Single) size.height - inset else size.height
        val color = gold.copy(alpha = 0.85f)
        drawLine(color, Offset(x, top), Offset(x, bottom), strokeWidth = line)
        if (range == RangePosition.Start || range == RangePosition.Single) {
            drawLine(color, Offset(x, top), Offset(x - tick, top), strokeWidth = line)
        }
        if (range == RangePosition.End || range == RangePosition.Single) {
            drawLine(color, Offset(x, bottom), Offset(x - tick, bottom), strokeWidth = line)
        }
    }
}
