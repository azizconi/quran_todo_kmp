package tj.app.quran_todo.hifz.known

import tj.app.quran_todo.hifz.model.Passage
import tj.app.quran_todo.hifz.schedule.PassageOps
import tj.app.quran_todo.hifz.schedule.TextMetrics

/**
 * What [KnownOps.apply] made: the whole new list of passages, the ones that are new (id 0, in mushaf order) and how many ayahs they
 * cover. [changedSurahs] are the surahs that got a new passage.
 */
class KnownApplied(
    val passages: List<Passage>,
    val added: List<Passage>,
) {
    val addedAyahs: Int get() = added.sumOf { it.ayahCount }
    val changedSurahs: Set<Int> get() = added.mapTo(LinkedHashSet()) { it.surah }
}

/**
 * The snapshot that takes a bulk "I know it" back ([tj.app.quran_todo.hifz.HifzRepository.restore]): the passages of every surah
 * that got new passages, as they were before (with their ids and difficult ayahs), plus the length of the circle if the same call
 * changed it. Restoring puts those surahs back EXACTLY as the snapshot says: whatever happened to them after the mark (a repetition
 * in the 10 seconds of "Undo") is gone with it.
 *
 * [addedAyahs] is the number the bar says ("Marked 712 ayahs").
 */
data class KnownUndo(
    val addedAyahs: Int,
    /** The surahs whose passages are in [passages] (and are replaced by them on restore). */
    val surahs: List<Int>,
    val passages: List<Passage>,
    /** The call changed the circle length ([circleBefore] is what it was; null = there was none: no plan, no stored value). */
    val circleChanged: Boolean,
    val circleBefore: Int?,
) {
    /** Nothing was marked (everything was known already): there is nothing to undo, a screen shows no bar. */
    val isEmpty: Boolean get() = addedAyahs == 0 && !circleChanged
}

/** The pure part of the bulk "I know it": no storage, so it is tested on plain lists. */
object KnownOps {
    /**
     * Marks [spans] as known. Only the ayahs that no passage covers get new passages (cut by mushaf page); a covered ayah keeps its
     * passage, stage and schedule, whether it is on the ladder or already OLD, so marking the same thing twice changes nothing.
     * - [KnownStrength.SOLID]: new passages are OLD (the manzil circle).
     * - [KnownStrength.SHAKY]: new passages are R14 with the due days spread over the first [circleDays] days
     *   ([PassageOps.spreadDue]).
     */
    fun apply(
        passages: List<Passage>,
        spans: List<AyahSpan>,
        strength: KnownStrength,
        circleDays: Int,
        today: Int,
        metrics: TextMetrics,
    ): KnownApplied {
        var list = passages
        for (span in KnownSpans.normalize(spans)) {
            list = when (strength) {
                KnownStrength.SOLID -> PassageOps.markKnown(list, span.surah, span.startAyah, span.endAyah, today, metrics)
                KnownStrength.SHAKY -> PassageOps.markShaky(list, span.surah, span.startAyah, span.endAyah, today, metrics)
            }
        }
        var added = list.subList(passages.size, list.size).toList()
        if (strength == KnownStrength.SHAKY && added.isNotEmpty()) {
            added = PassageOps.spreadDue(added, today, circleDays, metrics)
            list = passages + added
        }
        return KnownApplied(list, added)
    }

    /** The snapshot of [before] for the surahs of [applied] (see [KnownUndo]). */
    fun snapshot(
        before: List<Passage>,
        applied: KnownApplied,
        circleChanged: Boolean,
        circleBefore: Int?,
    ): KnownUndo {
        val surahs = applied.changedSurahs.sorted()
        return KnownUndo(
            addedAyahs = applied.addedAyahs,
            surahs = surahs,
            passages = before.filter { it.surah in surahs }.sortedWith(compareBy({ it.surah }, { it.startAyah })),
            circleChanged = circleChanged,
            circleBefore = circleBefore,
        )
    }

    /** The passages after a restore: the surahs of [undo] are exactly as in the snapshot, the others stay as they are in [current]. */
    fun restore(current: List<Passage>, undo: KnownUndo): List<Passage> =
        current.filter { it.surah !in undo.surahs } + undo.passages
}
