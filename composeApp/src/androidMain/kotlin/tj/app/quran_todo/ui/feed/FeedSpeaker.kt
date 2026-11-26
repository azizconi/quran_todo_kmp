package tj.app.quran_todo.ui.feed

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CancellationException
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.code
import java.util.Locale

/** How one reading of a translation ended. */
enum class SpeakResult { Done, VoiceMissing, Failed }

/**
 * "Listen to the translation": the voice of the phone ([TextToSpeech], on the device) reads the translation of one ayah. One reading at a
 * time; [speak] returns when it ended, and a cancelled call stops the voice. Free on Android.
 */
class FeedSpeaker(context: Context) {
    private val ready = CompletableDeferred<Boolean>()
    private var utterance = 0

    private val tts: TextToSpeech = TextToSpeech(context.applicationContext) { status -> ready.complete(status == TextToSpeech.SUCCESS) }

    suspend fun speak(text: String, language: AppLanguage): SpeakResult {
        if (!ready.await()) return SpeakResult.Failed
        val locale = localeOf(language)
        val availability = tts.setLanguage(locale)
        if (availability == TextToSpeech.LANG_MISSING_DATA || availability == TextToSpeech.LANG_NOT_SUPPORTED) return SpeakResult.VoiceMissing
        val finished = CompletableDeferred<SpeakResult>()
        val id = "feed-${utterance++}"
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit
            override fun onDone(utteranceId: String?) {
                if (utteranceId == id) finished.complete(SpeakResult.Done)
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                if (utteranceId == id) finished.complete(SpeakResult.Failed)
            }
        })
        if (tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, id) != TextToSpeech.SUCCESS) return SpeakResult.Failed
        return try {
            finished.await()
        } catch (cancelled: CancellationException) {
            tts.stop()
            throw cancelled
        }
    }

    fun stop() {
        tts.stop()
    }

    fun shutdown() {
        tts.stop()
        tts.shutdown()
    }

    private fun localeOf(language: AppLanguage): Locale = Locale.forLanguageTag(language.code)
}
