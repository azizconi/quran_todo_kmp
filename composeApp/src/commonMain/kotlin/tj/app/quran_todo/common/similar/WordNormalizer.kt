package tj.app.quran_todo.common.similar

import tj.app.quran_todo.common.audio.timing.wordRanges

/**
 * The word as it is compared by the RECITATION check (voice, `heardWords`): every mark goes (harakat, the dagger alef, Quranic annotation signs, tatweel, joiners, the rub el hizb sign: whatever is not a letter of
 * the Arabic block), and the letters that differ only in spelling become one: alef with hamza or madda and alef wasla - alef; alef
 * maqsura and dotless beh - yeh; teh marbuta - heh; waw and yeh with hamza - hamza. What is left may be empty (a token that is only a sign).
 *
 * This is NOT the rule of the similar ayahs any more: the dagger alef is dropped here, which is right for matching what was heard against
 * the text (the check compares by a skeleton without alefs anyway) and was left as it is so that voice recognition does not change. Words
 * of different ayahs are compared by [normalizeSimilarWord].
 */
fun normalizeWord(word: String): String {
    val out = StringBuilder(word.length)
    for (original in word) {
        val c = when (original) {
            'آ', 'أ', 'إ', 'ٱ' -> 'ا'
            'ى', 'ٮ' -> 'ي'
            'ة' -> 'ه'
            'ؤ', 'ئ' -> 'ء'
            else -> original
        }
        // hamza..ghain and feh..yeh; harakat 064B-065F, tatweel 0640, the dagger alef 0670 and the signs 06D6-06ED are out.
        if (c.code in 0x0621..0x063A || c.code in 0x0641..0x064A) out.append(c)
    }
    return out.toString()
}

/**
 * The words of the text that is drawn (what `displayWords` of the reader gives: the Bismillah of the first ayah cut off, the rub el hizb
 * sign hidden): [ranges] are the character ranges in that text, [words] the normalized words, one to one. A token without a letter is no
 * word, as in `wordRanges`.
 */
class NormalizedWords(val ranges: List<IntRange>, val words: List<String>) {
    val size: Int get() = words.size
}

/** [NormalizedWords] of [text], the text as the screens draw it. */
fun normalizedWords(text: String): NormalizedWords {
    val ranges = ArrayList<IntRange>()
    val words = ArrayList<String>()
    for (range in wordRanges(text)) {
        val word = normalizeWord(text.substring(range.first, range.last + 1))
        if (word.isEmpty()) continue
        ranges += range
        words += word
    }
    return NormalizedWords(ranges, words)
}

/**
 * The word as it is compared for "similar ayahs" (task F6, M3): the SAME rules as `scripts/build_mutashabihat.py` (`normalize_word` of
 * `scripts/mutashabihat_v2/proto.py`) and `scripts/voice_eval.py` (`normalize_similar_word`), which find the phrase families, so a word
 * that the script sees as equal is equal here and a word index of the file is a word index here.
 *
 * It is [normalizeWord] and, in addition, the spelling of the mushaf is not a difference: the dagger alef U+0670 is a real alef (6:135
 * "عامل" is 39:39 "عَٰمِل"), except on a final alef maqsura (عَلَىٰ is عَلَى), where it is no letter; a small waw or small yeh U+06E5 /
 * U+06E6 INSIDE a word is a waw / yeh (إِبْرَٰهِۦمَ is ابراهيم), at the end of a word (لَهُۥ, بِهِۦ) it only marks a long vowel and goes.
 * Keeping the alef still tells عامل from عمل, ملك from مالك, خلق from خالق.
 */
fun normalizeSimilarWord(word: String): String {
    val out = StringBuilder(word.length)
    for (index in word.indices) {
        var c = when (val original = word[index]) {
            'آ', 'أ', 'إ', 'ٱ' -> 'ا'
            'ى', 'ٮ' -> 'ي'
            'ة' -> 'ه'
            'ؤ', 'ئ' -> 'ء'
            else -> original
        }
        if (c == DaggerAlef) {
            // a dagger on a final alef maqsura (now a yeh) is no letter
            if (out.isNotEmpty() && out[out.length - 1] == 'ي' && !hasLetterAfter(word, index)) continue
            c = 'ا'
        } else if (c == SmallWaw || c == SmallYeh) {
            if (hasLetterAfter(word, index)) c = if (c == SmallWaw) 'و' else 'ي'
        }
        if (c.code in 0x0621..0x063A || c.code in 0x0641..0x064A) out.append(c)
    }
    return out.toString()
}

private const val DaggerAlef = '\u0670'
private const val SmallWaw = '\u06E5'
private const val SmallYeh = '\u06E6'

private fun hasLetterAfter(word: String, index: Int): Boolean {
    for (i in index + 1 until word.length) {
        val code = word[i].code
        if (code in 0x0621..0x064A && code != 0x0640) return true
    }
    return false
}

/**
 * The words of [text] as ayahs are COMPARED FOR SIMILARITY: [normalizeSimilarWord] of each token that is a word (the same split as
 * [normalizedWords]: the text as the screens draw it, the Bismillah of the first ayah cut off). The word indices of `similar.tsv` count
 * these words.
 */
fun similarWords(text: String): NormalizedWords {
    val ranges = ArrayList<IntRange>()
    val words = ArrayList<String>()
    for (range in wordRanges(text)) {
        val word = normalizeSimilarWord(text.substring(range.first, range.last + 1))
        if (word.isEmpty()) continue
        ranges += range
        words += word
    }
    return NormalizedWords(ranges, words)
}
