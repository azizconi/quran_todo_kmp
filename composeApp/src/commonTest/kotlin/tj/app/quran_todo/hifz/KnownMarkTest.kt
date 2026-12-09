package tj.app.quran_todo.hifz

import tj.app.quran_todo.common.analytics.AnalyticsBuckets
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.hifz.known.AyahSpan
import tj.app.quran_todo.hifz.known.KnownOps
import tj.app.quran_todo.hifz.known.KnownPreviews
import tj.app.quran_todo.hifz.known.KnownQuick
import tj.app.quran_todo.hifz.known.KnownSelection
import tj.app.quran_todo.hifz.known.KnownStrength
import tj.app.quran_todo.hifz.model.AyahRange
import tj.app.quran_todo.hifz.model.PassageStage
import tj.app.quran_todo.hifz.schedule.Coverage
import tj.app.quran_todo.hifz.schedule.LearnedAyahs
import tj.app.quran_todo.ui.common.JuzIndex
import tj.app.quran_todo.ui.i18n.knownCopy
import tj.app.quran_todo.ui.known.JuzKnownStatus
import tj.app.quran_todo.ui.known.JuzSheetModel
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** The bulk "I know it" (`hifz/known`): selections, the pure operation, the preview and the snapshot for "Undo". */
class KnownMarkTest {
    private val m = Fx.flat // 10 ayahs a page, a page never mixes surahs
    private val today = 20_000

    private fun apply(
        passages: List<tj.app.quran_todo.hifz.model.Passage> = emptyList(),
        selection: KnownSelection,
        strength: KnownStrength = KnownStrength.SOLID,
        circle: Int = 7,
    ) = KnownOps.apply(passages, selection.spans, strength, circle, today, m)

    // ---- selections ----

    @Test
    fun juzOneIsFatihaAndTheBeginningOfBaqarah() {
        val selection = KnownSelection.juz(1)
        assertEquals(listOf(AyahSpan(1, 1, 7), AyahSpan(2, 1, 141)), selection.spans)
        assertEquals(148, selection.ayahCount)
    }

    @Test
    fun juzThirtyIsTheLastThirtySevenSurahs() {
        val selection = KnownSelection.juz(30)
        assertEquals(37, selection.spans.size)
        assertEquals(AyahSpan(78, 1, 40), selection.spans.first())
        assertEquals(AyahSpan(114, 1, 6), selection.spans.last())
        assertEquals(JuzIndex.ayahCount(30), selection.ayahCount)
    }

    @Test
    fun aRangeOverThreeSurahsIsSplitBySurah() {
        val selection = KnownSelection.range(112, 3, 114, 2)
        assertEquals(listOf(AyahSpan(112, 3, 4), AyahSpan(113, 1, 5), AyahSpan(114, 1, 2)), selection.spans)
    }

    @Test
    fun aReversedRangeIsSwappedSilently() {
        assertEquals(KnownSelection.range(112, 3, 114, 2), KnownSelection.range(114, 2, 112, 3))
        assertEquals(KnownSelection.range(2, 10, 2, 20), KnownSelection.range(2, 20, 2, 10))
    }

    @Test
    fun theSelectionIsNormalizedAndMergedInMushafOrder() {
        val selection = KnownSelection.EMPTY
            .addSurah(3)
            .addRange(2, 100, 2, 141)
            .addRange(2, 142, 2, 150) // touches: merged
            .addSurahUpTo(1, 3)
            .addSurahUpTo(1, 7) // overlaps: merged
            .addSpans(listOf(AyahSpan(2, 500, 600), AyahSpan(0, 1, 2), AyahSpan(115, 1, 1))) // outside the Quran: dropped
        assertEquals(listOf(AyahSpan(1, 1, 7), AyahSpan(2, 100, 150), AyahSpan(3, 1, 200)), selection.spans)
    }

    @Test
    fun anAyahOutOfASurahIsClamped() {
        assertEquals(listOf(AyahSpan(112, 1, 4)), KnownSelection.surahUpTo(112, 99).spans)
    }

    @Test
    fun removingFromTheSelectionCutsSpans() {
        val selection = KnownSelection.juz(1).removeRange(2, 50, 2, 60)
        assertEquals(listOf(AyahSpan(1, 1, 7), AyahSpan(2, 1, 49), AyahSpan(2, 61, 141)), selection.spans)
        assertEquals(KnownSelection.surah(2), KnownSelection.surah(2).removeJuz(30))
        assertTrue(KnownSelection.juz(1).removeJuz(1).isEmpty)
    }

