package tj.app.quran_todo.common.voice.live

import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.random.Random
import kotlin.test.Test
import tj.app.quran_todo.common.voice.LogMel
import tj.app.quran_todo.common.voice.WordVerdict

/**
 * Scratch eval, off unless QH_MODEL (the onnx file), QH_PYTHON (a python with numpy + onnxruntime) and QH_FEED (a raw 16 kHz f32 feed)
 * are set: the real model hears the feed through the shared chain (LiveFollower, the stop rule of `VoiceSession`, `finish`) under
 * different tick schedules, and the report (QH_REPORT) says which words were marked wrong, live or at the end. QH_SURAH/QH_FROM/QH_TO pick
 * the passage (default 1:1-1:7). Not a regression test (that is `FatihaEndingGoldenTest`).
 */
class FatihaTickScheduleEvalTest {
    private class ModelProcess(python: String, model: String) : ProbHearing, AutoCloseable {
        private val process = ProcessBuilder(python, File(root(), "scripts/voice_model_server.py").path, model)
            .redirectError(ProcessBuilder.Redirect.INHERIT).start()
        private val out: OutputStream = process.outputStream.buffered()
        private val input: InputStream = process.inputStream.buffered()

        override fun hear(mel: FloatArray, frames: Int): String = ""

        @Synchronized
        override fun logProbs(mel: FloatArray, frames: Int): FloatArray {
            val bytes = ByteBuffer.allocate(4 + frames * LogMel.Mels * 4).order(ByteOrder.LITTLE_ENDIAN)
            bytes.putInt(frames)
            bytes.asFloatBuffer().put(mel, 0, frames * LogMel.Mels)
            bytes.position(4 + frames * LogMel.Mels * 4)
            out.write(bytes.array())
            out.flush()
            val head = ByteArray(4)
            input.readNBytes(head, 0, 4)
            val rows = ByteBuffer.wrap(head).order(ByteOrder.LITTLE_ENDIAN).int
            val body = input.readNBytes(rows * 43 * 4)
            val result = FloatArray(rows * 43)
            ByteBuffer.wrap(body).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer().get(result)
            return result
        }

        override fun close() {
            out.write(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(-1).array())
            out.flush()
            process.waitFor()
        }
    }

    private class Outcome(
        val name: String, val stopAt: Double, val stoppedByRule: Boolean, val liveBad: Set<Int>, val finalBad: List<Int>,
        val shownAt: Map<Int, Double>, val ticks: Int,
    )

    private var heardTail = ""

    private fun run(name: String, hearing: PhonemeHearing, words: List<String>, feed: FloatArray, times: List<Double>, hardEnd: Double): Outcome {
        val follower = LiveFollower(hearing, words)
        var pushed = 0
        var endTicks = 0
        val liveBad = HashSet<Int>()
        val shownAt = HashMap<Int, Double>()
        var stopAt = hardEnd
        var byRule = false
        var ticks = 0
        for (t in times) {
            if (t > hardEnd) break
            val upTo = (Math.floor(t * 10) / 10 * 16000).toInt()
            if (upTo > pushed) {
                follower.push(FloatArray(upTo - pushed) { feed.getOrElse(pushed + it) { 0f } })
                pushed = upTo
            }
            val state = follower.tick()
            ticks++
            state.marks.forEachIndexed { i, m -> if (m == LiveMark.Missed || m == LiveMark.Replaced) liveBad += i }
            shownAt.putIfAbsent(state.shown, t)
            if (state.shown >= words.size) {
                endTicks++
                if (endTicks >= 2 && System.getenv("QH_NOSTOP") == null) { stopAt = t; byRule = true; break }
            } else endTicks = 0
        }
        val final = follower.finish()
        heardTail = final.heard.takeLast(40)
        val bad = final.judgement.verdicts.withIndex().filter { it.value != WordVerdict.Correct }.map { it.index }
        return Outcome(name, stopAt, byRule, liveBad, bad, shownAt, ticks)
    }

    private fun regular(step: Double, from: Double, to: Double) = generateSequence(from) { it + step }.takeWhile { it <= to }.toList()

