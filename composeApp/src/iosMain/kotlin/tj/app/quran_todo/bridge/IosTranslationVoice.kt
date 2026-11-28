package tj.app.quran_todo.bridge

import kotlinx.coroutines.suspendCancellableCoroutine
import tj.app.quran_todo.common.audio.TranslationVoice
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.code
import kotlin.coroutines.resume

/**
 * What Swift gives the shared layer to read a translation aloud (`AVSpeechSynthesizer`, `Services/SpeechTranslationVoice.swift`). The
 * methods are plain callbacks, so that Swift does not have to implement a Kotlin `suspend` function. [languageTag] is the BCP-47 tag
 * of the language of the text (`ru`, `en`, `tg`, `uz`, `tr`).
 */
interface IosSpeechBackend {
    /** The phone has a voice that speaks [languageTag]. */
    fun available(languageTag: String): Boolean

    /** Reads [text]; [onDone] gets `true` when the reading ended and `false` when it could not start or was stopped. */
    fun speak(text: String, languageTag: String, onDone: (Boolean) -> Unit)

    fun stop()
}

/** The [TranslationVoice] of iOS: it forwards to the Swift [IosSpeechBackend] set by `IosUi.setTranslationVoice` (silent until then). */
object IosTranslationVoice : TranslationVoice {
    internal var backend: IosSpeechBackend? = null

    override fun available(language: AppLanguage): Boolean = backend?.available(language.code) ?: false

    override suspend fun speak(text: String, language: AppLanguage): Boolean {
        val voice = backend ?: return false
        return suspendCancellableCoroutine { continuation ->
            continuation.invokeOnCancellation { voice.stop() }
            voice.speak(text, language.code) { ok -> if (continuation.isActive) continuation.resume(ok) }
        }
    }

    override fun stop() {
        backend?.stop()
    }
}
