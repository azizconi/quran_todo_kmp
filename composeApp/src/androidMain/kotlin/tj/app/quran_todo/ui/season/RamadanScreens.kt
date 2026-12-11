package tj.app.quran_todo.ui.season

import tj.app.quran_todo.common.analytics.trackedDismiss
import tj.app.quran_todo.common.analytics.tracked
import tj.app.quran_todo.common.analytics.trackedValue
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.common.prayer.KhatmByPrayersPlanner
import tj.app.quran_todo.khatm.KhatmMath
import tj.app.quran_todo.khatm.RamadanCalendar
import tj.app.quran_todo.season.NightItem
import tj.app.quran_todo.season.NightItemKind
import tj.app.quran_todo.season.NightUi
import tj.app.quran_todo.season.PrayerCities
import tj.app.quran_todo.season.PrayerSlotUi
import tj.app.quran_todo.season.RamadanPhase
import tj.app.quran_todo.season.RamadanViewModel
import tj.app.quran_todo.season.SeasonSurahNames
import tj.app.quran_todo.ui.about.AboutScaffold
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.components.QhCard
import tj.app.quran_todo.ui.components.QhCardStyle
import tj.app.quran_todo.ui.components.QhChip
import tj.app.quran_todo.ui.components.QhDialogButton
import tj.app.quran_todo.ui.components.QhLinearProgress
import tj.app.quran_todo.ui.components.QhSectionHeader
import tj.app.quran_todo.ui.components.QhSwitchRow
import tj.app.quran_todo.ui.components.Skeleton
import tj.app.quran_todo.ui.i18n.SeasonUiCopy
import tj.app.quran_todo.ui.i18n.passageRangeLabel
import tj.app.quran_todo.ui.i18n.rememberKhatmCopy
import tj.app.quran_todo.ui.i18n.rememberSeasonUiCopy
import tj.app.quran_todo.ui.khatm.KhatmViewModel
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.motion.staggeredEnter
import tj.app.quran_todo.ui.navigation.Dest
import tj.app.quran_todo.ui.tarawih.rememberTarawihIsOpen
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme
import tj.app.quran_todo.ui.features.FeatureId

private fun formatMinute(minuteOfDay: Int): String =
    "${(minuteOfDay / 60).toString().padStart(2, '0')}:${(minuteOfDay % 60).toString().padStart(2, '0')}"

/**
 * The Ramadan hub (`Dest.Ramadan`): the day of the month, the juz of the day with "Listen" and "Read", the khatm of the month, and the
 * entries to the last ten nights, the khatm by prayers and the summary. On Android all of it is free.
 */
