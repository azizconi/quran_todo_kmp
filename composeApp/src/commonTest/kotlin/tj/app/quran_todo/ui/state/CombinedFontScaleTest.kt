package tj.app.quran_todo.ui.state

import tj.app.quran_todo.common.settings.ReadingSizes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CombinedFontScaleTest {
    @Test
    fun stepZeroKeepsTheSystemScale() {
        assertEquals(1.0f, combinedFontScale(1.0f, 0))
        assertEquals(2.0f, combinedFontScale(2.0f, 0))
    }

    @Test
    fun stepMultipliesTheDefaultSystemScale() {
        assertEquals(1.5f, combinedFontScale(1.0f, 3))
        assertEquals(2.0f, combinedFontScale(1.0f, UI_TEXT_STEP_MAX))
    }

    @Test
    fun largeSystemScaleIsNotMultipliedPastTheCap() {
        assertEquals(2.0f, combinedFontScale(1.3f, UI_TEXT_STEP_MAX))
        assertEquals(2.0f, combinedFontScale(2.0f, UI_TEXT_STEP_MAX))
    }

    @Test
    fun systemScaleAboveTheCapIsKept() {
        assertEquals(2.2f, combinedFontScale(2.2f, 4))
    }

    @Test
    fun outOfRangeStepIsClamped() {
        assertEquals(2.0f, combinedFontScale(1.0f, 99))
        assertEquals(1.0f, combinedFontScale(1.0f, -1))
    }

    @Test
    fun readingLimitsFollowTheResearch() {
        assertEquals(70, ReadingSizes.MAX)
        assertTrue(ReadingSizes.TRANSLATION_MAX >= 2 * ReadingSizes.TRANSLATION_DEFAULT)
    }
}
