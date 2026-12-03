package tj.app.quran_todo.ui.mushaf

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import tj.app.quran_todo.common.mushaf.AyahKey
import tj.app.quran_todo.common.voice.live.LiveMark

class MemoryPassTest {
    private val a = AyahKey(112, 1)
    private val b = AyahKey(112, 2)
    private val c = AyahKey(112, 3)

    private fun pass(shown: Int, marks: List<LiveMark> = emptyList(), finished: Boolean = false): MemoryPass {
        val start = MemoryPass(1, listOf(MemoryItem(a, 0, 0, listOf("x", "y", "z")), MemoryItem(b, 0, 0), MemoryItem(c, 0, 0)))
        val scripts = mapOf(a to listOf("q", "h", "a"), b to listOf("l", "s"), c to listOf("l", "y", "l"))
        return start.withWords { scripts[it] }.first.copy(shown = shown, marks = marks, finished = finished)
    }

    @Test
    fun wordsAreLaidOutInOrder() {
        val (laid, words) = MemoryPass(1, listOf(MemoryItem(a, 0, 0), MemoryItem(b, 0, 0))).withWords {
            if (it == a) listOf("1", "2", "3") else listOf("4", "5")
        }
        assertEquals(listOf("1", "2", "3", "4", "5"), words)
        assertEquals(listOf(0, 3), laid.items.map { it.start })
    }

    @Test
    fun anAyahOpensWithItsLastWord() {
        val p = pass(shown = 4)
        assertEquals(mapOf(a to MemoryLook.Open, b to MemoryLook.Current, c to MemoryLook.Waiting), p.looks())
        assertEquals(mapOf(b to 1), p.openWords())
        assertEquals(0.5f, p.currentProgress)
        assertEquals(a, p.lastRevealed)
    }

    @Test
    fun mistakesOfTheCurrentAyahAreOnlyTheSaidWords() {
        val marks = listOf(LiveMark.Correct, LiveMark.Missed, LiveMark.Correct, LiveMark.Replaced, LiveMark.Missed)
        val p = pass(shown = 4, marks = marks)
        assertEquals(listOf(MemoryMistake(1, missed = true)), p.mistakes(a))
        assertEquals(listOf(MemoryMistake(0, missed = false)), p.mistakes(b))
        assertEquals(2, p.mistakeCount)
        assertEquals(setOf(1) to 3, p.flagged()[a])
    }

    @Test
    fun theEndOpensEverything() {
        val p = pass(shown = 8, finished = true)
        assertNull(p.current)
        assertEquals(setOf(MemoryLook.Open), p.looks().values.toSet())
    }

    @Test
    fun beforeTheWordsAreKnownTheFirstAyahIsCurrent() {
        val p = MemoryPass(1, listOf(MemoryItem(a, 0, 0), MemoryItem(b, 0, 0)))
        assertEquals(mapOf(a to MemoryLook.Current, b to MemoryLook.Waiting), p.looks())
    }

    @Test
    fun textsThatDoNotLineUpAreDropped() {
        val (laid, _) = MemoryPass(1, listOf(MemoryItem(a, 0, 0, listOf("x", "y")))).withWords { listOf("1", "2", "3") }
        assertEquals(emptyList(), laid.items.single().texts)
    }

    @Test
    fun aPageStartsFromTheChosenAyah() {
        val all = MemoryPass.ayahsOf(1, null)
        assertEquals(AyahKey(1, 1), all.first())
        assertEquals(7, all.size)
        assertEquals(listOf(AyahKey(1, 6), AyahKey(1, 7)), MemoryPass.ayahsOf(1, AyahKey(1, 6)))
    }

    @Test
    fun aSessionToTheEndOfTheSurahCoversItsPages() {
        // Al-Mulk (67) is on pages 562-564.
        val pass = MemoryPass.start(562, AyahKey(67, 1), MemoryEnd.Surah, emptyMap())
        assertEquals(30, pass.items.size)
        assertEquals(AyahKey(67, 30), pass.items.last().key)
        assertEquals(562, pass.firstPage)
        assertEquals(564, pass.lastPage)
        assertEquals(true, pass.covers(563))
        assertEquals(false, pass.covers(561))
        assertEquals(setOf(562, 563, 564), pass.items.map { it.page }.toSet())
    }

    @Test
    fun aSessionToTheEndOfTheJuzStopsAtItsLastAyah() {
        val keys = MemoryPass.ayahsFrom(AyahKey(77, 40), MemoryEnd.Juz)
        assertEquals(AyahKey(77, 40), keys.first())
        assertEquals(AyahKey(77, 50), keys.last())
        assertEquals(listOf(AyahKey(1, 6), AyahKey(1, 7)), MemoryPass.ayahsFrom(AyahKey(1, 6), MemoryEnd.Page))
    }