@Composable
fun RamadanHubScreen(
    onBack: () -> Unit,
    onOpenNights: () -> Unit,
    onOpenPrayers: () -> Unit,
    onOpenSummary: () -> Unit,
    onOpenKhatm: () -> Unit,
    onOpenMushaf: (page: Int) -> Unit,
    onOpenTarawih: () -> Unit,
) {
    val viewModel = koinViewModel<RamadanViewModel>()
    val khatm = koinViewModel<KhatmViewModel>()
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val tarawihOpen = rememberTarawihIsOpen(ui.today)
    val copy = rememberSeasonUiCopy()
    val khatmCopy = rememberKhatmCopy()
    val colors = QhTheme.colors

    AboutScaffold(title = copy.hubTitle, backLabel = khatmCopy.back, onBack = onBack) { stagger ->
        if (!ui.loaded) {
            // As on iOS: a block of the height of the first card while the month is being read.
            Skeleton(Modifier.fillMaxWidth().height(200.dp), QhTheme.shapes.lg)
            return@AboutScaffold
        }
        FeatureLead(FeatureId.RAMADAN, Modifier.staggeredEnter(0, stagger))
        val headline = when (ui.phase) {
            RamadanPhase.DURING -> copy.hubDay(ui.day)
            RamadanPhase.BEFORE -> copy.hubBefore(ui.daysUntil)
            RamadanPhase.AFTER -> copy.hubAfter
            RamadanPhase.OUTSIDE -> copy.hubOutside
        }
        QhCard(Modifier.fillMaxWidth().staggeredEnter(0, stagger), style = QhCardStyle.Hero, contentPadding = androidx.compose.foundation.layout.PaddingValues(QhSpacing.cardLarge)) {
            Text(copy.hubTitle.uppercase(), style = QhTheme.type.overline, color = colors.primary)
            Spacer(Modifier.height(QhSpacing.x1))
            Text(headline, style = QhTheme.type.title1, color = colors.ink)
            // Out of the month the hub says what can be done now, and offers the first step.
            val offSeason = when (ui.phase) {
                RamadanPhase.BEFORE -> copy.hubPrepare
                RamadanPhase.OUTSIDE -> copy.hubFar
                RamadanPhase.AFTER -> copy.hubEnded
                RamadanPhase.DURING -> null
            }
            if (offSeason != null) {
                Spacer(Modifier.height(QhSpacing.x1))
                Text(offSeason, style = QhTheme.type.callout, color = colors.inkSecondary)
            }
            if (ui.phase == RamadanPhase.OUTSIDE && ui.khatm == null) {
                Spacer(Modifier.height(QhSpacing.x3))
                QhButton(text = copy.startKhatm, onClick = tracked("ramadan_hub_screen_open_khatm", onOpenKhatm), modifier = Modifier.fillMaxWidth(), size = QhButtonSize.M)
            }
            if (ui.phase == RamadanPhase.DURING) {
                Text(copy.hubDaysLeft(ui.daysLeft), style = QhTheme.type.callout, color = colors.inkSecondary)
                Spacer(Modifier.height(QhSpacing.x3))
                Text(khatmCopy.juzTitle(ui.juz), style = QhTheme.type.title2, color = colors.ink)
                Spacer(Modifier.height(QhSpacing.x3))
                Row(horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2), modifier = Modifier.fillMaxWidth()) {
                    QhButton(
                        text = khatmCopy.listenJuz,
                        onClick = tracked("ramadan_hub_screen_listen_juz") { khatm.listenJuz(ui.juz) },
                        modifier = Modifier.weight(1f),
                        size = QhButtonSize.M,
                        icon = Icons.Rounded.Headphones,
                    )
                    QhButton(
                        text = khatmCopy.readJuz,
                        onClick = tracked("ramadan_hub_screen_open_mushaf") { onOpenMushaf(RamadanCalendar.firstPageOfJuz(ui.juz)) },
                        modifier = Modifier.weight(1f),
                        variant = QhButtonVariant.Tonal,
                        size = QhButtonSize.M,
                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                    )
                }
            }
        }
        if (ui.phase == RamadanPhase.DURING || ui.phase == RamadanPhase.BEFORE) {
            val state = ui.khatm
            QhCard(Modifier.fillMaxWidth().staggeredEnter(1, stagger), onClick = if (state != null) tracked("ramadan_khatm_card_open", onOpenKhatm) else null) {
                Text(khatmCopy.title, style = QhTheme.type.title2, color = colors.ink)
                Spacer(Modifier.height(QhSpacing.x2))
                if (state != null) {
                    Text(
                        khatmCopy.progress(KhatmMath.pagesRead(state), state.plan.totalPages),
                        style = QhTheme.type.callout,
                        color = colors.inkSecondary,
                    )
                    Spacer(Modifier.height(QhSpacing.x2))
                    QhLinearProgress(progress = KhatmMath.fraction(state))
                } else {
                    QhButton(text = copy.monthPlan, onClick = tracked("ramadan_hub_screen_create_month_plan", khatm::createMonthPlan), modifier = Modifier.fillMaxWidth(), size = QhButtonSize.M)
                    Spacer(Modifier.height(QhSpacing.x1))
                    Text(khatmCopy.monthPlanHint, style = QhTheme.type.callout, color = colors.inkSecondary)
                }
            }
        }
        // Taraweeh with me while it is the season (Shaaban, Ramadan, Eid).
        if (tarawihOpen) {
            EntryRow(copy.tarawihTitle, copy.tarawihRowSubtitle, tracked("ramadan_tarawih", onOpenTarawih), Modifier.staggeredEnter(2, stagger))
        }
        // The three sections stay reachable all year: out of the month each opens with a clear state of its own.
        EntryRow(copy.nightsRow, copy.nightsRowBody, tracked("ramadan_nights", onOpenNights), Modifier.staggeredEnter(3, stagger))
        EntryRow(copy.prayersRow, copy.prayersRowBody, tracked("ramadan_khatm_by_prayers", onOpenPrayers), Modifier.staggeredEnter(4, stagger))
        if (ui.summaryReady) {
            EntryRow(copy.summaryRow, copy.summaryRowBody, tracked("ramadan_summary", onOpenSummary), Modifier.staggeredEnter(5, stagger))
        }
    }
}

