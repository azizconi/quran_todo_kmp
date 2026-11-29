package tj.app.quran_todo.common.voice.live

import kotlin.math.abs

/** A stretch of the mushaf from (fromSurah, fromAyah) to (toSurah, toAyah), both ends included. */
class AyahSpan(val fromSurah: Int, val fromAyah: Int, val toSurah: Int, val toAyah: Int) {
    companion object {
        fun surah(surah: Int, lastAyah: Int) = AyahSpan(surah, 1, surah, lastAyah)
        fun wholeQuran() = AyahSpan(1, 1, 114, 286)
    }
}

/** A place that is more likely than the rest (tonight's juz, where the last night ended): its ayahs count a little cheaper. */
class LocatePrior(val span: AyahSpan, val bonus: Double)

/**
 * Where to look for what is being recited (task P4): [tiers] from the narrowest (the page) to the widest (the surah, or the whole
 * Quran), tried in this order; [priors] break ties; after [timeoutSeconds] of speech without an answer the session falls back to the
 * place it was started from.
 */
class LocatePlan(
    val tiers: List<AyahSpan>,
    val priors: List<LocatePrior> = emptyList(),
    val timeoutSeconds: Double = 18.0,
    /** Fewer signs than this are too little to tell (the whole Quran asks for more on its own). */
    val minSigns: Int = 0,
)

/**
 * "Which ayah is being read": the heard script is cut to its consonant skeleton ([Skeleton]), the grams of it vote for the ayahs of the
 * scope ([QuranIndex]), the best few ayahs are confirmed with a semi-global edit distance (the heard text may start anywhere inside the
 * ayah and run on into the next ones), and the best place is accepted when it is cheap enough and clearly better than the best place
 * elsewhere. The isti'adha and the bismillah at the start of the heard text are put aside first.
 */
class Locator(private val index: QuranIndex) {
    sealed interface Result

    class Found(
        val surah: Int,
        val ayah: Int,
        /** The index of the first word heard, in the word list of the ayah. */
        val word: Int,
        /** Edit cost per heard sign (0 = exact). */
        val cost: Double,
        /** How much cheaper than the best other place (per heard sign). */
        val margin: Double,
        /** Where in the heard skeleton the located text begins (what comes before it is the isti'adha or the bismillah). */
        val queryStart: Int,
        val tier: Int,
    ) : Result

    /** The best place is not clear yet (too few signs, or two places read alike): more audio is needed. */
    object NeedMore : Result

    /** Nothing in the scope is close to what was heard. */
    object NoMatch : Result

    private class Alignment(val start: Int, val cost: Int, val effective: Double)

    private val basmalah: String
    private val istiadha = "ءعذبلاهمنشيطانرجيم"

    init {
        val b = index.ordinal(1, 1)
        basmalah = if (b >= 0) index.text.substring(index.start[b], index.start[b + 1]) else "بسملاهرحمانرحيم"
    }

    /** The heard skeleton after the isti'adha and the bismillah, and how much of it was put aside. */
    class Stripped(val text: String, val removed: Int, val basmalah: Boolean)

    fun strip(skeleton: String): Stripped {
        var removed = 0
        var rest = skeleton
        var bism = false
        for (pass in 0 until 2) {
            val cut = prefixLength(rest, if (pass == 0) istiadha else basmalah) ?: continue
            if (pass == 1) bism = true
            removed += cut
            rest = rest.substring(cut)
        }
        return Stripped(rest, removed, bism)
    }

    /** The length of the prefix of [text] that reads as [pattern] (anchored at both starts, free end), or null when none does. */
    private fun prefixLength(text: String, pattern: String): Int? {
        val n = pattern.length
        if (text.length < n * 2 / 3) return null
        val m = minOf(text.length, n + n / 2)
        var prev = IntArray(m + 1) { it }
        var cur = IntArray(m + 1)
        for (i in 1..n) {
            cur[0] = i
            for (j in 1..m) {
                var best = prev[j - 1] + (if (pattern[i - 1] != text[j - 1]) 1 else 0)
                if (prev[j] + 1 < best) best = prev[j] + 1
                if (cur[j - 1] + 1 < best) best = cur[j - 1] + 1
                cur[j] = best
            }
            val t = prev
            prev = cur
            cur = t
        }
        var bestJ = -1
        var bestCost = Int.MAX_VALUE
        for (j in n * 2 / 3..m) if (prev[j] < bestCost) { bestCost = prev[j]; bestJ = j }
        return if (bestJ > 0 && bestCost <= n * StripCost) bestJ else null
    }

