package tj.app.quran_todo.ui.mushaf

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject
import tj.app.quran_todo.common.analytics.tracked
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.common.mushaf.AyahKey
import tj.app.quran_todo.common.settings.LocalAppSettings
import tj.app.quran_todo.common.tafsir.TafsirSource
import tj.app.quran_todo.common.theme.ReadingFontStyle
import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.domain.use_case.GetAyahTranslationsUseCase
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.components.QhChip
import tj.app.quran_todo.ui.components.QhIconButton
import tj.app.quran_todo.ui.components.QhSegmentedControl
import tj.app.quran_todo.ui.components.Skeleton
import tj.app.quran_todo.ui.i18n.MushafViewCopy
import tj.app.quran_todo.ui.i18n.ReaderVoiceCopy
import tj.app.quran_todo.ui.i18n.rememberTafsirCopy
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.quran.displayQuranText
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.tafsir.PassageNotes
import tj.app.quran_todo.ui.tafsir.PassageText
import tj.app.quran_todo.ui.tafsir.TafsirLoad
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme
import tj.app.quran_todo.ui.theme.tabular
import tj.app.quran_todo.ui.translation.FootnoteText
import tj.app.quran_todo.ui.words.WordMeaningsStore
import tj.app.quran_todo.common.tafsir.TafsirProvider
import tj.app.quran_todo.common.words.WordMeaningsChapter
import tj.app.quran_todo.ui.tafsir.TafsirChapters

/** The tabs of the meanings pane. */
private enum class MeaningsTab { Translation, Tafsir, Words }

/**
 * The pane of «Страница и смыслы»: Перевод / Тафсир / Слова for the ayahs of the page on screen. [marked] is the selected or playing
 * ayah: it is drawn on the page and here, and a tap on an ayah here ([onSelect]) selects it on the page too. The texts are the ones the
 * ayah sheet, the tafsir screen and the word meanings already use (nothing is written here), so their sources and terms are the same.
 */
@Composable
internal fun MeaningsPane(
    ayahs: List<AyahKey>,
    marked: AyahKey?,
    onSelect: (AyahKey) -> Unit,
    wordTexts: Map<AyahKey, List<String>>,
    hafs: FontFamily,
    copy: MushafViewCopy,
    modifier: Modifier = Modifier,
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val colors = QhTheme.colors
    Column(modifier.background(colors.readerBg)) {
        QhSegmentedControl(
            options = listOf(copy.tabTranslation, copy.tabTafsir, copy.tabWords),
            selectedIndex = tab,
            onSelect = { tab = it },
            modifier = Modifier.padding(horizontal = QhSpacing.x3, vertical = QhSpacing.x2),
        )
        when (MeaningsTab.entries[tab]) {
            MeaningsTab.Translation -> TranslationList(ayahs, marked, onSelect, copy, Modifier.weight(1f).fillMaxWidth())
            MeaningsTab.Tafsir -> OneAyahColumn(ayahs, marked, onSelect, copy, Modifier.weight(1f).fillMaxWidth()) { key ->
                TafsirBody(key)
            }
            MeaningsTab.Words -> OneAyahColumn(ayahs, marked, onSelect, copy, Modifier.weight(1f).fillMaxWidth()) { key ->
                WordsBody(key, wordTexts[key], hafs)
            }
        }
    }
}

