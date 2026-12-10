package tj.app.quran_todo.common.similar

import tj.app.quran_todo.common.mushaf.AyahKey

/** A similar ayah: where it is and how alike it is, [score] 0-100 (the confusability of the best family that has both). */
data class SimilarAyah(val ref: AyahKey, val score: Int)

/** How a family is made (the second field of an `F` line). */
enum class FamilyKind(val code: Char) {
    /** The words differ INSIDE the common phrase: a word, a letter, the order, an added or an omitted word. */
    Near('N'),

    /** The same words with a different beginning or a different continuation (84:7 and 84:10). */
    Fork('F'),

    /** The same words in every place, a repeated phrase. */
    Identical('I'),

    /** The whole ayah is the same in every place (the refrain of Ar-Rahman); the ayahs of such a family are [SimilarIndex.repeats]. */
    Refrain('R'),
}

/** What one op of a place says about it (see [SimilarOp]). */
enum class OpKind { Letter, Subst, Add, Omit, Moved, SameLetters }

/**
 * One difference between a place and the common phrase of its family. [words] are the words of the place (word indices of its ayah,
 * both ends inclusive; null for [OpKind.Omit]), [consensus] the words of the common phrase they stand for (null for [OpKind.Add]);
 * [at] is, for [OpKind.Omit], the word of the place before which the omitted words would stand.
 */
class SimilarOp(val kind: OpKind, val words: IntRange?, val consensus: IntRange?, val at: Int = -1) {
    /** A difference a reader sees: everything but a word written in another division ([OpKind.SameLetters]). */
    val isDifference: Boolean get() = kind != OpKind.SameLetters
}

/** The words just before or after the common phrase inside the ayah of a place. [differs]: they are NOT what most places have (the fork). */
class SimilarFork(val after: Boolean, val words: IntRange, val differs: Boolean)

/**
 * A place of a family: the words [from] until [to] (end exclusive) of the ayah [ref], and how they differ from the common phrase.
 * Word indices count the words as [similarWords] splits the text as the screens draw it.
 */
class SimilarMember(
    val ref: AyahKey,
    val from: Int,
    val to: Int,
    val ops: List<SimilarOp>,
    val forks: List<SimilarFork>,
    /** The words of the common phrase this place has, when it has only a part of it; null: all of it. */
    val part: IntRange?,
    /** The number of the form of a [FamilyKind.Near] family (0 = the usual one); places of one form differ from the phrase in the same way. */
    val form: Int,
    consensusSize: Int,
) {
    /** The words of the place that are written differently from the common phrase, or added, or moved, or begin the fork: to be shown. */
    val ownDifferences: Set<Int> = buildSet {
        for (op in ops) if (op.kind != OpKind.Omit && op.isDifference) op.words?.let { addAll(it) }
        for (fork in forks) if (fork.differs) addAll(fork.words)
    }

    /**
     * The words of the common phrase that this place does not have as they are: changed, omitted, moved, and the ones that lie beyond
     * [part] (a place that has only a part of the phrase does not have the rest).
     */
    val touchedConsensus: Set<Int> = buildSet {
        for (op in ops) if (op.isDifference && op.kind != OpKind.Add) op.consensus?.let { addAll(it) }
        if (part != null) {
            for (x in 0 until consensusSize) if (x !in part) add(x)
        }
    }

    /**
     * Word of the common phrase -> the word of this place that stands for it. The words that no op mentions are the same word, in the
     * same order, so the rest of the phrase pairs up one to one; a changed word is paired too when the ops give it a counterpart
     * (a moved block, same letters in another division); a substituted, omitted or added word has none.
     */
    val consensusMap: Map<Int, Int> = run {
        val phraseFrom = part?.first ?: 0
        val phraseTo = part?.last ?: (consensusSize - 1)
        val skipX = HashSet<Int>()
        val skipY = HashSet<Int>()
        for (op in ops) {
            op.consensus?.let { skipX.addAll(it) }
            op.words?.let { skipY.addAll(it) }
        }
        val map = HashMap<Int, Int>()
        val xs = (phraseFrom..phraseTo).filter { it !in skipX }
        val ys = (from until to).filter { it !in skipY }
        if (xs.size == ys.size) xs.indices.forEach { map[xs[it]] = ys[it] }
        for (op in ops) {
            if (op.kind == OpKind.Moved && op.words != null && op.consensus != null) {
                for (t in 0..(op.words.last - op.words.first)) map[op.consensus.first + t] = op.words.first + t
            }
        }
        map
    }

    /** The fork on one side, null when the place has none written (the family has no fork on that side, or the place has no word there). */
    fun fork(after: Boolean): SimilarFork? = forks.firstOrNull { it.after == after }

    /** The place has no difference from the common phrase and does not fork. */
    val isPlain: Boolean get() = ops.none { it.isDifference } && forks.none { it.differs }
}

