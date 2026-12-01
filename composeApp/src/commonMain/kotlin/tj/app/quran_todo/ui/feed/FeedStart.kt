package tj.app.quran_todo.ui.feed

/**
 * The page the feed opens on, known before the first frame (as on iOS): the ayah of a link, or the one place of reading, or the
 * first page. A pure function so the pager can start there and never has to slide or flash a neighbour ayah.
 */
object FeedStart {
    fun page(linkSurah: Int?, linkAyah: Int?, savedFeedIndex: Int?): Int {
        if (linkSurah != null && linkSurah > 0) {
            return ScrollPages.pageOfIndex(FeedMath.indexOf(linkSurah, (linkAyah ?: 1).coerceAtLeast(1)))
        }
        if (savedFeedIndex != null) return ScrollPages.pageOfIndex(FeedMath.clamp(savedFeedIndex))
        return 0
    }
}
