package tj.app.quran_todo.ui.state

import kotlinx.coroutines.flow.MutableStateFlow
import tj.app.quran_todo.common.mushaf.MushafEdition
import tj.app.quran_todo.common.similar.SimilarMarksMode
import tj.app.quran_todo.common.mushaf.MushafFontChoice
import tj.app.quran_todo.ui.mushaf.MushafViewMode
import tj.app.quran_todo.common.mushaf.MushafPages
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import tj.app.quran_todo.common.analytics.AnalyticsEvents
import tj.app.quran_todo.common.analytics.AnalyticsParams
import tj.app.quran_todo.common.analytics.AnalyticsScreens
import tj.app.quran_todo.common.analytics.AnalyticsUserProps
import tj.app.quran_todo.common.analytics.AnalyticsValues
import tj.app.quran_todo.common.analytics.AppTelemetry
import tj.app.quran_todo.common.analytics.SettingTelemetry
import tj.app.quran_todo.common.analytics.UiTelemetry
import tj.app.quran_todo.common.settings.ReadingSizes
import tj.app.quran_todo.common.audio.Reciter
import tj.app.quran_todo.common.audio.Reciters
import tj.app.quran_todo.common.tafsir.TafsirSource
import tj.app.quran_todo.common.settings.UserSettingsStorage
import tj.app.quran_todo.common.theme.ThemeStorage
import tj.app.quran_todo.ui.lesson.LessonDurations
import tj.app.quran_todo.ui.lesson.LessonStopwatch
import tj.app.quran_todo.ui.lesson.NewSteps
import tj.app.quran_todo.ui.platform.KeyValueStore
import tj.app.quran_todo.ui.reader.ReaderView
import tj.app.quran_todo.ui.today.Goal
import tj.app.quran_todo.ui.today.GoalsResolver
import tj.app.quran_todo.ui.today.TodayPrefs
import tj.app.quran_todo.ui.reading.ReadingPlace
import tj.app.quran_todo.ui.reading.ReadingPlaces
import tj.app.quran_todo.ui.reading.ReadingSurface
import tj.app.quran_todo.ui.feed.FeedMath

enum class ReaderLayout { LIST, MUSHAF }

/**
 * The few values the reading prefs still take from the platform storages. [PlatformLegacyReaderSettings] is the real one; the tests
 * give a fake (the real ones need an Android context).
 */
interface LegacyReaderSettings {
    /** A theme mode was ever saved (a new install follows the system theme). */
    fun themeModeSaved(): Boolean

    /** The surah of the old audio session position, or null. */
    fun lastPlaybackSurah(): Int?

    /** The GLOBAL ayah number of the old audio session position, or null. */
    fun lastPlaybackAyahNumber(): Int?

    /** The old "Show the translation under the ayahs" flag; null while it was never set. */
    fun showTranslation(): Boolean?
    fun saveShowTranslation(on: Boolean)
}

object PlatformLegacyReaderSettings : LegacyReaderSettings {
    override fun themeModeSaved(): Boolean = ThemeStorage.getSavedThemeMode() != null
    override fun lastPlaybackSurah(): Int? = UserSettingsStorage.getLastPlaybackSurah()
    override fun lastPlaybackAyahNumber(): Int? = UserSettingsStorage.getLastPlaybackAyahNumber()
    override fun showTranslation(): Boolean? = UserSettingsStorage.isShowAyahTranslationEnabled()
    override fun saveShowTranslation(on: Boolean) = UserSettingsStorage.saveShowAyahTranslation(on)
}

/** The name of the reading mode in the telemetry (`reader_mode`, `reading_mode_set`): it does not change when the enum is renamed. */
val ReaderLayout.analyticsName: String
    get() = when (this) {
        ReaderLayout.LIST -> AnalyticsValues.MODE_SCROLL
        ReaderLayout.MUSHAF -> AnalyticsValues.MODE_BOOK
    }

/**
 * How much of a hidden ayah the "Recall" step leaves on screen (task F2a). Stored by name; the names also travel in the backup file.
 *
 * Three levels are on offer since stage 2: [NONE], [FIRST_WORD], [FIRST_LETTERS] ([Offered]). [EVERY_OTHER] and [PROGRESSIVE] are
 * retired: they stay in the enum only so that the iOS app (which still lists them, and maps the Kotlin names in Swift) and old
 * backups keep working, and every way in turns them into [FIRST_LETTERS] ([normalized], [fromStoredName], `UiPrefs.setHifzHintMode`),
 * so nothing but the three is read, written or drawn. `BackupSettingsRules.HINT_MODES` still accepts all five names.
 */
enum class HifzHintMode {
    /** The ayah is hidden entirely. */
    NONE,

    /** The first word stays sharp. */
    FIRST_WORD,

    /** Every word is hidden, with its first letter in its place. */
    FIRST_LETTERS,

    /** Retired: reads as [FIRST_LETTERS]. */
    EVERY_OTHER,

    /** Retired: reads as [FIRST_LETTERS]. */
    PROGRESSIVE,
    ;

    /** The level this one stands for now: the two retired levels are [FIRST_LETTERS]. */
    val normalized: HifzHintMode
        get() = when (this) {
            EVERY_OTHER, PROGRESSIVE -> FIRST_LETTERS
            else -> this
        }

    companion object {
        /** The three levels a person can pick, in the order of the sheet: from the hardest to the gentlest. */
        val Offered: List<HifzHintMode> = listOf(NONE, FIRST_WORD, FIRST_LETTERS)

        /** The level a stored (or restored) [name] stands for, normalized; null for a name nobody knows. */
        fun fromStoredName(name: String?): HifzHintMode? =
            entries.firstOrNull { it.name == name }?.normalized
    }
}

/** The word of the level in the telemetry (the `setting_value` of `hint_mode`); the retired levels are what they read as. */
val HifzHintMode.analyticsName: String
    get() = when (normalized) {
        HifzHintMode.NONE -> AnalyticsValues.SETTING_NONE
        HifzHintMode.FIRST_WORD -> AnalyticsValues.HINT_FIRST_WORD
        else -> AnalyticsValues.HINT_FIRST_LETTERS
    }

/** Values of [UiPrefs.onboardingGoals]. */
object OnboardingGoal {
    const val READ = "read"
    const val LISTEN = "listen"
    const val MEMORIZE = "memorize"
}

/**
 * Reading position as seen by the new UI.
 *
 * [ayahInSurah] is the ayah number inside the surah. It is null when only a legacy position exists:
 * the old audio session wrote the GLOBAL ayah number (1..6236, [legacyGlobalAyah]) to
 * `UserSettingsStorage.getLastPlaybackAyahNumber`, and converting it to an in-surah number needs
 * the loaded Quran (`HomeViewModel.uiState.completeQuran`: `AyahEntity.number` is the global number,
 * `AyahEntity.numberInSurah` the in-surah one), which is not available here.
 */
data class LastReadPosition(
    val surah: Int,
    val ayahInSurah: Int?,
    val legacyGlobalAyah: Int?,
)

/**
 * UI preferences (docs/redesign/ANDROID_REDESIGN.md, 4.3). Backed by a [KeyValueStore]: on Android the SharedPreferences file
 * [PREFS_NAME] (the same file and keys as before, so nobody loses a setting), on iOS NSUserDefaults. Every value is observable as a [StateFlow] and changed through its setter.
 * Registered as a Koin singleton.
 */
