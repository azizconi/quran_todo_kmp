package tj.app.quran_todo.voice

import java.nio.FloatBuffer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VoiceEngineTest {
    /** One row per step: the class with the highest value wins. */
    private fun rows(vararg best: Int, classes: Int = 43): FloatBuffer {
        val values = FloatArray(best.size * classes) { -10f }
        best.forEachIndexed { step, c -> values[step * classes + c] = 0f }
        return FloatBuffer.wrap(values)
    }

    @Test
    fun greedyDropsBlanksAndRepeats() {
        // blank, 1, 1, blank, 1, 2, 2 -> class 1 twice (a blank between splits a repeat), then class 2
        val text = CtcDecoder.greedy(rows(0, 1, 1, 0, 1, 2, 2), 7, 43)
        assertEquals("" + CtcDecoder.PHONEMES[0] + CtcDecoder.PHONEMES[0] + CtcDecoder.PHONEMES[1], text)
    }

    @Test
    fun greedyOfSilenceIsEmpty() {
        assertEquals("", CtcDecoder.greedy(rows(0, 0, 0), 3, 43))
    }

    @Test
    fun theModelHas42Signs() {
        assertEquals(42, CtcDecoder.PHONEMES.size)
        assertEquals(42, CtcDecoder.PHONEMES.toSet().size)
    }

    @Test
    fun resumePlanKeepsBytesOnPartialContent() {
        val plan = VoiceModel.ResumePlan.of(206, have = 1000, length = 500)!!
        assertEquals(false, plan.restart)
        assertEquals(1500, plan.total)
    }

    @Test
    fun resumePlanRestartsWhenServerIgnoresRange() {
        val plan = VoiceModel.ResumePlan.of(200, have = 1000, length = 5000)!!
        assertTrue(plan.restart)
        assertEquals(5000, plan.total)
    }

    @Test
    fun resumePlanRejectsErrors() {
        assertNull(VoiceModel.ResumePlan.of(404, 0, 0))
        assertNull(VoiceModel.ResumePlan.of(416, 100, 0))
    }
}
