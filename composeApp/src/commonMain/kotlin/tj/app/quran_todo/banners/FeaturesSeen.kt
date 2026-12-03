package tj.app.quran_todo.banners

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
}

/**
 * The features this person has opened at least once ([FeatureKeys]); the screens mark themselves on open. Kept for good on the
 * device, never sent anywhere: only [BannerRules] reads it, so that nobody is told about a feature they already use.
 */
class FeaturesSeen(private val store: KeyValueStore) {
    private var cache: Set<String>? = null

    fun all(): Set<String> = cache ?: read().also { cache = it }

    fun mark(key: String) {
        val now = all()
        if (key.isBlank() || key in now) return
        val next = now + key
        cache = next
        store.putString(KEY, next.sorted().joinToString(","))
    }

    private fun read(): Set<String> =
        store.getString(KEY, null).orEmpty().split(',').filter { it.isNotBlank() }.toSet()

    companion object {
        const val KEY = "features_seen_v1"
    }
}
