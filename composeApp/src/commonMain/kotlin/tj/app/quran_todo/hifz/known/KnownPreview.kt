package tj.app.quran_todo.hifz.known

import tj.app.quran_todo.hifz.model.AyahRange
import tj.app.quran_todo.hifz.model.HifzPlan
import tj.app.quran_todo.hifz.model.Passage
import tj.app.quran_todo.hifz.model.PassageStage
import tj.app.quran_todo.hifz.schedule.Coverage
import tj.app.quran_todo.hifz.schedule.HifzConstants
import tj.app.quran_todo.hifz.schedule.Manzil
import tj.app.quran_todo.hifz.schedule.NewPassagePlanner
import tj.app.quran_todo.hifz.schedule.TextMetrics

/** What a circle of [days] days costs a day after the mark: [pagesPerDay] mushaf pages of repetition (the old circle and the new "shaky" passages). */
data class KnownCircleLoad(val days: Int, val pagesPerDay: Int)

/**
 * The summary under the selection ("+712 ayahs · 26 pages · repetition 4 pages a day · new lesson: Al-Baqarah 142"), computed
 * without writing anything.
 */
data class KnownPreview(
    /** Ayahs in the selection. */
    val selectedAyahs: Int,
    /** Selected ayahs that no passage covers yet: what a mark would add. 0 = "Already marked" (the button is off). */
    val newAyahs: Int,
    /** Selected ayahs a passage covers already (on the ladder or old); they are not counted again and not touched. */
    val alreadyKnownAyahs: Int,
    /** Of those, the ayahs that are on the ladder now (R1..R30): they stay there ("12 ayahs are being learned: they go on as planned"). */
    val onLadderAyahs: Int,
    /** The mushaf pages the new ayahs lie on (a page is counted once). */
    val newPages: Int,
    /** The surahs that get new ayahs, in mushaf order. */
    val surahs: List<Int>,
    /** The first new lesson of the plan after the mark; null when there is no plan or the plan has nothing left. */
    val nextLesson: AyahRange?,
    /** True when [nextLesson] is not what the plan would teach now ("New lesson: ..." is shown only then). */
    val nextLessonChanged: Boolean,
    /** True when the plan exists and every ayah of its queue is covered after the mark ("Plan done"). */
    val planFinished: Boolean,
    /** The load for 7, 14 and 30 days of the circle, with the chosen strength. */
    val circles: List<KnownCircleLoad>,
    /** The load for [chosenDays], the circle that is set now. */
    val chosenLoad: KnownCircleLoad,
    /** The length of the circle that brings the daily old part nearest to `HifzConstants.OLD_TARGET_MINUTES` ([Manzil.suggestedDays]). */
    val suggestedDays: Int,
) {
    /** Something will be added: the button "Mark N ayahs" is on. */
    val canMark: Boolean get() = newAyahs > 0
}

/** [KnownPreview] as a pure function of the state of the passages. */
object KnownPreviews {
    val CIRCLE_CHOICES: List<Int> = listOf(7, 14, 30)

    /**
     * @param circleDays the length of the circle set now (`HifzPlan.manzilDays`, or the stored value when there is no plan, 7 if none).
     */
    fun compute(
        selection: KnownSelection,
        passages: List<Passage>,
        plan: HifzPlan?,
        strength: KnownStrength,
        circleDays: Int,
        metrics: TextMetrics,
    ): KnownPreview {
        val coverage = Coverage(passages, metrics)
        val onLadder = Coverage(passages.filter { it.stage != PassageStage.OLD }, metrics)
        var already = 0
        var ladder = 0
        for (span in selection.spans) {
            for (ayah in span.startAyah..span.endAyah) {
                if (coverage.isCovered(span.surah, ayah)) {
                    already++
                    if (onLadder.isCovered(span.surah, ayah)) ladder++
                }
            }
        }
        val applied = KnownOps.apply(passages, selection.spans, strength, circleDays, today = 0, metrics = metrics)
        val newPages = HashSet<Int>()
        for (passage in applied.added) Manzil.pagesOf(passage, metrics)?.let { newPages.addAll(it.toList()) }

        val before = plan?.let { NewPassagePlanner.next(it, coverage, metrics) }
        val after = plan?.let { NewPassagePlanner.next(it, Coverage(applied.passages, metrics), metrics) }

        fun load(days: Int): KnownCircleLoad = KnownCircleLoad(days, pagesPerDay(applied, strength, days, metrics))
        val chosen = circleDays.coerceIn(HifzConstants.MANZIL_DAYS_MIN, HifzConstants.MANZIL_DAYS_MAX)
        // The shaky passages join the circle after two repetitions, so the advice counts them as old.
        val oldWeight = applied.passages.filter { it.stage == PassageStage.OLD || it in applied.added }.sumOf { metrics.weight(it) }
        return KnownPreview(
            selectedAyahs = selection.ayahCount,
            newAyahs = applied.addedAyahs,
            alreadyKnownAyahs = already,
            onLadderAyahs = ladder,
            newPages = newPages.size,
            surahs = applied.changedSurahs.sorted(),
            nextLesson = after,
            nextLessonChanged = plan != null && applied.addedAyahs > 0 && before != after,
            planFinished = plan != null && after == null,
            circles = CIRCLE_CHOICES.map(::load),
            chosenLoad = load(chosen),
            suggestedDays = Manzil.suggestedDays(oldWeight),
        )
    }

    /**
     * The pages of repetition a day for a circle of [days] days: the pages of all OLD passages (a page once) over [days] rounded up,
     * plus, for [KnownStrength.SHAKY], the pages of the new shaky passages over [days] rounded up (that is the part of their spread,
     * see `PassageOps.spreadDue`).
     */
    fun pagesPerDay(applied: KnownApplied, strength: KnownStrength, days: Int, metrics: TextMetrics): Int {
        val shaky = if (strength == KnownStrength.SHAKY) applied.added else emptyList()
        val old = applied.passages.filter { it.stage == PassageStage.OLD }
        return ceilDiv(distinctPages(old, metrics), days) + ceilDiv(distinctPages(shaky, metrics), days)
    }

    private fun distinctPages(passages: List<Passage>, metrics: TextMetrics): Int {
        val pages = HashSet<Int>()
        for (passage in passages) Manzil.pagesOf(passage, metrics)?.let { pages.addAll(it.toList()) }
        return pages.size
    }

    private fun ceilDiv(value: Int, days: Int): Int = if (value <= 0) 0 else (value + days - 1) / days
}
