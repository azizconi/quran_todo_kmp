package tj.app.quran_todo.ui.similar

import tj.app.quran_todo.common.mushaf.AyahKey
import tj.app.quran_todo.common.similar.FamilyKind
import tj.app.quran_todo.common.similar.OpKind
import tj.app.quran_todo.common.similar.ScopeMode
import tj.app.quran_todo.common.similar.SimilarIndex
import tj.app.quran_todo.common.similar.normalizedWords
import tj.app.quran_todo.common.similar.similarWords
import tj.app.quran_todo.common.similar.wordDiff
import tj.app.quran_todo.ui.reader.RubElHizbSign
import tj.app.quran_todo.ui.reader.splitBismillah
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * The index of similar passages that ships in the app (`files/quran/similar.tsv`, phrase families v2) against the text that ships next to
 * it (`quran-uthmani.tsv`), through the real code of the app: every place decodes to the words of its ayah (the word indices are the
 * words [similarWords] sees), the words that the file pairs with the common phrase are the same words, the known places are there with
 * the right kind of difference, the refrains are whole.
 */
class SimilarIndexDataTest {
    private val resources = File("src/commonMain/composeResources/files/quran")
    private val index: SimilarIndex = SimilarIndex.parse(File(resources, "similar.tsv").readText())

    /** The text of every ayah as the screens draw it: `splitBismillah`. */
    private val texts: Map<AyahKey, String> by lazy {
        File(resources, "quran-uthmani.tsv").readLines().filter { it.startsWith("A\t") }.associate { line ->
            val fields = line.split('\t')
            val surah = fields[2].toInt()
            val ayah = fields[3].toInt()
            AyahKey(surah, ayah) to splitBismillah(surah, ayah, fields.last())
        }
    }

    private fun key(text: String) = AyahKey.parse(text)!!

    private fun familiesWith(vararg refs: String) = index.familiesOf(key(refs[0])).filter { family -> refs.all { r -> family.memberOf(key(r)) != null } }

    @Test
    fun theFileHasTheFamiliesOfTheScriptAndTheCountsAreSane() {
        assertTrue(index.families.size in 1_900..2_200, "families: ${index.families.size}")
        assertTrue(index.families.sumOf { it.members.size } in 6_000..8_500)
        assertTrue(index.families.all { it.sizeInQuran == it.members.size }, "sizeInQuran is the number of places")
        assertTrue(index.families.all { it.shown })
        assertTrue(index.families.filter { it.kind != FamilyKind.Refrain }.all { it.members.size <= 15 })
        val byKind = index.families.groupingBy { it.kind }.eachCount()
        assertTrue(byKind.getValue(FamilyKind.Near) in 1_000..1_400, "$byKind")
        assertTrue(byKind.getValue(FamilyKind.Fork) in 600..900, "$byKind")
        assertTrue(byKind.getValue(FamilyKind.Identical) in 20..80, "$byKind")
        assertTrue(byKind.getValue(FamilyKind.Refrain) in 10..20, "$byKind")
        assertTrue(index.ayahs.size in 3_000..3_800, "ayahs with likes: ${index.ayahs.size}")
        assertTrue(index.pairCount in 8_000..16_000, "pairs: ${index.pairCount}")
        assertTrue(index.rules.size in 800..1_100, "rules: ${index.rules.size}")
        // what the sheet lists is limited
        assertTrue(index.ayahs.all { index.sheetPlaces(it).size in 1..15 })
    }

    @Test
    fun everyPairIsSymmetric() {
        for (ref in index.ayahs) {
            for (other in index.similar(ref)) {
                val back = index.similar(other.ref).firstOrNull { it.ref == ref }
                assertNotNull(back, "$ref -> ${other.ref} has no way back")
                assertEquals(other.score, back.score)
            }
        }
    }

