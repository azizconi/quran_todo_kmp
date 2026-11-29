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
    fun theReminderFormStillParsesAndOtherSourcesAreNotShares() {
        assertEquals(DeepLinkKind.READER, DeepLink.parse("quranhifz://reader?surah=2&ayah=255&src=share")?.kind)
        assertFalse(DeepLink.parse("quranhifz://reader?surah=2&ayah=255&src=widget")!!.fromShare)
    }
}
