package tj.app.quran_todo.common.voice.live

import java.io.File
import kotlin.random.Random
import kotlin.system.measureNanoTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import tj.app.quran_todo.common.voice.PhoneticCheck

/**
 * "Which ayah is being read" (P4) on the real phonetic table: heard texts are made from the table itself (the words of an ayah and the
 * ones after it) with noise (substitutions and deletions of signs), and from the traces of what the model really heard.
 */
class LocatorTest {
    companion object {
        private val table: PhoneticScripts by lazy { PhoneticScripts.parse(tableFile().readText()) }
        val scripts get() = table

        fun tableFile(): File {
            var dir: File? = File("").absoluteFile
            while (dir != null) {
                val f = File(dir, "iosApp/iosApp/Services/Recitation/Resources/quran-phonetics.tsv")
                if (f.exists()) return f
                dir = dir.parentFile
            }
            error("quran-phonetics.tsv not found")
        }
    }

    private val index: QuranIndex by lazy { scripts.index }
    private val locator: Locator by lazy { Locator(index) }

    /** The signs of the words from [surah]:[ayah] word [word] on, over the end of the ayah into the next ones, until [signs] signs. */
    private fun recited(surah: Int, ayah: Int, word: Int = 0, signs: Int = 70): String {
        val out = StringBuilder()
        var o = index.ordinal(surah, ayah)
        var w = word
        while (out.length < signs && o < index.count) {
            val words = scripts.ayah(index.surahOf[o], index.ayahOf[o])!!
            while (w < words.size && out.length < signs) out.append(words[w++])
            w = 0
            o++
        }
        return PhoneticCheck.collapse(out.toString())
    }

    private val alphabet = "ءابتثجحخدذرزسشصضطظعغفقكلمنهويَُِ"

    private fun noisy(text: String, rate: Double, random: Random): String {
        val out = StringBuilder()
        for (c in text) {
            if (random.nextDouble() < rate) {
                if (random.nextBoolean()) continue
                out.append(alphabet[random.nextInt(alphabet.length)])
            } else {
                out.append(c)
            }
        }
        return PhoneticCheck.collapse(out.toString())
    }

    private val surahPlan = { surah: Int -> LocatePlan(listOf(AyahSpan.surah(surah, 286))) }
    private val whole = LocatePlan(listOf(AyahSpan.wholeQuran()))

    private fun assertFound(result: Locator.Result, surah: Int, ayah: Int, what: String): Locator.Found {
        assertIs<Locator.Found>(result, what)
        assertEquals(surah to ayah, result.surah to result.ayah, "$what: found ${result.surah}:${result.ayah} word ${result.word}")
        return result
    }

    @Test
    fun theIndexIsBuiltOnceAndIsFast() {
        val fresh = PhoneticScripts.parse(tableFile().readText())
        var built: QuranIndex? = null
        val millis = measureNanoTime { built = fresh.index } / 1_000_000
        println("LOCATOR index build: $millis ms (${built!!.count} ayahs, ${built!!.text.length} signs)")
        assertEquals(6233, built!!.count) // three ayahs have no script in the table
        val queryNanos = ArrayList<Long>()
        repeat(20) { queryNanos += measureNanoTime { locator.locate(noisy(recited(2, 255), 0.12, Random(it)), whole) } }
        queryNanos.sort()
        println("LOCATOR query (whole Quran, ~70 signs): median ${queryNanos[10] / 1_000_000.0} ms, max ${queryNanos.last() / 1_000_000.0} ms")
        assertTrue(queryNanos[10] < 50_000_000, "median query ${queryNanos[10] / 1e6} ms")
    }

    @Test
    fun findsTheNamedAyahsInTheirSurahWithNoise() {
        val cases = listOf(Triple(2, 285, 0), Triple(2, 255, 0), Triple(18, 110, 0), Triple(36, 1, 0), Triple(36, 12, 3))
        for ((s, a, w) in cases) {
            var ok = 0
            for (seed in 0 until 20) {
                val heard = noisy(recited(s, a, w), 0.12, Random(seed))
                val r = locator.locate(heard, surahPlan(s))
                if (r is Locator.Found && r.surah == s && r.ayah == a) ok++
            }
            println("LOCATOR $s:$a word $w in its surah: $ok/20")
            assertTrue(ok >= 18, "$s:$a $ok/20")
        }
    }

    @Test
    fun findsTheNamedAyahsInTheWholeQuranWithNoise() {
        val cases = listOf(Triple(2, 285, 0), Triple(2, 255, 0), Triple(18, 110, 0), Triple(36, 1, 0))
        for ((s, a, w) in cases) {
            var ok = 0
            for (seed in 0 until 20) {
                val r = locator.locate(noisy(recited(s, a, w, 90), 0.12, Random(seed)), whole)
                if (r is Locator.Found && r.surah == s && r.ayah == a) ok++
            }
            println("LOCATOR $s:$a word $w, whole Quran: $ok/20")
            assertTrue(ok >= 16, "$s:$a $ok/20")
        }
    }

