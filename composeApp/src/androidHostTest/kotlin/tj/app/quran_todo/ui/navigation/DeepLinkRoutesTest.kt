package tj.app.quran_todo.ui.navigation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import tj.app.quran_todo.ui.state.LastReadPosition
import tj.app.quran_todo.ui.state.ReaderLayout
import tj.app.quran_todo.ui.today.TabConfig
import tj.app.quran_todo.ui.today.TabId

/** What a `quranhifz://` link opens on Android: `adb shell am start -a android.intent.action.VIEW -d "quranhifz://reader/2/255"` and the rest. */
class DeepLinkRoutesTest {
    private fun route(url: String, layout: ReaderLayout = ReaderLayout.LIST) =
        DeepLinkRoutes.of(DeepLink.parse(url)!!, layout, lastRead = null)

    @Test
    fun theReaderOpensOnTheQuranTabAtTheAyah() {
        val route = route("quranhifz://reader/2/255")
        assertEquals(TabId.QURAN, route.tab)
        assertEquals(listOf<Dest>(Dest.Reader(surah = 2, ayah = 255, origin = DeepLinkRoutes.ReaderOrigin)), route.stack)
    }

    @Test
    fun theReaderFollowsTheChosenReadingMode() {
        val stack = route("quranhifz://reader/2/255", ReaderLayout.MUSHAF).stack
        assertTrue(stack.single() is Dest.Mushaf, "pages when the person reads in pages")
    }

    @Test
    fun theTranslationMarkKeepsTheTextReaderEvenWhenThePersonReadsInPages() {
        val stack = route("quranhifz://reader/94/5?view=translation", ReaderLayout.MUSHAF).stack
        assertEquals(
            listOf<Dest>(Dest.Reader(surah = 94, ayah = 5, origin = DeepLinkRoutes.ReaderOrigin, withTranslation = true)),
            stack,
        )
        assertTrue(route("quranhifz://reader/94/5", ReaderLayout.MUSHAF).stack.single() is Dest.Mushaf)
    }

    @Test
    fun settingsTabsAndTheirChildren() {
        assertEquals(DeepLinkRoute(TabId.SETTINGS, emptyList()), route("quranhifz://settings"))
        assertEquals(DeepLinkRoute(TabId.SETTINGS, listOf(Dest.TextSize)), route("quranhifz://settings/text"))
        assertEquals(DeepLinkRoute(TabId.SETTINGS, listOf(Dest.SettingsPage(SettingsPageId.Features))), route("quranhifz://features"))
        assertEquals(DeepLinkRoute(TabId.SETTINGS, listOf(Dest.Downloads)), route("quranhifz://downloads"))
        assertEquals(DeepLinkRoute(TabId.SETTINGS, listOf(Dest.SettingsPage(SettingsPageId.About))), route("quranhifz://about"))
        assertEquals(DeepLinkRoute(TabId.SETTINGS, listOf(Dest.Sources)), route("quranhifz://sources"))
        assertEquals(DeepLinkRoute(TabId.SETTINGS, listOf(Dest.Notes)), route("quranhifz://notes"))
    }

    @Test
    fun theLessonOpensOverTheHomeTab() {
        assertEquals(DeepLinkRoute(TabId.TODAY, listOf(Dest.Lesson)), route("quranhifz://lesson"))
    }

    @Test
    fun lessonWorldScreensOpenOverTheHomeTab() {
        assertEquals(DeepLinkRoute(TabId.TODAY, listOf(Dest.Plan)), route("quranhifz://plan"))
        assertEquals(DeepLinkRoute(TabId.TODAY, listOf(Dest.Quiz)), route("quranhifz://quiz"))
        assertEquals(DeepLinkRoute(TabId.TODAY, listOf(Dest.Khatm())), route("quranhifz://khatm"))
        assertEquals(DeepLinkRoute(TabId.TODAY, listOf(Dest.Ramadan)), route("quranhifz://season"))
        assertEquals(DeepLinkRoute(TabId.TODAY, listOf(Dest.Progress)), route("quranhifz://analytics"))
        assertEquals(DeepLinkRoute(TabId.TODAY, emptyList()), route("quranhifz://today"))
        assertEquals(DeepLinkRoute(TabId.TODAY, listOf(Dest.Memorize)), route("quranhifz://memorize"))
        assertEquals(DeepLinkRoute(TabId.TODAY, listOf(Dest.MySurahs)), route("quranhifz://memorize/surahs"))
    }

    @Test
    fun ramadanScreensHaveTheHubUnderThem() {
        assertEquals(listOf<Dest>(Dest.Ramadan), route("quranhifz://ramadan").stack)
        assertEquals(listOf(Dest.Ramadan, Dest.RamadanNights), route("quranhifz://ramadan/nights").stack)
        assertEquals(listOf(Dest.Ramadan, Dest.KhatmByPrayers), route("quranhifz://ramadan/prayers").stack)
        assertEquals(listOf(Dest.Ramadan, Dest.RamadanSummary), route("quranhifz://ramadan/summary").stack)
        assertEquals(TabId.TODAY, route("quranhifz://ramadan/nights").tab)
    }

    @Test
    fun progressScreensAreOverTheHomeTab() {
        assertEquals(DeepLinkRoute(TabId.TODAY, listOf(Dest.Progress)), route("quranhifz://progress"))
        assertEquals(DeepLinkRoute(TabId.TODAY, listOf(Dest.Progress, Dest.HardDrill)), route("quranhifz://drill"))
        assertEquals(DeepLinkRoute(TabId.TODAY, listOf(Dest.Progress)), route("quranhifz://analytics"))
    }