/**
 * A phrase that stands in several places of the Quran ([members], in the order of the Quran), with the words they share ([consensus],
 * normalized words). [confusability] 0-100: how likely a person is to mix the places up (higher for few places, a long phrase, one or two
 * small differences, places in one surah). [sizeInQuran]: how many places the family has in all. [parentId]: the family whose phrase this
 * one continues, or null.
 */
class SimilarFamily(
    val id: Int,
    val kind: FamilyKind,
    val confusability: Int,
    val sizeInQuran: Int,
    val shown: Boolean,
    val parentId: Int?,
    val consensus: List<String>,
    val members: List<SimilarMember>,
) {
    /** The first place of [ref] in this family (an ayah can have two, e.g. a phrase said twice), or null. */
    fun memberOf(ref: AyahKey): SimilarMember? = members.firstOrNull { it.ref == ref }

    /** The distinct ayahs of the family, in the order of the Quran. */
    val ayahs: List<AyahKey> get() = members.map { it.ref }.distinct()

    /**
     * The words of [place] (word indices of its ayah) that are not in [other], as ranges, both ends inclusive: what is shown in colour on
     * the card of [place] when the sheet is about [other]. It comes from the ops of the two places, no text is compared:
     *  - the words of [place] that differ from the common phrase, unless [other] differs in the same way (the same form);
     *  - the words of [place] that stand where [other] differs from the common phrase (a word of [other] that is changed or missing);
     *  - the words of the fork of [place] when one of the two places forks on that side.
     */
    fun differingWords(place: SimilarMember, other: SimilarMember): List<IntRange> {
        val words = HashSet<Int>()
        val sameForm = kind == FamilyKind.Near && place.form == other.form
        if (!sameForm) {
            words.addAll(place.ownDifferences.filter { j -> place.forks.none { it.differs && j in it.words } })
            for (x in other.touchedConsensus) place.consensusMap[x]?.let { words.add(it) }
        }
        for (fork in place.forks) {
            val theirs = other.fork(fork.after)
            if (fork.differs || theirs == null || theirs.differs) words.addAll(fork.words)
        }
        return ranges(words)
    }

    /**
     * The places of the family, [mine] included, in the order the sheet lists them for [mine]: the places of the same surah first, then the
     * closest (the fewest differing words). The first one that is not [mine] is the place [differingWords] is measured against.
     */
    fun closestTo(mine: SimilarMember): List<SimilarMember> = members.sortedWith(
        compareBy<SimilarMember> { it.ref.surah != mine.ref.surah }
            .thenBy { member -> differingWords(member, mine).sumOf { it.last - it.first + 1 } },
    )

    private fun ranges(words: Set<Int>): List<IntRange> {
        val out = ArrayList<IntRange>()
        for (w in words.sorted()) {
            val last = out.lastOrNull()
            if (last != null && last.last == w - 1) out[out.size - 1] = last.first..w else out += w..w
        }
        return out
    }
}

/** Which families a scope asks for, see [SimilarIndex.familiesIn]. */
enum class ScopeMode {
    /** Only families with at least two places inside the scope, and only those places (the juz or surah "inside itself"). */
    Inside,

    /** Families with at least one place inside the scope, all of their places (the scope "against the rest of the Quran"). */
    WithQuran,
}

/** A family as a scope sees it: [members] are the places the scope asks about (see [ScopeMode]). */
class ScopedFamily(val family: SimilarFamily, val members: List<SimilarMember>)

/** One form of a [SimilarRule]: [form] as it is written there (`[no X] core` when the usual form has the word X before the core and this one has not). */
class RuleVariant(val majority: Boolean, val form: String, val ayahs: List<AyahKey>)

