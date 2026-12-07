package tj.app.quran_todo.common.voice

/**
 * The signs of the phoneme model (Hisnlabs/tajweed-v2) as classes of its output: class 0 is the CTC blank, class i is [Signs] at i - 1
 * (the order of the model's config.json). Built from code points so that no editor can mangle them.
 */
object PhonemeClasses {
    val Signs: List<Char> = intArrayOf(
        0x0621, 0x0628, 0x062A, 0x062B, 0x062C, 0x062D, 0x062E, 0x062F, 0x0630, 0x0631, 0x0632, 0x0633, 0x0634, 0x0635,
        0x0636, 0x0637, 0x0638, 0x0639, 0x063A, 0x0641, 0x0642, 0x0643, 0x0644, 0x0645, 0x0646, 0x0647, 0x0648, 0x064A,
        0x0627,
        0x06E6, 0x06E5, 0x064E, 0x064F, 0x0650, 0x06EA, 0x0640, 0x0672, 0x0687, 0x06BA, 0x06FE, 0x06DC, 0x0619,
    ).map { it.toChar() }

    /** The blank and the signs. */
    const val Count = 43

    /**
     * The class of the closing sign of a pause (ڇ, U+0687), which ends a word before a stop. The model writes it only when it hears more
     * after the pause: with silence after the last word of a passage it stays out (measured: "...ءَحَد" and nothing else for 4 s), so the
     * live check must not wait for it (see [ForcedAligner.align], `prefix`).
     */
    val StopClass: Int = Signs.indexOf(0x0687.toChar()) + 1

    private val classOf: Map<Char, Int> = Signs.withIndex().associate { (index, sign) -> sign to index + 1 }

    /** The classes of a word of the phonetic script ("-", a word without a sound of its own, has none). Unknown signs are left out. */
    fun labels(word: String): IntArray =
        if (word == "-") IntArray(0) else word.mapNotNull { classOf[it] }.toIntArray()

    /**
     * Greedy CTC decoding: the best class of each of the [steps] rows of [logProbs] ([Count] values a row), repeats and blanks dropped.
     */
    fun greedy(logProbs: FloatArray, steps: Int): String {
        val classes = if (steps > 0) logProbs.size / steps else Count
        val out = StringBuilder()
        var previous = 0
        for (t in 0 until steps) {
            val base = t * classes
            var best = 0
            var bestValue = logProbs[base]
            for (c in 1 until classes) {
                if (logProbs[base + c] > bestValue) {
                    bestValue = logProbs[base + c]
                    best = c
                }
            }
            if (best != 0 && best != previous && best <= Signs.size) out.append(Signs[best - 1])
            previous = best
        }
        return out.toString()
    }
}

/**
 * The recitation check by forced alignment (VOICE_ACCURACY_PLAN step 2; the same rules as `scripts/voice_align_ref.py`, keep the two in
 * step, `ForcedAlignerTest` compares them on cases that script made).
 *
 * The greedy check ([PhoneticCheck]) lets the model write down what it heard and compares letters. This one keeps the model's
 * log-probabilities and asks whether the *expected* word is there: a Viterbi path through the expected words (CTC: sign, blank, sign;
 * a sign may come again after a blank, which is how the model writes a long sound) where a word may be skipped (a price per word and
 * per sign) and foreign sound may stand between two words (a filler that pays [Params.filler] for every frame in which it hears a
 * sign). Every word then gets a loss: what the path gave up in the word's frames against the best class of each frame, per sign of the
 * word. A small loss is a word that was read, a big one a word that was not; in between the check is [Mark.Unsure] and shows nothing.
 *
 * Not thread-safe (the buffers are kept between runs); one aligner per follower.
 */
class ForcedAligner(private val params: Params = Params.Default) {
    class Params(
        /** Nats to skip a word ... */
        val skipBase: Double,
        /** ... plus this for every sign of the word. */
        val skipPerSign: Double,
        /** Nats for every frame of foreign sound (a sign, not the blank) between two words. */
        val filler: Double,
        /** A loss per sign at or below this: the word was read. */
        val okLoss: Double,
        /** At or above this: it was not. Between the two: unsure (shown as read). */
        val badLoss: Double,
        /** Foreign signs between two words that make an extra word. */
        val extraFrames: Int,
        /** Foreign signs next to a skipped word that make it replaced, not missed. */
        val replaceFrames: Int,
        /**
         * Another passage was read: when fewer words than this share are [Mark.Ok] and the mean loss of the heard words is above
         * [passageLoss], the unsure words are not given the benefit of the doubt (they become replaced). Whole passages only.
         */
        val passageOkShare: Double,
        val passageLoss: Double,
    ) {
        companion object {
            val Default = Params(
                skipBase = 8.0, skipPerSign = 4.0, filler = 5.0, okLoss = 2.0, badLoss = 5.0, extraFrames = 3, replaceFrames = 2,
                passageOkShare = 0.3, passageLoss = 5.0,
            )
        }
    }

