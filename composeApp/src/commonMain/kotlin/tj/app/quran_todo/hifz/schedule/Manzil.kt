package tj.app.quran_todo.hifz.schedule

import tj.app.quran_todo.hifz.model.Passage
import tj.app.quran_todo.hifz.model.PassageStage
import tj.app.quran_todo.hifz.model.ReviewGrade
import tj.app.quran_todo.hifz.model.ReviewKind
import tj.app.quran_todo.hifz.model.ReviewLogEntry
import kotlin.math.abs

/** One passage of the manzil portion of the day. */
class ManzilItem(
    val passage: Passage,
    val done: Boolean,
    val grade: ReviewGrade?,
    /** The mushaf page the passage starts on and the page its last ayah starts on; null when a page is not known. */
    val firstPage: Int? = null,
    val lastPage: Int? = null,
)

/**
 * The portion of the manzil circle for one day: [quota] is the weight (characters) the day has to cover. A portion made by pages
 * ([Manzil.portionByPages]) also lists the [pages] it covers (sorted), the [pageQuota] it aimed at and the length of the circle
 * ([cycleDays], "all the learned text in N days"); a portion made by characters has no pages.
 */
class ManzilPortion(
    val quota: Int,
    val items: List<ManzilItem>,
    val pages: List<Int> = emptyList(),
    val pageQuota: Int = 0,
    val cycleDays: Int = 0,
) {
    val byPages: Boolean get() = pageQuota > 0
}

/**
 * The manzil: the circle of the OLD passages. There is no cursor, so a new OLD passage in the middle of the
 * circle breaks nothing:
 *
 * - weight of a passage = characters of its text;
 * - the quota of a day = `ceil(total weight of all OLD / manzilDays)`;
 * - a passage may be picked for a day only if it is **eligible**: it was never reviewed, or its last repetition was at
 *   least `manzilDays` days ago (`today - lastReviewed >= manzilDays`). So a passage comes back about once every
 *   `manzilDays` days and never more often - a single OLD passage is repeated once in `manzilDays` days, not every day;
 *   a ladder passage that has just become OLD (lastReviewed = today) is not picked again today;
 * - the portion of a day: first what was already repeated today as OLD (it counts into the quota), then the eligible
 *   OLD passages by priority - `lastReviewed` ascending (never reviewed = the oldest), then the order of the mushaf -
 *   while the quota is not reached (the passage that crosses the quota is taken whole). The items of the portion are
 *   listed in the order of the mushaf. A day with nothing eligible and nothing done has no Old block.
 *
 * The quota spreads a backlog over the following days: right after the import every passage is "never reviewed", so
 * about `1 / manzilDays` of the circle is offered a day until everyone has had a turn; after that the passages come
 * back in the same order, one `manzilDays` later. The portion does not jump during the day: a passage that was repeated
 * is "done" and keeps its place. An OLD passage that was repeated today and was sent back to the ladder (HARD, FORGOT)
 * stays in the portion as done and counts into the quota and into the total weight, otherwise the quota would change
 * under the person.
 *
 * The portion goes into the lesson **whole**; the lesson budget does not cut it. What keeps it small is the length of the
 * circle: [suggestedDays] proposes the length that costs about [HifzConstants.OLD_TARGET_MINUTES] minutes a day.
 */
object Manzil {
    fun quota(totalWeight: Int, manzilDays: Int): Int {
        if (totalWeight <= 0) return 0
        val days = manzilDays.coerceAtLeast(1)
        return (totalWeight + days - 1) / days
    }

    /**
     * The estimate of a day of the circle, in seconds: [oldWeightChars] over [days] days is read as cards of about a page
     * (`CHARS_PER_PAGE`; the passages of the circle are at most about that) and every card costs [HifzConstants.reviewSeconds].
     * Zero when there is nothing old.
     */
    fun dailySeconds(oldWeightChars: Int, days: Int): Int {
        if (oldWeightChars <= 0) return 0
        val daily = quota(oldWeightChars, days)
        val cards = ((daily + HifzConstants.CHARS_PER_PAGE - 1) / HifzConstants.CHARS_PER_PAGE).coerceAtLeast(1)
        return cards * HifzConstants.reviewSeconds((daily + cards - 1) / cards)
    }

