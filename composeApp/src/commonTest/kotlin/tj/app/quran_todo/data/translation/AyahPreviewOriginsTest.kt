package tj.app.quran_todo.data.translation

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The live example of the picker for an edition of each origin: the request of the source, or the file inside the app for Tanzil. */
class AyahPreviewOriginsTest {
    private val requests = mutableListOf<String>()

    private fun remote(answer: String) = AyahPreviewRemote(
        HttpClient(
            MockEngine { request ->
                requests += request.url.toString()
                respond(answer, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
            },
        ),
    )

    private fun edition(key: String) = assertNotNull(TranslationCatalog.byKey(key), key)

    @Test
    fun aQuranEncEditionAsksTheOneAyahEndpoint() = runTest {
        val text = remote("""{"result":{"sura":"1","aya":"5","translation":"Toi seul"}}""").fetch(edition("qe:french_rashid"), 1, 5)
        assertEquals("Toi seul", text)
        assertTrue(requests.single().endsWith("translation/aya/french_rashid/1/5"), requests.single())
    }

    @Test
    fun anAlquranCloudEditionAsksTheOneAyahEndpoint() = runTest {
        val text = remote("""{"code":200,"data":{"number":5,"text":"Dir allein dienen wir"}}""").fetch(edition("de.zaidan"), 1, 5)
        assertEquals("Dir allein dienen wir", text)
        assertTrue(requests.single().endsWith("ayah/1:5/de.zaidan"), requests.single())
        // Elmalili has the old key "tr" and its source id tr.yazir: the request names the source id.
        remote("""{"data":{"text":"x"}}""").fetch(edition("tr"), 1, 5)
        assertTrue(requests.last().endsWith("ayah/1:5/tr.yazir"), requests.last())
    }

    @Test
    fun aQuranComEditionAsksForOneVerseAndCleansIt() = runTest {
        val text = remote("""{"translations":[{"text":"It is You<sup foot_note=\"1\">1</sup> we worship"}]}""").fetch(edition("qc:85"), 1, 5)
        assertEquals("It is You we worship", text)
        assertTrue(requests.single().endsWith("quran/translations/85?verse_key=1:5"), requests.single())
    }

    @Test
    fun aTanzilEditionIsNeverRequestedAndTheExampleComesFromTheFileInsideTheApp() = runTest {
        val kalam = edition("ru.kalam")
        assertEquals(TranslationOrigin.TANZIL, kalam.origin)
        assertNull(remote("""{"data":{"text":"x"}}""").fetch(kalam, 1, 5))
        assertTrue(requests.isEmpty(), "no request for Tanzil: $requests")
        assertTrue(kalam.key in TranslationCatalog.bundledKeys, "the text is inside the app")

        val source = AyahPreviewSource(
            local = { e, _, _ -> if (e.key == kalam.key) "Веди нас путем прямым," else null },
            remote = { e, s, a -> remote("""{"data":{"text":"x"}}""").fetch(e, s, a) },
        )
        assertEquals("Веди нас путем прямым,", source.load(kalam, 1, 5).text)
        assertTrue(requests.isEmpty())
        // Without the file the example says "no network" instead of asking a server that has no such request.
        val without = AyahPreviewSource(local = { _, _, _ -> null }, remote = { e, s, a -> remote("{}").fetch(e, s, a) })
        assertTrue(without.load(kalam, 1, 5).offline)
        assertFalse(requests.any { "tanzil" in it })
    }
}
