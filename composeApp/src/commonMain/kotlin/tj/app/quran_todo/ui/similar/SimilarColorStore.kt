package tj.app.quran_todo.ui.similar

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import tj.app.quran_todo.common.analytics.AnalyticsEvents
import tj.app.quran_todo.common.analytics.AnalyticsParams
import tj.app.quran_todo.common.analytics.AnalyticsValues
import tj.app.quran_todo.common.analytics.AppTelemetry
import tj.app.quran_todo.common.mushaf.AyahKey
import tj.app.quran_todo.common.mushaf.MushafPages
import tj.app.quran_todo.common.similar.AyahColor
import tj.app.quran_todo.common.similar.PageColoring
import tj.app.quran_todo.common.similar.SimilarColoring
import tj.app.quran_todo.common.similar.SimilarIndex
import tj.app.quran_todo.common.similar.SimilarMarksMode
import tj.app.quran_todo.ui.state.UiPrefs

/** What was tapped to open the sheet of similar ayahs from the colours (analytics `source` of `similar_color_open`). */
enum class ColorSource(val analyticsValue: String) {
    /** The group badge or the coloured ayah number. */
    Badge(AnalyticsValues.SIMILAR_COLOR_FROM_BADGE),

    /** The row "Similar to 2:144, 2:150" under the ayah. */
    Chip(AnalyticsValues.SIMILAR_COLOR_FROM_CHIP),

    /** A tinted word. */
    Word(AnalyticsValues.SIMILAR_COLOR_FROM_WORD),

    /** The strip of the groups of the page at the bottom of the mushaf. */
    Strip(AnalyticsValues.SIMILAR_COLOR_FROM_STRIP),
}

/**
 * The mode "Color" of the similar ayahs (M5, section 14 of `MUTASHABIHAT_ALGORITHM.md`) for the screens: one Koin single next to
 * [SimilarStore] (declared in `sharedUiModule` for iOS and in the Android `UiModules`; on iOS `IosUi.shared.similarColor`).
 *
 * The logic is `SimilarColoring` (pure); this class adds the setting, the index and a small cache of the pages. Use it from the main thread.
 *  - [mode], [easyOnly]: the settings (change them with `UiPrefs.setSimilarMarksMode` / `setSimilarColorEasyOnly`, or the setters below).
 *  - [coloring] / [coloringFlow]: the colours of a mushaf page, `null` unless the mode is Color and the index is read (draw nothing then).
 *  - [ayahColor]: the colour of one ayah (the reader-list asks per ayah; its page is looked up).
 *  - [openFromColor]: any tap on the colours opens the existing sheet of similar ayahs and logs `similar_color_open`.
 */
class SimilarColorStore(
    private val similar: SimilarStore,
    private val prefs: UiPrefs,
) {
    val mode: StateFlow<SimilarMarksMode> get() = prefs.similarMarksMode
    val easyOnly: StateFlow<Boolean> get() = prefs.similarColorEasyOnly

    fun setMode(mode: SimilarMarksMode) = prefs.setSimilarMarksMode(mode)

    fun setEasyOnly(value: Boolean) = prefs.setSimilarColorEasyOnly(value)

    private class CacheKey(val page: Int, val easyOnly: Boolean, val firstAyahNumber: Int) {
        override fun equals(other: Any?) = other is CacheKey && other.page == page && other.easyOnly == easyOnly && other.firstAyahNumber == firstAyahNumber
        override fun hashCode() = (page * 31 + (if (easyOnly) 1 else 0)) * 31 + firstAyahNumber
    }

    private var cacheIndex: SimilarIndex? = null
    private val cache = LinkedHashMap<CacheKey, PageColoring>()

    /** The colours of mushaf [page], or null while the mode is not Color or the index is not read yet. */
    fun coloring(page: Int): PageColoring? {
        if (mode.value != SimilarMarksMode.Color) return null
        return compute(similar.index.value ?: return null, page, easyOnly.value)
    }

    /**
     * The colours of [page] as a flow: emits again when the mode, the "easy only" switch or the index changes. null: draw nothing.
     * (The index is the same object once read, so only a real change makes a new value.)
     */
    fun coloringFlow(page: Int): Flow<PageColoring?> =
        combine(mode, easyOnly, similar.index) { mode, easy, index ->
            if (mode != SimilarMarksMode.Color || index == null) null else compute(index, page, easy)
        }.distinctUntilChanged { old, new -> old === new }

    /** The colour of [key] (numbered on its own page), or null when it is not coloured or the mode is not Color. */
    fun ayahColor(key: AyahKey): AyahColor? = coloring(MushafPages.pageOf(key.surah, key.ayah))?.get(key)

    /** Opens the sheet of similar ayahs for [key] (the same sheet as the ayah menu) and logs `similar_color_open`. */
    fun openFromColor(key: AyahKey, source: ColorSource) {
        similar.openSheet(key)
        AppTelemetry.logEvent(AnalyticsEvents.SIMILAR_COLOR_OPEN, mapOf(AnalyticsParams.SOURCE to source.analyticsValue))
    }

    private fun compute(index: SimilarIndex, page: Int, easyOnly: Boolean): PageColoring {
        if (cacheIndex !== index) {
            cache.clear()
            cacheIndex = index
        }
        val first = if (MushafPages.isPage(page)) MushafPages.ayahNumbersOf(page).first else 0
        val key = CacheKey(page, easyOnly, first)
        cache.remove(key)?.let { hit ->
            cache[key] = hit // most recently used last
            return hit
        }
        val made = SimilarColoring.page(index, page, easyOnly)
        cache[key] = made
        if (cache.size > CACHE_PAGES) cache.remove(cache.keys.first())
        return made
    }

    private companion object {
        const val CACHE_PAGES = 24
    }
}