    /**
     * About how many minutes a day the circle of [days] days costs for [oldWeightChars] characters of OLD passages, by the
     * formula of [HifzConstants.reviewSeconds]. Rounded to the nearest minute (it is shown with "about"), never 0 when
     * something is old; 0 when nothing is.
     */
    fun minutesPerDay(oldWeightChars: Int, days: Int): Int {
        val seconds = dailySeconds(oldWeightChars, days)
        return if (seconds <= 0) 0 else ((seconds + 30) / 60).coerceAtLeast(1)
    }

    /**
     * The length of the circle, in days, that brings a day of the old circle nearest to [HifzConstants.OLD_TARGET_MINUTES],
     * between [HifzConstants.MANZIL_DAYS_SUGGEST_MIN] (7) and [HifzConstants.MANZIL_DAYS_MAX] (30). Nothing old: 7. When two lengths
     * are equally near, the shorter circle wins. Only a suggestion: a saved plan is never changed by it.
     */
    fun suggestedDays(oldWeightChars: Int): Int {
        if (oldWeightChars <= 0) return HifzConstants.MANZIL_DAYS_SUGGEST_MIN
        val target = HifzConstants.OLD_TARGET_MINUTES * 60
        var best = HifzConstants.MANZIL_DAYS_SUGGEST_MIN
        var bestGap = Int.MAX_VALUE
        for (days in HifzConstants.MANZIL_DAYS_SUGGEST_MIN..HifzConstants.MANZIL_DAYS_MAX) {
            val gap = abs(dailySeconds(oldWeightChars, days) - target)
            if (gap < bestGap) {
                best = days
                bestGap = gap
            }
        }
        return best
    }

    fun portion(
        passages: List<Passage>,
        todayLog: List<ReviewLogEntry>,
        manzilDays: Int,
        metrics: TextMetrics,
        today: Int,
        hardFirst: Set<Long> = emptySet(),
    ): ManzilPortion {
        val byId = passages.associateBy { it.id }
        // The last OLD record of today per passage.
        val doneGrades = LinkedHashMap<Long, ReviewGrade>()
        for (entry in todayLog) {
            if (entry.kind == ReviewKind.OLD && entry.passageId != null) doneGrades[entry.passageId] = entry.grade
        }
        val donePassages = doneGrades.keys.mapNotNull { byId[it] }
        val old = passages.filter { it.stage == PassageStage.OLD }
        val leftTheCircle = donePassages.filter { it.stage != PassageStage.OLD }

        val totalWeight = old.sumOf { metrics.weight(it) } + leftTheCircle.sumOf { metrics.weight(it) }
        val quota = quota(totalWeight, manzilDays)
        var covered = donePassages.sumOf { metrics.weight(it) }

        val picks = ArrayList<Passage>()
        val queue = old.filter { it.id !in doneGrades && isEligible(it, today, manzilDays) }.sortedWith(priority(hardFirst))
        for (passage in queue) {
            if (covered >= quota) break
            picks += passage
            covered += metrics.weight(passage)
        }

        val items = (donePassages.map { ManzilItem(it, done = true, grade = doneGrades[it.id]) } +
            picks.map { ManzilItem(it, done = false, grade = null) })
            .sortedWith(compareBy({ it.passage.surah }, { it.passage.startAyah }))
        return ManzilPortion(quota, items, cycleDays = manzilDays)
    }

    /** The mushaf pages a passage covers (the page of its first ayah to the page of its last one; an ayah is on the page it starts on). */
    fun pagesOf(passage: Passage, metrics: TextMetrics): IntRange? {
        val first = metrics.pageOrNull(passage.surah, passage.startAyah) ?: return null
        val last = metrics.pageOrNull(passage.surah, passage.endAyah) ?: return null
        return first..maxOf(first, last)
    }

