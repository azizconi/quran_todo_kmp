package tj.app.quran_todo.ui.known

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import tj.app.quran_todo.common.analytics.AnalyticsBuckets
import tj.app.quran_todo.common.analytics.AnalyticsEvents
import tj.app.quran_todo.common.analytics.AnalyticsParams
import tj.app.quran_todo.common.analytics.AnalyticsValues
import tj.app.quran_todo.common.analytics.AppTelemetry
import tj.app.quran_todo.hifz.EpochDayTicker
import tj.app.quran_todo.hifz.HifzRepository
import tj.app.quran_todo.hifz.known.AyahSpan
import tj.app.quran_todo.hifz.known.KnownPreview
import tj.app.quran_todo.hifz.known.KnownQuick
import tj.app.quran_todo.hifz.known.KnownSelection
import tj.app.quran_todo.hifz.known.KnownSpans
import tj.app.quran_todo.hifz.known.KnownStrength
import tj.app.quran_todo.hifz.known.KnownUndo
import tj.app.quran_todo.ui.undo.PendingUndo
import tj.app.quran_todo.ui.undo.UndoState
import tj.app.quran_todo.ui.undo.windowFor

/**
 * What the bar "Marked 712 ayahs · Undo" holds: the snapshot and where the mark came from (for `known_undone.from`).
 * [ayahs] is `undo.addedAyahs`.
 */
data class KnownBar(val undo: KnownUndo, val from: String) {
    val ayahs: Int get() = undo.addedAyahs
}

/**
 * The one controller of the bulk "I know it", shared by Android and iOS (a Koin `single`): every screen that marks known ayahs
 * (the ayah sheet, the surah sheet, the juz sheet, the big sheet "What do you already know") calls it, and one bar of "Undo" shows
 * the last mark whichever screen it came from.
 *
 * Writing: [mark] / [markJuz] / [markSurahUpTo] (fire and forget, errors go to the telemetry) or the `suspend` [markNow]. After a
 * mark that added something, [bar] is `Pending` for 10 seconds (until the next action with a screen reader: [setScreenReaderOn]):
 * show `KnownCopy.marked(bar.ayahs)` and the button "Undo", which calls [undo]. Nothing is "committed" later: the data is written at
 * once, "Undo" is a restore of the snapshot.
 *
 * Android screens that prefer their own `rememberUndoHandle` can ignore [bar]: [markNow] returns the snapshot and [restoreNow] puts it back.
 */