    @Test
    fun startsInTheMiddleOfAnAyahAtTheRightWord() {
        val words = scripts.ayah(2, 255)!!
        val heard = noisy(recited(2, 255, 6), 0.1, Random(3))
        val r = assertFound(locator.locate(heard, surahPlan(2)), 2, 255, "2:255 from word 6")
        assertTrue(r.word in 5..7, "word ${r.word} of ${words.size}")
    }

    @Test
    fun wholeQuranAccuracyOnRandomAyahs() {
        val random = Random(2026)
        var top1 = 0
        var wrong = 0
        var needMore = 0
        val n = 100
        for (i in 0 until n) {
            val o = random.nextInt(index.count)
            val s = index.surahOf[o]
            val a = index.ayahOf[o]
            val w = if (random.nextInt(3) == 0) random.nextInt(maxOf(1, scripts.ayah(s, a)!!.size / 2)) else 0
            val rate = 0.10 + random.nextDouble() * 0.05
            val r = locator.locate(noisy(recited(s, a, w, 90), rate, random), whole)
            when {
                r is Locator.Found && r.surah == s && r.ayah == a -> top1++
                r is Locator.Found -> wrong++
                else -> needMore++
            }
            if (!(r is Locator.Found && r.surah == s && r.ayah == a)) println("LOCATOR miss $s:$a w$w (${scripts.ayah(s, a)!!.size} words, ${scripts.ayah(s, a)!!.joinToString("").length} signs): ${describe(r)}")
        }
        println("LOCATOR whole Quran, $n random ayahs, 10-15% noise: correct $top1, wrong $wrong, no answer $needMore")
        assertTrue(top1 >= 90, "correct $top1")
        assertTrue(wrong <= 2, "wrong $wrong")
    }

    @Test
    fun theRefrainOfArRahmanAsksForMoreAudio() {
        // 55:13 "which of the favours of your Lord": the same words open ayah 16, 18, 21 ...; alone they say nothing about the place
        val heard = noisy(PhoneticCheck.collapse(scripts.ayah(55, 13)!!.joinToString("")), 0.05, Random(1))
        val r = locator.locate(heard, surahPlan(55).let { LocatePlan(it.tiers, minSigns = 10) })
        assertTrue(r !is Locator.Found, "the refrain alone must not lock: $r")
    }

    @Test
    fun theRefrainWithTheAyahBeforeItIsFound() {
        val heard = noisy(recited(55, 14, 0, 120), 0.1, Random(7))
        assertFound(locator.locate(heard, surahPlan(55)), 55, 14, "55:14 and on")
    }

    @Test
    fun theIstiadhaAndTheBismillahAreSetAside() {
        val s = scripts
        val istiadha = "ءَعُۥذُ بِلَاهِ مِنَ لشَيطَانِ لرَجِۦم"
        val basmalah = s.ayah(1, 1)!!.joinToString("")
        val body = noisy(recited(18, 110, 0, 90), 0.1, Random(5))
        val r = locator.locate(PhoneticCheck.collapse(istiadha.replace(" ", "")) + basmalah + body, surahPlan(18))
        assertFound(r, 18, 110, "with the opening words")
        assertTrue((r as Locator.Found).queryStart > 15, "queryStart ${r.queryStart}")
    }

    @Test
    fun noiseAndOtherTextDoNotLock() {
        val random = Random(9)
        var locked = 0
        repeat(50) {
            val junk = buildString { repeat(80) { append(alphabet[random.nextInt(alphabet.length)]) } }
            if (locator.locate(junk, whole) is Locator.Found) locked++
        }
        println("LOCATOR random signs locked $locked/50")
        assertEquals(0, locked)
    }

    @Test
    fun theFatihaFromTheBismillahIsStillTheFatiha() {
        val heard = noisy(recited(1, 1, 0, 120), 0.08, Random(4))
        val r = locator.locate(heard, LocatePlan(listOf(AyahSpan.surah(1, 7))))
        assertFound(r, 1, 1, "Fatiha")
    }

    private fun trace(name: String): String {
        val text = javaClass.classLoader!!.getResourceAsStream("voice/traces/$name.trace")!!.use { it.readBytes().decodeToString() }
        return text.trimEnd().split('\n').first { it.startsWith("final\t") }.split('\t').getOrElse(2) { "" }
    }

    @Test
    fun whatTheModelReallyHeardIsFound() {
        // recorded with the Hisnlabs model from a professional reciter (see TraceReplayTest)
        var ok = 0
        val names = (256..264).map { "baq_$it" to (2 to it) }
        for ((name, place) in names) {
            val heard = trace(name)
            val r = locator.locate(heard, whole)
            val inSurah = locator.locate(heard, surahPlan(2))
            println("LOCATOR trace $name (${heard.length} signs): whole=${describe(r)} surah=${describe(inSurah)}")
            if (r is Locator.Found && r.surah == place.first && r.ayah == place.second) ok++
        }
        println("LOCATOR real traces whole Quran: $ok/${names.size}")
        assertTrue(ok >= 6, "real traces $ok/${names.size}")
    }

    private fun describe(r: Locator.Result): String = when (r) {
        is Locator.Found -> "${r.surah}:${r.ayah}w${r.word} cost %.2f margin %.2f".format(r.cost, r.margin)
        Locator.NeedMore -> "more"
        Locator.NoMatch -> "none"
    }
}
