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
import kotlinx.coroutines.runBlocking
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.code
import tj.app.quran_todo.data.bundled.BundledChapterNames
import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.data.database.entity.translation.AyahTranslationEntity
import tj.app.quran_todo.data.remote.createHttpClient
import tj.app.quran_todo.data.repository.QuranReferenceRepositoryImpl
import tj.app.quran_todo.data.translation.BundledTranslations
import tj.app.quran_todo.data.translation.FailureThrottle
import tj.app.quran_todo.data.translation.TranslationCatalog
import tj.app.quran_todo.data.translation.TranslationChoiceStore
import tj.app.quran_todo.data.translation.TranslationMigration
import tj.app.quran_todo.data.translation.TranslationMigrationResult
import tj.app.quran_todo.data.translation.TranslationVersions
import tj.app.quran_todo.data.translation.TsvText
import tj.app.quran_todo.data.translation.WholeTranslation
import tj.app.quran_todo.domain.repository.WholeDownloadResult
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The editions that ship inside the app: the order of the sources (Room, the bundled file, the network), no network for a bundled
 * edition, a downloaded update that overrides the bundled file, the search seeing the bundled text, and the one-time migration.
 * The bundled files are small fakes (the real ones are checked by `BundledTranslationsTest`).
 */
class BundledEditionsRepositoryTest {
    private val turkish = "qe:turkish_shahin"
    private val english = "qc:84"

    private val requests = mutableListOf<String>()
    private var respondWith: MockRequestHandleScope.(HttpRequestData) -> HttpResponseData = { error("unexpected request ${it.url}") }

    private val dao = FakeAyahTranslationDao()
    private var choiceJson: String? = null
    private val choice = TranslationChoiceStore(read = { choiceJson }, write = { choiceJson = it })
    private var versionsJson: String? = null

    /** The files of the fake app: [turkish] 1.0.0 and [english] 1.1.2, every text is `bundled <key> <surah>:<ayah>`. */
    private val bundled = BundledTranslations(readBytes = ::fakeFile)
    private val versions = TranslationVersions(read = { versionsJson }, write = { versionsJson = it }, bundledVersion = { bundled.version(it) })

    private val client: HttpClient = createHttpClient(MockEngine { request ->
        requests += request.url.toString()
        respondWith(request)
    })