    @Test
    fun schedules() {
        val python = System.getenv("QH_PYTHON") ?: return
        val modelPath = System.getenv("QH_MODEL") ?: return
        val feedPath = System.getenv("QH_FEED") ?: return
        val report = File(System.getenv("QH_REPORT") ?: "/tmp/qh_schedule_report.txt")
        val surah = System.getenv("QH_SURAH")?.toInt() ?: 1
        val first = System.getenv("QH_FROM")?.toInt() ?: 1
        val last = System.getenv("QH_TO")?.toInt() ?: 7
        val scripts = PhoneticScripts.parse(File(root(), "composeApp/src/androidMain/assets/voice/quran-phonetics.tsv").readText())
        val words = (first..last).flatMap { scripts.ayah(surah, it)!! }
        val raw = File(feedPath).readBytes()
        val feed = FloatArray(raw.size / 4).also { ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer().get(it) }
        val seconds = feed.size / 16000.0
        val filters = File(root(), "voiceproto/src/androidMain/assets/voice/mel-80.bin").readBytes().let {
            FloatArray(it.size / 4).also { f -> ByteBuffer.wrap(it).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer().get(f) }
        }
        val hardEnd = seconds + 25
        val lines = StringBuilder()
        ModelProcess(python, modelPath).use { model ->
            val hearing = PhonemeHearing(model, LogMel(filters))
            val schedules = LinkedHashMap<String, List<Double>>()
            for (phase in listOf(0.0, 0.05, 0.11, 0.17, 0.23)) schedules["regular0.25+$phase"] = regular(0.25, 0.25 + phase, hardEnd)
            schedules["regular0.5"] = regular(0.5, 0.5, hardEnd)
            schedules["regular1.0"] = regular(1.0, 1.0, hardEnd)
            for (seed in 1..(System.getenv("QH_SEEDS")?.toInt() ?: 12)) {
                val rnd = Random(seed)
                var t = 0.0
                schedules["irregular0.25-1.5 seed$seed"] = generateSequence { (t + 0.25 + rnd.nextDouble() * 1.25).also { t = it } }.takeWhile { it <= hardEnd }.toList()
            }
            // a long gap (a loaded machine) shortly before the end of the feed, then regular
            for (gap in listOf(3.0, 5.0, 8.0)) {
                val gapAt = seconds - 12
                schedules["gap${gap}s at ${"%.0f".format(gapAt)}"] = regular(0.25, 0.25, gapAt) + regular(0.25, gapAt + gap, hardEnd)
            }
            for ((name, times) in schedules) {
                val o = run(name, hearing, words, feed, times, hardEnd)
                lines.append("%-34s heard=%s ticks=%3d stop=%6.2f rule=%-5s lastShownAt=%s liveBad=%s finalBad=%s\n".format(
                    o.name, heardTail, o.ticks, o.stopAt, o.stoppedByRule, o.shownAt[words.size]?.let { "%.2f".format(it) } ?: "never",
                    o.liveBad.sorted(), o.finalBad,
                ))
                report.writeText(lines.toString())
            }
        }
    }