/** The translation of every ayah of the page, the marked one tinted and scrolled into view. */
@Composable
private fun TranslationList(
    ayahs: List<AyahKey>,
    marked: AyahKey?,
    onSelect: (AyahKey) -> Unit,
    copy: MushafViewCopy,
    modifier: Modifier,
) {
    val language = LocalAppLanguage.current
    val tafsirCopy = rememberTafsirCopy(language)
    val useCase = koinInject<GetAyahTranslationsUseCase>()
    val colors = QhTheme.colors
    val surahs = remember(ayahs) { ayahs.map { it.surah }.distinct() }
    var attempt by remember { mutableIntStateOf(0) }
    // The translation by global ayah number and the notes of QuranEnc; null while on the way, empty when neither the phone nor the network has it.
    val loaded by produceState<Pair<Map<Int, String>, Map<Int, String>>?>(null, surahs, language, attempt) {
        value = withContext(Dispatchers.IO) {
            val texts = HashMap<Int, String>()
            val notes = HashMap<Int, String>()
            for (surah in surahs) {
                val count = QuranFacts.ayahCount(surah)
                texts += useCase(surah, language, count, force = attempt > 0)
                notes += runCatching { useCase.footnotes(surah, language, count) }.getOrDefault(emptyMap())
            }
            texts to notes
        }
    }
    val state = loaded
    when {
        state == null -> PaneSkeleton(modifier)
        state.first.isEmpty() -> Column(modifier.padding(QhSpacing.x4), verticalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
            Text(tafsirCopy.needInternet, style = QhTheme.type.body, color = colors.inkSecondary)
            QhButton(text = tafsirCopy.retry, onClick = tracked("mushaf_pane_translation_retry") { attempt++ }, variant = QhButtonVariant.Tonal, size = QhButtonSize.M)
        }
        else -> {
            val listState = rememberLazyListState()
            LaunchedEffect(marked, ayahs) {
                val at = ayahs.indexOf(marked)
                if (at >= 0) listState.animateScrollToItem(at)
            }
            LazyColumn(modifier, state = listState, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = QhSpacing.x3, vertical = QhSpacing.x2)) {
                itemsIndexed(ayahs, key = { _, key -> key.text }) { _, key ->
                    val global = QuranFacts.firstAyahNumber(key.surah) + key.ayah - 1
                    val text = state.first[global]
                    val isMarked = key == marked
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isMarked) colors.primaryContainer.copy(alpha = 0.55f) else colors.readerBg)
                            .pressable(onClick = tracked("mushaf_pane_ayah") { onSelect(key) }, shape = RoundedCornerShape(12.dp), onClickLabel = key.text)
                            .padding(horizontal = QhSpacing.x3, vertical = QhSpacing.x2),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(key.text, style = QhTheme.type.label.tabular(), color = colors.inkSecondary)
                        if (text.isNullOrBlank()) {
                            Text(copy.noTranslation, style = QhTheme.type.body, color = colors.inkTertiary)
                        } else {
                            FootnoteText(text = text, footnotes = state.second[global], style = QhTheme.type.body, color = colors.ink)
                        }
                    }
                }
            }
        }
    }
}

/** A row of the ayah numbers of the page (the marked one chosen) over the content for that one ayah: the tafsir and the words. */
@Composable
private fun OneAyahColumn(
    ayahs: List<AyahKey>,
    marked: AyahKey?,
    onSelect: (AyahKey) -> Unit,
    copy: MushafViewCopy,
    modifier: Modifier,
    content: @Composable (AyahKey) -> Unit,
) {
    val colors = QhTheme.colors
    val target = marked?.takeIf { it in ayahs } ?: ayahs.firstOrNull()
    Column(modifier) {
        val scroll = rememberScrollState()
        Row(
            Modifier.fillMaxWidth().horizontalScroll(scroll).padding(horizontal = QhSpacing.x3),
            horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2),
        ) {
            ayahs.forEach { key ->
                QhChip(label = key.ayah.toString(), selected = key == target, onClick = tracked("mushaf_pane_ayah_chip") { onSelect(key) })
            }
        }
        if (marked == null) {
            Text(copy.tapAyahHint, style = QhTheme.type.callout, color = colors.inkSecondary, modifier = Modifier.padding(horizontal = QhSpacing.x4, vertical = QhSpacing.x1))
        }
        if (target != null) {
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(QhSpacing.x4)) { content(target) }
        }
    }
}

