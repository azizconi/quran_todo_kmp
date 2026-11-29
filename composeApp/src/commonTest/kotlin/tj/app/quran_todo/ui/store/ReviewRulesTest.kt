package tj.app.quran_todo.ui.store

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReviewRulesTest {
    private val day = 86_400_000L
    private val now = 100 * day
    private val installed = now - 10 * day

    private fun may(moment: ReviewMoment, asked: Long = 0, error: Long = 0, lessonDays: Int = 0, installedAt: Long = installed) =
        ReviewRules.mayAsk(moment, now, installedAt, asked, error, lessonDays)

    @Test
    fun aLessonNeedsThreeLessonDays() {
        assertFalse(may(ReviewMoment.LESSON, lessonDays = 2))
        assertTrue(may(ReviewMoment.LESSON, lessonDays = 3))
    }

    @Test
    fun theOtherMomentsNeedNoLessonDays() {
        listOf(ReviewMoment.STREAK_7, ReviewMoment.JUZ_DONE, ReviewMoment.RAMADAN_SUMMARY).forEach { assertTrue(may(it), it.name) }
    }

    @Test
    fun neverBeforeThreeDaysOfUse() {
        assertFalse(may(ReviewMoment.STREAK_7, installedAt = now - 2 * day))
    }

    @Test
    fun notAgainWithinNinetyDays() {
        assertFalse(may(ReviewMoment.JUZ_DONE, asked = now - 89 * day))
        assertTrue(may(ReviewMoment.JUZ_DONE, asked = now - 91 * day))
    }

    @Test
    fun neverRightAfterAnError() {
        assertFalse(may(ReviewMoment.STREAK_7, error = now - 60_000))
        assertTrue(may(ReviewMoment.STREAK_7, error = now - ReviewRules.QUIET_AFTER_ERROR_MS - 1))
    }

    @Test
    fun theAnalyticsNamesAreDistinctAndRegistered() {
        assertEquals(ReviewMoment.entries.size, ReviewMoment.entries.map { it.analyticsName }.toSet().size)
        ReviewMoment.entries.forEach {
            assertTrue(it.analyticsName in tj.app.quran_todo.common.analytics.AnalyticsValues.all, it.analyticsName)
        }
    }
}
