package tj.app.quran_todo.common.analytics

import tj.app.quran_todo.common.mushaf.MushafPages
import tj.app.quran_todo.ui.navigation.Dest
import tj.app.quran_todo.ui.navigation.Origin
import tj.app.quran_todo.ui.navigation.ReaderRouting
import tj.app.quran_todo.ui.state.ReaderLayout
import tj.app.quran_todo.ui.state.analyticsName

/**
 * `surah_opened` for the text reader and the Mushaf (docs/redesign/ANALYTICS_FULL_PLAN.md). Called once per opened screen from the
 * NavHost. The reader knows where it was opened from ([Dest.Reader.origin]); the Mushaf does not, so [routedToMushaf] leaves the
 * source for the page screen that follows.
 */
object SurahOpenLog {
    @Volatile
    private var pendingMushafSource: String? = null

    fun sourceOf(origin: String): String = when (origin) {
        Origin.HERO, Origin.RECENT, Origin.NEXT, Origin.PLAYER -> "continue"
        Origin.LIST, Origin.MAP, "my_surahs" -> "surah_list"
        Origin.TODAY, "day_ayah", "season", "nights" -> "today"
        Origin.SEARCH -> "search"
        "notes" -> "bookmark"
        "plan" -> "plan"
        "link" -> "deep_link"
        "reminder" -> "notification"
        "widget" -> "widget"
        "onboarding" -> "continue"
        Origin.SCROLL, "goto", "mushaf" -> "goto"
        else -> "surah_list"
    }

    /** The source of the next Mushaf page that opens (set when a reader request is routed to the pages). */
    fun routedToMushaf(origin: String) {
        pendingMushafSource = sourceOf(origin)
    }

    /** [tj.app.quran_todo.ui.navigation.ReaderRouting.route] that also remembers the source when the result is a page of the Mushaf. */
    fun route(dest: Dest.Reader, layout: ReaderLayout, lastRead: tj.app.quran_todo.ui.state.LastReadPosition? = null): Dest =
        ReaderRouting.route(dest, layout, lastRead).also { if (it is Dest.Mushaf) routedToMushaf(dest.origin) }

    fun reader(route: Dest.Reader) {
        UiTelemetry.surahOpened(route.surah, sourceOf(route.origin), ReaderLayout.LIST.analyticsName)
    }

    fun mushaf(route: Dest.Mushaf) {
        val source = pendingMushafSource ?: "goto"
        pendingMushafSource = null
        val surah = route.ayahKey?.substringBefore(':')?.toIntOrNull()
            ?: if (MushafPages.isPage(route.page)) MushafPages.firstAyahOf(route.page).surah else return
        UiTelemetry.surahOpened(surah, source, ReaderLayout.MUSHAF.analyticsName)
    }
}
