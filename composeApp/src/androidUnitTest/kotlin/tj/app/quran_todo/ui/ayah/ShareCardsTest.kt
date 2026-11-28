package tj.app.quran_todo.ui.ayah

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import tj.app.quran_todo.ui.share.ShareCardContent
import tj.app.quran_todo.ui.share.ShareTemplate

class ShareCardsTest {
    private fun content(translation: String?, to: Int = 6) = ShareCardContent(94, 5, to, "فَإِنَّ مَعَ الْعُسْرِ يُسْرًا", translation, "Edition")

    @Test
    fun translationOnTheCardIsTheStoredTextCharacterForCharacter() {
        val stored = "Поистине, вслед за тягостью[1] наступает облегчение[12]. [x] [ 3] [123456]"
        val annotated = annotatedTranslation(content(stored), 40f, Color.Gray)
        assertEquals(stored, annotated.text)
        // The two real marks are styled (smaller, paler); nothing else is.
        assertEquals(listOf("[1]", "[12]"), annotated.spanStyles.map { annotated.text.substring(it.start, it.end) })
    }

    @Test
    fun everyTemplateHasItsOwnLook() {
        val looks = ShareTemplate.entries.map { ShareLooks.of(it) }
        assertEquals(6, looks.size)
        assertEquals(6, looks.map { it.top.value to it.arabic.value }.toSet().size)
        assertTrue(ShareLooks.of(ShareTemplate.ARABIC_ONLY).bigArabic)
        assertTrue(ShareLooks.of(ShareTemplate.BLUR).blobs.isNotEmpty())
    }

    @Test
    fun textGetsSmallerAsItGetsLonger() {
        assertTrue(ShareCardSizes.arabicPx(40, false) > ShareCardSizes.arabicPx(200, false))
        assertTrue(ShareCardSizes.arabicPx(200, false) > ShareCardSizes.arabicPx(900, false))
        assertTrue(ShareCardSizes.translationPx(100) > ShareCardSizes.translationPx(800))
        assertTrue(ShareCardSizes.arabicPx(40, true) > ShareCardSizes.arabicPx(40, false))
    }

    @Test
    fun fileNameCarriesTheReference() {
        assertEquals("quran-hifz-94-5-6.png", ShareCardShare.fileName(content("x")))
        assertEquals("quran-hifz-94-5.png", ShareCardShare.fileName(content("x", to = 5)))
    }
}
