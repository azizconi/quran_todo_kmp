package tj.app.quran_todo.ui.mushaf.data

import tj.app.quran_todo.common.mushaf.MushafEdition
import tj.app.quran_todo.common.mushaf.MushafPage
import tj.app.quran_todo.ui.downloads.PinnedPages

/**
 * A page that can be drawn: its layout and the path of the file of its font (KFGQPC, one font per page), in [edition] (a colour font
 * picks its palette for the theme, [MushafEdition.palette]).
 */
class LoadedPage(val page: MushafPage, val fontPath: String, val edition: MushafEdition = MushafEdition.V1)

/**
 * Where the pages of the mushaf come from: memory, the pinned copy, the cache, the network (see `MushafPageStore`).
 * iOS (S2): the same order with files in Application Support (pinned) and Caches; the Swift side registers the font files with
 * `CTFontManagerRegisterFontsForURL` from [LoadedPage.fontPath].
 */
interface MushafPageProvider : PinnedPages {
    /** The layout and the font of [page] (1..604), or null when neither on the phone nor reachable. [force]: retry after a failure. */
    suspend fun load(page: Int, force: Boolean = false): LoadedPage?

    /**
     * Page 1 (Al-Fatihah) with its font in [edition], whatever edition is chosen: the sample of the font picker. Null when it cannot be had
     * (offline, not downloaded yet). The files go to the cache like any page.
     */
    suspend fun sample(edition: MushafEdition): LoadedPage? = null

    /** Fetches pages that are not on the device yet, one after the other (a quiet look ahead). */
    suspend fun prefetch(pages: Collection<Int>)
}
