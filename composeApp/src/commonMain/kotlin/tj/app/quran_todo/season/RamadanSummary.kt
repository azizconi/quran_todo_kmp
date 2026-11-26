package tj.app.quran_todo.season

import tj.app.quran_todo.hifz.model.ReviewKind
import tj.app.quran_todo.hifz.model.ReviewLogEntry
import tj.app.quran_todo.khatm.KhatmMath
import tj.app.quran_todo.khatm.KhatmState

/** "Итоги Рамадана": what the person did in the month. No comparison with anybody, no points. */
data class RamadanSummary(
    /** Pages read by the khatm plan that was made for the month (0 when there was none). */
    val pagesRead: Int,
    val khatmComplete: Boolean,
    /** The days of the month with a portion of the khatm marked. */
    val readDays: Int,
    /** The days of the month with a lesson or a repetition. */
    val lessonDays: Int,
    /** Ayahs learned for the first time in the month. */
    val newAyahs: Int,
) {
    /** True when there is nothing to show yet. */
    val isEmpty: Boolean get() = pagesRead == 0 && readDays == 0 && lessonDays == 0 && newAyahs == 0
}

object RamadanSummaries {
    /** A plan that began up to this many days before Ramadan still counts as the plan of the month. */
    const val PLAN_LEAD_DAYS = 7

    fun build(span: RamadanSpan, khatm: KhatmState?, log: List<ReviewLogEntry>): RamadanSummary {
        val inMonth = log.filter { it.epochDay in span.firstEpochDay..span.lastEpochDay && it.kind.countsAsStudy }
        val plan = khatm?.takeIf {
            it.plan.startEpochDay >= span.firstEpochDay - PLAN_LEAD_DAYS && it.plan.startEpochDay <= span.lastEpochDay
        }
        val pages = plan?.let { KhatmMath.pagesRead(it) } ?: 0
        return RamadanSummary(
            pagesRead = pages,
            khatmComplete = plan != null && pages >= plan.plan.totalPages,
            readDays = plan?.progress?.readDays?.count { it in span.firstEpochDay..span.lastEpochDay } ?: 0,
            lessonDays = inMonth.map { it.epochDay }.toSet().size,
            newAyahs = inMonth.filter { it.kind == ReviewKind.NEW }.sumOf { it.endAyah - it.startAyah + 1 },
        )
    }
}
