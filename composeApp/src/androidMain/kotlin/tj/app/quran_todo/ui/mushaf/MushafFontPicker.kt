package tj.app.quran_todo.ui.mushaf

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.unit.sp
import tj.app.quran_todo.common.theme.LocalReadingFontStyle
import tj.app.quran_todo.common.utils.getQuranFontFamily
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import java.io.File
import kotlinx.coroutines.CancellationException
import tj.app.quran_todo.common.analytics.tracked
import tj.app.quran_todo.common.analytics.trackedValue
import tj.app.quran_todo.common.mushaf.MushafFontChoice
import tj.app.quran_todo.common.mushaf.MushafLine
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhCard
import tj.app.quran_todo.ui.components.QhSheet
import tj.app.quran_todo.ui.components.QhSwitchRow
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.i18n.ReaderVoiceCopy
import tj.app.quran_todo.ui.i18n.mushafCaption
import tj.app.quran_todo.ui.i18n.mushafFont
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.mushaf.data.LoadedPage
import tj.app.quran_todo.ui.mushaf.data.MushafPageStore
import tj.app.quran_todo.ui.reader.components.SheetTitle
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/** The paper of a sample: the colour fonts draw their light palette, so the sample is always on light paper and dark ink. */
private val Paper = Color(0xFFFBF6EA)
private val PaperInk = Color(0xFF1E1B16)

/**
 * The first-open choice of the printed font (owner 2026-12-05): a card per font with the same real sample (the first lines of
 * Al-Fatihah) in that font, a switch for the full width and «Готово». The pick is only a draft until «Готово»; closing the sheet keeps
 * what the person had (the default, for someone who never chose), and the sheet is not offered again.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun MushafFontPickerSheet(
    voice: ReaderVoiceCopy,
    choice: MushafFontChoice,
    fullWidth: Boolean,
    onDone: (MushafFontChoice, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var picked by rememberSaveable { mutableStateOf(choice.key) }
    var wide by rememberSaveable { mutableStateOf(fullWidth) }
    val current = MushafFontChoice.entries.firstOrNull { it.key == picked } ?: choice
    QhSheet(onDismiss = onDismiss, scrollable = true) {
        Column(verticalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
            SheetTitle(voice.mushafPickerTitle)
            MushafFontCards(voice, current) { picked = it.key }
            QhCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                QhSwitchRow(title = voice.mushafFullWidth, checked = wide, onCheckedChange = trackedValue("mushaf_full_width") { wide = it })
            }
            QhButton(
                text = voice.mushafPickerDone,
                onClick = tracked("mushaf_font_picker_done") { onDone(current, wide) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** One card per [MushafFontChoice]; [onPick] gets the card that was tapped (and logs `mushaf_font_<key>`). */
@Composable
internal fun MushafFontCards(voice: ReaderVoiceCopy, selected: MushafFontChoice, onPick: (MushafFontChoice) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
        MushafFontChoice.entries.forEach { option ->
            MushafFontCard(voice, option, option == selected, tracked("mushaf_font_" + option.key) { onPick(option) })
        }
    }
}

@Composable
private fun MushafFontCard(voice: ReaderVoiceCopy, option: MushafFontChoice, selected: Boolean, onClick: () -> Unit) {
    val colors = QhTheme.colors
    val shape = QhTheme.shapes.lg
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(BorderStroke(if (selected) 2.dp else 1.dp, if (selected) colors.primary else colors.hairline), shape)
            .pressable(onClick = onClick, shape = shape, haptic = HapticKind.Segment, role = Role.RadioButton)
            .semantics { this.selected = selected }
            .padding(QhSpacing.x3),
        verticalArrangement = Arrangement.spacedBy(QhSpacing.x2),
    ) {
        FontSample(option)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(voice.mushafFont(option), style = QhTheme.type.title2, color = colors.ink)
                Text(voice.mushafCaption(option), style = QhTheme.type.callout, color = colors.inkSecondary)
            }
            if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.primary, modifier = Modifier.size(22.dp))
        }
    }
}

/**
 * The first lines of Al-Fatihah in the page font of [option] (the same words for every card). While the font comes (it is downloaded
 * once, a few kB) a quiet placeholder stands in; offline and never fetched, it stays.
 */
@Composable
private fun FontSample(option: MushafFontChoice) {
    val loaded by produceState<LoadedPage?>(null, option.edition) {
        value = try {
            MushafPageStore.shared.sample(option.edition)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
    }
    val shape = RoundedCornerShape(14.dp)
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Paper)
            .padding(horizontal = 10.dp, vertical = 12.dp),
    ) {
        val page = loaded
        // Page 1 has lines up to 11.1 em wide; the compact print draws its glyphs as much larger as its narrower margin allows.
        val unit = (maxWidth.value / 12.4f).coerceAtMost(30f)
        val size = if (option.compact) unit * PageGeometry.compactGain() else unit
        if (page == null) {
            // Not fetched yet (a fresh install, or offline): the bundled text of Al-Fatihah in the reading font, never grey bars.
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = "ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَٰلَمِينَ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                        style = QhTheme.type.body.copy(
                            fontFamily = getQuranFontFamily(LocalReadingFontStyle.current),
                            fontSize = (unit * 0.9f).sp,
                            lineHeight = (unit * 1.8f).sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        ),
                        color = PaperInk,
                    )
                }
            }
        } else {
            val family = remember(page.fontPath) { FontFamily(Font(File(page.fontPath))) }
            val sp = with(LocalDensity.current) { size.dp.toSp() }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    page.page.lines.filterIsInstance<MushafLine.Words>().take(MushafFontChoice.SAMPLE_LINES).forEach { line ->
                        Row(horizontalArrangement = Arrangement.spacedBy((size * 0.2f).dp)) {
                            line.words.forEach { word ->
                                Text(word.glyph, style = QhTheme.type.body.copy(fontFamily = family, fontSize = sp, lineHeight = sp * 1.9f), color = PaperInk, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}
