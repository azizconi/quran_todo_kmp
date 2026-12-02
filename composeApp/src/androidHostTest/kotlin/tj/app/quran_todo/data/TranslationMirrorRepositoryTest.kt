package tj.app.quran_todo.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.utils.io.ByteReadChannel
import kotlinx.coroutines.runBlocking
import tj.app.quran_todo.data.bundled.BundledChapterNames
import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.data.remote.createHttpClient
import tj.app.quran_todo.data.repository.QuranReferenceRepositoryImpl
import tj.app.quran_todo.data.translation.BundledTranslations
import tj.app.quran_todo.data.translation.FailureThrottle
import tj.app.quran_todo.data.translation.Sha256
import tj.app.quran_todo.data.translation.TranslationCatalog
import tj.app.quran_todo.data.translation.TranslationChoiceStore
import tj.app.quran_todo.data.translation.TranslationVersions
import tj.app.quran_todo.data.translation.TsvText
import tj.app.quran_todo.domain.repository.WholeDownloadResult
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Stage 3 of MORE_LANGUAGES_PLAN: a whole QuranEnc edition comes from one file of our mirror, else from QuranEnc surah by surah. */
class TranslationMirrorRepositoryTest {
    private val base = "https://mirror.test/translations/"
    private val requests = mutableListOf<String>()
    private val dao = FakeAyahTranslationDao()
    private var stored: String? = null
    private val choice = TranslationChoiceStore(read = { stored }, write = { stored = it })
    private var versionsJson: String? = null
    private val versions = TranslationVersions(read = { versionsJson }, write = { versionsJson = it })

    private val edition = TranslationCatalog.byKey("qe:german_bubenheim")!!
    private val file = mirrorFile(edition.key)
    private var index: String? = index(edition.version, Sha256.hex(file), file.size)
    private var served: ByteArray = file

    private val client: HttpClient = createHttpClient(
        MockEngine { request ->
            requests += request.url.toString()
            route(request)
        },
    )

    private val repository = QuranReferenceRepositoryImpl(
        client = client,
        chapterNameDao = FakeChapterNameDao(),
        chapterNameCacheDao = FakeChapterNameCacheDao(),
        ayahTranslationDao = dao,
        bundledChapterNames = BundledChapterNames(readBytes = { path -> BundledFiles.file(path.removePrefix("files/quran/")).readBytes() }),
        failureThrottle = FailureThrottle(windowMs = 30_000, clock = { 0L }),
        selection = choice,
        versions = versions,
        bundled = BundledTranslations(readBytes = { error("no bundled files") }),
        mirrorBaseUrl = base,
    )

    private fun MockRequestHandleScope.route(request: HttpRequestData): HttpResponseData {
        val url = request.url.toString()
        return when {
            url == base + "index.json" -> index?.let { respond(it, HttpStatusCode.OK, json) } ?: respond("", HttpStatusCode.NotFound)
            url.startsWith(base) -> respond(ByteReadChannel(served), HttpStatusCode.OK)
            url.contains("quranenc.com/api/v1/translation/sura/") -> {
                val surah = url.substringAfterLast('/').toInt()
                val rows = (1..QuranFacts.ayahCount(surah)).joinToString(",") {
                    """{"sura":"$surah","aya":"$it","translation":"QE $surah:$it","footnotes":""}"""
                }
                respond("""{"result":[$rows]}""", HttpStatusCode.OK, json)
            }
            else -> error("unexpected request $url")
        }
    }

    private val json = headersOf(HttpHeaders.ContentType, "application/json; charset=utf-8")

    private fun index(version: String?, sha: String, bytes: Int): String {
        val v = version?.let { "\"$it\"" } ?: "null"
        return """{"editions":[{"key":"${edition.key}","file":"qe_german_bubenheim.tsvgz","version":$v,"ayahs":6236,"bytes":$bytes,"sha256":"$sha"}]}"""
    }

    /** A whole edition in the format of the mirror: "M s:a" for every ayah, a note on 1:1 with a tab and a newline in it. */
    private fun mirrorFile(key: String): ByteArray {
        val text = buildString {
            for (surah in 1..QuranFacts.SURAH_COUNT) for (ayah in 1..QuranFacts.ayahCount(surah)) {
                val note = if (surah == 1 && ayah == 1) TsvText.escape("[1] a\tb\nc") else ""
                append("$surah\t$ayah\tM $surah:$ayah\t$note\n")
            }
        }
        val out = ByteArrayOutputStream()
        GZIPOutputStream(out).use { it.write(text.encodeToByteArray()) }
        return out.toByteArray().also { check(key.isNotEmpty()) }
    }

    private fun quranEncRequests() = requests.count { it.contains("quranenc.com") }

    @Test
    fun theMirrorGivesTheWholeEditionInTwoRequests() = runBlocking {
        assertEquals(WholeDownloadResult.DONE, repository.downloadWholeTranslation(edition))
        assertEquals(2, requests.size, "the index and the file")
        assertEquals(QuranFacts.AYAH_COUNT, dao.rows.size)
        assertEquals("M 114:6", dao.rows.single { it.ayahNumber == QuranFacts.AYAH_COUNT }.text)
        assertTrue(dao.rows.all { it.languageCode == edition.key })
        assertEquals("[1] a\tb\nc", dao.notes.single().text, "notes are unescaped as in the bundled files")
        assertEquals(edition.version, versions.downloaded(edition.key))
    }

    @Test
    fun aFileThatDoesNotMatchItsSumIsNeverStored() = runBlocking {
        served = file.copyOf().also { it[it.size / 2] = (it[it.size / 2] + 1).toByte() }
        assertEquals(WholeDownloadResult.DONE, repository.downloadWholeTranslation(edition))
        assertEquals(114, quranEncRequests(), "QuranEnc surah by surah")
        assertTrue(dao.rows.all { it.text.startsWith("QE ") })
    }

    @Test
    fun anOlderVersionOnTheMirrorGoesToQuranEnc() = runBlocking {
        versions.recordRemote(mapOf(edition.key to "9.9.9"), now = 0L)
        assertEquals(WholeDownloadResult.DONE, repository.downloadWholeTranslation(edition))
        assertEquals(114, quranEncRequests())
        assertEquals("9.9.9", versions.downloaded(edition.key), "QuranEnc always gives the newest")
    }

    @Test
    fun aMirrorThatIsNotPublishedOrLacksTheEditionGoesToQuranEnc() = runBlocking {
        index = null
        assertEquals(WholeDownloadResult.DONE, repository.downloadWholeTranslation(edition))
        assertEquals(114, quranEncRequests())

        requests.clear()
        dao.rows.clear()
        index = """{"editions":[]}"""
        assertEquals(WholeDownloadResult.DONE, repository.downloadWholeTranslation(edition))
        assertEquals(114, quranEncRequests())
        assertEquals(QuranFacts.AYAH_COUNT, dao.rows.size)
    }
}
