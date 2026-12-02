package tj.app.quran_todo.common.analytics

import kotlin.math.roundToInt
import kotlin.time.TimeSource

/**
 * The telemetry of reading and listening (wave C2, docs/redesign/ANALYTICS_SCREENS_PLAN.md 3.5): the one-line loggers the view models
 * and the screens call, and the pure helpers behind them (buckets, the way a number becomes the text of `setting_value`).
 *
 * Only values of closed lists, buckets and small numbers as text go out; never an ayah number, the text of a note or of a search.
 */
object ReadingTelemetry {
    /** A visit shorter than this is not reported: a person who came and went (a mis-tap, a back gesture) is not reading. */
    const val MinVisitSeconds = 3

    /** `duration_bucket` of [seconds] on screen: at most a minute, 5 minutes, 15 minutes, or longer. */
    fun durationBucket(seconds: Long): String = when {
        seconds <= 60 -> AnalyticsValues.DURATION_LE_1M
        seconds <= 300 -> AnalyticsValues.DURATION_LE_5M
        seconds <= 900 -> AnalyticsValues.DURATION_LE_15M
        else -> AnalyticsValues.DURATION_GT_15M
    }

    /** `ayahs_bucket` of [count] distinct ayahs shown. */
    fun ayahsBucket(count: Int): String = when {
        count <= 5 -> AnalyticsValues.AYAHS_LE_5
        count <= 20 -> AnalyticsValues.AYAHS_LE_20
        count <= 50 -> AnalyticsValues.AYAHS_LE_50
        else -> AnalyticsValues.AYAHS_GT_50
    }

    /** A speed as text: `1.25`, `1.5`, `2` (no trailing zeros, at most two decimals). */
    fun speedValue(speed: Float): String {
        val hundredths = (speed * 100f).roundToInt()
        val whole = hundredths / 100
        val fraction = hundredths % 100
        return when {
            fraction == 0 -> whole.toString()
            fraction % 10 == 0 -> "$whole.${fraction / 10}"
            else -> "$whole.${fraction.toString().padStart(2, '0')}"
        }
    }

    /** `repeat_count`: the number of times as text, `forever` for the endless repeat (stored as a negative number). */
    fun repeatCountValue(count: Int): String = if (count < 0) AnalyticsValues.SETTING_FOREVER else count.toString()

    /** `setting_value` of a switch. */
    fun onOff(on: Boolean): String = if (on) AnalyticsValues.ON else AnalyticsValues.OFF

    /** `setting_value` of the echo: `off`, or the number of rounds (1..3). */
    fun echoValue(repeats: Int): String = if (repeats <= 0) AnalyticsValues.OFF else repeats.toString()

    /** `setting_value` of the sleep timer: `off`, `end_of_surah` or the minutes as text. */
    fun sleepValue(minutes: Int?, endOfSurah: Boolean): String = when {
        endOfSurah -> AnalyticsValues.SETTING_END_OF_SURAH
        minutes != null && minutes > 0 -> minutes.toString()
        else -> AnalyticsValues.OFF
    }

    /**
     * What the person asked for in the sheet "Go to": another surah from its start is `surah`, an ayah of a surah (any other number, or
     * a reference like 2:255) is `ayah`. The sheet only offers a surah and an ayah; `juz` and `page` are for the entrances that have them.
     */
    fun gotoKind(currentSurah: Int, targetSurah: Int, targetAyah: Int): String =
        if (targetSurah != currentSurah && targetAyah == 1) AnalyticsValues.GOTO_SURAH else AnalyticsValues.GOTO_AYAH

    // -- Loggers: one line at the place where the person acted ---------------------------------------------------

    /** An action of the ayah sheet. [action] is an `AnalyticsValues.AYAH_*`, [from] is `PLACE_READER` or `PLACE_MUSHAF`. */
    fun logAyahAction(action: String, from: String) {
        AppTelemetry.logEvent(
            AnalyticsEvents.AYAH_ACTION,
            mapOf(AnalyticsParams.ACTION to action, AnalyticsParams.FROM to from),
        )
    }

    /** The sheet "Go to" took the person somewhere ([kind]: `AnalyticsValues.GOTO_*`). */
    fun logGoto(kind: String) {
        AppTelemetry.logEvent(AnalyticsEvents.READER_GOTO, mapOf(AnalyticsParams.KIND to kind))
    }

    /** The person started listening. [source] is `PLACE_READER`, `PLACE_MUSHAF` or an `AUDIO_SOURCE_*`. */
    fun logAudioPlayStarted(source: String) {
        AppTelemetry.logEvent(AnalyticsEvents.AUDIO_PLAY_STARTED, mapOf(AnalyticsParams.SOURCE to source))
    }

    /** The person changed a setting of the player dock ([option]: `AnalyticsValues.OPTION_*`). */
    fun logAudioOption(option: String, settingValue: String) {
        AppTelemetry.logEvent(
            AnalyticsEvents.AUDIO_OPTION_CHANGED,
            mapOf(AnalyticsParams.OPTION to option, AnalyticsParams.SETTING_VALUE to settingValue),
        )
    }

    /** [feature] is a `FEATURE_*` of [AnalyticsValues]. */
    fun logFeature(feature: String) {
        AppTelemetry.logEvent(AnalyticsEvents.FEATURE_USED, mapOf(AnalyticsParams.FEATURE to feature))
    }
}

