package tj.app.quran_todo.common.similar

import tj.app.quran_todo.common.mushaf.AyahKey
import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.ui.common.JuzIndex

/*
 * "Similar places in a juz / surah" (M4), the pure part: from the [SimilarIndex], a scope, a mode, what is memorized and the text as the
 * screens draw it, it builds what the screen shows (groups of places, the words to colour, the exceptions of the variant rules). No state, no
 * UI, no names of surahs: the store (`ui/similar/SimilarStudyStore`) adds those. Design: docs/redesign/MUTASHABIHAT_ALGORITHM.md, section 13.
 */

/** What a scope is: a juz (1..30) or a surah (1..114). */
enum class StudyScopeKind { Juz, Surah }

/** The part of the Quran the screen is about. */
data class StudyScope(val kind: StudyScopeKind, val number: Int) {
    companion object {
        fun juz(number: Int) = StudyScope(StudyScopeKind.Juz, number)
        fun surah(number: Int) = StudyScope(StudyScopeKind.Surah, number)
    }
}

/** How a group of places differs; it decides the label of the card. */
enum class StudyKind {
    /** The words differ inside the common phrase ("Words differ"). */
    Words,

    /** The same words, then a different continuation. */
    Continuation,

    /** The same words, but a different beginning (a fork before the phrase only). */
    Beginning,

    /** The same words in every place (a repeated phrase). */
    Repeat,

    /** The whole ayah is the same in every place (a refrain). */
    WholeAyah,
}

/** How a display token is drawn. */
enum class TokenMark {
    /** Part of the common phrase, normal ink. */
    Phrase,

    /** A word that differs from the other places (changed, added, moved, or the words of a fork): highlighted. */
    Diff,

    /** The rest of the ayah, dimmed. */
    Outside,

    /** "...": the ayah was cut here (only in [ScopeMode.WithQuran]); [StudyToken.word] is -1. */
    Ellipsis,
}

/** One display token: a word of the ayah as the screen draws it (a stop sign that follows it is part of it), [word] its index among the words that the index counts (-1 for an ellipsis). */
data class StudyToken(val text: String, val mark: TokenMark, val word: Int)

/** A place of a group. [tokens] are in reading order (right to left on screen); empty only when the text was not given. */
data class StudyMember(val ref: AyahKey, val learned: Boolean, val inScope: Boolean, val tokens: List<StudyToken>)

/**
 * A group of places that say the same words. [members]: the places of the scope first, then (only with the whole Quran) the ones outside, each
 * part in the order of the Quran, one place per ayah. [totalInQuran]: how many places the group has in all. [easy]: confusability of 90 or more
 * ("easy to mix up"). [focusForCompare]: the first learned place when two or more places are learned, the ayah to open `Dest.TellApart(surah, ayah)`
 * with; null otherwise (then the screen shows the hint to learn one more place).
 */
data class StudyGroup(
    val id: Int,
    val kind: StudyKind,
    val confusability: Int,
    val easy: Boolean,
    val totalInQuran: Int,
    val placesInScope: Int,
    val learnedCount: Int,
    val focusForCompare: AyahKey?,
    val members: List<StudyMember>,
) {
    val canCompare: Boolean get() = focusForCompare != null
}

/** A form of a variant rule written in a real ayah: [example] is that ayah, [tokens] the words of the phrase (the words that differ from the usual form are [TokenMark.Diff]). */
data class StudyForm(val example: AyahKey, val tokens: List<StudyToken>)

/** An exception to a rule: [form], its [placesInScope] (in the order of the Quran) and how many more places of it are outside the scope. */
data class StudyException(val form: StudyForm, val placesInScope: List<AyahKey>, val moreOutside: Int)

/** "Usually so, except...": the [usual] form (in [usualTotal] places of the Quran, [usualInScope] in the scope) and the [exceptions] that the scope has. */
data class StudyRule(val id: Int, val usual: StudyForm, val usualTotal: Int, val usualInScope: Int, val exceptions: List<StudyException>)

/** Everything the screen shows for one scope and one mode. [ayahCount]: distinct ayahs of the scope that are in the groups. */
data class SimilarStudy(
    val scope: StudyScope,
    val mode: ScopeMode,
    val groups: List<StudyGroup>,
    val rules: List<StudyRule>,
    val ayahCount: Int,
) {
    val groupCount: Int get() = groups.size
}

/** The ayahs of the scope (juz boundaries: [JuzIndex]). */
fun StudyScope.ayahs(): Set<AyahKey> = buildSet {
    when (kind) {
        StudyScopeKind.Juz -> {
            val range = JuzIndex.range(number)
            for (surah in range.surahs) for (ayah in range.ayahsOf(surah)!!) add(AyahKey(surah, ayah))
        }
        StudyScopeKind.Surah -> for (ayah in 1..QuranFacts.ayahCount(number)) add(AyahKey(number, ayah))
    }
}