    private val repository = QuranReferenceRepositoryImpl(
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

    // -- fake files ------------------------------------------------------------------------------------------------------

    private fun fakeFile(path: String): ByteArray = when (path) {
        BundledTranslations.MANIFEST_PATH -> """
            {"editions":[
              {"key":"$turkish","language":"tr","file":"qe_turkish_shahin.tsvgz","version":"1.0.0","ayahs":6236},
              {"key":"$english","language":"en","file":"qc_84.tsvgz","version":"1.1.2","ayahs":6236}
            ]}
        """.trimIndent().toByteArray()
        "files/translations/qe_turkish_shahin.tsvgz" -> pack(turkish)
        "files/translations/qc_84.tsvgz" -> pack(english)
        else -> error("no such file $path")
    }

    /** The gzip of a fake edition: every text is `bundled <key> <surah>:<ayah>`, the first ayah of a surah has a footnote. */
    private fun pack(key: String): ByteArray {
        val text = (1..QuranFacts.AYAH_COUNT).joinToString("\n", postfix = "\n") { n ->
            val (surah, aya) = WholeTranslation.locate(n)!!
            "$surah\t$aya\t${TsvText.escape("bundled $key $surah:$aya")}\t${if (aya == 1) "[1] note of $surah" else ""}"
        }
        val out = ByteArrayOutputStream()
        GZIPOutputStream(out).use { it.write(text.toByteArray()) }
        return out.toByteArray()
    }

    private fun MockRequestHandleScope.json(body: String, status: HttpStatusCode = HttpStatusCode.OK) =
        respond(body, status, headersOf(HttpHeaders.ContentType, "application/json; charset=utf-8"))

    private fun room(key: String, surah: Int, prefix: String) = (1..QuranFacts.ayahCount(surah)).map { n ->
        AyahTranslationEntity(
            ayahNumber = QuranFacts.firstAyahNumber(surah) + n - 1, surahNumber = surah, languageCode = key, text = "$prefix $surah:$n",
        )
    }

    private fun roomWhole(key: String, prefix: String) = (1..QuranFacts.SURAH_COUNT).flatMap { room(key, it, prefix) }

    private fun chooseTurkish() = choice.select(AppLanguage.TR, TranslationCatalog.byKey(turkish)!!)

    // -- the order of the sources ----------------------------------------------------------------------------------------

    @Test
    fun aBundledEditionIsReadFromTheFileWithoutTheNetwork() = runBlocking {
        chooseTurkish()
        val result = repository.getAyahTranslations(112, AppLanguage.TR, expectedCount = 4)
        assertEquals(mapOf(6222 to "bundled $turkish 112:1", 6223 to "bundled $turkish 112:2", 6224 to "bundled $turkish 112:3", 6225 to "bundled $turkish 112:4"), result)
        assertTrue(requests.isEmpty(), "the network is never asked for a bundled edition: $requests")
        assertTrue(dao.rows.isEmpty(), "the bundled text is not copied into Room")
    }

    @Test
    fun aDefaultOfANewInstallIsServedFromTheFile() = runBlocking {
        // Nothing chosen: the default of English is the bundled Taqi Usmani.
        val result = repository.getAyahTranslations(1, AppLanguage.EN, expectedCount = 7)
        assertEquals("bundled $english 1:1", result[1])
        assertEquals(7, result.size)
        assertTrue(requests.isEmpty())
    }

    @Test
    fun theNetworkIsNotCalledEvenWhenTheFileAnswersAndRoomIsEmptyOnRetry() = runBlocking {
        chooseTurkish()
        repository.getAyahTranslations(1, AppLanguage.TR, expectedCount = 7, force = true)
        repository.getAyahTranslations(2, AppLanguage.TR, expectedCount = 286, force = true)
        assertTrue(requests.isEmpty())
    }

    @Test
    fun aWholeSurahInRoomIsReadBeforeTheFile() = runBlocking {
        chooseTurkish()
        dao.rows += room(turkish, 112, "newer")
        val result = repository.getAyahTranslations(112, AppLanguage.TR, expectedCount = 4)
        assertEquals("newer 112:1", result[6222])
        // A surah that Room does not hold is still read from the file.
        assertEquals("bundled $turkish 1:1", repository.getAyahTranslations(1, AppLanguage.TR, expectedCount = 7)[1])
        assertTrue(requests.isEmpty())
    }

    @Test
    fun anEditionThatIsNotBundledStillComesFromTheNetwork() = runBlocking {
        choice.select(AppLanguage.RU, TranslationCatalog.byKey("ru.muntahab")!!)
        respondWith = { json("""{"code":200,"data":{"number":112,"ayahs":[{"number":6222,"text":"net 1"},{"number":6223,"text":"net 2"},{"number":6224,"text":"net 3"},{"number":6225,"text":"net 4"}]}}""") }
        val result = repository.getAyahTranslations(112, AppLanguage.RU, expectedCount = 4)
        assertEquals("net 1", result[6222])
        assertEquals(listOf("https://api.alquran.cloud/v1/surah/112/ru.muntahab"), requests)
    }

    // -- an update overrides the bundled file ---------------------------------------------------------------------------

    @Test
    fun aDownloadedUpdateOverridesTheBundledFile() = runBlocking {
        chooseTurkish()
        val edition = TranslationCatalog.byKey(turkish)!!
        // The list of QuranEnc names a newer version: "update available" for the bundled edition, which is on the device.
        respondWith = { request ->
            val url = request.url.toString()
            when {
                url.endsWith("translations/list") -> json("""{"translations":[{"key":"turkish_shahin","version":"1.0.5"}]}""")
                else -> {
                    val surah = url.substringAfterLast('/').toInt()
                    val rows = (1..QuranFacts.ayahCount(surah)).joinToString(",") { n ->
                        """{"id":"1","sura":"$surah","aya":"$n","translation":"update $surah:$n","footnotes":""}"""
                    }
                    json("""{"result":[$rows]}""")
                }
            }
        }
        assertTrue(edition.key in repository.downloadedTranslations())
        assertFalse(versions.updateAvailable(edition), "the bundled 1.0.0 is the newest known")
        repository.checkTranslationUpdates()
        assertTrue(versions.updateAvailable(edition), "1.0.5 is out, the bundled file is 1.0.0")

        assertEquals(WholeDownloadResult.DONE, repository.downloadWholeTranslation(edition))
        assertEquals("update 112:1", repository.getAyahTranslations(112, AppLanguage.TR, expectedCount = 4)[6222])
        assertEquals("update 1:1", repository.getStoredTranslation(edition)[1])
        assertFalse(versions.updateAvailable(edition))
        assertEquals("1.0.5", versions.installed(turkish))

        // Deleting the download falls back to the file inside the app: a bundled edition cannot be removed.
        repository.deleteTranslation(edition)
        assertTrue(dao.rows.isEmpty())
        assertEquals("bundled $turkish 112:1", repository.getAyahTranslations(112, AppLanguage.TR, expectedCount = 4)[6222])
        assertTrue(turkish in repository.downloadedTranslations())
        assertEquals("1.0.0", versions.installed(turkish))
    }

    @Test
    fun theUpdateCheckComparesTheVersionOfTheFileWhenNothingIsDownloaded() = runBlocking {
        bundled.ensureLoaded()
        val edition = TranslationCatalog.byKey(english)!!
        assertEquals("1.1.2", versions.installed(english))
        versions.recordRemote(mapOf(english to "1.1.2"), now = 1)
        assertFalse(versions.updateAvailable(edition))
        versions.recordRemote(mapOf(english to "1.2.0"), now = 2)
        assertTrue(versions.updateAvailable(edition))
    }

    // -- the list of editions on the device and the search ---------------------------------------------------------------

    @Test
    fun downloadedTranslationsIncludesTheBundledOnesAndTheWholeOnesInRoom() = runBlocking {
        dao.rows += roomWhole("ru.muntahab", "abu")
        dao.rows += room("qe:tajik_arifi", 1, "part")
        assertEquals(setOf(turkish, english, "ru.muntahab"), repository.downloadedTranslations())
    }

    @Test
    fun theSearchSeesTheBundledTextWithoutRoom() = runBlocking {
        val stored = repository.getStoredTranslation(TranslationCatalog.byKey(english)!!)
        assertEquals(QuranFacts.AYAH_COUNT, stored.size)
        assertEquals("bundled $english 2:255", stored[QuranFacts.firstAyahNumber(2) + 254])
        assertEquals(stored.keys.toList(), (1..QuranFacts.AYAH_COUNT).toList())
        assertTrue(dao.rows.isEmpty() && requests.isEmpty())
        // An edition that is neither bundled nor stored has nothing.
        assertTrue(repository.getStoredTranslation(TranslationCatalog.byKey("ru.muntahab")!!).isEmpty())
    }

    @Test
    fun theSearchPrefersAWholeEditionInRoomAndIgnoresAPartialCache() = runBlocking {
        val edition = TranslationCatalog.byKey(turkish)!!
        dao.rows += room(turkish, 1, "partial")
        assertEquals("bundled $turkish 1:1", repository.getStoredTranslation(edition)[1], "a part in Room does not hide the whole file")
        dao.rows.clear()
        dao.rows += roomWhole(turkish, "whole")
        assertEquals("whole 1:1", repository.getStoredTranslation(edition)[1])
    }

    // -- the migration -----------------------------------------------------------------------------------------------------

    private var done = false

    private fun migration(installedBefore: Boolean = false) = TranslationMigration(
        choices = choice,
        versions = versions,
        bundled = bundled,
        dao = dao,
        wasInstalledBefore = { installedBefore },
        isDone = { done },
        markDone = { done = true },
    )

    @Test
    fun aNewInstallPinsNothingAndShowsTheBundledDefaults() = runBlocking {
        assertEquals(TranslationMigrationResult.NEW_INSTALL, migration(installedBefore = false).runOnce())
        assertTrue(choice.choices().isEmpty())
        assertEquals("qc:84", choice.editionFor(AppLanguage.EN).key)
        assertEquals("ru.muntahab", choice.editionFor(AppLanguage.RU).key)
        assertTrue(done)
    }

    @Test
    fun anUpdatePinsTheOldDefaultOfEveryLanguageThatHasNoChoice() = runBlocking {
        chooseTurkish() // chosen by hand: stays
        assertEquals(TranslationMigrationResult.UPDATED_INSTALL, migration(installedBefore = true).runOnce())
        assertEquals(
            mapOf("tr" to turkish, "ru" to "ru", "en" to "en", "tg" to "tg", "uz" to "uz"),
            choice.choices(),
        )
        // The old defaults are retired (2026-12-01): they are pinned (step 2 moves them and the welcome says so) but never shown.
        AppLanguage.entries.filter { it != AppLanguage.TR }.forEach { language ->
            assertEquals(TranslationCatalog.defaultFor(language).key, choice.editionFor(language).key, "$language shows its default")
            assertTrue(TranslationCatalog.legacyDefaultFor(language).let(TranslationCatalog::isRetired))
        }
        assertEquals(turkish, choice.editionFor(AppLanguage.TR).key)
    }

    @Test
    fun rowsInRoomAloneMarkAnUpdate() = runBlocking {
        dao.rows += room("ru", 1, "Старый кэш")
        assertEquals(TranslationMigrationResult.UPDATED_INSTALL, migration(installedBefore = false).runOnce())
        assertEquals("ru.muntahab", choice.editionFor(AppLanguage.RU).key)
        // The cache of the old edition stays: it is not a bundled one.
        assertEquals(7, dao.rows.count { it.languageCode == "ru" })
    }

    @Test
    fun theMigrationRunsOnceOnly() = runBlocking {
        migration(installedBefore = true).runOnce()
        choiceJson = null // someone cleared the choices (a restore, a reset): they are not pinned again
        val again = TranslationChoiceStore(read = { choiceJson }, write = { choiceJson = it })
        assertEquals(TranslationMigrationResult.ALREADY_DONE, TranslationMigration(again, versions, bundled, dao, { true }, { done }, { done = true }).runOnce())
        assertTrue(again.choices().isEmpty())
    }

    @Test
    fun theCachedCopiesOfBundledEditionsInTheSameOrAnOlderVersionAreDeleted() = runBlocking {
        // The turkish edition of QuranEnc cached surah by surah (no version recorded) and english stored whole in 1.1.2.
        dao.rows += room(turkish, 1, "cached")
        dao.rows += roomWhole(english, "same")
        versionsJson = """{"$english":"1.1.2"}"""
        dao.rows += room("ru.muntahab", 1, "other") // not bundled: stays
        migration(installedBefore = true).runOnce()
        assertTrue(dao.rows.none { it.languageCode == turkish || it.languageCode == english })
        assertEquals(7, dao.rows.count { it.languageCode == "ru.muntahab" })
        assertEquals(null, versions.downloaded(english))
        assertEquals("1.1.2", versions.installed(english), "the version of the file is what is on the device now")
    }

    @Test
    fun aNewerDownloadedVersionIsKept() = runBlocking {
        dao.rows += roomWhole(english, "newer")
        versionsJson = """{"$english":"1.1.10"}"""
        migration(installedBefore = true).runOnce()
        assertEquals(QuranFacts.AYAH_COUNT, dao.rows.count { it.languageCode == english })
        assertEquals("1.1.10", versions.downloaded(english))
        choice.select(AppLanguage.EN, TranslationCatalog.byKey(english)!!)
        assertEquals("newer 1:1", repository.getAyahTranslations(1, AppLanguage.EN, expectedCount = 7)[1])
    }

    @Test
    fun versionsAreComparedNumberByNumber() {
        assertTrue(TranslationMigration.compareVersions("1.0.10", "1.0.9") > 0)
        assertTrue(TranslationMigration.compareVersions("1.1.2", "1.1.2") == 0)
        assertTrue(TranslationMigration.compareVersions("1.1", "1.1.0") == 0)
        assertTrue(TranslationMigration.compareVersions("1.0.4", "1.0.21") < 0)
    }

    @Test
    fun theBackupFieldKeepsWorkingForOldAndNewKeys() = runBlocking {
        // A backup of the old app names the old default by the code of the language; a new one may name a bundled edition.
        // The old default of Russian (Kuliev, key "ru") is retired: a backup that names it is not taken back.
        choice.restore(mapOf("ru" to "ru", "tr" to turkish, "xx" to "ru", "en" to "nobody"))
        assertEquals("ru.muntahab", choice.editionFor(AppLanguage.RU).key)
        assertEquals(turkish, choice.editionFor(AppLanguage.TR).key)
        assertEquals(mapOf("tr" to turkish), choice.choices())
        assertEquals("bundled $turkish 112:1", repository.getAyahTranslations(112, AppLanguage.TR, 4)[6222])
    }
}