class UiPrefs(
    private val prefs: KeyValueStore,
    /** The few values that still live in the platform storages (`UserSettingsStorage`, `ThemeStorage`); a fake in the tests. */
    private val legacy: LegacyReaderSettings = PlatformLegacyReaderSettings,
) {

    /**
     * Theme follows the system day/night setting. Defaults to true only while no theme mode was ever
     * saved, so existing users keep the theme they chose.
     */
    private val _themeFollowsSystem = MutableStateFlow(
        if (prefs.contains(KEY_THEME_FOLLOWS_SYSTEM)) {
            prefs.getBoolean(KEY_THEME_FOLLOWS_SYSTEM, true)
        } else {
            !legacy.themeModeSaved()
        },
    )
    val themeFollowsSystem: StateFlow<Boolean> = _themeFollowsSystem.asStateFlow()

    /**
     * Only "System" being turned on is written as `setting_changed{theme_follows_system}`: turning it off is the side effect of an
     * explicit light or dark choice, which `theme_mode_changed` already counts.
     */
    fun setThemeFollowsSystem(value: Boolean) {
        val previous = _themeFollowsSystem.value
        prefs.putBoolean(KEY_THEME_FOLLOWS_SYSTEM, value)
        _themeFollowsSystem.value = value
        if (value) SettingTelemetry.logIfChanged(AnalyticsValues.SETTING_KEY_THEME_FOLLOWS_SYSTEM, previous, value)
    }

    private val _hapticsEnabled = MutableStateFlow(prefs.getBoolean(KEY_HAPTICS, true))
    val hapticsEnabled: StateFlow<Boolean> = _hapticsEnabled.asStateFlow()

    fun setHapticsEnabled(value: Boolean) {
        val previous = _hapticsEnabled.value
        prefs.putBoolean(KEY_HAPTICS, value)
        _hapticsEnabled.value = value
        SettingTelemetry.logIfChanged(AnalyticsValues.SETTING_KEY_HAPTICS, previous, value)
    }

    /** In-app "Less motion" switch; combined with the system animator scale by the app shell. */
    private val _reduceMotion = MutableStateFlow(prefs.getBoolean(KEY_REDUCE_MOTION, false))
    val reduceMotion: StateFlow<Boolean> = _reduceMotion.asStateFlow()

    fun setReduceMotion(value: Boolean) {
        val previous = _reduceMotion.value
        prefs.putBoolean(KEY_REDUCE_MOTION, value)
        _reduceMotion.value = value
        SettingTelemetry.logIfChanged(AnalyticsValues.SETTING_KEY_REDUCE_MOTION, previous, value)
    }

    private val _readerLayout = MutableStateFlow(
        prefs.getString(KEY_READER_LAYOUT, null)
            ?.let { name -> ReaderLayout.entries.firstOrNull { it.name == name } }
            ?: ReaderLayout.LIST,
    )
    val readerLayout: StateFlow<ReaderLayout> = _readerLayout.asStateFlow()

    /**
     * How the person reads (stage 3): the stored `reader_view`, else what the two old settings stand for. Always agrees with
     * [readerLayout] (PAGES is the mushaf, every other view is the text).
     */
    private val _readerView = MutableStateFlow(
        ReaderView.fromKey(prefs.getString(KEY_READER_VIEW, null))?.takeIf { it.layout == _readerLayout.value }
            ?: ReaderView.derive(_readerLayout.value, legacy.showTranslation() ?: meaningDefaultTranslation()),
    )
    val readerView: StateFlow<ReaderView> = _readerView.asStateFlow()

    /**
     * True while the person never chose a view (no `reader_view`, no old translation flag) and the goal «Понимать» is on: the reader
     * then opens as the Arabic with the translation. A saved choice is never overridden.
     */
    fun meaningDefaultTranslation(): Boolean {
        if (prefs.contains(KEY_READER_VIEW) || legacy.showTranslation() != null) return false
        val stored = if (prefs.contains(TodayPrefs.KEY_GOALS)) Goal.decode(prefs.getString(TodayPrefs.KEY_GOALS, null)) else null
        val onboarding = prefs.getString(KEY_ONBOARDING_GOALS, null).orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        return Goal.MEANING in GoalsResolver.resolve(stored, onboarding, hasPlan = false, hasKhatm = false)
    }

    /** Brings the (unsaved) default view up to date with the goals each time a reader opens; does nothing once a view was chosen. */
    fun applyGoalDefaultView() {
        if (prefs.contains(KEY_READER_VIEW) || legacy.showTranslation() != null || _readerLayout.value != ReaderLayout.LIST) return
        val next = if (meaningDefaultTranslation()) ReaderView.ARABIC_TRANSLATION else ReaderView.ARABIC
        if (_readerView.value != next) _readerView.value = next
    }

    /** For callers that do not say where the change comes from (the iOS app); the Android screens pass their own source. */
    fun setReaderLayout(value: ReaderLayout) = setReaderLayout(value, AnalyticsValues.SOURCE_UNKNOWN)

    /**
     * Stores the reading mode. A real change is reported as `reading_mode_set{mode, from, source}`; [source] is one of the
     * `SOURCE_*` values of [AnalyticsValues] (`reader_button`, `mushaf_switch`, `settings`, `restore`). The `reader_mode` user
     * property follows [readerLayout] (the app shell sets it at the start and on every change). The view follows the layout:
     * the mushaf is PAGES, and a text layout keeps the text view it already had (TRANSLATION stays TRANSLATION).
     */
    fun setReaderLayout(value: ReaderLayout, source: String) {
        writeLayout(value, source)
        val current = _readerView.value
        val next = when {
            value == ReaderLayout.MUSHAF -> ReaderView.PAGES
            current.layout == ReaderLayout.LIST -> current
            else -> ReaderView.derive(ReaderLayout.LIST, legacy.showTranslation() ?: false)
        }
        writeView(next)
    }

    private fun writeLayout(value: ReaderLayout, source: String) {
        val previous = _readerLayout.value
        prefs.putString(KEY_READER_LAYOUT, value.name)
        _readerLayout.value = value
        if (previous != value) {
            AppTelemetry.logEvent(
                name = AnalyticsEvents.READING_MODE_SET,
                params = mapOf(
                    AnalyticsParams.MODE to value.analyticsName,
                    AnalyticsParams.FROM to previous.analyticsName,
                    AnalyticsParams.SOURCE to source,
                ),
            )
        }
    }

    private fun writeView(value: ReaderView) {
        prefs.putString(KEY_READER_VIEW, value.key)
        _readerView.value = value
    }

    /**
     * Picks how to read: writes `reader_view`, the old `reader_layout` ([ReaderView.layout]) and the old "show the translation" flag
     * (on for every text view but ARABIC). PAGES leaves the translation flag alone, so the text view the person had comes back
     * when they leave the pages. A real change is reported as `reader_view_set`.
     */
    fun setReaderView(value: ReaderView, source: String = AnalyticsValues.SOURCE_READER) {
        val previous = _readerView.value
        writeLayout(value.layout, source)
        if (value != ReaderView.PAGES) legacy.saveShowTranslation(value != ReaderView.ARABIC)
        writeView(value)
        if (previous != value) {
            AppTelemetry.logEvent(AnalyticsEvents.READER_VIEW_SET, mapOf(AnalyticsParams.VIEW to value.analyticsName))
        }
    }

    /** The old "Translation" switch of the reader changed: a text view follows it, the pages are not touched. */
    internal fun onTranslationSwitched(show: Boolean) {
        val next = when (val current = _readerView.value) {
            ReaderView.PAGES -> return
            ReaderView.ARABIC -> if (show) ReaderView.ARABIC_TRANSLATION else return
            ReaderView.ARABIC_TRANSLATION, ReaderView.TRANSLATION -> if (show) current else ReaderView.ARABIC
        }
        if (next != _readerView.value) writeView(next)
    }

    private val _keepScreenOn = MutableStateFlow(prefs.getBoolean(KEY_KEEP_SCREEN_ON, true))
    val keepScreenOn: StateFlow<Boolean> = _keepScreenOn.asStateFlow()

    fun setKeepScreenOn(value: Boolean) {
        val previous = _keepScreenOn.value
        prefs.putBoolean(KEY_KEEP_SCREEN_ON, value)
        _keepScreenOn.value = value
        SettingTelemetry.logIfChanged(AnalyticsValues.SETTING_KEY_KEEP_SCREEN_ON, previous, value)
    }

    /** The mushaf in focus: the bars, the status bar and the mini player hidden, the page uses the freed space. Remembered between visits. */
    private val _mushafFocus = MutableStateFlow(prefs.getBoolean(KEY_MUSHAF_FOCUS, false))
    val mushafFocus: StateFlow<Boolean> = _mushafFocus.asStateFlow()

    /** The zoom of the mushaf page (pinch, double tap and the «−»/«+» control) is a choice, off by default: taps are then instant. */
    private val _mushafZoomOn = MutableStateFlow(prefs.getBoolean(KEY_MUSHAF_ZOOM_ON, false))
    val mushafZoomOn: StateFlow<Boolean> = _mushafZoomOn.asStateFlow()

    fun setMushafZoomOn(value: Boolean) {
        val previous = _mushafZoomOn.value
        prefs.putBoolean(KEY_MUSHAF_ZOOM_ON, value)
        _mushafZoomOn.value = value
        SettingTelemetry.logIfChanged(AnalyticsValues.SETTING_KEY_MUSHAF_ZOOM, previous, value)
    }

    /** The printed font of the mushaf pages ([MushafEdition]); the page store reads the same key ([mushafEditionOf]). */
    private val _mushafEdition = MutableStateFlow(mushafEditionOf(prefs).also(MushafPages::usePrint))
    val mushafEdition: StateFlow<MushafEdition> = _mushafEdition.asStateFlow()

    fun setMushafEdition(value: MushafEdition) {
        val previous = _mushafEdition.value
        prefs.putString(KEY_MUSHAF_EDITION, value.key)
        MushafPages.usePrint(value)
        _mushafEdition.value = value
        if (previous != value) SettingTelemetry.log(AnalyticsValues.SETTING_KEY_MUSHAF_FONT, value.key)
    }

    /** The 1421 pages drawn tight ([MushafFontChoice.V2_COMPACT]): same files as V2, a narrow margin. */
    private val _mushafCompact = MutableStateFlow(prefs.getBoolean(KEY_MUSHAF_COMPACT, false))
    val mushafCompact: StateFlow<Boolean> = _mushafCompact.asStateFlow()

    /** The lines go to the edges of the screen, no margin (any edition). */
    private val _mushafFullWidth = MutableStateFlow(prefs.getBoolean(KEY_MUSHAF_FULL_WIDTH, false))
    val mushafFullWidth: StateFlow<Boolean> = _mushafFullWidth.asStateFlow()

    fun setMushafFullWidth(value: Boolean) {
        val previous = _mushafFullWidth.value
        prefs.putBoolean(KEY_MUSHAF_FULL_WIDTH, value)
        _mushafFullWidth.value = value
        SettingTelemetry.logIfChanged(AnalyticsValues.SETTING_KEY_MUSHAF_FULL_WIDTH, previous, value)
    }

    /** Picks a card of the font picker: the edition and the compact flag together. The edition key is always written (the choice is made). */
    fun setMushafChoice(choice: MushafFontChoice) {
        val previous = MushafFontChoice.of(_mushafEdition.value, _mushafCompact.value)
        prefs.putBoolean(KEY_MUSHAF_COMPACT, choice.compact)
        _mushafCompact.value = choice.compact
        prefs.putString(KEY_MUSHAF_EDITION, choice.edition.key)
        MushafPages.usePrint(choice.edition)
        _mushafEdition.value = choice.edition
        if (previous != choice) SettingTelemetry.log(AnalyticsValues.SETTING_KEY_MUSHAF_FONT, choice.key)
    }

    /** True until the person has seen the font picker once, and only for someone who never chose (a stored edition means they did). */
    fun mushafPickerPending(): Boolean = !prefs.contains(KEY_MUSHAF_EDITION) && !prefs.getBoolean(KEY_MUSHAF_PICKER_SEEN, false)

    /** The picker is on screen: it is not offered again, whatever the person does with it. */
    fun markMushafPickerShown() {
        prefs.putBoolean(KEY_MUSHAF_PICKER_SEEN, true)
        UiTelemetry.tap(AnalyticsScreens.MUSHAF, "mushaf_font_picker_shown")
    }

    /**
     * The view mode of the mushaf on a wide window (adaptive stage 2), one per orientation, stored by [MushafViewMode] name. Landscape
     * starts with the spread, portrait with one page. A phone (compact width) never reads these.
     */
    private val _mushafModeLandscape = MutableStateFlow(MushafViewMode.of(prefs.getString(KEY_MUSHAF_MODE_LANDSCAPE, null), MushafViewMode.SPREAD))
    val mushafModeLandscape: StateFlow<MushafViewMode> = _mushafModeLandscape.asStateFlow()

    private val _mushafModePortrait = MutableStateFlow(MushafViewMode.of(prefs.getString(KEY_MUSHAF_MODE_PORTRAIT, null), MushafViewMode.SINGLE))
    val mushafModePortrait: StateFlow<MushafViewMode> = _mushafModePortrait.asStateFlow()

    /** Saves [value] for the orientation that is on screen only; the other orientation keeps its own choice. */
    fun setMushafMode(landscape: Boolean, value: MushafViewMode) {
        if (landscape) {
            prefs.putString(KEY_MUSHAF_MODE_LANDSCAPE, value.name)
            _mushafModeLandscape.value = value
        } else {
            prefs.putString(KEY_MUSHAF_MODE_PORTRAIT, value.name)
            _mushafModePortrait.value = value
        }
    }

    fun setMushafFocus(value: Boolean) {
        val previous = _mushafFocus.value
        prefs.putBoolean(KEY_MUSHAF_FOCUS, value)
        _mushafFocus.value = value
        SettingTelemetry.logIfChanged(AnalyticsValues.SETTING_KEY_MUSHAF_FOCUS, previous, value)
    }

    /**
     * The size of the translation text under an ayah, in sp (iOS: points before Dynamic Type), [MIN_TRANSLATION_TEXT_SIZE]..[MAX_TRANSLATION_TEXT_SIZE]; a stored
     * value outside the range is clamped. [DEFAULT_TRANSLATION_TEXT_SIZE] is what the translation looked like before the size could be changed.
     */
    private val _translationTextSize = MutableStateFlow(
        prefs.getInt(KEY_TRANSLATION_TEXT_SIZE, DEFAULT_TRANSLATION_TEXT_SIZE).coerceIn(MIN_TRANSLATION_TEXT_SIZE, MAX_TRANSLATION_TEXT_SIZE),
    )
    val translationTextSize: StateFlow<Int> = _translationTextSize.asStateFlow()

    fun setTranslationTextSize(value: Int) {
        val previous = _translationTextSize.value
        val clamped = value.coerceIn(MIN_TRANSLATION_TEXT_SIZE, MAX_TRANSLATION_TEXT_SIZE)
        prefs.putInt(KEY_TRANSLATION_TEXT_SIZE, clamped)
        _translationTextSize.value = clamped
        SettingTelemetry.logIfChanged(AnalyticsValues.SETTING_KEY_TRANSLATION_TEXT_SIZE, previous, clamped) { it.toString() }
    }

    /** The Arabic text above the translation in the feed (a tap on the page shows or hides it). On by default. */
    private val _feedShowArabic = MutableStateFlow(prefs.getBoolean(KEY_FEED_SHOW_ARABIC, true))
    val feedShowArabic: StateFlow<Boolean> = _feedShowArabic.asStateFlow()

    fun setFeedShowArabic(value: Boolean) {
        val previous = _feedShowArabic.value
        prefs.putBoolean(KEY_FEED_SHOW_ARABIC, value)
        _feedShowArabic.value = value
        SettingTelemetry.logIfChanged(AnalyticsValues.SETTING_KEY_FEED_SHOW_ARABIC, previous, value)
    }

    /** "Highlight words while listening" (the "Aa" sheet of the reader): the word that sounds is marked in the text. On by default. */
    private val _highlightWords = MutableStateFlow(prefs.getBoolean(KEY_HIGHLIGHT_WORDS, true))
    val highlightWords: StateFlow<Boolean> = _highlightWords.asStateFlow()

    fun setHighlightWords(value: Boolean) {
        val previous = _highlightWords.value
        prefs.putBoolean(KEY_HIGHLIGHT_WORDS, value)
        _highlightWords.value = value
        SettingTelemetry.logIfChanged(AnalyticsValues.SETTING_KEY_HIGHLIGHT_WORDS, previous, value)
    }

    /**
     * The one-time question under the surah header of the text reader, "Show the translation under the ayahs?" (UX_PLAN U22), was
     * answered (yes or no) or is moot because the translation is already on. Never shown again after that. Not in the backup file.
     */
    private val _translationOfferAnswered = MutableStateFlow(prefs.getBoolean(KEY_TRANSLATION_OFFER_ANSWERED, false))
    val translationOfferAnswered: StateFlow<Boolean> = _translationOfferAnswered.asStateFlow()

    fun setTranslationOfferAnswered(value: Boolean) {
        prefs.putBoolean(KEY_TRANSLATION_OFFER_ANSWERED, value)
        _translationOfferAnswered.value = value
    }

    /**
     * "Tajweed" (the "Aa" sheet of the reader, task F3b): the rules of recitation are coloured in the text of the reader and of the
     * lesson. Off by default. The markup is fetched the first time it is turned on (`ui/tajweed/TajweedStore`); the switch stays on without
     * network and the colours come when the file does. It is in the backup file (`BackupSettings.tajweed`, optional).
     */
    private val _tajweed = MutableStateFlow(prefs.getBoolean(KEY_TAJWEED, false))
    val tajweed: StateFlow<Boolean> = _tajweed.asStateFlow()

    fun setTajweed(value: Boolean) {
        val previous = _tajweed.value
        prefs.putBoolean(KEY_TAJWEED, value)
        _tajweed.value = value
        SettingTelemetry.logIfChanged(AnalyticsValues.SETTING_KEY_TAJWEED, previous, value)
    }

    /**
     * "Word meanings (English)" (the "Aa" sheet of the text reader, task F4b): a tap on an Arabic word shows its meaning. Off by default;
     * the meanings of a surah are fetched at the first tap in it. It is in the backup file (`BackupSettings.wordMeanings`, optional).
     */
    private val _wordMeanings = MutableStateFlow(prefs.getBoolean(KEY_WORD_MEANINGS, false))
    val wordMeanings: StateFlow<Boolean> = _wordMeanings.asStateFlow()

    fun setWordMeanings(value: Boolean) {
        val previous = _wordMeanings.value
        prefs.putBoolean(KEY_WORD_MEANINGS, value)
        _wordMeanings.value = value
        SettingTelemetry.logIfChanged(AnalyticsValues.SETTING_KEY_WORD_MEANINGS, previous, value)
    }

    /**
     * "Similar verse marks" (the "Aa" sheet of the reader, task F6; M5 made it three modes): [SimilarMarksMode.Off] (the default since
     * 2026-11-29: the ayah is the hero), [SimilarMarksMode.Marks] (a small mark by an ayah that has similar ayahs, and the line "Similar to
     * Al-A'raf 19" in the lesson) and [SimilarMarksMode.Color] (the similar ayahs of a page get a colour and a number, see `SimilarColoring`).
     * The sheet of similar ayahs is always reachable from the ayah sheet. A choice stored by an older version (the Boolean under
     * [KEY_SIMILAR_MARKS]) is read when the new key is absent: true is Marks, false is Off. In the backup file as
     * `BackupSettings.similarMarksMode` (and the old `similarMarks`, for older versions of the app).
     */
    private val _similarMarksMode = MutableStateFlow(
        prefs.getString(KEY_SIMILAR_MARKS_MODE, null)?.let { SimilarMarksMode.fromKey(it) }
            ?: if (prefs.getBoolean(KEY_SIMILAR_MARKS, false)) SimilarMarksMode.Marks else SimilarMarksMode.Off,
    )
    val similarMarksMode: StateFlow<SimilarMarksMode> = _similarMarksMode.asStateFlow()

    /** Marks or colour are on: what the old Boolean said (the lesson line and the marks read it). Derived from [similarMarksMode]. */
    private val _similarMarks = MutableStateFlow(_similarMarksMode.value != SimilarMarksMode.Off)
    val similarMarks: StateFlow<Boolean> = _similarMarks.asStateFlow()

    fun setSimilarMarksMode(mode: SimilarMarksMode) {
        val previous = _similarMarksMode.value
        prefs.putString(KEY_SIMILAR_MARKS_MODE, mode.key)
        prefs.putBoolean(KEY_SIMILAR_MARKS, mode != SimilarMarksMode.Off) // for an older version of the app
        _similarMarksMode.value = mode
        _similarMarks.value = mode != SimilarMarksMode.Off
        SettingTelemetry.logIfChanged(AnalyticsValues.SETTING_KEY_SIMILAR_MARKS, previous, mode) { it.key }
    }

    /** The old switch: on is [SimilarMarksMode.Marks], off is [SimilarMarksMode.Off]. */
    fun setSimilarMarks(value: Boolean) = setSimilarMarksMode(if (value) SimilarMarksMode.Marks else SimilarMarksMode.Off)

    /**
     * "Only easy to mix up" (M5, mode Color): colour only the families of confusability 90 or more. On by default. In the backup file as
     * `BackupSettings.similarColorEasyOnly`.
     */
    private val _similarColorEasyOnly = MutableStateFlow(prefs.getBoolean(KEY_SIMILAR_COLOR_EASY_ONLY, true))
    val similarColorEasyOnly: StateFlow<Boolean> = _similarColorEasyOnly.asStateFlow()

    fun setSimilarColorEasyOnly(value: Boolean) {
        val previous = _similarColorEasyOnly.value
        prefs.putBoolean(KEY_SIMILAR_COLOR_EASY_ONLY, value)
        _similarColorEasyOnly.value = value
        SettingTelemetry.logIfChanged(AnalyticsValues.SETTING_KEY_SIMILAR_COLOR_EASY_ONLY, previous, value)
    }

    /**
     * The commentary the person chose last (`TafsirSource.key`, task F4b); null while none was chosen, and the screen then takes the one of
     * the language of the app. It is in the backup file (`BackupSettings.tafsir`, optional).
     */
    private val _tafsirSource = MutableStateFlow(prefs.getString(KEY_TAFSIR_SOURCE, null))
    val tafsirSource: StateFlow<String?> = _tafsirSource.asStateFlow()

    fun setTafsirSource(key: String?) {
        val previous = _tafsirSource.value
        if (key == null) prefs.remove(KEY_TAFSIR_SOURCE) else prefs.putString(KEY_TAFSIR_SOURCE, key)
        _tafsirSource.value = key
        // Only a key the app knows goes out (the value of the event is a closed list, never what was stored).
        if (key != null && key in TafsirSource.entries.map { it.key }) {
            SettingTelemetry.logIfChanged(AnalyticsValues.SETTING_KEY_TAFSIR_SOURCE, previous, key) { it ?: "" }
        }
    }

    /** Up to [MAX_RECENT_SURAHS] surah numbers, the most recently opened first. */
    private val _recentSurahs = MutableStateFlow(
        decodeInts(prefs.getString(KEY_RECENT_SURAHS, null)).take(MAX_RECENT_SURAHS),
    )
    val recentSurahs: StateFlow<List<Int>> = _recentSurahs.asStateFlow()

    fun recordRecentSurah(surah: Int) {
        val next = _recentSurahs.value.withRecent(surah)
        if (next == _recentSurahs.value) return
        prefs.putString(KEY_RECENT_SURAHS, encodeInts(next))
        _recentSurahs.value = next
    }

    private val _pinnedSurahs = MutableStateFlow<Set<Int>>(
        decodeInts(prefs.getString(KEY_PINNED_SURAHS, null)).toCollection(LinkedHashSet()),
    )
    val pinnedSurahs: StateFlow<Set<Int>> = _pinnedSurahs.asStateFlow()

    /** Pins the surah, or unpins it when it is already pinned. */
    fun togglePin(surah: Int) {
        val next = _pinnedSurahs.value.toggled(surah)
        prefs.putString(KEY_PINNED_SURAHS, encodeInts(next))
        _pinnedSurahs.value = next
    }

    /**
     * The one place of the three ways to read (the text, the pages, the scrolling feed). On the first read of a store it comes from
     * `last_read_*`, else from the old `feed_index` ([ReadingPlaces.migrate]); the migrated place is written down at once, so
     * `feed_index` is never read again.
     */
    private val _readingPlace = MutableStateFlow(readReadingPlace())
    val readingPlace: StateFlow<ReadingPlace?> = _readingPlace.asStateFlow()

    private val _lastReadPosition = MutableStateFlow(readLastReadPosition(_readingPlace.value))

    /**
     * Where the person stopped reading, kept separately from the audio position. Falls back to the
     * legacy playback position when nothing was saved by the new reader yet (see [LastReadPosition]).
     */
    val lastReadPosition: StateFlow<LastReadPosition?> = _lastReadPosition.asStateFlow()

    /** Saves the place of reading at once; the caller debounces (the reader uses 400 ms). A place that does not exist is clamped. */
    fun saveReadingPlace(surah: Int, ayah: Int, surface: ReadingSurface) {
        writePlace(ReadingPlaces.clamp(surah, ayah, surface))
    }

    /** Saves the reading position of the text reader ([ReadingSurface.TEXT]). The caller debounces (the reader uses 400 ms). */
    fun saveLastRead(surah: Int, ayahInSurah: Int) = saveReadingPlace(surah, ayahInSurah, ReadingSurface.TEXT)

    private fun writePlace(place: ReadingPlace) {
        prefs.putInt(KEY_LAST_READ_SURAH, place.surah)
        prefs.putInt(KEY_LAST_READ_AYAH, place.ayah)
        prefs.putString(KEY_LAST_READ_SURFACE, place.surface.key)
        _readingPlace.value = place
        _lastReadPosition.value = LastReadPosition(place.surah, place.ayah, legacyGlobalAyah = null)
    }

    /**
     * (surah, ayah number inside the surah) saved by the new reader, or null when there is none.
     * A legacy-only position is not returned here because its ayah is a global number; read
     * [lastReadPosition] when the fallback is wanted.
     */
    fun lastRead(): Pair<Int, Int>? {
        val position = _lastReadPosition.value ?: return null
        val ayah = position.ayahInSurah ?: return null
        return position.surah to ayah
    }

    private fun readReadingPlace(): ReadingPlace? {
        val hasLast = prefs.contains(KEY_LAST_READ_SURAH) && prefs.contains(KEY_LAST_READ_AYAH)
        val place = ReadingPlaces.migrate(
            lastSurah = if (hasLast) prefs.getInt(KEY_LAST_READ_SURAH, 1) else null,
            lastAyah = if (hasLast) prefs.getInt(KEY_LAST_READ_AYAH, 1) else null,
            lastSurface = prefs.getString(KEY_LAST_READ_SURFACE, null),
            feedIndex = if (prefs.contains(KEY_FEED_INDEX)) prefs.getInt(KEY_FEED_INDEX, 0).coerceIn(0, FeedMath.TOTAL - 1) else null,
        )
        if (place != null && !hasLast) {
            prefs.putInt(KEY_LAST_READ_SURAH, place.surah)
            prefs.putInt(KEY_LAST_READ_AYAH, place.ayah)
            prefs.putString(KEY_LAST_READ_SURFACE, place.surface.key)
        }
        return place
    }

    private fun readLastReadPosition(place: ReadingPlace?): LastReadPosition? {
        if (place != null) return LastReadPosition(place.surah, place.ayah, legacyGlobalAyah = null)
        val legacySurah = legacy.lastPlaybackSurah() ?: return null
        return LastReadPosition(surah = legacySurah, ayahInSurah = null, legacyGlobalAyah = legacy.lastPlaybackAyahNumber())
    }

    /** "After an ayah read the translation" (the sheet of the player): shared by the reading and the scrolling feed. Off by default. */
    private val _readTranslationAfter = MutableStateFlow(prefs.getBoolean(KEY_READ_TRANSLATION_AFTER, false))
    val readTranslationAfter: StateFlow<Boolean> = _readTranslationAfter.asStateFlow()

    fun setReadTranslationAfter(value: Boolean) {
        val previous = _readTranslationAfter.value
        prefs.putBoolean(KEY_READ_TRANSLATION_AFTER, value)
        _readTranslationAfter.value = value
        if (previous != value) {
            AppTelemetry.logEvent(
                AnalyticsEvents.TRANSLATION_VOICE,
                mapOf(AnalyticsParams.SETTING_VALUE to if (value) AnalyticsValues.ON else AnalyticsValues.OFF),
            )
        }
    }

    /** The one-time hint «Листайте вверх» of the scrolling feed was shown. */
    fun scrollHintDone(): Boolean = prefs.getBoolean(KEY_SCROLL_HINT_DONE, false)

    fun setScrollHintDone() = prefs.putBoolean(KEY_SCROLL_HINT_DONE, true)

    /** Values of [OnboardingGoal]. */
    private val _onboardingGoals = MutableStateFlow<Set<String>>(
        prefs.getString(KEY_ONBOARDING_GOALS, null)
            ?.split(',')
            ?.filter { it.isNotBlank() }
            ?.toSet()
            ?: emptySet(),
    )
    val onboardingGoals: StateFlow<Set<String>> = _onboardingGoals.asStateFlow()

    fun setOnboardingGoals(value: Set<String>) {
        prefs.putString(KEY_ONBOARDING_GOALS, value.joinToString(","))
        _onboardingGoals.value = value
    }

    /**
     * Onboarding v2 (task C1) bookkeeping. These are written straight to the preferences file and read back through
     * [Companion.readOnboarding], because the splash screen and `MainActivity` decide whether the onboarding is next before the
     * Compose app (and so this class) is there.
     */
    fun setOnboardingCompleted() {
        prefs.putBoolean(KEY_ONBOARDING_COMPLETED, true)
        AppTelemetry.setUserProperty(AnalyticsUserProps.ONB_STATE, AnalyticsValues.ONB_DONE)
    }

    /** The onboarding v2 was shown at least once: from now on this is not an existing user who only updated the app. */
    fun markOnboardingStarted() {
        if (!prefs.getBoolean(KEY_ONBOARDING_V2_STARTED, false)) prefs.putBoolean(KEY_ONBOARDING_V2_STARTED, true)
        // Also on a relaunch in the middle of the onboarding: the property is set again, the gate sends it once per value.
        AppTelemetry.setUserProperty(AnalyticsUserProps.ONB_STATE, AnalyticsValues.ONB_IN_PROGRESS)
    }

    /** The one-time "What's new: the lesson of the day" sheet for people who updated from an older version was shown. */
    fun setWhatsNewShown() {
        prefs.putBoolean(KEY_WHATS_NEW_SHOWN, true)
    }

    /** The welcome for people who updated (phase 5, A) was shown or closed: it never comes again. */
    fun updateWelcomeShown(): Boolean = prefs.getBoolean(KEY_UPDATE_WELCOME_SHOWN, false)

    fun setUpdateWelcomeShown() {
        prefs.putBoolean(KEY_UPDATE_WELCOME_SHOWN, true)
    }

    private val _hifzHintMode = MutableStateFlow(
        prefs.getString(KEY_HIFZ_HINT_MODE, null)
            .let(HifzHintMode::fromStoredName)
            ?: HifzHintMode.NONE,
    )
    val hifzHintMode: StateFlow<HifzHintMode> = _hifzHintMode.asStateFlow()

    fun setHifzHintMode(value: HifzHintMode) {
        val level = value.normalized
        val previous = _hifzHintMode.value
        prefs.putString(KEY_HIFZ_HINT_MODE, level.name)
        _hifzHintMode.value = level
        SettingTelemetry.logIfChanged(AnalyticsValues.SETTING_KEY_HINT_MODE, previous, level) { it.analyticsName }
    }

    /** "Listen" phase of the lesson: how many times every ayah of the new passage sounds (1..5, default 3). */
    private val _lessonAyahRepeats = MutableStateFlow(
        prefs.getInt(KEY_LESSON_AYAH_REPEATS, DEFAULT_LESSON_AYAH_REPEATS).coerceIn(LESSON_AYAH_REPEATS_RANGE),
    )
    val lessonAyahRepeats: StateFlow<Int> = _lessonAyahRepeats.asStateFlow()

    fun setLessonAyahRepeats(value: Int) {
        val next = value.coerceIn(LESSON_AYAH_REPEATS_RANGE)
        val previous = _lessonAyahRepeats.value
        prefs.putInt(KEY_LESSON_AYAH_REPEATS, next)
        _lessonAyahRepeats.value = next
        SettingTelemetry.logIfChanged(AnalyticsValues.SETTING_KEY_LESSON_AYAH_REPEATS, previous, next) { it.toString() }
    }

    /**
     * "Read" phase of a new passage: how many times every part is read with the text ("Repeats per part": 3, 5 or 10, default 3). Not in
     * the backup file.
     */
    private val _lessonReadRepeats = MutableStateFlow(NewSteps.normalizeRepeats(prefs.getInt(KEY_LESSON_READ_REPEATS, NewSteps.READ_REPEATS)))
    val lessonReadRepeats: StateFlow<Int> = _lessonReadRepeats.asStateFlow()

    fun setLessonReadRepeats(value: Int) {
        val previous = _lessonReadRepeats.value
        val next = NewSteps.normalizeRepeats(value)
        prefs.putInt(KEY_LESSON_READ_REPEATS, next)
        _lessonReadRepeats.value = next
        SettingTelemetry.logIfChanged(AnalyticsValues.SETTING_KEY_LESSON_READ_REPEATS, previous, next) { it.toString() }
    }

    /**
     * The position inside the card the lesson is on, as text ([tj.app.quran_todo.ui.lesson.CardProgress.encode]; its key holds the day and
     * the range of the card, so it never applies to another card). Kept here so that leaving the lesson and coming back, or the process
     * dying, goes on at the same part. Null when there is none. Not in the backup file.
     */
    fun lessonCardProgress(): String? = prefs.getString(KEY_LESSON_CARD_PROGRESS, null)?.takeIf { it.isNotEmpty() }

    fun setLessonCardProgress(text: String?) {
        if (text.isNullOrEmpty()) prefs.remove(KEY_LESSON_CARD_PROGRESS) else prefs.putString(KEY_LESSON_CARD_PROGRESS, text)
    }

    /** "Listen" phase of the lesson: how many times the whole new passage sounds after that (1..4, default 2). */
    private val _lessonPassageRepeats = MutableStateFlow(
        prefs.getInt(KEY_LESSON_PASSAGE_REPEATS, DEFAULT_LESSON_PASSAGE_REPEATS).coerceIn(LESSON_PASSAGE_REPEATS_RANGE),
    )
    val lessonPassageRepeats: StateFlow<Int> = _lessonPassageRepeats.asStateFlow()

    fun setLessonPassageRepeats(value: Int) {
        val next = value.coerceIn(LESSON_PASSAGE_REPEATS_RANGE)
        val previous = _lessonPassageRepeats.value
        prefs.putInt(KEY_LESSON_PASSAGE_REPEATS, next)
        _lessonPassageRepeats.value = next
        SettingTelemetry.logIfChanged(AnalyticsValues.SETTING_KEY_LESSON_PASSAGE_REPEATS, previous, next) { it.toString() }
    }

    /**
     * "Listen" phase of the lesson, "I repeat after the reciter" (task F1b): every reading of the phase is followed by the echo
     * silence. Off by default.
     */
    private val _lessonEcho = MutableStateFlow(prefs.getBoolean(KEY_LESSON_ECHO, false))
    val lessonEcho: StateFlow<Boolean> = _lessonEcho.asStateFlow()

    fun setLessonEcho(value: Boolean) {
        val previous = _lessonEcho.value
        prefs.putBoolean(KEY_LESSON_ECHO, value)
        _lessonEcho.value = value
        SettingTelemetry.logIfChanged(AnalyticsValues.SETTING_KEY_LESSON_ECHO, previous, value)
    }

    /** "Translation" chip of "Listen" and "Read" in the lesson (U8): off by default, separate from the reader's own setting. */
    private val _lessonTranslation = MutableStateFlow(prefs.getBoolean(KEY_LESSON_TRANSLATION, false))
    val lessonTranslation: StateFlow<Boolean> = _lessonTranslation.asStateFlow()

    fun setLessonTranslation(value: Boolean) {
        val previous = _lessonTranslation.value
        prefs.putBoolean(KEY_LESSON_TRANSLATION, value)
        _lessonTranslation.value = value
        SettingTelemetry.logIfChanged(AnalyticsValues.SETTING_KEY_LESSON_TRANSLATION, previous, value)
    }

    /** "Listen to the old" (task F1b): the way the person last listened, with the echo silences or once. */
    private val _listenEcho = MutableStateFlow(prefs.getBoolean(KEY_LISTEN_ECHO, false))
    val listenEcho: StateFlow<Boolean> = _listenEcho.asStateFlow()

    fun setListenEcho(value: Boolean) {
        val previous = _listenEcho.value
        prefs.putBoolean(KEY_LISTEN_ECHO, value)
        _listenEcho.value = value
        SettingTelemetry.logIfChanged(AnalyticsValues.SETTING_KEY_LISTEN_ECHO, previous, value)
    }

    /** The reciter of the ayah audio. An unknown or missing saved id means the default reciter (Alafasy). */
    private val _reciter = MutableStateFlow(Reciters.byId(prefs.getString(KEY_RECITER, null)))
    val reciter: StateFlow<Reciter> = _reciter.asStateFlow()

    fun setReciter(value: Reciter) {
        val previous = _reciter.value
        prefs.putString(KEY_RECITER, value.id)
        _reciter.value = value
        // The id is one of `Reciters.all`: a closed list of short snake_case words.
        AppTelemetry.setUserProperty(AnalyticsUserProps.RECITER, value.id)
        SettingTelemetry.logIfChanged(AnalyticsValues.SETTING_KEY_RECITER, previous.id, value.id) { it }
    }

    /**
     * Anonymous usage statistics and crash reports (Firebase Analytics and Crashlytics). Always on since 2026-12-01 (owner decision,
     * docs/redesign/ANALYTICS_FULL_PLAN.md): no switch, no onboarding question, a stored "off" from an older version is ignored. The flow
     * stays so older callers compile; it is always true.
     */
    val analyticsEnabled: StateFlow<Boolean> = MutableStateFlow(true).asStateFlow()

    /** Kept for older callers: analytics cannot be turned off any more, so this only makes sure collection is on. */
    @Suppress("UNUSED_PARAMETER")
    fun setAnalyticsEnabled(value: Boolean) {
        AppTelemetry.setEnabled(true)
    }

    /**
     * When the person last saved or sent a backup file ("Transfer and backup" in the settings), epoch milliseconds; null while
     * they never did.
     */
    private val _lastExportAt = MutableStateFlow(prefs.getLong(KEY_LAST_EXPORT_AT, 0L).takeIf { it > 0L })
    val lastExportAt: StateFlow<Long?> = _lastExportAt.asStateFlow()

    fun setLastExportAt(value: Long) {
        prefs.putLong(KEY_LAST_EXPORT_AT, value)
        _lastExportAt.value = value
    }

    /**
     * The daily lesson reminder (task B4). On by default (owner 2026-12-02): the system permission is asked right after the onboarding
     * (and on iOS by the planner for someone who updated); the switch asks it again when the person turns it on.
     * The alarm itself is planned by `common/reminder/ReminderSync` from these two values, which it reads straight from the
     * preferences file (see [Companion.readReminder]) because it also runs in receivers.
     */
    private val _reminderEnabled = MutableStateFlow(prefs.getBoolean(KEY_REMINDER_ENABLED, DEFAULT_REMINDER_ENABLED))
    val reminderEnabled: StateFlow<Boolean> = _reminderEnabled.asStateFlow()

    fun setReminderEnabled(value: Boolean) {
        val previous = _reminderEnabled.value
        prefs.putBoolean(KEY_REMINDER_ENABLED, value)
        _reminderEnabled.value = value
        // Turning it on is `reminder_enabled{hour}` (the controller); the switch OFF has no event of its own.
        if (previous && !value) SettingTelemetry.log(AnalyticsValues.SETTING_KEY_REMINDER_OFF, AnalyticsValues.OFF)
    }

    /** When the reminder comes: minutes after midnight (20:00 is 1200), in the time zone of the phone. */
    private val _reminderMinuteOfDay = MutableStateFlow(
        prefs.getInt(KEY_REMINDER_MINUTE, DEFAULT_REMINDER_MINUTE_OF_DAY).coerceIn(REMINDER_MINUTE_RANGE),
    )
    val reminderMinuteOfDay: StateFlow<Int> = _reminderMinuteOfDay.asStateFlow()

    fun setReminderMinuteOfDay(value: Int) {
        val previous = _reminderMinuteOfDay.value
        val next = value.coerceIn(REMINDER_MINUTE_RANGE)
        prefs.putInt(KEY_REMINDER_MINUTE, next)
        _reminderMinuteOfDay.value = next
        SettingTelemetry.logIfChanged(AnalyticsValues.SETTING_KEY_REMINDER_TIME, previous, next) { it.toString() }
    }

    /**
     * The days of the week the reminder comes on: a bit mask, Monday is bit 0 and Sunday bit 6 (all seven, 127, by default). Planned by
     * the iOS reminder planner and by the Android daily alarm ([ReminderTime]). At least one day stays on.
     */
    private val _reminderDays = MutableStateFlow(
        prefs.getInt(KEY_REMINDER_DAYS, ALL_REMINDER_DAYS).and(ALL_REMINDER_DAYS).takeIf { it != 0 } ?: ALL_REMINDER_DAYS,
    )
    val reminderDays: StateFlow<Int> = _reminderDays.asStateFlow()

    fun setReminderDays(mask: Int) {
        val previous = _reminderDays.value
        val next = mask.and(ALL_REMINDER_DAYS).takeIf { it != 0 } ?: ALL_REMINDER_DAYS
        prefs.putInt(KEY_REMINDER_DAYS, next)
        _reminderDays.value = next
        SettingTelemetry.logIfChanged(AnalyticsValues.SETTING_KEY_REMINDER_DAYS, previous, next) { it.toString() }
    }

    /**
     * The person has answered "Remind you about tomorrow's lesson?" on the lesson summary (task U2), with yes, no or a refused
     * permission. The question is never shown again. Not in the backup file.
     */
    private val _reminderAsked = MutableStateFlow(prefs.getBoolean(KEY_REMINDER_ASKED, false))
    val reminderAsked: StateFlow<Boolean> = _reminderAsked.asStateFlow()

    fun setReminderAsked(value: Boolean) {
        prefs.putBoolean(KEY_REMINDER_ASKED, value)
        _reminderAsked.value = value
    }

    /**
     * Seconds the last completed lessons took (at most [tj.app.quran_todo.ui.lesson.LessonDurations.KEEP], oldest first), task U3.
     * The summary shows "Your lesson takes about N minutes" from them. Not in the backup file.
     */
    private val _lessonDurations = MutableStateFlow(decodeInts(prefs.getString(KEY_LESSON_DURATIONS, null)))
    val lessonDurations: StateFlow<List<Int>> = _lessonDurations.asStateFlow()

    fun addLessonDuration(seconds: Int) {
        val next = LessonDurations.append(_lessonDurations.value, seconds)
        prefs.putString(KEY_LESSON_DURATIONS, encodeInts(next))
        _lessonDurations.value = next
    }

    /** The foreground time already counted for the lesson of [LessonClock.day], so a lesson picked up later the same day adds to it. */
    fun lessonClock(): LessonClock = LessonClock(
        day = prefs.getInt(KEY_LESSON_CLOCK_DAY, LessonStopwatch.NO_DAY),
        accumulatedMs = prefs.getLong(KEY_LESSON_CLOCK_MS, 0L),
    )

    fun setLessonClock(clock: LessonClock) {
        prefs.putInt(KEY_LESSON_CLOCK_DAY, clock.day)
        prefs.putLong(KEY_LESSON_CLOCK_MS, clock.accumulatedMs)
    }

    /** The epoch day "Welcome back" (task U17) was answered on; null before the first answer. Not in the backup file. */
    private val _welcomeBackAnswered = MutableStateFlow(
        if (prefs.contains(KEY_WELCOME_BACK_ANSWERED)) prefs.getInt(KEY_WELCOME_BACK_ANSWERED, 0) else null,
    )
    val welcomeBackAnswered: StateFlow<Int?> = _welcomeBackAnswered.asStateFlow()

    fun setWelcomeBackAnswered(epochDay: Int) {
        prefs.putInt(KEY_WELCOME_BACK_ANSWERED, epochDay)
        _welcomeBackAnswered.value = epochDay
    }

    /** The epoch day on which the person chose "Short lesson" (UX26-D): the lesson of that day skips "Recent"; null when never chosen. */
    private val _shortLessonDay = MutableStateFlow(
        if (prefs.contains(KEY_SHORT_LESSON_DAY)) prefs.getInt(KEY_SHORT_LESSON_DAY, 0) else null,
    )
    val shortLessonDay: StateFlow<Int?> = _shortLessonDay.asStateFlow()

    /** [epochDay] turns the short lesson on for that day; null turns it off ("Full lesson"). Not in the backup file. */
    fun setShortLessonDay(epochDay: Int?) {
        if (epochDay == null) prefs.remove(KEY_SHORT_LESSON_DAY) else prefs.putInt(KEY_SHORT_LESSON_DAY, epochDay)
        _shortLessonDay.value = epochDay
    }

    /** The person's correction of the Hijri date, -2..2 days (task S). Not in the backup file: it belongs to the country and the moon sighting. */
    private val _hijriOffset = MutableStateFlow(prefs.getInt(KEY_HIJRI_OFFSET, 0).coerceIn(HIJRI_OFFSET_RANGE))
    val hijriOffset: StateFlow<Int> = _hijriOffset.asStateFlow()

    fun setHijriOffset(value: Int) {
        val previous = _hijriOffset.value
        val clamped = value.coerceIn(HIJRI_OFFSET_RANGE)
        prefs.putInt(KEY_HIJRI_OFFSET, clamped)
        _hijriOffset.value = clamped
        SettingTelemetry.logIfChanged(AnalyticsValues.SETTING_KEY_HIJRI_OFFSET, previous, clamped) { it.toString() }
    }

    /**
     * The size of the text of the whole app (UX26): 0 is "as in the system", 1..[UI_TEXT_STEP_MAX] is larger (Android multiplies the font
     * scale by [UI_TEXT_SCALES]`[step]`; iOS adds the step to the Dynamic Type size). The same on both platforms; clamped.
     */
    private val _uiTextStep = MutableStateFlow(prefs.getInt(KEY_UI_TEXT_STEP, 0).coerceIn(0, UI_TEXT_STEP_MAX))
    val uiTextStep: StateFlow<Int> = _uiTextStep.asStateFlow()

    fun setUiTextStep(value: Int) {
        val previous = _uiTextStep.value
        val clamped = value.coerceIn(0, UI_TEXT_STEP_MAX)
        prefs.putInt(KEY_UI_TEXT_STEP, clamped)
        _uiTextStep.value = clamped
        SettingTelemetry.logIfChanged(AnalyticsValues.SETTING_KEY_UI_TEXT_STEP, previous, clamped) { it.toString() }
    }

    /**
     * The ids ([tj.app.quran_todo.ui.features.FeatureId.key]) of the features whose "How it works" intro the person has seen or
     * closed. Stored as one comma list; not in the backup file (a hint belongs to the device).
     */
    private val _featureIntrosSeen = MutableStateFlow(decodeKeys(prefs.getString(KEY_FEATURE_INTROS, null)))
    val featureIntrosSeen: StateFlow<Set<String>> = _featureIntrosSeen.asStateFlow()

    fun isFeatureIntroSeen(id: String): Boolean = id in _featureIntrosSeen.value

    fun markFeatureIntroSeen(id: String) {
        if (id.isBlank() || ',' in id || id in _featureIntrosSeen.value) return
        val next = LinkedHashSet(_featureIntrosSeen.value).apply { add(id) }
        prefs.putString(KEY_FEATURE_INTROS, next.joinToString(","))
        _featureIntrosSeen.value = next
    }

    /** The day (epoch day) of the last use of the free daily voice check, and how many were used that day (see `VoiceAllowance`). */
    internal var voiceCheckDay: Long
        get() = prefs.getLong(KEY_VOICE_CHECK_DAY, -1L)
        set(value) = prefs.putLong(KEY_VOICE_CHECK_DAY, value)

    internal var voiceCheckCount: Int
        get() = prefs.getInt(KEY_VOICE_CHECK_COUNT, 0).coerceAtLeast(0)
        set(value) = prefs.putInt(KEY_VOICE_CHECK_COUNT, value.coerceAtLeast(0))

    internal companion object {
        const val PREFS_NAME = "quran_hifz_ui_prefs"
        const val KEY_THEME_FOLLOWS_SYSTEM = "theme_follows_system"
        const val KEY_HAPTICS = "haptics_enabled"
        const val KEY_REDUCE_MOTION = "reduce_motion"
        const val KEY_READER_LAYOUT = "reader_layout"
        const val KEY_READER_VIEW = "reader_view"
        const val KEY_LAST_READ_SURFACE = "last_read_surface"
        const val KEY_READ_TRANSLATION_AFTER = "read_translation_after"
        const val KEY_SCROLL_HINT_DONE = "scroll_hint_done"
        const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
        const val KEY_MUSHAF_FOCUS = "mushaf_focus"
        const val KEY_MUSHAF_ZOOM_ON = "mushaf_zoom_on"
        const val KEY_MUSHAF_EDITION = "mushaf_edition"
        const val KEY_MUSHAF_COMPACT = "mushaf_compact"
        const val KEY_MUSHAF_FULL_WIDTH = "mushaf_full_width"
        const val KEY_MUSHAF_PICKER_SEEN = "mushaf_font_picker_seen"
        const val KEY_MUSHAF_MODE_LANDSCAPE = "mushaf_mode_landscape"
        const val KEY_MUSHAF_MODE_PORTRAIT = "mushaf_mode_portrait"

        /** The chosen [MushafEdition] in [store] (the file of these preferences): for the page store, which has no [UiPrefs]. */
        fun mushafEditionOf(store: KeyValueStore): MushafEdition = MushafEdition.of(store.getString(KEY_MUSHAF_EDITION, null))
            .also(MushafPages::usePrint)
        const val KEY_HIGHLIGHT_WORDS = "highlight_words"
        const val KEY_FEED_INDEX = "feed_index"
        const val KEY_FEED_SHOW_ARABIC = "feed_show_arabic"
        const val KEY_TRANSLATION_TEXT_SIZE = "translation_text_size"
        const val DEFAULT_TRANSLATION_TEXT_SIZE = ReadingSizes.TRANSLATION_DEFAULT
        const val MIN_TRANSLATION_TEXT_SIZE = ReadingSizes.TRANSLATION_MIN
        const val MAX_TRANSLATION_TEXT_SIZE = ReadingSizes.TRANSLATION_MAX
        const val KEY_UI_TEXT_STEP = "ui_text_step"
        const val KEY_FEATURE_INTROS = "feature_intros_seen"
        const val KEY_VOICE_CHECK_DAY = "voice_check_day"
        const val KEY_VOICE_CHECK_COUNT = "voice_check_count"
        const val KEY_TAJWEED = "tajweed"
        const val KEY_TRANSLATION_OFFER_ANSWERED = "translation_offer_answered"
        const val KEY_WORD_MEANINGS = "word_meanings"
        const val KEY_SIMILAR_MARKS = "similar_marks"
        const val KEY_SIMILAR_MARKS_MODE = "similar_marks_mode"
        const val KEY_SIMILAR_COLOR_EASY_ONLY = "similar_color_easy_only"
        const val KEY_TAFSIR_SOURCE = "tafsir_source"
        const val KEY_RECENT_SURAHS = "recent_surahs"
        const val KEY_PINNED_SURAHS = "pinned_surahs"
        const val KEY_LAST_READ_SURAH = "last_read_surah"
        const val KEY_LAST_READ_AYAH = "last_read_ayah_in_surah"
        const val KEY_ONBOARDING_GOALS = "onboarding_goals"
        const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
        const val KEY_ONBOARDING_V2_STARTED = "onboarding_v2_started"
        const val KEY_WHATS_NEW_SHOWN = "whats_new_shown"
        const val KEY_UPDATE_WELCOME_SHOWN = "update_welcome_v3_shown"
        const val KEY_HIFZ_HINT_MODE = "hifz_hint_mode"
        const val KEY_ANALYTICS_ENABLED = "analytics_enabled"
        const val KEY_RECITER = "reciter"
        const val KEY_LESSON_AYAH_REPEATS = "lesson_ayah_repeats"
        const val KEY_LESSON_READ_REPEATS = "lesson_read_repeats"
        const val KEY_LESSON_CARD_PROGRESS = "lesson_card_progress"
        const val KEY_LESSON_PASSAGE_REPEATS = "lesson_passage_repeats"
        const val KEY_LESSON_ECHO = "lesson_echo"
        const val KEY_LESSON_TRANSLATION = "lesson_translation"
        const val KEY_LISTEN_ECHO = "listen_echo"
        const val KEY_LAST_EXPORT_AT = "last_export_at"
        const val KEY_REMINDER_ENABLED = "reminder_enabled"
        /** The lesson reminder, the ayah notifications and the seasonal ones are on until the person turns them off. */
        const val DEFAULT_REMINDER_ENABLED = true
        const val KEY_REMINDER_MINUTE = "reminder_minute_of_day"
        const val KEY_REMINDER_ASKED = "reminder_asked"
        const val KEY_REMINDER_DAYS = "reminder_days"
        const val KEY_LESSON_DURATIONS = "lesson_durations_s"
        const val KEY_LESSON_CLOCK_DAY = "lesson_clock_day"
        const val KEY_LESSON_CLOCK_MS = "lesson_clock_ms"
        const val KEY_WELCOME_BACK_ANSWERED = "welcome_back_answered_day"
        const val KEY_SHORT_LESSON_DAY = "short_lesson_day"
        const val KEY_HIJRI_OFFSET = "hijri_offset"
    }
}

