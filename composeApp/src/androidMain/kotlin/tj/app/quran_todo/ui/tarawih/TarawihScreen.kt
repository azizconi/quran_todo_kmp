package tj.app.quran_todo.ui.tarawih

import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.season.RamadanPhase
import tj.app.quran_todo.season.RamadanUi
import tj.app.quran_todo.season.RamadanViewModel
import tj.app.quran_todo.season.SeasonSurahNames
import tj.app.quran_todo.ui.about.AboutScaffold
import tj.app.quran_todo.ui.common.JuzIndex
import tj.app.quran_todo.ui.components.LocalToaster
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.components.QhCard
import tj.app.quran_todo.ui.components.QhSectionHeader
import tj.app.quran_todo.ui.components.ToastKind
import tj.app.quran_todo.ui.features.FeatureId
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.haptics.LocalHaptics
import tj.app.quran_todo.ui.i18n.SeasonUiCopy
import tj.app.quran_todo.ui.i18n.rememberGoToCopy
import tj.app.quran_todo.ui.i18n.rememberKhatmCopy
import tj.app.quran_todo.ui.i18n.rememberSeasonUiCopy
import tj.app.quran_todo.ui.khatm.KhatmEvent
import tj.app.quran_todo.ui.khatm.KhatmViewModel
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.orSnap
import tj.app.quran_todo.ui.motion.staggeredEnter
import tj.app.quran_todo.ui.reader.components.GoToSheet
import tj.app.quran_todo.ui.reader.components.GoToSurah
import tj.app.quran_todo.ui.season.FeatureLead
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme
import tj.app.quran_todo.ui.undo.UndoBar
import tj.app.quran_todo.ui.undo.UndoKind
import tj.app.quran_todo.ui.undo.rememberUndoHandle
import java.util.Calendar

private enum class Picking { From, To }

/**
 * "Taraweeh with me" (`Dest.Tarawih`, iOS `TarawihScreen`): mark by hand what the imam read tonight (from an ayah to an ayah), the nights
 * add up, and a night can be added to the khatm over the mushaf. The «listen to the imam» beta is iOS only. Deep link: `quranhifz://tarawih`.
 */