    enum class Mark { Ok, Unsure, Missed, Replaced }

    class Result(
        /** One mark a word (with a prefix: the words the reciter has finished). */
        val marks: List<Mark>,
        /** Foreign sound between words (gap = the number of words before it); empty for a prefix. */
        val extras: List<PhoneticCheck.Extra>,
        /** The loss per sign of every word of the text; NaN for a skipped word or one the path never reached. */
        val losses: DoubleArray,
        /** The last frame of every word on the path; -1 for a skipped word, one the path never reached, or one without sound. */
        val ends: IntArray = IntArray(losses.size) { -1 },
        /** The first frame of every word on the path (-1 as for [ends]). */
        val starts: IntArray = IntArray(losses.size) { -1 },
    ) {
        val verdicts: List<WordVerdict>
            get() = marks.map {
                when (it) {
                    Mark.Ok, Mark.Unsure -> WordVerdict.Correct
                    Mark.Missed -> WordVerdict.Missed
                    Mark.Replaced -> WordVerdict.Replaced
                }
            }

        fun judgement() = PhoneticCheck.Judgement(verdicts, extras)

        fun progress() = PhoneticCheck.Progress(marks.size, verdicts)
    }

    /** The states of the expected words. Order: boundary 0 (blank B, filler F), word 0 (L1 b1 ... Lk bk), boundary 1, ... */
    private class Graph(labels: List<IntArray>) {
        val n = labels.size
        val signs = IntArray(n) { labels[it].size }
        val size = 2 * (n + 1) + 2 * signs.sum()
        val label = IntArray(size)
        val kind = ByteArray(size)
        val word = IntArray(size)
        val bnd = IntArray(n + 1)
        val fil = IntArray(n + 1)
        val first = IntArray(n)
        val lastL = IntArray(n)
        val lastB = IntArray(n)
        val preds = IntArray(size * Width) { -1 }

        init {
            var next = 0
            fun add(k: Byte, lab: Int, w: Int): Int {
                kind[next] = k
                label[next] = lab
                word[next] = w
                return next++
            }
            for (j in 0..n) {
                bnd[j] = add(B, 0, j)
                fil[j] = add(F, 0, j)
                if (j == n) break
                for ((m, lab) in labels[j].withIndex()) {
                    val l = add(L, lab, j)
                    add(Blank, 0, j)
                    if (m == 0) first[j] = l
                }
                lastL[j] = next - 2
                lastB[j] = next - 1
            }
            val count = IntArray(size)
            fun pred(s: Int, p: Int) {
                preds[s * Width + count[s]++] = p
            }
            for (s in 0 until size) pred(s, s)
            for (j in 0..n) {
                if (j > 0) {
                    pred(bnd[j], lastL[j - 1]); pred(bnd[j], lastB[j - 1])
                    pred(fil[j], lastL[j - 1]); pred(fil[j], lastB[j - 1])
                }
                pred(fil[j], bnd[j])
                if (j == n) continue
                val l1 = first[j]
                pred(l1, bnd[j]); pred(l1, fil[j]); pred(l1, l1 + 1)
                if (j > 0) {
                    pred(l1, lastB[j - 1])
                    if (label[lastL[j - 1]] != label[l1]) pred(l1, lastL[j - 1])
                }
                for (m in 0 until signs[j]) {
                    val lm = l1 + 2 * m
                    val bm = lm + 1
                    pred(bm, lm)
                    if (m > 0) {
                        pred(lm, lm - 1); pred(lm, bm)
                        if (label[lm - 2] != label[lm]) pred(lm, lm - 2)
                    }
                }
            }
        }

        companion object {
            const val B: Byte = 0
            const val F: Byte = 1
            const val L: Byte = 2
            const val Blank: Byte = 3
            const val Width = 6
        }
    }

    private var ptr = ByteArray(0)
    private var eps = ByteArray(0)