/**
 * The onboarding v2 flags. [completed]: the person went through the onboarding (or was recognised as an existing user).
 * [v2Started]: the onboarding v2 screen was shown at least once on this install. [whatsNewShown]: the "What's new" sheet was shown.
 */
data class OnboardingFlags(
    val completed: Boolean,
    val v2Started: Boolean,
    val whatsNewShown: Boolean,
    /** The welcome for people who updated (phase 5, A) was shown or closed (`update_welcome_v3_shown`). */
    val updateWelcomeShown: Boolean = false,
)

/** The foreground time counted for the lesson of [day] (an epoch day), in milliseconds. */
data class LessonClock(val day: Int, val accumulatedMs: Long)

/** The reminder settings as stored: on or off, and the time as minutes after midnight. */
data class ReminderPrefs(val enabled: Boolean, val minuteOfDay: Int, val days: Int = ALL_REMINDER_DAYS)

/** Allowed values of [UiPrefs.reminderMinuteOfDay] and its default, 20:00. */
val REMINDER_MINUTE_RANGE = 0..1439
const val DEFAULT_REMINDER_MINUTE_OF_DAY = 20 * 60

/** All seven days of [UiPrefs.reminderDays]. */
const val ALL_REMINDER_DAYS = 127

/** Monday is 0 and Sunday 6 for [epochDay] (day 0 is Thursday, 1 January 1970). */
fun weekdayIndexOf(epochDay: Int): Int = ((epochDay + 3) % 7 + 7) % 7

