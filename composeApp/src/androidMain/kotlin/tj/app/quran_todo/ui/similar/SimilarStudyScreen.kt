package tj.app.quran_todo.ui.similar

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.koinInject
import tj.app.quran_todo.common.analytics.tracked
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.common.mushaf.AyahKey
import tj.app.quran_todo.common.similar.ScopeMode
import tj.app.quran_todo.common.similar.StudyScope
import tj.app.quran_todo.common.similar.StudyScopeKind
import tj.app.quran_todo.common.similar.StudyToken
import tj.app.quran_todo.common.similar.TokenMark
import tj.app.quran_todo.common.theme.LocalReadingFontStyle
import tj.app.quran_todo.common.utils.getQuranFontFamily
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhCard
import tj.app.quran_todo.ui.components.QhChip
import tj.app.quran_todo.ui.components.QhIconButton
import tj.app.quran_todo.ui.components.QhIconTile
import tj.app.quran_todo.ui.components.QhSegmentedControl
import tj.app.quran_todo.ui.i18n.SimilarCopy
import tj.app.quran_todo.ui.i18n.rememberKnownCopy
import tj.app.quran_todo.ui.i18n.rememberSimilarCopy
import tj.app.quran_todo.ui.i18n.rememberSettingsCopy
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.LaunchedEffect
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.navigation.Dest
import tj.app.quran_todo.ui.quran.displayQuranText
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme
import tj.app.quran_todo.ui.theme.rememberArabicSize

/**
 * The one host of the screen "Similar places" (M4), at the root of the app next to [SimilarSheetHost]. The screen is no `Dest`: it is
 * open while [SimilarStudyStore.study] is not null, as a full-screen dialog over everything (the sheets of a juz and a surah, the reader
 * menu only ask the store to open it). The system back and the back button close it, and the store stops its listening queue.
 * A tap on a place opens the reader on that ayah ([onOpenReader]); "Compare" opens the drill of the group ([onTellApart]).
 */
@Composable
fun SimilarStudyHost(
    onOpenReader: (Dest.Reader) -> Unit,
    onTellApart: (AyahKey) -> Unit,
) {
    val store = koinInject<SimilarStudyStore>()
    val language = LocalAppLanguage.current
    val ui by store.study.collectAsStateWithLifecycle()
    // The language of the app changed under an open screen: the names of the surahs follow.
    LaunchedEffect(language) { store.setLanguage(language) }
    val open = ui ?: return
    Dialog(
        onDismissRequest = store::closeStudy,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false, dismissOnClickOutside = false),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(QhTheme.colors.bg),
        ) {
            SimilarStudyScreen(
                ui = open,
                store = store,
                onOpenAyah = { key, fromRule ->
                    store.ayahOpened(fromRule)
                    store.closeStudy()
                    onOpenReader(Dest.Reader(surah = key.surah, ayah = key.ayah, origin = SimilarOrigin))
                },
                onCompare = { group ->
                    val focus = group.focusForCompare ?: return@SimilarStudyScreen
                    store.compareTapped(group.id)
                    store.closeStudy()
                    onTellApart(focus)
                },
                onBack = store::closeStudy,
            )
        }
    }
}

/** The colours of the screen that the theme has no token for: the highlight of a differing word, the amber of "easy to mix up", the dimmed ink. */
private class StudyColors(
    val highlight: Color,
    val highlightInk: Color,
    val warnBox: Color,
    val warnInk: Color,
    val dim: Color,
    val playingRow: Color,
)

