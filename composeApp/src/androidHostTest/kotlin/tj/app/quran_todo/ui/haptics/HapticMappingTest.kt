package tj.app.quran_todo.ui.haptics

import android.view.HapticFeedbackConstants
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class HapticMappingTest {
    @Test
    fun selectionUsesSegmentTickOnApi34() {
        assertEquals(HapticFeedbackConstants.SEGMENT_TICK, hapticConstantFor(HapticKind.Segment, 34))
        assertEquals(HapticFeedbackConstants.SEGMENT_TICK, hapticConstantFor(HapticKind.Step, 35))
        assertEquals(HapticFeedbackConstants.CLOCK_TICK, hapticConstantFor(HapticKind.Segment, 33))
        assertEquals(HapticFeedbackConstants.CLOCK_TICK, hapticConstantFor(HapticKind.Step, 26))
    }

    @Test
    fun tickAndLongPressDoNotDependOnApi() {
        for (sdk in listOf(26, 30, 34)) {
            assertEquals(HapticFeedbackConstants.CONTEXT_CLICK, hapticConstantFor(HapticKind.Tick, sdk))
            assertEquals(HapticFeedbackConstants.LONG_PRESS, hapticConstantFor(HapticKind.LongPress, sdk))
        }
    }

    @Test
    fun successConfirmsFromApi30() {
        assertEquals(HapticFeedbackConstants.CONFIRM, hapticConstantFor(HapticKind.Success, 30))
        assertEquals(HapticFeedbackConstants.CONTEXT_CLICK, hapticConstantFor(HapticKind.Success, 29))
    }

    @Test
    fun rejectIsSilent() {
        for (sdk in listOf(26, 30, 34)) assertNull(hapticConstantFor(HapticKind.Reject, sdk))
    }
}
