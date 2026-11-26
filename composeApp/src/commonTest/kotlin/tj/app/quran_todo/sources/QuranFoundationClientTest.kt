package tj.app.quran_todo.sources

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class QuranFoundationClientTest {
    private val json = headersOf(HttpHeaders.ContentType, "application/json")
    private val credentials = QuranFoundationCredentials("my-id", "my-secret")

    private class Calls {
        val requests = ArrayList<HttpRequestData>()
        val bodies = ArrayList<String>()
        val tokens get() = requests.filter { it.url.encodedPath == "/oauth2/token" }
        val tokenBodies get() = requests.indices.filter { requests[it].url.encodedPath == "/oauth2/token" }.map { bodies[it] }
        val content get() = requests.filter { it.url.encodedPath != "/oauth2/token" }
    }

    private fun client(
        calls: Calls,
        credentials: QuranFoundationCredentials = this.credentials,
        now: () -> Long = { 0L },
        handler: (HttpRequestData, String) -> Pair<HttpStatusCode, String>,
    ): QuranFoundationClient {
        val engine = MockEngine { request ->
            val body = request.body.toByteArray().decodeToString()
            calls.requests += request
            calls.bodies += body
            val (status, text) = handler(request, body)
            respond(text, status, json)
        }
        return QuranFoundationClient(HttpClient(engine), credentials, now)
    }

    private fun token(value: String, expires: Int = 3600) =
        HttpStatusCode.OK to """{"access_token":"$value","token_type":"bearer","expires_in":$expires}"""

    private fun isToken(request: HttpRequestData) = request.url.encodedPath == "/oauth2/token"

    @Test
    fun asksForATokenWithBasicAuthAndSendsItWithTheClientIdOnEveryRequest() = runTest {
        val calls = Calls()
        val client = client(calls) { request, _ -> if (isToken(request)) token("T1") else HttpStatusCode.OK to "{\"ok\":1}" }
        assertEquals("{\"ok\":1}", client.getText("recitations/7/by_chapter/1?fields=segments"))

        val tokenRequest = calls.tokens.single()
        assertEquals(HttpMethod.Post, tokenRequest.method)
        assertEquals("oauth2.quran.foundation", tokenRequest.url.host)
        // "my-id:my-secret" in base64.
        assertEquals("Basic bXktaWQ6bXktc2VjcmV0", tokenRequest.headers[HttpHeaders.Authorization])
        assertTrue("grant_type=client_credentials" in calls.tokenBodies[0])
        assertTrue("scope=content" in calls.tokenBodies[0])

        val content = calls.content.single()
        assertEquals("apis.quran.foundation", content.url.host)
        assertEquals("/content/api/v4/recitations/7/by_chapter/1", content.url.encodedPath)
        assertEquals("fields=segments", content.url.encodedQuery)
        assertEquals("T1", content.headers["x-auth-token"])
        assertEquals("my-id", content.headers["x-client-id"])
    }

    @Test
    fun theTokenIsKeptUntilAMinuteBeforeItEnds() = runTest {
        val calls = Calls()
        var time = 0L
        var issued = 0
        val client = client(calls, now = { time }) { request, _ ->
            if (isToken(request)) token("T${++issued}", expires = 3600) else HttpStatusCode.OK to "x"
        }
        client.getText("a")
        time = 3_000_000L
        client.getText("b")
        assertEquals(1, calls.tokens.size)
        time = 3_540_000L + 1
        client.getText("c")
        assertEquals(2, calls.tokens.size)
        assertEquals("T2", calls.content.last().headers["x-auth-token"])
    }

    @Test
    fun a401RenewsTheTokenOnceAndRepeatsTheRequestOnce() = runTest {
        val calls = Calls()
        var issued = 0
        val client = client(calls) { request, _ ->
            when {
                isToken(request) -> token("T${++issued}")
                request.headers["x-auth-token"] == "T1" -> HttpStatusCode.Unauthorized to "{}"
                else -> HttpStatusCode.OK to "fine"
            }
        }
        assertEquals("fine", client.getText("x"))
        assertEquals(2, calls.tokens.size)
        assertEquals(2, calls.content.size)

        val alwaysDenied = Calls()
        val denied = client(alwaysDenied) { request, _ -> if (isToken(request)) token("T") else HttpStatusCode.Unauthorized to "{}" }
        assertNull(denied.getText("x"))
        assertEquals(2, alwaysDenied.content.size, "one repeat, not a loop")
    }

    @Test
    fun aCredentialThatOnlyHoldsGranularScopesIsAskedAgainWithThem() = runTest {
        val calls = Calls()
        val client = client(calls) { request, body ->
            when {
                !isToken(request) -> HttpStatusCode.OK to "data"
                "content.audio.read" in body -> token("G")
                else -> HttpStatusCode.BadRequest to """{"error":"invalid_scope"}"""
            }
        }
        assertEquals("data", client.getText("x"))
        assertEquals(2, calls.tokens.size)
        assertEquals("G", calls.content.single().headers["x-auth-token"])
    }

    @Test
    fun theTestEnvironmentUsesItsOwnHosts() = runTest {
        val calls = Calls()
        val client = client(calls, QuranFoundationCredentials("i", "s", prelive = true)) { request, _ ->
            if (isToken(request)) token("T") else HttpStatusCode.OK to "x"
        }
        client.getText("chapters")
        assertEquals("prelive-oauth2.quran.foundation", calls.tokens.single().url.host)
        assertEquals("apis-prelive.quran.foundation", calls.content.single().url.host)
    }

    @Test
    fun anyFailureIsANullAndNeverAnException() = runTest {
        val noToken = Calls()
        assertNull(client(noToken) { _, _ -> HttpStatusCode.Unauthorized to """{"error":"invalid_client"}""" }.getText("x"))
        assertEquals(0, noToken.content.size)

        val badBody = Calls()
        assertNull(client(badBody) { _, _ -> HttpStatusCode.OK to "not json" }.getText("x"))

        val serverError = Calls()
        assertNull(client(serverError) { request, _ -> if (isToken(request)) token("T") else HttpStatusCode.InternalServerError to "" }.getText("x"))

        val throwing = QuranFoundationClient(HttpClient(MockEngine { throw IllegalStateException("offline") }), credentials)
        assertNull(throwing.getText("x"))
    }
}
