package tj.app.quran_todo.ui.navigation

import tj.app.quran_todo.ui.today.TabId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The links of phase 2 (three tabs): `today`, `memorize`, `settings/goals`, and the home tab of every kind. */
class TodayDeepLinkTest {
    @Test
    fun newKindsParseAndBuildBack() {
        val cases = mapOf(
            "quranhifz://today" to DeepLinkKind.TODAY,
            "quranhifz://memorize" to DeepLinkKind.MEMORIZE,
            "quranhifz://settings/goals" to DeepLinkKind.GOALS,
        )
        for ((url, kind) in cases) {
            val target = DeepLink.parse(url)
            assertEquals(DeepLinkTarget(kind), target, url)
            assertEquals(url, DeepLink.build(target!!))
            assertEquals(target, DeepLink.parse(DeepLink.build(target)))
        }
    }

    @Test
    fun theLinksOfBeforeStillParse() {
        assertEquals(DeepLinkKind.SETTINGS, DeepLink.parse("quranhifz://settings")?.kind)
        assertEquals(DeepLinkKind.SETTINGS, DeepLink.parse("quranhifz://settings/unknown")?.kind)
        assertEquals(DeepLinkKind.SETTINGS_TEXT, DeepLink.parse("quranhifz://settings/text")?.kind)
        assertEquals(DeepLinkKind.LESSON, DeepLink.parse("quranhifz://lesson")?.kind)
        assertEquals(DeepLinkKind.PROGRESS, DeepLink.parse("QuranHifz://Progress")?.kind)
        assertNull(DeepLink.parse("quranhifz://todayx"))
    }

    @Test
    fun everyKindBuildsAndParsesBack() {
        DeepLinkKind.entries.forEach { kind ->
            val target = when (kind) {
                DeepLinkKind.READER, DeepLinkKind.FOLLOW, DeepLinkKind.FEED, DeepLinkKind.WALLPAPER, DeepLinkKind.LISTEN, DeepLinkKind.TAFSIR ->
                    DeepLinkTarget(kind, surah = 18, ayah = 10)
                DeepLinkKind.MUSHAF -> DeepLinkTarget(kind, page = 293)
                else -> DeepLinkTarget(kind)
            }
            assertEquals(target, DeepLink.parse(DeepLink.build(target)), kind.name)
        }
    }

    @Test
    fun homeTabByKind() {
        fun home(kind: DeepLinkKind) = DeepLinkTarget(kind).home
        for (kind in listOf(
            DeepLinkKind.TODAY, DeepLinkKind.LESSON, DeepLinkKind.MEMORIZE, DeepLinkKind.PLAN, DeepLinkKind.QUIZ, DeepLinkKind.KHATM,
            DeepLinkKind.RAMADAN, DeepLinkKind.RAMADAN_NIGHTS, DeepLinkKind.RAMADAN_PRAYERS, DeepLinkKind.RAMADAN_SUMMARY, DeepLinkKind.SEASON,
            DeepLinkKind.TARAWIH, DeepLinkKind.PROGRESS, DeepLinkKind.DRILL, DeepLinkKind.ANALYTICS,
        )) assertEquals(TabId.TODAY, home(kind), kind.name)
        for (kind in listOf(
            DeepLinkKind.QURAN, DeepLinkKind.READER, DeepLinkKind.FOLLOW, DeepLinkKind.FEED, DeepLinkKind.WALLPAPER, DeepLinkKind.LISTEN,
            DeepLinkKind.MUSHAF, DeepLinkKind.TAFSIR,
        )) assertEquals(TabId.QURAN, home(kind), kind.name)
        for (kind in listOf(
            DeepLinkKind.SETTINGS, DeepLinkKind.SETTINGS_TEXT, DeepLinkKind.FEATURES, DeepLinkKind.DOWNLOADS, DeepLinkKind.ABOUT,
            DeepLinkKind.SOURCES, DeepLinkKind.NOTES, DeepLinkKind.GOALS,
        )) assertEquals(TabId.SETTINGS, home(kind), kind.name)
    }

    @Test
    fun everyKindHasAHome() {
        DeepLinkKind.entries.forEach { kind -> DeepLinkTarget(kind).home }
    }

    @Test
    fun theLinkOfMySurahsOpensOverTheHomeTab() {
        val target = DeepLink.parse("quranhifz://memorize/surahs")
        assertEquals(DeepLinkTarget(DeepLinkKind.MY_SURAHS), target)
        assertEquals("quranhifz://memorize/surahs", DeepLink.build(target!!))
        assertEquals(TabId.TODAY, target.home)
        // `memorize` alone and `memorize/anything else` are still the "Memorize" screen.
        assertEquals(DeepLinkKind.MEMORIZE, DeepLink.parse("quranhifz://memorize")?.kind)
        assertEquals(DeepLinkKind.MEMORIZE, DeepLink.parse("quranhifz://memorize/unknown")?.kind)
    }
}
