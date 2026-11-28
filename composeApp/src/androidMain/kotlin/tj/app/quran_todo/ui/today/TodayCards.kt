@file:OptIn(ExperimentalSharedTransitionApi::class)

package tj.app.quran_todo.ui.today

import tj.app.quran_todo.ui.player.PlayerViewModel
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import tj.app.quran_todo.ui.i18n.rememberReadingCopy
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.common.utils.getQuranFontFamily
import tj.app.quran_todo.season.SeasonActionKind
import tj.app.quran_todo.season.SeasonCard
import tj.app.quran_todo.season.SeasonCardKind
import tj.app.quran_todo.season.SeasonCardViewModel
import tj.app.quran_todo.ui.Features
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.components.QhCard
import tj.app.quran_todo.ui.components.QhCardStyle
import tj.app.quran_todo.ui.components.QhLinearProgress
import tj.app.quran_todo.ui.components.Skeleton
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.haptics.LocalHaptics
import tj.app.quran_todo.ui.home.ContinueUi
import tj.app.quran_todo.ui.home.HomeUi
import tj.app.quran_todo.ui.home.HomeUiViewModel
import tj.app.quran_todo.ui.home.components.LessonCard
import tj.app.quran_todo.ui.home.components.LessonLinkRow
import tj.app.quran_todo.ui.home.components.PlanRow
import tj.app.quran_todo.ui.home.components.heroPositionText
import tj.app.quran_todo.ui.i18n.HomeCopy
import tj.app.quran_todo.ui.i18n.TodayCopy
import tj.app.quran_todo.ui.i18n.homeCopy
import tj.app.quran_todo.ui.i18n.rememberSeasonUiCopy
import tj.app.quran_todo.ui.khatm.KhatmHomeCards
import tj.app.quran_todo.ui.khatm.KhatmViewModel
import tj.app.quran_todo.ui.listen.ListenOldSheet
import tj.app.quran_todo.ui.motion.SharedKeys
import tj.app.quran_todo.ui.motion.SharedResize
import tj.app.quran_todo.ui.motion.sharedBoundsKey
import tj.app.quran_todo.ui.navigation.Origin
import tj.app.quran_todo.ui.quran.displayQuranText
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * The body of one Today card. Each card reuses what the app already has (the lesson card, the plan row, the reading-plan cards) and
 * reports every tap through [TodayActions]. The tab does not own the data of these cards: [home] and [homeViewModel] come from the
 * same view model the Quran tab uses.
 */
@Composable
internal fun TodayCardBody(
    id: TodayCardId,
    ui: TodayUi,
    home: HomeUi,
    homeViewModel: HomeUiViewModel,
    actions: TodayActions,
    copy: TodayCopy,
    modifier: Modifier = Modifier,
) {
    when (id) {
        TodayCardId.CONTINUE -> {
            val item = home.continueItem
            if (item == null) {
                Skeleton(modifier.fillMaxWidth().height(148.dp), QhTheme.shapes.lg)
            } else {
                ContinueCard(item, ui.continueArabic, copy, homeViewModel, actions, modifier)
            }
        }

        TodayCardId.LESSON -> LessonTodayCard(home, homeViewModel, actions, copy, modifier)

        TodayCardId.PLAN -> PlanRow(row = home.planRow, onClick = actions.openPlan, modifier = modifier)

        TodayCardId.KHATM -> if (Features.READING_PLAN) {
            KhatmHomeCards(
                onOpenKhatm = actions.openKhatm,
                onOpenKhatmPicker = actions.openKhatmPicker,
                onOpenMushaf = actions.openMushaf,
                modifier = modifier,
                showReadingPlanEntry = true,
            )
        }

        TodayCardId.MEANING_FEED -> {
            // Stage 3: the line names the shared reading place and what is left of the goal «Понимать» today.
            val ring = ui.strip.rings.firstOrNull { it.goal == Goal.MEANING }
            val seen = ring?.current ?: 0
            val place by koinInject<UiPrefs>().readingPlace.collectAsStateWithLifecycle()
            val readingCopy = rememberReadingCopy()
            val progress = when {
                ring == null -> null
                seen > 0 -> copy.meaningProgress(seen, ring.target)
                ring.target > 0 -> copy.meaningToday(ring.target)
                else -> null
            }
            val placeLine = place?.let { at ->
                readingCopy.quranFrom(home.rows.firstOrNull { it.number == at.surah }?.name ?: "№ ${at.surah}", at.ayah)
            }
            LessonLinkRow(
                icon = Icons.Rounded.AutoStories,
                title = copy.cardTitle(id),
                subtitle = listOfNotNull(placeLine, progress).joinToString(" · ").ifEmpty { copy.cardHint(id) },
                onClick = { actions.openFeed(0, 0) },
                modifier = modifier,
            )
        }

        TodayCardId.DAY_AYAH -> LessonLinkRow(
            icon = Icons.Rounded.Lightbulb,
            title = copy.cardTitle(id),
            subtitle = "${ui.dayAyah.surah}:${ui.dayAyah.ayah} · ${copy.cardHint(id)}",
            onClick = { actions.openDayAyah(ui.dayAyah.surah, ui.dayAyah.ayah) },
            modifier = modifier,
        )

        // The review of the day is part of the lesson: the row opens it.
        TodayCardId.REVIEW -> LessonLinkRow(
            icon = Icons.Rounded.Repeat,
            title = copy.cardTitle(id),
            subtitle = copy.cardHint(id),
            onClick = actions.openLesson,
            modifier = modifier,
        )

        TodayCardId.PROGRESS -> LessonLinkRow(
            icon = Icons.Rounded.Timeline,
            title = copy.cardTitle(id),
            subtitle = copy.cardHint(id),
            onClick = actions.openProgress,
            modifier = modifier,
        )

        TodayCardId.NOTES -> LessonLinkRow(
            icon = Icons.Rounded.EditNote,
            title = copy.cardTitle(id),
            subtitle = copy.cardHint(id),
            onClick = actions.openNotes,
            modifier = modifier,
        )

        // Phase 4 stubs (package K): the real cards come with package AT.
        TodayCardId.MY_SURAHS -> LessonLinkRow(
            icon = Icons.Rounded.Timeline,
            title = copy.cardTitle(id),
            subtitle = copy.mySurahsSummary(ui.mySurahs.learning, ui.mySurahs.learned),
            onClick = actions.openMySurahs,
            modifier = modifier,
        )

        TodayCardId.LISTEN -> Unit
    }
}

