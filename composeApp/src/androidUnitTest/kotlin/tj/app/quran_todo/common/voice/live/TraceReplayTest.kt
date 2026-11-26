package tj.app.quran_todo.common.voice.live

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import tj.app.quran_todo.common.voice.PhoneticCheck
import tj.app.quran_todo.common.voice.WordVerdict

/**
 * Regression of the live check (M2) on what the phoneme model really heard: traces recorded with `RecitationEvalTests.swift` on the
 * simulator (ONNX Runtime, the Hisnlabs model) from recordings of a professional reciter (Fatiha, Al-Baqarah 2:256-264), packed by
 * `scripts/voice_trace_pack.py` (heard scripts only, no audio). Every word of them is read correctly, so any mark on a word is a false one.
 */
class TraceReplayTest {
    private class Trace(val name: String, val words: List<String>, val heards: List<String>, val finalHeard: String)

    private fun load(name: String): Trace {
        val text = javaClass.classLoader!!.getResourceAsStream("voice/traces/$name.trace")!!.use { it.readBytes().decodeToString() }
        val lines = text.trimEnd().split('\n')
        var previous = ""
        val heards = ArrayList<String>()
        var final = ""
        for (line in lines.drop(1)) {
            val f = line.split('\t')
            if (f[0] == "final") { final = f.getOrElse(2) { "" }; continue }
            previous = previous.take(f[1].toInt()) + f.getOrElse(2) { "" }
            heards += previous
        }
        return Trace(name, lines[0].split(' '), heards, final)
    }

    private val ayahTraces = (256..264).map { "baq_$it" } + (1..7).map { "fatiha_$it" } + "fatiha"

    private fun falseLiveMarks(t: Trace, options: PhoneticCheck.Options = PhoneticCheck.Options.Tuned): Set<Int> {
        val matcher = LiveMatcher(t.words, options)
        val bad = HashSet<Int>()
        for (heard in t.heards) {
            matcher.update(heard)
            matcher.marks.forEachIndexed { i, m -> if (m == LiveMark.Missed || m == LiveMark.Replaced) bad += i }
        }
        return bad
    }

    @Test
    fun theFatihaHasNoFalseMarkAnyMore() {
        // Before M2: the model heard the end of ayah 5 again at the start of ayah 6 and word 16 was marked wrong.
        val t = load("fatiha")
        assertTrue(PhoneticCheck.judge(t.words, t.finalHeard).verdicts.any { it != WordVerdict.Correct }, "the reference rule still marks it")
        assertEquals(emptySet(), falseLiveMarks(t), "live")
        assertTrue(PhoneticCheck.judge(t.words, t.finalHeard, PhoneticCheck.Options.Tuned).verdicts.all { it == WordVerdict.Correct }, "final")
    }

    @Test
    fun correctRecitationsGetFewFalseMarks() {
        var words = 0
        var live = 0
        var final = 0
        for (name in ayahTraces) {
            val t = load(name)
            words += t.words.size
            live += falseLiveMarks(t).size
            val judgement = PhoneticCheck.judge(t.words, t.finalHeard, PhoneticCheck.Options.Tuned)
            final += judgement.verdicts.count { it != WordVerdict.Correct }
            assertTrue(judgement.extras.isEmpty(), "extras in $name")
        }
        println("false marks: live $live, final $final of $words words")
        // One word of Al-Baqarah 2:264 is really misheard by the model ("tur" is not written down): it stays in the live check.
        assertTrue(live <= 1, "live false marks: $live")
        assertEquals(0, final, "final false marks")
        assertTrue(words > 250)
    }

    @Test
    fun theLongRecitationOfFiveMinutesHasOneFalseWordInTheFinalJudgement() {
        val t = load("baqara256")
        assertEquals(294, t.words.size)
        val judgement = PhoneticCheck.judge(t.words, t.finalHeard, PhoneticCheck.Options.Tuned)
        val bad = judgement.verdicts.withIndex().filter { it.value != WordVerdict.Correct }.map { it.index }
        assertTrue(bad.size <= 1, "false marks at $bad")
        assertTrue(judgement.extras.isEmpty())
    }

    @Test
    fun mistakesAreStillFound() {
        var tried = 0
        var replaced = 0
        var skipped = 0
        var extra = 0
        for (name in ayahTraces) {
            val t = load(name)
            val n = t.words.size
            for (i in 0 until n) {
                val other = t.words.firstOrNull { it != t.words[i] && it.first() != t.words[i].first() } ?: continue
                tried++
                // the reciter says another word than the text has
                val swapped = t.words.toMutableList().also { it[i] = other }
                if (PhoneticCheck.judge(swapped, t.finalHeard, PhoneticCheck.Options.Tuned).verdicts[i] != WordVerdict.Correct) replaced++
                // the reciter skips a word: the text has one more
                val longer = t.words.toMutableList().also { it.add(i, "قَدَرَ") }
                if (PhoneticCheck.judge(longer, t.finalHeard, PhoneticCheck.Options.Tuned).verdicts[i] != WordVerdict.Correct) skipped++
                // the reciter says an extra word: the text has one less
                if (n > 2) {
                    val shorter = t.words.toMutableList().also { it.removeAt(i) }
                    val j = PhoneticCheck.judge(shorter, t.finalHeard, PhoneticCheck.Options.Tuned)
                    if (j.extras.isNotEmpty() || j.verdicts.any { it != WordVerdict.Correct }) extra++
                }
            }
        }
        println("found: replaced $replaced, skipped $skipped, extra $extra of $tried")
        assertTrue(replaced >= tried * 0.94, "replaced $replaced of $tried")
        assertTrue(skipped >= tried * 0.99, "skipped $skipped of $tried")
        assertTrue(extra >= tried * 0.93, "extra $extra of $tried")
    }

    @Test
    fun aReplacedWordIsMarkedAfterTwoTicksOnTheLiveCheck() {
        val t = load("fatiha")
        val i = 10
        val swapped = t.words.toMutableList().also { it[i] = "قَدَرَ" }
        val matcher = LiveMatcher(swapped)
        var reached = -1
        var marked = -1
        t.heards.forEachIndexed { tick, heard ->
            matcher.update(heard)
            if (reached < 0 && matcher.shown > i + 1) reached = tick
            if (marked < 0 && matcher.marks.getOrNull(i).let { it == LiveMark.Missed || it == LiveMark.Replaced }) marked = tick
        }
        assertTrue(marked >= 0, "never marked")
        assertTrue(marked - reached <= 3, "marked $marked, the next word was shown at $reached")
    }
}
