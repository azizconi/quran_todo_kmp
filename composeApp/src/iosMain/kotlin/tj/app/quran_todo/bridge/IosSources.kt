package tj.app.quran_todo.bridge

import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.Platform
import kotlinx.coroutines.CancellationException
import tj.app.quran_todo.common.audio.Reciter
import tj.app.quran_todo.common.tajweed.CpfairTajweedStore
import tj.app.quran_todo.sources.ContentSource
import tj.app.quran_todo.sources.DataSources
import tj.app.quran_todo.sources.QuranFoundationClient
import tj.app.quran_todo.sources.SourceProfile
import tj.app.quran_todo.sources.TajweedOrigin

/**
 * The iOS side of the source switch (task G): starts the licensed profile ([configure], first thing in `QuranHifzApp.init`, before Koin),
 * and gives SwiftUI the pieces that depend on it. The profile is documented in [SourceProfile].
 *
 * Documented behaviour without Quran Foundation credentials (`QF_CLIENT_ID` / `QF_CLIENT_SECRET` in `iosApp/Configuration/Secrets.xcconfig`):
 * - Release build: audio plays from `verses.quran.com` (no key needed); reciters that the Quran Foundation does not host are not offered;
 *   word timings and word meanings are off; tajweed (bundled) and translations (QuranEnc) are unaffected.
 * - Debug build: the same, except that `api.quran.com` and the reciters of the previous sources stand in so the features can be built.
 */
object IosSources {
    /**
     * Call once, before anything reads a source. [debug] is `true` under `#if DEBUG`; the other arguments are the raw Info.plist values
     * (`QFClientId`, `QFClientSecret`, `QFEnvironment`; a value that Xcode left as `$(QF_CLIENT_ID)` counts as empty).
     */
    fun configure(debug: Boolean, clientId: String?, clientSecret: String?, environment: String?) {
        DataSources.configure(SourceProfile.ios(debug, clientId, clientSecret, environment))
    }

    /** `Platform.isDebugBinary` is true for a Debug build of the Kotlin framework; the Swift side passes `#if DEBUG` instead. Kept for logs. */
    @OptIn(ExperimentalNativeApi::class)
    val kotlinDebugBinary: Boolean get() = Platform.isDebugBinary

    private val http: HttpClient by lazy {
        HttpClient(Darwin) {
            install(HttpTimeout) {
                requestTimeoutMillis = 60_000
                connectTimeoutMillis = 30_000
                socketTimeoutMillis = 30_000
            }
        }
    }

    /** The one reader of word timings and word meanings: the source is chosen by the profile on every call. */
    val content: ContentSource by lazy {
        ContentSource(
            publicFetch = { url ->
                try {
                    val response = http.get(url)
                    if (response.status.isSuccess()) response.bodyAsText() else null
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    null
                }
            },
            foundation = { credentials -> QuranFoundationClient(http, credentials) },
        )
    }

    /** One page of the words of [surah] (meanings and transliteration, JSON of API v4), or null: no source, or the source failed. */
    suspend fun wordsPage(surah: Int, page: Int): String? = content.text(ContentSource.wordsPath(surah, page))

    /** Whether the word meanings are available at all (a licensed release build without credentials has none: the popup is not offered). */
    val wordMeaningsAvailable: Boolean
        get() = DataSources.profile.contentOrigin != tj.app.quran_todo.sources.ContentOrigin.Unavailable

    /** Tajweed colours come from the bundled data of cpfair/quran-tajweed (true on iOS), not from a download. */
    val tajweedIsBundled: Boolean get() = DataSources.profile.tajweedOrigin == TajweedOrigin.CpfairBundled

    val tajweed: CpfairTajweedStore get() = CpfairTajweedStore.shared

    /** The credit line to print next to the player for [reciter] ("Quran Foundation"), or null where none is required. */
    fun audioCredit(reciter: Reciter): String? = DataSources.profile.audioCredit(reciter)

    /** The credit of the tajweed data (CC BY 4.0). */
    val tajweedCredit: String get() = CpfairTajweedStore.CREDIT
}