@Composable
private fun studyColors(): StudyColors = if (QhTheme.colors.isDark) {
    StudyColors(
        highlight = Color(0xFF10392C), highlightInk = Color(0xFF7FE0BB), warnBox = Color(0xFF3A2C12), warnInk = Color(0xFFF2C46B),
        dim = Color(0xFF8A968F), playingRow = Color(0xFF1A2722),
    )
} else {
    StudyColors(
        highlight = Color(0xFFE3F0EA), highlightInk = Color(0xFF0B5A45), warnBox = Color(0xFFFBEFD9), warnInk = Color(0xFF7A4E0C),
        dim = Color(0xFF636D68), playingRow = Color(0xFFF4EFE5),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SimilarStudyScreen(
    ui: SimilarStudyUi,
    store: SimilarStudyStore,
    onOpenAyah: (AyahKey, Boolean) -> Unit,
    onCompare: (StudyGroupUi) -> Unit,
    onBack: () -> Unit,
) {
    val copy = rememberSimilarCopy()
    val known = rememberKnownCopy()
    val colors = QhTheme.colors
    val type = QhTheme.type
    val extra = studyColors()
    val kind = ui.scope.kind
    val family = getQuranFontFamily()
    val arabicSize = rememberArabicSize(22f)
    val arabicStyle = remember(type, family, arabicSize) { type.quranBody(family, arabicSize) }
    val subtitle = if (kind == StudyScopeKind.Juz) known.juzFullTitle(ui.scope.number) else ui.scopeName

    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        // The bar: a round back button, the title and the scope in the middle.
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = QhSpacing.x4, vertical = QhSpacing.x2),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2),
        ) {
            QhIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = rememberSettingsCopy(LocalAppLanguage.current).native.back,
                onClick = tracked("similar_study_back", onBack),
            )
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = copy.studyEntryTitle,
                    style = type.title2,
                    color = colors.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
                Text(text = subtitle, style = type.callout, color = colors.inkSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            // Keeps the title in the middle.
            Box(Modifier.size(QhSpacing.minTouch))
        }

        Column(Modifier.padding(horizontal = QhSpacing.x4, vertical = QhSpacing.x2)) {
            if (ui.insideCount > 0) {
                QhSegmentedControl(
                    options = listOf(copy.studyTabInside(kind, ui.insideCount), copy.studyTabWithQuran(ui.withQuranCount)),
                    selectedIndex = if (ui.mode == ScopeMode.Inside) 0 else 1,
                    onSelect = { index -> store.setMode(if (index == 0) ScopeMode.Inside else ScopeMode.WithQuran) },
                )
            } else {
                // Nothing inside the scope: the one segment is "with the whole Quran" and there is nothing to switch to.
                QhSegmentedControl(
                    options = listOf(copy.studyTabWithQuran(ui.withQuranCount)),
                    selectedIndex = 0,
                    onSelect = {},
                )
            }
        }

        // The summary on the left, the legend of the marks on the right.
        FlowRow(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = QhSpacing.x5, vertical = QhSpacing.x2),
            horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3),
            verticalArrangement = Arrangement.spacedBy(QhSpacing.x1),
        ) {
            Text(
                text = copy.studySummary(ui.groupCount, ui.ayahCount),
                style = type.label,
                color = colors.inkSecondary,
                modifier = Modifier.align(Alignment.CenterVertically),
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clearAndSetSemantics { },
            ) {
                LegendItem(learned = true, label = copy.studyA11yLearned, extra = extra)
                LegendItem(learned = false, label = copy.studyNotLearned, extra = extra)
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(
                start = QhSpacing.x4,
                end = QhSpacing.x4,
                top = QhSpacing.x1,
                bottom = QhSpacing.x8,
            ),
            verticalArrangement = Arrangement.spacedBy(QhSpacing.x3),
        ) {
            items(ui.groups, key = { "g" + it.id }) { group ->
                GroupCard(
                    group = group,
                    kind = kind,
                    mode = ui.mode,
                    copy = copy,
                    extra = extra,
                    arabicStyle = arabicStyle,
                    onOpen = { key -> onOpenAyah(key, false) },
                    onToggleExpanded = { store.toggleExpanded(group.id) },
                    onToggleListen = { store.toggleGroup(group.id) },
                    onCompare = { onCompare(group) },
                )
            }
            if (ui.rules.isNotEmpty()) {
                item(key = "rules-title") {
                    Column(Modifier.padding(start = QhSpacing.x1, end = QhSpacing.x1, top = QhSpacing.x4), verticalArrangement = Arrangement.spacedBy(QhSpacing.x1)) {
                        Text(copy.studyRulesTitle, style = type.title2, color = colors.ink, modifier = Modifier.semantics { heading() })
                        Text(copy.studyRulesSubtitle(kind), style = type.callout, color = colors.inkSecondary)
                    }
                }
                items(ui.rules, key = { "r" + it.id }) { rule ->
                    RuleCard(
                        rule = rule,
                        kind = kind,
                        copy = copy,
                        extra = extra,
                        arabicStyle = arabicStyle,
                        onOpen = { key -> onOpenAyah(key, true) },
                    )
                }
            }
            item(key = "bottom") { Box(Modifier.windowInsetsPadding(WindowInsets.navigationBars).height(QhSpacing.x2)) }
        }
    }
}

