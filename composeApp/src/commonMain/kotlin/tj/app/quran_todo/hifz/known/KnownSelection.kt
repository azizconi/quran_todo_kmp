package tj.app.quran_todo.hifz.known

import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.ui.common.JuzIndex

/** A contiguous range of ayahs of ONE surah (numbers in the surah, both ends included). The unit of "I know it". */
data class AyahSpan(val surah: Int, val startAyah: Int, val endAyah: Int) {
    val ayahCount: Int get() = endAyah - startAyah + 1

    operator fun contains(ayah: Int): Boolean = ayah in startAyah..endAyah
}

/**
 * How firmly the person knows what they mark ("Твёрдо" / "Нужно повторить").
 * - [SOLID]: OLD passages, repeated in the manzil circle.
 * - [SHAKY]: passages on the R14 step with their first repetitions spread over the first days of the circle
 *   (see `PassageOps.markShaky` and `PassageOps.spreadDue`); they join the manzil by themselves after two successful repetitions.
 */
enum class KnownStrength { SOLID, SHAKY }

/**
 * What the person has chosen to mark as known: an immutable, always normalized list of [AyahSpan]s (sorted in mushaf order,
 * overlapping and touching spans of one surah merged, ayah numbers clamped to the surah, empty spans dropped).
 *
 * Every `add...` / `remove...` returns a new selection, so a screen keeps one value and replaces it. A range given back to front
 * ("to" before "from") is swapped silently; a range over several surahs is split by surah.
 */
class KnownSelection private constructor(val spans: List<AyahSpan>) {
    /** Nothing is selected. */
    val isEmpty: Boolean get() = spans.isEmpty()

    /** The number of ayahs in the selection. */
    val ayahCount: Int get() = spans.sumOf { it.ayahCount }

    /** The surahs the selection touches, in mushaf order. */
    val surahs: List<Int> get() = spans.map { it.surah }.distinct()

    fun containsAyah(surah: Int, ayah: Int): Boolean = spans.any { it.surah == surah && ayah in it }

    /** The ayahs of [surah] that are selected (0 when none). */
    fun countIn(surah: Int): Int = spans.filter { it.surah == surah }.sumOf { it.ayahCount }

    fun addJuz(juz: Int): KnownSelection = addSpans(KnownSpans.juz(juz))

    fun addSurah(surah: Int): KnownSelection = addSpans(KnownSpans.surah(surah))

    /** Ayahs 1..[lastAyah] of [surah] ("from the start of the surah to this ayah"). */
    fun addSurahUpTo(surah: Int, lastAyah: Int): KnownSelection = addSpans(KnownSpans.surahUpTo(surah, lastAyah))

    /** From [fromSurah]:[fromAyah] to [toSurah]:[toAyah], over as many surahs as lie between; swapped when reversed. */
    fun addRange(fromSurah: Int, fromAyah: Int, toSurah: Int, toAyah: Int): KnownSelection =
        addSpans(KnownSpans.range(fromSurah, fromAyah, toSurah, toAyah))

    fun addSpans(more: List<AyahSpan>): KnownSelection = of(spans + more)

    fun removeJuz(juz: Int): KnownSelection = removeSpans(KnownSpans.juz(juz))

    fun removeSurah(surah: Int): KnownSelection = removeSpans(KnownSpans.surah(surah))

    fun removeRange(fromSurah: Int, fromAyah: Int, toSurah: Int, toAyah: Int): KnownSelection =
        removeSpans(KnownSpans.range(fromSurah, fromAyah, toSurah, toAyah))

    /** Takes the ayahs of [cut] out of the selection (a span may be split in two). */
    fun removeSpans(cut: List<AyahSpan>): KnownSelection {
        val holes = KnownSpans.normalize(cut)
        if (holes.isEmpty() || spans.isEmpty()) return this
        val result = ArrayList<AyahSpan>()
        for (span in spans) {
            var pieces = listOf(span)
            for (hole in holes) {
                if (hole.surah != span.surah) continue
                pieces = pieces.flatMap { piece ->
                    if (hole.endAyah < piece.startAyah || hole.startAyah > piece.endAyah) {
                        listOf(piece)
                    } else {
                        listOfNotNull(
                            if (piece.startAyah < hole.startAyah) AyahSpan(piece.surah, piece.startAyah, hole.startAyah - 1) else null,
                            if (piece.endAyah > hole.endAyah) AyahSpan(piece.surah, hole.endAyah + 1, piece.endAyah) else null,
                        )
                    }
                }
            }
            result += pieces
        }
        return of(result)
    }