/** "Ramadan in N days" (or that it is not the month), what the screen will be, and what can be prepared now. */
@Composable
private fun OffSeasonState(headline: String, body: String, prepare: String?) {
    val colors = QhTheme.colors
    QhCard(Modifier.fillMaxWidth(), style = QhCardStyle.Hero, contentPadding = androidx.compose.foundation.layout.PaddingValues(QhSpacing.cardLarge)) {
        Text(headline, style = QhTheme.type.title1, color = colors.ink)
        Spacer(Modifier.height(QhSpacing.x1))
        Text(body, style = QhTheme.type.callout, color = colors.inkSecondary)
        if (prepare != null) {
            Spacer(Modifier.height(QhSpacing.x1))
            Text(prepare, style = QhTheme.type.callout, color = colors.inkSecondary)
        }
    }
}

@Composable
private fun EntryRow(title: String, body: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = QhTheme.colors
    QhCard(modifier.fillMaxWidth(), onClick = onClick) {
        Text(title, style = QhTheme.type.title2, color = colors.ink)
        Spacer(Modifier.height(QhSpacing.x1))
        Text(body, style = QhTheme.type.callout, color = colors.inkSecondary)
    }
}

/** The surah names of the language of the app, empty until they are read. */
@Composable
private fun rememberSurahNames(): (Int) -> String {
    val language = LocalAppLanguage.current
    val source = koinInject<SeasonSurahNames>()
    val names by produceState(initialValue = emptyList<String>(), language) { value = source.list(language) }
    return { surah -> names.getOrNull(surah - 1) ?: "№ $surah" }
}

/** The last ten nights (`Dest.RamadanNights`): a reading and two prayers from the Quran for each night, opened in the reader. */
@Composable
fun RamadanNightsScreen(onBack: () -> Unit, onOpenReader: (Dest.Reader) -> Unit) {
    val viewModel = koinViewModel<RamadanViewModel>()
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val copy = rememberSeasonUiCopy()
    val back = rememberKhatmCopy().back
    val name = rememberSurahNames()
    AboutScaffold(title = copy.nightsTitle, backLabel = back, onBack = onBack) { stagger ->
        if (!ui.loaded) return@AboutScaffold
        FeatureLead(FeatureId.TEN_NIGHTS, Modifier.staggeredEnter(0, stagger))
        // Out of Ramadan: how long to wait, and what can be prepared now.
        if (ui.phase != RamadanPhase.DURING || ui.nights.isEmpty()) {
            OffSeasonState(
                headline = copy.offSeasonHeadline(ui.phase, ui.daysUntil),
                body = copy.nightsOff,
                prepare = if (ui.phase == RamadanPhase.BEFORE) copy.hubPrepare else null,
            )
            return@AboutScaffold
        }
        ui.nights.forEachIndexed { index, night ->
            NightCard(
                night = night,
                copy = copy,
                name = name,
                onOpen = { item -> onOpenReader(Dest.Reader(surah = item.surah, ayah = item.startAyah, origin = "nights")) },
                onToggle = { viewModel.toggleNight(night.night) },
                modifier = Modifier.staggeredEnter(minOf(index, 6), stagger),
            )
        }
    }
}

