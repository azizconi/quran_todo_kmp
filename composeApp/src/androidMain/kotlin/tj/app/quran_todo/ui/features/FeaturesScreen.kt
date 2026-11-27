package tj.app.quran_todo.ui.features

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.QuestionMark
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.ui.about.AboutScaffold
import org.koin.compose.koinInject
import tj.app.quran_todo.ui.components.LocalToaster
import tj.app.quran_todo.ui.components.ToastKind
import tj.app.quran_todo.ui.components.hints.LocalHints
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.components.QhIconTile
import tj.app.quran_todo.ui.components.QhSearchField
import tj.app.quran_todo.ui.components.QhSheet
import tj.app.quran_todo.ui.i18n.FeatureFinderCopy
import tj.app.quran_todo.ui.i18n.FeaturesCopy
import tj.app.quran_todo.ui.i18n.SettingsFormCopy
import tj.app.quran_todo.ui.i18n.homeCopy
import tj.app.quran_todo.ui.i18n.rememberFeaturesCopy
import tj.app.quran_todo.ui.i18n.rememberSettingsCopy
import tj.app.quran_todo.ui.i18n.searchMatches
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.navigation.DeepLinkKind
import tj.app.quran_todo.ui.navigation.DeepLinkTarget
import tj.app.quran_todo.ui.settings.SettingsSection
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * One row of the catalog: a feature of [FeatureCatalog], or the extra row «Text and font», a link to the text settings that is not a
 * [FeatureId] (the shared catalog keeps its keys).
 */
internal sealed interface CatalogEntry {
    data object TextAndFont : CatalogEntry
    data class Feature(val info: FeatureInfo) : CatalogEntry

    val section: FeatureSection
        get() = when (this) {
            TextAndFont -> FeatureSection.READ
            is Feature -> info.section
        }

    val key: String
        get() = when (this) {
            TextAndFont -> "text_and_font"
            is Feature -> info.id.key
        }

    val link: DeepLinkTarget?
        get() = when (this) {
            TextAndFont -> DeepLinkTarget(DeepLinkKind.SETTINGS_TEXT)
            is Feature -> info.link
        }

    fun title(features: FeaturesCopy, form: SettingsFormCopy): String = when (this) {
        TextAndFont -> form.textAndFont
        is Feature -> features.title(info.id)
    }

    fun oneLine(features: FeaturesCopy, form: SettingsFormCopy): String = when (this) {
        TextAndFont -> form.finder.textOneLine
        is Feature -> features.oneLine(info.id)
    }

    fun steps(features: FeaturesCopy, form: SettingsFormCopy): List<String> = when (this) {
        TextAndFont -> form.finder.textSteps
        is Feature -> features.steps(info.id)
    }

    fun note(features: FeaturesCopy): String? = when (this) {
        TextAndFont -> null
        is Feature -> features.note(info.id)
    }

    fun whereToFind(finder: FeatureFinderCopy): String = when (this) {
        TextAndFont -> finder.textWhere
        is Feature -> finder.whereToFind(info.id)
    }

    /** «Hifz+» is iPhone only; on Android the catalog has no badge. */
    fun haystack(features: FeaturesCopy, form: SettingsFormCopy): String {
        val synonyms = when (this) {
            TextAndFont -> form.finder.textSynonyms()
            is Feature -> form.finder.synonymsOf(info.id)
        }
        return "${title(features, form)} ${oneLine(features, form)} $synonyms"
    }

    val icon: ImageVector
        get() = when (this) {
            TextAndFont -> Icons.Rounded.TextFields
            is Feature -> info.id.icon()
        }
}

