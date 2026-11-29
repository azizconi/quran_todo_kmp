package tj.app.quran_todo.ui.hifz

/** One step of the hint of the lesson, from the smallest help to the most. */
enum class HintStep {
    /** The first letter of the first word. */
    FIRST_LETTER,

    /** The first word. */
    FIRST_WORD,

    /** The sound of the ayah, played once (the screen plays it). */
    AUDIO,

    /** The whole ayah. */
    SHOW,
}

/**
 * The hint of the lesson (phase 6): every press of "Hint" opens the next step for THIS ayah; every step counts as one peek, so after
 * two steps the ayah is offered "Mistake" ([HifzItem.suggestsHard]). The level of an ayah is [HifzItem.hint]: 0 = nothing opened,
 * 1..[STEPS] = the step [HintStep.entries] at `level - 1` is reached. The general `HifzHintMode` is not used by the lesson any more.
 */
object HintLadder {
    const val STEPS = 4

    /** The step reached at [level], or null at level 0 (no hint yet). */
    fun stepAt(level: Int): HintStep? = HintStep.entries.getOrNull(level - 1)

    /** The level after [level], or null when the ladder has ended. */
    fun nextLevel(level: Int): Int? = (level + 1).takeIf { it in 1..STEPS }

    /** At [level] the whole ayah is shown. */
    fun shows(level: Int): Boolean = level >= STEPS

    /** At [level] the first word is readable (the step "first word" and every later one). */
    fun showsFirstWord(level: Int): Boolean = level >= 2

    /** At [level] only the first letter of the first word is readable (the step "first letter" alone). */
    fun showsOnlyFirstLetter(level: Int): Boolean = level == 1

    /** The step that was just taken to reach [level] plays the sound of the ayah (once). */
    fun playsAudio(level: Int): Boolean = level == 3

    /** The words of an ayah of [wordCount] words that are readable at [level]: all, the first, or none (the first letter is drawn alone). */
    fun shownWords(level: Int, wordCount: Int): Set<Int> = when {
        wordCount <= 0 -> emptySet()
        shows(level) -> (0 until wordCount).toSet()
        showsFirstWord(level) -> setOf(0)
        else -> emptySet()
    }

    /** The first letter of the first of [words] (the same letter rule as [RecallHints.firstLetter]); null for no words or no letter. */
    fun firstLetter(words: List<String>): String? = words.firstOrNull()?.let(RecallHints::firstLetter)
}
