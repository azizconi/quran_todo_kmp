@file:OptIn(ExperimentalSharedTransitionApi::class)

package tj.app.quran_todo.ui.today

import tj.app.quran_todo.common.analytics.tracked
import tj.app.quran_todo.ui.translation.FootnoteText
import tj.app.quran_todo.ui.player.PlayerViewModel
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Share
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import tj.app.quran_todo.ui.ayah.shareAyahText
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
import tj.app.quran_todo.ui.components.QhIconButton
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
                ContinueGreenCard(item, ui.continueArabic, copy, actions, modifier)
            }
        }

        TodayCardId.LESSON -> LessonTodayCard(home, homeViewModel, actions, copy, modifier)

        TodayCardId.PLAN -> PlanHalfCard(home, copy, actions, modifier)

        TodayCardId.KHATM -> if (Features.READING_PLAN) KhatmHalfCard(ui, copy, actions, modifier)

        TodayCardId.MEANING_FEED -> MeaningFeedCard(ui, copy, actions, modifier)

        TodayCardId.DAY_AYAH -> {
            val text = ui.dayAyahText
            if (text == null) {
                LessonLinkRow(
                    icon = Icons.Rounded.Lightbulb,
                    title = copy.cardTitle(id),
                    subtitle = "${copy.dayAyahReference(surahNameOf(home, ui.dayAyah.surah), ui.dayAyah.surah, ui.dayAyah.ayah)} · ${copy.cardHint(id)}",
                    onClick = tracked("today_card_body_open_day_ayah") { actions.openDayAyah(ui.dayAyah.surah, ui.dayAyah.ayah) },
                    modifier = modifier,
                )
            } else {
                DayAyahCard(ui.dayAyah.surah, ui.dayAyah.ayah, surahNameOf(home, ui.dayAyah.surah), text, copy, actions, modifier)
            }
        }

        // Before the lesson the card opens it (the review is part of the lesson); after it: listen to the old, and the hard ayahs.
        TodayCardId.REVIEW -> ReviewTodayCard(ui.review, copy, actions, modifier)

        TodayCardId.PROGRESS -> LessonLinkRow(
            icon = Icons.Rounded.Timeline,
            title = copy.cardTitle(id),
            subtitle = copy.cardHint(id),
            onClick = tracked("today_card_body_open_progress", actions.openProgress),
            modifier = modifier,
        )

        TodayCardId.NOTES -> LessonLinkRow(
            icon = Icons.Rounded.EditNote,
            title = copy.cardTitle(id),
            subtitle = copy.cardHint(id),
            onClick = tracked("today_card_body_open_notes", actions.openNotes),
            modifier = modifier,
        )

        TodayCardId.MY_SURAHS -> LessonLinkRow(
            icon = Icons.AutoMirrored.Rounded.MenuBook,
            title = copy.cardTitle(id),
            subtitle = copy.mySurahsSummary(ui.mySurahs.learning, ui.mySurahs.learned),
            onClick = tracked("today_card_body_open_my_surahs", actions.openMySurahs),
            modifier = modifier,
        )

        TodayCardId.LISTEN -> ListenTodayCard(ui.listenPlace, home, copy, modifier)
    }
}

/**
 * "Ayah of the day" as the mockup draws it: a gold small-caps label with the reference at the end, the Arabic in the mushaf font at the
 * right edge (the whole ayah, never cut), the translation in three lines at most, and the buttons Listen, Tafsir and Share.
 */
