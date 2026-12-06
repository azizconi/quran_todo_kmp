package tj.app.quran_todo.ui.translation

import androidx.activity.compose.BackHandler

import android.content.res.Resources
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.koin.compose.koinInject
import tj.app.quran_todo.common.analytics.AnalyticsValues
import tj.app.quran_todo.common.analytics.tracked
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.common.utils.getQuranFontFamily
import tj.app.quran_todo.data.translation.BundledTranslations
import tj.app.quran_todo.data.translation.PickerChips
import tj.app.quran_todo.data.translation.PickerLanguage
import tj.app.quran_todo.data.translation.TextLanguage
import tj.app.quran_todo.data.translation.TranslationCatalog
import tj.app.quran_todo.data.translation.TranslationChoice
import tj.app.quran_todo.data.translation.TranslationEdition
import tj.app.quran_todo.data.translation.TranslationPicker
import tj.app.quran_todo.data.translation.TranslationPickerModel
import tj.app.quran_todo.data.translation.TranslationPresentation
import tj.app.quran_todo.domain.repository.QuranReferenceRepository
import tj.app.quran_todo.season.SeasonSurahNames
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.components.QhIconButton
import tj.app.quran_todo.ui.components.QhNavRow
import tj.app.quran_todo.ui.components.QhSearchField
import tj.app.quran_todo.ui.components.QhSheet
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.haptics.LocalHaptics
import tj.app.quran_todo.ui.i18n.TranslationPickerCopy
import tj.app.quran_todo.ui.i18n.rememberDownloadsCopy
import tj.app.quran_todo.ui.i18n.rememberGoToCopy
import tj.app.quran_todo.ui.i18n.rememberTranslationCopy
import tj.app.quran_todo.ui.i18n.rememberTranslationPickerCopy
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.quran.displayQuranText
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/** The edition chosen for the language of the interface, as the screens see it: it changes with every choice. */
@Composable
fun rememberChosenEdition(language: AppLanguage = LocalAppLanguage.current): TranslationEdition {
    val revision by TranslationChoice.store.revision.collectAsState()
    return remember(revision, language) { TranslationChoice.store.editionFor(language) }
}

/**
 * The row "Translation: Kuliev" of the "Aa" sheet of the reader (task F4a): it opens the sheet of editions. [surah] and [ayah] are
 * the ayah the reader is on: the live example of the sheet shows it (Al-Fatiha 1:5 when none is given).
 */
@Composable
fun TranslationEditionRow(surah: Int = TranslationPicker.DEFAULT_SURAH, ayah: Int = TranslationPicker.DEFAULT_AYAH) {
    val language = LocalAppLanguage.current
    val copy = rememberTranslationCopy(language)
    val edition = rememberChosenEdition(language)
    var open by remember { mutableStateOf(false) }
    QhNavRow(title = copy.row(edition.name.of(language)), onClick = tracked("translation_edition_row_open") { open = true })
    if (open) TranslationSheet(onDismiss = { open = false }, readerSurah = surah, readerAyah = ayah)
}

private sealed interface PickerPage {
    data object Main : PickerPage
    data object Languages : PickerPage
    data class About(val key: String) : PickerPage
}

