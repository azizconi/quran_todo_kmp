package tj.app.quran_todo.common.audio

import kotlinx.coroutines.CancellationException
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.data.translation.TranslationChoice

/**
 * What the audio session waits for after an ayah was read to its end, before the pause, the next ayah or the end: «after an ayah read the
 * translation». The session does not call it in the echo mode and in the sequences of the lesson; a pause or a stop cancels it.
 */
fun interface AyahInterlude {
    suspend fun afterAyah(surah: Int, ayahInSurah: Int)
}

/**
 * A voice that reads the translation: Android `TextToSpeech`, iOS `AVSpeechSynthesizer`. The text is read as it is stored (never altered).
 * [speak] returns when the reading ended (true), could not start (false); a cancelled call stops the voice.
 */
interface TranslationVoice {
    /** The phone has a voice for [language] (Tajik usually has none). */
    fun available(language: AppLanguage): Boolean
    suspend fun speak(text: String, language: AppLanguage): Boolean
    fun stop()
}

/** No voice at all (tests, previews, a platform that has not bound one). */
object NoTranslationVoice : TranslationVoice {
    override fun available(language: AppLanguage): Boolean = false
    override suspend fun speak(text: String, language: AppLanguage): Boolean = false
    override fun stop() = Unit
}

/**
 * The interlude that reads the translation of an ayah aloud. The translation of the surah is asked for once and kept for the next ayahs;
 * the text goes to the voice as it is. Without a voice for the language of the translation it reads nothing and says so ([voiceMissing]).
 */
class TranslationInterlude(
    private val voice: TranslationVoice,
    /** The language of the interface; the translation edition (and so the language of the voice) follows it. */
    private val language: () -> AppLanguage,
    /** The translation of a surah by the number of the ayah in it. */
    private val translationOf: suspend (surah: Int, language: AppLanguage) -> Map<Int, String>,
    /** The language the edition chosen for [AppLanguage] is written in (the voice reads that one). */
    private val voiceLanguage: (AppLanguage) -> AppLanguage = { runCatching { TranslationChoice.selection.editionFor(it).appLanguage ?: it }.getOrDefault(it) },
) : AyahInterlude {
    private var cachedKey: Pair<Int, AppLanguage>? = null
    private var cached: Map<Int, String> = emptyMap()

    /** The voice for the language of the translation of the app is missing: the switch shows «Нет голоса для языка». */
    fun voiceMissing(): Boolean = !voice.available(voiceLanguage(language()))

    override suspend fun afterAyah(surah: Int, ayahInSurah: Int) {
        val appLanguage = language()
        val spoken = voiceLanguage(appLanguage)
        if (!voice.available(spoken)) return
        val key = surah to appLanguage
        if (cachedKey != key) {
            cached = try {
                // Keyed by the ayah inside the surah; the source keys it by the global number, the caller maps it.
                translationOf(surah, appLanguage)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                emptyMap()
            }
            cachedKey = key
        }
        val text = cached[ayahInSurah]?.takeIf { it.isNotBlank() } ?: return
        try {
            voice.speak(text, spoken)
        } catch (cancelled: CancellationException) {
            voice.stop()
            throw cancelled
        }
    }

    companion object {
        /** The global ayah numbers of [surah] mapped to the numbers inside it. */
        fun byAyahInSurah(surah: Int, byGlobal: Map<Int, String>): Map<Int, String> {
            val first = QuranFacts.firstAyahNumber(surah)
            return byGlobal.mapKeys { it.key - first + 1 }
        }
    }
}
