package tj.app.quran_todo.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import kotlinx.coroutines.runBlocking
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.data.bundled.BundledChapterNames
import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.data.remote.createHttpClient
import tj.app.quran_todo.data.repository.QuranReferenceRepositoryImpl
import tj.app.quran_todo.data.translation.BundledTranslations
import tj.app.quran_todo.data.translation.FailureThrottle
import tj.app.quran_todo.data.translation.TranslationCatalog
import tj.app.quran_todo.data.translation.TranslationChoiceStore
import tj.app.quran_todo.data.translation.TranslationFootnotes
import tj.app.quran_todo.data.translation.TranslationVersions
import tj.app.quran_todo.domain.repository.WholeDownloadResult
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Task F4b: the footnotes of QuranEnc are stored beside the text of a downloaded edition, read back, and deleted with it. */
class TranslationFootnotesRepositoryTest {
    private val requests = mutableListOf<String>()
    private var respondWith: MockRequestHandleScope.(HttpRequestData) -> HttpResponseData = { error("unexpected request ${it.url}") }
    private val dao = FakeAyahTranslationDao()
    private var stored: String? = """{"ru":"ru","en":"en","tr":"tr","tg":"tg","uz":"uz"}"""
    private val choice = TranslationChoiceStore(read = { stored }, write = { stored = it })
    private var versionsJson: String? = null
    private val versions = TranslationVersions(read = { versionsJson }, write = { versionsJson = it })

    private val client: HttpClient = createHttpClient(
        MockEngine { request ->
            requests += request.url.toString()
            respondWith(request)
        },
    )

    private fun repository(bundled: BundledTranslations = BundledTranslations(readBytes = { error("no bundled files") })) =
        QuranReferenceRepositoryImpl(
            client = client,
            chapterNameDao = FakeChapterNameDao(),
            chapterNameCacheDao = FakeChapterNameCacheDao(),
            ayahTranslationDao = dao,
            bundledChapterNames = BundledChapterNames(readBytes = { path -> BundledFiles.file(path.removePrefix("files/quran/")).readBytes() }),
            failureThrottle = FailureThrottle(windowMs = 30_000, clock = { 0L }),
            selection = choice,
            versions = versions,
            bundled = bundled,
        )

    private fun edition(key: String) = TranslationCatalog.byKey(key)!!

    private fun MockRequestHandleScope.json(body: String) =
        respond(body, io.ktor.http.HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json; charset=utf-8"))

    /** Every ayah has a mark [n] in the text; the first ayah of the surah also has the note, the others have none. */
    private fun quranEncSurah(surah: Int): String {
        val rows = (1..QuranFacts.ayahCount(surah)).joinToString(",") {
            val notes = if (it == 1) "[1] first\\n[2] second" else ""
            """{"id":"x","sura":"$surah","aya":"$it","arabic_text":"x","translation":"T $surah:$it[1] and[2]","footnotes":"$notes"}"""
        }
        return """{"result":[$rows]}"""
    }

    @Test
    fun aSurahDownloadStoresTheNotesAndTheTextKeepsItsMarks() = runBlocking {
        val repository = repository()
        choice.select(AppLanguage.TG, edition("qe:tajik_arifi"))
        respondWith = { json(quranEncSurah(112)) }

        val text = repository.getAyahTranslations(112, AppLanguage.TG, 4)
        assertEquals("T 112:1[1] and[2]", text[6222], "the text is stored as QuranEnc sent it, marks included")
        assertEquals(listOf(6222), dao.notes.map { it.ayahNumber })
        assertEquals("qe:tajik_arifi", dao.notes.single().editionKey)
        assertEquals(112, dao.notes.single().surahNumber)

        // Read back from Room (the second call does not touch the network).
        val footnotes = repository.getAyahFootnotes(112, AppLanguage.TG, 4)
        assertEquals(mapOf(6222 to "[1] first\n[2] second"), footnotes)
        assertEquals(mapOf(1 to "first", 2 to "second"), TranslationFootnotes.parse(footnotes.getValue(6222)))
        assertEquals(1, requests.size)
    }

    @Test
    fun aWholeDownloadStoresTheNotesOfEverySurahAndDeletingTheEditionRemovesThem() = runBlocking {
        val repository = repository()
        respondWith = { request -> json(quranEncSurah(request.url.encodedPath.substringAfterLast('/').toInt())) }

        assertEquals(WholeDownloadResult.DONE, repository.downloadWholeTranslation(edition("qe:turkish_shaban")))
        assertEquals(114, dao.notes.size, "one note row per surah in this fake data")
        assertTrue(dao.notes.all { it.editionKey == "qe:turkish_shaban" })

        dao.notes += tj.app.quran_todo.data.database.entity.translation.AyahTranslationNoteEntity("qe:other", 1, 1, "[1] x")
        repository.deleteTranslation(edition("qe:turkish_shaban"))
        assertTrue(dao.rows.isEmpty())
        assertEquals(listOf("qe:other"), dao.notes.map { it.editionKey }, "only the notes of the deleted edition go")
    }

    @Test
    fun aNewDownloadReplacesTheOldNotes() = runBlocking {
        val repository = repository()
        dao.notes += tj.app.quran_todo.data.database.entity.translation.AyahTranslationNoteEntity("qe:turkish_shaban", 3, 99, "[1] old")
        respondWith = { request -> json(quranEncSurah(request.url.encodedPath.substringAfterLast('/').toInt())) }
        repository.downloadWholeTranslation(edition("qe:turkish_shaban"))
        assertTrue(dao.notes.none { it.text == "[1] old" })
    }

    @Test
    fun editionsOfOtherSourcesAndRowsWithoutNotesGiveNoFootnotes() = runBlocking {
        val repository = repository()
        // A QuranEnc surah downloaded before the notes were kept: the marks stay plain text.
        dao.rows += tj.app.quran_todo.data.database.entity.translation.AyahTranslationEntity(6222, 112, "qe:tajik_arifi", "a[1]")
        dao.rows += tj.app.quran_todo.data.database.entity.translation.AyahTranslationEntity(6223, 112, "qe:tajik_arifi", "b")
        dao.rows += tj.app.quran_todo.data.database.entity.translation.AyahTranslationEntity(6224, 112, "qe:tajik_arifi", "c")
        dao.rows += tj.app.quran_todo.data.database.entity.translation.AyahTranslationEntity(6225, 112, "qe:tajik_arifi", "d")
        choice.select(AppLanguage.TG, edition("qe:tajik_arifi"))
        assertEquals(emptyMap(), repository.getAyahFootnotes(112, AppLanguage.TG, 4))
        // The default edition of a language (not QuranEnc here) has none either.
        assertEquals(emptyMap(), repository.getAyahFootnotes(112, AppLanguage.RU, 4))
    }

    @Test
    fun aBundledEditionTakesItsNotesFromTheFileNotFromRoom() = runBlocking {
        val dir = BundledFiles.translationsDir()
        val bundled = BundledTranslations(readBytes = { path -> File(dir, path.removePrefix(BundledTranslations.PATH_PREFIX)).readBytes() })
        val repository = repository(bundled)
        choice.select(AppLanguage.EN, edition("qe:english_saheeh"))

        val notes = repository.getAyahFootnotes(2, AppLanguage.EN, QuranFacts.ayahCount(2))
        assertTrue(notes.isNotEmpty())
        assertTrue(notes.getValue(QuranFacts.firstAyahNumber(2) + 2).startsWith("[9] "))
        assertTrue(dao.notes.isEmpty(), "bundled notes are never copied into Room")
        assertTrue(requests.isEmpty())
    }
}
