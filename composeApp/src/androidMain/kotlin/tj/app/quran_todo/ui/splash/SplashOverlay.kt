package tj.app.quran_todo.ui.splash

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import tj.app.quran_todo.common.analytics.AppTelemetry

/**
 * The animated splash «Колоннада»: an overlay above the app root. The app composes underneath from the first frame; the overlay is
 * opaque in the launch colour at once, never delays anything and leaves the tree when the animation is over.
 * Used as one line at the end of the app root: `SplashOverlay(hapticsEnabled)`.
 */
@Composable
fun SplashOverlay(hapticsEnabled: Boolean) {
    val variant = remember { SplashPlan.take() } ?: return
    var finished by remember { mutableStateOf(false) }
    if (finished) return

    val dark = isSystemInDarkTheme()
    val view = LocalView.current
    val renderer = remember { ColonnadeRenderer() }
    val clock = remember { mutableFloatStateOf(0f) }
    var shiftMs by remember { mutableFloatStateOf(0f) }
    var eventIndex by remember { mutableIntStateOf(0) }

    val eventAt = if (variant == SplashVariant.FULL) SplashHapticEvents.fullAt else SplashHapticEvents.shortAt
    val eventKind = if (variant == SplashVariant.FULL) SplashHapticEvents.fullKind else SplashHapticEvents.shortKind

    LaunchedEffect(Unit) {
        AppTelemetry.logEvent(name = "splash_shown", params = mapOf("variant" to variant.analyticsName))
        val haptics = if (hapticsEnabled && variant != SplashVariant.STATIC) SplashHaptics(view) else null
        var startNs = -1L
        while (true) {
            val now = withFrameNanos { it }
            if (startNs < 0) startNs = now
            val elapsed = (now - startNs) / 1_000_000f + shiftMs
            if (elapsed >= variant.totalMs) break
            clock.floatValue = elapsed
            while (haptics != null && eventIndex < eventAt.size && elapsed >= eventAt[eventIndex]) {
                haptics.play(eventKind[eventIndex])
                eventIndex++
            }
        }
        finished = true
    }

    Canvas(
        Modifier
            .fillMaxSize()
            .pointerInput(variant) {
                detectTapGestures {
                    // A tap in the full version jumps to the exit (t = 1000), skipping the earlier haptics.
                    val at = clock.floatValue
                    if (variant == SplashVariant.FULL && at < 1000f) {
                        AppTelemetry.logEvent(name = "splash_skipped", params = mapOf("at_ms" to at.toInt().toString()))
                        shiftMs += 1000f - at
                        while (eventIndex < eventAt.size && eventAt[eventIndex] < 1000f) eventIndex++
                    }
                }
            },
    ) {
        renderer.ensure(size.width, size.height, density, dark)
        val e = clock.floatValue
        val t: Float
        var contentAlpha = 1f
        var bgAlpha = 1f
        when (variant) {
            SplashVariant.FULL -> t = e
            SplashVariant.SHORT -> {
                if (e < 300f) {
                    t = 980f
                    contentAlpha = (e / 200f).coerceIn(0f, 1f)
                } else {
                    t = 1000f + (e - 300f) / 450f * 750f
                }
            }
            SplashVariant.STATIC -> {
                t = 980f
                bgAlpha = 1f - ((e - 700f) / 250f).coerceIn(0f, 1f)
                contentAlpha = (e / 250f).coerceIn(0f, 1f) * bgAlpha
            }
        }
        drawIntoCanvas { renderer.draw(it, t, contentAlpha, bgAlpha) }
    }
}