/** True when the reminder mask [days] includes the weekday of [epochDay]. */
fun reminderDayOn(days: Int, epochDay: Int): Boolean = days and (1 shl weekdayIndexOf(epochDay)) != 0


/** Allowed values of [UiPrefs.hijriOffset]. */
val HIJRI_OFFSET_RANGE = -2..2

/** Allowed values of [UiPrefs.lessonAyahRepeats] and [UiPrefs.lessonPassageRepeats], and their defaults. */
val LESSON_AYAH_REPEATS_RANGE = 1..5
val LESSON_PASSAGE_REPEATS_RANGE = 1..4
const val DEFAULT_LESSON_AYAH_REPEATS = 3
const val DEFAULT_LESSON_PASSAGE_REPEATS = 2

const val MAX_RECENT_SURAHS = 8

/** Moves [surah] to the front, drops duplicates and keeps at most [limit] entries. */
fun List<Int>.withRecent(surah: Int, limit: Int = MAX_RECENT_SURAHS): List<Int> =
    (listOf(surah) + filterNot { it == surah }).take(limit)

/** Adds [surah] (appended, so pins keep the order they were made in) or removes it when present. */
fun Set<Int>.toggled(surah: Int): Set<Int> =
    if (surah in this) this - surah else LinkedHashSet(this).apply { add(surah) }

