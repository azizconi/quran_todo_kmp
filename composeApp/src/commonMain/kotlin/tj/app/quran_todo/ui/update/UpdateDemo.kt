package tj.app.quran_todo.ui.update

import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * The short looping demos of the welcome for people who updated: a tiny "video" of a feature in use. One page each; the person swipes,
 * nothing advances by itself. The pictures are drawn natively on each platform from a timeline ([DemoTimeline]) over [durationMs];
 * these are the shared facts (which pages, how long, which still frame stands under reduce motion).
 */
enum class UpdateDemo(
    /** The word of the page in the analytics. */
    val analyticsName: String,
    /** One loop, in milliseconds (3 to 4.5 s). */
    val durationMs: Int,
    /** The moment of the loop (0..1) drawn when the picture must stand still (reduce motion, off screen, the preview). */
    val posterT: Float,
) {
    /** Three tabs, the Quran first: a finger taps between them. */
    TABS("tabs", 4200, 0.30f),

    /** "Scroll": an ayah and its translation moving up. */
    SCROLL("scroll", 3800, 0.20f),

    /** Translations in your language inside the app, no internet: an open book and a crossed cloud. */
    OFFLINE("offline", 3600, 0.55f),

    /** Today: the rings fill, the cards rise. */
    TODAY("today", 4000, 0.62f),

    /** Listen: play is pressed, the highlight walks from word to word, sound waves. */
    LISTEN("listen", 4200, 0.55f),

    /** The bookmark: a ribbon drops onto a page, "continue" jumps back to it. */
    BOOKMARK("bookmark", 4400, 0.28f),

    /** An ayah as a picture (Android: a card; iOS: a wallpaper). */
    SHARE("share", 4000, 0.62f),

    /** iOS only: the lock-screen banner with the surah while listening. */
    LIVE("live", 4000, 0.60f),

    /** Undo: a row slides away, the bar appears, the row comes back. */
    UNDO("undo", 4400, 0.30f),
    ;

    /** The page exists on iOS only (see [UpdateDemos.forPlatform]). */
    val iosOnly: Boolean get() = this == LIVE
}

object UpdateDemos {
    /** The demos of a platform, in the order of the pages: the Live Activity page exists on iOS only. */
    fun forPlatform(liveActivity: Boolean): List<UpdateDemo> = UpdateDemo.entries.filter { liveActivity || !it.iosOnly }
}

/**
 * The small maths of the demo timelines (the same on both platforms; the Swift twin is `DemoTimeline`). A demo is a function of `t` in
 * 0..1 (the place in the loop): every moving thing takes a window `[start, end]` of it and an easing, so a whole demo reads as a list of
 * keyframes.
 */
object DemoTimeline {
    fun clamp01(v: Float): Float = max(0f, min(1f, v))

    /** 0 before [start], 1 after [end], linear between. */
    fun progress(t: Float, start: Float, end: Float): Float = if (end <= start) (if (t >= end) 1f else 0f) else clamp01((t - start) / (end - start))

    fun easeInOut(p: Float): Float = p * p * (3f - 2f * p)

    fun easeOut(p: Float): Float = 1f - (1f - p).pow(3)

    fun easeIn(p: Float): Float = p * p * p

    /** Overshoots 1 and settles: the drop of a ribbon, the pop of a check. */
    fun easeOutBack(p: Float): Float {
        val c1 = 1.70158f
        val c3 = c1 + 1f
        val q = p - 1f
        return 1f + c3 * q * q * q + c1 * q * q
    }

    /** [from] to [to] over the window, eased. */
    fun between(t: Float, start: Float, end: Float, from: Float, to: Float, ease: (Float) -> Float = ::easeInOut): Float =
        from + (to - from) * ease(progress(t, start, end))

    /** 0, up to 1 at the middle of the window, back to 0: a tap, a press, a flash. */
    fun pulse(t: Float, start: Float, end: Float): Float {
        val p = progress(t, start, end)
        return if (p <= 0f || p >= 1f) 0f else sin(p * PI.toFloat())
    }

    /** 0 before the window, 1 inside it (with soft edges of [edge]), 0 after: a thing that is on screen for a while. */
    fun window(t: Float, start: Float, end: Float, edge: Float = 0.04f): Float = min(progress(t, start, start + edge), 1f - progress(t, end - edge, end))

    /** The fade that hides the seam of the loop: 0 at both ends of the loop, 1 between. */
    fun loopAlpha(t: Float, edge: Float = 0.06f): Float = min(progress(t, 0f, edge), 1f - progress(t, 1f - edge, 1f))

    /** The place in the loop (0 until 1) after [elapsedMs] of playing. */
    fun at(elapsedMs: Long, durationMs: Int): Float = ((elapsedMs % durationMs).toFloat() / durationMs).coerceIn(0f, 0.9999f)

    /** One value over the loop as keyframes `time to value`, eased between neighbours; before the first and after the last it holds. */
    class Keys(vararg frames: Pair<Float, Float>, private val ease: (Float) -> Float = ::easeInOut) {
        private val times = frames.map { it.first }
        private val values = frames.map { it.second }

        init {
            require(frames.isNotEmpty()) { "a track needs a keyframe" }
            require(times.zipWithNext().all { (a, b) -> a <= b }) { "keyframes are in time order" }
        }

        fun at(t: Float): Float {
            if (t <= times.first()) return values.first()
            if (t >= times.last()) return values.last()
            val next = times.indexOfFirst { it > t }
            val a = next - 1
            val span = times[next] - times[a]
            val p = if (span <= 0f) 1f else (t - times[a]) / span
            return values[a] + (values[next] - values[a]) * ease(p)
        }
    }
}