/**
 * The sheet "Translation" (docs/redesign/TRANSLATION_PICKER_PLAN.md section 4, mockup docs/redesign/translation_picker_mockup): a live
 * example of one ayah, a row of language chips, the editions as small books, "About the translation" and the screen of all
 * languages. A tap on a card chooses at once and the sheet stays open; "Done" closes it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TranslationSheet(
    onDismiss: () -> Unit,
    readerSurah: Int = TranslationPicker.DEFAULT_SURAH,
    readerAyah: Int = TranslationPicker.DEFAULT_AYAH,
) {
    val (surah, ayah) = remember(readerSurah, readerAyah) { TranslationPicker.previewAyah(readerSurah, readerAyah) }
    val language = LocalAppLanguage.current
    val copy = rememberTranslationPickerCopy(language)
    val chosen = rememberChosenEdition(language)
    val repository = koinInject<QuranReferenceRepository>()
    val changes by repository.translationChanges.collectAsState()
    val downloading by TranslationPicker.downloading.collectAsState()
    var downloaded by remember { mutableStateOf(emptySet<String>()) }
    var bundled by remember { mutableStateOf(emptySet<String>()) }
    LaunchedEffect(changes, downloading) {
        downloaded = repository.downloadedTranslations()
        bundled = BundledTranslations.shared.keys
    }
    // QuranEnc asks to keep to its latest versions: the list is asked for quietly, at most once in 7 days.
    LaunchedEffect(Unit) { repository.checkTranslationUpdates() }

    // The languages of the phone itself (not the one the app chose for its interface) and its region.
    val device = remember {
        val locales = Resources.getSystem().configuration.locales
        val tags = (0 until locales.size()).map { locales[it].toLanguageTag() }
        tags to locales.takeIf { it.size() > 0 }?.get(0)?.country
    }
    val chips = remember(language, chosen.key) { TranslationPickerModel.chips(language, chosen, device.first, device.second) }
    var activeCode by remember { mutableStateOf<String?>(null) }
    var page by remember { mutableStateOf<PickerPage>(PickerPage.Main) }

    val arabic by produceState<String?>(null, surah, ayah) { value = TranslationPickerDoors.arabic(surah, ayah) }
    val preview by produceState<String?>(null, chosen.key, surah, ayah) {
        value = null
        value = TranslationPickerDoors.translation(chosen, surah, ayah).text ?: OFFLINE
    }
    val names = koinInject<SeasonSurahNames>()
    val surahNames by produceState(emptyList<String>(), language) { value = names.list(language) }
    val surahName = surahNames.getOrNull(surah - 1) ?: "№ $surah"

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = LocalHaptics.current
    val reduced = LocalReducedMotion.current
    val select: (TranslationEdition) -> Unit = { edition ->
        haptics.perform(HapticKind.Segment)
        TranslationChoice.store.select(language, edition)
        TranslationPickerDoors.trackSelect(edition)
        TranslationPickerDoors.trackPreview(edition)
        if (edition.key !in bundled && edition.key !in downloaded) TranslationPickerDoors.startDownload(edition)
    }
    val openLanguage: (TextLanguage) -> Unit = { picked ->
        TranslationPickerDoors.trackLanguageOpen(picked.code)
        activeCode = picked.code
        page = PickerPage.Main
    }

    QhSheet(onDismiss = onDismiss, sheetState = sheetState, analyticsName = AnalyticsValues.SHEET_TRANSLATION_PICKER,
        backPressDismisses = false,
    ) {
        // System back on "All languages" or "About" returns to the list; on the list it closes the sheet.
        BackHandler { if (page is PickerPage.Main) onDismiss() else page = PickerPage.Main }
        AnimatedContent(
            targetState = page,
            modifier = Modifier.fillMaxWidth().fillMaxHeight(SHEET_HEIGHT),
            transitionSpec = {
                if (reduced) {
                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                } else {
                    val forward = targetState !is PickerPage.Main
                    (fadeIn(tween(220)) + slideInHorizontally(tween(260)) { if (forward) it / 6 else -it / 6 }) togetherWith
                        (fadeOut(tween(160)) + slideOutHorizontally(tween(260)) { if (forward) -it / 6 else it / 6 })
                }
            },
            label = "translation-picker-page",
        ) { current ->
            when (current) {
                PickerPage.Main -> MainPage(
                    copy = copy,
                    language = language,
                    chosen = chosen,
                    chips = chips,
                    activeCode = activeCode ?: chips.active.code,
                    surahName = surahName,
                    ayah = ayah,
                    arabic = arabic,
                    preview = preview,
                    downloaded = downloaded,
                    bundled = bundled,
                    downloading = downloading,
                    onChip = { picked -> openLanguage(picked) },
                    onAllLanguages = { page = PickerPage.Languages },
                    onSelect = select,
                    onInfo = { edition ->
                        TranslationPickerDoors.trackInfoOpen(edition)
                        page = PickerPage.About(edition.key)
                    },
                    onDone = onDismiss,
                )
                PickerPage.Languages -> LanguagesPage(
                    copy = copy,
                    language = language,
                    chosen = chosen,
                    device = device,
                    onBack = { page = PickerPage.Main },
                    onPick = openLanguage,
                )
                is PickerPage.About -> {
                    val edition = TranslationCatalog.byKey(current.key)
                    if (edition != null) {
                        AboutPage(
                            copy = copy,
                            language = language,
                            edition = edition,
                            selected = edition.key == chosen.key,
                            onPhone = edition.key in bundled || edition.key in downloaded,
                            surah = surah,
                            ayah = ayah,
                            onBack = { page = PickerPage.Main },
                            onRead = {
                                select(edition)
                                onDismiss()
                            },
                        )
                    }
                }
            }
        }
    }
}

private const val SHEET_HEIGHT = 0.94f
private const val OFFLINE = "\u0000offline"

@Composable
private fun MainPage(
    copy: TranslationPickerCopy,
    language: AppLanguage,
    chosen: TranslationEdition,
    chips: PickerChips,
    activeCode: String,
    surahName: String,
    ayah: Int,
    arabic: String?,
    preview: String?,
    downloaded: Set<String>,
    bundled: Set<String>,
    downloading: Set<String>,
    onChip: (TextLanguage) -> Unit,
    onAllLanguages: () -> Unit,
    onSelect: (TranslationEdition) -> Unit,
    onInfo: (TranslationEdition) -> Unit,
    onDone: () -> Unit,
) {
    val colors = QhTheme.colors
    val activeLanguage = TextLanguage.byCode(activeCode) ?: chips.active
    val editions = remember(activeLanguage) { TranslationCatalog.editionsIn(activeLanguage) }
    val chipLanguages = remember(chips, activeCode) {
        val base = chips.chips.map { it.language }
        if (base.any { it.code == activeCode }) base else base + activeLanguage
    }
    val tapClose = tracked("translation_close") { onDone() }
    val tapDone = tracked("translation_done") { onDone() }
    val tapAll = tracked("translation_all_languages") { onAllLanguages() }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().heightIn(min = QhSpacing.minTouch), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = copy.title,
                style = QhTheme.type.title1,
                color = colors.ink,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            QhIconButton(icon = Icons.Rounded.Close, contentDescription = copy.close, onClick = tapClose, iconSize = 18.dp)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(QhSpacing.x1)) {
            PreviewCard(copy, language, chosen, surahName, ayah, arabic, preview)
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = QhSpacing.x2),
                horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2),
            ) {
                chipLanguages.forEach { chipLanguage ->
                    val tap = tracked("translation_chip") { onChip(chipLanguage) }
                    Chip(label = chipLanguage.nativeName, on = chipLanguage.code == activeCode, onClick = tap)
                }
                Chip(label = copy.allLanguagesLabel(chips.allCount), on = false, icon = true, onClick = tapAll)
            }
            Text(
                text = copy.editionCount(editions.size),
                style = QhTheme.type.label,
                color = colors.inkSecondary,
                modifier = Modifier.padding(top = QhSpacing.x3, bottom = QhSpacing.x1, start = QhSpacing.x1).semantics { heading() },
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                editions.forEach { edition ->
                    val tapSelect = tracked("translation_select") { onSelect(edition) }
                    val tapInfo = tracked("translation_info") { onInfo(edition) }
                    EditionCard(
                        copy = copy,
                        language = language,
                        edition = edition,
                        selected = edition.key == chosen.key,
                        loading = edition.key in downloading,
                        inApp = edition.key in bundled,
                        stored = edition.key in bundled || edition.key in downloaded,
                        onSelect = tapSelect,
                        onInfo = tapInfo,
                    )
                }
            }
        }
        QhButton(
            text = copy.done,
            onClick = tapDone,
            modifier = Modifier.fillMaxWidth().padding(top = QhSpacing.x3),
            size = QhButtonSize.L,
        )
    }
}

@Composable
private fun PreviewCard(
    copy: TranslationPickerCopy,
    language: AppLanguage,
    chosen: TranslationEdition,
    surahName: String,
    ayah: Int,
    arabic: String?,
    preview: String?,
) {
    val colors = QhTheme.colors
    val reduced = LocalReducedMotion.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(colors.bg)
            .border(1.dp, colors.hairline, RoundedCornerShape(22.dp))
            .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 18.dp)
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
            Text(
                text = "$surahName · $ayah",
                style = QhTheme.type.label.copy(fontSize = 12.sp),
                color = colors.inkTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = chosen.name.of(language),
                style = QhTheme.type.label.copy(fontSize = 12.sp),
                color = colors.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .widthIn(max = 160.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.primaryContainer)
                    .padding(horizontal = 9.dp, vertical = 3.dp),
            )
        }
        if (!arabic.isNullOrBlank()) {
            Text(
                text = displayQuranText(arabic),
                style = QhTheme.type.quranBody(getQuranFontFamily(), 30.sp),
                color = colors.ink,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.hairline))
        // The text crossfades when another edition is chosen (a snap under reduced motion).
        AnimatedContent(
            targetState = preview,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            transitionSpec = { (if (reduced) fadeIn(tween(0)) else fadeIn(tween(300))) togetherWith (if (reduced) fadeOut(tween(0)) else fadeOut(tween(150))) },
            label = "translation-preview",
        ) { text ->
            when (text) {
                null -> Text(text = " ", style = QhTheme.type.body, color = colors.ink)
                OFFLINE -> Text(text = copy.noNetwork, style = QhTheme.type.body, color = colors.inkSecondary)
                else -> Text(
                    text = text, style = QhTheme.type.body, color = colors.ink,
                    maxLines = TranslationPicker.PREVIEW_MAX_LINES, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun Chip(label: String, on: Boolean, onClick: () -> Unit, icon: Boolean = false) {
    val colors = QhTheme.colors
    Box(
        Modifier
            .heightIn(min = QhSpacing.minTouch)
            .pressable(onClick = onClick, role = Role.Button)
            .semantics { selected = on },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier
                .heightIn(min = 36.dp)
                .clip(CircleShape)
                .background(if (on) colors.ink else Color.Transparent)
                .border(1.dp, if (on) colors.ink else colors.hairline, CircleShape)
                .padding(horizontal = if (icon) 14.dp else 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (icon) Icon(Icons.Outlined.Language, contentDescription = null, tint = colors.inkSecondary, modifier = Modifier.size(16.dp))
            Text(
                text = label,
                style = QhTheme.type.callout.copy(fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium),
                color = if (on) colors.bg else colors.ink,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun EditionCard(
    copy: TranslationPickerCopy,
    language: AppLanguage,
    edition: TranslationEdition,
    selected: Boolean,
    loading: Boolean,
    inApp: Boolean,
    stored: Boolean,
    onSelect: () -> Unit,
    onInfo: () -> Unit,
) {
    val colors = QhTheme.colors
    val data = TranslationPresentation.of(edition)
    val title = edition.name.of(language)
    val byline = data.byline.of(language)
    val tag = TranslationPresentation.styleLabel(data.style, language)
    val rememberedSize = rememberDownloadsCopy(language)
    val size = "≈ ${rememberedSize.sizeLabel(edition.wireBytes)}"
    val stateText = when {
        loading -> copy.downloading
        stored -> if (inApp) copy.inApp else copy.downloaded
        else -> size
    }
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) colors.primaryContainer else colors.bg)
            .border(if (selected) BorderStroke(2.dp, colors.primary) else BorderStroke(1.dp, colors.hairline), shape),
    ) {
        Row(
            Modifier
                .weight(1f)
                .heightIn(min = QhSpacing.minTouch)
                .pressable(onClick = onSelect, scale = 0.99f, role = Role.RadioButton)
                .semantics(mergeDescendants = true) {
                    this.selected = selected
                    contentDescription = "$title, $byline, $tag, $stateText"
                }
                .padding(start = 12.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            EditionCover(edition, language, selected = selected, large = false)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    style = QhTheme.type.title2.copy(fontSize = 16.sp),
                    color = colors.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = byline,
                    style = QhTheme.type.callout.copy(fontSize = 13.sp, fontWeight = FontWeight.Normal),
                    color = colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    Modifier.padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = tag,
                        style = QhTheme.type.callout.copy(fontSize = 12.sp),
                        color = colors.inkSecondary,
                        maxLines = 1,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(colors.surfaceMuted).padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                    StateLine(loading = loading, stored = stored, text = stateText)
                }
            }
        }
        Box(
            Modifier
                .width(QhSpacing.minTouch)
                .heightIn(min = QhSpacing.minTouch)
                .fillMaxHeight()
                .pressable(onClick = onInfo, role = Role.Button)
                .semantics { contentDescription = "${copy.aboutButton}: $title" },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.Info, contentDescription = null, tint = colors.inkTertiary, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun StateLine(loading: Boolean, stored: Boolean, text: String) {
    val colors = QhTheme.colors
    when {
        loading -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            IndeterminateBar(Modifier.width(54.dp).height(4.dp))
            Text(text, style = QhTheme.type.callout.copy(fontSize = 12.sp), color = colors.primary, maxLines = 1)
        }
        stored -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.learned, modifier = Modifier.size(12.dp))
            Text(text, style = QhTheme.type.callout.copy(fontSize = 12.sp), color = colors.learned, maxLines = 1)
        }
        else -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(Icons.Rounded.Download, contentDescription = null, tint = colors.inkTertiary, modifier = Modifier.size(14.dp))
            Text(text, style = QhTheme.type.callout.copy(fontSize = 12.sp, fontWeight = FontWeight.Normal), color = colors.inkTertiary, maxLines = 1)
        }
    }
}

/** The bar fills while the whole edition comes (its size is not known); it stands still under reduced motion. */
@Composable
private fun IndeterminateBar(modifier: Modifier) {
    val colors = QhTheme.colors
    val reduced = LocalReducedMotion.current
    val fraction = if (reduced) {
        0.5f
    } else {
        val transition = rememberInfiniteTransition(label = "download-bar")
        val value by transition.animateFloat(
            initialValue = 0.12f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Reverse),
            label = "download-bar-fill",
        )
        value
    }
    Box(modifier.clip(CircleShape).background(colors.primaryContainer).clearAndSetSemantics {}) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).background(colors.primary))
    }
}