@Composable
internal fun DayAyahCard(surah: Int, ayah: Int, surahName: String, text: DayAyahText, copy: TodayCopy, actions: TodayActions, modifier: Modifier) {
    val colors = QhTheme.colors
    val type = QhTheme.type
    val quranFont = getQuranFontFamily()
    val context = LocalContext.current
    val player = koinViewModel<PlayerViewModel>()
    val title = copy.cardTitle(TodayCardId.DAY_AYAH)
    val reference = copy.dayAyahReference(surahName, surah, ayah)
    val open = tracked("day_ayah_card_open_day_ayah") { actions.openDayAyah(surah, ayah) }
    val listen = tracked("day_ayah_listen") { player.listenFrom(surah, ayah) }
    val tafsir = tracked("day_ayah_tafsir") { actions.openDayAyah(surah, ayah) }
    val share = tracked("day_ayah_share") {
        context.shareAyahText(buildString {
            append(text.arabic)
            if (!text.translation.isNullOrBlank()) append("\n\n").append(text.translation)
            append("\n\n").append(reference)
        })
    }
    MockCard(modifier = modifier.fillMaxWidth(), onClick = open) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title.uppercase(),
                style = type.label.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                color = colors.gold,
                modifier = Modifier.weight(1f),
            )
            Text(text = reference, style = type.label, color = colors.inkSecondary)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = displayQuranText(text.arabic),
            style = type.quranBody(quranFont, 24.sp).copy(textAlign = TextAlign.Right),
            color = colors.ink,
            // Quran text is never cut with an ellipsis: the whole ayah is shown.
            modifier = Modifier.fillMaxWidth(),
        )
        if (!text.translation.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            FootnoteText(
                text = text.translation,
                footnotes = null,
                style = type.callout,
                color = colors.inkSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QhButton(copy.listenPlay, listen, variant = QhButtonVariant.Tonal, size = QhButtonSize.M, icon = Icons.Rounded.Headphones, modifier = Modifier.weight(1f))
            QhButton(copy.dayAyahTafsir, tafsir, variant = QhButtonVariant.Tonal, size = QhButtonSize.M, icon = Icons.AutoMirrored.Rounded.MenuBook, modifier = Modifier.weight(1f))
            QhIconButton(icon = Icons.Rounded.Share, contentDescription = copy.dayAyahShare, onClick = share, tint = colors.primary)
        }
    }
}

/** "Review": "N passages ≈ M min"; before the lesson a tap opens it, after it the card offers the old passages and the hard ayahs. */
@Composable
private fun ReviewTodayCard(review: ReviewCardUi, copy: TodayCopy, actions: TodayActions, modifier: Modifier) {
    val summary = if (review.passages > 0) copy.reviewSummary(review.passages, review.minutes) else copy.reviewNothing
    if (!review.lessonDone) {
        LessonLinkRow(
            icon = Icons.Rounded.Repeat,
            title = copy.cardTitle(TodayCardId.REVIEW),
            subtitle = summary,
            onClick = tracked("review_today_card_open_lesson", actions.openLesson),
            modifier = modifier,
        )
        return
    }
    val colors = QhTheme.colors
    QhCard(modifier = modifier.fillMaxWidth()) {
        Text(copy.cardTitle(TodayCardId.REVIEW), style = QhTheme.type.title2, color = colors.ink)
        Text(summary, style = QhTheme.type.callout, color = colors.inkSecondary)
        Spacer(Modifier.height(QhSpacing.x3))
        QhButton(
            text = copy.reviewListenOld,
            onClick = tracked("review_today_card_open_listen_old", actions.openListenOld),
            modifier = Modifier.fillMaxWidth(),
            variant = QhButtonVariant.Tonal,
            size = QhButtonSize.M,
            icon = Icons.Rounded.Headphones,
        )
        if (review.hasHard) {
            Spacer(Modifier.height(QhSpacing.x2))
            QhButton(
                text = copy.reviewHard,
                onClick = tracked("review_today_card_open_hard_drill", actions.openHardDrill),
                modifier = Modifier.fillMaxWidth(),
                variant = QhButtonVariant.Tonal,
                size = QhButtonSize.M,
                icon = Icons.Rounded.Repeat,
            )
        }
    }
}

