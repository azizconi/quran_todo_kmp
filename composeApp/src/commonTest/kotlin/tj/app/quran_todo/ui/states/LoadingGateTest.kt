package tj.app.quran_todo.ui.states

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LoadingGateTest {
    @Test
    fun nothingForTheFirstThreeHundredMilliseconds() {
        assertEquals(LoadingPhase.NOTHING, LoadingGate.phase(0))
        assertEquals(LoadingPhase.NOTHING, LoadingGate.phase(1))
        assertEquals(LoadingPhase.NOTHING, LoadingGate.phase(299))
    }

    @Test
    fun theSkeletonFromThreeHundredMillisecondsToFiveSeconds() {
        assertEquals(LoadingPhase.SKELETON, LoadingGate.phase(300))
        assertEquals(LoadingPhase.SKELETON, LoadingGate.phase(2_000))
        assertEquals(LoadingPhase.SKELETON, LoadingGate.phase(4_999))
    }

    @Test
    fun theLineAfterFiveSeconds() {
        assertEquals(LoadingPhase.SKELETON_WITH_LINE, LoadingGate.phase(5_000))
        assertEquals(LoadingPhase.SKELETON_WITH_LINE, LoadingGate.phase(60_000))
    }

    @Test
    fun aNegativeTimeIsNothing() {
        assertEquals(LoadingPhase.NOTHING, LoadingGate.phase(-5))
    }

    @Test
    fun theNextChange() {
        assertEquals(300L, LoadingGate.nextChangeInMs(0))
        assertEquals(100L, LoadingGate.nextChangeInMs(200))
        assertEquals(4_700L, LoadingGate.nextChangeInMs(300))
        assertEquals(1L, LoadingGate.nextChangeInMs(4_999))
        assertNull(LoadingGate.nextChangeInMs(5_000))
    }
}