/** The study builder over one [SimilarIndex]; cheap to create, safe to call from any thread. */
class SimilarStudyBuilder(private val index: SimilarIndex) {
    private val counts: Map<StudyScope, Int> by lazy {
        buildMap {
            for (juz in 1..JuzIndex.COUNT) StudyScope.juz(juz).let { put(it, insideGroups(it).size) }
            for (surah in 1..114) StudyScope.surah(surah).let { put(it, insideGroups(it).size) }
        }
    }

    /** The number of groups with two or more places inside the scope: the number of the entry row (0: the screen hides it). */
    fun count(scope: StudyScope): Int = counts[scope] ?: 0

    /** The number of groups with at least one place in the scope (the segment "with the whole Quran"). */
    fun countWithQuran(scope: StudyScope): Int = index.familiesIn(scope.ayahs(), ScopeMode.WithQuran).size

    private fun insideGroups(scope: StudyScope): List<ScopedFamily> =
        index.familiesIn(scope.ayahs(), ScopeMode.Inside).filter { f -> f.members.map { it.ref }.distinct().size >= 2 }

    /**
     * Builds the screen for [scope] in [mode]: [ScopeMode.Inside] groups have two or more places in the scope, [ScopeMode.WithQuran] one or more
     * (and their places outside, with long ayahs cut to the phrase and two words around it). [learned]: the ayah is memorized; [text]: the ayah
     * as the screens draw it (null while it is not loaded).
     */
    fun build(scope: StudyScope, mode: ScopeMode, learned: (AyahKey) -> Boolean, text: (AyahKey) -> String?): SimilarStudy {
        val inScope = scope.ayahs()
        val minAyahs = if (mode == ScopeMode.Inside) 2 else 1
        val order = compareBy<AyahKey>({ it.surah }, { it.ayah })
        val raw = index.familiesIn(inScope, mode).filter { f -> f.members.filter { it.ref in inScope }.map { it.ref }.distinct().size >= minAyahs }
        val groups = raw.map { scoped ->
            val family = scoped.family
            val places = scoped.members.distinctBy { it.ref }
            val ordered = places.filter { it.ref in inScope }.sortedWith(compareBy(order) { it.ref }) +
                places.filter { it.ref !in inScope }.sortedWith(compareBy(order) { it.ref })
            val members = ordered.map { member ->
                val here = member.ref in inScope
                StudyMember(
                    ref = member.ref,
                    learned = learned(member.ref),
                    inScope = here,
                    tokens = tokensOf(member, text(member.ref), trim = mode == ScopeMode.WithQuran),
                )
            }
            val learnedMembers = members.filter { it.learned }
            StudyGroup(
                id = family.id,
                kind = kindOf(family),
                confusability = family.confusability,
                easy = family.confusability >= EASY_FROM,
                totalInQuran = family.sizeInQuran,
                placesInScope = members.count { it.inScope },
                learnedCount = learnedMembers.size,
                focusForCompare = if (learnedMembers.size >= 2) learnedMembers.first().ref else null,
                members = members,
            )
        }.sortedWith(
            compareByDescending<StudyGroup> { it.confusability }
                .thenBy(order) { g -> g.members.first { it.inScope }.ref }
                .thenBy { it.id },
        )
        val ayahs = groups.flatMap { g -> g.members.filter { it.inScope }.map { it.ref } }.toSet().size
        return SimilarStudy(scope, mode, groups, rulesOf(inScope, text), ayahs)
    }

    private fun kindOf(family: SimilarFamily): StudyKind = when (family.kind) {
        FamilyKind.Near -> StudyKind.Words
        FamilyKind.Identical -> StudyKind.Repeat
        FamilyKind.Refrain -> StudyKind.WholeAyah
        FamilyKind.Fork -> {
            val forks = family.members.flatMap { it.forks }.filter { it.differs }
            if (forks.isNotEmpty() && forks.none { it.after }) StudyKind.Beginning else StudyKind.Continuation
        }
    }

    // -- The words of a place -------------------------------------------------------------------------------

    private fun tokensOf(member: SimilarMember, text: String?, trim: Boolean): List<StudyToken> {
        if (text == null) return emptyList()
        val words = similarWords(text)
        val n = words.size
        if (n == 0) return emptyList()
        val marks = Array(n) { w ->
            when {
                w in member.ownDifferences -> TokenMark.Diff
                w >= member.from && w < member.to -> TokenMark.Phrase
                else -> TokenMark.Outside
            }
        }
        var lo = 0
        var hi = n - 1
        if (trim) {
            val first = marks.indexOfFirst { it != TokenMark.Outside }
            val last = marks.indexOfLast { it != TokenMark.Outside }
            if (first >= 0) {
                lo = maxOf(0, first - CONTEXT_WORDS)
                hi = minOf(n - 1, last + CONTEXT_WORDS)
            }
        }
        val tokens = ArrayList<StudyToken>()
        if (lo > 0) tokens += StudyToken(ELLIPSIS, TokenMark.Ellipsis, -1)
        for (w in lo..hi) tokens += StudyToken(tokenText(text, words, w), marks[w], w)
        if (hi < n - 1) tokens += StudyToken(ELLIPSIS, TokenMark.Ellipsis, -1)
        return tokens
    }

