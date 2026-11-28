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

    private fun luminance(c: Color): Double {
        fun channel(v: Float): Double = v.toDouble().let { if (it <= 0.03928) it / 12.92 else Math.pow((it + 0.055) / 1.055, 2.4) }
        return 0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)
    }

    private fun contrast(a: Color, b: Color): Double {
        val (hi, lo) = listOf(luminance(a), luminance(b)).sortedDescending()
        return (hi + 0.05) / (lo + 0.05)
    }

    @Test
    fun theSourceLineIsReadableOnEveryLook() {
        // The source line is drawn in the colour of the text: 4.5:1 to both ends of the background, and large enough (2.6 % of the card).
        for (template in ShareTemplate.entries) {
            val look = ShareLooks.of(template)
            assertTrue(contrast(look.text, look.top) >= 4.5, "$template top")
            assertTrue(contrast(look.text, look.bottom) >= 4.5, "$template bottom")
        }
        assertTrue(ShareCardSizes.SOURCE_PX >= 0.026f * 1080f)
    }

    @Test
    fun theReferenceNamesTheSurah() {
        val named = ShareCardContent(1, 1, 1, "x", null, null, surahName = "Al-Fatihah")
        assertEquals("Al-Fatihah 1:1", named.label("-"))
        assertEquals("Al-Fatihah 94:5-6", ShareCardContent(94, 5, 6, "x", null, null, surahName = "Al-Fatihah").label("-"))
        assertEquals("1:1", ShareCardContent(1, 1, 1, "x", null, null).label("-"))
        assertEquals("1:1", ShareCardContent(1, 1, 1, "x", null, null, surahName = "  ").label("-"))
    }
}