    @Test
    fun goalsOpenOverTheSettingsTab() {
        assertEquals(DeepLinkRoute(TabId.SETTINGS, listOf(Dest.MyGoals)), route("quranhifz://settings/goals"))
    }

    @Test
    fun theHomeTabIsTheQuranWhenTodayIsHidden() {
        val hidden = TabConfig(todayVisible = false)
        assertEquals(TabId.QURAN, hidden.resolve(route("quranhifz://memorize").tab))
        assertEquals(TabId.TODAY, TabConfig().resolve(route("quranhifz://memorize").tab))
        assertEquals(TabId.QURAN, TabConfig(todayFirst = false).launchTab())
    }

    @Test
    fun feedMushafAndTafsirCarryTheirPlace() {
        assertEquals(listOf<Dest>(Dest.Feed()), route("quranhifz://feed").stack)
        assertEquals(listOf<Dest>(Dest.Feed(surah = 2, ayah = 255)), route("quranhifz://feed/2/255").stack)
        assertEquals(listOf<Dest>(Dest.Mushaf(page = 50)), route("quranhifz://mushaf/50").stack)
        assertEquals(listOf<Dest>(Dest.Tafsir(surah = 2, ayah = 255)), route("quranhifz://tafsir/2/255").stack)
    }

    @Test
    fun scrollLinksOpenTheFeedLikeTheOldFeedLinks() {
        assertEquals(listOf<Dest>(Dest.Feed()), route("quranhifz://scroll").stack)
        assertEquals(listOf<Dest>(Dest.Feed(surah = 2)), route("quranhifz://scroll/2").stack)
        assertEquals(listOf<Dest>(Dest.Feed(surah = 2, ayah = 255)), route("quranhifz://scroll/2/255").stack)
        assertEquals(route("quranhifz://feed/2/255"), route("quranhifz://scroll/2/255"))
        assertEquals(TabId.QURAN, route("quranhifz://scroll/2/255").tab)
    }

    @Test
    fun bookmarksOpenTheListOverTheQuranTab() {
        assertEquals(DeepLinkRoute(TabId.QURAN, listOf(Dest.Bookmarks)), route("quranhifz://bookmarks"))
    }

    @Test
    fun tarawihOpensItsScreen() {
        assertEquals(DeepLinkRoute(TabId.TODAY, listOf(Dest.Tarawih)), route("quranhifz://tarawih"))
    }

    @Test
    fun wallpaperOpensItsScreenOnTheAyah() {
        assertEquals(DeepLinkRoute(TabId.QURAN, listOf(Dest.Wallpaper(94, 5))), route("quranhifz://wallpaper/94/5"))
        assertEquals(DeepLinkRoute(TabId.QURAN, listOf(Dest.Wallpaper(94, 1))), route("quranhifz://wallpaper/94"))
        // A bare link opens the screen on the place where the person stopped reading, else on the first ayah.
        val bare = DeepLink.parse("quranhifz://wallpaper")!!
        assertEquals(listOf<Dest>(Dest.Wallpaper(1, 1)), DeepLinkRoutes.of(bare, ReaderLayout.LIST, null).stack)
        val stopped = LastReadPosition(surah = 18, ayahInSurah = 10, legacyGlobalAyah = null)
        assertEquals(listOf<Dest>(Dest.Wallpaper(18, 10)), DeepLinkRoutes.of(bare, ReaderLayout.LIST, stopped).stack)
    }

    @Test
    fun kindsWithoutAnAndroidScreenGoToTheClosestTabRoot() {
        assertEquals(DeepLinkRoute(TabId.QURAN, emptyList()), route("quranhifz://quran"))
    }

    @Test
    fun followingTheReadingAndListeningOpenTheReaderOfTheSurah() {
        assertEquals(listOf<Dest>(Dest.Reader(surah = 67, ayah = 1, origin = DeepLinkRoutes.ReaderOrigin)), route("quranhifz://follow/67/1").stack)
        assertEquals(listOf<Dest>(Dest.Reader(surah = 94, ayah = null, origin = DeepLinkRoutes.ReaderOrigin)), route("quranhifz://listen/94").stack)
        // a bare `listen` continues where the person stopped reading
        val stopped = LastReadPosition(surah = 18, ayahInSurah = 10, legacyGlobalAyah = null)
        assertEquals(
            listOf<Dest>(Dest.Reader(surah = 18, ayah = null, origin = DeepLinkRoutes.ReaderOrigin)),
            DeepLinkRoutes.of(DeepLink.parse("quranhifz://listen")!!, ReaderLayout.LIST, stopped).stack,
        )
    }

    @Test
    fun everyKindHasARouteAndItsTabIsTheOneOfTheTarget() {
        DeepLinkKind.entries.forEach { kind ->
            val target = when (kind) {
                DeepLinkKind.READER, DeepLinkKind.FOLLOW, DeepLinkKind.FEED, DeepLinkKind.WALLPAPER, DeepLinkKind.LISTEN, DeepLinkKind.TAFSIR ->
                    DeepLinkTarget(kind, surah = 18, ayah = 10)
                DeepLinkKind.MUSHAF -> DeepLinkTarget(kind, page = 293)
                else -> DeepLinkTarget(kind)
            }
            val route = DeepLinkRoutes.of(target, ReaderLayout.LIST, null)
            assertEquals(target.home, route.tab, kind.name)
        }
    }
}