/** The cover of an edition as a small book: its colour, the first letter and an arch of a mihrab (no stars). */
@Composable
private fun EditionCover(edition: TranslationEdition, language: AppLanguage, selected: Boolean, large: Boolean) {
    val colors = QhTheme.colors
    val data = TranslationPresentation.of(edition)
    val cover = Color(data.cover.toInt())
    val width = if (large) 88.dp else 44.dp
    val height = if (large) 118.dp else 58.dp
    val shape = RoundedCornerShape(
        topStart = if (large) 6.dp else 4.dp, bottomStart = if (large) 6.dp else 4.dp,
        topEnd = if (large) 14.dp else 8.dp, bottomEnd = if (large) 14.dp else 8.dp,
    )
    Box(Modifier.size(width, height).clearAndSetSemantics {}) {
        Box(Modifier.fillMaxSize().clip(shape).background(cover)) {
            Box(Modifier.fillMaxHeight().width(if (large) 6.dp else 3.dp).background(Color.Black.copy(alpha = 0.18f)))
            Text(
                text = TranslationPresentation.initial(edition, language),
                style = QhTheme.type.title2.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = if (large) 36.sp else 19.sp),
                color = Color(0xFFFFF7E6),
                modifier = Modifier.align(Alignment.TopCenter).padding(top = if (large) 14.dp else 7.dp),
            )
            val archWidth = if (large) 40.dp else 20.dp
            val archHeight = if (large) 46.dp else 22.dp
            Canvas(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = if (large) 26.dp else 12.dp, bottom = if (large) 12.dp else 6.dp)
                    .size(archWidth, archHeight),
            ) {
                val sx = size.width / 20f
                val sy = size.height / 22f
                val arch = Path().apply {
                    moveTo(3f * sx, 21f * sy)
                    lineTo(3f * sx, 11f * sy)
                    cubicTo(3f * sx, 6.5f * sy, 6.5f * sx, 3.2f * sy, 10f * sx, 1.5f * sy)
                    cubicTo(13.5f * sx, 3.2f * sy, 17f * sx, 6.5f * sy, 17f * sx, 11f * sy)
                    lineTo(17f * sx, 21f * sy)
                }
                drawPath(arch, Color(0xFFFFECC4).copy(alpha = 0.75f), style = Stroke(width = (if (large) 1.6f else 1.3f) * density))
            }
        }
        if (selected && !large) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 7.dp, y = (-6).dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(colors.primary)
                    .border(2.dp, colors.surface, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(11.dp))
            }
        }
    }
}