private fun FeatureId.icon(): ImageVector = when (this) {
    FeatureId.LESSON -> Icons.Rounded.School
    FeatureId.PLAN -> Icons.Rounded.Flag
    FeatureId.LISTEN_OLD -> Icons.Rounded.Hearing
    FeatureId.QUIZ -> Icons.Rounded.QuestionMark
    FeatureId.HARD_PLACES -> Icons.Rounded.Warning
    FeatureId.CHECK -> Icons.Rounded.VisibilityOff
    FeatureId.RECITE_ALOUD -> Icons.Rounded.Mic
    FeatureId.SIMILAR -> Icons.Rounded.Layers
    FeatureId.REPORT -> Icons.Rounded.Description
    FeatureId.READER -> Icons.AutoMirrored.Rounded.MenuBook
    FeatureId.MUSHAF -> Icons.Rounded.AutoStories
    FeatureId.FOLLOW -> Icons.Rounded.RecordVoiceOver
    FeatureId.VOICE_CHECK -> Icons.Rounded.Mic
    FeatureId.MEANINGS -> Icons.Rounded.Sms
    FeatureId.TAFSIR -> Icons.Rounded.Bookmarks
    FeatureId.TAJWEED -> Icons.Rounded.Palette
    FeatureId.WORD_MEANINGS -> Icons.Rounded.Translate
    FeatureId.NOTES -> Icons.AutoMirrored.Rounded.StickyNote2
    FeatureId.WALLPAPER -> Icons.Rounded.Image
    FeatureId.KHATM -> Icons.Rounded.Checklist
    FeatureId.RAMADAN -> Icons.Rounded.Bedtime
    FeatureId.TEN_NIGHTS -> Icons.Rounded.Bedtime
    FeatureId.KHATM_PRAYERS -> Icons.Rounded.Schedule
    FeatureId.RAMADAN_SUMMARY -> Icons.Rounded.BarChart
    FeatureId.TARAWIH -> Icons.Rounded.People
    FeatureId.SEASONS -> Icons.Rounded.CalendarMonth
    FeatureId.RECITERS -> Icons.Rounded.GraphicEq
    FeatureId.DOWNLOADS -> Icons.Rounded.Download
    FeatureId.REMINDERS -> Icons.Rounded.Notifications
    FeatureId.BACKUP -> Icons.Rounded.SaveAlt
    FeatureId.ICLOUD -> Icons.Rounded.Cloud
    FeatureId.WIDGETS -> Icons.Rounded.Widgets
}

/**
 * «Features» (UX26-E): every feature of the Android app in one searchable list grouped by section, one line each. A fallback index,
 * never the only way in. A tap opens the detail (three steps and «Where to find it»), with «Open» when the feature has a place of
 * its own; [onOpen] gets the link of the feature (the same links as a notification carries).
 */
@Composable
fun FeaturesScreen(onBack: () -> Unit, onOpen: (DeepLinkTarget) -> Unit) {
    val language = LocalAppLanguage.current
    val features = rememberFeaturesCopy()
    val settingsCopy = rememberSettingsCopy(language)
    val form = settingsCopy.form
    var query by rememberSaveable { mutableStateOf("") }
    var detail by remember { mutableStateOf<CatalogEntry?>(null) }
    val hints = LocalHints.current
    val toaster = LocalToaster.current
    val uiPrefs = koinInject<UiPrefs>()
    val all = remember { listOf<CatalogEntry>(CatalogEntry.TextAndFont) + FeatureCatalog.forAndroid().map { CatalogEntry.Feature(it) } }
    val visible = all.filter { query.isBlank() || searchMatches(query, it.haystack(features, form)) }

    AboutScaffold(title = features.catalogTitle, backLabel = settingsCopy.native.back, onBack = onBack) {
        QhSearchField(
            value = query,
            onValueChange = { query = it },
            placeholder = form.searchPrompt,
            clearContentDescription = homeCopy(language).clearSearch,
        )
        if (visible.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(vertical = QhSpacing.x6), verticalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
                Text(form.noResults, style = QhTheme.type.title2, color = QhTheme.colors.ink)
                Text(form.noResultsHint, style = QhTheme.type.callout, color = QhTheme.colors.inkSecondary)
            }
        }
        FeatureSection.entries.forEach { section ->
            val items = visible.filter { it.section == section }
            if (items.isNotEmpty()) {
                SettingsSection(features.sectionTitle(section)) {
                    items.forEach { entry ->
                        CatalogRow(entry, features, form, onClick = { detail = entry })
                    }
                }
            }
        }
        QhButton(
            text = settingsCopy.showTipsAgain,
            onClick = {
                hints.resetAll()
                uiPrefs.resetFeatureIntros()
                toaster.show(settingsCopy.tipsWillShowAgain, ToastKind.Success)
            },
            variant = QhButtonVariant.Tonal,
            size = QhButtonSize.M,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    detail?.let { entry ->
        FeatureDetailSheet(
            entry = entry,
            onDismiss = { detail = null },
            onOpen = entry.link?.let { link -> { detail = null; onOpen(link) } },
        )
    }
}

@Composable
private fun CatalogRow(entry: CatalogEntry, features: FeaturesCopy, form: SettingsFormCopy, onClick: () -> Unit) {
    val colors = QhTheme.colors
    val title = entry.title(features, form)
    val line = entry.oneLine(features, form)
    Row(
        Modifier
            .fillMaxWidth()
            .pressable(onClick = onClick, onClickLabel = features.open)
            .heightIn(min = 56.dp)
            .padding(horizontal = QhSpacing.card, vertical = QhSpacing.x3)
            .semantics(mergeDescendants = true) { contentDescription = "$title. $line" },
        horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3),
        verticalAlignment = Alignment.Top,
    ) {
        QhIconTile(entry.icon, tint = colors.primary)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = QhTheme.type.title2, color = colors.ink)
            Text(line, style = QhTheme.type.callout, color = colors.inkSecondary)
        }
        Icon(
            Icons.AutoMirrored.Rounded.ArrowForwardIos,
            contentDescription = null,
            tint = colors.inkTertiary,
            modifier = Modifier.padding(top = 6.dp).size(14.dp),
        )
    }
}

