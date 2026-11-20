package tj.app.quran_todo.ui

import kotlin.test.Test
import kotlin.test.assertFalse

/** Stages 1 and 2 of "simpler": the unused features are hidden by flags. Turning one on again is a conscious change that this test points at. */
class FeaturesTest {
    @Test
    fun hiddenFeaturesStayOffInThisRelease() {
        // Read through a variable so the compiler does not fold the constant and warn about an always-false condition.
        val flags = listOf(
            Features.READING_PLAN,
            Features.AYAH_CARD_STYLE,
            Features.HARD_DRILL_FROM_LESSON,
            Features.HARD_DRILL_FROM_ANALYTICS,
            Features.PROGRESS_DETAILS,
        )
        flags.forEach { assertFalse(it) }
    }
}
