package tj.app.quran_todo.ui.lesson

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.delay
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import tj.app.quran_todo.common.audio.ReaderAudioOutput
import tj.app.quran_todo.common.audio.ReaderAudioSession
import tj.app.quran_todo.hifz.EpochDayTicker
import tj.app.quran_todo.hifz.Fx
import tj.app.quran_todo.hifz.model.PassageStage
import tj.app.quran_todo.hifz.model.ReviewGrade
import tj.app.quran_todo.hifz.model.ReviewKind
import tj.app.quran_todo.ui.platform.MemoryKeyValueStore
import tj.app.quran_todo.ui.playback.PlaybackController
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.state.testUiPrefs
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class LessonViewModelTest {
    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val day = 20_000
    private val surah = 78

    private object SilentAudio : ReaderAudioOutput {
        override fun play(url: String, onError: () -> Unit, onComplete: () -> Unit) = Unit
        override fun pause() = Unit
        override fun resume() = Unit
        override fun setPlaybackSpeed(speed: Float) = Unit
        override fun getPositionMs() = 0L
        override fun getDurationMs() = 1_000L
        override fun stop() = Unit
    }

    private inner class Fixture(
        scope: TestScope,
        val hifz: FakeHifz,
        val text: FakeLessonText,
        val store: MemoryKeyValueStore = MemoryKeyValueStore(),
    ) {
        var nowMs: Long = day * 86_400_000L + 12 * 3_600_000L
        val ticker = EpochDayTicker(scope = scope.backgroundScope, clock = { Instant.fromEpochMilliseconds(nowMs) }, zone = { TimeZone.UTC })
        val prefs: UiPrefs = testUiPrefs(store)
        val vm = LessonViewModel(
            hifz, ticker, text, prefs,
            PlaybackController(
                ReaderAudioSession(
                    scope.backgroundScope, SilentAudio,
                    source = { ayah, _ -> delay(0); ayah.numberInSurah.toString() },
                    nowMs = { scope.testScheduler.currentTime },
                    persistPosition = { _, _ -> },
                ),
            ),
        )

        init {
            scope.runCurrent()
        }

        val work: LessonUi.Working get() = vm.ui.value as LessonUi.Working

        /** Answers every ayah of the Recall on screen; the ayahs of [mistakes] (numbers in the surah) "With a mistake". */
        fun answerRecall(mistakes: Set<Int> = emptySet()) {
            while (true) {
                val w = work
                val session = w.progress.recall ?: return
                val current = session.current ?: return
                vm.markAyah(w.card.key, current.inSurah, remembered = current.inSurah !in mistakes)
            }
        }

        /** One new passage of 5 short ayahs: two parts (1-3 and 4-5) and "Whole". */
        fun toRecallOfPart() {
            while (work.progress.phase != CardPhase.Recall) vm.next(work)
        }
    }

    /** An existing passage somewhere else, so that the lesson is not "the first lesson ever" (which is one part only). */
    private fun history() = listOf(Fx.passage(1, 114, 1, 6, PassageStage.OLD, learned = day - 30, last = day - 3))
    private fun historyLog() = listOf(Fx.log(1, 114, 1, 6, ReviewKind.OLD, ReviewGrade.GOOD, day - 3))

    private fun TestScope.threePartsFixture(store: MemoryKeyValueStore = MemoryKeyValueStore()): Fixture {
        val hifz = FakeHifz(Fx.plan(listOf(surah), daily = 5, started = day - 10), history(), historyLog())
        return Fixture(this, hifz, FakeLessonText(listOf(FakeLessonText.surah(surah, 40))), store)
    }

    @Test
    fun twoPartsThenWholeCompleteTheNewPassageOnceWithTheFullRange() = runTest {
        val f = threePartsFixture()
        val card = f.work.card
        assertIs<LessonCard.New>(card)
        assertEquals(listOf(1 to 3, 4 to 5), f.work.chunks.map { it.startAyah to it.endAyah })
        f.toRecallOfPart()
        f.answerRecall()
        f.vm.nextChunk(f.work)
        assertEquals(CardPhase.Listen, f.work.progress.phase)
        assertEquals(1, f.work.progress.chunk)
        f.toRecallOfPart()
        f.answerRecall()
        f.vm.nextChunk(f.work)
        assertEquals(CardPhase.Whole, f.work.progress.phase)
        f.answerRecall()
        assertTrue(f.work.recallIsGraded)
        f.vm.finishRecall(f.work)
        runCurrent()
        assertEquals(listOf(FakeHifz.NewCall(surah, 1, 5, ReviewGrade.GOOD, emptySet(), day)), f.hifz.newCalls)
        // The position of the card is gone from the preferences after the result was written.
        assertNull(f.prefs.lessonCardProgress())
    }

    @Test
    fun nextChunkIsBlockedUntilTheRecallOfThePartIsFinished() = runTest {
        val f = threePartsFixture()
        f.toRecallOfPart()
        f.vm.nextChunk(f.work)
        f.vm.next(f.work)
        assertEquals(CardPhase.Recall, f.work.progress.phase)
        assertEquals(0, f.work.progress.chunk)
        // One ayah of three answered: still blocked.
        f.vm.markAyah(f.work.card.key, 1, remembered = true)
        f.vm.nextChunk(f.work)
        assertEquals(CardPhase.Recall, f.work.progress.phase)
        assertTrue(f.work.progress.recall?.finished == false)
    }

    @Test
    fun theProgressIsKeptWhileTheCardIsOnAndEmptyAfterTheSubmit() = runTest {
        val f = threePartsFixture()
        f.vm.next(f.work)
        assertNotNull(f.prefs.lessonCardProgress())
        assertEquals(f.work.card.key, CardProgress.decode(f.prefs.lessonCardProgress())?.key)
        f.vm.submit(f.work.card, ReviewGrade.GOOD, emptySet())
        runCurrent()
        assertEquals(1, f.hifz.newCalls.size)
        assertNull(f.prefs.lessonCardProgress())
    }

    @Test
    fun aSavedPositionOfAnotherRangeIsNotApplied() = runTest {
        val store = MemoryKeyValueStore()
        // The same surah and day, but yesterday's range 1-4: a different card key.
        val foreign = CardProgress("new:$surah:1-4:$day", CardPhase.Read, chunk = 1, repeat = 2)
        testUiPrefs(store).setLessonCardProgress(foreign.encode())
        val f = threePartsFixture(store)
        assertEquals(CardPhase.Listen, f.work.progress.phase)
        assertEquals(0, f.work.progress.chunk)
    }

    @Test
    fun aSavedPositionOfThisCardIsAppliedAfterAnExit() = runTest {
        val store = MemoryKeyValueStore()
        val first = threePartsFixture(store)
        first.vm.next(first.work)
        first.vm.next(first.work)
        assertEquals(CardPhase.Read, first.work.progress.phase)
        assertEquals(2, first.work.progress.repeat)
        // The screen is left and opened again: a new view model over the same preferences.
        val second = threePartsFixture(store)
        assertEquals(CardPhase.Read, second.work.progress.phase)
        assertEquals(2, second.work.progress.repeat)
        assertEquals(0, second.work.progress.chunk)
    }

    @Test
    fun theExitQuestionAppearsAfterTheFirstNext() = runTest {
        val f = threePartsFixture()
        assertFalse(f.vm.needsExitConfirm.value)
        f.vm.next(f.work)
        assertTrue(f.vm.needsExitConfirm.value)
    }

    @Test
    fun aSavedC2PositionIsRestoredAtPartTwoRepeatTwo() = runTest {
        val f = threePartsFixture()
        f.vm.restore("c2~new:$surah:1-5:$day~1~1~2~")
        runCurrent()
        assertEquals(CardPhase.Read, f.work.progress.phase)
        assertEquals(1, f.work.progress.chunk)
        assertEquals(2, f.work.progress.repeat)
    }

    @Test
    fun theResultIsWrittenForTheDayOfTheCardEvenAfterMidnight() = runTest {
        val f = threePartsFixture()
        val work = f.work
        assertEquals(day, work.card.day)
        f.nowMs += 86_400_000L
        f.ticker.refresh()
        runCurrent()
        f.vm.submit(work.card, ReviewGrade.GOOD, emptySet())
        runCurrent()
        assertEquals(day, f.hifz.newCalls.single().day)
    }

    @Test
    fun nothingIsGradedWhileTheQuranTextIsNotLoaded() = runTest {
        val passage = Fx.passage(5, 114, 1, 3, PassageStage.R1, due = day, learned = day - 1)
        val hifz = FakeHifz(null, listOf(passage), emptyList())
        val f = Fixture(this, hifz, FakeLessonText(emptyList()))
        val work = f.work
        assertIs<LessonCard.Review>(work.card)
        assertFalse(work.textLoaded)
        assertFalse(work.recallIsGraded)
        f.vm.goTo(work, CardPhase.Recall)
        assertEquals(CardPhase.Intro, f.work.progress.phase)
        f.vm.finishRecall(f.work)
        runCurrent()
        assertTrue(hifz.reviewCalls.isEmpty())
    }

    @Test
    fun rememberingItAllTakesTheHardMarkAway() = runTest {
        val passage = Fx.passage(5, 114, 1, 3, PassageStage.R1, due = day, learned = day - 1)
        val hifz = FakeHifz(null, listOf(passage), emptyList())
        val f = Fixture(this, hifz, FakeLessonText(listOf(FakeLessonText.surah(114, 6))))
        f.vm.goTo(f.work, CardPhase.Recall)
        f.answerRecall(mistakes = setOf(2))
        f.vm.finishRecall(f.work, rating = PassageRating.ALL_REMEMBERED, markHard = true)
        runCurrent()
        assertEquals(ReviewGrade.GOOD, hifz.reviewCalls.single().grade)
        assertTrue(hifz.reviewCalls.single().hard.isEmpty())
        assertTrue(hifz.hardMarks.isEmpty(), "the one-tap Hard mark is not set after \"I remember it all\"")
    }

    @Test
    fun theHardSwitchStillMarksThePassageWithoutARating() = runTest {
        val passage = Fx.passage(5, 114, 1, 3, PassageStage.R1, due = day, learned = day - 1)
        val hifz = FakeHifz(null, listOf(passage), emptyList())
        val f = Fixture(this, hifz, FakeLessonText(listOf(FakeLessonText.surah(114, 6))))
        f.vm.goTo(f.work, CardPhase.Recall)
        f.answerRecall()
        f.vm.finishRecall(f.work, rating = null, markHard = true)
        runCurrent()
        assertEquals(listOf(5L), hifz.hardMarks)
    }

    @Test
    fun aMistakeInAPartSendsThePersonBackToReadItTwiceAndRecallItAgain() = runTest {
        val f = threePartsFixture()
        f.toRecallOfPart()
        f.answerRecall(mistakes = setOf(2))
        assertTrue(f.work.partRedoPending)
        f.vm.nextChunk(f.work)
        // Back to "Read" of the same part, with two repeats.
        assertEquals(CardPhase.Read, f.work.progress.phase)
        assertEquals(0, f.work.progress.chunk)
        assertEquals(1, f.work.progress.repeat)
        assertEquals(1, f.work.progress.redo)
        assertEquals(NewSteps.REDO_READS, f.work.readRepeats)
        assertTrue(f.work.isRedo)
        f.vm.next(f.work)
        assertEquals(2, f.work.progress.repeat)
        f.vm.next(f.work)
        // ... and the Recall of the same part starts again.
        assertEquals(CardPhase.Recall, f.work.progress.phase)
        assertEquals(0, f.work.progress.chunk)
        assertEquals(false, f.work.progress.recall?.finished)
        f.answerRecall()
        f.vm.nextChunk(f.work)
        assertEquals(CardPhase.Listen, f.work.progress.phase)
        assertEquals(1, f.work.progress.chunk)
        assertEquals(0, f.work.progress.redo)
        // The mistake is not lost: it is written as a difficult ayah when the passage is stored.
        f.toRecallOfPart()
        f.answerRecall()
        f.vm.nextChunk(f.work)
        f.answerRecall()
        f.vm.finishRecall(f.work)
        runCurrent()
        assertEquals(setOf(2), f.hifz.newCalls.single().hard)
    }

    @Test
    fun theRepeatsPerPartSettingChangesTheLengthOfRead() = runTest {
        val f = threePartsFixture()
        f.vm.setReadRepeats(5)
        assertEquals(5, f.work.readRepeats)
        f.vm.next(f.work)
        repeat(4) { f.vm.next(f.work) }
        assertEquals(CardPhase.Read, f.work.progress.phase)
        assertEquals(5, f.work.progress.repeat)
        f.vm.next(f.work)
        assertEquals(CardPhase.Recall, f.work.progress.phase)
        // Anything but 3, 5 or 10 is the default.
        f.vm.setReadRepeats(4)
        assertEquals(3, f.vm.readRepeats.value)
    }

    @Test
    fun theFirstLessonIsOnePartThenTheSummary() = runTest {
        val hifz = FakeHifz(Fx.plan(listOf(surah), daily = 5, started = day), emptyList(), emptyList())
        val f = Fixture(this, hifz, FakeLessonText(listOf(FakeLessonText.surah(surah, 40))))
        // Nothing was ever studied: the new passage is its first part only (2 of the 100-character ayahs of the metrics).
        val card = f.work.card
        assertIs<LessonCard.New>(card)
        assertEquals(1, card.range.startAyah)
        assertTrue(card.range.endAyah <= 3)
        f.toRecallOfPart()
        assertTrue(f.work.recallIsGraded, "a lesson of one part is graded at once")
        f.answerRecall()
        f.vm.finishRecall(f.work)
        runCurrent()
        assertIs<LessonUi.Summary>(f.vm.ui.value)
    }

    @Test
    fun theCompareLineIsHiddenDuringTheFirstThreeLessons() = runTest {
        val log = (1..2).map { Fx.log(1, 114, 1, 6, ReviewKind.OLD, ReviewGrade.GOOD, day - it) }
        val hifz = FakeHifz(Fx.plan(listOf(surah), daily = 5, started = day - 10), history(), log)
        val f = Fixture(this, hifz, FakeLessonText(listOf(FakeLessonText.surah(surah, 40))))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { f.vm.showSimilarCompare.collect { } }
        runCurrent()
        assertFalse(f.vm.showSimilarCompare.value)
        hifz.state.value = FakeHifz.State(hifz.state.value.passages, log + Fx.log(1, 114, 1, 6, ReviewKind.OLD, ReviewGrade.GOOD, day - 3), emptyList())
        runCurrent()
        assertTrue(f.vm.showSimilarCompare.value)
    }
}