@Composable
private fun LegendItem(learned: Boolean, label: String, extra: StudyColors) {
    Row(horizontalArrangement = Arrangement.spacedBy(QhSpacing.x1), verticalAlignment = Alignment.CenterVertically) {
        LearnedMark(learned = learned, extra = extra)
        Text(text = label, style = QhTheme.type.overline, color = QhTheme.colors.inkSecondary)
    }
}

/** The mark of a place: a filled green check circle (learned) or an empty ring (not yet). */
@Composable
private fun LearnedMark(learned: Boolean, extra: StudyColors) {
    if (learned) {
        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = QhTheme.colors.learned, modifier = Modifier.size(16.dp))
    } else {
        Icon(Icons.Rounded.RadioButtonUnchecked, contentDescription = null, tint = extra.dim, modifier = Modifier.size(16.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GroupCard(
    group: StudyGroupUi,
    kind: StudyScopeKind,
    mode: ScopeMode,
    copy: SimilarCopy,
    extra: StudyColors,
    arabicStyle: TextStyle,
    onOpen: (AyahKey) -> Unit,
    onToggleExpanded: () -> Unit,
    onToggleListen: () -> Unit,
    onCompare: () -> Unit,
) {
    val colors = QhTheme.colors
    val type = QhTheme.type
    QhCard(contentPadding = PaddingValues(horizontal = QhSpacing.x3, vertical = QhSpacing.x3)) {
        FlowRow(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = QhSpacing.x1),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Chip(copy.studyKind(group.kind), colors.inkSecondary, colors.surfaceMuted)
            if (group.easy) Chip(copy.studyEasy, extra.warnInk, extra.warnBox)
            val count = if (mode == ScopeMode.Inside) copy.studyPlaces(group.members.size) else copy.studyTimesInQuran(group.totalInQuran)
            Text(text = count, style = type.label, color = extra.dim, modifier = Modifier.weight(1f, fill = true).widthIn(min = 72.dp), textAlign = TextAlign.End)
        }
        group.members.take(group.shownCount).forEachIndexed { index, member ->
            MemberRow(
                member = member,
                first = index == 0,
                kind = kind,
                copy = copy,
                extra = extra,
                arabicStyle = arabicStyle,
                onClick = { onOpen(member.ref) },
            )
        }
        if (group.hiddenCount > 0) {
            Box(
                Modifier
                    .heightIn(min = QhSpacing.minTouch)
                    .pressable(onClick = tracked("similar_study_more", onToggleExpanded), scale = 0.98f)
                    .padding(horizontal = 2.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = if (group.expanded) copy.studyLess else copy.studyMore(group.hiddenCount),
                    style = type.label,
                    color = colors.primary,
                )
            }
        }
        FlowRow(
            Modifier
                .fillMaxWidth()
                .padding(top = QhSpacing.x2),
            horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2),
            verticalArrangement = Arrangement.spacedBy(QhSpacing.x2),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            ListenPill(playing = group.playing, copy = copy, extra = extra, onClick = tracked("similar_study_listen", onToggleListen))
            if (group.canCompare) {
                QhButton(
                    text = copy.studyCompare,
                    onClick = tracked("similar_study_compare", onCompare),
                    size = QhButtonSize.M,
                    icon = SimilarIcon,
                )
            } else {
                Text(
                    text = copy.studyCompareHint,
                    style = type.callout.copy(fontSize = 13.sp),
                    color = extra.dim,
                    modifier = Modifier.weight(1f, fill = true).widthIn(min = 160.dp),
                )
            }
        }
    }
}

@Composable
private fun Chip(text: String, ink: Color, box: Color) {
    Text(
        text = text,
        style = QhTheme.type.overline,
        color = ink,
        modifier = Modifier
            .clip(QhTheme.shapes.xs)
            .background(box)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

/** An outlined pill "Listen" / "Stop" (at least 44 dp tall; it grows with the font). */
@Composable
private fun ListenPill(playing: Boolean, copy: SimilarCopy, extra: StudyColors, onClick: () -> Unit) {
    val colors = QhTheme.colors
    val shape = QhTheme.shapes.full
    Row(
        Modifier
            .heightIn(min = 44.dp)
            .clip(shape)
            .background(if (playing) extra.highlight else Color.Transparent)
            .border(1.dp, colors.hairline, shape)
            .pressable(onClick = onClick, shape = shape)
            .padding(horizontal = QhSpacing.x4),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (playing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(18.dp),
        )
        Text(text = if (playing) copy.studyStop else copy.studyListen, style = QhTheme.type.label, color = colors.primary)
    }
}

/** A place of a group: the mark, "Al-Baqara 35", "outside the juz", the equalizer while it is read, and the words. A tap opens the reader. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MemberRow(
    member: StudyMemberUi,
    first: Boolean,
    kind: StudyScopeKind,
    copy: SimilarCopy,
    extra: StudyColors,
    arabicStyle: TextStyle,
    onClick: () -> Unit,
) {
    val colors = QhTheme.colors
    val type = QhTheme.type
    val shape = QhTheme.shapes.sm
    val title = member.surahName + " " + member.ref.ayah
    val description = buildString {
        append(title)
        append(", ").append(if (member.learned) copy.studyA11yLearned else copy.studyA11yNotLearned)
        if (!member.inScope) append(", ").append(copy.studyOutside(kind))
    }
    val openLabel = copy.studyOpenInQuran
    if (!first) HorizontalDivider(color = if (member.playing) Color.Transparent else colors.hairline)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (member.playing) extra.playingRow else Color.Transparent)
            .pressable(onClick = tracked("similar_study_open", onClick), shape = shape, scale = 0.99f, onClickLabel = openLabel)
            .semantics(mergeDescendants = true) { contentDescription = description }
            .padding(horizontal = QhSpacing.x2, vertical = QhSpacing.x2),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LearnedMark(learned = member.learned, extra = extra)
            Column(Modifier.weight(1f)) {
                Text(text = title, style = type.callout.copy(fontWeight = FontWeight.SemiBold), color = colors.ink)
                if (!member.inScope) Text(text = copy.studyOutside(kind), style = type.label, color = extra.dim)
            }
            if (member.playing) Equalizer(colors.primary)
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = extra.dim, modifier = Modifier.size(18.dp))
        }
        Tokens(tokens = member.tokens, arabicStyle = arabicStyle, extra = extra, modifier = Modifier.fillMaxWidth())
    }
}

/** Three small bars that breathe while a place is read (still under reduced motion). */
@Composable
private fun Equalizer(color: Color) {
    val reduced = LocalReducedMotion.current
    val transition = rememberInfiniteTransition(label = "similar-equalizer")
    Row(
        Modifier
            .height(14.dp)
            .clearAndSetSemantics { },
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        repeat(3) { index ->
            val scale = if (reduced) {
                0.7f
            } else {
                transition.animateFloat(
                    initialValue = 0.35f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(tween(450, delayMillis = index * 120, easing = LinearEasing), RepeatMode.Reverse),
                    label = "bar-$index",
                ).value
            }
            Box(
                Modifier
                    .width(3.dp)
                    .height(14.dp)
                    .graphicsLayer {
                        scaleY = scale
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                    }
                    .clip(QhTheme.shapes.xs)
                    .background(color),
            )
        }
    }
}

/**
 * The words of a place, right to left, wrapping. A word of the common phrase is in normal ink, a differing word in a green box, the rest
 * of the ayah dimmed (still 4.5:1 on the card), "..." where the ayah was cut.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Tokens(tokens: List<StudyToken>, arabicStyle: TextStyle, extra: StudyColors, modifier: Modifier = Modifier) {
    val colors = QhTheme.colors
    val face = LocalReadingFontStyle.current
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        FlowRow(
            modifier = modifier.clearAndSetSemantics { },
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            tokens.forEach { token ->
                val text = displayQuranText(token.text, face)
                when (token.mark) {
                    TokenMark.Phrase -> Text(text = text, style = arabicStyle, color = colors.ink)
                    TokenMark.Diff -> Text(
                        text = text,
                        style = arabicStyle,
                        color = extra.highlightInk,
                        modifier = Modifier
                            .clip(RoundedCornerShapeToken)
                            .background(extra.highlight)
                            .padding(horizontal = 4.dp),
                    )
                    TokenMark.Outside, TokenMark.Ellipsis -> Text(text = text, style = arabicStyle, color = extra.dim)
                }
            }
        }
    }
}

private val RoundedCornerShapeToken = androidx.compose.foundation.shape.RoundedCornerShape(6.dp)

/** A rule: "Usually" form with its numbers, then every exception with its places in the scope. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RuleCard(
    rule: StudyRuleUi,
    kind: StudyScopeKind,
    copy: SimilarCopy,
    extra: StudyColors,
    arabicStyle: TextStyle,
    onOpen: (AyahKey) -> Unit,
) {
    val colors = QhTheme.colors
    val type = QhTheme.type
    QhCard(contentPadding = PaddingValues(horizontal = QhSpacing.x4, vertical = QhSpacing.x3)) {
        Row(horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2), verticalAlignment = Alignment.Top) {
            Text(
                text = copy.studyUsual,
                style = type.label,
                color = extra.dim,
                modifier = Modifier.widthIn(min = 56.dp, max = 96.dp).padding(top = QhSpacing.x2),
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Tokens(rule.usual.tokens, arabicStyle, extra, Modifier.fillMaxWidth())
                val note = buildString {
                    append(copy.studyTimesInQuran(rule.usualTotal))
                    if (rule.usualInScope > 0) append(" · ").append(copy.studyInScope(kind, rule.usualInScope))
                }
                Text(text = note, style = type.label, color = colors.inkSecondary)
            }
        }
        rule.exceptions.forEach { exception ->
            HorizontalDivider(Modifier.padding(vertical = QhSpacing.x2), color = colors.hairline)
            Row(horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2), verticalAlignment = Alignment.Top) {
                Text(
                    text = copy.studyExcept,
                    style = type.label,
                    color = extra.warnInk,
                    modifier = Modifier.widthIn(min = 56.dp, max = 96.dp).padding(top = QhSpacing.x2),
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(QhSpacing.x1)) {
                    Tokens(exception.form.tokens, arabicStyle, extra, Modifier.fillMaxWidth())
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2),
                        verticalArrangement = Arrangement.spacedBy(QhSpacing.x1),
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        exception.places.forEach { place ->
                            QhChip(
                                label = place.surahName + " " + place.ref.ayah,
                                selected = false,
                                onClick = tracked("similar_study_rule_open") { onOpen(place.ref) },
                                modifier = Modifier.semantics { contentDescription = place.surahName + " " + place.ref.ayah + ". " + copy.studyOpenInQuran },
                            )
                        }
                        if (exception.moreOutside > 0) {
                            Text(text = copy.studyMoreOutside(kind, exception.moreOutside), style = type.label, color = colors.inkSecondary)
                        }
                    }
                }
            }
        }
    }
}

/**
 * The entry row of the sheet of a juz or a surah: a light green tile with the two rings, "Similar places" and how many groups the scope
 * has. It is drawn only when the scope has a group inside it (the index is read); [wrap] lets the sheet slide away before the screen opens.
 */
@Composable
fun SimilarStudyEntryRow(
    scope: StudyScope,
    source: StudySource,
    modifier: Modifier = Modifier,
    wrap: (() -> Unit) -> Unit = { it() },
) {
    val store = koinInject<SimilarStudyStore>()
    val language = LocalAppLanguage.current
    val ready by store.indexReady.collectAsStateWithLifecycle()
    val count = remember(ready, scope) { if (ready) store.studyCount(scope) else 0 }
    if (count <= 0) return
    val copy = rememberSimilarCopy()
    val colors = QhTheme.colors
    val type = QhTheme.type
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .pressable(
                onClick = tracked("similar_study_entry") { wrap { store.openStudy(scope, source, language) } },
                scale = 0.99f,
            )
            .semantics(mergeDescendants = true) { contentDescription = copy.studyEntryTitle + ". " + copy.studyEntrySubtitle(count) }
            .padding(vertical = QhSpacing.x2),
        horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        QhIconTile(SimilarIcon, tint = colors.learned)
        Column(Modifier.weight(1f)) {
            Text(copy.studyEntryTitle, style = type.title2, color = colors.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(copy.studyEntrySubtitle(count), style = type.callout, color = colors.inkSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.inkSecondary)
    }
}