    /**
     * The day's portion by whole mushaf pages (phase 6): the pages of all OLD passages are counted (a page once, however many
     * passages sit on it), the day covers `ceil(pages / manzilDays)` of them, at least one. The same rules as [portion] decide who is
     * picked (eligible, hard first, the oldest first, the mushaf order, the passage that crosses the quota is taken whole, what was
     * repeated today counts), and then every eligible passage that lies completely on the pages already covered joins, so a page is
     * not left half done. Items are in the order of the mushaf, each with its page range.
     *
     * When the page of any passage of the circle is not known (a data error) the portion is made by characters, as [portion] does.
     */
    fun portionByPages(
        passages: List<Passage>,
        todayLog: List<ReviewLogEntry>,
        manzilDays: Int,
        metrics: TextMetrics,
        today: Int,
        hardFirst: Set<Long> = emptySet(),
    ): ManzilPortion {
        val byId = passages.associateBy { it.id }
        val doneGrades = LinkedHashMap<Long, ReviewGrade>()
        for (entry in todayLog) {
            if (entry.kind == ReviewKind.OLD && entry.passageId != null) doneGrades[entry.passageId] = entry.grade
        }
        val donePassages = doneGrades.keys.mapNotNull { byId[it] }
        val old = passages.filter { it.stage == PassageStage.OLD }
        val circle = old + donePassages.filter { it.stage != PassageStage.OLD }
        // Pages are read from the text each time (a passage that is not stored yet has the id 0, so ids are not keys here).
        val allPages = HashSet<Int>()
        for (passage in circle) {
            val range = pagesOf(passage, metrics) ?: return portion(passages, todayLog, manzilDays, metrics, today, hardFirst)
            allPages.addAll(range.toList())
        }
        fun rangeOf(passage: Passage): IntRange = pagesOf(passage, metrics)!!

        val total = allPages.size
        val pageQuota = if (total <= 0) 0 else ((total + manzilDays.coerceAtLeast(1) - 1) / manzilDays.coerceAtLeast(1)).coerceAtLeast(1)
        val covered = HashSet<Int>()
        for (passage in donePassages) covered.addAll(rangeOf(passage).toList())

        val picks = ArrayList<Passage>()
        val queue = old.filter { it.id !in doneGrades && isEligible(it, today, manzilDays) }.sortedWith(priority(hardFirst))
        for (passage in queue) {
            if (covered.size >= pageQuota) break
            picks += passage
            covered.addAll(rangeOf(passage).toList())
        }
        for (passage in queue) {
            if (passage in picks) continue
            if (rangeOf(passage).all { it in covered }) picks += passage
        }

        fun item(p: Passage, done: Boolean) = ManzilItem(
            p, done, if (done) doneGrades[p.id] else null,
            firstPage = rangeOf(p).first, lastPage = rangeOf(p).last,
        )
        val items = (donePassages.map { item(it, true) } + picks.map { item(it, false) })
            .sortedWith(compareBy({ it.passage.surah }, { it.passage.startAyah }))
        val charQuota = quota(circle.sumOf { metrics.weight(it) }, manzilDays)
        return ManzilPortion(charQuota, items, pages = covered.sorted(), pageQuota = pageQuota, cycleDays = manzilDays)
    }

    /** The order the circle picks in: marked "Hard" first, then the oldest, then the mushaf. */
    fun priority(hardFirst: Set<Long>): Comparator<Passage> =
        if (hardFirst.isEmpty()) PRIORITY else compareBy<Passage> { it.id !in hardFirst }.then(PRIORITY)

    /**
     * Never reviewed, or the last repetition was [manzilDays] or more days ago. A last repetition "in the future" (the clock
     * was set back) counts as eligible so that the circle cannot stall.
     */
    fun isEligible(passage: Passage, today: Int, manzilDays: Int): Boolean {
        val last = passage.lastReviewedEpochDay ?: return true
        return last > today || today - last >= manzilDays
    }

    /** The picks of the day in the order the circle goes: the oldest first (never reviewed = the oldest), then the mushaf. */
    val PRIORITY: Comparator<Passage> = compareBy<Passage>(
        { it.lastReviewedEpochDay ?: Int.MIN_VALUE },
        { it.surah },
        { it.startAyah },
    )
}