@Composable
private fun AboutPage(
    copy: TranslationPickerCopy,
    language: AppLanguage,
    edition: TranslationEdition,
    selected: Boolean,
    onPhone: Boolean,
    surah: Int,
    ayah: Int,
    onBack: () -> Unit,
    onRead: () -> Unit,
) {
    val colors = QhTheme.colors
    val data = TranslationPresentation.of(edition)
    val uri = LocalUriHandler.current
    val reportUrl = remember(edition, surah, ayah, language) { TranslationPresentation.reportUrl(edition, surah, ayah, language) }
    val names = koinInject<SeasonSurahNames>()
    val surahNames by produceState(emptyList<String>(), language) { value = names.list(language) }
    val sample by produceState<String?>(null, edition.key) {
        val parts = (2..4).map { TranslationPickerDoors.translation(edition, 112, it).text }
        value = if (parts.all { it != null }) parts.joinToString(" ") else null
    }
    val facts = listOf(
        copy.madeBy to data.madeBy.of(language),
        copy.reviewedBy to data.reviewedBy.of(language),
        copy.reads to data.reads.of(language),
        copy.source to copy.sourceLine(TranslationPresentation.sourceHost(edition), onPhone),
    )
    val tapBack = tracked("translation_about_back") { onBack() }
    val tapRead = tracked("translation_read_with") { onRead() }
    val tapReport = tracked("translation_report") { reportUrl?.let { runCatching { uri.openUri(it) } } }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().heightIn(min = QhSpacing.minTouch), verticalAlignment = Alignment.CenterVertically) {
            QhIconButton(icon = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = copy.back, onClick = tapBack, filled = false)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Row(Modifier.padding(top = 4.dp, bottom = 18.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                EditionCover(edition, language, selected = false, large = true)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = edition.name.of(language),
                        style = QhTheme.type.headline,
                        color = colors.ink,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(text = data.byline.of(language), style = QhTheme.type.callout.copy(fontWeight = FontWeight.Normal), color = colors.inkSecondary)
                    if (selected) {
                        Text(
                            text = copy.selectedNow,
                            style = QhTheme.type.label.copy(fontSize = 12.sp),
                            color = colors.primary,
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(colors.primaryContainer)
                                .padding(horizontal = 9.dp, vertical = 3.dp),
                        )
                    }
                }
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.bg)
                    .border(1.dp, colors.hairline, RoundedCornerShape(18.dp)),
            ) {
                facts.forEachIndexed { index, (key, value) ->
                    if (index > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(colors.hairline))
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 11.dp).semantics(mergeDescendants = true) {},
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(key, style = QhTheme.type.callout.copy(fontSize = 14.sp, fontWeight = FontWeight.Normal), color = colors.inkTertiary, modifier = Modifier.width(104.dp))
                        Text(value, style = QhTheme.type.callout.copy(fontSize = 14.sp), color = colors.ink, modifier = Modifier.weight(1f))
                    }
                }
            }
            sample?.let { text ->
                val name = surahNames.getOrNull(111) ?: "112"
                Text(
                    text = copy.soundsLikeLabel(name, "2–4"),
                    style = QhTheme.type.label.copy(fontSize = 13.sp),
                    color = colors.inkSecondary,
                    modifier = Modifier.padding(top = 18.dp, bottom = 8.dp, start = 4.dp).semantics { heading() },
                )
                Text(
                    text = text,
                    style = QhTheme.type.body.copy(fontSize = 16.sp),
                    color = colors.ink,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(colors.surfaceMuted).padding(horizontal = 16.dp, vertical = 14.dp),
                )
            }
        }
        QhButton(text = copy.readWith, onClick = tapRead, modifier = Modifier.fillMaxWidth().padding(top = QhSpacing.x3), size = QhButtonSize.L)
        if (reportUrl != null) {
            QhButton(
                text = copy.report,
                onClick = tapReport,
                modifier = Modifier.fillMaxWidth(),
                variant = QhButtonVariant.Ghost,
                size = QhButtonSize.M,
            )
        }
    }
}