@Composable
private fun NightCard(
    night: NightUi,
    copy: SeasonUiCopy,
    name: (Int) -> String,
    onOpen: (NightItem) -> Unit,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = QhTheme.colors
    QhCard(modifier.fillMaxWidth(), style = if (night.tonight) QhCardStyle.Hero else QhCardStyle.Standard) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(copy.nightLabel(night.night), style = QhTheme.type.title2, color = colors.ink, modifier = Modifier.weight(1f))
            if (night.tonight) Text(copy.tonight, style = QhTheme.type.overline, color = colors.primary)
            else if (night.pack.isOdd) Text(copy.oddNight, style = QhTheme.type.overline, color = colors.gold)
        }
        night.pack.items.forEach { item ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = QhSpacing.minTouch)
                    .pressable(onClick = tracked("night_card_open") { onOpen(item) }, shape = QhTheme.shapes.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3),
            ) {
                Text(
                    text = if (item.kind == NightItemKind.READ) copy.kindRead else copy.kindDua,
                    style = QhTheme.type.overline,
                    color = colors.inkSecondary,
                    modifier = Modifier.weight(0.45f),
                )
                Text(
                    text = passageRangeLabel(name(item.surah), item.startAyah, item.endAyah),
                    style = QhTheme.type.body,
                    color = colors.ink,
                    modifier = Modifier.weight(0.55f),
                )
            }
        }
        Spacer(Modifier.height(QhSpacing.x2))
        QhButton(
            text = if (night.done) copy.markDoneUndo else copy.markDone,
            onClick = tracked("night_card_toggle", onToggle),
            modifier = Modifier.fillMaxWidth(),
            variant = if (night.done) QhButtonVariant.Tonal else QhButtonVariant.Ghost,
            size = QhButtonSize.M,
            icon = Icons.Rounded.Check,
        )
    }
}