    @Test
    fun everyPlaceIsInsideItsAyahAndItsPairedWordsAreTheSameWords() {
        // The decoding of the ops is checked against the text for ALL places: the words of the consensus that the file pairs with a word of
        // the ayah are that very word, in the normalization of the app (which is the one of the script).
        var paired = 0
        for (family in index.families) {
            for (member in family.members) {
                val words = similarWords(texts.getValue(member.ref)).words
                assertTrue(member.from >= 0 && member.to <= words.size && member.from < member.to, "${member.ref}: ${member.from}-${member.to} of ${words.size}")
                for ((x, j) in member.consensusMap) {
                    assertTrue(x in family.consensus.indices && j in member.from until member.to, "family ${family.id} ${member.ref}: $x -> $j")
                    assertEquals(family.consensus[x], words[j], "family ${family.id} ${member.ref}: consensus word $x and word $j")
                    paired++
                }
                for (j in member.ownDifferences) assertTrue(j in words.indices, "${member.ref}: difference at $j")
                for (fork in member.forks) assertTrue(fork.words.last < words.size, "${member.ref}: fork ${fork.words}")
                if (family.kind != FamilyKind.Refrain) assertTrue(member.consensusMap.isNotEmpty(), "family ${family.id} ${member.ref} pairs no word")
            }
        }
        assertTrue(paired > 30_000, "paired words: $paired")
    }

    @Test
    fun theKnownSetsAreInOneFamilyEach() {
        // The 30 reference sets of the script (scripts/mutashabihat_v2/eval.py); 3:62 / 38:65 is a stock phrase in 20 places and is not shown.
        val refs = listOf(
            "2:35 7:19", "2:58 7:161", "2:49 7:141 14:6", "2:173 16:115 6:145", "2:62 5:69", "3:126 8:10", "2:136 3:84", "2:61 3:112", "2:120 2:145",
            "3:11 8:52", "2:57 7:160", "5:6 4:43", "14:35 2:126", "6:151 17:31", "7:80 27:54", "11:84 7:85", "7:59 11:50", "10:61 34:3", "2:40 2:47",
            "7:73 11:61", "28:20 36:20", "3:40 3:47", "6:95 3:27", "2:48 2:123", "7:12 38:76", "11:39 39:40", "11:93 39:39", "6:135 39:39", "11:93 6:135",
        )
        for (set in refs) {
            val keys = set.split(' ')
            assertTrue(familiesWith(*keys.toTypedArray()).isNotEmpty(), "$set is in no family")
        }
        assertTrue(familiesWith("3:62", "38:65").isEmpty())
    }

    @Test
    fun theOrderOfTheWordsOfTheVillageIsAMovedOp() {
        // 2:58 and 7:161: "وقولوا حطة" and "وادخلوا الباب سجدا" stand in the other order.
        val family = familiesWith("2:58", "7:161").first { it.kind == FamilyKind.Near }
        val araf = family.memberOf(key("7:161"))!!
        assertTrue(araf.ops.any { it.kind == OpKind.Moved }, "ops of 7:161: ${araf.ops.map { it.kind }}")
        assertTrue(index.similar(key("2:58")).any { it.ref == key("7:161") })
        val place = index.sheetPlaces(key("2:58")).first { it.member.ref == key("7:161") }
        assertTrue(place.differingWords().isNotEmpty())
    }

    @Test
    fun theClosestPlaceIsFirstInTheSheet() {
        for ((asked, first) in listOf("2:58" to "7:161", "84:7" to "84:10", "2:48" to "2:123")) {
            assertEquals(key(first), index.sheetPlaces(key(asked)).first().member.ref, "first place of $asked")
        }
        // 2:58 shares only two words with "فكلوا منها واطعموا": it is no place of that family
        assertTrue(index.familiesOf(key("2:58")).none { it.consensus.take(3) == listOf("فكلوا", "منها", "واطعموا") })
        // every place shares at least three exact words with its family's phrase (or the whole phrase when it is shorter)
        for (family in index.families.filter { it.kind != FamilyKind.Refrain }) {
            for (member in family.members) {
                // a word that differs only by a conjunction (the fa / wa before the phrase) is a shared word too
                val shared = member.consensusMap.size + member.ops.count { it.kind == OpKind.Letter }
                assertTrue(shared >= minOf(3, family.consensus.size), "family ${family.id} ${member.ref}")
            }
        }
        // the famous pair is highly confusable
        assertTrue(familiesWith("2:58", "7:161").first { it.kind == FamilyKind.Near }.confusability >= 80)
    }

