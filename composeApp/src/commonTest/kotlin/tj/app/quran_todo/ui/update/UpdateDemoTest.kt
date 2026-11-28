package tj.app.quran_todo.ui.update

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class UpdateDemoTest {
    private fun near(expected: Float, actual: Float, eps: Float = 0.001f) = assertTrue(kotlin.math.abs(expected - actual) <= eps, "$expected vs $actual")

    @Test
    fun androidHasNoLiveActivityPageAndIosHasIt() {
        assertFalse(UpdateDemo.LIVE in UpdateDemos.forPlatform(liveActivity = false))
        assertTrue(UpdateDemo.LIVE in UpdateDemos.forPlatform(liveActivity = true))
        assertEquals(8, UpdateDemos.forPlatform(false).size)
        assertEquals(9, UpdateDemos.forPlatform(true).size)
        assertEquals(UpdateDemo.TABS, UpdateDemos.forPlatform(false).first())
    }

    @Test
    fun everyLoopIsThreeToFourAndAHalfSecondsAndHasAStillFrame() {
        for (demo in UpdateDemo.entries) {
            assertTrue(demo.durationMs in 3000..4500, demo.name)
            assertTrue(demo.posterT in 0f..1f, demo.name)
        }
        assertEquals(UpdateDemo.entries.size, UpdateDemo.entries.map { it.analyticsName }.toSet().size)
    }

    @Test
    fun progressAndEasingsStayInTheirRange() {
        near(0f, DemoTimeline.progress(0.1f, 0.2f, 0.4f))
        near(0.5f, DemoTimeline.progress(0.3f, 0.2f, 0.4f))
        near(1f, DemoTimeline.progress(0.9f, 0.2f, 0.4f))
        for (ease in listOf(DemoTimeline::easeInOut, DemoTimeline::easeOut, DemoTimeline::easeIn)) {
            near(0f, ease(0f))
            near(1f, ease(1f))
        }
        near(1f, DemoTimeline.easeOutBack(1f))
        assertTrue(DemoTimeline.easeOutBack(0.7f) > 1f, "the drop overshoots")
    }

    @Test
    fun pulseWindowAndLoopAlpha() {
        near(0f, DemoTimeline.pulse(0.1f, 0.2f, 0.4f))
        near(1f, DemoTimeline.pulse(0.3f, 0.2f, 0.4f))
        near(0f, DemoTimeline.pulse(0.5f, 0.2f, 0.4f))
        near(0f, DemoTimeline.window(0.1f, 0.2f, 0.8f))
        near(1f, DemoTimeline.window(0.5f, 0.2f, 0.8f))
        near(0f, DemoTimeline.loopAlpha(0f))
        near(1f, DemoTimeline.loopAlpha(0.5f))
        near(0f, DemoTimeline.loopAlpha(1f))
    }

    @Test
    fun keyframesHoldBeforeAndAfterAndMeetTheirValues() {
        val keys = DemoTimeline.Keys(0.2f to 10f, 0.5f to 30f, 0.8f to 0f)
        near(10f, keys.at(0f))
        near(10f, keys.at(0.2f))
        near(30f, keys.at(0.5f))
        near(0f, keys.at(0.8f))
        near(0f, keys.at(1f))
        assertTrue(keys.at(0.35f) in 10f..30f)
    }

    @Test
    fun theLoopWrapsAround() {
        near(0f, DemoTimeline.at(0, 4000))
        near(0.25f, DemoTimeline.at(1000, 4000))
        near(0.25f, DemoTimeline.at(5000, 4000))
    }
}