    /**
     * Where is [heard] (the heard script, or its skeleton) being read? Tries the tiers of the [plan] from the narrowest: the first one
     * with a clear answer wins; a tier that is unclear (two places read alike) stops the search: a wider one cannot be clearer.
     */
    fun locate(heard: String, plan: LocatePlan): Result {
        val stripped = strip(Skeleton.of(heard))
        val query = stripped.text
        val needed = maxOf(MinSigns, plan.minSigns)
        if (query.length < needed) return NeedMore
        var unclear = false
        plan.tiers.forEachIndexed { tierIndex, span ->
            val lo = index.ordinalAtOrAfter(span.fromSurah, span.fromAyah)
            val hi = index.ordinalAtOrAfter(span.toSurah, span.toAyah + 1) - 1
            if (lo > hi || lo >= index.count) return@forEachIndexed
            val whole = hi - lo > WholeAyahs
            if (whole && query.length < WholeMinSigns) {
                unclear = true
                return@forEachIndexed
            }
            when (val r = locateIn(query, lo, hi, plan, tierIndex, whole)) {
                is Found -> return fixBasmalah(
                    Found(r.surah, r.ayah, r.word, r.cost, r.margin, stripped.removed, tierIndex), stripped,
                )
                NeedMore -> return NeedMore
                NoMatch -> {}
            }
        }
        return if (unclear) NeedMore else NoMatch
    }

    /** The first ayah of the Fatiha is the bismillah itself: when it was put aside and the text goes on with 1:2, the reading began at 1:1. */
    private fun fixBasmalah(found: Found, stripped: Stripped): Found {
        if (stripped.basmalah && found.surah == 1 && found.ayah == 2 && found.word == 0) {
            return Found(1, 1, 0, found.cost, found.margin, 0, found.tier)
        }
        return found
    }

    private fun locateIn(query: String, lo: Int, hi: Int, plan: LocatePlan, tier: Int, whole: Boolean): Result {
        val m = query.length
        val codes = IntArray(m) { Skeleton.code(query[it]) }
        val startLo = index.start[lo]
        val startHi = index.start[hi + 1]
        // Every gram of the query that is in the text says where the query would begin: position in the text minus position in the query.
        var diagonals = IntArray(256)
        var found = 0
        for (q in 0..m - QuranIndex.N) {
            index.gramHits(codes, q) { p ->
                if (p in startLo until startHi) {
                    if (found == diagonals.size) diagonals = diagonals.copyOf(found * 2)
                    diagonals[found++] = p - q
                }
            }
        }
        if (found < MinVotes) return NoMatch
        diagonals.sort(0, found)
        // the busiest windows of diagonals, one per place
        val windows = ArrayList<IntArray>()
        var j = 0
        for (i in 0 until found) {
            while (diagonals[i] - diagonals[j] > Window) j++
            windows += intArrayOf(i - j + 1, diagonals[j])
        }
        windows.sortByDescending { it[0] }
        val places = ArrayList<IntArray>()
        for (w in windows) {
            if (w[0] < MinVotes) break
            if (places.none { abs(it[1] - w[1]) <= 2 * Window }) places += w
            if (places.size >= Candidates) break
        }
        if (places.isEmpty()) return NoMatch
        val aligned = ArrayList<Alignment>()
        for (place in places) {
            val a = align(query, place[1], startLo, startHi) ?: continue
            val bonus = plan.priors.sumOf { prior -> if (inSpan(a.start, prior.span)) prior.bonus else 0.0 }
            aligned += Alignment(a.start, a.cost, a.cost.toDouble() / m - bonus)
        }
        if (aligned.isEmpty()) return NoMatch
        aligned.sortBy { it.effective }
        val best = aligned[0]
        if (best.cost.toDouble() / m > MaxCost) return NoMatch
        val other = aligned.drop(1).firstOrNull { abs(it.start - best.start) > SamePlace }
        val margin = if (other == null) 1.0 else other.effective - best.effective
        if (other != null && (margin < (if (whole) WholeMargin else Margin) || other.cost - best.cost < MinGap)) return NeedMore
        val ordinal = index.ayahAt(best.start)
        val offset = best.start - index.start[ordinal]
        return Found(
            index.surahOf[ordinal], index.ayahOf[ordinal], index.wordNumber(ordinal, offset),
            best.cost.toDouble() / m, margin, 0, tier,
        )
    }