    // ---- the operation ----

    @Test
    fun markingAJuzMakesOldPassagesCutByPage() {
        val result = apply(selection = KnownSelection.juz(1))
        assertEquals(148, result.addedAyahs)
        assertTrue(result.added.all { it.stage == PassageStage.OLD && it.id == 0L && it.lastReviewedEpochDay == null })
        assertEquals(setOf(1, 2), result.changedSurahs)
        val coverage = Coverage(result.passages, m)
        assertEquals(7, coverage.coveredCount(1))
        assertEquals(141, coverage.coveredCount(2))
        assertEquals(null, coverage.firstUncovered(1))
        assertEquals(142, coverage.firstUncovered(2))
    }

    @Test
    fun markingTheSameThingTwiceChangesNothing() {
        val first = apply(selection = KnownSelection.juz(1))
        val second = apply(first.passages, KnownSelection.juz(1))
        assertEquals(0, second.addedAyahs)
        assertEquals(first.passages, second.passages)
        assertTrue(KnownOps.snapshot(first.passages, second, false, null).isEmpty)
    }

    @Test
    fun aYetCoveredAyahKeepsItsPassageAndTheLadder() {
        val onLadder = Fx.passage(1, 2, 12, 14, PassageStage.R7, due = today + 2, last = today - 5, lapses = 1, hard = mapOf(13 to 2))
        val old = Fx.passage(2, 2, 30, 35, PassageStage.OLD, last = today - 3)
        val result = apply(listOf(onLadder, old), KnownSelection.surahUpTo(2, 40))
        assertEquals(onLadder, result.passages.first { it.id == 1L })
        assertEquals(old, result.passages.first { it.id == 2L })
        // 40 ayahs, 3 on the ladder and 6 old are skipped.
        assertEquals(31, result.addedAyahs)
        assertTrue(result.added.none { it.startAyah in 12..14 || it.startAyah in 30..35 })
        // The ladder passage is not learned yet, so the ayahs 12..14 do not count as learned.
        val learned = LearnedAyahs(result.passages, m)
        assertFalse(learned.isLearned(2, 13))
        assertTrue(learned.isLearned(2, 1))
    }

    @Test
    fun shakyPassagesAreR14AndTheirDueDaysStayWithinTheDailyLoad() {
        // 2:1-141 is 15 pages (1 page = 10 ayahs here), a circle of 7 days: at most ceil(15 / 7) = 3 pages a day.
        val oldCircle = Fx.passage(1, 3, 1, 200, PassageStage.OLD) // 20 pages
        val result = apply(listOf(oldCircle), KnownSelection.surahUpTo(2, 141), KnownStrength.SHAKY, circle = 7)
        assertEquals(141, result.addedAyahs)
        assertTrue(result.added.all { it.stage == PassageStage.R14 && it.nextDueEpochDay != null })
        val perDay = result.added.groupBy { it.nextDueEpochDay!! }.mapValues { (_, list) -> list.sumOf { it.ayahCount.let { n -> (n + 9) / 10 } } }
        assertTrue(perDay.keys.all { it in today + 1..today + 7 }, "all due inside the first 7 days: ${perDay.keys}")
        assertTrue(perDay.values.all { it <= 3 }, "at most 3 pages a day: $perDay")
        // The whole day: the manzil portion of the old part plus the shaky part.
        val preview = KnownPreviews.compute(KnownSelection.surahUpTo(2, 141), listOf(oldCircle), null, KnownStrength.SHAKY, 7, m)
        assertEquals(3 + 3, preview.chosenLoad.pagesPerDay) // ceil(20/7) + ceil(15/7)
        // R14 counts as learned: the progress of the person does not drop.
        assertEquals(141, LearnedAyahs(result.passages, m).let { l -> (1..141).count { l.isLearned(2, it) } })
    }

    @Test
    fun shakyDueDaysAreSpreadEvenlyOverALongCircle() {
        val result = apply(selection = KnownSelection.surah(2), strength = KnownStrength.SHAKY, circle = 30)
        val days = result.added.map { it.nextDueEpochDay!! }
        assertEquals(today + 1, days.min())
        assertTrue(days.max() <= today + 30)
        assertTrue(days.groupingBy { it }.eachCount().values.all { it <= 2 }, "29 pages over 30 days: one or two a day")
    }