/** The detail of one feature of the catalog, with «Where to find it» and «Open». */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FeatureDetailSheet(entry: CatalogEntry, onDismiss: () -> Unit, onOpen: (() -> Unit)?) {
    val language = LocalAppLanguage.current
    val features = rememberFeaturesCopy()
    val form = rememberSettingsCopy(language).form
    FeatureDetailContent(
        title = entry.title(features, form),
        oneLine = entry.oneLine(features, form),
        steps = entry.steps(features, form),
        note = entry.note(features),
        where = entry.whereToFind(form.finder),
        icon = entry.icon,
        onDismiss = onDismiss,
        onOpen = onOpen,
    )
}

/** The detail of [id], without a place to open: the intro of the lesson in «Help». */
@Composable
fun FeatureDetailSheet(id: FeatureId, onDismiss: () -> Unit, onOpen: (() -> Unit)?) {
    val info = FeatureCatalog.info(id)
    FeatureDetailSheet(entry = CatalogEntry.Feature(info), onDismiss = onDismiss, onOpen = onOpen)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FeatureDetailContent(
    title: String,
    oneLine: String,
    steps: List<String>,
    note: String?,
    where: String,
    icon: ImageVector,
    onDismiss: () -> Unit,
    onOpen: (() -> Unit)?,
) {
    val colors = QhTheme.colors
    val features = rememberFeaturesCopy()
    val form = rememberSettingsCopy(LocalAppLanguage.current).form
    QhSheet(onDismiss = onDismiss) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(bottom = QhSpacing.x4),
            verticalArrangement = Arrangement.spacedBy(QhSpacing.x4),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.size(72.dp).clip(QhTheme.shapes.full).background(colors.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(30.dp))
            }
            Text(title, style = QhTheme.type.title1, color = colors.ink, textAlign = TextAlign.Center)
            Text(oneLine, style = QhTheme.type.body, color = colors.inkSecondary, textAlign = TextAlign.Center)
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
                Text(features.howItWorks, style = QhTheme.type.title2, color = colors.ink)
                steps.take(3).forEachIndexed { index, step ->
                    Row(
                        Modifier.semantics(mergeDescendants = true) {},
                        horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            Modifier.size(28.dp).clip(QhTheme.shapes.full).background(colors.primary).clearAndSetSemantics { },
                            contentAlignment = Alignment.Center,
                        ) { Text("${index + 1}", style = QhTheme.type.label, color = colors.onPrimary) }
                        Text(step, style = QhTheme.type.body, color = colors.ink, modifier = Modifier.weight(1f))
                    }
                }
            }
            if (note != null) {
                Text(note, style = QhTheme.type.callout, color = colors.inkSecondary, modifier = Modifier.fillMaxWidth())
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(QhTheme.shapes.md)
                    .background(colors.surfaceMuted)
                    .padding(QhSpacing.card)
                    .semantics(mergeDescendants = true) {},
                verticalArrangement = Arrangement.spacedBy(QhSpacing.x1),
            ) {
                Text(form.whereToFind, style = QhTheme.type.title2, color = colors.ink)
                Text(where, style = QhTheme.type.body, color = colors.ink)
            }
            Spacer(Modifier.height(QhSpacing.x1))
            if (onOpen != null) {
                QhButton(text = features.open, onClick = onOpen, modifier = Modifier.fillMaxWidth())
                QhButton(
                    text = features.gotIt,
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    variant = QhButtonVariant.Ghost,
                    size = QhButtonSize.M,
                )
            } else {
                QhButton(text = features.gotIt, onClick = onDismiss, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