/** The scale of the text of the app for [UiPrefs.uiTextStep] 0..5 on Android: the font scale of the system is multiplied by it. */
val UI_TEXT_SCALES: List<Float> = listOf(1.0f, 1.15f, 1.3f, 1.5f, 1.75f, 2.0f)

/** The biggest [UiPrefs.uiTextStep]. */
val UI_TEXT_STEP_MAX: Int = UI_TEXT_SCALES.size - 1

/**
 * The font scale Android uses: the system scale times the app's step, but never above 2.0 or the system scale itself when that
 * is larger (research UX26: 200% in the system plus step 5 would be 4x and break the layouts). Step 0 keeps the system scale.
 */
fun combinedFontScale(systemScale: Float, step: Int): Float {
    val wanted = systemScale * UI_TEXT_SCALES[step.coerceIn(0, UI_TEXT_STEP_MAX)]
    return minOf(wanted, maxOf(systemScale, MAX_COMBINED_FONT_SCALE))
}

/** The cap of [combinedFontScale]. */
const val MAX_COMBINED_FONT_SCALE: Float = 2.0f

private fun decodeKeys(raw: String?): Set<String> =
    raw?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }?.toCollection(LinkedHashSet()) ?: emptySet()

private fun encodeInts(values: Collection<Int>): String = values.joinToString(",")

private fun decodeInts(raw: String?): List<Int> =
    raw?.split(',')?.mapNotNull { it.trim().toIntOrNull() } ?: emptyList()

/** The word of the view in the telemetry (`reader_view_set{view}`); it does not change when the enum is renamed. */
val ReaderView.analyticsName: String
    get() = when (this) {
        ReaderView.ARABIC_TRANSLATION -> AnalyticsValues.VIEW_ARABIC_TRANSLATION
        ReaderView.TRANSLATION -> AnalyticsValues.VIEW_TRANSLATION
        ReaderView.ARABIC -> AnalyticsValues.VIEW_ARABIC
        ReaderView.PAGES -> AnalyticsValues.VIEW_PAGES
    }