    /**
     * Damage check on the real audio (no datasets needed): the feed is read correctly, the expected text is damaged, as `voice_eval_real.py
     * --damage` does: a word put in that was not read (missed), a word changed to another (replaced), a word taken out (extra). Counts how
     * many damaged places the final judgement of the chain flags, and the false errors on the rest, under a few tick schedules.
     */
    @Test
    fun damage() {
        val python = System.getenv("QH_PYTHON") ?: return
        val modelPath = System.getenv("QH_MODEL") ?: return
        val feedPath = System.getenv("QH_FEED") ?: return
        if (System.getenv("QH_DAMAGE") == null) return
        val surah = System.getenv("QH_SURAH")?.toInt() ?: 1
        val first = System.getenv("QH_FROM")?.toInt() ?: 1
        val last = System.getenv("QH_TO")?.toInt() ?: 7
        val scripts = PhoneticScripts.parse(File(root(), "composeApp/src/androidMain/assets/voice/quran-phonetics.tsv").readText())
        val words = (first..last).flatMap { scripts.ayah(surah, it)!! }
        val pool = (1..30).flatMap { scripts.ayah(2, it) ?: emptyList() }.filter { it.length >= 3 }
        val raw = File(feedPath).readBytes()
        val feed = FloatArray(raw.size / 4).also { ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer().get(it) }
        val seconds = feed.size / 16000.0
        val filters = File(root(), "voiceproto/src/androidMain/assets/voice/mel-80.bin").readBytes().let {
            FloatArray(it.size / 4).also { f -> ByteBuffer.wrap(it).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer().get(f) }
        }
        val schedules = listOf("regular0.5" to regular(0.5, 0.5, seconds + 8)) + (1..2).map { seed ->
            val rnd = Random(seed)
            var t = 0.0
            "irregular$seed" to generateSequence { (t + 0.25 + rnd.nextDouble() * 1.25).also { t = it } }.takeWhile { it <= seconds + 8 }.toList()
        }
        val found = HashMap<String, Int>()
        val total = HashMap<String, Int>()
        var falseOther = 0
        var wordsOther = 0
        val rnd = Random(7)
        ModelProcess(python, modelPath).use { model ->
            val hearing = PhonemeHearing(model, LogMel(filters))
            for ((_, times) in schedules) {
                for (i in words.indices step 3) {
                    val cases = listOf(
                        "replaced" to words.toMutableList().also { it[i] = pool[rnd.nextInt(pool.size)] },
                        "missed" to words.toMutableList().also { it.add(i, pool[rnd.nextInt(pool.size)]) },
                        "extra" to words.toMutableList().also { if (i in 1 until words.size - 1) it.removeAt(i) else return@also },
                    )
                    for ((kind, damaged) in cases) {
                        if (kind == "extra" && damaged.size == words.size) continue
                        val follower = LiveFollower(hearing, damaged)
                        var pushed = 0
                        for (t in times) {
                            val upTo = (Math.floor(t * 10) / 10 * 16000).toInt()
                            if (upTo > pushed) {
                                follower.push(FloatArray(upTo - pushed) { feed.getOrElse(pushed + it) { 0f } })
                                pushed = upTo
                            }
                            follower.tick()
                        }
                        val judgement = follower.finish().judgement
                        val bad = judgement.verdicts.withIndex().filter { it.value != WordVerdict.Correct }.map { it.index }.toSet()
                        val hit = if (kind == "extra") judgement.extras.any { it.gap == i } || bad.any { it == i - 1 || it == i } else i in bad
                        val near = if (kind == "extra") setOf(i - 1, i) else setOf(i)
                        total.merge(kind, 1, Int::plus)
                        if (hit) found.merge(kind, 1, Int::plus)
                        falseOther += (bad - near).size
                        wordsOther += damaged.size - near.size
                    }
                }
            }
        }
        val text = total.keys.sorted().joinToString("\n") { "$it: ${found[it] ?: 0}/${total[it]}" } +
            "\nfalse errors elsewhere: $falseOther of $wordsOther words\n"
        File(System.getenv("QH_REPORT") ?: "/tmp/qh_damage.txt").writeText(text)
    }

