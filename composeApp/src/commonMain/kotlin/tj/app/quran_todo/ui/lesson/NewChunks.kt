package tj.app.quran_todo.ui.lesson

import androidx.compose.runtime.Immutable

/** One part of a new passage: [startAyah]..[endAyah] (numbers in the surah), 2-3 ayahs, or one long ayah. */
@Immutable
data class NewChunk(val startAyah: Int, val endAyah: Int) {
    val ayahCount: Int get() = endAyah - startAyah + 1
    val ayahs: IntRange get() = startAyah..endAyah
}

/**
 * A new passage is learned in parts (phase 6, "like with a teacher"): every part is listened to, read three times and recalled
 * before the next one starts; a passage of more than one part ends with "Whole" (the whole passage from memory, graded).
 */
object NewChunks {
    /** Ayahs in a part, at most. */
    const val MAX_AYAHS = 3

    /** Characters of the Arabic text in a part, at most; an ayah that is longer than this is a part of its own. */
    const val MAX_CHARS = 240

    /**
     * Splits [ayahs] (numbers in the surah, in order, one after another) into parts:
     * - a passage of [MAX_AYAHS] ayahs or fewer is one part (and has no separate "Whole" step);
     * - otherwise the ayahs are put together while a part has fewer than [MAX_AYAHS] ayahs and no more than [MAX_CHARS] characters;
     * - an ayah of more than [MAX_CHARS] characters is a part of its own;
     * - a short ayah left alone at the end takes one ayah of a part of three, when that part stays within [MAX_CHARS] (so 4 ayahs
     *   are 2 + 2 and 7 are 3 + 2 + 2, not 3 + 3 + 1).
     * [charsOf] gives the characters of the ayah with that number.
     */
    fun of(ayahs: List<Int>, charsOf: (Int) -> Int): List<NewChunk> {
        if (ayahs.isEmpty()) return emptyList()
        if (ayahs.size <= MAX_AYAHS) return listOf(NewChunk(ayahs.first(), ayahs.last()))
        val groups = ArrayList<MutableList<Int>>()
        for (ayah in ayahs) {
            val current = groups.lastOrNull()
            val long = charsOf(ayah) > MAX_CHARS
            val joins = current != null && !long && current.size < MAX_AYAHS &&
                !(current.size == 1 && charsOf(current[0]) > MAX_CHARS) &&
                current.sumOf(charsOf) + charsOf(ayah) <= MAX_CHARS
            if (joins) current!!.add(ayah) else groups.add(mutableListOf(ayah))
        }
        if (groups.size >= 2) {
            val last = groups.last()
            val before = groups[groups.size - 2]
            if (last.size == 1 && charsOf(last[0]) <= MAX_CHARS && before.size == MAX_AYAHS) {
                val moved = before.last()
                if (charsOf(moved) + charsOf(last[0]) <= MAX_CHARS) {
                    before.removeAt(before.lastIndex)
                    last.add(0, moved)
                }
            }
        }
        return groups.map { NewChunk(it.first(), it.last()) }
    }

    /** The passage ends with "Whole" when it has more than one part. */
    fun hasWhole(chunks: List<NewChunk>): Boolean = chunks.size > 1
}

/** A place in the card of a new passage: the phase, the part and (in "Read") the repeat. */
data class NewStep(val phase: CardPhase, val chunk: Int = 0, val repeat: Int = 1)

/**
 * The order of the steps of a new passage, pure. Per part: Listen, Read (repeat 1..readRepeats), Recall; after the last part
 * Whole (only when there is more than one part). The card is finished by grading its last Recall (one part) or Whole.
 *
 * After "With a mistake" in the Recall of a part the person reads the part [REDO_READS] times more (with the text) and recalls it
 * again; that loop is driven by the view model (it needs the answers), not by [next].
 */
object NewSteps {
    /** The text is read this many times in "Read" (the default of the setting "Repeats per part"). */
    const val READ_REPEATS = 3

    /** The values the setting "Repeats per part" offers. */
    val READ_REPEAT_OPTIONS: List<Int> = listOf(3, 5, 10)

    /** The largest number of repeats of "Read" there can be (the saved position never has more). */
    const val MAX_READ_REPEATS = 10

    /** Reads of the text after "With a mistake" in the Recall of a part, before the part is recalled again. */
    const val REDO_READS = 2

    /** How many times a part is read and recalled again after mistakes before the lesson goes on anyway. */
    const val MAX_REDO_ROUNDS = 2

    /** [value] as one of [READ_REPEAT_OPTIONS] (the default for anything else). */
    fun normalizeRepeats(value: Int): Int = if (value in READ_REPEAT_OPTIONS) value else READ_REPEATS

    fun first() = NewStep(CardPhase.Listen, chunk = 0)

    /** The step after [step], or null after the last one (the card is finished by grading it). */
    fun next(step: NewStep, chunkCount: Int, readRepeats: Int = READ_REPEATS): NewStep? = when (step.phase) {
        CardPhase.Listen -> NewStep(CardPhase.Read, step.chunk, 1)
        CardPhase.Read ->
            if (step.repeat < readRepeats) NewStep(CardPhase.Read, step.chunk, step.repeat + 1) else NewStep(CardPhase.Recall, step.chunk)
        CardPhase.Recall -> when {
            step.chunk < chunkCount - 1 -> NewStep(CardPhase.Listen, step.chunk + 1)
            chunkCount > 1 -> NewStep(CardPhase.Whole, chunk = 0)
            else -> null
        }
        CardPhase.Whole, CardPhase.Intro -> null
    }

    /** The recall at [step] is the one that is graded: the only part of a short passage, or "Whole". */
    fun isGraded(step: NewStep, chunkCount: Int): Boolean =
        step.phase == CardPhase.Whole || (step.phase == CardPhase.Recall && chunkCount <= 1)

    /** The steps of the card, in order, for the progress bar (every repeat of "Read" is one step). */
    fun all(chunkCount: Int, readRepeats: Int = READ_REPEATS): List<NewStep> = buildList {
        var step: NewStep? = this@NewSteps.first()
        while (step != null) {
            add(step)
            step = next(step, chunkCount.coerceAtLeast(1), readRepeats)
        }
    }
}