/** The commentary of [key] in the source of the tafsir screen (the one chosen last, else the default of the language). */
@Composable
private fun TafsirBody(key: AyahKey) {
    val language = LocalAppLanguage.current
    val copy = rememberTafsirCopy(language)
    val uiPrefs = koinInject<UiPrefs>()
    val store = koinInject<TafsirChapters>()
    val colors = QhTheme.colors
    val type = QhTheme.type
    val saved by uiPrefs.tafsirSource.collectAsState()
    val chips = remember(language) { TafsirSource.chipsFor(language) }
    val source = TafsirSource.byKey(saved)?.takeIf { it in chips } ?: TafsirSource.defaultFor(language)
    var attempt by remember { mutableIntStateOf(0) }
    val load by produceState<TafsirLoad>(TafsirLoad.Loading, source, key.surah, attempt) {
        val local = store.local(source, key.surah)
        if (local != null) {
            value = TafsirLoad.Ready(local)
            return@produceState
        }
        value = TafsirLoad.Loading
        value = store.load(source, key.surah, force = attempt > 0)?.let { TafsirLoad.Ready(it) } ?: TafsirLoad.Missing
    }
    val fontSize = LocalAppSettings.current.readingFontSize
    val bodySize = (fontSize * 0.62f).coerceIn(15f, 24f)
    val quranFamily = tj.app.quran_todo.common.utils.getQuranFontFamily()
    val bodyStyle = remember(type, bodySize) { type.body.copy(fontSize = bodySize.sp, lineHeight = (bodySize * 1.55f).sp) }
    val arabicBodyStyle = remember(type, quranFamily, bodySize) { type.quranBody(quranFamily, (bodySize * 1.25f).sp) }
    Column(verticalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
            chips.forEach { entry ->
                QhChip(label = copy.chip(entry), selected = entry == source, onClick = tracked("mushaf_pane_tafsir_source") { uiPrefs.setTafsirSource(entry.key) })
            }
        }
        when (val state = load) {
            TafsirLoad.Loading -> PaneSkeleton(Modifier.fillMaxWidth())
            TafsirLoad.Missing -> {
                Text(copy.needInternet, style = type.body, color = colors.inkSecondary)
                QhButton(text = copy.retry, onClick = tracked("mushaf_pane_tafsir_retry") { attempt++ }, variant = QhButtonVariant.Tonal, size = QhButtonSize.M)
            }
            is TafsirLoad.Ready -> {
                val passage = state.chapter.passage(key.ayah)
                if (passage == null) {
                    Text(copy.chip(source), style = type.callout, color = colors.inkSecondary)
                } else {
                    PassageNotes(copy, source, key.surah, passage, language)
                    PassageText(
                        passage = passage,
                        source = source,
                        bodyStyle = if (source == TafsirSource.Muyassar) arabicBodyStyle else bodyStyle,
                        quranFamily = quranFamily,
                    )
                    if (source.provider == TafsirProvider.QuranEnc) {
                        Text(copy.creditLine(state.chapter.version), style = type.label, color = colors.inkTertiary)
                    }
                }
            }
        }
    }
}

