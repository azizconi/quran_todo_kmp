package tj.app.quran_todo.bridge

import kotlinx.cinterop.CPointer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.get
import kotlinx.cinterop.set
import tj.app.quran_todo.common.voice.live.LiveFollower
import tj.app.quran_todo.common.voice.live.SessionFollower

/**
 * Moves float buffers between Swift (`UnsafeMutablePointer<Float>`) and shared code without an element-by-element bridge call (a
 * KotlinFloatArray costs one call per value; the mel of a tick is 240 000 values). Used by the recitation engine of the iOS app
 * (`iosApp/Services/Recitation/`), debug screen and bench included.
 */
@OptIn(ExperimentalForeignApi::class)
object IosRecitationNative {
    /** A Kotlin array with the [count] floats at [pointer] (copied). */
    fun floatsFrom(pointer: CPointer<FloatVar>, count: Int): FloatArray = FloatArray(count) { pointer[it] }

    /** Copies the first [count] values of [array] to [pointer]. */
    fun copyFloats(array: FloatArray, pointer: CPointer<FloatVar>, count: Int) {
        for (i in 0 until count) pointer[i] = array[i]
    }

    /** Pushes [count] samples (16 kHz mono floats) at [pointer] into the [follower]. */
    fun push(follower: LiveFollower, pointer: CPointer<FloatVar>, count: Int) {
        follower.push(floatsFrom(pointer, count), count)
    }

    /** The same for a long session ("Taraweeh with me"). */
    fun push(session: SessionFollower, pointer: CPointer<FloatVar>, count: Int) {
        session.push(floatsFrom(pointer, count), count)
    }
}
