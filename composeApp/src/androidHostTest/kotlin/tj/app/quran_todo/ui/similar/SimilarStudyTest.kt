package tj.app.quran_todo.ui.similar

import tj.app.quran_todo.common.mushaf.AyahKey
import tj.app.quran_todo.common.similar.ScopeMode
import tj.app.quran_todo.common.similar.SimilarIndex
import tj.app.quran_todo.common.similar.SimilarStudy
import tj.app.quran_todo.common.similar.SimilarStudyBuilder
import tj.app.quran_todo.common.similar.StudyGroup
import tj.app.quran_todo.common.similar.StudyKind
import tj.app.quran_todo.common.similar.StudyScope
import tj.app.quran_todo.common.similar.StudyScopeKind
import tj.app.quran_todo.common.similar.TokenMark
import tj.app.quran_todo.common.similar.normalizeSimilarWord
import tj.app.quran_todo.common.similar.ayahs
import tj.app.quran_todo.ui.reader.splitBismillah
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The study builder of "Similar places" (M4) over the real `similar.tsv` and the real text, as the app has them. */
class SimilarStudyTest {
    private val resources = File("src/commonMain/composeResources/files/quran")
    private val index = SimilarIndex.parse(File(resources, "similar.tsv").readText())
    private val builder = SimilarStudyBuilder(index)

    private val texts: Map<AyahKey, String> by lazy {
        File(resources, "quran-uthmani.tsv").readLines().filter { it.startsWith("A\t") }.associate { line ->
            val fields = line.split('\t')
            AyahKey(fields[2].toInt(), fields[3].toInt()) to splitBismillah(fields[2].toInt(), fields[3].toInt(), fields.last())
        }
    }

    private fun key(text: String) = AyahKey.parse(text)!!

    private fun study(scope: StudyScope, mode: ScopeMode, learned: Set<AyahKey> = emptySet()): SimilarStudy =
        builder.build(scope, mode, learned = { it in learned }, text = { texts[it] })

    private fun StudyGroup.has(ref: String) = members.any { it.ref == key(ref) }

    private fun StudyGroup.member(ref: String) = members.first { it.ref == key(ref) }

    private fun tokensOf(group: StudyGroup, ref: String, mark: TokenMark) = group.member(ref).tokens.filter { it.mark == mark }.map { it.text }

    @Test
    fun theJuzIsTheMadaniOne() {
        val juz30 = StudyScope.juz(30).ayahs()
        assertEquals(564, juz30.size)
        assertTrue(AyahKey(78, 1) in juz30 && AyahKey(114, 6) in juz30 && AyahKey(77, 50) !in juz30)
        assertEquals(286, StudyScope.surah(2).ayahs().size)
    }

    @Test
    fun juz30InsideHasTheGroupsOfTheMockupAndTheFixOfTheConjunction() {
        val inside = study(StudyScope.juz(30), ScopeMode.Inside)
        println("juz 30: inside ${inside.groupCount} groups, ${inside.ayahCount} ayahs; with Quran ${builder.countWithQuran(StudyScope.juz(30))}")
        assertTrue(inside.groupCount in 14..30, "inside groups: ${inside.groupCount}")
        assertEquals(inside.groupCount, builder.count(StudyScope.juz(30)))
        assertTrue(inside.groups.all { g -> g.members.all { it.inScope } && g.members.size >= 2 })

        // 84:7 / 84:10: "وأما" and the fork "وراء ظهره" of 84:10 are marked, the rest of the phrase is normal
        val fork = inside.groups.first { it.has("84:7") && it.has("84:10") }
        assertTrue(fork.kind == StudyKind.Words || fork.kind == StudyKind.Continuation, "kind: ${fork.kind}")
        val diff10 = tokensOf(fork, "84:10", TokenMark.Diff)
        val marked10 = diff10.map { normalizeSimilarWord(it) }
        assertTrue("واما" in marked10, "marked in 84:10: $diff10")
        assertTrue("وراء" in marked10 && "ظهره" in marked10, "marked in 84:10: $diff10")
        assertTrue(tokensOf(fork, "84:10", TokenMark.Phrase).isNotEmpty())

        // 99:7 / 99:8: the "fa" / "wa" of the first word is a difference now
        val atom = inside.groups.first { it.has("99:7") && it.has("99:8") }
        val first = atom.member("99:8").tokens.first()
        assertEquals(0, first.word)
        assertEquals(TokenMark.Diff, first.mark, "first word of 99:8: ${first.text}")
    }