/** "Listen": the place the person stopped at and a play / pause button; "Playing · ..." while the player sounds. */
@Composable
private fun ListenTodayCard(place: ListenPlace, home: HomeUi, copy: TodayCopy, modifier: Modifier) {
    val colors = QhTheme.colors
    val player = koinViewModel<PlayerViewModel>()
    val mini by player.mini.collectAsStateWithLifecycle()
    val playing = mini?.isPlaying == true
    val shown = mini?.takeIf { playing }
    val surah = shown?.surah ?: place.surah
    val ayah = shown?.ayah ?: place.ayah
    val name = shown?.name ?: surahNameOf(home, surah)
    val where = copy.listenPlaceLabel(name, ayah)
    val line = if (playing) copy.listenPlaying(where) else copy.listenFrom(where)
    val title = copy.cardTitle(TodayCardId.LISTEN)
    val action = if (playing) copy.listenPause else copy.listenPlay
    val onToggle: () -> Unit = {
        val active = mini
        if (active != null && active.surah == place.surah) player.toggle() else player.listenFrom(place.surah, place.ayah)
    }
    QhCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = QhSpacing.card, vertical = QhSpacing.x3),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = QhSpacing.minTouch),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3),
        ) {
            // A leading icon like the other link cards of the screen.
            Icon(Icons.Rounded.Headphones, contentDescription = null, tint = colors.primary, modifier = Modifier.size(QhSpacing.iconBar))
            Column(Modifier.weight(1f)) {
                Text(title, style = QhTheme.type.title2, color = colors.ink)
                Text(line, style = QhTheme.type.callout, color = colors.inkSecondary)
            }
            QhIconButton(
                icon = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = "$action. $line",
                onClick = tracked("listen_today_card_toggle", onToggle),
                tint = colors.primary,
            )
        }
    }
}

/** True for the first card of the Today list (and outside the list): its button is the one filled button of the screen. */
internal val LocalFirstCard = androidx.compose.runtime.compositionLocalOf { true }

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
    if (card.isCompact()) {
        LessonRowCard(card, homeViewModel, actions, copy, modifier)
        return
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
        // No caption over the card: the card says it itself (a caption that repeats the title is noise).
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
    // One quiet row: title and the surah, a chevron when it opens something, the small x to hide it. The whole row opens.
    QhCard(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = false) { contentDescription = "$title. $body" },
        style = if (card.isFestive()) QhCardStyle.Hero else QhCardStyle.Standard,
        contentPadding = PaddingValues(start = QhSpacing.card, top = QhSpacing.x1, end = QhSpacing.x1, bottom = QhSpacing.x1),
        onClick = if (act != null && label != null) tracked("today_card_action", act) else null,
    ) {
        Row(Modifier.heightIn(min = QhSpacing.minTouch), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = QhTheme.type.callout.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), color = colors.ink)
                if (body.isNotBlank()) Text(body, style = QhTheme.type.label, color = colors.inkSecondary)
            }
            if (act != null && label != null) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = label, tint = colors.inkTertiary, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = tracked("today_season_card_dismiss", viewModel::dismiss), modifier = Modifier.size(QhSpacing.minTouch)) {
                Icon(Icons.Rounded.Close, contentDescription = copy.dismiss, tint = colors.inkTertiary, modifier = Modifier.size(20.dp))
            }
        }
    }
}

private fun SeasonCard.isFestive(): Boolean = when (kind) {
    SeasonCardKind.EID_FITR, SeasonCardKind.EID_ADHA, SeasonCardKind.ARAFAH, SeasonCardKind.RAMADAN, SeasonCardKind.LAST_TEN,
    SeasonCardKind.RAMADAN_SOON -> true
    else -> false
}

/** The name of a surah in the language of the app (from the rows of the Quran tab); "№ 2" only while the rows are not loaded. */
internal fun surahNameOf(home: HomeUi, surah: Int): String = home.rows.firstOrNull { it.number == surah }?.name ?: "№ $surah"