    @Test
    fun undoGivesBackThePassagesAndTheHardMarksExactly() {
        val before = listOf(
            Fx.passage(1, 2, 12, 14, PassageStage.R7, due = today + 2, last = today - 5, lapses = 1, hard = mapOf(13 to 2)),
            Fx.passage(2, 2, 100, 110, PassageStage.OLD, last = today - 9, hard = mapOf(101 to 1, 105 to 2)),
            Fx.passage(3, 5, 1, 10, PassageStage.R3, due = today + 1),
        )
        val applied = apply(before, KnownSelection.surah(2).addSurah(114).addSurah(5))
        assertNotEquals(before.size, applied.passages.size)
        val undo = KnownOps.snapshot(before, applied, circleChanged = true, circleBefore = 7)
        assertEquals(listOf(2, 114), undo.surahs.filter { it != 5 }, "the surahs that got new passages")
        assertEquals(before.filter { it.surah in undo.surahs }, undo.passages.sortedBy { it.id })
        val restored = KnownOps.restore(applied.passages, undo)
        assertEquals(before.toSet(), restored.toSet())
        assertEquals(before.size, restored.size)
        assertEquals(mapOf(101 to 1, 105 to 2), restored.first { it.id == 2L }.hard)
        assertTrue(undo.circleChanged && undo.circleBefore == 7)
    }

    @Test
    fun theNextLessonAfterMarkingTheStartOfBaqarahIsAyah142() {
        val plan = Fx.plan(order = listOf(2), daily = 5)
        val preview = KnownPreviews.compute(KnownSelection.surahUpTo(2, 141), emptyList(), plan, KnownStrength.SOLID, 7, m)
        assertEquals(AyahRange(2, 142, 146), preview.nextLesson)
        assertTrue(preview.nextLessonChanged)
        assertFalse(preview.planFinished)
        assertEquals(141, preview.newAyahs)
        assertEquals(15, preview.newPages) // 141 ayahs at 10 a page
        assertEquals(listOf(2), preview.surahs)
    }

    @Test
    fun markingTheWholePlanFinishesIt() {
        val plan = Fx.plan(order = listOf(113, 114))
        val preview = KnownPreviews.compute(KnownSelection.range(113, 1, 114, 6), emptyList(), plan, KnownStrength.SOLID, 7, m)
        assertTrue(preview.planFinished)
        assertEquals(null, preview.nextLesson)
    }

    @Test
    fun noPlanMeansNoNextLesson() {
        val preview = KnownPreviews.compute(KnownSelection.juz(30), emptyList(), null, KnownStrength.SOLID, 7, m)
        assertEquals(null, preview.nextLesson)
        assertFalse(preview.nextLessonChanged)
        assertEquals(JuzIndex.ayahCount(30), preview.newAyahs)
        assertTrue(preview.canMark)
    }

    @Test
    fun theSummaryCountsOnlyNewAyahsAndSaysWhatStaysOnTheLadder() {
        val passages = listOf(
            Fx.passage(1, 2, 1, 10, PassageStage.R3, due = today + 1),
            Fx.passage(2, 2, 11, 30, PassageStage.OLD),
        )
        val preview = KnownPreviews.compute(KnownSelection.surahUpTo(2, 50), passages, null, KnownStrength.SOLID, 7, m)
        assertEquals(50, preview.selectedAyahs)
        assertEquals(20, preview.newAyahs)
        assertEquals(30, preview.alreadyKnownAyahs)
        assertEquals(10, preview.onLadderAyahs)
        val everything = KnownPreviews.compute(KnownSelection.surahUpTo(2, 30), passages, null, KnownStrength.SOLID, 7, m)
        assertFalse(everything.canMark, "already marked: the button is off")
        assertEquals(0, everything.newAyahs)
    }

    @Test
    fun theSummaryOffersThreeCirclesAndAnAdvice() {
        val preview = KnownPreviews.compute(KnownSelection.juz(30), emptyList(), null, KnownStrength.SOLID, 7, m)
        assertEquals(listOf(7, 14, 30), preview.circles.map { it.days })
        assertTrue(preview.circles[0].pagesPerDay >= preview.circles[1].pagesPerDay && preview.circles[1].pagesPerDay >= preview.circles[2].pagesPerDay)
        assertTrue(preview.suggestedDays in 7..30)
    }