/**
 * "Continue": the surah, the place and the real mushaf line of the ayah the person stopped at. Grows into the reader (motion 1):
 * the shared keys use `Origin.TODAY`, which the reader header matches when the shell opens the reader with that origin.
 */
@Composable
private fun ContinueCard(
    item: ContinueUi,
    arabic: String?,
    copy: TodayCopy,
    homeViewModel: HomeUiViewModel,
    actions: TodayActions,
    modifier: Modifier,
) {
    val colors = QhTheme.colors
    val type = QhTheme.type
    val language = LocalAppLanguage.current
    val homeCopy = remember(language) { homeCopy(language) }
    val player by koinViewModel<PlayerViewModel>().mini.collectAsStateWithLifecycle()
    val playing = player?.let { it.surah == item.surah && it.isPlaying } == true
    val quranFont = getQuranFontFamily()
    val origin = Origin.TODAY
    val title = if (item.isFresh) item.name else "${item.name} ${item.surah}:${item.ayah}"
    val position = heroPositionText(item, homeCopy)
    val line = if (item.isFresh || item.page <= 0) position else "${homeCopy.mushafPage(item.page)} · $position"

    QhCard(
        modifier = modifier
            .fillMaxWidth()
            .sharedBoundsKey(SharedKeys.surahContainer(origin, item.surah), SharedResize.Remeasure),
        onClick = { actions.openReader(item) },
        style = QhCardStyle.Hero,
        contentPadding = PaddingValues(QhSpacing.cardLarge),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = (if (item.isFresh) copy.continueFresh else homeCopy.continueLabel).uppercase(),
                    style = type.overline,
                    color = colors.primary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(QhSpacing.x2))
                Text(
                    text = title,
                    style = type.headline,
                    color = colors.ink,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.sharedBoundsKey(SharedKeys.surahTitle(origin, item.surah), SharedResize.Scale),
                )
            }
            if (item.arabicName.isNotBlank()) {
                Spacer(Modifier.width(QhSpacing.x3))
                Text(
                    text = item.arabicName,
                    style = type.quranHeader(quranFont, 30.sp),
                    color = colors.primary,
                    maxLines = 1,
                    modifier = Modifier.sharedBoundsKey(SharedKeys.surahArabic(origin, item.surah), SharedResize.Scale),
                )
            }
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.inkTertiary,
                modifier = Modifier.size(QhSpacing.iconBar),
            )
        }
        if (!arabic.isNullOrBlank()) {
            Spacer(Modifier.height(QhSpacing.x3))
            Text(
                text = displayQuranText(arabic),
                style = type.quranBody(quranFont, 22.sp),
                color = colors.ink,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(QhSpacing.x2))
        Text(text = line, style = type.callout, color = colors.inkSecondary, maxLines = 3, overflow = TextOverflow.Ellipsis)
        if (!item.isFresh) {
            Spacer(Modifier.height(QhSpacing.x3))
            QhLinearProgress(
                progress = item.progress,
                trackColor = colors.surface.copy(alpha = 0.7f),
                modifier = Modifier.semantics { contentDescription = position },
            )
        }
        Spacer(Modifier.height(QhSpacing.x4))
        QhButton(
            text = if (playing) homeCopy.pause else homeCopy.listen,
            onClick = { homeViewModel.listen(item.surah, item.ayah) },
            modifier = Modifier.fillMaxWidth(),
            variant = QhButtonVariant.Tonal,
            size = QhButtonSize.M,
            icon = Icons.Rounded.Headphones,
        )
    }
}

