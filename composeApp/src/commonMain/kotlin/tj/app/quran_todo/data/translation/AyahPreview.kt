package tj.app.quran_todo.data.translation

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import tj.app.quran_todo.common.utils.Constants

/** What the live example of the picker shows: the text, or none (then the sheet says "No network"). */
class AyahPreviewResult(val text: String?) {
    val offline: Boolean get() = text == null
}

/**
 * One ayah of one edition for the live example at the top of the picker. The order: the bundled file or a whole stored edition
 * ([local], no network), else that single ayah from the source of the edition ([remote]); the answer is kept in memory. A failure of
 * the network is "no text", never an exception, and is not kept (the next try asks again).
 *
 * The text is never altered, only the footnote marks `[N]` are left out of the line (the example is one line, the notes live in the
 * reader).
 */
class AyahPreviewSource(
    private val local: suspend (TranslationEdition, Int, Int) -> String?,
    private val remote: suspend (TranslationEdition, Int, Int) -> String?,
) {
    private val cache = HashMap<String, String>()

    suspend fun load(edition: TranslationEdition, surah: Int, ayah: Int): AyahPreviewResult {
        val key = cacheKey(edition, surah, ayah)
        cache[key]?.let { return AyahPreviewResult(it) }
        val text = try {
            local(edition, surah, ayah)?.let(::withoutMarks)?.takeIf { it.isNotBlank() }
                ?: remote(edition, surah, ayah)?.let(::withoutMarks)?.takeIf { it.isNotBlank() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
        if (text != null) cache[key] = text
        return AyahPreviewResult(text)
    }

    companion object {
        fun cacheKey(edition: TranslationEdition, surah: Int, ayah: Int): String = "${edition.key}|$surah:$ayah"

        /** [text] without the marks of footnotes (`[2]`); nothing else changes. */
        fun withoutMarks(text: String): String =
            TranslationFootnotes.split(text).filterIsInstance<TranslationSegment.Plain>().joinToString("") { it.text }.trim()

        /** `GET /api/v1/translation/aya/{key}/{sura}/{aya}` of QuranEnc: `{"result":{"translation":"..."}}`. */
        fun parseQuranEnc(body: String): String? =
            parse(body) { it["result"]?.jsonObject?.get("translation")?.jsonPrimitive?.contentOrNull }

        /** `GET /v1/ayah/{s}:{a}/{edition}` of alquran.cloud: `{"data":{"text":"..."}}`. */
        fun parseAlquranCloud(body: String): String? =
            parse(body) { it["data"]?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull }

        /** `GET /quran/translations/{id}?verse_key=s:a` of quran.com: `{"translations":[{"text":"..."}]}`, tags and entities cleaned. */
        fun parseQuranCom(body: String): String? =
            parse(body) { it["translations"]?.jsonArray?.firstOrNull()?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull }
                ?.let(TranslationText::cleanQuranCom)

        private val json = Json { ignoreUnknownKeys = true }

        private fun parse(body: String, pick: (JsonObject) -> String?): String? =
            runCatching { pick(json.parseToJsonElement(body).jsonObject) }.getOrNull()
    }
}

/** The one-ayah requests of the three sources ([AyahPreviewSource.remote]); only the translation of one ayah is asked for. */
class AyahPreviewRemote(private val client: HttpClient) {
    suspend fun fetch(edition: TranslationEdition, surah: Int, ayah: Int): String? {
        // Tanzil has no request for one ayah: its editions are read from the file inside the app ([local] of the source).
        if (edition.origin == TranslationOrigin.TANZIL) return null
        val response = when (edition.origin) {
            TranslationOrigin.QURAN_ENC -> client.get(Constants.QURAN_ENC_API_BASE_URL + "translation/aya/${edition.remoteId}/$surah/$ayah")
            TranslationOrigin.ALQURAN_CLOUD -> client.get(Constants.QURAN_API_BASE_URL + "ayah/$surah:$ayah/${edition.remoteId}")
            TranslationOrigin.QURAN_COM ->
                client.get(Constants.QURAN_COM_API_BASE_URL + "quran/translations/${edition.remoteId}?verse_key=$surah:$ayah")
            TranslationOrigin.TANZIL -> return null
        }
        if (!response.status.isSuccess()) return null
        val body: String = response.body()
        return when (edition.origin) {
            TranslationOrigin.QURAN_ENC -> AyahPreviewSource.parseQuranEnc(body)
            TranslationOrigin.ALQURAN_CLOUD -> AyahPreviewSource.parseAlquranCloud(body)
            TranslationOrigin.QURAN_COM -> AyahPreviewSource.parseQuranCom(body)
            TranslationOrigin.TANZIL -> null
        }
    }
}

/**
 * The doors of the picker into the rest of the app, the same for both platforms: the Arabic ayah and the translation of the live
 * example, and the whole download that starts when an edition that is not on the phone is chosen (it goes on if the sheet is closed).
 */
object TranslationPicker {
    /** The ayah the example shows when the sheet was not opened from a reader: Al-Fatiha 1:5. */
    const val DEFAULT_SURAH = 1
    const val DEFAULT_AYAH = 5

    /** Lines of the example before it is cut with "…": a long ayah or commentary must not push the editions off the screen. */
    const val PREVIEW_MAX_LINES = 5

    /**
     * The ayah the example shows for the reader's [surah]:[ayah]. The basmala of Al-Fatiha (1:1) gives 1:5 instead: some editions
     * have no text under it (ru.kalam does not count it as an ayah) and others put a long introduction to the surah there.
     */
    fun previewAyah(surah: Int, ayah: Int): Pair<Int, Int> =
        if (surah == 1 && ayah == 1) DEFAULT_SURAH to DEFAULT_AYAH else surah to ayah

    private val downloadingKeys = MutableStateFlow<Set<String>>(emptySet())

    /** The keys of the editions that are being downloaded now. */
    val downloading: StateFlow<Set<String>> get() = downloadingKeys.asStateFlow()

    fun setDownloading(key: String, on: Boolean) {
        downloadingKeys.value = if (on) downloadingKeys.value + key else downloadingKeys.value - key
    }
}
