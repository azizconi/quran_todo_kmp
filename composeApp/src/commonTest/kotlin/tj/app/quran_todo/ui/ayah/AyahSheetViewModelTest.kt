package tj.app.quran_todo.ui.ayah

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.flow.launchIn
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.hifz.model.Passage
import tj.app.quran_todo.hifz.model.PassageStage
import tj.app.quran_todo.hifz.model.SurahCoverage
import tj.app.quran_todo.ui.bookmarks.BookmarkStore
import tj.app.quran_todo.ui.i18n.readerCopy
import tj.app.quran_todo.ui.platform.MemoryKeyValueStore
import tj.app.quran_todo.ui.reader.AyahSchedule
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AyahSheetViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private class FakeSource(
        arabic: String? = "بِسْمِ اللَّهِ",
        translation: SheetTranslation? = null,
        coverage: SurahCoverage? = null,
    ) : AyahSheetSource {
        val arabicFlow = MutableStateFlow(arabic)
        val translationFlow = MutableStateFlow(translation)
        val coverageFlow = MutableStateFlow(coverage)
        val noteFlow = MutableStateFlow("")
        val calls = mutableListOf<String>()
        override val arabic: Flow<String?> = arabicFlow
        override val translation: Flow<SheetTranslation?> = translationFlow
        override val surahName: Flow<String> = MutableStateFlow("Аль-Бакара")
        override val coverage: Flow<SurahCoverage?> = coverageFlow
        override val note: Flow<String> = noteFlow
        override val similarCount: Flow<Int> = MutableStateFlow(3)
        override fun today(): Int = 100
        override fun language(): AppLanguage = AppLanguage.RU
        override suspend fun saveNote(text: String) {
            calls += "note:$text"
        }
        override suspend fun learnNext() {
            calls += "learn"
        }
        override suspend fun markKnown() {
            calls += "known"
        }
        override suspend fun forget() {
            calls += "forget"
        }
    }

    private fun coverage(covered: Set<Int> = emptySet(), learned: Set<Int> = emptySet(), hard: Set<Int> = emptySet(), passages: List<Passage> = emptyList()) =
        SurahCoverage(
            surah = 2, ayahCount = 286, coveredAyahs = covered, learnedAyahs = learned, hardAyahs = hard, passages = passages,
            isCurrent = false, status = null,
        )

    private fun passage(stage: PassageStage, due: Int?) =
        Passage(id = 1, surah = 2, startAyah = 255, endAyah = 257, learnedEpochDay = 90, stage = stage, nextDueEpochDay = due, lastReviewedEpochDay = null, lapses = 0)

    private fun TestScope.model(
        source: FakeSource,
        bookmarks: BookmarkStore = BookmarkStore(MemoryKeyValueStore()),
        ayah: Int = 255,
    ): AyahSheetViewModel {
        val vm = AyahSheetViewModel(2, ayah, source, bookmarks)
        vm.ui.launchIn(backgroundScope)
        runCurrent()
        return vm
    }

    @Test
    fun anAyahOutsideThePlanOffersToLearnFromTheSurah() = runTest(dispatcher) {
        val source = FakeSource(coverage = coverage())
        val vm = model(source)
        assertEquals(LearnState.NOT_IN_PLAN, vm.ui.value.learn)
        assertNull(vm.ui.value.stateLine)
        vm.learnFromSurah()
        vm.markKnown()
        runCurrent()
        assertEquals(listOf("learn", "known"), source.calls)
    }

    @Test
    fun anAyahInThePlanIsLearningUntilItsPassageIsPastTheWeek() = runTest(dispatcher) {
        val source = FakeSource(coverage = coverage(covered = setOf(255), passages = listOf(passage(PassageStage.R3, due = 103))))
        val vm = model(source)
        assertEquals(LearnState.LEARNING, vm.ui.value.learn)
        assertEquals(readerCopy(AppLanguage.RU).reviewIn(3), vm.ui.value.stateLine)
        assertFalse(vm.ui.value.stateDue)
        source.coverageFlow.value = coverage(covered = setOf(255), learned = setOf(255), hard = setOf(255), passages = listOf(passage(PassageStage.OLD, due = null)))
        runCurrent()
        assertEquals(LearnState.LEARNED, vm.ui.value.learn)
        val copy = readerCopy(AppLanguage.RU)
        assertEquals("${copy.weakAyah} · ${copy.inOldCircle}", vm.ui.value.stateLine)
        assertTrue(vm.ui.value.stateDue)
        vm.forget()
        runCurrent()
        assertEquals(listOf("forget"), source.calls)
    }

    @Test
    fun theLinesNameTheScheduleAndTheDifficultMark() {
        val copy = readerCopy(AppLanguage.EN)
        assertNull(AyahSheetLines.of(null, hard = false, copy = copy))
        assertEquals(copy.reviewDue to true, AyahSheetLines.of(AyahSchedule.Due, hard = false, copy = copy))
        assertEquals(copy.inOldCircle to false, AyahSheetLines.of(AyahSchedule.Circle, hard = false, copy = copy))
        assertEquals(AyahSheetLines.scheduleOf(coverage(passages = listOf(passage(PassageStage.R7, due = 99))), 256, today = 100), AyahSchedule.Due)
        assertNull(AyahSheetLines.scheduleOf(coverage(passages = listOf(passage(PassageStage.R7, due = 99))), 300, today = 100))
    }

    @Test
    fun theTranslationIsShownExactlyAsStored() = runTest(dispatcher) {
        val stored = "  Аллах — нет божества, кроме Него, Живого,  Вечно Сущего.\n(1) сноска  "
        val vm = model(FakeSource(translation = SheetTranslation(stored, "Русский · QuranEnc.com · версия 1.0")))
        assertEquals(stored, vm.ui.value.translation)
        assertEquals("Русский · QuranEnc.com · версия 1.0", vm.ui.value.translationSource)
    }

    @Test
    fun theShareTextCarriesTheTranslationAndItsSource() = runTest(dispatcher) {
        val vm = model(FakeSource(translation = SheetTranslation("Аллах — нет божества, кроме Него.", "QuranEnc.com · версия 1.0")))
        val text = vm.shareText(AppLanguage.RU)
        assertTrue("Аллах — нет божества, кроме Него." in text)
        assertTrue("Коран 2:255" in text, text)
        assertTrue("\nQuranEnc.com · версия 1.0\n— Quran Hifz\n" in text, text)
        assertTrue(text.endsWith(tj.app.quran_todo.ui.reader.ShareLinks.APP_URL), text)
        assertEquals("quranhifz://reader/2/255?src=share", vm.shareLink())
        // Without a translation there is no source line.
        val plain = model(FakeSource(translation = null)).shareText(AppLanguage.EN)
        assertFalse("QuranEnc" in plain)
        assertTrue("Quran 2:255" in plain, plain)
    }

    @Test
    fun theBookmarkToggleSaysWhatHappenedAndTheSheetFollowsIt() = runTest(dispatcher) {
        val store = BookmarkStore(MemoryKeyValueStore())
        val vm = model(FakeSource(), store)
        assertFalse(vm.ui.value.bookmarked)
        assertTrue(vm.toggleBookmark())
        runCurrent()
        assertTrue(vm.ui.value.bookmarked)
        assertTrue(store.isBookmarked(2, 255))
        assertFalse(vm.toggleBookmark())
        runCurrent()
        assertFalse(vm.ui.value.bookmarked)
    }

    @Test
    fun theNoteIsSavedThroughTheSource() = runTest(dispatcher) {
        val source = FakeSource()
        val vm = model(source)
        vm.saveNote("вспомнить")
        runCurrent()
        assertEquals(listOf("note:вспомнить"), source.calls)
        assertEquals(3, vm.ui.value.similarCount)
        assertEquals("Аль-Бакара", vm.ui.value.surahName)
        assertTrue(vm.ui.value.loaded)
    }
}