    override fun equals(other: Any?): Boolean = other is KnownSelection && other.spans == spans

    override fun hashCode(): Int = spans.hashCode()

    override fun toString(): String = "KnownSelection($spans)"

    companion object {
        val EMPTY: KnownSelection = KnownSelection(emptyList())

        /** A normalized selection of [spans]. */
        fun of(spans: List<AyahSpan>): KnownSelection {
            val normalized = KnownSpans.normalize(spans)
            return if (normalized.isEmpty()) EMPTY else KnownSelection(normalized)
        }

        fun juz(juz: Int): KnownSelection = of(KnownSpans.juz(juz))

        fun surah(surah: Int): KnownSelection = of(KnownSpans.surah(surah))

        fun surahUpTo(surah: Int, lastAyah: Int): KnownSelection = of(KnownSpans.surahUpTo(surah, lastAyah))

        fun range(fromSurah: Int, fromAyah: Int, toSurah: Int, toAyah: Int): KnownSelection =
            of(KnownSpans.range(fromSurah, fromAyah, toSurah, toAyah))

        /** The whole Quran. */
        fun wholeQuran(): KnownSelection = range(1, 1, QuranFacts.SURAH_COUNT, QuranFacts.ayahCount(QuranFacts.SURAH_COUNT))
    }
}

/** The pure building blocks of [KnownSelection]; also used by the repository to clean the spans it is given. */
object KnownSpans {
    /** The spans of juz [juz] (1..30), one per surah it touches. */
    fun juz(juz: Int): List<AyahSpan> {
        val range = JuzIndex.range(juz)
        return range.surahs.map { surah -> range.ayahsOf(surah)!!.let { AyahSpan(surah, it.first, it.last) } }
    }

    fun surah(surah: Int): List<AyahSpan> = surahUpTo(surah, Int.MAX_VALUE)

    /** Ayahs 1..[lastAyah] of [surah]; [lastAyah] is clamped to the length of the surah. */
    fun surahUpTo(surah: Int, lastAyah: Int): List<AyahSpan> = normalize(listOf(AyahSpan(surah, 1, lastAyah)))

    /** The spans from [fromSurah]:[fromAyah] to [toSurah]:[toAyah]; the two ends are swapped when "to" is before "from". */
    fun range(fromSurah: Int, fromAyah: Int, toSurah: Int, toAyah: Int): List<AyahSpan> {
        val reversed = toSurah < fromSurah || (toSurah == fromSurah && toAyah < fromAyah)
        val s1 = if (reversed) toSurah else fromSurah
        val a1 = if (reversed) toAyah else fromAyah
        val s2 = if (reversed) fromSurah else toSurah
        val a2 = if (reversed) fromAyah else toAyah
        if (s2 < 1 || s1 > QuranFacts.SURAH_COUNT) return emptyList()
        val first = s1.coerceAtLeast(1)
        val last = s2.coerceAtMost(QuranFacts.SURAH_COUNT)
        val spans = ArrayList<AyahSpan>()
        for (surah in first..last) {
            val start = if (surah == s1) a1 else 1
            val end = if (surah == s2) a2 else Int.MAX_VALUE
            spans += AyahSpan(surah, start, end)
        }
        return normalize(spans)
    }

    /**
     * Clamps every span to its surah (a span of an unknown surah or with no ayah left is dropped), swaps a span whose ends are
     * reversed, sorts in mushaf order and merges overlapping or touching spans of one surah.
     */
    fun normalize(spans: List<AyahSpan>): List<AyahSpan> {
        val clean = spans.mapNotNull { span ->
            if (span.surah !in 1..QuranFacts.SURAH_COUNT) return@mapNotNull null
            val count = QuranFacts.ayahCount(span.surah)
            val low = minOf(span.startAyah, span.endAyah).coerceAtLeast(1)
            val high = maxOf(span.startAyah, span.endAyah).coerceAtMost(count)
            if (low > high) null else AyahSpan(span.surah, low, high)
        }.sortedWith(compareBy({ it.surah }, { it.startAyah }))
        val merged = ArrayList<AyahSpan>()
        for (span in clean) {
            val last = merged.lastOrNull()
            if (last != null && last.surah == span.surah && span.startAyah <= last.endAyah + 1) {
                merged[merged.lastIndex] = last.copy(endAyah = maxOf(last.endAyah, span.endAyah))
            } else {
                merged += span
            }
        }
        return merged
    }
}