    @Test
    fun groupsAreOrderedAndHaveTheirFacts() {
        val inside = study(StudyScope.juz(30), ScopeMode.Inside)
        val conf = inside.groups.map { it.confusability }
        assertEquals(conf.sortedDescending(), conf)
        assertTrue(inside.groups.all { it.easy == (it.confusability >= 90) })
        assertTrue(inside.groups.all { it.placesInScope == it.members.count { m -> m.inScope } && it.totalInQuran >= it.members.size })
        assertTrue(inside.ayahCount in 20..400, "ayahs: ${inside.ayahCount}")
        // inside a group the places are in the order of the Quran
        for (group in inside.groups) {
            val refs = group.members.map { it.ref }
            assertEquals(refs.sortedWith(compareBy({ it.surah }, { it.ayah })), refs)
        }
    }

    @Test
    fun withTheQuranGivesMoreGroupsAndPutsTheScopePlacesFirst() {
        val inside = study(StudyScope.juz(30), ScopeMode.Inside)
        val with = study(StudyScope.juz(30), ScopeMode.WithQuran)
        println("juz 30 with the Quran: ${with.groupCount} groups, ${with.ayahCount} ayahs")
        assertTrue(with.groupCount > inside.groupCount + 20, "with the Quran: ${with.groupCount}")
        assertEquals(with.groupCount, builder.countWithQuran(StudyScope.juz(30)))
        for (group in with.groups) {
            val flags = group.members.map { it.inScope }
            assertEquals(flags.sortedDescending(), flags, "scope places come first in group ${group.id}")
            assertTrue(flags.first())
        }
        // outside places are cut to the phrase with two words around it, an ellipsis stands at a cut
        val cut = with.groups.flatMap { it.members }.filter { m -> m.tokens.any { it.mark == TokenMark.Ellipsis } }
        assertTrue(cut.isNotEmpty())
        for (member in cut) {
            val marked = member.tokens.filter { it.mark == TokenMark.Phrase || it.mark == TokenMark.Diff }.map { it.word }
            val outsideBefore = member.tokens.takeWhile { it.mark != TokenMark.Phrase && it.mark != TokenMark.Diff && it.mark != TokenMark.Ellipsis }
            assertTrue(marked.isNotEmpty())
            assertTrue(outsideBefore.size <= 2, "words before the phrase: ${outsideBefore.size}")
            assertTrue(member.tokens.all { it.mark != TokenMark.Ellipsis || it.word == -1 })
        }
        // in "inside" mode nothing is cut
        assertTrue(inside.groups.flatMap { it.members }.all { m -> m.tokens.none { it.mark == TokenMark.Ellipsis } })
    }

    @Test
    fun theTokensAreTheWordsOfTheAyahAsDrawn() {
        val inside = study(StudyScope.juz(30), ScopeMode.Inside)
        for (group in inside.groups) {
            for (member in group.members) {
                val drawn = texts.getValue(member.ref)
                assertEquals(drawn.split(' ', ' ').filter { it.isNotBlank() }.joinToString(" ").length > 0, member.tokens.isNotEmpty())
                // in "inside" mode all words are there, in order
                assertEquals(member.tokens.map { it.word }, member.tokens.indices.toList())
                assertTrue(member.tokens.any { it.mark == TokenMark.Phrase || it.mark == TokenMark.Diff })
            }
        }
    }

    @Test
    fun theLearnedPlacesDecideTheCompareButton() {
        val none = study(StudyScope.juz(30), ScopeMode.Inside)
        assertTrue(none.groups.all { it.focusForCompare == null && it.learnedCount == 0 })
        val fork = none.groups.first { it.has("84:7") && it.has("84:10") }

        val one = study(StudyScope.juz(30), ScopeMode.Inside, learned = setOf(key("84:10"))).groups.first { it.id == fork.id }
        assertNull(one.focusForCompare)
        assertEquals(1, one.learnedCount)
        assertTrue(one.member("84:10").learned && !one.member("84:7").learned)

        val two = study(StudyScope.juz(30), ScopeMode.Inside, learned = setOf(key("84:10"), key("84:7"))).groups.first { it.id == fork.id }
        assertEquals(key("84:7"), two.focusForCompare, "the first learned place in the order of the Quran")
        assertTrue(two.canCompare)
    }

