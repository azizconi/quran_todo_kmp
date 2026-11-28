package tj.app.quran_todo.ui.navigation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DeepLinkTest {
    private fun kind(url: String) = DeepLink.parse(url)?.kind

    @Test
    fun everyLinkOfTheIosRouterIsRead() {
        val expected = mapOf(
            "quranhifz://lesson" to DeepLinkKind.LESSON,
            "quranhifz://quran" to DeepLinkKind.QURAN,
            "quranhifz://progress" to DeepLinkKind.PROGRESS,
            "quranhifz://plan" to DeepLinkKind.PLAN,
            "quranhifz://settings" to DeepLinkKind.SETTINGS,
            "quranhifz://downloads" to DeepLinkKind.DOWNLOADS,
            "quranhifz://about" to DeepLinkKind.ABOUT,
            "quranhifz://sources" to DeepLinkKind.SOURCES,
            "quranhifz://khatm" to DeepLinkKind.KHATM,
            "quranhifz://ramadan" to DeepLinkKind.RAMADAN,
            "quranhifz://ramadan/nights" to DeepLinkKind.RAMADAN_NIGHTS,
            "quranhifz://season" to DeepLinkKind.SEASON,
            "quranhifz://tarawih" to DeepLinkKind.TARAWIH,
            "quranhifz://drill" to DeepLinkKind.DRILL,
            "quranhifz://quiz" to DeepLinkKind.QUIZ,
            "quranhifz://analytics" to DeepLinkKind.ANALYTICS,
        )
        expected.forEach { (url, kind) -> assertEquals(kind, kind(url), url) }
    }

    @Test
    fun theNewPathsAreRead() {
        assertEquals(DeepLinkKind.SETTINGS_TEXT, kind("quranhifz://settings/text"))
        assertEquals(DeepLinkKind.FEATURES, kind("quranhifz://features"))
        assertEquals(DeepLinkKind.NOTES, kind("quranhifz://notes"))
        assertEquals(DeepLinkKind.RAMADAN_PRAYERS, kind("quranhifz://ramadan/prayers"))
        assertEquals(DeepLinkKind.RAMADAN_SUMMARY, kind("quranhifz://ramadan/summary"))
        assertEquals(DeepLinkTarget(DeepLinkKind.FEED), DeepLink.parse("quranhifz://feed"))
        assertEquals(DeepLinkTarget(DeepLinkKind.FEED, surah = 2, ayah = 255), DeepLink.parse("quranhifz://feed/2/255"))
        assertEquals(DeepLinkTarget(DeepLinkKind.FOLLOW, surah = 67, ayah = 1), DeepLink.parse("quranhifz://follow/67/1"))
        assertEquals(DeepLinkTarget(DeepLinkKind.FOLLOW, surah = 67), DeepLink.parse("quranhifz://follow/67"))
        assertEquals(DeepLinkTarget(DeepLinkKind.MUSHAF, page = 50), DeepLink.parse("quranhifz://mushaf/50"))
        assertEquals(DeepLinkTarget(DeepLinkKind.TAFSIR, surah = 2, ayah = 255), DeepLink.parse("quranhifz://tafsir/2/255"))
    }

    @Test
    fun theReaderIsReadInBothForms() {
        val expected = DeepLinkTarget(DeepLinkKind.READER, surah = 2, ayah = 255)
        assertEquals(expected, DeepLink.parse("quranhifz://reader/2/255"))
        assertEquals(expected, DeepLink.parse("quranhifz://reader?surah=2&ayah=255"))
        assertEquals(DeepLinkTarget(DeepLinkKind.READER, surah = 36), DeepLink.parse("quranhifz://reader/36"))
        assertEquals(DeepLinkTarget(DeepLinkKind.READER, surah = 36), DeepLink.parse("quranhifz://reader?surah=36"))
    }

    @Test
    fun wallpaperAndListenTakeASurahAndAnOptionalAyah() {
        assertEquals(DeepLinkTarget(DeepLinkKind.WALLPAPER, surah = 94, ayah = 5), DeepLink.parse("quranhifz://wallpaper/94/5"))
        assertEquals(DeepLinkTarget(DeepLinkKind.LISTEN, surah = 94), DeepLink.parse("quranhifz://listen/94"))
        assertEquals(DeepLinkTarget(DeepLinkKind.LISTEN, surah = 94, ayah = 5), DeepLink.parse("quranhifz://listen/94/5"))
        assertNull(DeepLink.parse("quranhifz://wallpaper"))
        assertNull(DeepLink.parse("quranhifz://listen"))
    }

    @Test
    fun aPlaceThatDoesNotExistRejectsTheWholeLink() {
        assertNull(DeepLink.parse("quranhifz://reader/0"))
        assertNull(DeepLink.parse("quranhifz://reader/115"))
        assertNull(DeepLink.parse("quranhifz://reader/2/0"))
        assertNull(DeepLink.parse("quranhifz://reader/2/287"))
        assertNull(DeepLink.parse("quranhifz://reader/1/8"))
        assertNull(DeepLink.parse("quranhifz://reader?surah=115"))
        assertNull(DeepLink.parse("quranhifz://reader"))
        assertNull(DeepLink.parse("quranhifz://reader/abc"))
        assertNull(DeepLink.parse("quranhifz://follow/200/1"))
        assertNull(DeepLink.parse("quranhifz://feed/2/300"))
        assertNull(DeepLink.parse("quranhifz://tafsir/2"))
        assertNull(DeepLink.parse("quranhifz://tafsir/114/7"))
        assertNull(DeepLink.parse("quranhifz://mushaf/0"))
        assertNull(DeepLink.parse("quranhifz://mushaf/605"))
        assertNull(DeepLink.parse("quranhifz://mushaf"))
        assertNull(DeepLink.parse("quranhifz://wallpaper/115"))
    }

    @Test
    fun theLastAyahAndTheEdgePagesAreValid() {
        assertEquals(286, DeepLink.parse("quranhifz://reader/2/286")?.ayah)
        assertEquals(6, DeepLink.parse("quranhifz://reader/114/6")?.ayah)
        assertEquals(1, DeepLink.parse("quranhifz://mushaf/1")?.page)
        assertEquals(604, DeepLink.parse("quranhifz://mushaf/604")?.page)
    }

    @Test
    fun otherLinksAreNotOurs() {
        assertNull(DeepLink.parse(""))
        assertNull(DeepLink.parse("quranhifz://"))
        assertNull(DeepLink.parse("quranhifz://unknown"))
        assertNull(DeepLink.parse("https://example.com/lesson"))
        assertNull(DeepLink.parse("quranhifz:lesson"))
        assertNull(DeepLink.parse("lesson"))
    }

    @Test
    fun theSchemeAndTheNamesIgnoreCaseAndTrailingJunk() {
        assertEquals(DeepLinkKind.LESSON, kind("QuranHifz://Lesson"))
        assertEquals(DeepLinkKind.LESSON, kind("quranhifz://lesson/"))
        assertEquals(DeepLinkKind.LESSON, kind("quranhifz://lesson#top"))
        assertEquals(DeepLinkKind.LESSON, kind("  quranhifz://lesson  "))
        // an unknown part after ramadan is the hub, as on iOS before
        assertEquals(DeepLinkKind.RAMADAN, kind("quranhifz://ramadan/whatever"))
    }

    @Test
    fun buildIsTheInverseOfParseForEveryKind() {
        DeepLinkKind.entries.forEach { kind ->
            val target = when (kind) {
                DeepLinkKind.READER, DeepLinkKind.FOLLOW, DeepLinkKind.FEED, DeepLinkKind.WALLPAPER, DeepLinkKind.LISTEN, DeepLinkKind.TAFSIR ->
                    DeepLinkTarget(kind, surah = 18, ayah = 10)
                DeepLinkKind.MUSHAF -> DeepLinkTarget(kind, page = 293)
                else -> DeepLinkTarget(kind)
            }
            assertEquals(target, DeepLink.parse(DeepLink.build(target)), "$kind: ${DeepLink.build(target)}")
        }
        assertEquals("quranhifz://reader/2/255", DeepLink.build(DeepLinkTarget(DeepLinkKind.READER, surah = 2, ayah = 255)))
        assertEquals("quranhifz://reader/2", DeepLink.build(DeepLinkTarget(DeepLinkKind.READER, surah = 2)))
        assertEquals("quranhifz://settings/text", DeepLink.build(DeepLinkTarget(DeepLinkKind.SETTINGS_TEXT)))
        assertEquals(DeepLink.SCHEME, "quranhifz")
    }

    @Test
    fun everyKindLivesOnATab() {
        assertEquals(MainTab.Quran, DeepLinkTarget(DeepLinkKind.READER, surah = 1).tab)
        assertEquals(MainTab.Quran, DeepLinkTarget(DeepLinkKind.LESSON).tab)
        assertEquals(MainTab.Quran, DeepLinkTarget(DeepLinkKind.FEED).tab)
        assertEquals(MainTab.Lesson, DeepLinkTarget(DeepLinkKind.PLAN).tab)
        assertEquals(MainTab.Lesson, DeepLinkTarget(DeepLinkKind.RAMADAN_NIGHTS).tab)
        assertEquals(MainTab.Lesson, DeepLinkTarget(DeepLinkKind.QUIZ).tab)
        assertEquals(MainTab.Progress, DeepLinkTarget(DeepLinkKind.DRILL).tab)
        assertEquals(MainTab.Progress, DeepLinkTarget(DeepLinkKind.ANALYTICS).tab)
        assertEquals(MainTab.Settings, DeepLinkTarget(DeepLinkKind.SETTINGS_TEXT).tab)
        assertEquals(MainTab.Settings, DeepLinkTarget(DeepLinkKind.FEATURES).tab)
        assertEquals(MainTab.Settings, DeepLinkTarget(DeepLinkKind.NOTES).tab)
        // exhaustive: asking the tab of every kind does not throw
        DeepLinkKind.entries.forEach { DeepLinkTarget(it).tab }
    }

    // -- Stage 3: «Листать» and «Закладки» --------------------------------------------------------------------------

    @Test
    fun scrollAndFeedAreTheSameTarget() {
        assertEquals(DeepLinkTarget(DeepLinkKind.FEED), DeepLink.parse("quranhifz://scroll"))
        assertEquals(DeepLinkTarget(DeepLinkKind.FEED, surah = 2), DeepLink.parse("quranhifz://scroll/2"))
        assertEquals(DeepLinkTarget(DeepLinkKind.FEED, surah = 2, ayah = 255), DeepLink.parse("quranhifz://scroll/2/255"))
        assertEquals(DeepLink.parse("quranhifz://feed/2/255"), DeepLink.parse("quranhifz://scroll/2/255"))
        assertEquals(DeepLink.parse("quranhifz://feed"), DeepLink.parse("quranhifz://scroll"))
        assertEquals(DeepLinkTarget(DeepLinkKind.FEED, surah = 2), DeepLink.parse("quranhifz://feed/2"))
        assertNull(DeepLink.parse("quranhifz://scroll/2/300"))
        assertNull(DeepLink.parse("quranhifz://scroll/115"))
    }

    @Test
    fun buildWritesScrollAndTheRoundTripHolds() {
        assertEquals("quranhifz://scroll", DeepLink.build(DeepLinkTarget(DeepLinkKind.FEED)))
        assertEquals("quranhifz://scroll/2", DeepLink.build(DeepLinkTarget(DeepLinkKind.FEED, surah = 2)))
        assertEquals("quranhifz://scroll/2/255", DeepLink.build(DeepLinkTarget(DeepLinkKind.FEED, surah = 2, ayah = 255)))
        for (target in listOf(
            DeepLinkTarget(DeepLinkKind.FEED),
            DeepLinkTarget(DeepLinkKind.FEED, surah = 114),
            DeepLinkTarget(DeepLinkKind.FEED, surah = 114, ayah = 6),
            DeepLinkTarget(DeepLinkKind.BOOKMARKS),
        )) {
            assertEquals(target, DeepLink.parse(DeepLink.build(target)))
        }
    }

    @Test
    fun theBookmarksLinkOpensTheQuranTab() {
        val target = DeepLink.parse("quranhifz://bookmarks")
        assertEquals(DeepLinkTarget(DeepLinkKind.BOOKMARKS), target)
        assertEquals("quranhifz://bookmarks", DeepLink.build(DeepLinkTarget(DeepLinkKind.BOOKMARKS)))
        assertEquals(tj.app.quran_todo.ui.today.TabId.QURAN, target?.home)
        assertEquals(MainTab.Quran, target?.tab)
        assertEquals(tj.app.quran_todo.ui.today.TabId.QURAN, DeepLinkTarget(DeepLinkKind.FEED, surah = 2, ayah = 255).home)
    }
}
