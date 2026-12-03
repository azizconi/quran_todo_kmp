package tj.app.quran_todo.ui.splash

import android.content.Context
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View

/** The haptic events of the full splash (spec "Haptics"), by the time they fire. */
internal object SplashHapticEvents {
    const val TICK_LOW = 0
    const val RISE = 1
    const val PASS = 2
    const val INSIDE = 3

    val fullAt = floatArrayOf(450f, 600f, 750f, 900f, 1000f, 1480f, 1620f)
    val fullKind = intArrayOf(TICK_LOW, TICK_LOW, TICK_LOW, TICK_LOW, RISE, PASS, INSIDE)
    val shortAt = floatArrayOf(300f)
    val shortKind = intArrayOf(TICK_LOW)
}

/** Plays splash events with composition primitives (API 30+), falling back to the view's own haptic constants. */
internal class SplashHaptics(private val view: View) {
    private val context: Context = view.context
    private val vibrator: Vibrator? = context.getSystemService(Vibrator::class.java)?.takeIf { it.hasVibrator() }
    private val touchFeedbackOn: Boolean
        get() = Settings.System.getInt(context.contentResolver, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) == 1

    fun play(kind: Int) {
        if (!touchFeedbackOn) return
        val vibrator = vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && vibrator != null) {
            val effect = when (kind) {
                SplashHapticEvents.TICK_LOW -> composition(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.6f)
                SplashHapticEvents.RISE -> composition(VibrationEffect.Composition.PRIMITIVE_SLOW_RISE, 0.4f)
                SplashHapticEvents.PASS -> composition(VibrationEffect.Composition.PRIMITIVE_TICK, 0.6f)
                else -> composition(VibrationEffect.Composition.PRIMITIVE_THUD, 0.7f)
                    ?: composition(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.7f)
            }
            if (effect != null) {
                val played = runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH))
                    } else {
                        vibrator.vibrate(effect)
                    }
                }.isSuccess
                if (played) return
            }
        }
        when (kind) {
            SplashHapticEvents.TICK_LOW, SplashHapticEvents.PASS -> view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            SplashHapticEvents.INSIDE -> view.performHapticFeedback(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY,
            )
            else -> Unit // the continuous rise has no fallback
        }
    }

    private fun composition(primitive: Int, scale: Float): VibrationEffect? {
        val v = vibrator ?: return null
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || !v.areAllPrimitivesSupported(primitive)) return null
        return VibrationEffect.startComposition().addPrimitive(primitive, scale).compose()
    }
}
