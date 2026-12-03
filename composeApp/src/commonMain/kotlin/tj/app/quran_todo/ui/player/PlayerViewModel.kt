package tj.app.quran_todo.ui.player

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import tj.app.quran_todo.data.database.entity.quran.SurahWithAyahs
import tj.app.quran_todo.data.quran.QuranText
import tj.app.quran_todo.common.analytics.AnalyticsEvents
import tj.app.quran_todo.common.analytics.AnalyticsValues
import tj.app.quran_todo.common.analytics.AppTelemetry
import tj.app.quran_todo.common.analytics.ListeningMeter
import tj.app.quran_todo.common.analytics.ReadingTelemetry
import tj.app.quran_todo.common.analytics.UsageLedger
import tj.app.quran_todo.common.audio.RepeatMode
import tj.app.quran_todo.common.audio.RepeatModes
import tj.app.quran_todo.common.audio.RepeatState
import tj.app.quran_todo.common.audio.Reciters
import tj.app.quran_todo.common.audio.TranslationVoice
import tj.app.quran_todo.common.audio.freshRepeats
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LanguageStorage
import tj.app.quran_todo.common.settings.ReaderPracticeSettings
import tj.app.quran_todo.common.settings.SurahReaderPreferences
import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.data.translation.TranslationChoice
import tj.app.quran_todo.ui.common.SurahNames
import tj.app.quran_todo.ui.home.MiniPlayerUi
import tj.app.quran_todo.ui.navigation.Dest
import tj.app.quran_todo.ui.navigation.Origin
import tj.app.quran_todo.ui.playback.NowPlaying
import tj.app.quran_todo.ui.playback.PlaybackController
import tj.app.quran_todo.ui.playback.SleepTimer
import tj.app.quran_todo.ui.reader.RepeatProgress
import tj.app.quran_todo.ui.reader.telemetryValue
import tj.app.quran_todo.ui.state.HomeViewModel
import tj.app.quran_todo.ui.state.UiPrefs

/** What the sheet of the player shows: the playing ayah and every setting of the listening. */
@Immutable
data class PlayerSheetUi(
    val surah: Int,
    val ayah: Int,
    val total: Int,
    val surahName: String,
    val playing: Boolean,
    val preparing: Boolean,
    val error: Boolean,
    val speed: Float,
    val repeatMode: RepeatMode,
    /** How many times every ayah is read in the mode «ayah» (1, 3, 5, -1 endless). */
    val ayahRepeat: Int,
    /** The ayahs (numbers in the surah) of the passage that repeats; null when no passage is set. */
    val passage: IntRange?,
    val repeatProgress: RepeatProgress?,
    val sleep: SleepTimer,
    val sleepRemainingSeconds: Int,
    val reciterName: String,
    /** «После аята читать перевод» is on. */
    val readTranslation: Boolean,
    /** The phone has no voice for the language of the translation: the switch is dimmed with «Нет голоса для языка». */
    val voiceMissing: Boolean,
)

/**
 * One mini player and one sheet of the player for the whole app (stage 3): the one shared audio session ([PlaybackController]) seen
 * by the pill over the tabs, the listen button of the reader and «Листать». Every setting here is the one the reader had; nothing is
 * stored twice.
 */