    @Test
    fun theTwoEndsOfTheBookAreAForkNotAReplacement() {
        // 84:7 and 84:10: "فأما من أوتي كتابه" and then "بيمينه" / "وراء ظهره".
        val family = familiesWith("84:7", "84:10").first()
        val seven = family.memberOf(key("84:7"))!!
        val ten = family.memberOf(key("84:10"))!!
        // 84:10 forks after the phrase: the words "وراء ظهره" are shown as differing, and 84:7 shows its "بيمينه" and the first word
        val words10 = similarWords(texts.getValue(key("84:10"))).words
        val shown10 = family.differingWords(ten, seven).flatMap { it.toList() }.map { words10[it] }
        assertTrue("وراء" in shown10, "$shown10")
        val words7 = similarWords(texts.getValue(key("84:7"))).words
        val shown7 = family.differingWords(seven, ten).flatMap { it.toList() }.map { words7[it] }
        assertTrue("بيمينه" in shown7, "$shown7")
        assertTrue(ten.forks.any { it.after && it.differs })
    }

    @Test
    fun aWordOfTheMushafSpellingIsNoDifference_amilOfTheBaqaraAndAzZumar() {
        // 6:135 "إِنِّى عَامِلٌ" and 39:39 "إِنِّى عَٰمِلٌ" are the same word: neither card colours it.
        val family = familiesWith("6:135", "39:39").first { it.kind == FamilyKind.Near }
        val a = family.memberOf(key("6:135"))!!
        val b = family.memberOf(key("39:39"))!!
        val wordsA = similarWords(texts.getValue(key("6:135"))).words
        val wordsB = similarWords(texts.getValue(key("39:39"))).words
        assertTrue("عامل" in wordsA && "عامل" in wordsB)
        val shownA = family.differingWords(a, b).flatMap { it.toList() }.map { wordsA[it] }
        val shownB = family.differingWords(b, a).flatMap { it.toList() }.map { wordsB[it] }
        assertFalse("عامل" in shownA || "عامل" in shownB, "$shownA / $shownB")
        // and 11:93 differs from them by "سوف" without the "ف", not by "عامل"
        val hud = familiesWith("6:135", "11:93").first { it.kind == FamilyKind.Near }
        val wordsH = similarWords(texts.getValue(key("11:93"))).words
        val shownH = hud.differingWords(hud.memberOf(key("11:93"))!!, hud.memberOf(key("6:135"))!!).flatMap { it.toList() }.map { wordsH[it] }
        assertTrue("سوف" in shownH && "عامل" !in shownH, "$shownH")
    }

    @Test
    fun theRefrainsAreWhole() {
        val rahman = index.repeats(AyahKey(55, 13))
        assertNotNull(rahman)
        assertEquals(31, rahman.size)
        assertEquals(AyahKey(55, 77), rahman.last())
        assertTrue(rahman.all { it.surah == 55 })
        assertEquals(rahman, index.repeats(AyahKey(55, 40)))
        // "Woe that Day to the deniers" is in Al-Mursalat ten times and once in Al-Mutaffifin.
        val woe = assertNotNull(index.repeats(AyahKey(77, 15)))
        assertEquals(11, woe.size)
        assertTrue(AyahKey(83, 10) in woe)
        // a refrain is not listed as similar to itself, and the whole ayah is its place
        assertTrue(index.similar(AyahKey(55, 13)).none { it.ref in rahman })
        val family = index.familiesOf(AyahKey(55, 13)).single { it.kind == FamilyKind.Refrain }
        val words = similarWords(texts.getValue(AyahKey(55, 13))).words
        assertEquals(words, family.consensus)
        assertTrue(family.members.all { it.from == 0 && it.isPlain })
    }

