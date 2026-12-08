package tj.app.quran_todo.ui.feed

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.mushaf.MushafPages
import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.khatm.KhatmPlan
import tj.app.quran_todo.khatm.KhatmProgress
import tj.app.quran_todo.khatm.KhatmState
import tj.app.quran_todo.ui.bookmarks.BookmarkStore
import tj.app.quran_todo.ui.platform.MemoryKeyValueStore
import tj.app.quran_todo.ui.reading.ReadingPlace
import tj.app.quran_todo.ui.reading.ReadingSurface
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class FeedViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private class FakeSource(val missing: Set<Int> = emptySet(), val noTranslation: Set<Int> = emptySet()) : FeedSource {
        val loads = mutableListOf<Int>()

        override suspend fun load(surah: Int, language: AppLanguage): FeedSurah? {
            loads += surah
            if (surah in missing) return null
            val ayahs = (1..QuranFacts.ayahCount(surah)).map {
                FeedAyah(
                    index = FeedMath.indexOf(surah, it),
                    surah = surah,
                    ayah = it,
                    surahName = "S$surah",
                    arabic = "ar$surah:$it",
                    translation = if (surah in noTranslation) null else "${language.name} $surah:$it",
                )
            }
            return FeedSurah(surah, ayahs, translationMissing = surah in noTranslation)
        }

        override suspend fun surahNames(language: AppLanguage): List<FeedSurahName> =
            (1..114).map { FeedSurahName(it, "Сура $it") }
    }

    private class FakeAudio : FeedAudio {
        val played = mutableListOf<Pair<Int, Int>>()
        val continuous = mutableListOf<Pair<Int, Int>>()
        var stops = 0
        override val playing = MutableStateFlow<Pair<Int, Int>?>(null)
        override fun listen(surah: Int, ayah: Int) {
            played += surah to ayah
        }

        override fun listenFrom(surah: Int, ayah: Int) {
            continuous += surah to ayah
        }

        override fun stop() {
            stops++
        }
    }

    private class FakePrefs(var saved: Int? = null) : FeedPrefs {
        val saves = mutableListOf<Int>()
        override fun savedIndex() = saved
        override fun saveIndex(index: Int) {
            saved = index
            saves += index
        }

        override val showArabic = MutableStateFlow(true)
        override fun setShowArabic(value: Boolean) {
            showArabic.value = value
        }

        override val textSize = MutableStateFlow(16)

        // Stage 3: the hint of the first time and the shared switch.
        var hintSeen = false
        override fun hintDone() = hintSeen
        override fun markHintDone() {
            hintSeen = true
        }

        override val readTranslation = MutableStateFlow(false)
        override fun setReadTranslation(value: Boolean) {
            readTranslation.value = value
        }
    }

    private fun viewModel(
        source: FeedSource = FakeSource(),
        audio: FeedAudio = FakeAudio(),
        prefs: FeedPrefs = FakePrefs(),
        plan: KhatmState? = null,
        marks: MutableList<Int> = mutableListOf(),
        bookmarks: BookmarkStore? = null,
    ) = FeedViewModel(source, audio, prefs, MutableStateFlow(plan), { marks += it }, saveDelayMs = 400, bookmarks = bookmarks)

    @Test
    fun aFirstStartBeginsAtTheFirstAyah() = runTest(dispatcher) {
        val vm = viewModel()
        assertEquals(0, vm.ui.value.index)
        vm.start(null, null)
        runCurrent()
        assertEquals(0, vm.ui.value.index)
        assertNull(vm.ui.value.resumeIndex)
    }

    @Test
    fun startWithAPlaceOpensThereAndSavesIt() = runTest(dispatcher) {
        val prefs = FakePrefs(saved = FeedMath.indexOf(36, 1))
        val vm = viewModel(prefs = prefs)
        vm.start(2, 255)
        runCurrent()
        assertEquals(FeedMath.indexOf(2, 255), vm.ui.value.index)
        assertEquals(FeedMath.indexOf(2, 255), prefs.saved)
        // A second start (a rotation of the screen) does not move the person back.
        vm.onPage(FeedMath.indexOf(2, 256))
        vm.start(36, 1)
        runCurrent()
        assertEquals(FeedMath.indexOf(2, 256), vm.ui.value.index)
    }

    @Test
    fun startWithoutAPlaceContinuesFromTheSavedOne() = runTest(dispatcher) {
        val vm = viewModel(prefs = FakePrefs(saved = FeedMath.indexOf(18, 10)))
        vm.start(null, null)
        runCurrent()
        assertEquals(FeedMath.indexOf(18, 10), vm.ui.value.index)
    }

    @Test
    fun aCardThatOnlyShowsThePlaceDoesNotSaveOne() = runTest(dispatcher) {
        val prefs = FakePrefs()
        val vm = viewModel(prefs = prefs)
        vm.setLanguage(AppLanguage.RU)
        runCurrent()
        vm.flushPlace()
        assertTrue(prefs.saves.isEmpty())
        assertNull(prefs.saved)
    }

    @Test
    fun startLabelNamesTheFirstSurahOnAFirstUseAndThePlaceAfterwards() = runTest(dispatcher) {
        val prefs = FakePrefs()
        val vm = viewModel(prefs = prefs)
        vm.setLanguage(AppLanguage.RU)
        runCurrent()
        assertEquals("С начала · Сура 1", vm.startLabel(AppLanguage.RU))
        assertEquals("Начать · Сура 1", vm.ui.value.primaryLabel(AppLanguage.RU))
        assertEquals("From the start · Сура 1", vm.startLabel(AppLanguage.EN))
        prefs.saved = FeedMath.indexOf(2, 255)
        vm.refreshStart()
        runCurrent()
        assertEquals("Продолжить · Сура 2, 2:255", vm.startLabel(AppLanguage.RU))
        assertEquals("Continue · Сура 2, 2:255", vm.ui.value.primaryLabel(AppLanguage.EN))
    }

    @Test
    fun theTitleShowsTheCurrentPlace() = runTest(dispatcher) {
        val vm = viewModel(prefs = FakePrefs(saved = FeedMath.indexOf(2, 255)))
        vm.setLanguage(AppLanguage.RU)
        runCurrent()
        val place = vm.currentPlace
        assertEquals(2, place.surah)
        assertEquals(255, place.ayah)
        assertEquals("Сура 2", place.surahName)
        assertEquals("2:255", place.reference)
        assertEquals(3, place.juz)
        assertEquals(FeedMath.quranPercent(FeedMath.indexOf(2, 255)), place.percent)
    }

    @Test
    fun pickOpensThePickerAndAChoiceJumpsAndClosesIt() = runTest(dispatcher) {
        val vm = viewModel()
        vm.start(null, null, pick = true)
        runCurrent()
        assertTrue(vm.ui.value.picking)
        vm.onPicked(36, 1)
        runCurrent()
        assertFalse(vm.ui.value.picking)
        assertEquals(FeedMath.indexOf(36, 1), vm.ui.value.index)
        vm.openPicker()
        runCurrent()
        assertTrue(vm.ui.value.picking)
        vm.closePicker()
        runCurrent()
        assertFalse(vm.ui.value.picking)
    }

    @Test
    fun theSavedPlaceIsClamped() = runTest(dispatcher) {
        val vm = viewModel(prefs = FakePrefs(saved = FeedMath.indexOf(36, 1)))
        assertEquals(FeedMath.indexOf(36, 1), vm.ui.value.index)
        assertEquals(FeedMath.TOTAL - 1, viewModel(prefs = FakePrefs(saved = 99_999)).ui.value.index)
    }

    @Test
    fun theWindowLoadsTheSurahsAroundTheResumePlaceAndNothingElse() = runTest(dispatcher) {
        val source = FakeSource()
        val vm = viewModel(source = source, prefs = FakePrefs(saved = FeedMath.indexOf(2, 100)))
        vm.setLanguage(AppLanguage.EN)
        runCurrent()
        assertEquals(listOf(2), source.loads)
        val ui = vm.ui.value
        val current = assertNotNull(ui.current)
        assertEquals("2:100", current.reference)
        assertEquals("EN 2:100", current.translation)
        assertEquals("ar2:100", current.arabic)
        assertEquals(286, ui.ayahs.size)
    }

    @Test
    fun scrollingIntoTheNextSurahLoadsItAndDropsTheFarOnes() = runTest(dispatcher) {
        val source = FakeSource()
        val vm = viewModel(source = source, prefs = FakePrefs(saved = FeedMath.indexOf(1, 5)))
        vm.setLanguage(AppLanguage.RU)
        runCurrent()
        // Near the end of Al-Fatiha its window already reaches Al-Baqarah.
        assertTrue(source.loads.containsAll(listOf(1, 2)))
        vm.onPage(FeedMath.indexOf(2, 150))
        runCurrent()
        assertEquals(setOf(2), vm.ui.value.ayahs.values.map { it.surah }.toSet())
        vm.onPage(FeedMath.indexOf(3, 1) + 120)
        runCurrent()
        assertEquals(setOf(3), vm.ui.value.ayahs.values.map { it.surah }.toSet())
    }

    @Test
    fun theLanguageChangeLoadsTheTextAgain() = runTest(dispatcher) {
        val source = FakeSource()
        val vm = viewModel(source = source, prefs = FakePrefs(saved = FeedMath.indexOf(2, 100)))
        vm.setLanguage(AppLanguage.EN)
        runCurrent()
        vm.setLanguage(AppLanguage.RU)
        runCurrent()
        assertEquals(listOf(2, 2), source.loads)
        assertEquals("RU 2:100", vm.ui.value.current?.translation)
        // The same language again does nothing.
        vm.setLanguage(AppLanguage.RU)
        runCurrent()
        assertEquals(2, source.loads.size)
    }

    @Test
    fun thePlaceIsSavedOnlyWhenThePersonRests() = runTest(dispatcher) {
        val prefs = FakePrefs()
        val vm = viewModel(prefs = prefs)
        vm.onPage(10)
        advanceTimeBy(100)
        vm.onPage(11)
        advanceTimeBy(100)
        vm.onPage(12)
        runCurrent()
        assertTrue(prefs.saves.isEmpty())
        advanceTimeBy(500)
        assertEquals(listOf(12), prefs.saves)
        // The same place is not written again.
        vm.onPage(12)
        advanceTimeBy(1000)
        assertEquals(listOf(12), prefs.saves)
    }

    @Test
    fun aFailedSurahIsMarkedAndRetryAsksAgain() = runTest(dispatcher) {
        val source = FakeSource(missing = setOf(2))
        val vm = viewModel(source = source, prefs = FakePrefs(saved = FeedMath.indexOf(2, 100)))
        vm.setLanguage(AppLanguage.EN)
        runCurrent()
        assertTrue(vm.ui.value.translationMissing)
        assertNull(vm.ui.value.current)
        // It is not asked for again by scrolling inside the surah.
        vm.onPage(FeedMath.indexOf(2, 101))
        runCurrent()
        assertEquals(1, source.loads.size)
        vm.retry()
        runCurrent()
        assertEquals(2, source.loads.size)
    }

    @Test
    fun aSurahWithoutTranslationShowsTheArabicAndSaysSo() = runTest(dispatcher) {
        val vm = viewModel(source = FakeSource(noTranslation = setOf(112)), prefs = FakePrefs(saved = FeedMath.indexOf(112, 1)))
        vm.setLanguage(AppLanguage.EN)
        runCurrent()
        assertTrue(vm.ui.value.translationMissing)
        assertNull(vm.ui.value.current?.translation)
        assertEquals("ar112:1", vm.ui.value.current?.arabic)
    }

    @Test
    fun theArabicSwitchAndTheTextSizeComeFromThePrefs() = runTest(dispatcher) {
        val prefs = FakePrefs()
        val vm = viewModel(prefs = prefs)
        runCurrent()
        assertTrue(vm.ui.value.showArabic)
        assertEquals(16, vm.ui.value.textSize)
        vm.toggleArabic()
        prefs.textSize.value = 22
        runCurrent()
        assertFalse(vm.ui.value.showArabic)
        assertEquals(22, vm.ui.value.textSize)
    }

    @Test
    fun listenGoesToThePlayerWithTheAyahOfTheCard() = runTest(dispatcher) {
        val audio = FakeAudio()
        val vm = viewModel(audio = audio, prefs = FakePrefs(saved = FeedMath.indexOf(2, 100)))
        vm.setLanguage(AppLanguage.EN)
        runCurrent()
        vm.listen(assertNotNull(vm.ui.value.current))
        assertEquals(listOf(2 to 100), audio.played)
    }

    @Test
    fun theEdgeIndicatorAndTheKhatmOfferFollowThePlan() = runTest(dispatcher) {
        val plan = KhatmPlan(20_000, 20_029, 1, 604)
        val state = KhatmState(plan, KhatmProgress(lastPage = 10))
        val marks = mutableListOf<Int>()
        val vm = viewModel(plan = state, marks = marks)
        val endOfTwelve = MushafPages.ayahNumbersOf(12).last - 1
        vm.onPage(endOfTwelve)
        runCurrent()
        val ui = vm.ui.value
        assertEquals(12, ui.mushafPage)
        assertEquals(12, ui.khatmOfferPage)
        assertNotNull(ui.planFraction)
        assertEquals(10f / 604, ui.planReadFraction)
        assertEquals(FeedMath.quranFraction(endOfTwelve), ui.quranFraction)
        assertEquals(FeedMath.juzOf(endOfTwelve), ui.juz)
        // Nothing is written until the person taps.
        assertTrue(marks.isEmpty())
        var written: Boolean? = null
        vm.markKhatm { written = it }
        runCurrent()
        assertEquals(listOf(12), marks)
        assertEquals(true, written)
    }

    @Test
    fun withoutAPlanThereIsNothingToMark() = runTest(dispatcher) {
        val marks = mutableListOf<Int>()
        val vm = viewModel(marks = marks)
        vm.onPage(2000)
        runCurrent()
        assertNull(vm.ui.value.khatmOfferPage)
        assertNull(vm.ui.value.planFraction)
        assertNull(vm.ui.value.planReadFraction)
        var written: Boolean? = null
        vm.markKhatm { written = it }
        runCurrent()
        assertEquals(false, written)
        assertTrue(marks.isEmpty())
    }

    @Test
    fun aFailedWriteIsReportedAndKeepsTheOffer() = runTest(dispatcher) {
        val plan = KhatmPlan(20_000, 20_029, 1, 604)
        val vm = FeedViewModel(
            FakeSource(), FakeAudio(), FakePrefs(), MutableStateFlow(KhatmState(plan, KhatmProgress(0))),
            { throw IllegalStateException("disk") }, saveDelayMs = 400,
        )
        vm.onPage(MushafPages.ayahNumbersOf(3).last - 1)
        runCurrent()
        var written: Boolean? = null
        vm.markKhatm { written = it }
        runCurrent()
        assertEquals(false, written)
        assertEquals(3, vm.ui.value.khatmOfferPage)
    }

    @Test
    fun jumpToMovesToTheAyah() = runTest(dispatcher) {
        val vm = viewModel()
        vm.jumpTo(36, 1)
        runCurrent()
        assertEquals(FeedMath.indexOf(36, 1), vm.ui.value.index)
    }

    // -- Stage 3: «Листать» ----------------------------------------------------------------------------------

    @Test
    fun theEndPageOfASurahStandsForItsLastAyahAndNamesTheNextSurah() = runTest(dispatcher) {
        val vm = viewModel(prefs = FakePrefs(saved = FeedMath.indexOf(1, 6)))
        vm.setLanguage(AppLanguage.RU)
        runCurrent()
        assertEquals(ScrollItem.Ayah(FeedMath.indexOf(1, 6)), vm.ui.value.item)
        vm.onPagerPage(ScrollPages.endPageOf(1))
        runCurrent()
        val ui = vm.ui.value
        assertEquals(ScrollItem.SurahEnd(1, 2), ui.item)
        assertEquals(ScrollPages.endPageOf(1), ui.page)
        assertEquals(FeedMath.indexOf(1, 7), ui.index)
        assertEquals("Сура 2", ui.nextSurahName)
        assertEquals(SurahProgress(ayah = 7, total = 7, juz = 1), ui.surahProgress)
        assertEquals(1f, ui.surahFraction)
        // After Al-Nas there is no next surah.
        vm.onPagerPage(ScrollPages.COUNT - 1)
        runCurrent()
        assertNull(vm.ui.value.nextSurahName)
        assertEquals(ScrollItem.SurahEnd(114, null), vm.ui.value.item)
    }

    @Test
    fun theOldAyahEntryPointMovesThePagerToo() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onPage(FeedMath.indexOf(2, 255))
        runCurrent()
        assertEquals(ScrollPages.pageOfIndex(FeedMath.indexOf(2, 255)), vm.ui.value.page)
        assertEquals(SurahProgress(ayah = 255, total = 286, juz = 3), vm.ui.value.surahProgress)
    }

    @Test
    fun theBookmarkToggleReturnsTheNewStateAndTheScreenFollows() = runTest(dispatcher) {
        val bookmarks = BookmarkStore(MemoryKeyValueStore())
        val vm = viewModel(prefs = FakePrefs(saved = FeedMath.indexOf(2, 255)), bookmarks = bookmarks)
        runCurrent()
        assertFalse(vm.ui.value.bookmarked)
        assertTrue(vm.toggleBookmark())
        runCurrent()
        assertTrue(vm.ui.value.bookmarked)
        assertTrue(bookmarks.isBookmarked(2, 255))
        vm.onPage(FeedMath.indexOf(2, 256))
        runCurrent()
        assertFalse(vm.ui.value.bookmarked)
        assertFalse(viewModel().toggleBookmark())
        vm.onPage(FeedMath.indexOf(2, 255))
        runCurrent()
        assertFalse(vm.toggleBookmark())
        runCurrent()
        assertFalse(vm.ui.value.bookmarked)
    }

    private class PlacePrefs(var place: ReadingPlace? = null) : FeedPrefs {
        val saved = mutableListOf<ReadingPlace>()
        override fun savedIndex() = place?.feedIndex
        override fun saveIndex(index: Int) = savePlace(index)
        override fun place() = place
        override fun savePlace(index: Int) {
            val position = FeedMath.positionOf(index)
            val next = ReadingPlace(position.surah, position.ayah, ReadingSurface.SCROLL)
            place = next
            saved += next
        }

        override val showArabic = MutableStateFlow(true)
        override fun setShowArabic(value: Boolean) = Unit
        override val textSize = MutableStateFlow(16)
    }

    @Test
    fun theFeedStartsFromTheOnePlaceAndWritesItBackWithTheScrollSurface() = runTest(dispatcher) {
        // The text reader stopped at 2:260; «Листать» without arguments continues from there.
        val prefs = PlacePrefs(ReadingPlace(2, 260, ReadingSurface.TEXT))
        val vm = viewModel(prefs = prefs)
        vm.start(null, null)
        runCurrent()
        assertEquals(FeedMath.indexOf(2, 260), vm.ui.value.index)
        assertEquals(FeedMath.indexOf(2, 260), vm.ui.value.resumeIndex)
        vm.onPagerPage(ScrollPages.pageOfIndex(FeedMath.indexOf(2, 261)))
        advanceTimeBy(500)
        assertEquals(listOf(ReadingPlace(2, 261, ReadingSurface.SCROLL)), prefs.saved)
        assertEquals(FeedMath.indexOf(2, 261), vm.ui.value.resumeIndex)
    }

    @Test
    fun theScreenFollowsTheSoundAndRestsOnTheEndPageWhenTheSurahEnds() = runTest(dispatcher) {
        val audio = FakeAudio()
        val vm = viewModel(audio = audio, prefs = FakePrefs(saved = FeedMath.indexOf(1, 5)))
        vm.setLanguage(AppLanguage.EN)
        runCurrent()
        vm.listenFromCurrent()
        runCurrent()
        assertEquals(listOf(1 to 5), audio.continuous)
        assertTrue(vm.ui.value.listening)
        audio.playing.value = 1 to 5
        runCurrent()
        assertEquals(FeedMath.indexOf(1, 5), vm.ui.value.playingIndex)
        audio.playing.value = 1 to 6
        runCurrent()
        assertEquals(ScrollPages.pageOfIndex(FeedMath.indexOf(1, 6)), vm.ui.value.page)
        audio.playing.value = 1 to 7
        runCurrent()
        assertEquals(ScrollPages.pageOfIndex(FeedMath.indexOf(1, 7)), vm.ui.value.page)
        // The last ayah ended by itself: the sound stops on the end page.
        audio.playing.value = null
        runCurrent()
        assertEquals(ScrollPages.endPageOf(1), vm.ui.value.page)
        assertFalse(vm.ui.value.listening)
        assertNull(vm.ui.value.playingIndex)
        // «Слушать» there goes on with the next surah and opens its first ayah.
        vm.listenFromCurrent()
        runCurrent()
        assertEquals(listOf(1 to 5, 2 to 1), audio.continuous)
        assertEquals(FeedMath.indexOf(2, 1), vm.ui.value.index)
        assertTrue(vm.ui.value.listening)
    }

    @Test
    fun aStoppedSoundInTheMiddleOfASurahLeavesTheScreenWhereItIs() = runTest(dispatcher) {
        val audio = FakeAudio()
        val vm = viewModel(audio = audio, prefs = FakePrefs(saved = FeedMath.indexOf(2, 10)))
        runCurrent()
        vm.listenFromCurrent()
        audio.playing.value = 2 to 10
        runCurrent()
        vm.stopListening()
        audio.playing.value = null
        runCurrent()
        assertEquals(1, audio.stops)
        assertEquals(FeedMath.indexOf(2, 10), vm.ui.value.index)
        assertEquals(ScrollItem.Ayah(FeedMath.indexOf(2, 10)), vm.ui.value.item)
        assertFalse(vm.ui.value.listening)
    }

    @Test
    fun theSoundOfAnotherPlaceDoesNotMoveAScreenThatIsNotListening() = runTest(dispatcher) {
        val audio = FakeAudio()
        val vm = viewModel(audio = audio, prefs = FakePrefs(saved = FeedMath.indexOf(2, 10)))
        runCurrent()
        audio.playing.value = 18 to 3
        runCurrent()
        assertEquals(FeedMath.indexOf(2, 10), vm.ui.value.index)
        assertEquals(FeedMath.indexOf(18, 3), vm.ui.value.playingIndex)
    }

    @Test
    fun theHintOfTheFirstTimeIsShownOnce() = runTest(dispatcher) {
        val prefs = FakePrefs()
        val first = viewModel(prefs = prefs)
        runCurrent()
        assertTrue(first.ui.value.hintVisible)
        first.hintDone()
        runCurrent()
        assertFalse(first.ui.value.hintVisible)
        assertTrue(prefs.hintSeen)
        assertFalse(viewModel(prefs = prefs).ui.value.hintVisible)
    }

    @Test
    fun theTranslationSwitchIsTheOneOfThePrefsAndOpenInReaderStaysOnTheAyah() = runTest(dispatcher) {
        val prefs = FakePrefs(saved = FeedMath.indexOf(2, 255))
        val vm = viewModel(prefs = prefs)
        runCurrent()
        assertFalse(vm.ui.value.readTranslation)
        vm.setReadTranslation(true)
        runCurrent()
        assertTrue(vm.ui.value.readTranslation)
        val route = vm.openInReader()
        assertEquals(2, route.surah)
        assertEquals(255, route.ayah)
        assertEquals("scroll", route.origin)
        // The page of «Листать» shows the translation, so the reader it opens does too, in the mode "Pages" as well.
        assertTrue(route.withTranslation)
    }
}
