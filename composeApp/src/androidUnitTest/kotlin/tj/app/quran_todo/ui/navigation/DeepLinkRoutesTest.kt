package tj.app.quran_todo.ui.navigation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import tj.app.quran_todo.ui.state.ReaderLayout

/** What a `quranhifz://` link opens on Android: `adb shell am start -a android.intent.action.VIEW -d "quranhifz://reader/2/255"` and the rest. */
class DeepLinkRoutesTest {
    private fun route(url: String, layout: ReaderLayout = ReaderLayout.LIST) =
        DeepLinkRoutes.of(DeepLink.parse(url)!!, layout, lastRead = null)

    @Test
    fun theReaderOpensOnTheQuranTabAtTheAyah() {
        val route = route("quranhifz://reader/2/255")
        assertEquals(MainTab.Quran, route.tab)
        assertEquals(listOf<Dest>(Dest.Reader(surah = 2, ayah = 255, origin = DeepLinkRoutes.ReaderOrigin)), route.stack)
    }

    @Test
    fun theReaderFollowsTheChosenReadingMode() {
        val stack = route("quranhifz://reader/2/255", ReaderLayout.MUSHAF).stack
        assertTrue(stack.single() is Dest.Mushaf, "pages when the person reads in pages")
    }

    @Test
    fun settingsTabsAndTheirChildren() {
        assertEquals(DeepLinkRoute(MainTab.Settings, emptyList()), route("quranhifz://settings"))
        assertEquals(DeepLinkRoute(MainTab.Settings, listOf(Dest.TextSize)), route("quranhifz://settings/text"))
        assertEquals(DeepLinkRoute(MainTab.Settings, listOf(Dest.Features)), route("quranhifz://features"))
        assertEquals(DeepLinkRoute(MainTab.Settings, listOf(Dest.Downloads)), route("quranhifz://downloads"))
        assertEquals(DeepLinkRoute(MainTab.Settings, listOf(Dest.Privacy)), route("quranhifz://about"))
        assertEquals(DeepLinkRoute(MainTab.Settings, listOf(Dest.Sources)), route("quranhifz://sources"))
        assertEquals(DeepLinkRoute(MainTab.Settings, listOf(Dest.Notes)), route("quranhifz://notes"))
    }

    @Test
    fun theLessonOpensOverTheQuranTab() {
        assertEquals(DeepLinkRoute(MainTab.Quran, listOf(Dest.Lesson)), route("quranhifz://lesson"))
    }

    @Test
    fun theLessonTabScreens() {
        assertEquals(DeepLinkRoute(MainTab.Lesson, listOf(Dest.Plan)), route("quranhifz://plan"))
        assertEquals(DeepLinkRoute(MainTab.Lesson, listOf(Dest.Quiz)), route("quranhifz://quiz"))
        assertEquals(DeepLinkRoute(MainTab.Lesson, listOf(Dest.Khatm())), route("quranhifz://khatm"))
        assertEquals(DeepLinkRoute(MainTab.Lesson, emptyList()), route("quranhifz://season"))
    }

    @Test
    fun ramadanScreensHaveTheHubUnderThem() {
        assertEquals(listOf<Dest>(Dest.Ramadan), route("quranhifz://ramadan").stack)
        assertEquals(listOf(Dest.Ramadan, Dest.RamadanNights), route("quranhifz://ramadan/nights").stack)
        assertEquals(listOf(Dest.Ramadan, Dest.KhatmByPrayers), route("quranhifz://ramadan/prayers").stack)
        assertEquals(listOf(Dest.Ramadan, Dest.RamadanSummary), route("quranhifz://ramadan/summary").stack)
        assertEquals(MainTab.Lesson, route("quranhifz://ramadan/nights").tab)
    }

    @Test
    fun theProgressTabScreens() {
        assertEquals(DeepLinkRoute(MainTab.Progress, emptyList()), route("quranhifz://progress"))
        assertEquals(DeepLinkRoute(MainTab.Progress, listOf(Dest.HardDrill)), route("quranhifz://drill"))
        assertEquals(DeepLinkRoute(MainTab.Progress, listOf(Dest.ProgressDetails)), route("quranhifz://analytics"))
    }

    @Test
    fun feedMushafAndTafsirCarryTheirPlace() {
        assertEquals(listOf<Dest>(Dest.Feed()), route("quranhifz://feed").stack)
        assertEquals(listOf<Dest>(Dest.Feed(surah = 2, ayah = 255)), route("quranhifz://feed/2/255").stack)
        assertEquals(listOf<Dest>(Dest.Mushaf(page = 50)), route("quranhifz://mushaf/50").stack)
        assertEquals(listOf<Dest>(Dest.Tafsir(surah = 2, ayah = 255)), route("quranhifz://tafsir/2/255").stack)
    }

    @Test
    fun kindsWithoutAnAndroidScreenGoToTheClosestTabRoot() {
        assertEquals(DeepLinkRoute(MainTab.Lesson, emptyList()), route("quranhifz://tarawih"))
        assertEquals(DeepLinkRoute(MainTab.Quran, emptyList()), route("quranhifz://wallpaper/94/5"))
        assertEquals(DeepLinkRoute(MainTab.Quran, emptyList()), route("quranhifz://quran"))
    }

    @Test
    fun followingTheReadingAndListeningOpenTheReaderOfTheSurah() {
        assertEquals(listOf<Dest>(Dest.Reader(surah = 67, ayah = 1, origin = DeepLinkRoutes.ReaderOrigin)), route("quranhifz://follow/67/1").stack)
        assertEquals(listOf<Dest>(Dest.Reader(surah = 94, ayah = null, origin = DeepLinkRoutes.ReaderOrigin)), route("quranhifz://listen/94").stack)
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
            assertEquals(target.tab, route.tab, kind.name)
        }
    }
}
