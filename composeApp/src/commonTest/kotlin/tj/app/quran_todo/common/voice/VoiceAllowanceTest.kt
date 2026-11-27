package tj.app.quran_todo.common.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VoiceAllowanceTest {
    private class MemoryStore : VoiceAllowanceStore {
        override var day: Long = -1L
        override var count: Int = 0
    }

    private val store = MemoryStore()
    private fun allowance(perDay: Int = 1) = VoiceAllowance.forTest(store, perDay)

    @Test
    fun aNewInstallHasTheWholeAllowance() {
        val a = allowance()
        assertEquals(1, a.remaining(20_000))
        assertTrue(a.canUse(20_000))
    }

    @Test
    fun oneUseSpendsTheDayAndTheNextDayStartsAgain() {
        val a = allowance()
        a.use(20_000)
        assertEquals(0, a.remaining(20_000))
        assertFalse(a.canUse(20_000))
        assertTrue(a.canUse(20_001))
        a.use(20_001)
        assertFalse(a.canUse(20_001))
    }

    @Test
    fun severalUsesADayCountDownAndNeverGoBelowZero() {
        val a = allowance(perDay = 3)
        a.use(5)
        assertEquals(2, a.remaining(5))
        a.use(5)
        a.use(5)
        assertEquals(0, a.remaining(5))
        a.use(5)
        assertEquals(0, a.remaining(5))
    }

    @Test
    fun theCountSurvivesANewInstanceOverTheSameStorage() {
        allowance().use(77)
        assertFalse(allowance().canUse(77))
        assertTrue(allowance().canUse(78))
    }

    @Test
    fun aClockMovedBackDoesNotGiveANewDay() {
        val a = allowance()
        a.use(100)
        assertFalse(a.canUse(99))
    }
}