    private fun inSpan(position: Int, span: AyahSpan): Boolean {
        val o = index.ayahAt(position)
        val key = index.surahOf[o] * 1000 + index.ayahOf[o]
        return key >= span.fromSurah * 1000 + span.fromAyah && key <= span.toSurah * 1000 + span.toAyah
    }

    /**
     * The query against the text round the diagonal [diagonal] (the place the query would begin at): the start is free within a few
     * signs of it, the end is free: the cheapest place. Rolling rows, the start of every cell carried along.
     */
    private fun align(query: String, diagonal: Int, lowest: Int, highest: Int): Alignment? {
        val m = query.length
        val from = maxOf(lowest, diagonal - Window)
        val freeUntil = diagonal + Window + m / 4
        val limit = minOf(highest, diagonal + m * 14 / 10 + 2 * Window)
        val n = limit - from
        if (n <= 0) return null
        var cost = IntArray(m + 1) { it }
        var origin = IntArray(m + 1)
        var cost2 = IntArray(m + 1)
        var origin2 = IntArray(m + 1)
        var bestCost = Int.MAX_VALUE
        var bestStart = 0
        val text = index.text
        for (i in 1..n) {
            cost2[0] = if (from + i <= freeUntil) 0 else Inf
            origin2[0] = i
            val t = text[from + i - 1]
            for (j in 1..m) {
                var c = cost[j - 1] + (if (t != query[j - 1]) 1 else 0)
                var s = origin[j - 1]
                val up = cost[j] + 1
                if (up < c) { c = up; s = origin[j] }
                val left = cost2[j - 1] + 1
                if (left < c) { c = left; s = origin2[j - 1] }
                cost2[j] = c
                origin2[j] = s
            }
            if (cost2[m] < bestCost) {
                bestCost = cost2[m]
                bestStart = origin2[m]
            }
            val c = cost; cost = cost2; cost2 = c
            val s = origin; origin = origin2; origin2 = s
        }
        if (bestCost == Int.MAX_VALUE) return null
        return Alignment(from + bestStart, bestCost, bestCost.toDouble() / m)
    }

    companion object {
        /** The isti'adha or the bismillah at the start costs at most this share of its signs to be recognised. */
        const val StripCost = 0.34

        /** Fewer signs of the heard skeleton than this are never enough (about five words). */
        const val MinSigns = 16

        /** The whole Quran: a longer text is needed. */
        const val WholeMinSigns = 26

        /** A scope with more ayahs than this is "the whole Quran" for the stricter rules. */
        const val WholeAyahs = 700

        const val Candidates = 8

        /** Grams that agree on where the query begins within this many signs vote for one place. */
        const val Window = 12
        const val MinVotes = 3

        /** The place is accepted when it costs at most this much per heard sign ... */
        const val MaxCost = 0.36

        /** ... and the best other place costs at least this much more per sign (more for the whole Quran) ... */
        const val Margin = 0.08
        const val WholeMargin = 0.10

        /** ... and at least this many signs more. */
        const val MinGap = 3

        /** Two alignments that start this close are one place. */
        const val SamePlace = 9
        private const val Inf = 1_000_000
    }
}