    /** The text of word [w] with the signs (a pause mark) that stand after it up to the next word. */
    private fun tokenText(text: String, words: NormalizedWords, w: Int): String {
        val start = words.ranges[w].first
        val end = if (w + 1 < words.size) words.ranges[w + 1].first else text.length
        return text.substring(start, end).trim()
    }

    // -- The variant rules ----------------------------------------------------------------------------------

    private fun rulesOf(inScope: Set<AyahKey>, text: (AyahKey) -> String?): List<StudyRule> {
        val order = compareBy<AyahKey>({ it.surah }, { it.ayah })
        val found = ArrayList<Pair<AyahKey, StudyRule>>()
        for (rule in index.rulesIn(inScope)) {
            val usualVariant = rule.variants.firstOrNull { it.majority } ?: continue
            val exceptions = rule.variants.filter { !it.majority && it.ayahs.any { a -> a in inScope } }
            if (exceptions.isEmpty()) continue
            val usualInScope = usualVariant.ayahs.filter { it in inScope }
            val usualWritten = written(usualInScope + usualVariant.ayahs.filter { it !in inScope }, formWords(usualVariant.form), text) ?: continue
            val built = exceptions.mapNotNull { variant ->
                val here = variant.ayahs.filter { it in inScope }.sortedWith(order)
                val own = written(here, formWords(variant.form), text) ?: return@mapNotNull null
                StudyException(own.toForm(differingWords(usualWritten.words, own.words)), here, moreOutside = variant.ayahs.size - here.size)
            }
            if (built.isEmpty()) continue
            val sorted = built.sortedWith(compareBy(order) { it.placesInScope.first() })
            found += sorted.first().placesInScope.first() to StudyRule(rule.id, usualWritten.toForm(emptySet()), usualVariant.ayahs.size, usualInScope.size, sorted)
        }
        return found.sortedWith(compareBy(order) { it.first }).map { it.second }
    }

    /** The words of a form of a rule: `[no X]` markers (the form lacks the word X the other form has) are not words. */
    private fun formWords(form: String): List<String> {
        val words = ArrayList<String>()
        var skipping = false
        for (token in form.split(' ')) {
            if (token.isEmpty()) continue
            if (token.startsWith("[no")) skipping = !token.endsWith("]")
            else if (skipping) skipping = !token.endsWith("]")
            else words += token
        }
        return words
    }

    /** The indices of [words] that are not in the common start and end it has with [usual]: the words that make the exception. */
    private fun differingWords(usual: List<String>, words: List<String>): Set<Int> {
        var prefix = 0
        while (prefix < usual.size && prefix < words.size && usual[prefix] == words[prefix]) prefix++
        var suffix = 0
        while (suffix < usual.size - prefix && suffix < words.size - prefix && usual[usual.size - 1 - suffix] == words[words.size - 1 - suffix]) suffix++
        return (prefix until words.size - suffix).toSet()
    }

    /** A form of a rule located in a real ayah: its words [start] until [start] + [words].size, as the text draws them. */
    private inner class Written(val ref: AyahKey, val shown: String, val own: NormalizedWords, val start: Int, val size: Int) {
        val words: List<String> get() = own.words.subList(start, start + size)

        fun toForm(diff: Set<Int>): StudyForm = StudyForm(
            ref,
            (0 until size).map { i -> StudyToken(tokenText(shown, own, start + i), if (i in diff) TokenMark.Diff else TokenMark.Phrase, start + i) },
        )
    }

    /**
     * The words [form] in the first of [ayahs] that has them. The file writes a form by the soft key of its words (a conjunction, a
     * preposition or the article may differ from place to place), so an exact stretch is looked for in all the ayahs first, then a soft one.
     */
    private fun written(ayahs: List<AyahKey>, form: List<String>, text: (AyahKey) -> String?): Written? {
        if (form.isEmpty()) return null
        for (soft in listOf(false, true)) {
            for (ref in ayahs) {
                val shown = text(ref) ?: continue
                val own = similarWords(shown)
                for (start in 0..own.size - form.size) {
                    if (form.indices.all { i -> if (soft) softKey(own.words[start + i]) == softKey(form[i]) else own.words[start + i] == form[i] }) {
                        return Written(ref, shown, own, start, form.size)
                    }
                }
            }
        }
        return null
    }

    /** The word without a leading conjunction, preposition and article (the same rule as `soft_key` of `scripts/mutashabihat_v2/proto.py`). */
    private fun softKey(word: String): String {
        var w = word
        if (w.length >= 3 && (w[0] == '\u0648' || w[0] == '\u0641')) w = w.substring(1)
        if (w.length >= 4 && (w[0] == '\u0628' || w[0] == '\u0644')) w = w.substring(1)
        if (w.length >= 4 && w.startsWith("\u0627\u0644")) w = w.substring(2)
        return w
    }

    companion object {
        /** Confusability from which a group is "easy to mix up". */
        const val EASY_FROM = 90

        /** Words kept around the phrase of a place outside the scope. */
        const val CONTEXT_WORDS = 2

        const val ELLIPSIS = "…"
    }
}
