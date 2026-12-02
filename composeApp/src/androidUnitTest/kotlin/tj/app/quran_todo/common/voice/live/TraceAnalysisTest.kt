package tj.app.quran_todo.common.voice.live

import java.io.File
import kotlin.test.Test
import tj.app.quran_todo.common.voice.PhoneticCheck
import tj.app.quran_todo.common.voice.WordVerdict

/**
 * Scratch analysis of recorded traces (set QH_TRACES to a folder of `*.trace.tsv`, see `RecitationEvalTests.swift`): false marks of the
 * old and the tuned check on correct recitations, and how many injected mistakes each one finds. Prints a report to QH_REPORT.
 * Not a regression test (that is `TraceReplayTest`).
 */
class TraceAnalysisTest {
    private class Trace(val name: String, val words: List<String>, val heards: List<String>, val finalHeard: String)

    private fun load(file: File): Trace {
        val lines = file.readLines()
        val rows = lines.drop(1).map { it.split('\t') }
        return Trace(
            file.name.removeSuffix(".trace.tsv"), lines[0].split(' '),
            rows.filter { it[0] != "final" }.map { it[3] }, rows.first { it[0] == "final" }[3],
        )
    }

    @Test
    fun analyse() {
        val dir = System.getenv("QH_TRACES")?.let { File(it) } ?: return
        val out = StringBuilder()
        val traces = dir.listFiles { f -> f.name.endsWith(".trace.tsv") }!!.sortedBy { it.name }.map { load(it) }
        var oldFalseLive = 0
        var newFalseLive = 0
        var oldFalseFinal = 0
        var newFalseFinal = 0
        var wordsTotal = 0
        for (t in traces) {
            wordsTotal += t.words.size
            // old live
            var shown = 0
            var verdicts: List<WordVerdict> = emptyList()
            val oldBad = HashSet<Int>()
            for (heard in (if (t.name == "baqara256") emptyList() else t.heards)) {
                val p = PhoneticCheck.follow(t.words, heard)
                if (p.shown >= shown) { shown = p.shown; verdicts = p.verdicts }
                verdicts.forEachIndexed { i, v -> if (v != WordVerdict.Correct) oldBad += i }
            }
            val matcher = LiveMatcher(t.words)
            val newBad = HashSet<Int>()
            for (heard in (if (t.name == "baqara256") emptyList() else t.heards)) {
                matcher.update(heard)
                matcher.marks.forEachIndexed { i, m -> if (m == LiveMark.Missed || m == LiveMark.Replaced) newBad += i }
            }
            val oldFinal = PhoneticCheck.judge(t.words, t.finalHeard).verdicts.withIndex().filter { it.value != WordVerdict.Correct }.map { it.index }
            val newJ = PhoneticCheck.judge(t.words, t.finalHeard, PhoneticCheck.Options.Tuned)
            val newFinal = newJ.verdicts.withIndex().filter { it.value != WordVerdict.Correct }.map { it.index }
            oldFalseLive += oldBad.size; newFalseLive += newBad.size; oldFalseFinal += oldFinal.size; newFalseFinal += newFinal.size
            out.append("${t.name}: words=${t.words.size} liveFalse old=${oldBad.sorted()} new=${newBad.sorted()} finalFalse old=$oldFinal new=$newFinal extras old=${PhoneticCheck.judge(t.words, t.finalHeard).extras.size} new=${newJ.extras.size}\n")
        }
        out.append("TOTAL words=$wordsTotal liveFalse old=$oldFalseLive new=$newFalseLive finalFalse old=$oldFalseFinal new=$newFalseFinal\n\n")

        for (th in listOf(0.34, 0.40, 0.44, 0.50, 0.60)) {
            val options = PhoneticCheck.Options(th, 2, true)
            var live = 0
            var fin = 0
            var replaceTry = 0; var replaceHit = 0; var skipHit = 0; var extraTry = 0; var extraHit = 0
            for (t in traces) {
                val matcher = LiveMatcher(t.words, options)
                val bad = HashSet<Int>()
                for (heard in (if (t.name == "baqara256") emptyList() else t.heards)) {
                    matcher.update(heard)
                    matcher.marks.forEachIndexed { i, m -> if (m == LiveMark.Missed || m == LiveMark.Replaced) bad += i }
                }
                live += bad.size
                fin += PhoneticCheck.judge(t.words, t.finalHeard, options).verdicts.count { it != WordVerdict.Correct }
                if (t.name == "baqara256") continue
                val n = t.words.size
                for (i in 0 until n) {
                    val other = t.words.firstOrNull { it != t.words[i] && it.first() != t.words[i].first() } ?: continue
                    replaceTry++
                    if (PhoneticCheck.judge(t.words.toMutableList().also { it[i] = other }, t.finalHeard, options).verdicts[i] != WordVerdict.Correct) replaceHit++
                    if (PhoneticCheck.judge(t.words.toMutableList().also { it.add(i, "قَدَرَ") }, t.finalHeard, options).verdicts[i] != WordVerdict.Correct) skipHit++
                    if (n > 2) {
                        extraTry++
                        val k = PhoneticCheck.judge(t.words.toMutableList().also { it.removeAt(i) }, t.finalHeard, options)
                        if (k.extras.isNotEmpty() || k.verdicts.any { it != WordVerdict.Correct }) extraHit++
                    }
                }
            }
            out.append("sweep threshold=$th liveFalse=$live finalFalse=$fin replaced=$replaceHit/$replaceTry skipped=$skipHit/$replaceTry extra=$extraHit/$extraTry\n")
        }
        out.append("\n")

        // Injected mistakes, on the recordings of one ayah or one short passage.
        for ((label, options) in listOf("reference" to PhoneticCheck.Options.Reference, "tuned" to PhoneticCheck.Options.Tuned)) {
            var replaceTry = 0; var replaceHit = 0
            var skipTry = 0; var skipHit = 0
            var extraTry = 0; var extraHit = 0
            for (t in traces.filter { it.name != "baqara256" }) {
                val n = t.words.size
                for (i in 0 until n) {
                    // the reciter says another word than the text has
                    val other = t.words.firstOrNull { it != t.words[i] && it.first() != t.words[i].first() } ?: continue
                    val replaced = t.words.toMutableList().also { it[i] = other }
                    replaceTry++
                    if (PhoneticCheck.judge(replaced, t.finalHeard, options).verdicts[i] != WordVerdict.Correct) replaceHit++
                    // the reciter skips a word: the text has one more
                    val longer = t.words.toMutableList().also { it.add(i, "قَدَرَ") }
                    skipTry++
                    val j = PhoneticCheck.judge(longer, t.finalHeard, options)
                    if (j.verdicts[i] != WordVerdict.Correct) skipHit++
                    // the reciter says an extra word: the text has one less
                    if (n > 2) {
                        val shorter = t.words.toMutableList().also { it.removeAt(i) }
                        extraTry++
                        val k = PhoneticCheck.judge(shorter, t.finalHeard, options)
                        if (k.extras.isNotEmpty() || k.verdicts.any { it != WordVerdict.Correct }) extraHit++
                    }
                }
            }
            out.append("$label: replaced $replaceHit/$replaceTry skipped $skipHit/$skipTry extra $extraHit/$extraTry\n")
        }

        // Delay of a confirmed mistake on the live check: ticks between the reciter reaching a (replaced) word and its mark.
        val delays = ArrayList<Int>()
        var notFound = 0
        for (t in traces.filter { it.name != "baqara256" && it.words.size >= 9 }) {
            for (i in t.words.indices step 3) {
                val other = t.words.firstOrNull { it != t.words[i] && it.first() != t.words[i].first() } ?: continue
                val replaced = t.words.toMutableList().also { it[i] = other }
                val matcher = LiveMatcher(replaced)
                var reached = -1
                var marked = -1
                t.heards.forEachIndexed { tick, heard ->
                    matcher.update(heard)
                    if (reached < 0 && matcher.shown > i + 1) reached = tick
                    if (marked < 0 && matcher.marks.getOrNull(i).let { it == LiveMark.Missed || it == LiveMark.Replaced }) marked = tick
                }
                if (marked < 0) notFound++ else delays += marked - maxOf(reached, 0)
            }
        }
        out.append("live mark delay (ticks after the next word was shown): n=${delays.size} notMarked=$notFound median=${delays.sorted().getOrNull(delays.size / 2)} max=${delays.maxOrNull()}\n")
        File(System.getenv("QH_REPORT") ?: "/private/tmp/qh-trace-report.txt").writeText(out.toString())
    }
}
