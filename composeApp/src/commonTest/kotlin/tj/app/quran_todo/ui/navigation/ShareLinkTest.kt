package tj.app.quran_todo.ui.navigation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ShareLinkTest {
    @Test
    fun aShareLinkParsesToTheSamePlaceWithTheMark() {
        val plain = assertNotNull(DeepLink.parse("quranhifz://reader/2/255"))
        val shared = assertNotNull(DeepLink.parse("quranhifz://reader/2/255?src=share"))
        assertFalse(plain.fromShare)
        assertTrue(shared.fromShare)
        assertEquals(plain, shared.copy(fromShare = false))
    }

    @Test
    fun buildForShareRoundTrips() {
        val target = DeepLinkTarget(DeepLinkKind.READER, surah = 2, ayah = 255)
        val link = DeepLink.buildForShare(target)
        assertEquals("quranhifz://reader/2/255?src=share", link)
        assertEquals(target.copy(fromShare = true), DeepLink.parse(link))
    }

    @Test
    fun aLinkThatAsksForTheTranslationParsesToTheSamePlaceWithTheMark() {
        val plain = assertNotNull(DeepLink.parse("quranhifz://reader/94/5"))
        val marked = assertNotNull(DeepLink.parse("quranhifz://reader/94/5?view=translation"))
        assertFalse(plain.withTranslation)
        assertTrue(marked.withTranslation)
        assertEquals(plain, marked.copy(withTranslation = false))
        // The reminder form, a widget tag beside it, and both marks together.
        assertTrue(DeepLink.parse("quranhifz://reader?surah=94&ayah=5&view=translation")!!.withTranslation)
        assertTrue(DeepLink.parse("quranhifz://reader/94/5?w=ayah&view=translation")!!.withTranslation)
        val both = DeepLink.parse("quranhifz://reader/94/5?view=translation&src=share")!!
        assertTrue(both.withTranslation && both.fromShare)
        // Only the reader has a translation to show: the mark means nothing elsewhere.
        assertFalse(DeepLink.parse("quranhifz://mushaf/50?view=translation")!!.withTranslation)
        assertFalse(DeepLink.parse("quranhifz://scroll/2/255?view=translation")!!.withTranslation)
        assertFalse(DeepLink.parse("quranhifz://reader/94/5?view=pages")!!.withTranslation)
    }

    @Test
    fun buildWritesTheTranslationMarkAndTheRoundTripHolds() {
        val target = DeepLinkTarget(DeepLinkKind.READER, surah = 94, ayah = 5, withTranslation = true)
        assertEquals("quranhifz://reader/94/5?view=translation", DeepLink.build(target))
        assertEquals(target, DeepLink.parse(DeepLink.build(target)))
        assertEquals("quranhifz://reader/94/5?view=translation&src=share", DeepLink.buildForShare(target))
        assertEquals(target.copy(fromShare = true), DeepLink.parse(DeepLink.buildForShare(target)))
        // Not a reader: no mark is written.
        assertEquals("quranhifz://scroll/2/255", DeepLink.build(DeepLinkTarget(DeepLinkKind.FEED, surah = 2, ayah = 255, withTranslation = true)))
    }

    @Test
    fun anOldAyahNotificationLinkGetsTheMarkOnce() {
        assertEquals("quranhifz://reader/94/5?view=translation", DeepLink.withTranslation("quranhifz://reader/94/5"))
        assertEquals("quranhifz://reader/94/5?view=translation", DeepLink.withTranslation("quranhifz://reader/94/5?view=translation"))
        assertEquals("quranhifz://reader?surah=94&ayah=5&view=translation", DeepLink.withTranslation("quranhifz://reader?surah=94&ayah=5"))
        // Not a reader link, or not a link of the app: as it is.
        assertEquals("quranhifz://lesson", DeepLink.withTranslation("quranhifz://lesson"))
        assertEquals("https://example.org/x", DeepLink.withTranslation("https://example.org/x"))
        assertEquals("quranhifz://reader/115", DeepLink.withTranslation("quranhifz://reader/115"))
    }

    @Test
    fun theReminderFormStillParsesAndOtherSourcesAreNotShares() {
        assertEquals(DeepLinkKind.READER, DeepLink.parse("quranhifz://reader?surah=2&ayah=255&src=share")?.kind)
        assertFalse(DeepLink.parse("quranhifz://reader?surah=2&ayah=255&src=widget")!!.fromShare)
    }
}