@Composable
private fun LanguagesPage(
    copy: TranslationPickerCopy,
    language: AppLanguage,
    chosen: TranslationEdition,
    device: Pair<List<String>, String?>,
    onBack: () -> Unit,
    onPick: (TextLanguage) -> Unit,
) {
    val colors = QhTheme.colors
    val goTo = rememberGoToCopy(language)
    var query by remember { mutableStateOf("") }
    val sections = remember(language, chosen.key, query) { TranslationPickerModel.sections(language, chosen, device.first, device.second, query) }
    val tapBack = tracked("translation_languages_back") { onBack() }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().heightIn(min = QhSpacing.minTouch), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            QhIconButton(icon = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = copy.back, onClick = tapBack, filled = false)
            Text(copy.languagesTitle, style = QhTheme.type.title1, color = colors.ink, modifier = Modifier.semantics { heading() })
        }
        QhSearchField(value = query, onValueChange = { query = it }, placeholder = copy.languageSearch, clearContentDescription = goTo.clearSearch)
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(0.dp)) {
            val results = sections.results
            if (results != null) {
                if (results.isEmpty()) {
                    item { Text(copy.noLanguage, style = QhTheme.type.body, color = colors.inkSecondary, modifier = Modifier.padding(top = QhSpacing.x5)) }
                } else {
                    item { LanguageList(results, onPick) }
                }
            } else {
                item { SectionLabel(copy.forYou, top = 18.dp) }
                item { Tiles(sections.forYou, chosen, copy, onPick) }
                if (sections.others.isNotEmpty()) {
                    item { SectionLabel(copy.allLanguages, top = 20.dp) }
                    item { LanguageList(sections.others, onPick) }
                }
            }
            item { Spacer(Modifier.height(QhSpacing.x4)) }
        }
    }
}