    @Test
    fun theRuleOfAnExceptionIsShownForTheJuz() {
        val rules = study(StudyScope.juz(30), ScopeMode.Inside).rules
        val toward = rules.first { rule -> rule.exceptions.any { key("94:8") in it.placesInScope } }
        assertEquals(12, toward.usualTotal)
        val usual = toward.usual.tokens.joinToString(" ") { it.text }
        assertEquals("الي ربك", normalizeSimilarWord(usual.split(' ')[0]) + " " + normalizeSimilarWord(usual.split(' ')[1]))
        assertEquals(2, toward.usual.tokens.size)
        val exception = toward.exceptions.first { key("94:8") in it.placesInScope }
        assertEquals(listOf("والي", "ربك"), exception.form.tokens.map { normalizeSimilarWord(it.text) })
        assertEquals(key("94:8"), exception.form.example)
        assertEquals(TokenMark.Diff, exception.form.tokens.first().mark)
        assertEquals(TokenMark.Phrase, exception.form.tokens.last().mark)
        assertEquals(0, exception.moreOutside)
        assertTrue(toward.usualInScope in 1..12)
        // every rule of the juz has a usual form and at least one exception with a place in the scope
        val scope = StudyScope.juz(30).ayahs()
        assertTrue(rules.isNotEmpty())
        assertTrue(rules.all { r -> r.exceptions.isNotEmpty() && r.exceptions.all { e -> e.placesInScope.isNotEmpty() && e.placesInScope.all { it in scope } } })
    }

    @Test
    fun everyRuleVariantIsFoundInItsAyahAsWritten() {
        // The written form of a rule is found in the real text for every surah as a scope: nothing is silently dropped.
        var exceptions = 0
        for (surah in 1..114) {
            val study = study(StudyScope.surah(surah), ScopeMode.Inside)
            exceptions += study.rules.sumOf { it.exceptions.size }
        }
        val expected = (1..114).sumOf { surah ->
            val scope = StudyScope.surah(surah).ayahs()
            index.rulesIn(scope).filter { r -> r.variants.any { it.majority } }.sumOf { r -> r.variants.count { v -> !v.majority && v.ayahs.any { it in scope } } }
        }
        println("rule exceptions over all surahs: $exceptions of $expected")
        assertEquals(expected, exceptions, "rule exceptions found")
        assertTrue(exceptions >= expected * 0.98, "found $exceptions of $expected")
    }

    @Test
    fun aSurahIsAScopeToo() {
        val scope = StudyScope.surah(2)
        assertEquals(StudyScopeKind.Surah, scope.kind)
        val inside = study(scope, ScopeMode.Inside)
        val with = study(scope, ScopeMode.WithQuran)
        println("al-baqarah: inside ${inside.groupCount} groups, ${inside.ayahCount} ayahs; with Quran ${with.groupCount}")
        assertTrue(inside.groupCount in 80..250, "inside: ${inside.groupCount}")
        assertTrue(with.groupCount > inside.groupCount)
        assertTrue(inside.groups.all { g -> g.members.all { it.ref.surah == 2 } })
        assertTrue(inside.rules.isNotEmpty())
        // 2:48 and 2:123 are one group, the word order differs
        assertTrue(inside.groups.any { it.has("2:48") && it.has("2:123") })
    }

    @Test
    fun theEntryRowsCountAndHideEmptyScopes() {
        assertEquals(builder.count(StudyScope.juz(30)), study(StudyScope.juz(30), ScopeMode.Inside).groupCount)
        assertTrue(builder.count(StudyScope.surah(2)) > 80)
        val surahsWithout = (1..114).count { builder.count(StudyScope.surah(it)) == 0 }
        println("surahs without a group inside: $surahsWithout of 114")
        assertTrue(surahsWithout > 10)
        assertEquals(0, SimilarStudyBuilder(SimilarIndex.Empty).count(StudyScope.juz(30)))
    }

    @Test
    fun aStudyIsFastEnoughForTheMainThread() {
        builder.count(StudyScope.juz(1))
        val started = System.nanoTime()
        study(StudyScope.juz(30), ScopeMode.WithQuran)
        study(StudyScope.surah(2), ScopeMode.WithQuran)
        val millis = (System.nanoTime() - started) / 1_000_000
        println("two heaviest studies: $millis ms")
        assertNotNull(texts[AyahKey(2, 255)])
        assertTrue(millis < 1_500, "$millis ms")
    }
}