/** The khatm by prayers (`Dest.KhatmByPrayers`): the pages after each prayer, spread over the days left of Ramadan. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KhatmByPrayersScreen(onBack: () -> Unit, onOpenMushaf: (page: Int) -> Unit) {
    val viewModel = koinViewModel<RamadanViewModel>()
    val khatm = koinViewModel<KhatmViewModel>()
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val copy = rememberSeasonUiCopy()
    val khatmCopy = rememberKhatmCopy()
    val language = LocalAppLanguage.current
    val colors = QhTheme.colors
    var pickingCity by rememberSaveable { mutableStateOf(false) }

    AboutScaffold(title = copy.prayersTitle, backLabel = khatmCopy.back, onBack = onBack) { stagger ->
        if (!ui.loaded) return@AboutScaffold
        // The first screen depends on the prayer times and a city, so the intro opens by itself the first time.
        FeatureLead(FeatureId.KHATM_PRAYERS, Modifier.staggeredEnter(0, stagger))
        val inMonth = ui.phase == RamadanPhase.DURING
        if (!inMonth) {
            OffSeasonState(
                headline = copy.offSeasonHeadline(ui.phase, ui.daysUntil),
                body = copy.prayersOff,
                prepare = if (ui.phase == RamadanPhase.BEFORE) copy.prayersPrepare else null,
            )
        }
        QhCard(Modifier.fillMaxWidth().staggeredEnter(0, stagger)) {
            Text(copy.cityTitle, style = QhTheme.type.overline, color = colors.inkSecondary)
            Spacer(Modifier.height(QhSpacing.x1))
            QhButton(
                text = ui.city?.name(language) ?: copy.chooseCity,
                onClick = tracked("khatm_by_prayers_screen_picking_city") { pickingCity = true },
                modifier = Modifier.fillMaxWidth(),
                variant = QhButtonVariant.Tonal,
                size = QhButtonSize.M,
            )
            Spacer(Modifier.height(QhSpacing.x1))
            Text(copy.cityHint, style = QhTheme.type.callout, color = colors.inkSecondary)
        }
        QhSectionHeader(copy.prayersChoose)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2), verticalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
            KhatmByPrayersPlanner.FIVE_PRAYERS.forEach { prayer ->
                val selected = prayer in ui.prayers
                QhChip(
                    label = copy.prayerName(prayer),
                    selected = selected,
                    onClick = tracked("khatm_by_prayers_screen_next") {
                        val next = if (selected) ui.prayers - prayer else ui.prayers + prayer
                        viewModel.setPrayers(next)
                    },
                )
            }
        }
        val plan = ui.prayersPlan
        when {
            !inMonth -> Unit
            ui.city == null -> Text(copy.pickCityFirst, style = QhTheme.type.body, color = colors.inkSecondary)
            plan == null -> Text(copy.allRead, style = QhTheme.type.title2, color = colors.ink)
            else -> {
                QhCard(Modifier.fillMaxWidth().staggeredEnter(1, stagger), style = QhCardStyle.Hero) {
                    Text(copy.pagesLeft(plan.pagesLeft, plan.daysLeft), style = QhTheme.type.title2, color = colors.ink)
                    Text(copy.perPrayer(plan.pagesPerSlot), style = QhTheme.type.callout, color = colors.inkSecondary)
                }
                QhSectionHeader(if (plan.isTomorrow) copy.tomorrowTitle else copy.todayTitle)
                plan.slots.forEachIndexed { index, slot ->
                    SlotRow(
                        slot = slot,
                        copy = copy,
                        khatmPages = khatmCopy.pages(slot.startPage, slot.endPage),
                        highlighted = index == 0,
                        canMark = ui.khatm != null,
                        onRead = { onOpenMushaf(slot.startPage) },
                        onMark = { khatm.markUpTo(slot.endPage) },
                    )
                }
                if (ui.khatm == null) {
                    Text(copy.needKhatm, style = QhTheme.type.callout, color = colors.inkSecondary)
                    QhButton(text = copy.monthPlan, onClick = tracked("khatm_by_prayers_screen_create_month_plan", khatm::createMonthPlan), modifier = Modifier.fillMaxWidth(), size = QhButtonSize.M)
                }
            }
        }
    }

    if (pickingCity) {
        AlertDialog(
            onDismissRequest = trackedDismiss("ramadan_city_dialog", { pickingCity = false }),
            containerColor = colors.surface,
            title = { Text(copy.cityTitle, style = QhTheme.type.title1, color = colors.ink) },
            text = {
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(PrayerCities.all, key = { it.id }) { city ->
                        Text(
                            text = city.name(language),
                            style = QhTheme.type.body,
                            color = if (city.id == ui.city?.id) colors.primary else colors.ink,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = QhSpacing.minTouch)
                                .pressable(onClick = tracked("khatm_by_prayers_screen_set_city") {
                                    viewModel.setCity(city.id)
                                    pickingCity = false
                                }, shape = QhTheme.shapes.md)
                                .padding(horizontal = QhSpacing.x2, vertical = QhSpacing.x3),
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = { QhDialogButton(text = khatmCopy.cancel, color = colors.inkSecondary, onClick = tracked("khatm_by_prayers_screen_picking_city_2") { pickingCity = false }) },
        )
    }
}

@Composable
private fun SlotRow(
    slot: PrayerSlotUi,
    copy: SeasonUiCopy,
    khatmPages: String,
    highlighted: Boolean,
    canMark: Boolean,
    onRead: () -> Unit,
    onMark: () -> Unit,
) {
    val colors = QhTheme.colors
    QhCard(Modifier.fillMaxWidth(), onClick = tracked("slot_row_read", onRead), style = if (highlighted) QhCardStyle.Hero else QhCardStyle.Standard) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(copy.prayerName(slot.prayer), style = QhTheme.type.title2, color = colors.ink)
                Text(formatMinute(slot.minuteOfDay), style = QhTheme.type.callout, color = colors.inkSecondary)
            }
            Text(khatmPages, style = QhTheme.type.body, color = colors.ink)
        }
        if (highlighted && canMark) {
            Spacer(Modifier.height(QhSpacing.x2))
            QhButton(
                text = copy.slotDone,
                onClick = tracked("slot_row_mark", onMark),
                modifier = Modifier.fillMaxWidth(),
                variant = QhButtonVariant.Tonal,
                size = QhButtonSize.M,
                icon = Icons.Rounded.Check,
            )
        }
    }
}

/** "Ramadan in review" (`Dest.RamadanSummary`): what was read and learned in the month, with a text to share. */
@Composable
fun RamadanSummaryScreen(onBack: () -> Unit) {
    val viewModel = koinViewModel<RamadanViewModel>()
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val copy = rememberSeasonUiCopy()
    val back = rememberKhatmCopy().back
    val context = LocalContext.current
    val colors = QhTheme.colors
    AboutScaffold(title = copy.summaryTitle, backLabel = back, onBack = onBack) { stagger ->
        if (!ui.loaded) return@AboutScaffold
        FeatureLead(FeatureId.RAMADAN_SUMMARY, Modifier.staggeredEnter(0, stagger))
        val summary = ui.summary
        val worthy = summary != null && !summary.isEmpty
        androidx.compose.runtime.LaunchedEffect(worthy) {
            if (worthy) {
                kotlinx.coroutines.delay(2_000)
                tj.app.quran_todo.ui.store.InAppReview.onMoment(context, tj.app.quran_todo.ui.store.ReviewMoment.RAMADAN_SUMMARY)
            }
        }
        if (summary == null || summary.isEmpty) {
            // Before the month there is nothing yet; in the month the summary comes near its end; after it, no marks were made.
            val line = when (ui.phase) {
                RamadanPhase.OUTSIDE, RamadanPhase.BEFORE -> copy.summaryWait
                RamadanPhase.DURING -> copy.summaryEmpty
                RamadanPhase.AFTER -> copy.summaryNone
            }
            Text(line, style = QhTheme.type.body, color = colors.inkSecondary)
            return@AboutScaffold
        }
        QhCard(Modifier.fillMaxWidth().staggeredEnter(0, stagger), style = QhCardStyle.Hero) {
            if (summary.khatmComplete) {
                Text(copy.khatmDone, style = QhTheme.type.title1, color = colors.primary)
                Spacer(Modifier.height(QhSpacing.x2))
            }
            SummaryLine(copy.rowPages, summary.pagesRead)
            SummaryLine(copy.rowReadDays, summary.readDays)
            SummaryLine(copy.rowLessonDays, summary.lessonDays)
            SummaryLine(copy.rowAyahs, summary.newAyahs)
        }
        QhCard(Modifier.fillMaxWidth().staggeredEnter(1, stagger)) {
            QhSwitchRow(title = copy.captionToggle, checked = ui.captionOn, onCheckedChange = trackedValue("ramadan_summary_screen_set_summary_caption", viewModel::setSummaryCaption))
        }
        QhButton(
            text = copy.share,
            onClick = tracked("ramadan_summary_screen_send") {
                val send = Intent(Intent.ACTION_SEND)
                    .setType("text/plain")
                    .putExtra(Intent.EXTRA_TEXT, copy.shareText(summary, ui.captionOn))
                context.startActivity(Intent.createChooser(send, copy.share).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            },
            modifier = Modifier.fillMaxWidth().staggeredEnter(2, stagger),
            size = QhButtonSize.M,
            icon = Icons.Rounded.Share,
        )
    }
}

@Composable
private fun SummaryLine(label: String, value: Int) {
    if (value <= 0) return
    val colors = QhTheme.colors
    Row(Modifier.fillMaxWidth().padding(vertical = QhSpacing.x1), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = QhTheme.type.body, color = colors.inkSecondary, modifier = Modifier.weight(1f))
        Text(value.toString(), style = QhTheme.type.title2, color = colors.ink)
    }
}