    @Test
    fun aPageIsDoneWhenItsAyahsAreOpen() {
        val items = listOf(MemoryItem(a, 0, 2, page = 10), MemoryItem(b, 2, 2, page = 10), MemoryItem(c, 4, 2, page = 11))
        val pass = MemoryPass(10, items, shown = 4)
        assertEquals(true, pass.pageDone(10))
        assertEquals(false, pass.pageDone(11))
        assertEquals(11, pass.currentPage)
        val more = pass.withTexts(mapOf(c to listOf("x", "y"), a to listOf("only one")))
        assertEquals(listOf("x", "y"), more.items[2].texts)
        assertEquals(emptyList(), more.items[0].texts)
    }

    @Test
    fun aHintOpensTheNextWordAndIsShownApart() {
        // a: words 0-2, b: 3-4, c: 5-7; the reciter has said 4 words (b is current, its first word heard).
        val p = pass(shown = 4)
        assertEquals(4, p.nextHint)
        val hinted = p.copy(hinted = setOf(4))
        assertEquals(mapOf(b to 2), hinted.openWords())
        assertEquals(5, hinted.nextHint)
        assertEquals(setOf(1), hinted.hints(b))
        assertEquals(1, hinted.hintCount)
        assertEquals(listOf(b), hinted.hardAyahs)
        // A hinted word that was also wrong counts as a mistake only.
        val marks = listOf(LiveMark.Correct, LiveMark.Correct, LiveMark.Correct, LiveMark.Correct, LiveMark.Missed)
        val both = pass(shown = 5, marks = marks).copy(hinted = setOf(4))
        assertEquals(emptySet(), both.hints(b))
        assertEquals(listOf(b), both.hardAyahs)
        assertNull(pass(shown = 8, finished = true).nextHint)
    }

    @Test
    fun aRepeatPassHoldsOnlyTheGivenAyahs() {
        val keys = listOf(AyahKey(67, 3), AyahKey(67, 15))
        val p = MemoryPass.of(keys, emptyMap())
        assertEquals(keys, p.items.map { it.key })
        assertEquals(562, p.firstPage)
        assertEquals(563, p.lastPage)
    }

    @Test
    fun theFirstLetterSkipsTheMarks() {
        assertEquals("\u0642", MemoryVeils.firstLetter("\u0642\u064F\u0644\u0652"))
        assertEquals("\u0671", MemoryVeils.firstLetter("\u0671\u0644\u0644\u0651\u064E\u0647\u0650"))
        assertEquals("\u0623", MemoryVeils.firstLetter("\u0640\u0623\u064E\u062D\u064E\u062F\u064C"))
        assertEquals("", MemoryVeils.firstLetter("\u06DE"))
        assertEquals(MemoryVeil.Blank, MemoryVeil.of("blank"))
        assertEquals(MemoryVeil.Outline, MemoryVeil.of(null))
        val prefs = MemoryPrefs(tj.app.quran_todo.ui.platform.MemoryKeyValueStore())
        prefs.veil = MemoryVeil.FirstLetters
        assertEquals(MemoryVeil.FirstLetters, prefs.veil)
    }

    @Test
    fun partsAreTheJudgedAyahsWithTheirHardOnes() {
        assertEquals(emptyList(), pass(shown = 2).parts())
        // a read clean, b with a mistake, c not reached yet.
        val marks = listOf(LiveMark.Correct, LiveMark.Correct, LiveMark.Correct, LiveMark.Missed, LiveMark.Correct)
        assertEquals(listOf(PageCheckPart(112, 1, 2, setOf(2))), pass(shown = 5, marks = marks).parts())
        // Finished: all three, the hinted word of c makes it hard too.
        val done = pass(shown = 8, marks = marks + List(3) { LiveMark.Correct }, finished = true).copy(hinted = setOf(6))
        assertEquals(listOf(PageCheckPart(112, 1, 3, setOf(2, 3))), done.parts())
    }

    @Test
    fun partsBreakAtAGapAndAtANewSurah() {
        val keys = listOf(AyahKey(2, 5), AyahKey(2, 7), AyahKey(2, 8), AyahKey(3, 1))
        val (laid, _) = MemoryPass.of(keys, emptyMap()).withWords { listOf("w") }
        val parts = laid.copy(shown = 4, finished = true).parts()
        assertEquals(
            listOf(PageCheckPart(2, 5, 5, emptySet()), PageCheckPart(2, 7, 8, emptySet()), PageCheckPart(3, 1, 1, emptySet())),
            parts,
        )
    }

    @Test
    fun aRangeRunsAcrossSurahsAndIsEmptyBackwards() {
        assertEquals(listOf(AyahKey(113, 5), AyahKey(114, 1), AyahKey(114, 2)), MemoryPass.ayahsBetween(AyahKey(113, 5), AyahKey(114, 2)))
        assertEquals(emptyList(), MemoryPass.ayahsBetween(AyahKey(2, 10), AyahKey(2, 9)))
        assertEquals(3, MemoryPass.range(AyahKey(2, 1), AyahKey(2, 3), emptyMap()).items.size)
    }
}