/** The words of [key] one under another: the Arabic word of the page, its meaning and its transliteration (the meanings are in English). */
@Composable
private fun WordsBody(key: AyahKey, arabic: List<String>?, hafs: FontFamily) {
    val copy = rememberTafsirCopy()
    val colors = QhTheme.colors
    val type = QhTheme.type
    var attempt by remember { mutableIntStateOf(0) }
    val store = WordMeaningsStore.shared
    // null: on the way; the chapter is there or not (Missing).
    val loaded by produceState<Pair<Boolean, WordMeaningsChapter?>>(false to null, key.surah, attempt) {
        val local = store.local(key.surah)
        if (local != null) {
            value = true to local
            return@produceState
        }
        value = false to null
        value = true to store.load(key.surah, force = attempt > 0)
    }
    if (!loaded.first) {
        PaneSkeleton(Modifier.fillMaxWidth())
        return
    }
    val chapter = loaded.second
    if (chapter == null) {
        Column(verticalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
            Text(copy.wordsNeedInternet, style = type.body, color = colors.inkSecondary)
            QhButton(text = copy.retry, onClick = tracked("mushaf_pane_words_retry") { attempt++ }, variant = QhButtonVariant.Tonal, size = QhButtonSize.M)
        }
        return
    }
    val meanings = chapter.words[key.ayah]
    // A wrong meaning is worse than none: an ayah whose words do not line up with the page is not shown.
    if (meanings == null || arabic == null || meanings.size != arabic.size) {
        Text(copy.wordsUnavailable, style = type.body, color = colors.inkSecondary)
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
        meanings.forEachIndexed { index, meaning ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
                Text(
                    text = displayQuranText(arabic[index], ReadingFontStyle.MADINAH_MUSHAF),
                    style = type.quranBody(hafs, 26.sp),
                    color = colors.ink,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(96.dp),
                )
                Column(Modifier.weight(1f)) {
                    Text(meaning.text, style = type.body, color = colors.ink)
                    meaning.transliteration?.takeIf { it.isNotBlank() }?.let {
                        Text(it, style = type.callout, color = colors.inkSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun PaneSkeleton(modifier: Modifier = Modifier) {
    Column(modifier.padding(QhSpacing.x4), verticalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
        floatArrayOf(1f, 0.96f, 0.99f, 0.93f, 0.6f).forEach { share -> Skeleton(Modifier.fillMaxWidth(share).height(16.dp)) }
    }
}

/** The start of «По памяти» in its pane: the three ends to read to, and the tap check without the voice. */
@Composable
internal fun MemorizeStart(
    voice: ReaderVoiceCopy,
    onStart: (MemoryEnd) -> Unit,
    onNoVoice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = QhTheme.colors
    Column(
        modifier.verticalScroll(rememberScrollState()).padding(QhSpacing.x4),
        verticalArrangement = Arrangement.spacedBy(QhSpacing.x3),
    ) {
        Text(voice.memoryMode, style = QhTheme.type.title2, color = colors.ink)
        QhButton(text = voice.memoryEndPage, onClick = tracked("mushaf_start_memory_page") { onStart(MemoryEnd.Page) }, modifier = Modifier.fillMaxWidth())
        QhButton(text = voice.memoryEndSurah, onClick = tracked("mushaf_start_memory_surah") { onStart(MemoryEnd.Surah) }, modifier = Modifier.fillMaxWidth(), variant = QhButtonVariant.Tonal)
        QhButton(text = voice.memoryEndJuz, onClick = tracked("mushaf_start_memory_juz") { onStart(MemoryEnd.Juz) }, modifier = Modifier.fillMaxWidth(), variant = QhButtonVariant.Tonal)
        QhButton(text = voice.memoryNoVoice, onClick = tracked("mushaf_memory_no_voice", onNoVoice), modifier = Modifier.fillMaxWidth(), variant = QhButtonVariant.Ghost)
    }
}

/**
 * The handle between the page and a pane at the bottom: a drag changes the share of the pane (the caller clamps it); the handle is 48dp
 * high to touch and the line in it is thin.
 */
@Composable
internal fun PaneDivider(label: String, onDrag: (Float) -> Unit, modifier: Modifier = Modifier) {
    val colors = QhTheme.colors
    Box(
        modifier
            .fillMaxWidth()
            .height(QhSpacing.minTouch)
            .background(colors.readerBg)
            .semantics { contentDescription = label }
            .pointerInput(Unit) { detectVerticalDragGestures { change, delta -> change.consume(); onDrag(delta) } },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.width(48.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(colors.hairline))
    }
}

/** The audio and page buttons for the lower half of a half-opened fold (tabletop): the page is on the top half. */
@Composable
internal fun TabletopBar(
    playing: Boolean,
    playLabel: String,
    previousLabel: String,
    nextLabel: String,
    onPlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth().height(64.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        // The printed book is turned from the left: the next page is to the left.
        QhIconButton(icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = nextLabel, onClick = tracked("mushaf_tabletop_next", onNext), filled = false)
        Box(Modifier.size(QhSpacing.x4))
        QhIconButton(
            icon = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = playLabel,
            onClick = tracked("mushaf_tabletop_play", onPlay),
        )
        Box(Modifier.size(QhSpacing.x4))
        QhIconButton(icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = previousLabel, onClick = tracked("mushaf_tabletop_previous", onPrevious), filled = false)
    }
}
