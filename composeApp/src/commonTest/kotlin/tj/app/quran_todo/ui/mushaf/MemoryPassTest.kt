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
}