    /**
     * Aligns the expected [words] (their sign classes, [PhonemeClasses.labels]) with [steps] rows of [logProbs] ([PhonemeClasses.Count]
     * values a row). With [prefix] the path may end inside the text (live: the reciter has not finished) and only the words it has
     * finished get a mark. With [closeOnStop] (live, when [words] end the passage) the last word counts as read once its last real sign
     * is through, without waiting for its closing pause sign (see [PhonemeClasses.StopClass]). With [openEarly] (live, prefix) a word counts as
     * begun, and is part of the progress, as soon as the path is in the first half of its signs with a small loss so far (the first half of its signs); its
     * mark is still that of the frames heard so far. The last word of the text is not opened early (it ends the session). Blocking.
     */
    fun align(
        logProbs: FloatArray, steps: Int, words: List<IntArray>, prefix: Boolean = false, closeOnStop: Boolean = false, openEarly: Boolean = false,
    ): Result {
        val n = words.size
        val withSound = words.indices.filter { words[it].isNotEmpty() }
        if (steps <= 0) {
            return Result(if (prefix) emptyList() else List(n) { Mark.Missed }, emptyList(), DoubleArray(n) { Double.NaN })
        }
        val classes = logProbs.size / steps
        val g = Graph(withSound.map { words[it] })
        val size = g.size
        val skipPen = DoubleArray(g.n) { params.skipBase + params.skipPerSign * g.signs[it] }
        val bestClass = DoubleArray(steps)
        val signBest = DoubleArray(steps)
        val fillerEm = DoubleArray(steps)
        for (t in 0 until steps) {
            val base = t * classes
            var sign = Double.NEGATIVE_INFINITY
            for (c in 1 until classes) if (logProbs[base + c] > sign) sign = logProbs[base + c].toDouble()
            val blank = logProbs[base].toDouble()
            signBest[t] = sign
            bestClass[t] = maxOf(blank, sign)
            fillerEm[t] = maxOf(blank, sign - params.filler)
        }
        if (ptr.size < steps * size) ptr = ByteArray(steps * size)
        if (eps.size < steps * (g.n + 1)) eps = ByteArray(steps * (g.n + 1))
        eps.fill(0, 0, steps * (g.n + 1))

        var prev = DoubleArray(size)
        var cur = DoubleArray(size)
        for (t in 0 until steps) {
            val base = t * classes
            val row = t * size
            for (s in 0 until size) {
                val em = if (g.kind[s] == Graph.F) fillerEm[t] else logProbs[base + g.label[s]].toDouble()
                if (t == 0) {
                    val start = s == g.bnd[0] || s == g.fil[0] || (g.n > 0 && s == g.first[0])
                    cur[s] = if (start) em else Neg
                    ptr[row + s] = 0
                } else {
                    var best = Neg
                    var slot = 0
                    val at = s * Graph.Width
                    for (k in 0 until Graph.Width) {
                        val p = g.preds[at + k]
                        if (p < 0) break
                        if (prev[p] > best) {
                            best = prev[p]
                            slot = k
                        }
                    }
                    cur[s] = best + em
                    ptr[row + s] = slot.toByte()
                }
            }
            // Skipping word j - 1 takes no frame.
            for (j in 1..g.n) {
                val a = g.bnd[j - 1]
                val b = g.fil[j - 1]
                val fromBlank = cur[a] >= cur[b]
                val cand = (if (fromBlank) cur[a] else cur[b]) - skipPen[j - 1]
                if (cand > cur[g.bnd[j]]) {
                    cur[g.bnd[j]] = cand
                    eps[t * (g.n + 1) + j] = if (fromBlank) 1 else 2
                }
            }
            val swap = prev
            prev = cur
            cur = swap
        }

        var end: Int
        if (prefix) {
            end = 0
            for (s in 1 until size) if (prev[s] > prev[end]) end = s
        } else {
            val ends = if (g.n > 0) intArrayOf(g.bnd[g.n], g.fil[g.n], g.lastL[g.n - 1], g.lastB[g.n - 1]) else intArrayOf(g.bnd[0], g.fil[0])
            end = ends[0]
            for (s in ends) if (prev[s] > prev[end]) end = s
        }

        // Back through the frames.
        val path = IntArray(steps)
        val skipped = BooleanArray(g.n)
        var s = end
        for (t in steps - 1 downTo 0) {
            while (g.kind[s] == Graph.B && eps[t * (g.n + 1) + g.word[s]] != 0.toByte()) {
                val j = g.word[s]
                skipped[j - 1] = true
                s = if (eps[t * (g.n + 1) + j] == 1.toByte()) g.bnd[j - 1] else g.fil[j - 1]
            }
            path[t] = s
            if (t > 0) s = g.preds[s * Graph.Width + ptr[t * size + s]]
        }

        val lossSum = DoubleArray(g.n)
        val seen = BooleanArray(g.n)
        val lastFrame = IntArray(g.n) { -1 }
        val deepest = IntArray(g.n) { -1 }
        val firstFrame = IntArray(g.n) { -1 }
        val framesIn = IntArray(g.n)
        val fillerSigns = IntArray(g.n + 1)
        var reached = -1
        // Live (prefix + closeOnStop) only, for the last word of the text: a word that ends with the pause sign (ڇ) is read once its last real sign is
        // through, because with silence after the passage the model never writes that sign (nothing would ever follow to open the word, and
        // the session would not end). closeState = the blank after the last real sign; Int.MAX_VALUE = the word must be finished as before.
        val closeState = IntArray(g.n) { Int.MAX_VALUE }
        if (prefix && closeOnStop && g.n > 0) {
            val w = g.n - 1
            val last = words[withSound[w]]
            if (last.size >= 2 && last.last() == PhonemeClasses.StopClass) closeState[w] = g.first[w] + 2 * (last.size - 2) + 1
        }
        for (t in 0 until steps) {
            val st = path[t]
            when (g.kind[st]) {
                Graph.L, Graph.Blank -> {
                    val w = g.word[st]
                    lossSum[w] += bestClass[t] - logProbs[t * classes + g.label[st]]
                    seen[w] = true
                    lastFrame[w] = t
                    framesIn[w]++
                    if (firstFrame[w] < 0) firstFrame[w] = t
                    deepest[w] = maxOf(deepest[w], (st - g.first[w]) / 2)
                    reached = maxOf(reached, if (st == g.lastB[w] || st >= closeState[w]) w else w - 1)
                }
                Graph.F -> {
                    if (signBest[t] - params.filler > logProbs[t * classes]) fillerSigns[g.word[st]]++
                    reached = maxOf(reached, g.word[st] - 1)
                }
                else -> reached = maxOf(reached, g.word[st] - 1)
            }
        }
        if (prefix && openEarly) {
            // A word is begun when the path has passed the first half of its signs (at least two) in at least 5 frames, and what the
            // frames so far gave up, per sign passed, is small. The last word of the text waits for its end (the session stops on it).
            for (w in 0 until g.n - 1) {
                val size = g.signs[w]
                if (size < 2 || !seen[w] || framesIn[w] < EarlyFrames) continue
                if (deepest[w] < 1) continue
                if (lossSum[w] / (deepest[w] + 1) <= params.okLoss) reached = maxOf(reached, w)
            }
        }
        val losses = DoubleArray(g.n) { Double.NaN }
        for (w in 0 until g.n) {
            if (seen[w]) {
                losses[w] = lossSum[w] / maxOf(1, g.signs[w])
                skipped[w] = false
            }
        }

        // Marks over the words with sound.
        val marks = ArrayList<Mark>(g.n)
        val used = HashSet<Int>()
        for (w in 0 until g.n) {
            marks += when {
                skipped[w] -> if (fillerSigns[w] + fillerSigns[w + 1] >= params.replaceFrames) {
                    used += w
                    used += w + 1
                    Mark.Replaced
                } else {
                    Mark.Missed
                }
                losses[w].isNaN() -> Mark.Missed
                losses[w] <= params.okLoss -> Mark.Ok
                losses[w] >= params.badLoss -> Mark.Replaced
                else -> Mark.Unsure
            }
        }

        if (!prefix && g.n > 0) {
            var heard = 0
            var lossTotal = 0.0
            for (w in 0 until g.n) if (!losses[w].isNaN()) {
                heard++
                lossTotal += losses[w]
            }
            val ok = marks.count { it == Mark.Ok }
            if (heard > 0 && ok < params.passageOkShare * g.n && lossTotal / heard > params.passageLoss) {
                for (w in 0 until g.n) if (marks[w] == Mark.Unsure) marks[w] = Mark.Replaced
            }
        }

        // Back to the caller's numbering: the words without sound are read.
        val full = MutableList(n) { Mark.Ok }
        val fullLosses = DoubleArray(n)
        val fullEnds = IntArray(n) { -1 }
        val fullStarts = IntArray(n) { -1 }
        for ((gi, wi) in withSound.withIndex()) {
            full[wi] = marks[gi]
            fullLosses[wi] = losses[gi]
            fullEnds[wi] = lastFrame[gi]
            fullStarts[wi] = firstFrame[gi]
        }
        if (prefix) {
            val shown = when {
                reached < 0 -> 0
                reached < withSound.size -> withSound[reached] + 1
                else -> n
            }
            return Result(full.subList(0, shown).toList(), emptyList(), fullLosses, fullEnds, fullStarts)
        }
        val extras = ArrayList<PhoneticCheck.Extra>()
        for (j in 0..g.n) {
            if (fillerSigns[j] >= params.extraFrames && j !in used) {
                extras += PhoneticCheck.Extra(if (j < withSound.size) withSound[j] else n, fillerSigns[j])
            }
        }
        return Result(full, extras, fullLosses, fullEnds, fullStarts)
    }

    companion object {
        private const val Neg = -1e9

        /** Frames (20 ms) a word needs on the path before it can be opened early. */
        private const val EarlyFrames = 5
    }
}
