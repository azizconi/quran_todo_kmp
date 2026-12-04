package tj.app.quran_todo.banners

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import tj.app.quran_todo.ui.platform.KeyValueStore

/** The features a banner can promote, and the keys `audience.notUsed` of `banners.json` names them by. */
object FeatureKeys {
    const val MEMORY_MODE = "memory_mode"
    const val TARAWIH = "tarawih"
    const val WALLPAPER = "wallpaper"
    const val KHATM = "khatm"
    const val DRILL = "drill"
    const val QUIZ = "quiz"
    const val TAFSIR = "tafsir"
    const val LISTEN = "listen"
    const val RAMADAN = "ramadan"
    const val LESSON = "lesson"
    const val PLAN = "plan"
    const val REPORT = "report"
    const val TAJWEED = "tajweed"
    const val FEED = "feed"
    const val MUSHAF = "mushaf"
    const val AYAH_NOTIFICATIONS = "ayah_notifications"
    const val WIDGETS = "widgets"
}

/**
 * The features this person has opened at least once ([FeatureKeys]); the screens mark themselves on open. Kept for good on the
 * device, never sent anywhere: only [BannerRules] reads it, so that nobody is told about a feature they already use.
 */
class FeaturesSeen(private val store: KeyValueStore) {
    private val _seen = MutableStateFlow(read())

    val seen: StateFlow<Set<String>> = _seen.asStateFlow()

    fun all(): Set<String> = _seen.value

    fun mark(key: String) {
        val now = all()
        if (key.isBlank() || key in now) return
        val next = now + key
        _seen.value = next
        store.putString(KEY, next.sorted().joinToString(","))
    }

    private fun read(): Set<String> =
        store.getString(KEY, null).orEmpty().split(',').filter { it.isNotBlank() }.toSet()

    companion object {
        const val KEY = "features_seen_v1"
    }
}

/**
 * Marks [FeaturesSeen] from the analytics the app already sends: a screen of a feature, or the event that means it was used. Both
 * platforms call it from `AppTelemetry.logScreen` / `logEvent`, so no screen needs its own call. Until [attach] (app start) it does nothing.
 */
object FeatureMarks {
    private var seen: FeaturesSeen? = null

    fun attach(features: FeaturesSeen) {
        seen = features
    }

    private val screens = mapOf(
        "tarawih" to FeatureKeys.TARAWIH,
        "wallpaper" to FeatureKeys.WALLPAPER,
        "khatm" to FeatureKeys.KHATM,
        "khatm_by_prayers" to FeatureKeys.KHATM,
        "hard_drill" to FeatureKeys.DRILL,
        "quiz" to FeatureKeys.QUIZ,
        "tafsir" to FeatureKeys.TAFSIR,
        "ramadan" to FeatureKeys.RAMADAN,
        "ramadan_nights" to FeatureKeys.RAMADAN,
        "ramadan_summary" to FeatureKeys.RAMADAN,
        "plan" to FeatureKeys.PLAN,
        "feed" to FeatureKeys.FEED,
        "mushaf" to FeatureKeys.MUSHAF,
    )

    private val events = mapOf(
        "memory_saved" to FeatureKeys.MEMORY_MODE,
        "audio_play_started" to FeatureKeys.LISTEN,
        "lesson_completed" to FeatureKeys.LESSON,
        "plan_saved" to FeatureKeys.PLAN,
        "report_shared" to FeatureKeys.REPORT,
        "tajweed_open" to FeatureKeys.TAJWEED,
        "ayah_notif_enabled" to FeatureKeys.AYAH_NOTIFICATIONS,
        "widget_opened" to FeatureKeys.WIDGETS,
        "quiz_completed" to FeatureKeys.QUIZ,
        "drill_completed" to FeatureKeys.DRILL,
    )

    fun screen(name: String) {
        val features = seen ?: return
        screens[name]?.let(features::mark)
    }

    fun event(name: String) {
        val features = seen ?: return
        events[name]?.let(features::mark)
    }
}