@Composable
fun TarawihScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val store = remember { TarawihStore.of(context) }
    val nights by store.nights.collectAsStateWithLifecycle()
    val khatmViewModel = koinViewModel<KhatmViewModel>()
    val khatm by khatmViewModel.ui.collectAsStateWithLifecycle()
    val ramadanViewModel = koinViewModel<RamadanViewModel>()
    val ramadan by ramadanViewModel.ui.collectAsStateWithLifecycle()
    val uiPrefs = koinInject<UiPrefs>()
    val language = LocalAppLanguage.current
    val copy = rememberSeasonUiCopy()
    val khatmCopy = rememberKhatmCopy()
    val toaster = LocalToaster.current
    val haptics = LocalHaptics.current
    val reduced = LocalReducedMotion.current

    val surahNames = koinInject<SeasonSurahNames>()
    val names by produceState(initialValue = emptyList<String>(), language) { value = surahNames.list(language) }
    fun nameOf(surah: Int): String = names.getOrNull(surah - 1) ?: "№ $surah"

    var fromSurah by rememberSaveable { mutableIntStateOf(1) }
    var fromAyah by rememberSaveable { mutableIntStateOf(1) }
    var toSurah by rememberSaveable { mutableIntStateOf(1) }
    var toAyah by rememberSaveable { mutableIntStateOf(1) }
    var picking by rememberSaveable { mutableStateOf<Picking?>(null) }
    // The range was set from the log, the night of Ramadan or by hand, so a late load does not move it again.
    var presetDone by rememberSaveable { mutableStateOf(false) }

    fun setFrom(surah: Int, ayah: Int) { fromSurah = surah; fromAyah = ayah }
    fun setTo(surah: Int, ayah: Int) { toSurah = surah; toAyah = ayah }

    // The night starts where the last one ended; otherwise, in Ramadan, it is the juz of tonight; otherwise where the person last read.
    // Called again once the Ramadan state has loaded.
    fun preset() {
        if (presetDone) return
        store.continuation?.let { (surah, ayah) ->
            setFrom(surah, ayah)
            val end = endOfJuzStartingAt(surah, ayah)
            setTo(end?.first ?: surah, end?.second ?: ayah)
            presetDone = true
            return
        }
        if (ramadan.loaded) {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val juz = juzOfTonight(ramadan, hour)
            if (juz != null) {
                val range = JuzIndex.range(juz)
                setFrom(range.startSurah, range.startAyah)
                setTo(range.endSurah, range.endAyah)
                presetDone = true
                return
            }
        }
        val last = uiPrefs.lastReadPosition.value
        if (last != null && last.surah >= 1) setFrom(last.surah, last.ayahInSurah ?: 1)
        setTo(fromSurah, fromAyah)
        if (ramadan.loaded) presetDone = true
    }
    LaunchedEffect(ramadan.loaded) { preset() }

    // "Undo" writes the night back (movement no. 29).
    val undo = rememberUndoHandle<TarawihNight>(UndoKind.TARAWIH_NIGHT, onRestore = { store.restore(it) })

    LaunchedEffect(khatmViewModel, khatmCopy) {
        khatmViewModel.eventFlow.collect { event ->
            if (event == KhatmEvent.Marked) toaster.show(khatmCopy.markedToast, ToastKind.Success)
            if (event == KhatmEvent.Failed) toaster.show(khatmCopy.failed, ToastKind.Error)
        }
    }

    val pages = maxOf(1, TarawihPlaces.page(toSurah, toAyah) - TarawihPlaces.page(fromSurah, fromAyah) + 1)
    val hasPlan = khatm.state != null

    Box(Modifier.fillMaxWidth()) {
        AboutScaffold(title = copy.tarawihTitle, backLabel = khatmCopy.back, onBack = onBack) { stagger ->
            FeatureLead(FeatureId.TARAWIH, Modifier.staggeredEnter(0, stagger))

            Column(Modifier.staggeredEnter(0, stagger), verticalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
                QhSectionHeader(copy.tarawihManualTitle)
                PlaceRow(copy.tarawihFrom, "${nameOf(fromSurah)} · $fromAyah", tracked("tarawih_pick_from") { picking = Picking.From })
                PlaceRow(copy.tarawihTo, "${nameOf(toSurah)} · $toAyah", tracked("tarawih_pick_to") { picking = Picking.To })
                Text(
                    copy.tarawihSummary(TarawihPlaces.range(fromSurah, fromAyah, toSurah, toAyah), pages),
                    style = QhTheme.type.callout,
                    color = QhTheme.colors.inkSecondary,
                )
                QhButton(
                    text = copy.tarawihSave,
                    onClick = tracked("preset_day") {
                        val day = if (khatm.today > 0) khatm.today else (System.currentTimeMillis() / 86_400_000L).toInt()
                        store.save(day, fromSurah, fromAyah, toSurah, toAyah)
                        haptics.perform(HapticKind.Success)
                        toaster.show(copy.tarawihSavedToast, ToastKind.Success)
                        // The next night starts where this one ended.
                        store.continuation?.let { (surah, ayah) ->
                            setFrom(surah, ayah)
                            val end = endOfJuzStartingAt(surah, ayah)
                            setTo(end?.first ?: surah, end?.second ?: ayah)
                        }
                        presetDone = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    size = QhButtonSize.L,
                    icon = Icons.Rounded.Check,
                )
                Text(copy.tarawihFeedsKhatm, style = QhTheme.type.label, color = QhTheme.colors.inkSecondary)
            }

            Column(Modifier.staggeredEnter(1, stagger), verticalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
                QhSectionHeader(copy.tarawihNights)
                if (nights.isEmpty()) {
                    // The empty state teaches: what to do after the prayer, and the button above does it.
                    Text(copy.tarawihNoNights, style = QhTheme.type.callout, color = QhTheme.colors.inkSecondary)
                } else {
                    Column(
                        Modifier.animateContentSize(QhMotion.snappy<IntSize>().orSnap()),
                        verticalArrangement = Arrangement.spacedBy(QhSpacing.x3),
                    ) {
                        nights.forEachIndexed { index, night ->
                            androidx.compose.runtime.key(night.day) {
                                val visible = remember { MutableTransitionState(false).apply { targetState = true } }
                                AnimatedVisibility(
                                    visibleState = visible,
                                    enter = if (reduced) fadeIn(QhMotion.enter())
                                    else fadeIn(QhMotion.enter()) + slideInHorizontally(QhMotion.snappy<IntOffset>()) { it / 4 },
                                ) {
                                    NightCard(
                                        copy = copy,
                                        night = night,
                                        number = nights.size - index,
                                        hasPlan = hasPlan,
                                        onMarkKhatm = { khatmViewModel.markUpTo(night.lastPage) },
                                        onDelete = {
                                            haptics.perform(HapticKind.Tick)
                                            store.delete(night.day)
                                            undo.offer(night)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        UndoBar(
            handle = undo,
            kind = UndoKind.TARAWIH_NIGHT,
            modifier = Modifier.align(Alignment.BottomCenter),
            itemName = { it.range },
        )
    }

    val which = picking
    if (which != null) {
        val goToCopy = rememberGoToCopy()
        val surahs = remember(names) { (1..114).map { GoToSurah(number = it, name = names.getOrNull(it - 1) ?: "№ $it") } }
        GoToSheet(
            surahs = surahs,
            currentSurah = if (which == Picking.From) fromSurah else toSurah,
            copy = goToCopy,
            onGoTo = { target ->
                if (which == Picking.From) {
                    setFrom(target.surah, target.ayah)
                    if ((toSurah to toAyah) < (fromSurah to fromAyah)) setTo(target.surah, target.ayah)
                } else {
                    if ((target.surah to target.ayah) < (fromSurah to fromAyah)) setTo(fromSurah, fromAyah) else setTo(target.surah, target.ayah)
                }
                presetDone = true
            },
            onDismiss = { picking = null },
        )
    }
}

private operator fun Pair<Int, Int>.compareTo(other: Pair<Int, Int>): Int =
    if (first != other.first) first.compareTo(other.first) else second.compareTo(other.second)

/** One juz a night: the first tarawih is on the eve of 1 Ramadan (juz 1), so from midday of day N it is night N + 1. Null outside Ramadan and after the 30th night. */
internal fun juzOfTonight(ui: RamadanUi, hour: Int): Int? = when (ui.phase) {
    RamadanPhase.BEFORE -> if (ui.daysUntil == 1 && hour >= 12) 1 else null
    RamadanPhase.DURING -> (ui.day + if (hour >= 12) 1 else 0).takeIf { it <= 30 }
    else -> null
}

/** The last ayah of the juz when ([surah], [ayah]) is the first ayah of a juz (a night that ended on a juz boundary goes on with the next). */
internal fun endOfJuzStartingAt(surah: Int, ayah: Int): Pair<Int, Int>? {
    val range = JuzIndex.range(JuzIndex.juzOf(surah, ayah))
    return if (range.startSurah == surah && range.startAyah == ayah) range.endSurah to range.endAyah else null
}

@Composable
private fun PlaceRow(label: String, value: String, onClick: () -> Unit) {
    val colors = QhTheme.colors
    QhCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = QhTheme.type.callout, color = colors.inkSecondary)
            Text(
                value,
                style = QhTheme.type.title2,
                color = colors.ink,
                modifier = Modifier.weight(1f),
                textAlign = androidx.compose.ui.text.style.TextAlign.End,
            )
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.inkTertiary, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
private fun NightCard(
    copy: SeasonUiCopy,
    night: TarawihNight,
    number: Int,
    hasPlan: Boolean,
    onMarkKhatm: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = QhTheme.colors
    QhCard(Modifier.fillMaxWidth()) {
        Text(copy.tarawihNight(number), style = QhTheme.type.title2, color = colors.ink)
        Text(copy.tarawihSummary(night.range, night.pages), style = QhTheme.type.callout, color = colors.inkSecondary)
        if (!hasPlan) {
            Spacer(Modifier.height(QhSpacing.x1))
            Text(copy.tarawihNoKhatm, style = QhTheme.type.label, color = colors.inkSecondary)
        }
        Spacer(Modifier.height(QhSpacing.x2))
        Row(horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2), modifier = Modifier.fillMaxWidth()) {
            if (hasPlan) {
                QhButton(
                    text = copy.tarawihMarkKhatm,
                    onClick = tracked("night_card_mark_khatm", onMarkKhatm),
                    modifier = Modifier.weight(1f),
                    variant = QhButtonVariant.Tonal,
                    size = QhButtonSize.M,
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    maxLines = 2,
                )
            }
            QhButton(
                text = copy.tarawihDelete,
                onClick = tracked("night_card_delete", onDelete),
                modifier = Modifier.weight(1f),
                variant = QhButtonVariant.Ghost,
                size = QhButtonSize.M,
                icon = Icons.Rounded.DeleteOutline,
                maxLines = 2,
            )
        }
    }
}
