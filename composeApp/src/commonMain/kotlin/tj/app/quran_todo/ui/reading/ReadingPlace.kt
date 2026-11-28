package tj.app.quran_todo.ui.reading

import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.ui.feed.FeedMath

/** What the person read with when they stopped: the text of a surah, the pages of the mushaf or the scrolling feed. */
enum class ReadingSurface(val key: String) {
    TEXT("text"), PAGES("pages"), SCROLL("scroll");

    companion object {
        fun fromKey(key: String?): ReadingSurface? = entries.firstOrNull { it.key == key }
    }
}

/** Where the person stopped, whatever they read with. [ayah] is the number inside [surah], always valid. */
data class ReadingPlace(val surah: Int, val ayah: Int, val surface: ReadingSurface) {
    val feedIndex: Int get() = FeedMath.indexOf(surah, ayah)
}

object ReadingPlaces {
    /**
     * First read of the store: `last_read_*` wins; else `feed_index` (SCROLL); else null (the legacy playback stays in
     * `LastReadPosition`). A stored surface that nobody knows reads as TEXT, the way `last_read_*` was written before the surface existed.
     */
    fun migrate(lastSurah: Int?, lastAyah: Int?, lastSurface: String?, feedIndex: Int?): ReadingPlace? {
        if (lastSurah != null && lastAyah != null) {
            return clamp(lastSurah, lastAyah, ReadingSurface.fromKey(lastSurface) ?: ReadingSurface.TEXT)
        }
        if (feedIndex != null) {
            val position = FeedMath.positionOf(feedIndex)
            return ReadingPlace(position.surah, position.ayah, ReadingSurface.SCROLL)
        }
        return null
    }

    /** Clamps a place that does not exist to the nearest one (surah 1..114, ayah 1..count). */
    fun clamp(surah: Int, ayah: Int, surface: ReadingSurface): ReadingPlace {
        val s = surah.coerceIn(1, QuranFacts.SURAH_COUNT)
        return ReadingPlace(s, ayah.coerceIn(1, QuranFacts.ayahCount(s)), surface)
    }
}
