package tj.app.quran_todo.ui.translation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TranslationRowStateTest {
    @Test
    fun aBundledEditionIsOnTheDeviceAndNeverOffered() {
        assertEquals(TranslationOffer.ON_DEVICE, TranslationRowState.offer(bundled = true, complete = true, updateAvailable = false))
        assertEquals(TranslationOffer.ON_DEVICE, TranslationRowState.offer(bundled = true, complete = false, updateAvailable = false))
    }

    @Test
    fun anUpdateIsOfferedForBundledAndDownloadedEditions() {
        assertEquals(TranslationOffer.UPDATE_AVAILABLE, TranslationRowState.offer(bundled = true, complete = true, updateAvailable = true))
        assertEquals(TranslationOffer.UPDATE_AVAILABLE, TranslationRowState.offer(bundled = false, complete = true, updateAvailable = true))
    }

    @Test
    fun otherEditionsKeepTheirRows() {
        assertEquals(TranslationOffer.DOWNLOADED, TranslationRowState.offer(bundled = false, complete = true, updateAvailable = false))
        assertEquals(TranslationOffer.DOWNLOADABLE, TranslationRowState.offer(bundled = false, complete = false, updateAvailable = false))
    }

    @Test
    fun aBundledEditionCannotBeDeleted() {
        assertFalse(TranslationRowState.canDelete(bundled = true, complete = true))
        assertTrue(TranslationRowState.canDelete(bundled = false, complete = true))
        assertFalse(TranslationRowState.canDelete(bundled = false, complete = false))
    }

    @Test
    fun theDownloadsListHidesBundledEditionsThatAreNotChosen() {
        assertTrue(TranslationRowState.listed(bundled = true, chosen = true, complete = true, updateAvailable = false))
        assertFalse(TranslationRowState.listed(bundled = true, chosen = false, complete = true, updateAvailable = false))
        assertTrue(TranslationRowState.listed(bundled = true, chosen = false, complete = true, updateAvailable = true))
        assertTrue(TranslationRowState.listed(bundled = false, chosen = false, complete = true, updateAvailable = false))
        assertTrue(TranslationRowState.listed(bundled = false, chosen = true, complete = false, updateAvailable = false))
    }

    @Test
    fun theSwitchWithTheAudioIsHiddenForABundledChoice() {
        assertFalse(TranslationRowState.showsWithTranslationSwitch(chosenBundled = true))
        assertTrue(TranslationRowState.showsWithTranslationSwitch(chosenBundled = false))
    }
}