    @Test
    fun theWholeQuranInOneCall() {
        val whole = KnownSelection.wholeQuran()
        assertEquals(6236, whole.ayahCount)
        val result = apply(selection = whole)
        assertEquals(6236, result.addedAyahs)
        assertEquals(114, result.changedSurahs.size)
        val again = apply(result.passages, whole)
        assertEquals(0, again.addedAyahs)
        val preview = KnownPreviews.compute(whole, emptyList(), Fx.plan(listOf(1, 2)), KnownStrength.SHAKY, 30, m)
        assertEquals(6236, preview.newAyahs)
        assertTrue(preview.planFinished)
    }

    // ---- helpers of the screens ----

    @Test
    fun theJuzSheetModelSaysNotStartedPartlyOrKnown() {
        val none = JuzSheetModel.of(1, emptyMap(), emptyMap())
        assertEquals(JuzKnownStatus.NOT_STARTED, none.status)
        assertEquals(148, none.newAyahs)
        assertFalse(none.needsConfirmationOnForget)

        val covered = mapOf(1 to (1..7).toSet(), 2 to (1..50).toSet())
        val partly = JuzSheetModel.of(1, covered, covered)
        assertEquals(JuzKnownStatus.PARTLY, partly.status)
        assertEquals(57, partly.coveredCount)
        assertEquals(57, partly.lostAyahsOnForget)
        assertTrue(partly.needsConfirmationOnForget)

        val all = mapOf(1 to (1..7).toSet(), 2 to (1..141).toSet())
        assertEquals(JuzKnownStatus.KNOWN, JuzSheetModel.of(1, all, all).status)
        // All covered but still on the ladder is not "known" yet.
        assertEquals(JuzKnownStatus.PARTLY, JuzSheetModel.of(1, all, emptyMap()).status)
        assertEquals("الم", none.arabicName)
    }

    @Test
    fun theQuickEntriesCountWhatTheyWouldAdd() {
        val covered = setOf(1, 2, 3, 50)
        assertEquals(137, KnownQuick.newAyahsUpTo(2, 141, covered - 50 + 5)) // covered 1,2,3,5 -> 141 - 4
        assertEquals(4, KnownQuick.alreadyUpTo(2, 141, covered))
        assertEquals(0, KnownQuick.newAyahsUpTo(1, 7, (1..7).toSet()))
        assertEquals("surah", KnownQuick.modeOf(listOf(AyahSpan(112, 1, 4))))
        assertEquals("up_to_ayah", KnownQuick.modeOf(listOf(AyahSpan(2, 1, 141))))
        assertEquals("ayah", KnownQuick.modeOf(listOf(AyahSpan(2, 5, 5))))
        assertEquals("surah_part", KnownQuick.modeOf(listOf(AyahSpan(2, 5, 9))))
        assertEquals("range", KnownQuick.modeOf(KnownSelection.juz(1).spans))
    }

    @Test
    fun theUndoBarSaysTheRightPluralInEveryLanguage() {
        assertEquals("Отмечено: 1 аят", knownCopy(AppLanguage.RU).marked(1))
        assertEquals("Отмечено: 3 аята", knownCopy(AppLanguage.RU).marked(3))
        assertEquals("Отмечено: 712 аятов", knownCopy(AppLanguage.RU).marked(712))
        assertEquals("Отмечено: 21 аят", knownCopy(AppLanguage.RU).marked(21))
        assertEquals("Marked: 1 ayah", knownCopy(AppLanguage.EN).marked(1))
        assertEquals("Marked: 2 ayahs", knownCopy(AppLanguage.EN).marked(2))
        for (language in AppLanguage.entries) {
            val copy = knownCopy(language)
            assertTrue(copy.marked(5).contains("5"))
            assertTrue(copy.upToAyahCount(0) == copy.alreadyMarked)
            assertTrue(copy.fromSurahStartTo("2:141").contains("2:141"))
            assertTrue(copy.repetition(4, 7).contains("4"))
        }
    }

    @Test
    fun theTelemetryBucketsAreClosedLists() {
        assertContentEquals(
            listOf("1", "2-20", "21-100", "101-500", "500+"),
            listOf(1, 20, 100, 500, 6236).map(AnalyticsBuckets::knownAyahs),
        )
        assertEquals(listOf("7", "7", "14", "30"), listOf(3, 7, 10, 30).map(AnalyticsBuckets::circleDays))
    }
}
