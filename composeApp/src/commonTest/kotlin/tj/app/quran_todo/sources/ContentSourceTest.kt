package tj.app.quran_todo.sources

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest

class ContentSourceTest {
    private fun source(profile: SourceProfile, publicCalls: MutableList<String>, foundationCalls: MutableList<String>) = ContentSource(
        profile = { profile },
        publicFetch = { url ->
            publicCalls += url
            "public"
        },
        foundation = { credentials ->
            QuranFoundationClient(
                HttpClient(
                    MockEngine { request ->
                        foundationCalls += request.url.toString()
                        if (request.url.encodedPath == "/oauth2/token") {
                            respond("""{"access_token":"T","expires_in":3600}""", HttpStatusCode.OK)
                        } else {
                            respond("foundation", HttpStatusCode.OK)
                        }
                    },
                ),
                credentials,
            )
        },
    )

    @Test
    fun theProfileDecidesWhereAPathGoes() = runTest {
        val publicCalls = ArrayList<String>()
        val foundationCalls = ArrayList<String>()
        val path = ContentSource.timingsPath(7, 112)

        assertEquals("public", source(SourceProfile.Open, publicCalls, foundationCalls).text(path))
        assertEquals(listOf("https://api.quran.com/api/v4/recitations/7/by_chapter/112?fields=segments&per_page=300"), publicCalls)

        publicCalls.clear()
        assertEquals("public", source(SourceProfile.ios(true, "", ""), publicCalls, foundationCalls).text(path))
        assertEquals(1, publicCalls.size, "a Debug build without credentials falls back")

        publicCalls.clear()
        assertNull(source(SourceProfile.ios(false, "", ""), publicCalls, foundationCalls).text(path))
        assertEquals(0, publicCalls.size, "a Release build without credentials asks nobody")
        assertEquals(0, foundationCalls.size)

        assertEquals("foundation", source(SourceProfile.ios(false, "id", "s"), publicCalls, foundationCalls).text(path))
        assertEquals(0, publicCalls.size)
        assertEquals("https://apis.quran.foundation/content/api/v4/recitations/7/by_chapter/112?fields=segments&per_page=300", foundationCalls.last())
    }

    @Test
    fun theFoundationClientIsMadeOncePerCredentials() = runTest {
        var made = 0
        val profile = SourceProfile.ios(false, "id", "s")
        val source = ContentSource(
            profile = { profile },
            publicFetch = { null },
            foundation = {
                made++
                QuranFoundationClient(HttpClient(MockEngine { respond("{\"access_token\":\"T\"}", HttpStatusCode.OK) }), it)
            },
        )
        source.text("a")
        source.text("b")
        assertEquals(1, made)
    }

    @Test
    fun wordsPathIsOnePageOfFiftyAyahs() {
        assertEquals("verses/by_chapter/2?words=true&fields=verse_key&per_page=50&page=3", ContentSource.wordsPath(2, 3))
    }
}