/** A variant rule ("the usual form, except ..."): a short phrase [core] that stands in many ayahs in a few spellings. */
class SimilarRule(val id: Int, val core: String, val variants: List<RuleVariant>) {
    /** Every ayah that has the phrase, in the order of the Quran. */
    val ayahs: List<AyahKey> by lazy {
        variants.flatMap { it.ayahs }.distinct().sortedWith(compareBy({ it.surah }, { it.ayah }))
    }
}

/**
 * The index of similar passages (mutashabihat, task F6; PHRASE FAMILIES since M3): which places of the Quran say the same words and how
 * they differ. It is made by `scripts/build_mutashabihat.py` from the bundled text and ships as `files/quran/similar.tsv`. Pure data, no
 * text: the words to show come from the text that is drawn.
 *
 * The family API is the new one: [families], [familiesOf], [membersOf], [familiesIn], [rulesOf], [rulesIn]. The API of ayah PAIRS that the
 * marks, the ayah sheet, "Tell apart" and the lesson use is derived from the families that are shown ([SimilarFamily.shown]):
 *
 * - [similar]: the other ayahs that share a family with an ayah, best first. [SimilarAyah.score] is the confusability of the best family
 *   that has both. A refrain is not listed here (see [repeats]).
 * - [repeats]: the ayahs that have exactly the same words as this one, when there are three or more of them (a refrain: "Which of the
 *   favours of your Lord will you deny?" 31 times in Ar-Rahman): the places of the [FamilyKind.Refrain] family.
 * - [sheetPlaces] / [count]: what the sheet "Similar verses" lists for an ayah: its best [MAX_SHEET_FAMILIES] families.
 *
 * File format v2 (UTF-8, fields separated by a TAB, empty lines and lines that start with '#' are comments, word indices are 0-based and
 * count the words of [similarWords]; ranges are inclusive, `5` is one word, `5-6` two). The full description is in the header of
 * `scripts/build_mutashabihat.py`:
 *
 *     V <2>                                         the version (a V line with one field), first
 *     F <id> <kind N|F|I|R> <conf> <size> <shown> <parent|-> <consensus words>
 *     M <id> <surah:ayah> <from> <to> <ops>         a place of family <id>: words [from, to); ops `=` or a list of
 *                                                   L<r>[=<x>] S<r>[=<x>] A<r> O<at>=<x> M<r>=<x> Z<r>=<x> FA<r> FB<r> fa<r> fb<r> P<x> #<form>
 *     G <ruleId> <core words>                       a variant rule
 *     V <ruleId> <isMajority 0|1> <form> <s:a,...>  one form of the rule and its ayahs
 *
 * A file of another version, or without a version, is an empty index. A damaged line or entry costs itself, never the whole index.
 */
