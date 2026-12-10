package tj.app.quran_todo.common.similar

import tj.app.quran_todo.common.mushaf.AyahKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SimilarIndexTest {
    private val index = SimilarIndex.parse(SimilarFixtures.INDEX)

    // A family with every kind of op. The consensus has 6 words c0..c5; the places are in ayahs 10..14 of surah 3.
    private val rich = SimilarIndex.parse(
        """
        V	2
        F	1	N	77	5	1	-	c0 c1 c2 c3 c4 c5
        M	1	3:10	20	26	=
        M	1	3:11	20	26	S22=2,L24=4,#1
        M	1	3:12	20	25	O23=3,#2
        M	1	3:13	20	27	A22,#3
        M	1	3:14	20	26	M20-21=4-5,Z24-25=2-3,#4
        F	2	F	90	3	1	1	c0 c1
        M	2	3:10	21	23	fa23-25,fb19-20
        M	2	3:11	0	2	FA2-4
        M	2	3:12	3	4	P0,FA4,fb1-2
        """.trimIndent(),
    )

    @Test
    fun readsThePairsBestFirst() {
        assertEquals(listOf(SimilarAyah(AyahKey(7, 19), 81), SimilarAyah(AyahKey(2, 58), 20)), index.similar(AyahKey(2, 35)))
        assertEquals(listOf(SimilarAyah(AyahKey(7, 161), 70), SimilarAyah(AyahKey(2, 35), 20)), index.similar(AyahKey(2, 58)))
    }

    @Test
    fun aPairIsSymmetric() {
        for (ref in index.ayahs) {
            for (other in index.similar(ref)) {
                assertTrue(index.similar(other.ref).any { it.ref == ref && it.score == other.score }, "$ref <-> ${other.ref}")
            }
        }
    }

    @Test
    fun aPairTakesTheScoreOfItsBestFamily() {
        // 2:35 and 2:58 are in a weak family (20) only; add a strong one for the same two ayahs.
        val two = SimilarIndex.parse(
            "V\t2\nF\t1\tN\t20\t2\t1\t-\ta b\nM\t1\t2:35\t0\t2\t=\nM\t1\t2:58\t0\t2\t=\n" +
                "F\t2\tF\t88\t2\t1\t-\tc d\nM\t2\t2:35\t3\t5\t=\nM\t2\t2:58\t3\t5\t=\n",
        )
        assertEquals(listOf(SimilarAyah(AyahKey(2, 58), 88)), two.similar(AyahKey(2, 35)))
        assertEquals(1, two.pairCount)
    }

    @Test
    fun readsARefrainWithAllItsPlaces() {
        val group = index.repeats(AyahKey(55, 16))
        assertEquals(listOf(AyahKey(55, 13), AyahKey(55, 16), AyahKey(55, 18)), group)
        assertEquals(group, index.repeats(AyahKey(55, 13)))
        assertNull(index.repeats(AyahKey(2, 35)))
        assertTrue(index.similar(AyahKey(55, 13)).isEmpty())
        assertEquals(2, index.count(AyahKey(55, 13)))
        assertTrue(index.has(AyahKey(55, 18)))
        assertEquals(FamilyKind.Refrain, index.familiesOf(AyahKey(55, 13)).single().kind)
    }

    @Test
    fun aDamagedLineOrEntryCostsOnlyItself() {
        assertFalse(index.has(AyahKey(3, 4)))
        assertTrue(index.familiesOf(AyahKey(3, 4)).isEmpty())
        assertEquals(4, index.ayahs.size)
        assertEquals(3, index.pairCount)
        assertEquals(4, index.families.size)
    }

    @Test
    fun anEmptyIndexKnowsNothing() {
        for (empty in listOf(SimilarIndex.Empty, SimilarIndex.parse(""), SimilarIndex.parse("# only a comment\n\n"))) {
            assertTrue(empty.similar(AyahKey(2, 35)).isEmpty())
            assertNull(empty.repeats(AyahKey(55, 13)))
            assertEquals(0, empty.count(AyahKey(2, 35)))
            assertFalse(empty.has(AyahKey(2, 35)))
            assertTrue(empty.ayahs.isEmpty())
            assertTrue(empty.families.isEmpty())
            assertTrue(empty.familiesOf(AyahKey(2, 35)).isEmpty())
            assertTrue(empty.rulesOf(AyahKey(2, 35)).isEmpty())
            assertTrue(empty.sheetPlaces(AyahKey(2, 35)).isEmpty())
        }
    }

    @Test
    fun aFileOfAnotherVersionOrWithoutOneIsEmpty() {
        val body = "F\t1\tN\t50\t2\t1\t-\ta b\nM\t1\t2:35\t0\t2\t=\nM\t1\t2:58\t0\t2\t=\n"
        assertTrue(SimilarIndex.parse("V\t3\n$body").families.isEmpty())
        assertTrue(SimilarIndex.parse(body).families.isEmpty())
        assertEquals(1, SimilarIndex.parse("V\t2\n$body").families.size)
        // the old format (pairs) is no index
        assertTrue(SimilarIndex.parse("R\t3\t55:13\t55:16\t55:18\nP\t2:35\t7:19=81\n").families.isEmpty())
    }

    @Test
    fun aConfusabilityIsKeptInZeroToHundred() {
        val odd = SimilarIndex.parse(
            "V\t2\nF\t1\tN\t250\t2\t1\t-\ta b\nM\t1\t2:1\t0\t2\t=\nM\t1\t3:1\t0\t2\t=\n" +
                "F\t2\tN\t-5\t2\t1\t-\ta b\nM\t2\t2:1\t5\t7\t=\nM\t2\t3:2\t0\t2\t=\n",
        )
        assertEquals(listOf(100, 0), odd.similar(AyahKey(2, 1)).map { it.score })
    }

    @Test
    fun aFamilyThatIsNotShownGivesNoPairsAndNoMarks() {
        val hidden = SimilarIndex.parse("V\t2\nF\t1\tN\t90\t2\t0\t-\ta b\nM\t1\t2:1\t0\t2\t=\nM\t1\t3:1\t0\t2\t=\n")
        assertEquals(1, hidden.families.size)
        assertTrue(hidden.similar(AyahKey(2, 1)).isEmpty())
        assertFalse(hidden.has(AyahKey(2, 1)))
        assertEquals(1, hidden.familiesIn(setOf(AyahKey(2, 1), AyahKey(3, 1)), ScopeMode.Inside, shownOnly = false).size)
        assertTrue(hidden.familiesIn(setOf(AyahKey(2, 1), AyahKey(3, 1)), ScopeMode.Inside).isEmpty())
    }

    @Test
    fun readsTheOpsOfAPlace() {
        val family = rich.familiesOf(AyahKey(3, 11)).first { it.id == 1 }
        assertEquals(FamilyKind.Near, family.kind)
        assertEquals(listOf("c0", "c1", "c2", "c3", "c4", "c5"), family.consensus)
        val subst = family.memberOf(AyahKey(3, 11))!!
        assertEquals(listOf(OpKind.Subst, OpKind.Letter), subst.ops.map { it.kind })
        assertEquals(22..22, subst.ops[0].words)
        assertEquals(2..2, subst.ops[0].consensus)
        assertEquals(1, subst.form)
        assertEquals(setOf(22, 24), subst.ownDifferences)
        assertEquals(setOf(2, 4), subst.touchedConsensus)
        val omit = family.memberOf(AyahKey(3, 12))!!
        assertEquals(OpKind.Omit, omit.ops.single().kind)
        assertEquals(23, omit.ops.single().at)
        assertEquals(3..3, omit.ops.single().consensus)
        assertTrue(omit.ownDifferences.isEmpty())
        assertEquals(setOf(3), omit.touchedConsensus)
        assertTrue(family.memberOf(AyahKey(3, 10))!!.isPlain)
    }

    @Test
    fun aPlacePairsUpWithTheCommonPhraseWord_by_Word() {
        val family = rich.familiesOf(AyahKey(3, 10)).first { it.id == 1 }
        // plain: c0..c5 are the words 20..25
        assertEquals((0..5).associateWith { 20 + it }, family.memberOf(AyahKey(3, 10))!!.consensusMap)
        // a substituted c2 and a letter change of c4 have no counterpart
        assertEquals(mapOf(0 to 20, 1 to 21, 3 to 23, 5 to 25), family.memberOf(AyahKey(3, 11))!!.consensusMap)
        // c3 omitted: the words 20..24 are c0 c1 c2 c4 c5
        assertEquals(mapOf(0 to 20, 1 to 21, 2 to 22, 4 to 23, 5 to 24), family.memberOf(AyahKey(3, 12))!!.consensusMap)
        // an added word at 22
        assertEquals(mapOf(0 to 20, 1 to 21, 2 to 23, 3 to 24, 4 to 25, 5 to 26), family.memberOf(AyahKey(3, 13))!!.consensusMap)
        // two moved words (20-21 stand for c4 c5) and a word written in another division (24-25 for c2 c3)
        val moved = family.memberOf(AyahKey(3, 14))!!.consensusMap
        assertEquals(20, moved[4])
        assertEquals(21, moved[5])
        assertEquals(setOf(0, 1, 4, 5), moved.keys)
        assertEquals(setOf(20, 21, 22, 23), moved.values.toSet())
    }

    @Test
    fun theDifferingWordsOfAPlaceComeFromTheOpsOfBoth() {
        val family = rich.familiesOf(AyahKey(3, 10)).first { it.id == 1 }
        val usual = family.memberOf(AyahKey(3, 10))!!
        val subst = family.memberOf(AyahKey(3, 11))!!
        val omit = family.memberOf(AyahKey(3, 12))!!
        val added = family.memberOf(AyahKey(3, 13))!!
        // sheet of the usual place: the other place shows its own changed words
        assertEquals(listOf(22..22, 24..24), family.differingWords(subst, usual))
        // sheet of the changed place: the usual place shows the words that stand where it changed (c2 = word 22, c4 = word 24)
        assertEquals(listOf(22..22, 24..24), family.differingWords(usual, subst))
        // a word the other place omits: the usual place shows it (c3 = word 23)
        assertEquals(listOf(23..23), family.differingWords(usual, omit))
        assertEquals(emptyList(), family.differingWords(omit, usual))
        // an added word is shown in the place that has it; the other place has nothing to colour
        assertEquals(listOf(22..22), family.differingWords(added, usual))
        assertEquals(emptyList(), family.differingWords(usual, added))
    }

    @Test
    fun twoPlacesOfOneFormDoNotDifferFromEachOther() {
        val same = SimilarIndex.parse(
            "V\t2\nF\t1\tN\t70\t3\t1\t-\tc0 c1 c2\nM\t1\t2:1\t0\t3\t=\nM\t1\t3:1\t0\t3\tS1=1,#1\nM\t1\t4:1\t0\t3\tS1=1,#1\n",
        )
        val family = same.families.single()
        val a = family.memberOf(AyahKey(3, 1))!!
        val b = family.memberOf(AyahKey(4, 1))!!
        assertEquals(emptyList(), family.differingWords(a, b))
        assertEquals(listOf(1..1), family.differingWords(a, family.memberOf(AyahKey(2, 1))!!))
    }

    @Test
    fun aForkIsColouredInBothPlacesWhenOneOfThemForks() {
        val fork = rich.families.first { it.id == 2 }
        assertEquals(1, fork.parentId)
        val usual = fork.memberOf(AyahKey(3, 10))!!
        val forking = fork.memberOf(AyahKey(3, 11))!!
        // the forking place has no word before the phrase, so the words before it in the other place differ as well
        assertEquals(listOf(19..20, 23..25), fork.differingWords(usual, forking))
        assertEquals(listOf(2..4), fork.differingWords(forking, usual))
        assertEquals(setOf(2, 3, 4), forking.ownDifferences)
        assertEquals(19..20, usual.fork(after = false)?.words)
        assertFalse(usual.fork(after = true)!!.differs)
        // two places that both follow the usual way are not coloured
        val other = SimilarIndex.parse(
            "V\t2\nF\t1\tF\t90\t2\t1\t-\tc0 c1\nM\t1\t2:1\t0\t2\tfa2-3\nM\t1\t3:1\t0\t2\tfa2-3\nM\t1\t4:1\t0\t2\tFA2-3\n",
        ).families.single()
        assertEquals(emptyList(), other.differingWords(other.members[0], other.members[1]))
        assertEquals(listOf(2..3), other.differingWords(other.members[0], other.members[2]))
    }

    @Test
    fun aPartOfThePhraseIsPairedFromItsOwnStart() {
        val part = rich.families.first { it.id == 2 }.memberOf(AyahKey(3, 12))!!
        assertEquals(0..0, part.part)
        assertEquals(mapOf(0 to 3), part.consensusMap)
    }

    @Test
    fun theFamiliesOfAnAyahAreTheMostConfusableFirst() {
        assertEquals(listOf(2, 1), rich.familiesOf(AyahKey(3, 10)).map { it.id })
        assertEquals(listOf(10, 11, 12, 13, 14), rich.membersOf(1).map { it.ref.ayah })
        assertTrue(rich.membersOf(99).isEmpty())
        assertEquals(1, rich.family(1)?.id)
        assertNull(rich.family(99))
    }

    @Test
    fun aScopeAsksForFamiliesInsideOrWithTheRestOfTheQuran() {
        val two = setOf(AyahKey(3, 10), AyahKey(3, 11))
        val inside = rich.familiesIn(two, ScopeMode.Inside)
        assertEquals(listOf(1, 2), inside.map { it.family.id })
        assertEquals(listOf(10, 11), inside[0].members.map { it.ref.ayah })
        val one = setOf(AyahKey(3, 14))
        assertTrue(rich.familiesIn(one, ScopeMode.Inside).isEmpty())
        val with = rich.familiesIn(one, ScopeMode.WithQuran)
        assertEquals(listOf(1), with.map { it.family.id })
        assertEquals(5, with.single().members.size)
        assertTrue(rich.familiesIn(emptySet(), ScopeMode.WithQuran).isEmpty())
    }

    @Test
    fun theSheetListsTheBestFamiliesAndEachAyahOnce() {
        val places = rich.sheetPlaces(AyahKey(3, 10))
        // family 2 (90) first, then family 1 (77); 3:11 and 3:12 are in both but listed once, in the better family
        assertEquals(listOf(11, 12, 13, 14), places.map { it.member.ref.ayah }.sorted())
        assertEquals(setOf(1), places.map { it.family.id }.toSet()) // family 1 shares 6 words of 3:10, family 2 only 3
        assertEquals(4, rich.count(AyahKey(3, 10)))
    }

    @Test
    fun theVariantRulesAreFoundByAyahAndByScope() {
        val rule = index.rulesOf(AyahKey(2, 35)).single()
        assertEquals("a b", rule.core)
        assertEquals(listOf(true, false), rule.variants.map { it.majority })
        assertEquals("a b [no c]", rule.variants[1].form)
        assertEquals(listOf(AyahKey(2, 35), AyahKey(2, 58), AyahKey(7, 19)), rule.ayahs)
        assertEquals(listOf(1), index.rulesIn(setOf(AyahKey(2, 58))).map { it.id })
        assertTrue(index.rulesIn(setOf(AyahKey(1, 1))).isEmpty())
        assertTrue(index.rulesOf(AyahKey(7, 161)).isEmpty())
    }

    @Test
    fun aDamagedOpCostsOnlyItsPlace() {
        val broken = SimilarIndex.parse("V\t2\nF\t1\tN\t50\t3\t1\t-\ta b\nM\t1\t2:1\t0\t2\tS1x\nM\t1\t3:1\t0\t2\t=\nM\t1\t4:1\t0\t2\t=\n")
        assertEquals(listOf(AyahKey(3, 1), AyahKey(4, 1)), broken.families.single().members.map { it.ref })
        assertNotNull(broken.similar(AyahKey(3, 1)).singleOrNull())
    }
}
