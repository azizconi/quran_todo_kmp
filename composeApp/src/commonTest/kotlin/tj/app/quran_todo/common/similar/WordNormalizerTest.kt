package tj.app.quran_todo.common.similar

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WordNormalizerTest {
    @Test
    fun harakatAndSignsAreRemoved() {
        // fatha, damma, kasra, shadda, sukun, tanwin, the dagger alef, small high signs, tatweel
        assertEquals("الرحمن", normalizeWord("ٱلرَّحۡمَٰنِ"))
        assertEquals("ربكما", normalizeWord("رَبِّكُمَا"))
        assertEquals("يادم", normalizeWord("يَٰٓـَٔادَمُ"))
        assertEquals("قلنا", normalizeWord("قُلۡنَا۟"))
        assertEquals("حطه", normalizeWord("حِطَّةٌۭ"))
        assertEquals("كتب", normalizeWord("كـِـتَـٰـب"))
    }

    @Test
    fun theLettersOfOneSoundBecomeOne() {
        assertEquals("ا", normalizeWord("أ"))
        assertEquals("ا", normalizeWord("إ"))
        assertEquals("ا", normalizeWord("آ"))
        assertEquals("ا", normalizeWord("ٱ"))
        assertEquals("ي", normalizeWord("ى"))
        assertEquals("ي", normalizeWord("ٮ"))
        assertEquals("ه", normalizeWord("ة"))
        assertEquals("ء", normalizeWord("ؤ"))
        assertEquals("ء", normalizeWord("ئ"))
        assertEquals("ء", normalizeWord("ء"))
    }

    @Test
    fun spellingsOfTheSameWordAreEqual() {
        assertEquals(normalizeWord("ٱلْجَنَّةَ"), normalizeWord("الجنه"))
        assertEquals(normalizeWord("ٱلنَّصَٰرَىٰ"), normalizeWord("النصري"))
        assertEquals(normalizeWord("أَنتَ"), normalizeWord("انت"))
    }

    @Test
    fun theUpperAlefIsRemovedNotTurnedIntoAnAlef() {
        assertEquals("هذه", normalizeWord("هَٰذِهِ"))
    }

    @Test
    fun aTokenThatIsOnlyASignIsEmpty() {
        assertEquals("", normalizeWord("۞"))
        assertEquals("", normalizeWord("ۚ"))
        assertEquals("", normalizeWord("۩"))
        assertEquals("", normalizeWord(""))
    }

    @Test
    fun normalizedWordsKeepTheRangesOfTheText() {
        val text = "وَقُلْنَا ۚ ٱدْخُلُوا"
        val words = normalizedWords(text)
        assertEquals(listOf("وقلنا", "ادخلوا"), words.words)
        assertEquals(words.words.size, words.ranges.size)
        assertEquals("وَقُلْنَا", text.substring(words.ranges[0].first, words.ranges[0].last + 1))
        assertEquals("ٱدْخُلُوا", text.substring(words.ranges[1].first, words.ranges[1].last + 1))
    }

    @Test
    fun theRubSignIsNoWordEvenIfItIsLeftInTheText() {
        val words = normalizedWords("۞ إِنَّ ٱللَّهَ")
        assertEquals(listOf("ان", "الله"), words.words)
        assertTrue(words.ranges.all { it.first > 0 })
    }

    // -- the rule of similarity (M3): the spelling of the mushaf is not a difference --------------------------------------------

    @Test
    fun aDaggerAlefIsARealAlefForSimilarity() {
        // 6:135 "عامل" and 39:39 "عَٰمِل" are one word; the voice normalizer still drops the dagger.
        assertEquals("عامل", normalizeSimilarWord("عَامِل"))
        assertEquals(normalizeSimilarWord("عَامِل"), normalizeSimilarWord("عَٰمِلٌ"))
        assertEquals("عمل", normalizeWord("عَٰمِل"))
        assertEquals("ابراهيم", normalizeSimilarWord("إِبْرَٰهِۦمَ"))
        assertEquals("هاذه", normalizeSimilarWord("هَٰذِهِ"))
        assertEquals("ملك", normalizeSimilarWord("مَلِك"))
        assertEquals("مالك", normalizeSimilarWord("مَٰلِكِ"))
    }

    @Test
    fun aDaggerOnAFinalAlefMaqsuraIsNoLetter() {
        assertEquals("علي", normalizeSimilarWord("عَلَىٰ"))
        assertEquals(normalizeSimilarWord("عَلَى"), normalizeSimilarWord("عَلَىٰ"))
        assertEquals("الهدي", normalizeSimilarWord("ٱلْهُدَىٰ"))
    }

    @Test
    fun aSmallWawOrYehInsideAWordIsALetterAtTheEndItIsDropped() {
        assertEquals("النبيين", normalizeSimilarWord("ٱلنَّبِيِّۦنَ"))
        assertEquals("له", normalizeSimilarWord("لَهُۥ"))
        assertEquals("به", normalizeSimilarWord("بِهِۦ"))
    }

    @Test
    fun theOtherRulesAreTheSameAsTheVoiceNormalizer() {
        for (word in listOf("رَبِّكُمَا", "قُلۡنَا۟", "حِطَّةٌۭ", "كـِـتَـب", "أَنتَ", "فَبِأَىِّ")) {
            assertEquals(normalizeWord(word), normalizeSimilarWord(word), word)
        }
        assertEquals("", normalizeSimilarWord("۞"))
        assertEquals("", normalizeSimilarWord(""))
    }

    @Test
    fun similarWordsSplitTheTextAsNormalizedWordsDo() {
        val text = "۞ إِنَّ ٱللَّهَ عَلَىٰ كُلِّ شَىْءٍ قَدِيرٌ"
        val similar = similarWords(text)
        val voice = normalizedWords(text)
        assertEquals(voice.ranges, similar.ranges)
        assertEquals(listOf("ان", "الله", "علي", "كل", "شيء", "قدير"), similar.words)
    }
}
