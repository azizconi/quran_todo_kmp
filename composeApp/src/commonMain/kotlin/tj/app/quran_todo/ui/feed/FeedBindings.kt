package tj.app.quran_todo.ui.feed

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.core.scope.Scope
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.code
import tj.app.quran_todo.common.settings.SurahReaderPreferences
import tj.app.quran_todo.common.utils.parseSurahList
import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.data.database.dao.ChapterNameDao
import tj.app.quran_todo.domain.model.ChapterNameModel
import tj.app.quran_todo.domain.use_case.GetChapterNamesUseCase
import tj.app.quran_todo.ui.common.SurahNames
import tj.app.quran_todo.data.translation.TranslationChoice
import tj.app.quran_todo.domain.repository.QuranReferenceRepository
import tj.app.quran_todo.hifz.EpochDayTicker
import tj.app.quran_todo.hifz.HifzRepository
import tj.app.quran_todo.ui.playback.PlaybackController
import tj.app.quran_todo.ui.reader.cutBismillah
import tj.app.quran_todo.ui.reminder.ReminderSurahNames
import tj.app.quran_todo.ui.state.HomeViewModel
import tj.app.quran_todo.ui.state.UiPrefs

/** The text of the feed from the loaded Quran ([HomeViewModel.uiState]) and the translation edition the person chose for the language. */
class QuranFeedSource(
    private val home: HomeViewModel,
    private val reference: QuranReferenceRepository,
    private val names: ReminderSurahNames,
    private val chapterNames: GetChapterNamesUseCase,
    private val chapterNameDao: ChapterNameDao,
) : FeedSource {
    /** The 114 names of the picker: the one naming rule of the app ([SurahNames.displayName]), plus the other names people type and the Arabic one. */
    override suspend fun surahNames(language: AppLanguage): List<FeedSurahName> {
        val russian: Map<Int, String> = if (language == AppLanguage.RU) {
            attempt { parseSurahList().associate { it.surahNumber to it.name } } ?: emptyMap()
        } else {
            emptyMap()
        }
        val chapters: Map<Int, ChapterNameModel> =
            attempt { withTimeoutOrNull(LOAD_TIMEOUT_MS) { chapterNames(language) } }
                ?: attempt {
                    chapterNameDao.getByLanguage(language.code).associate {
                        it.surahNumber to ChapterNameModel(it.arabic, it.transliteration, it.translated)
                    }
                }
                ?: emptyMap()
        return (1..QuranFacts.SURAH_COUNT).map { number ->
            val chapter = chapters[number]
            FeedSurahName(
                number = number,
                name = SurahNames.displayName(
                    language = language,
                    russianName = russian[number],
                    transliteration = chapter?.transliteration,
                    fallback = "№ $number",
                ),
                alternatives = listOfNotNull(chapter?.transliteration, chapter?.translated).filter { it.isNotBlank() },
                arabic = chapter?.arabic.orEmpty(),
            )
        }
    }

    private suspend fun <T> attempt(block: suspend () -> T): T? =
        try {
            block()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }

    override suspend fun load(surah: Int, language: AppLanguage): FeedSurah? {
        val quran = home.uiState.value.completeQuran.takeIf { it.isNotEmpty() }
            ?: withTimeoutOrNull(LOAD_TIMEOUT_MS) { home.uiState.map { it.completeQuran }.first { it.isNotEmpty() } }
            ?: return null
        val complete = quran.firstOrNull { it.surah.number == surah } ?: return null
        val ayahs = complete.ayahs.sortedBy { it.numberInSurah }
        val translations = try {
            reference.getAyahTranslations(surah, language, ayahs.size)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            emptyMap()
        }
        val name = try {
            names.forLanguage(language)(surah)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            "№ $surah"
        }
        val items = ayahs.map {
            FeedAyah(
                index = FeedMath.indexOf(surah, it.numberInSurah),
                surah = surah,
                ayah = it.numberInSurah,
                surahName = name,
                arabic = cutBismillah(surah, it.numberInSurah, it.text).trim(),
                translation = translations[it.number]?.trim()?.takeIf { text -> text.isNotEmpty() },
            )
        }
        val translationLanguage = try {
            TranslationChoice.selection.editionFor(language).language
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            language
        }
        return FeedSurah(surah, items, translationMissing = items.none { it.translation != null }, translationLanguage = translationLanguage)
    }

    private companion object {
        const val LOAD_TIMEOUT_MS = 8_000L
    }
}

/** The recitation of one ayah through the shared player: the same ayah again pauses or resumes it. */
class PlaybackFeedAudio(
    private val home: HomeViewModel,
    private val playback: PlaybackController,
) : FeedAudio {
    override fun listen(surah: Int, ayah: Int) {
        val complete = home.uiState.value.completeQuran.firstOrNull { it.surah.number == surah } ?: return
        val index = complete.ayahs.sortedBy { it.numberInSurah }.indexOfFirst { it.numberInSurah == ayah }
        if (index < 0) return
        val state = playback.state.value
        val same = playback.nowPlaying.value?.surahNumber == surah && state.index == index
        if (same && (state.isPlaying || state.canResume || state.isPreparing)) {
            playback.toggle()
            return
        }
        playback.playSequence(surah = complete, ayahIndices = listOf(index), prefs = SurahReaderPreferences.load())
    }
}

/** [FeedPrefs] over [UiPrefs]: the place lives in `feed_index`, the size of the text is the setting of the reader. */
class UiFeedPrefs(private val prefs: UiPrefs) : FeedPrefs {
    override fun savedIndex(): Int? = prefs.feedIndex()

    override fun saveIndex(index: Int) = prefs.saveFeedIndex(index)

    override val showArabic: StateFlow<Boolean> get() = prefs.feedShowArabic

    override fun setShowArabic(value: Boolean) = prefs.setFeedShowArabic(value)

    override val textSize: StateFlow<Int> get() = prefs.translationTextSize
}

/** The feed view model with its Koin singletons; the Android module and `sharedUiModule` (iOS) both declare it with this. */
fun Scope.feedViewModel(): FeedViewModel {
    val hifz = get<HifzRepository>()
    val ticker = get<EpochDayTicker>()
    return FeedViewModel(
        source = QuranFeedSource(home = get(), reference = get(), names = ReminderSurahNames(get(), get()), chapterNames = get(), chapterNameDao = get()),
        audio = PlaybackFeedAudio(home = get(), playback = get()),
        prefs = UiFeedPrefs(get()),
        khatm = hifz.khatm(),
        markKhatmUpTo = { page -> hifz.markKhatmUpTo(page, ticker.day.value) },
        activity = get(),
    )
}