    @Test
    fun aScopeGivesTheFamiliesInsideAJuzOrSurah() {
        // The first part of the Quran: Al-Fatiha and Al-Baqara 1-141, "inside"; a family with one place there is "with the Quran".
        val juz1 = texts.keys.filter { it.surah == 1 || (it.surah == 2 && it.ayah <= 141) }.toSet()
        val inside = index.familiesIn(juz1, ScopeMode.Inside)
        assertTrue(inside.size in 20..80, "families inside juz 1: ${inside.size}")
        assertTrue(inside.all { f -> f.members.size >= 2 && f.members.all { it.ref in juz1 } })
        val with = index.familiesIn(juz1, ScopeMode.WithQuran)
        assertTrue(with.size > inside.size)
        assertTrue(with.all { f -> f.members.any { it.ref in juz1 } && f.members.size == f.family.members.size })
        assertTrue(index.rulesIn(juz1).isNotEmpty())
    }

    @Test
    fun theVariantRulesHaveTheUsualFormAndTheExceptions() {
        val abiding = index.rules.first { it.core == "خالدين فيها" }
        assertTrue(abiding.variants.first().majority)
        assertTrue(abiding.variants.first().ayahs.size >= 20, "the usual form: ${abiding.variants.first().ayahs.size}")
        assertTrue(abiding.variants.size >= 2)
        assertTrue(index.rulesOf(abiding.ayahs.first()).contains(abiding))
        val soon = index.rules.first { it.core == "فسوف تعلمون" }
        assertTrue(soon.variants.any { it.ayahs.contains(AyahKey(6, 135)) })
    }

    @Test
    fun theWordsOfTheSheetMatchInTheCodeOfTheApp() {
        // The sheet colours words of the family; the same pair compared by the diff of the app shares words. (A family can be a pattern with
        // other words in it, "messengers from you reciting to you" against "from them ... to them": a few pairs share no word.)
        var checked = 0
        var sharing = 0
        for (ref in index.ayahs.filterIndexed { i, _ -> i % 7 == 0 }) {
            for (place in index.sheetPlaces(ref)) {
                val diff = wordDiff(texts.getValue(ref), texts.getValue(place.member.ref))
                if (diff.a.matched >= 2) sharing++
                checked++
            }
        }
        assertTrue(checked > 1_000, "only $checked places checked")
        assertTrue(sharing >= checked * 0.95, "$sharing of $checked share two words")
    }

    @Test
    fun theBismillahOfTheFirstAyahIsNotAWord() {
        // Al-Baqara 1 begins with the Bismillah in the text of the database; what is shown and compared is "الم" only.
        val shown = texts.getValue(AyahKey(2, 1))
        assertEquals(1, similarWords(shown).size)
        // Al-Fatiha 1 IS the Bismillah: its four words stay.
        assertEquals(4, similarWords(texts.getValue(AyahKey(1, 1))).size)
        // So the four words of the Bismillah never make a family of the first ayahs of two surahs on their own: every place is a real phrase.
        for (family in index.families) {
            for (member in family.members) assertTrue(member.to <= similarWords(texts.getValue(member.ref)).size)
        }
    }

    @Test
    fun theRubElHizbSignIsNotInTheComparedText() {
        val withSign = File(resources, "quran-uthmani.tsv").readLines().filter { it.startsWith("A\t") && RubElHizbSign in it.split('\t').last() }
        assertTrue(withSign.size > 150)
        for (line in withSign.take(40)) {
            val fields = line.split('\t')
            val shown = splitBismillah(fields[2].toInt(), fields[3].toInt(), fields.last())
            assertFalse(RubElHizbSign in shown)
            assertEquals(normalizedWords(fields.last()).words, normalizedWords(shown).words)
            assertEquals(similarWords(fields.last()).words, similarWords(shown).words)
        }
    }

    @Test
    fun anAyahWithoutLikesHasNone() {
        val alone = texts.keys.first { index.familiesOf(it).isEmpty() }
        assertFalse(index.has(alone))
        assertEquals(0, index.count(alone))
        assertTrue(index.similar(alone).isEmpty() && index.sheetPlaces(alone).isEmpty() && index.repeats(alone) == null)
        assertEquals(0, SimilarIndex.Empty.count(AyahKey(2, 35)))
        // 2:35 has likes but is no refrain
        assertTrue(index.has(AyahKey(2, 35)) && index.repeats(AyahKey(2, 35)) == null)
    }
}
