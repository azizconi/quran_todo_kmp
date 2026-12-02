package tj.app.quran_todo.ui.translation

import tj.app.quran_todo.common.analytics.tracked
import tj.app.quran_todo.common.analytics.AnalyticsValues
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import android.content.res.Resources
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.koin.compose.koinInject
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.data.translation.BundledTranslations
import tj.app.quran_todo.data.translation.TranslationCatalog
import tj.app.quran_todo.data.translation.TranslationChoice
import tj.app.quran_todo.data.translation.TranslationEdition
import tj.app.quran_todo.data.translation.TranslationOrigin
import tj.app.quran_todo.data.translation.PickerLanguage
import tj.app.quran_todo.data.translation.TranslationPickerModel
import tj.app.quran_todo.ui.components.QhSearchField
import tj.app.quran_todo.ui.i18n.rememberDownloadsCopy
import tj.app.quran_todo.ui.i18n.rememberGoToCopy
import tj.app.quran_todo.domain.repository.QuranReferenceRepository
import tj.app.quran_todo.ui.components.QhCard
import tj.app.quran_todo.ui.components.QhNavRow
import tj.app.quran_todo.ui.components.QhRowDivider
import tj.app.quran_todo.ui.components.QhSheet
import tj.app.quran_todo.ui.i18n.TranslationCopy
import tj.app.quran_todo.ui.i18n.rememberTranslationCopy
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.haptics.LocalHaptics
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.orSnap
import tj.app.quran_todo.ui.motion.pressable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.draw.rotate
import tj.app.quran_todo.ui.reader.components.SheetTitle
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/** The edition chosen for the language of the interface, as the screens see it: it changes with every choice. */
@Composable
fun rememberChosenEdition(language: AppLanguage = LocalAppLanguage.current): TranslationEdition {
    val revision by TranslationChoice.store.revision.collectAsState()
    return remember(revision, language) { TranslationChoice.store.editionFor(language) }
}

/**
 * The row "Translation: Kuliev" of the "Aa" sheet of the reader (task F4a): it opens the sheet of editions. Self-contained, like the
 * tajweed rows: the sheet only has to place it.
 */
@Composable
fun TranslationEditionRow() {
    val language = LocalAppLanguage.current
    val copy = rememberTranslationCopy(language)
    val edition = rememberChosenEdition(language)
    var open by remember { mutableStateOf(false) }
    QhNavRow(title = copy.row(edition.name.of(language)), onClick = tracked("translation_edition_row_open") { open = true })
    if (open) TranslationSheet(onDismiss = { open = false })
}

/**
 * The sheet of editions (stage 4 of MORE_LANGUAGES_PLAN): first the languages "for you" (the interface, the chosen edition, the
 * languages of the phone and of its region), below them "Other languages" (folded). With many languages a search by the name of
 * a language (in itself, in the interface, in English) or of a translator. A translation in another language is chosen without
 * the interface changing. An edition that is stored whole says so; one that is not names its size.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TranslationSheet(onDismiss: () -> Unit) {
    val language = LocalAppLanguage.current
    val copy = rememberTranslationCopy(language)
    val sizes = rememberDownloadsCopy(language)
    val goTo = rememberGoToCopy(language)
    val chosen = rememberChosenEdition(language)
    val repository = koinInject<QuranReferenceRepository>()
    val changes by repository.translationChanges.collectAsState()
    var downloaded by remember { mutableStateOf(emptySet<String>()) }
    var bundled by remember { mutableStateOf(emptySet<String>()) }
    LaunchedEffect(changes) {
        downloaded = repository.downloadedTranslations()
        // The manifest is read by the call above; the bundled editions say "On this device" instead of "Downloaded".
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
    var query by remember { mutableStateOf("") }
    val sections = remember(language, chosen.key, query) {
        TranslationPickerModel.sections(language, chosen, device.first, device.second, query)
    }
    val searchable = remember { TranslationCatalog.textLanguages().size >= TranslationPickerModel.SEARCH_FROM }
    var othersOpen by remember { mutableStateOf(tj.app.quran_todo.debug.DemoScreenshot.mode == "translations") } // DEBUG screenshots
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = LocalHaptics.current
    val pick: (TranslationEdition) -> Unit = { edition ->
        haptics.perform(HapticKind.Segment)
        TranslationChoice.store.select(language, edition)
        onDismiss()
    }

    @Composable
    fun Group(group: PickerLanguage, header: Boolean) {
        if (header) LanguageHeader(group)
        EditionGroup(
            editions = group.editions,
            uiLanguage = language,
            chosen = chosen,
            downloaded = downloaded,
            bundled = bundled,
            copy = copy,
            sizeLabel = sizes::sizeLabel,
            onPick = pick,
        )
    }

    QhSheet(onDismiss = onDismiss, sheetState = sheetState, analyticsName = AnalyticsValues.SHEET_TRANSLATION_PICKER) {
        Column(
            Modifier
                .padding(top = QhSpacing.x1)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(QhSpacing.x4),
        ) {
            SheetTitle(copy.sheetTitle)
            Text(text = copy.sheetHint, style = QhTheme.type.callout, color = QhTheme.colors.inkSecondary)
            if (searchable) {
                QhSearchField(value = query, onValueChange = { query = it }, placeholder = copy.languageSearch, clearContentDescription = goTo.clearSearch)
            }

            val results = sections.results
            if (results != null) {
                if (results.isEmpty()) {
                    Text(text = copy.noLanguage, style = QhTheme.type.body, color = QhTheme.colors.inkSecondary)
                }
                results.forEach { Group(it, header = true) }
            } else {
                // One language "for you" (the usual case) is the list itself, without a heading, as before.
                val several = sections.forYou.size > 1
                if (several) SectionLabel(copy.forYou)
                sections.forYou.forEach { Group(it, header = several) }

                if (sections.others.isNotEmpty()) {
                    OthersHeader(open = othersOpen, copy = copy, onToggle = { othersOpen = !othersOpen })
                    AnimatedVisibility(
                        visible = othersOpen,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically(),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(QhSpacing.x4)) {
                            sections.others.forEach { Group(it, header = true) }
                        }
                    }
                }
            }
            Spacer(Modifier.size(QhSpacing.x4))
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text = text, style = QhTheme.type.callout, color = QhTheme.colors.inkSecondary, modifier = Modifier.semantics { heading() })
}

/** The name of a language in itself ("اردو"), and below it the name in the interface ("Урду") when it differs. */
@Composable
private fun LanguageHeader(group: PickerLanguage) {
    Column(Modifier.semantics(mergeDescendants = true) { heading() }) {
        Text(text = group.language.nativeName, style = QhTheme.type.title2, color = QhTheme.colors.ink)
        if (group.showsLocalName) {
            Text(text = group.localName, style = QhTheme.type.callout, color = QhTheme.colors.inkSecondary)
        }
    }
}

