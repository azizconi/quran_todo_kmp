package tj.app.quran_todo.ui.settings

import tj.app.quran_todo.common.settings.ReadingSizes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TextPresetsTest {
    @Test
    fun theThreePresetsHaveTheValuesOfTheBrief() {
        assertEquals(listOf(TextPresetId.NORMAL, TextPresetId.LARGE, TextPresetId.EXTRA_LARGE), TextPresets.all.map { it.id })
        assertEquals(Triple(0, 32, 18), TextPresets.NORMAL.let { Triple(it.uiStep, it.arabic, it.translation) })
        assertEquals(Triple(2, 40, 22), TextPresets.LARGE.let { Triple(it.uiStep, it.arabic, it.translation) })
        assertEquals(Triple(4, 52, 28), TextPresets.EXTRA_LARGE.let { Triple(it.uiStep, it.arabic, it.translation) })
    }

    @Test
    fun normalIsTheDefaultOfTheReader() {
        assertEquals(ReadingSizes.DEFAULT, TextPresets.NORMAL.arabic)
        assertEquals(ReadingSizes.TRANSLATION_DEFAULT, TextPresets.NORMAL.translation)
    }

    @Test
    fun everyValueFitsItsRangeAndGrowsWithThePreset() {
        assertTrue(TextPresets.valid())
        TextPresets.all.zipWithNext().forEach { (a, b) ->
            assertTrue(b.uiStep > a.uiStep && b.arabic > a.arabic && b.translation > a.translation)
        }
    }

    @Test
    fun matchFindsAPresetOnlyWhenAllThreeValuesAgree() {
        TextPresets.all.forEach { assertEquals(it, TextPresets.match(it.uiStep, it.arabic, it.translation)) }
        assertNull(TextPresets.match(2, 40, 23))
        assertNull(TextPresets.match(1, 32, 18))
        assertEquals(TextPresets.LARGE, TextPresets.of(TextPresetId.LARGE))
    }

    @Test
    fun theLadderHasNineGrowingStepsWithThePresetsOnTwoFourSix() {
        assertEquals(9, TextPresets.ladder.size)
        assertTrue(TextPresets.ladderValid())
        assertEquals(TextPresets.NORMAL, TextPresets.ladder[2])
        assertEquals(TextPresets.LARGE, TextPresets.ladder[4])
        assertEquals(TextPresets.EXTRA_LARGE, TextPresets.ladder[6])
        TextPresets.ladderAnchors.forEach { (i, id) -> assertEquals(TextPresets.of(id), TextPresets.ladder[i]) }
    }

    @Test
    fun ladderIndexFindsTheStepOrTheNearestByTheArabicSize() {
        TextPresets.ladder.forEachIndexed { i, it -> assertEquals(i, TextPresets.ladderIndex(it.uiStep, it.arabic, it.translation)) }
        assertEquals(4, TextPresets.ladderIndex(0, 41, 18))
        assertEquals(8, TextPresets.ladderIndex(0, 70, 40))
    }
}