/**
 * What a visit to the reader or to the mushaf was, for the one `reader_closed` event. A view model owns one, creates it with the
 * screen and calls [finish] once, when it is cleared (the person left: back, or another screen replaced this one; a rotation or a tab
 * change inside the screen does not clear the view model, so it never ends a visit).
 *
 * Time counts only while the screen is in the foreground ([onForeground] / [onBackground], wired to the lifecycle of the back stack
 * entry): a reader under another screen, or an app in the background, does not run the clock. The ayahs are counted once each however
 * often they come back on screen ([markAyah], [markAyahs]). The clock is monotonic and injectable for tests.
 */
class ReadingSessionTracker(
    private val readingMode: String,
    private val nowMs: () -> Long = MonotonicClock,
) {
    private var runningSince: Long? = nowMs()
    private var shownMs = 0L
    private var played = false
    private var finished = false
    private val seen = BooleanArray(TotalAyahs + 1)
    private var seenCount = 0

    /** The screen came (back) to the foreground. */
    fun onForeground() {
        if (!finished && runningSince == null) runningSince = nowMs()
    }

    /** The screen went away from the foreground (another screen on top, the app in the background, a rotation). */
    fun onBackground() {
        val since = runningSince ?: return
        shownMs += nowMs() - since
        runningSince = null
    }

    /** The ayah with this number in the whole Quran (1..6236) was on screen. Anything else is ignored. */
    fun markAyah(globalNumber: Int) {
        if (globalNumber !in 1..TotalAyahs || seen[globalNumber]) return
        seen[globalNumber] = true
        seenCount++
    }

    /** The ayahs [first]..[last] (numbers in the whole Quran) were on screen: a page of the mushaf. */
    fun markAyahs(first: Int, last: Int) {
        for (number in first.coerceAtLeast(1)..last.coerceAtMost(TotalAyahs)) markAyah(number)
    }

    /** Audio of this screen sounded during the visit. */
    fun onAudioPlayed() {
        played = true
    }

    /** How many distinct ayahs were on screen so far. */
    val ayahsSeen: Int get() = seenCount

    /** Seconds of foreground time so far. */
    fun shownSeconds(): Long = (shownMs + (runningSince?.let { nowMs() - it } ?: 0L)) / 1000

    /**
     * Closes the visit: the parameters of `reader_closed`, or null when it was already closed or too short to count. Calling it again
     * returns null, so a second path to the same exit cannot send a second event.
     */
    fun finish(): Map<String, String>? {
        if (finished) return null
        onBackground()
        finished = true
        val seconds = shownMs / 1000
        if (seconds < ReadingTelemetry.MinVisitSeconds) return null
        return buildMap {
            put(AnalyticsParams.READING_MODE, readingMode)
            put(AnalyticsParams.DURATION_BUCKET, ReadingTelemetry.durationBucket(seconds))
            // A visit that never marked an ayah (a screen that could not tell) leaves the parameter out instead of saying "none".
            if (seenCount > 0) put(AnalyticsParams.AYAHS_BUCKET, ReadingTelemetry.ayahsBucket(seenCount))
            put(AnalyticsParams.PLAYED_AUDIO, if (played) AnalyticsValues.YES else AnalyticsValues.NO)
            put(AnalyticsParams.DURATION_SEC, seconds.toString())
            topSurahs(1).firstOrNull()?.let { put(AnalyticsParams.SURAH, it.first.toString()) }
        }
    }

    /** The surahs whose ayahs were on screen, most ayahs first: (surah 1..114, distinct ayahs seen). */
    fun topSurahs(limit: Int = MaxSurahEvents): List<Pair<Int, Int>> {
        val counts = IntArray(115)
        for (number in 1..TotalAyahs) if (seen[number]) counts[surahOfGlobal(number)]++
        return (1..114).filter { counts[it] > 0 }.sortedByDescending { counts[it] }.take(limit).map { it to counts[it] }
    }

    /** Closes the visit and sends `reader_closed` when it counts. */
    fun finishAndLog() {
        val params = finish() ?: return
        AppTelemetry.logEvent(AnalyticsEvents.READER_CLOSED, params)
        // One `surah_read` per surah of the visit, so "which surah is read most" is a plain count in GA4.
        for ((surah, ayahs) in topSurahs()) {
            AppTelemetry.logEvent(
                AnalyticsEvents.SURAH_READ,
                mapOf(
                    AnalyticsParams.SURAH to surah.toString(),
                    AnalyticsParams.COUNT to ayahs.toString(),
                    AnalyticsParams.READING_MODE to readingMode,
                ),
            )
        }
    }

    companion object {
        /** The ayahs of the Quran. */
        const val TotalAyahs = 6236

        /** At most this many `surah_read` events per visit (a long scroll through the mushaf). */
        const val MaxSurahEvents = 10

        /** The surah (1..114) of an ayah numbered in the whole Quran (1..6236). */
        fun surahOfGlobal(globalNumber: Int): Int {
            var surah = 1
            while (surah < 114 && tj.app.quran_todo.data.bundled.QuranFacts.firstAyahNumber(surah + 1) <= globalNumber) surah++
            return surah
        }
    }
}

private val clockOrigin = TimeSource.Monotonic.markNow()

/** Milliseconds on a monotonic clock (unaffected by the wall clock being set). */
internal val MonotonicClock: () -> Long = { clockOrigin.elapsedNow().inWholeMilliseconds }