/**
 * Today's lesson card. The lesson screen grows out of it (`SharedKeys.LessonCard`, motion 2) and opening it plays a light tick.
 */
@Composable
private fun LessonTodayCard(
    home: HomeUi,
    homeViewModel: HomeUiViewModel,
    actions: TodayActions,
    copy: TodayCopy,
    modifier: Modifier,
) {
    val language = LocalAppLanguage.current
    val homeCopy = remember(language) { homeCopy(language) }
    val haptics = LocalHaptics.current
    val listening by homeViewModel.listening.collectAsStateWithLifecycle()
    var listenOpen by rememberSaveable { mutableStateOf(false) }
    val card = home.lesson
    if (card == null) {
        Skeleton(modifier.fillMaxWidth().height(196.dp), QhTheme.shapes.lg)
        return
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
        Text(
            text = copy.lessonCardTitle.uppercase(),
            style = QhTheme.type.overline,
            color = QhTheme.colors.primary,
            // Lined up with the card's own content, which also keeps it clear of the edit-mode "−" badge at the top-start corner.
            modifier = Modifier.padding(horizontal = QhSpacing.cardLarge),
        )
        LessonCard(
            card = card,
            copy = homeCopy,
            onOpenLesson = {
                haptics.perform(HapticKind.Tick)
                homeViewModel.onLessonCardTap()
                actions.openLesson()
            },
            onOpenPlan = {
                homeViewModel.onLessonCardPlanTap()
                actions.openPlan()
            },
            modifier = Modifier,
            onListenOld = { listenOpen = true },
            listening = listening,
            onResumePlan = homeViewModel::resumePlan,
            onShortLesson = {
                haptics.perform(HapticKind.Tick)
                homeViewModel.onLessonCardTap()
                actions.openLesson()
            },
        )
    }
    if (listenOpen) ListenOldSheet(onDismiss = { listenOpen = false })
}

/**
 * The card of the season (the date picks it; Ramadan, the ten days, Friday, the evening). It is automatic: not in the library, not
 * movable, never in the edit mode. The button goes through [TodayActions.openSeason]; a card of a khatm goal makes the plan itself.
 */
@Composable
internal fun TodaySeasonCard(actions: TodayActions, modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<SeasonCardViewModel>()
    val khatm = koinViewModel<KhatmViewModel>()
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val copy = rememberSeasonUiCopy()
    val card = ui.card ?: return
    LaunchedEffect(card.id) { viewModel.track("season_card_shown") }
    val colors = QhTheme.colors
    val title = copy.cardTitle(card)
    val body = copy.cardBody(card)
    val label = copy.cardAction(card)
    val act: (() -> Unit)? = if (card.action == SeasonActionKind.NONE) null else {
        {
            viewModel.track("season_card_action")
            if (card.action == SeasonActionKind.CREATE_KHATM) {
                khatm.create(days = card.days, targetEpochDay = null, fromPage = 1)
            } else {
                actions.openSeason(card)
            }
        }
    }
    QhCard(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = false) { contentDescription = "$title. $body" },
        style = if (card.isFestive()) QhCardStyle.Hero else QhCardStyle.Standard,
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(title, style = QhTheme.type.title2, color = colors.ink)
                Spacer(Modifier.height(QhSpacing.x1))
                Text(body, style = QhTheme.type.callout, color = colors.inkSecondary)
            }
            IconButton(onClick = viewModel::dismiss, modifier = Modifier.size(QhSpacing.minTouch)) {
                Icon(Icons.Rounded.Close, contentDescription = copy.dismiss, tint = colors.inkTertiary, modifier = Modifier.size(20.dp))
            }
        }
        if (act != null && label != null) {
            Spacer(Modifier.height(QhSpacing.x3))
            QhButton(text = label, onClick = act, modifier = Modifier.fillMaxWidth(), size = QhButtonSize.M)
        }
    }
}

private fun SeasonCard.isFestive(): Boolean = when (kind) {
    SeasonCardKind.EID_FITR, SeasonCardKind.EID_ADHA, SeasonCardKind.ARAFAH, SeasonCardKind.RAMADAN, SeasonCardKind.LAST_TEN,
    SeasonCardKind.RAMADAN_SOON -> true
    else -> false
}
