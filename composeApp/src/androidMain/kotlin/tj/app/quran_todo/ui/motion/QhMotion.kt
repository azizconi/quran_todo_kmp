package tj.app.quran_todo.ui.motion

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable

/**
 * Motion tokens (docs/redesign/ANDROID_REDESIGN.md, section 3.1).
 *
 * The raw specs here do not know about Reduce Motion. Wrap them with [orSnap] at the call site, or
 * use the helpers in this package (`pressable`, `staggeredEnter`, `AnimatedCounter`, ...) which do it
 * for you.
 */
object QhMotion {
    // Durations, ms.
    const val Instant = 90
    const val Short = 160
    const val Medium = 280
    const val Long = 420
    const val Hero = 520

    /** Default length of [arrive], ms (iOS `QhMotion.arrive`: 0.55 s). */
    const val ArriveDuration = 550

    /** Length of [fade], ms (iOS `QhMotion.fade`: 0.15 s). */
    const val FadeDuration = 150

    // Easing curves.
    val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

    /** The mockups' arrival curve `cubic-bezier(0.2, 0.9, 0.25, 1.15)`: fast in, a slight overshoot, settles. */
    val Arrive = CubicBezierEasing(0.2f, 0.9f, 0.25f, 1.15f)

    /** The mockups' standard curve `cubic-bezier(0.4, 0, 0.2, 1)`, for things that leave and for fades. */
    val Standard = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)

    // Springs.
    /** UI state changes. */
    fun <T> snappy() = spring<T>(dampingRatio = 0.82f, stiffness = 420f)

    /** Checkmarks, the badge "pop". */
    fun <T> bouncy() = spring<T>(dampingRatio = 0.55f, stiffness = 380f)

    /** Sizes and content. */
    fun <T> gentle() = spring<T>(dampingRatio = 1f, stiffness = 220f)

    /** Press squeeze. */
    fun <T> press() = spring<T>(dampingRatio = 0.7f, stiffness = 900f)

    /** Shared bounds. */
    fun <T> bounds() = spring<T>(dampingRatio = 0.86f, stiffness = 320f)

    /** A tween with the [Arrive] curve (overshoots a little, then settles). */
    fun <T> arrive(durationMillis: Int = ArriveDuration): TweenSpec<T> = tween(durationMillis, easing = Arrive)

    /** A tween with the [Standard] curve. */
    fun <T> standard(durationMillis: Int = Medium): TweenSpec<T> = tween(durationMillis, easing = Standard)

    /** What every movement becomes under reduced motion: a short ease-out cross-fade (150 ms). */
    fun <T> fade(): TweenSpec<T> = tween(FadeDuration, easing = FastOutSlowInEasing)

    /** A tween with the [Emphasized] curve. */
    fun <T> emphasized(durationMillis: Int = Medium): TweenSpec<T> = tween(durationMillis, easing = Emphasized)

    /** A tween with the [EmphasizedDecelerate] curve, for things entering the screen. */
    fun <T> enter(durationMillis: Int = Medium): TweenSpec<T> =
        tween(durationMillis, easing = EmphasizedDecelerate)

    /** A tween with the [EmphasizedAccelerate] curve, for things leaving the screen. */
    fun <T> exit(durationMillis: Int = Short): TweenSpec<T> =
        tween(durationMillis, easing = EmphasizedAccelerate)
}

/**
 * Returns this spec, or an instant `snap()` when [LocalReducedMotion] is on.
 *
 * ```
 * animateFloatAsState(target, QhMotion.snappy<Float>().orSnap())
 * ```
 */
@Composable
fun <T> FiniteAnimationSpec<T>.orSnap(): FiniteAnimationSpec<T> = if (LocalReducedMotion.current) snap() else this

/** This enter transition, or a plain [QhMotion.fade] in when [LocalReducedMotion] is on. */
@Composable
fun EnterTransition.orFade(): EnterTransition = if (LocalReducedMotion.current) fadeIn(QhMotion.fade()) else this

/** This exit transition, or a plain [QhMotion.fade] out when [LocalReducedMotion] is on. */
@Composable
fun ExitTransition.orFade(): ExitTransition = if (LocalReducedMotion.current) fadeOut(QhMotion.fade()) else this

/** This spec, or the [QhMotion.fade] tween when [LocalReducedMotion] is on (for float/alpha values; use it where movement would be replaced by a cross-fade). */
@Composable
fun <T> FiniteAnimationSpec<T>.orFade(): FiniteAnimationSpec<T> = if (LocalReducedMotion.current) QhMotion.fade() else this