class PlayerViewModel(
    private val playback: PlaybackController,
    private val home: HomeViewModel,
    private val quranText: QuranText,
    private val uiPrefs: UiPrefs,
    private val voice: TranslationVoice,
    /** The on-device counters of what the app is used for: the seconds of audio that sounded. */
    ledger: UsageLedger? = null,
) : ViewModel() {
    private val listening = ledger?.let { ListeningMeter(it) }

    private val prefs = MutableStateFlow(SurahReaderPreferences.load())
    private val practice = MutableStateFlow(ReaderPracticeSettings())
    private var practiceSurah = 0

    init {
        listening?.let { meter -> viewModelScope.launch { meter.follow(playback.state.map { it.isPlaying }) } }
        // The passage and the repeat belong to the surah that plays: they are read again when another surah takes the audio.
        viewModelScope.launch {
            playback.nowPlaying.map { it?.surahNumber }.distinctUntilChanged().collect { surah ->
                val now = playback.nowPlaying.value
                if (surah != null && now != null && surah != practiceSurah) {
                    practiceSurah = surah
                    prefs.value = SurahReaderPreferences.load()
                    practice.value = ReaderPracticeSettings.load(surah, now.ayahs.size)
                }
            }
        }
    }

    private fun language(): AppLanguage = LanguageStorage.getSavedLanguage() ?: LanguageStorage.getDeviceLanguage()

    private fun nameOf(surah: Int): String {
        val state = home.uiState.value
        return SurahNames.displayName(
            language = language(),
            russianName = state.surahList.firstOrNull { it.surahNumber == surah }?.name,
            transliteration = state.chapterNames[surah]?.transliteration,
            fallback = "№ $surah",
        )
    }

    /** The pill: the same type as before, from the one session. */
    val mini: StateFlow<MiniPlayerUi?> = combine(playback.nowPlaying, playback.state, prefs) { now, state, preferences ->
        now?.let {
            MiniPlayerUi(
                surah = it.surahNumber,
                name = nameOf(it.surahNumber),
                ayah = it.ayahs.getOrNull(state.index)?.numberInSurah ?: 1,
                speed = preferences.playbackSpeed,
                isPlaying = state.isPlaying,
                isPreparing = state.isPreparing,
                hasError = state.hasError,
            )
        }
    }.distinctUntilChanged().stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    private data class Session(val now: NowPlaying?, val core: Core, val sleep: SleepTimer, val sleepSeconds: Int)

    private data class Core(
        val index: Int, val playing: Boolean, val resumable: Boolean, val preparing: Boolean, val error: Boolean, val repeatsRemaining: Int,
        val scripted: Boolean, val queued: Boolean,
    )

    private val session = combine(
        playback.nowPlaying,
        playback.state,
        playback.sleepTimer,
        playback.sleepRemainingSeconds,
        playback.listenQueue,
    ) { now, state, sleep, seconds, queue ->
        Session(
            now,
            Core(state.index, state.isPlaying, state.canResume, state.isPreparing, state.hasError, state.repeatsRemaining, state.scriptLength > 0, queue != null),
            sleep,
            seconds,
        )
    }

    /** The sheet; null while nothing was started. */
    val sheet: StateFlow<PlayerSheetUi?> = combine(
        session, prefs, practice, uiPrefs.readTranslationAfter, uiPrefs.reciter,
    ) { current, preferences, practice, readTranslation, reciter ->
        val now = current.now ?: return@combine null
        val core = current.core
        val total = freshRepeats(preferences, practice)
        val progress = if (core.scripted || core.queued || total <= 1 || core.repeatsRemaining < 1 || core.repeatsRemaining > total ||
            !(core.playing || core.resumable || core.preparing)
        ) {
            null
        } else {
            RepeatProgress(done = total - core.repeatsRemaining + 1, total = total)
        }
        val language = language()
        PlayerSheetUi(
            surah = now.surahNumber,
            ayah = now.ayahs.getOrNull(core.index)?.numberInSurah ?: 1,
            total = now.ayahs.size,
            surahName = nameOf(now.surahNumber),
            playing = core.playing,
            preparing = core.preparing,
            error = core.error,
            speed = preferences.playbackSpeed,
            repeatMode = RepeatModes.derive(RepeatState(preferences.repeatCount, practice)),
            ayahRepeat = preferences.repeatCount,
            passage = if (practice.rangeEnabled) practice.startAyah..practice.endAyah else null,
            repeatProgress = progress,
            sleep = current.sleep,
            sleepRemainingSeconds = current.sleepSeconds,
            reciterName = reciter.name(language),
            readTranslation = readTranslation,
            voiceMissing = !voice.available(voiceLanguage(language)),
        )
    }.distinctUntilChanged().stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    /** How far the ayah that sounds has got, 0..1. */
    val progress: StateFlow<Float> = combine(playback.nowPlaying, playback.state) { now, state ->
        if (now != null && state.durationMs > 0) (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), 0f)

    private fun voiceLanguage(language: AppLanguage): AppLanguage =
        runCatching { TranslationChoice.selection.editionFor(language).appLanguage ?: language }.getOrDefault(language)

    // -- Commands -----------------------------------------------------------------------------------------------

    /**
     * «Слушать с аята N»: the one rule is that it always starts from the given ayah (the one on the reading line or the one the sheet is
     * about), also when the surah already sounds; it goes on to the end of the surah.
     */
    fun listenFrom(surah: Int, ayah: Int) {
        quranText.surahNow(surah)?.let { startFrom(it, ayah); return }
        viewModelScope.launch { quranText.surah(surah)?.let { startFrom(it, ayah) } }
    }

    private fun startFrom(complete: SurahWithAyahs, ayah: Int) {
        val surah = complete.surah.number
        val index = complete.ayahs.sortedBy { it.numberInSurah }.indexOfFirst { it.numberInSurah == ayah }
        if (index < 0) return
        if (!playback.isSoundOn(surah)) ReadingTelemetry.logAudioPlayStarted(AnalyticsValues.PLACE_READER)
        val loaded = SurahReaderPreferences.load().copy(autoAdvanceAyahs = true)
        val rules = ReaderPracticeSettings.load(surah, complete.ayahs.size)
        prefs.value = loaded
        practice.value = rules
        practiceSurah = surah
        playback.start(complete, loaded, rules, fromIndex = index, autoplay = true)
    }

    fun toggle() {
        val now = playback.nowPlaying.value
        if (now != null && !playback.isSoundOn(now.surahNumber)) {
            ReadingTelemetry.logAudioPlayStarted(AnalyticsValues.AUDIO_SOURCE_MINIPLAYER)
        }
        playback.toggle()
    }

    fun next() = playback.next()

    fun previous() = playback.previous()

    fun stop() = playback.stop()

    fun setSpeed(speed: Float) {
        if (speed != prefs.value.playbackSpeed) {
            ReadingTelemetry.logAudioOption(AnalyticsValues.OPTION_SPEED, ReadingTelemetry.speedValue(speed))
        }
        commit(prefs.value.copy(playbackSpeed = speed), practice.value)
    }

    fun selectRepeat(mode: RepeatMode) {
        val state = RepeatState(prefs.value.repeatCount, practice.value)
        if (mode != RepeatModes.derive(state)) ReadingTelemetry.logAudioOption(AnalyticsValues.OPTION_REPEAT_MODE, mode.telemetryValue())
        commitRepeat(RepeatModes.select(state, mode))
    }

    /** Every ayah is read [count] times (1, 3, 5 or -1 for endless); a passage repeat is switched off. */
    fun setAyahRepeat(count: Int) {
        if (count != prefs.value.repeatCount) {
            ReadingTelemetry.logAudioOption(AnalyticsValues.OPTION_REPEAT_COUNT, ReadingTelemetry.repeatCountValue(count))
        }
        commitRepeat(RepeatModes.withAyahCount(RepeatState(prefs.value.repeatCount, practice.value), count))
    }

    /** Repeats the passage [from]..[to] (numbers in the surah) [count] times and plays it from its start. */
    fun setPassage(from: Int, to: Int, count: Int) {
        val now = playback.nowPlaying.value ?: return
        val next = RepeatModes.withPassage(RepeatState(prefs.value.repeatCount, practice.value), from, to, count)
        val rules = next.practice.normalized(now.ayahs.size)
        commit(prefs.value.copy(repeatCount = next.ayahRepeat), rules)
        val startIndex = rules.startAyah - 1
        playback.select(startIndex)
        playback.toggle()
    }

    fun setSleep(timer: SleepTimer) {
        if (timer != playback.sleepTimer.value) {
            ReadingTelemetry.logAudioOption(AnalyticsValues.OPTION_SLEEP_TIMER, timer.telemetryValue())
        }
        playback.setSleepTimer(timer)
    }

    fun setReciter(id: String) = uiPrefs.setReciter(Reciters.byId(id))

    fun setReadTranslation(on: Boolean) = uiPrefs.setReadTranslationAfter(on)

    /** «Открыть в чтении»: the reader on the ayah that sounds; null when nothing plays. */
    fun readerRoute(): Dest.Reader? {
        val now = playback.nowPlaying.value ?: return null
        val ayah = now.ayahs.getOrNull(playback.state.value.index)?.numberInSurah
        return Dest.Reader(surah = now.surahNumber, ayah = ayah, origin = Origin.PLAYER)
    }

    /** The sheet of the player came on screen (telemetry). */
    fun onSheetOpened() = AppTelemetry.logEvent(AnalyticsEvents.PLAYER_SHEET_OPEN)

    private fun commitRepeat(next: RepeatState) {
        val surahSize = playback.nowPlaying.value?.ayahs?.size ?: QuranFacts.ayahCount(practiceSurah.coerceAtLeast(1))
        commit(prefs.value.copy(repeatCount = next.ayahRepeat), next.practice.normalized(surahSize))
    }

    private fun commit(preferences: SurahReaderPreferences, rules: ReaderPracticeSettings) {
        prefs.value = preferences
        practice.value = rules
        preferences.save()
        if (practiceSurah > 0) rules.save(practiceSurah)
        if (playback.nowPlaying.value != null) playback.updateSettings(preferences, rules)
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 3_000L
    }
}