    /**
     * How soon a word opens: per word the feed time of the tick at which it was first shown, minus the word's start (QH_SCRIBE: the
     * `s` times of a scribe json in word order; else the start on the path of the ayah heard alone). Regular ticks of QH_STEP (0.25 s).
     * Needs QH_LAG=1 and QH_TIMELINE (feed_timeline.json).
     */
    @Test
    fun lag() {
        val python = System.getenv("QH_PYTHON") ?: return
        val modelPath = System.getenv("QH_MODEL") ?: return
        val feedPath = System.getenv("QH_FEED") ?: return
        val timeline = System.getenv("QH_TIMELINE") ?: return
        val surah = System.getenv("QH_SURAH")?.toInt() ?: 1
        val scripts = PhoneticScripts.parse(File(root(), "composeApp/src/androidMain/assets/voice/quran-phonetics.tsv").readText())
        val spans = Regex("\"$surah:(\\d+)\":\\s*\\[\\s*([\\d.]+),\\s*([\\d.]+)").findAll(File(timeline).readText())
            .map { Triple(it.groupValues[1].toInt(), it.groupValues[2].toDouble(), it.groupValues[3].toDouble()) }.toList()
        val ayahWords = spans.map { scripts.ayah(surah, it.first)!! }
        val words = ayahWords.flatten()
        val raw = File(feedPath).readBytes()
        val feed = FloatArray(raw.size / 4).also { ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer().get(it) }
        val filters = File(root(), "voiceproto/src/androidMain/assets/voice/mel-80.bin").readBytes().let {
            FloatArray(it.size / 4).also { f -> ByteBuffer.wrap(it).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer().get(f) }
        }
        val out = StringBuilder()
        ModelProcess(python, modelPath).use { model ->
            val hearing = PhonemeHearing(model, LogMel(filters))
            val starts = DoubleArray(words.size) { Double.NaN }
            val scribe = System.getenv("QH_SCRIBE")
            if (scribe != null) {
                Regex("\"s\":\\s*([\\d.]+)").findAll(File(scribe).readText()).forEachIndexed { i, m -> if (i < starts.size) starts[i] = m.groupValues[1].toDouble() }
            } else {
                var at = 0
                for ((k, span) in spans.withIndex()) {
                    val pcm = feed.copyOfRange((span.second * 16000).toInt(), minOf(feed.size, ((span.third + 0.3) * 16000).toInt()))
                    val heard = hearing.hear(pcm)
                    val r = tj.app.quran_todo.common.voice.ForcedAligner().align(heard.logProbs!!, heard.steps, ayahWords[k].map { tj.app.quran_todo.common.voice.PhonemeClasses.labels(it) })
                    for (i in ayahWords[k].indices) if (r.starts[i] >= 0) starts[at + i] = span.second + (r.starts[i] * 320 - 6400) / 16000.0
                    at += ayahWords[k].size
                }
            }
            val step = System.getenv("QH_STEP")?.toDouble() ?: 0.25
            val follower = LiveFollower(hearing, words)
            val openedAt = DoubleArray(words.size) { Double.NaN }
            var pushed = 0
            var t = step
            var endTicks = 0
            val total = feed.size / 16000.0 + 6
            while (t <= total) {
                val upTo = (Math.floor(t * 10) / 10 * 16000).toInt()
                if (upTo > pushed) {
                    follower.push(FloatArray(upTo - pushed) { feed.getOrElse(pushed + it) { 0f } })
                    pushed = upTo
                }
                val state = follower.tick()
                for (w in 0 until state.shown) if (openedAt[w].isNaN()) openedAt[w] = t
                t += step
            }
            val final = follower.finish()
            val lags = ArrayList<Double>()
            for (w in words.indices) {
                val lag = openedAt[w] - starts[w]
                out.append("%2d %-12s start=%6.2f open=%6.2f lag=%5.2f\n".format(w, words[w], starts[w], openedAt[w], lag))
                if (!lag.isNaN()) lags += lag
            }
            lags.sort()
            out.append("median=%.2f max=%.2f n=%d bad=%s\n".format(lags[lags.size / 2], lags.last(), lags.size,
                final.judgement.verdicts.withIndex().filter { it.value != WordVerdict.Correct }.map { it.index }))
        }
        File(System.getenv("QH_REPORT") ?: "/tmp/qh_lag.txt").writeText(out.toString())
    }

    /** Guards of the early opening: silence, and another ayah read, must open (almost) nothing. Needs QH_GUARDS=dir with fatiha.f32, ikhlas.f32. */
    @Test
    fun guards() {
        val python = System.getenv("QH_PYTHON") ?: return
        val modelPath = System.getenv("QH_MODEL") ?: return
        val dir = System.getenv("QH_GUARDS")?.let { File(it) } ?: return
        val scripts = PhoneticScripts.parse(File(root(), "composeApp/src/androidMain/assets/voice/quran-phonetics.tsv").readText())
        fun floats(f: File) = f.readBytes().let { FloatArray(it.size / 4).also { o -> ByteBuffer.wrap(it).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer().get(o) } }
        val filters = floats(File(root(), "voiceproto/src/androidMain/assets/voice/mel-80.bin"))
        val fatiha = floats(File(dir, "fatiha.f32"))
        val ikhlas = floats(File(dir, "ikhlas.f32"))
        val fatihaWords = (1..7).flatMap { scripts.ayah(1, it)!! }
        val ikhlasWords = (1..4).flatMap { scripts.ayah(112, it)!! }
        val out = StringBuilder()
        ModelProcess(python, modelPath).use { model ->
            val hearing = PhonemeHearing(model, LogMel(filters))
            fun maxShown(name: String, words: List<String>, feed: FloatArray) {
                val follower = LiveFollower(hearing, words)
                var pushed = 0
                var best = 0
                var t = 0.25
                while (t <= feed.size / 16000.0 + 3) {
                    val upTo = (Math.floor(t * 10) / 10 * 16000).toInt()
                    if (upTo > pushed) { follower.push(FloatArray(upTo - pushed) { feed.getOrElse(pushed + it) { 0f } }); pushed = upTo }
                    best = maxOf(best, follower.tick().shown)
                    t += 0.25
                }
                out.append("%-34s max shown %d of %d\n".format(name, best, words.size))
            }
            maxShown("silence 10 s vs fatiha", fatihaWords, FloatArray(160000))
            maxShown("fatiha audio vs ikhlas words", ikhlasWords, fatiha)
            maxShown("ikhlas audio vs fatiha words", fatihaWords, ikhlas)
            maxShown("fatiha audio from 1:2 vs fatiha 1:1-7", fatihaWords, fatiha.copyOfRange((5.5 * 16000).toInt(), fatiha.size))
        }
        File(System.getenv("QH_REPORT") ?: "/tmp/qh_guards.txt").writeText(out.toString())
    }

