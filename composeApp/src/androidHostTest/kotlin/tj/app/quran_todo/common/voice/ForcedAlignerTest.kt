package tj.app.quran_todo.common.voice

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * [ForcedAligner] against `align_cases.txt`, made by `scripts/voice_align_ref.py golden` from real log-probabilities of the model
 * (three correct recitations of Surah Al-Ikhlas, the text as read, damaged and another ayah, judged whole and as a prefix).
 */
class ForcedAlignerTest {
    private class Case(
        val name: String,
        val frames: Int,
        val prefix: Boolean,
        val words: List<String>,
        val marks: List<String>,
        val extras: List<String>,
        val losses: List<String>,
    )

    private class Clip(val id: String, val steps: Int, val logProbs: FloatArray, val cases: List<Case>)

    private fun clips(): List<Clip> {
        val text = javaClass.classLoader!!.getResourceAsStream("voice/align_cases.txt")!!.use { it.readBytes().decodeToString() }
        val out = ArrayList<Clip>()
        var id = ""
        var steps = 0
        var lp = FloatArray(0)
        var cases = ArrayList<Case>()
        var fields = HashMap<String, String>()
        fun list(key: String) = fields[key].orEmpty().split(' ').filter { it.isNotEmpty() }
        for (line in text.lineSequence()) {
            if (line.startsWith("#") || line.isEmpty()) continue
            val key = line.substringBefore('\t')
            val value = line.substringAfter('\t', "")
            when (key) {
                "clip" -> {
                    if (id.isNotEmpty()) out += Clip(id, steps, lp, cases)
                    id = value.substringBefore('\t')
                    steps = value.substringAfter('\t').toInt()
                    cases = ArrayList()
                }
                "lp" -> lp = value.split(' ').map { it.toFloat() }.toFloatArray()
                "end" -> {
                    val head = fields.getValue("case").split('\t')
                    cases += Case(head[0], head[1].toInt(), head[2] == "1", list("words"), list("marks"), list("extras"), list("losses"))
                    fields = HashMap()
                }
                else -> fields[key] = value
            }
        }
        if (id.isNotEmpty()) out += Clip(id, steps, lp, cases)
        return out
    }

    private fun name(mark: ForcedAligner.Mark) = when (mark) {
        ForcedAligner.Mark.Ok -> "ok"
        ForcedAligner.Mark.Unsure -> "unsure"
        ForcedAligner.Mark.Missed -> "missed"
        ForcedAligner.Mark.Replaced -> "replaced"
    }

    @Test
    fun theAlignerAgreesWithThePythonReference() {
        val clips = clips()
        assertEquals(3, clips.size)
        val aligner = ForcedAligner()
        var cases = 0
        for (clip in clips) {
            assertEquals(clip.steps * PhonemeClasses.Count, clip.logProbs.size, clip.id)
            for (case in clip.cases) {
                val label = "${clip.id} ${case.name}"
                val part = clip.logProbs.copyOf(case.frames * PhonemeClasses.Count)
                val result = aligner.align(part, case.frames, case.words.map { PhonemeClasses.labels(it) }, case.prefix)
                assertEquals(case.marks, result.marks.map { name(it) }, label)
                assertEquals(case.extras, result.extras.map { "${it.gap}:${it.signs}" }, label)
                case.losses.forEachIndexed { index, expected ->
                    val actual = result.losses[index]
                    if (expected == "nan") {
                        assertTrue(actual.isNaN(), "$label loss $index: $actual")
                    } else {
                        assertTrue(abs(actual - expected.toDouble()) < 1e-4, "$label loss $index: $actual, expected $expected")
                    }
                }
                cases++
            }
        }
        assertEquals(30, cases)
    }

    /** Log-probabilities of a model that is sure of every frame: each sign of [script] for two frames, then a blank. */
    private fun sure(script: String): Pair<FloatArray, Int> {
        val frames = ArrayList<Int>()
        repeat(5) { frames += 0 }
        for (c in script) {
            if (c == ' ') {
                repeat(3) { frames += 0 }
                continue
            }
            val label = PhonemeClasses.labels(c.toString()).single()
            frames += label
            frames += label
            frames += 0
        }
        repeat(5) { frames += 0 }
        val lp = FloatArray(frames.size * PhonemeClasses.Count) { -20f }
        frames.forEachIndexed { t, label -> lp[t * PhonemeClasses.Count + label] = 0f }
        return lp to frames.size
    }

    @Test
    fun aClearReadingIsAllOkAndAMissingWordIsMissed() {
        val words = listOf("قُل", "هُوَ", "لَاهُ", "ءَحَدڇ")
        val (lp, steps) = sure(words.joinToString(" "))
        val aligner = ForcedAligner()
        val all = aligner.align(lp, steps, words.map { PhonemeClasses.labels(it) })
        assertEquals(List(4) { ForcedAligner.Mark.Ok }, all.marks)
        assertTrue(all.extras.isEmpty())

        val (short, shortSteps) = sure(listOf(words[0], words[1], words[3]).joinToString(" "))
        val missing = aligner.align(short, shortSteps, words.map { PhonemeClasses.labels(it) })
        assertEquals(listOf(ForcedAligner.Mark.Ok, ForcedAligner.Mark.Ok, ForcedAligner.Mark.Missed, ForcedAligner.Mark.Ok), missing.marks)
    }

    @Test
    fun aPrefixShowsOnlyTheFinishedWords() {
        val words = listOf("قُل", "هُوَ", "لَاهُ", "ءَحَدڇ")
        val (lp, steps) = sure(listOf(words[0], words[1]).joinToString(" "))
        val result = ForcedAligner().align(lp, steps, words.map { PhonemeClasses.labels(it) }, prefix = true)
        assertEquals(listOf(ForcedAligner.Mark.Ok, ForcedAligner.Mark.Ok), result.marks)
    }

    @Test
    fun greedyDecodingDropsBlanksAndRepeats() {
        val (lp, steps) = sure("قُل")
        assertEquals("قُل", PhonemeClasses.greedy(lp, steps))
    }
}