class SimilarIndex private constructor(
    /** Every family of the file, in the order of the file (= by the first place). */
    val families: List<SimilarFamily>,
    /** The variant rules. */
    val rules: List<SimilarRule>,
) {
    private val byId: Map<Int, SimilarFamily> = families.associateBy { it.id }
    private val familiesByAyah: Map<AyahKey, List<SimilarFamily>>
    private val similarByAyah: Map<AyahKey, List<SimilarAyah>>
    private val refrainOf: Map<AyahKey, List<AyahKey>>
    private val rulesByAyah: Map<AyahKey, List<SimilarRule>>

    init {
        val byAyah = HashMap<AyahKey, MutableList<SimilarFamily>>()
        for (family in families) for (ref in family.ayahs) byAyah.getOrPut(ref) { ArrayList() }.add(family)
        for (list in byAyah.values) list.sortWith(compareByDescending<SimilarFamily> { it.confusability }.thenBy { it.id })
        familiesByAyah = byAyah

        val refrains = HashMap<AyahKey, List<AyahKey>>()
        for (family in families) {
            if (family.kind != FamilyKind.Refrain || !family.shown) continue
            val ayahs = family.ayahs
            if (ayahs.size >= 2) for (ref in ayahs) refrains[ref] = ayahs
        }
        refrainOf = refrains

        // The pairs: every two distinct ayahs of a shown family; a refrain is not a pair, the places of one refrain are not similar to each other.
        val scores = HashMap<AyahKey, HashMap<AyahKey, Int>>()
        for (family in families) {
            if (!family.shown || family.kind == FamilyKind.Refrain) continue
            val ayahs = family.ayahs
            for (a in ayahs) {
                val mine = scores.getOrPut(a) { HashMap() }
                for (b in ayahs) {
                    if (a == b || refrains[a]?.contains(b) == true) continue
                    if (family.confusability > (mine[b] ?: -1)) mine[b] = family.confusability
                }
            }
        }
        val order = compareBy<AyahKey>({ it.surah }, { it.ayah })
        similarByAyah = scores.mapValues { (_, others) ->
            others.map { SimilarAyah(it.key, it.value) }.sortedWith(compareByDescending<SimilarAyah> { it.score }.thenBy(order) { it.ref })
        }.filterValues { it.isNotEmpty() }

        val byRule = HashMap<AyahKey, MutableList<SimilarRule>>()
        for (rule in rules) for (ref in rule.ayahs) byRule.getOrPut(ref) { ArrayList() }.add(rule)
        rulesByAyah = byRule
    }

    // -- The families ------------------------------------------------------------------------------

    /** The families that have a place in [ref], the most confusable first. */
    fun familiesOf(ref: AyahKey): List<SimilarFamily> = familiesByAyah[ref].orEmpty()

    /** The places of the family [familyId], in the order of the Quran; empty when there is no such family. */
    fun membersOf(familyId: Int): List<SimilarMember> = byId[familyId]?.members.orEmpty()

    /** The family [familyId], or null. */
    fun family(familyId: Int): SimilarFamily? = byId[familyId]

    /**
     * The families a scope asks for: [scope] is a set of ayahs (a juz, a surah). [ScopeMode.Inside]: families with at least two places
     * inside, only those places; [ScopeMode.WithQuran]: families with at least one place inside, all their places. [shownOnly] keeps the
     * families that pass the display filter (all that the file has today). The result is not sorted by anything but the order of the file.
     */
    fun familiesIn(scope: Set<AyahKey>, mode: ScopeMode, shownOnly: Boolean = true): List<ScopedFamily> {
        val candidates = LinkedHashSet<SimilarFamily>()
        for (ref in scope) familiesByAyah[ref]?.let { candidates.addAll(it) }
        val result = ArrayList<ScopedFamily>()
        for (family in candidates.sortedBy { it.id }) {
            if (shownOnly && !family.shown) continue
            val inside = family.members.filter { it.ref in scope }
            when (mode) {
                ScopeMode.Inside -> if (inside.size >= 2) result += ScopedFamily(family, inside)
                ScopeMode.WithQuran -> if (inside.isNotEmpty()) result += ScopedFamily(family, family.members)
            }
        }
        return result
    }

    // -- The variant rules -----------------------------------------------------------------------

    /** The variant rules whose phrase stands in [ref]. */
    fun rulesOf(ref: AyahKey): List<SimilarRule> = rulesByAyah[ref].orEmpty()

    /** The variant rules that touch the ayahs of [scope]. */
    fun rulesIn(scope: Set<AyahKey>): List<SimilarRule> {
        val found = LinkedHashSet<SimilarRule>()
        for (ref in scope) rulesByAyah[ref]?.let { found.addAll(it) }
        return found.sortedBy { it.id }
    }

    // -- The pairs (derived) ---------------------------------------------------------------------

    /** The ayahs that share a shown family with [ref], best first; empty when there are none. Not the places of its refrain. */
    fun similar(ref: AyahKey): List<SimilarAyah> = similarByAyah[ref].orEmpty()

    /** Every place of the refrain [ref] belongs to, [ref] itself among them, in the order of the Quran; null when it is no refrain. */
    fun repeats(ref: AyahKey): List<AyahKey>? = refrainOf[ref]

    /**
     * What the sheet lists for [ref], and the number of the marks: the places (other ayahs, once each) of the [MAX_SHEET_FAMILIES]
     * shown families that share the most exact words with [ref] (then the highest confusability), family by family, in each the places of the same surah
     * first, then the closest (the fewest differing words), at most [MAX_SHEET_PLACES].
     * Each place comes with the family it was found in and the place of [ref] in that family.
     */
    fun sheetPlaces(ref: AyahKey): List<SheetPlace> {
        val out = ArrayList<SheetPlace>()
        val seen = HashSet<AyahKey>()
        val inRefrain = refrainOf[ref].orEmpty()
        // Families by how much of THIS ayah they share (the exact words its place has in common with the phrase), then by confusability;
        // inside a family the places closest to the ayah (the fewest differing words) come first.
        val best = familiesOf(ref).filter { it.shown && it.kind != FamilyKind.Refrain && it.memberOf(ref) != null }
            .sortedWith(compareByDescending<SimilarFamily> { it.memberOf(ref)!!.consensusMap.size }.thenByDescending { it.confusability }.thenBy { it.id })
            .take(MAX_SHEET_FAMILIES)
        for (family in best) {
            val mine = family.memberOf(ref) ?: continue
            val closest = family.closestTo(mine)
            for (member in closest) {
                if (member.ref == ref || member.ref in inRefrain || !seen.add(member.ref)) continue
                if (out.size >= MAX_SHEET_PLACES) return out
                out += SheetPlace(member, family, mine)
            }
        }
        return out
    }

    /** How many other places look like [ref]: what [sheetPlaces] lists and the other places of its refrain. */
    fun count(ref: AyahKey): Int = counts[ref] ?: 0

    /** [ref] has anything to show in the sheet of similar ayahs. */
    fun has(ref: AyahKey): Boolean = counts.containsKey(ref)

    /** [count] of every ayah that has one, made once on first use (a list asks for it row by row). */
    private val counts: Map<AyahKey, Int> by lazy {
        val map = HashMap<AyahKey, Int>()
        for (ref in familiesByAyah.keys + refrainOf.keys) {
            val total = sheetPlaces(ref).size + (refrainOf[ref]?.let { it.size - 1 } ?: 0)
            if (total > 0) map[ref] = total
        }
        map
    }

    /** Every ayah that has similar ayahs (not the ones that only repeat), in the order of the Quran. */
    val ayahs: List<AyahKey> by lazy { similarByAyah.keys.sortedWith(compareBy({ it.surah }, { it.ayah })) }

    /** How many pairs the index lists (each pair once). */
    val pairCount: Int get() = similarByAyah.values.sumOf { it.size } / 2

    /** A place of the sheet: [member] of [family], and the place of the ayah asked about ([mine]) in the same family. */
    class SheetPlace(val member: SimilarMember, val family: SimilarFamily, val mine: SimilarMember) {
        /** The words of [member] that differ from [mine] (see [SimilarFamily.differingWords]). */
        fun differingWords(): List<IntRange> = family.differingWords(member, mine)
    }

    companion object {
        /** The sheet lists the places of this many families of an ayah ... */
        const val MAX_SHEET_FAMILIES = 3

        /** ... and at most this many places in all. */
        const val MAX_SHEET_PLACES = 15

        const val VERSION = 2

        val Empty: SimilarIndex = SimilarIndex(emptyList(), emptyList())

        /** Reads the file (see the class). */
        fun parse(text: String): SimilarIndex {
            var versionOk = false
            class Draft(val id: Int, val kind: FamilyKind, val conf: Int, val size: Int, val shown: Boolean, val parent: Int?, val consensus: List<String>) {
                val members = ArrayList<SimilarMember>()
            }
            val drafts = ArrayList<Draft>()
            val draftById = HashMap<Int, Draft>()
            class RuleDraft(val id: Int, val core: String) {
                val variants = ArrayList<RuleVariant>()
            }
            val ruleDrafts = ArrayList<RuleDraft>()
            val ruleById = HashMap<Int, RuleDraft>()
            for (line in text.lineSequence()) {
                if (line.isEmpty() || line.startsWith('#')) continue
                val fields = line.split('\t')
                when (fields[0]) {
                    "V" -> {
                        if (fields.size == 2) {
                            versionOk = fields[1].trim().toIntOrNull() == VERSION
                            if (!versionOk) return Empty
                        } else if (versionOk && fields.size >= 5) {
                            val rule = ruleById[fields[1].toIntOrNull() ?: continue] ?: continue
                            val ayahs = fields[4].split(',').mapNotNull { AyahKey.parse(it) }
                            if (ayahs.isNotEmpty()) rule.variants += RuleVariant(fields[2] == "1", fields[3], ayahs)
                        }
                    }
                    "G" -> if (versionOk && fields.size >= 3) {
                        val id = fields[1].toIntOrNull() ?: continue
                        val draft = RuleDraft(id, fields[2])
                        ruleDrafts += draft
                        ruleById[id] = draft
                    }
                    "F" -> if (versionOk && fields.size >= 8) {
                        val id = fields[1].toIntOrNull() ?: continue
                        val kind = FamilyKind.entries.firstOrNull { it.code.toString() == fields[2] } ?: continue
                        val draft = Draft(
                            id = id,
                            kind = kind,
                            conf = fields[3].toIntOrNull()?.coerceIn(0, 100) ?: continue,
                            size = fields[4].toIntOrNull() ?: continue,
                            shown = fields[5] == "1",
                            parent = fields[6].toIntOrNull(),
                            consensus = fields[7].split(' ').filter { it.isNotEmpty() },
                        )
                        drafts += draft
                        draftById[id] = draft
                    }
                    "M" -> if (versionOk && fields.size >= 6) {
                        val draft = draftById[fields[1].toIntOrNull() ?: continue] ?: continue
                        val ref = AyahKey.parse(fields[2]) ?: continue
                        val from = fields[3].toIntOrNull() ?: continue
                        val to = fields[4].toIntOrNull() ?: continue
                        if (from < 0 || to <= from) continue
                        draft.members += parseMember(ref, from, to, fields[5], draft.consensus.size) ?: continue
                    }
                }
            }
            if (drafts.isEmpty() && ruleDrafts.isEmpty()) return Empty
            val families = drafts.filter { it.members.isNotEmpty() }.map {
                SimilarFamily(it.id, it.kind, it.conf, it.size, it.shown, it.parent, it.consensus, it.members)
            }
            val rules = ruleDrafts.filter { it.variants.isNotEmpty() }.map { SimilarRule(it.id, it.core, it.variants) }
            return SimilarIndex(families, rules)
        }

        private fun parseRange(text: String): IntRange? {
            val dash = text.indexOf('-')
            val first = (if (dash < 0) text else text.substring(0, dash)).toIntOrNull() ?: return null
            val last = (if (dash < 0) text else text.substring(dash + 1)).toIntOrNull() ?: return null
            return if (first < 0 || last < first) null else first..last
        }

        /** The ops text of an `M` line; null when it is damaged (the place is skipped). */
        private fun parseMember(ref: AyahKey, from: Int, to: Int, text: String, consensusSize: Int): SimilarMember? {
            val ops = ArrayList<SimilarOp>()
            val forks = ArrayList<SimilarFork>()
            var part: IntRange? = null
            var form = 0
            if (text != "=") {
                for (token in text.split(',')) {
                    if (token.isEmpty()) continue
                    when {
                        token[0] == '#' -> form = token.substring(1).toIntOrNull() ?: return null
                        token.startsWith("FA") || token.startsWith("FB") || token.startsWith("fa") || token.startsWith("fb") -> {
                            val range = parseRange(token.substring(2)) ?: return null
                            forks += SimilarFork(after = token[1] == 'A' || token[1] == 'a', words = range, differs = token[0] == 'F')
                        }
                        token[0] == 'P' -> part = parseRange(token.substring(1)) ?: return null
                        else -> {
                            val eq = token.indexOf('=')
                            val body = if (eq < 0) token.substring(1) else token.substring(1, eq)
                            val reference = if (eq < 0) null else parseRange(token.substring(eq + 1)) ?: return null
                            when (token[0]) {
                                'L' -> ops += SimilarOp(OpKind.Letter, parseRange(body) ?: return null, reference)
                                'S' -> ops += SimilarOp(OpKind.Subst, parseRange(body) ?: return null, reference)
                                'A' -> ops += SimilarOp(OpKind.Add, parseRange(body) ?: return null, null)
                                'M' -> ops += SimilarOp(OpKind.Moved, parseRange(body) ?: return null, reference ?: return null)
                                'Z' -> ops += SimilarOp(OpKind.SameLetters, parseRange(body) ?: return null, reference ?: return null)
                                'O' -> ops += SimilarOp(OpKind.Omit, null, reference ?: return null, at = body.toIntOrNull() ?: return null)
                                else -> return null
                            }
                        }
                    }
                }
            }
            return SimilarMember(ref, from, to, ops, forks, part, form, consensusSize)
        }
    }
}
