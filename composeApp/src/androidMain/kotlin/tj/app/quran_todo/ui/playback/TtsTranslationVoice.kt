package tj.app.quran_todo.ui.playback

import android.content.Context
import android.media.AudioAttributes
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import tj.app.quran_todo.common.audio.TranslationVoice
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.code
import java.util.Locale

/**
 * «После аята читать перевод» on Android: the voice of the phone ([TextToSpeech], on the device) reads the translation of an ayah as it is
 * stored. The engine starts at the first use, not at the start of the app. One reading at a time; a cancelled [speak] stops the voice.
 */
class TtsTranslationVoice(context: Context) : TranslationVoice {
    private val app = context.applicationContext
    private val lock = Any()
    private var tts: TextToSpeech? = null
    private var ready: CompletableDeferred<Boolean>? = null
    private var utterance = 0

    private fun start(): Pair<TextToSpeech, CompletableDeferred<Boolean>> = synchronized(lock) {
        val existing = tts
        val pending = ready
        if (existing != null && pending != null) return existing to pending
        val done = CompletableDeferred<Boolean>()
        val engine = TextToSpeech(app) { status -> done.complete(status == TextToSpeech.SUCCESS) }
        engine.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build(),
        )
        tts = engine
        ready = done
        engine to done
    }

    private fun localeOf(language: AppLanguage): Locale = Locale.forLanguageTag(language.code)

    /** True while the engine is still starting (the answer is then not known yet and the switch is not dimmed for nothing). */
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun available(language: AppLanguage): Boolean {
        val (engine, done) = start()
        if (!done.isCompleted) return true
        if (!done.getCompleted()) return false
        val result = engine.isLanguageAvailable(localeOf(language))
        return result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED
    }

    override suspend fun speak(text: String, language: AppLanguage): Boolean {
        val (engine, done) = start()
        if (!done.await()) return false
        val availability = engine.setLanguage(localeOf(language))
        if (availability == TextToSpeech.LANG_MISSING_DATA || availability == TextToSpeech.LANG_NOT_SUPPORTED) return false
        val finished = CompletableDeferred<Boolean>()
        val id = "translation-${utterance++}"
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit

            override fun onDone(utteranceId: String?) {
                if (utteranceId == id) finished.complete(true)
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                if (utteranceId == id) finished.complete(false)
            }

            override fun onStop(utteranceId: String?, interrupted: Boolean) {
                if (utteranceId == id) finished.complete(false)
            }
        })
        if (engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, id) != TextToSpeech.SUCCESS) return false
        return try {
            finished.await()
        } catch (cancelled: CancellationException) {
            engine.stop()
            throw cancelled
        }
    }

    override fun stop() {
        synchronized(lock) { tts }?.stop()
    }
}
