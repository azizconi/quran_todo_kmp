package tj.app.quran_todo.sources

import io.ktor.client.HttpClient
import io.ktor.client.request.forms.FormDataContent
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.Parameters
import io.ktor.http.isSuccess
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.Clock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * A reader of the Content API of the Quran Foundation (`apis.quran.foundation/content/api/v4`, the same paths as `api.quran.com/api/v4`).
 *
 * The API is OAuth2 "client credentials": the app asks `/oauth2/token` for a token with its client id and secret (HTTP Basic), and sends
 * the token and the client id on every request (`x-auth-token`, `x-client-id`). The token lives one hour; it is kept and renewed a minute
 * before it ends, and a request that answers 401 renews it once and is repeated once. Nothing here throws: a failure is a null.
 * Never logs the secret or the token.
 *
 * The scope: credentials that hold `content` are asked for `content`; a new "backend" app holds the granular scopes instead and the
 * server answers `invalid_scope` to `content`, so [GRANULAR_SCOPE] is asked next (and remembered).
 *
 * Note the rule of the Quran Foundation: a client secret should not ship inside a mobile app. It is read from the local, git-ignored
 * `Secrets.xcconfig` and ends up in the app bundle of a build that has it; the owner decides whether that is acceptable (see the report of task G).
 */
class QuranFoundationClient(
    private val http: HttpClient,
    private val credentials: QuranFoundationCredentials,
    private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) {
    private val lock = Mutex()
    private var token: String? = null
    private var expiresAt = 0L
    private var scope = CONTENT_SCOPE

    private val apiBase: String = if (credentials.prelive) PRELIVE_API else PRODUCTION_API
    private val authBase: String = if (credentials.prelive) PRELIVE_AUTH else PRODUCTION_AUTH

    /** The text of `{apiBase}/{path}` (a path of API v4 such as `recitations/7/by_chapter/1?fields=segments`), or null on any failure. */
    suspend fun getText(path: String): String? {
        var renewed = false
        while (true) {
            val access = accessToken(forceNew = renewed) ?: return null
            val response = try {
                http.get(apiBase + path) {
                    header("x-auth-token", access)
                    header("x-client-id", credentials.clientId)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                return null
            }
            if (response.status == HttpStatusCode.Unauthorized && !renewed) {
                renewed = true
                continue
            }
            return if (response.status.isSuccess()) response.bodyAsText() else null
        }
    }

    private suspend fun accessToken(forceNew: Boolean): String? = lock.withLock {
        val current = token
        if (!forceNew && current != null && now() < expiresAt) return@withLock current
        token = null
        val scopes = if (scope == CONTENT_SCOPE) listOf(CONTENT_SCOPE, GRANULAR_SCOPE) else listOf(GRANULAR_SCOPE)
        for (candidate in scopes) {
            when (val result = requestToken(candidate)) {
                is TokenResult.Granted -> {
                    scope = candidate
                    token = result.token
                    expiresAt = now() + (result.expiresInSeconds - EARLY_RENEW_SECONDS).coerceAtLeast(0) * 1000L
                    return@withLock result.token
                }
                TokenResult.InvalidScope -> continue
                TokenResult.Failed -> return@withLock null
            }
        }
        null
    }

    @OptIn(ExperimentalEncodingApi::class)
    private suspend fun requestToken(scope: String): TokenResult {
        val response = try {
            http.post(authBase + "/oauth2/token") {
                header(HttpHeaders.Authorization, "Basic " + Base64.encode("${credentials.clientId}:${credentials.clientSecret}".encodeToByteArray()))
                setBody(FormDataContent(Parameters.build {
                    append("grant_type", "client_credentials")
                    append("scope", scope)
                }))
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            return TokenResult.Failed
        }
        val body = try {
            response.bodyAsText()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            return TokenResult.Failed
        }
        val answer = try {
            json.parseToJsonElement(body).jsonObject
        } catch (_: Exception) {
            return TokenResult.Failed
        }
        if (!response.status.isSuccess()) {
            return if (answer.string("error") == "invalid_scope") TokenResult.InvalidScope else TokenResult.Failed
        }
        val access = answer.string("access_token")?.takeIf { it.isNotEmpty() } ?: return TokenResult.Failed
        return TokenResult.Granted(access, answer["expires_in"]?.jsonPrimitive?.intOrNull ?: DEFAULT_LIFETIME_SECONDS)
    }

    private fun JsonObject.string(key: String): String? = this[key]?.jsonPrimitive?.contentOrNull

    private sealed interface TokenResult {
        class Granted(val token: String, val expiresInSeconds: Int) : TokenResult
        data object InvalidScope : TokenResult
        data object Failed : TokenResult
    }

    companion object {
        const val PRODUCTION_API = "https://apis.quran.foundation/content/api/v4/"
        const val PRODUCTION_AUTH = "https://oauth2.quran.foundation"
        const val PRELIVE_API = "https://apis-prelive.quran.foundation/content/api/v4/"
        const val PRELIVE_AUTH = "https://prelive-oauth2.quran.foundation"
        const val CONTENT_SCOPE = "content"
        const val GRANULAR_SCOPE = "content.quran.read content.audio.read"
        private const val DEFAULT_LIFETIME_SECONDS = 3600
        private const val EARLY_RENEW_SECONDS = 60
        private val json = Json { ignoreUnknownKeys = true }
    }
}