@Composable
private fun OthersHeader(open: Boolean, copy: TranslationCopy, onToggle: () -> Unit) {
    val colors = QhTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .pressable(onClick = tracked("others_header_toggle", onToggle), scale = 0.99f)
            .semantics { contentDescription = copy.otherLanguages },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = copy.otherLanguages,
            style = QhTheme.type.title2,
            color = colors.ink,
            modifier = Modifier.weight(1f),
        )
        // The chevron turns over when the list opens (a spring; a snap under reduced motion), as on iOS.
        val turn by animateFloatAsState(
            targetValue = if (open) 180f else 0f,
            animationSpec = QhMotion.gentle<Float>().orSnap(),
            label = "others-chevron",
        )
        Icon(
            imageVector = Icons.Rounded.ExpandMore,
            contentDescription = null,
            tint = colors.inkSecondary,
            modifier = Modifier.rotate(turn),
        )
    }
}

@Composable
private fun EditionGroup(
    editions: List<TranslationEdition>,
    uiLanguage: AppLanguage,
    chosen: TranslationEdition,
    downloaded: Set<String>,
    bundled: Set<String>,
    copy: TranslationCopy,
    sizeLabel: (Long) -> String,
    onPick: (TranslationEdition) -> Unit,
) {
    QhCard(contentPadding = PaddingValues(0.dp)) {
        editions.forEachIndexed { index, edition ->
            if (index > 0) QhRowDivider(startIndent = QhSpacing.card)
            EditionRow(
                edition = edition,
                uiLanguage = uiLanguage,
                selected = edition.key == chosen.key,
                downloaded = edition.key in downloaded,
                bundled = edition.key in bundled,
                copy = copy,
                sizeLabel = sizeLabel,
                onClick = tracked("edition_group_pick") { onPick(edition) },
            )
        }
    }
}

@Composable
private fun EditionRow(
    edition: TranslationEdition,
    uiLanguage: AppLanguage,
    selected: Boolean,
    downloaded: Boolean,
    bundled: Boolean,
    copy: TranslationCopy,
    sizeLabel: (Long) -> String,
    onClick: () -> Unit,
) {
    val colors = QhTheme.colors
    val name = edition.name.of(uiLanguage)
    val title = copy.editionTitle(edition, name)
    val author = edition.author.of(uiLanguage)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .pressable(onClick = onClick, scale = 0.99f, role = Role.RadioButton)
            .semantics(mergeDescendants = true) {
                this.selected = selected
                contentDescription = buildString {
                    append(title)
                    if (author != name) append(", ").append(author)
                    if (bundled) append(", ").append(copy.onDevice) else if (downloaded) append(", ").append(copy.downloadedBadge)
                }
            }
            .padding(horizontal = QhSpacing.card, vertical = QhSpacing.x3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = QhTheme.type.title2,
                color = colors.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (author != name) {
                Text(text = author, style = QhTheme.type.callout, color = colors.inkSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (edition.origin == TranslationOrigin.QURAN_ENC) {
                // The terms of QuranEnc: the source and the version are named where the edition is offered.
                // Not on the phone yet: what choosing it will download.
                val source = copy.quranEnc(edition.version)
                Text(text = if (downloaded || bundled) source else "$source · ≈ ${sizeLabel(edition.wireBytes)}", style = QhTheme.type.callout, color = colors.inkSecondary, maxLines = 2)
            }
            if (downloaded || bundled) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = colors.learned,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = if (bundled) copy.onDevice else copy.downloadedBadge,
                        style = QhTheme.type.callout,
                        color = colors.learned,
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(Modifier.width(QhSpacing.x3))
        Icon(
            imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (selected) colors.primary else colors.hairline,
            modifier = Modifier.size(24.dp),
        )
    }
}