    /** The model's frames of the last words under several cuts of the audio: marks and losses, the signs with times. */
    @Test
    fun lastWordProbe() {
        val python = System.getenv("QH_PYTHON") ?: return
        val modelPath = System.getenv("QH_MODEL") ?: return
        val feedPath = System.getenv("QH_FEED") ?: return
        val probeFrom = System.getenv("QH_PROBE_FROM")?.toDouble() ?: return
        val surah = System.getenv("QH_SURAH")?.toInt() ?: 1
        val first = System.getenv("QH_FROM")?.toInt() ?: 1
        val last = System.getenv("QH_TO")?.toInt() ?: 7
        val scripts = PhoneticScripts.parse(File(root(), "composeApp/src/androidMain/assets/voice/quran-phonetics.tsv").readText())
        val words = (first..last).flatMap { scripts.ayah(surah, it)!! }
        val raw = File(feedPath).readBytes()
        val feed = FloatArray(raw.size / 4).also { ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer().get(it) }
        val filters = File(root(), "voiceproto/src/androidMain/assets/voice/mel-80.bin").readBytes().let {
            FloatArray(it.size / 4).also { f -> ByteBuffer.wrap(it).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer().get(f) }
        }
        val nTail = System.getenv("QH_PROBE_WORDS")?.toInt() ?: 8
        val tail = words.takeLast(nTail).map { tj.app.quran_todo.common.voice.PhonemeClasses.labels(it) }
        val sb = StringBuilder()
        ModelProcess(python, modelPath).use { model ->
            val hearing = PhonemeHearing(model, LogMel(filters))
            for (end in System.getenv("QH_PROBE_ENDS")!!.split(',').map { it.toDouble() }) {
                val pcm = feed.copyOfRange((probeFrom * 16000).toInt(), minOf(feed.size, (end * 16000).toInt()))
                val heard = hearing.hear(pcm)
                val lp = heard.logProbs!!
                val steps = heard.steps
                System.getenv("QH_DUMP")?.let { d -> File("$d-${probeFrom}-$end.f32").writeBytes(ByteBuffer.allocate(lp.size * 4).order(ByteOrder.LITTLE_ENDIAN).also { b -> b.asFloatBuffer().put(lp) }.array()) }
                val r = tj.app.quran_todo.common.voice.ForcedAligner().align(lp, steps, tail)
                sb.append("end=%.2f steps=%d marks=%s losses=%s\n".format(end, steps, r.marks.takeLast(3), r.losses.takeLast(3).map { "%.2f".format(it) }))
                val runs = StringBuilder()
                var prev = 0
                for (t in 0 until steps) {
                    var best = 0
                    for (c in 1 until 43) if (lp[t * 43 + c] > lp[t * 43 + best]) best = c
                    if (best != 0 && best != prev) {
                        runs.append("%.2f:%s(%.2f) ".format(probeFrom - 0.4 + t * 0.02, tj.app.quran_todo.common.voice.PhonemeClasses.Signs[best - 1], Math.exp(lp[t * 43 + best].toDouble())))
                    }
                    prev = best
                }
                sb.append(runs.takeLast(700)).append("\n")
            }
        }
        File(System.getenv("QH_REPORT") ?: "/tmp/qh_probe.txt").writeText(sb.toString())
    }

    private companion object {
        fun root(): File = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "voiceproto").isDirectory && File(it, "scripts").isDirectory }
    }
}