class KnownController(
    private val hifz: HifzRepository,
    private val ticker: EpochDayTicker,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
    private val log: (String, Map<String, String>) -> Unit = { name, params -> AppTelemetry.logEvent(name, params) },
    private val clock: () -> Long = { 0L },
) {
    private val pending = PendingUndo<KnownBar>(scope, onCommit = {}, onRestore = { restoreSilently(it.undo) }, clock = clock)

    /** The bar of "Undo": `Idle` or `Pending(KnownBar)`. */
    val bar: StateFlow<UndoState<KnownBar>> get() = pending.state

    /** A screen reader (VoiceOver, TalkBack) is on: the bar stays until the next action instead of 10 seconds. */
    fun setScreenReaderOn(on: Boolean) {
        pending.windowMs = windowFor(on)
    }

    /** The bar goes away (the person swiped it, or left); the mark stays. */
    fun dismissBar() = pending.commitNow()

    // ---- reads ----

    /** The length of the circle in force (plan, else stored, else 7). */
    fun manzilDays(): Flow<Int> = hifz.manzilDays()

    /** The summary under the selection of the big sheet; [circleDays] is the circle the sheet shows (`manzilDays()` or the one the person picked). */
    fun preview(selection: KnownSelection, strength: KnownStrength, circleDays: Int): Flow<KnownPreview> =
        hifz.previewKnown(selection, strength, circleDays)

    /** The model of the juz sheet; changes while the person marks. */
    fun juzSheet(juz: Int): Flow<JuzSheetModel> =
        combine(hifz.coveredAyahs(), hifz.learnedAyahs()) { covered, learned -> JuzSheetModel.of(juz, covered, learned) }.distinctUntilChanged()

    // ---- the telemetry of the sheets ----

    /** `known_sheet_opened`: [from] is a `AnalyticsValues.KNOWN_FROM_*` word. */
    fun logSheetOpened(from: String) = log(AnalyticsEvents.KNOWN_SHEET_OPENED, mapOf(AnalyticsParams.FROM to from))

    // ---- writes ----

    /**
     * Marks [selection] (the big sheet) in one transaction and shows the bar. [circleDays] > 0 also sets the circle in the same
     * transaction (the person took the advice); 0 keeps the circle as it is. [mode] is a `AnalyticsValues.KNOWN_MODE_*` word.
     */
    fun mark(selection: KnownSelection, strength: KnownStrength, circleDays: Int, from: String, mode: String) {
        launchGuarded { markNow(selection.spans, strength, circleDays, from, mode) }
    }

    /** "I know the whole juz" (the juz sheet). */
    fun markJuz(juz: Int, from: String) {
        launchGuarded { markNow(KnownSpans.juz(juz), KnownStrength.SOLID, 0, from, AnalyticsValues.KNOWN_MODE_JUZ) }
    }

    /** "Only a part: up to ayah N" of a surah (the surah sheet); the same as 1..N of the ayah sheet. */
    fun markSurahUpTo(surah: Int, lastAyah: Int, from: String) {
        val spans = KnownSpans.surahUpTo(surah, lastAyah)
        launchGuarded { markNow(spans, KnownStrength.SOLID, 0, from, KnownQuick.modeOf(spans)) }
    }

    /**
     * "Not started" for a juz: takes the covered ayahs of the juz out of the passages, surah by surah (the screen has asked first when
     * [JuzSheetModel.needsConfirmationOnForget]). Not undoable: the bar of an earlier mark is closed.
     */
    fun forgetJuz(juz: Int) {
        pending.commitNow()
        launchGuarded {
            for (span in KnownSpans.juz(juz)) hifz.forget(span.surah, span.startAyah, span.endAyah)
        }
    }

    /**
     * The `suspend` core of [mark]: writes, logs `known_added`, and shows the bar when something was added. [circleDays] 0 = keep the
     * circle. Returns the snapshot (empty when everything was known already: nothing is logged and no bar is shown).
     */
    suspend fun markNow(spans: List<AyahSpan>, strength: KnownStrength, circleDays: Int, from: String, mode: String): KnownUndo {
        val today = ticker.day.value
        val undo = if (circleDays > 0) hifz.markKnownWithCircle(spans, strength, circleDays, today) else hifz.markKnown(spans, strength, today)
        val circle = if (circleDays > 0) circleDays else runCatching { hifz.manzilDays().first() }.getOrDefault(0)
        offer(undo, from, mode, strength, circle)
        return undo
    }

    /**
     * For a screen that wrote through [HifzRepository.markKnown] itself (the ayah sheet): shows the bar for [undo] and logs `known_added`.
     * An empty snapshot does nothing. [circleDays] is the circle in force, or 0 when unknown.
     */
    fun offer(undo: KnownUndo, from: String, mode: String, strength: KnownStrength, circleDays: Int) {
        if (undo.isEmpty) return
        log(
            AnalyticsEvents.KNOWN_ADDED,
            buildMap {
                put(AnalyticsParams.FROM, from)
                put(AnalyticsParams.MODE, mode)
                put(AnalyticsParams.STRENGTH, if (strength == KnownStrength.SHAKY) AnalyticsValues.KNOWN_STRENGTH_SHAKY else AnalyticsValues.KNOWN_STRENGTH_SOLID)
                put(AnalyticsParams.AYAHS_BUCKET, AnalyticsBuckets.knownAyahs(undo.addedAyahs))
                // Left out when the circle is not known (a screen that wrote by itself): "unknown" is not a value.
                if (circleDays > 0) put(AnalyticsParams.CIRCLE_DAYS, AnalyticsBuckets.circleDays(circleDays))
            },
        )
        pending.offer(KnownBar(undo, from))
    }

    /** "Undo" on the bar: puts the surahs back as they were, logs `known_undone`. Does nothing when no bar is waiting. */
    fun undo() {
        val waiting = (bar.value as? UndoState.Pending<KnownBar>)?.item ?: return
        log(AnalyticsEvents.KNOWN_UNDONE, mapOf(AnalyticsParams.FROM to waiting.from))
        pending.undo()
    }

    /** The restore without the bar, for a screen with its own undo handle. */
    suspend fun restoreNow(undo: KnownUndo) = hifz.restore(undo)

    private suspend fun restoreSilently(undo: KnownUndo) {
        try {
            hifz.restore(undo)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            AppTelemetry.logError(throwable = error, context = "known_restore_failed")
        }
    }

    private fun launchGuarded(block: suspend () -> Unit) {
        scope.launch {
            try {
                block()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                AppTelemetry.logError(throwable = error, context = "known_write_failed")
            }
        }
    }
}