@Composable
private fun SectionLabel(text: String, top: androidx.compose.ui.unit.Dp) {
    Text(
        text = text,
        style = QhTheme.type.label.copy(fontSize = 13.sp),
        color = QhTheme.colors.inkSecondary,
        modifier = Modifier.padding(top = top, bottom = 8.dp, start = 4.dp).semantics { heading() },
    )
}

@Composable
private fun Tiles(groups: List<PickerLanguage>, chosen: TranslationEdition, copy: TranslationPickerCopy, onPick: (TextLanguage) -> Unit) {
    val colors = QhTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        groups.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { group ->
                    val on = group.language == chosen.language
                    val count = copy.tileCount(group.editions.size, on)
                    val shape = RoundedCornerShape(16.dp)
                    val tap = tracked("translation_language") { onPick(group.language) }
                    Column(
                        Modifier
                            .weight(1f)
                            .heightIn(min = 64.dp)
                            .clip(shape)
                            .background(if (on) colors.primaryContainer else colors.bg)
                            .border(if (on) BorderStroke(2.dp, colors.primary) else BorderStroke(1.dp, colors.hairline), shape)
                            .pressable(onClick = tap, scale = 0.98f, role = Role.Button)
                            .semantics(mergeDescendants = true) {
                                selected = on
                                contentDescription = "${group.language.nativeName}, $count"
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(group.language.nativeName, style = QhTheme.type.title2, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(count, style = QhTheme.type.callout.copy(fontSize = 12.sp, fontWeight = FontWeight.Normal), color = colors.inkSecondary, maxLines = 1)
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun LanguageList(groups: List<PickerLanguage>, onPick: (TextLanguage) -> Unit) {
    val colors = QhTheme.colors
    val shape = RoundedCornerShape(18.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(colors.bg).border(1.dp, colors.hairline, shape)) {
        groups.forEachIndexed { index, group ->
            if (index > 0) Box(Modifier.fillMaxWidth().padding(start = 16.dp).height(1.dp).background(colors.hairline))
            val tap = tracked("translation_language") { onPick(group.language) }
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = QhSpacing.minTouch)
                    .pressable(onClick = tap, scale = 0.995f, role = Role.Button)
                    .semantics(mergeDescendants = true) {
                        contentDescription = if (group.showsLocalName) "${group.language.nativeName}, ${group.localName}" else group.language.nativeName
                    }
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(group.language.nativeName, style = QhTheme.type.callout.copy(fontSize = 16.sp), color = colors.ink, maxLines = 1, modifier = Modifier.weight(1f))
                if (group.showsLocalName) {
                    Text(group.localName, style = QhTheme.type.callout.copy(fontSize = 13.sp, fontWeight = FontWeight.Normal), color = colors.inkTertiary, maxLines = 1)
                }
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.inkTertiary, modifier = Modifier.size(18.dp))
            }
        }
    }
}
