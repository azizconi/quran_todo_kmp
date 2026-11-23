package tj.app.quran_todo.data

import kotlinx.coroutines.runBlocking
import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.data.translation.BundledManifestEntry
import tj.app.quran_todo.data.translation.BundledTranslations
import tj.app.quran_todo.data.translation.TranslationCatalog
import tj.app.quran_todo.data.translation.TsvText
import tj.app.quran_todo.data.translation.gunzip
import java.io.File
import java.security.MessageDigest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The bundled QuranEnc editions (`files/translations`): the files in the source tree are whole, and the reader gives them back. */
class BundledTranslationsTest {
    private val dir: File = BundledFiles.translationsDir()
    private val manifest: Map<String, BundledManifestEntry> = BundledTranslations.parseManifest(File(dir, "index.json").readText())

    /** Reads the real files from the source tree, counting how often each one is read. */
    private val reads = mutableListOf<String>()
    private val bundled = BundledTranslations(readBytes = { path ->
        reads += path
        File(dir, path.removePrefix(BundledTranslations.PATH_PREFIX)).readBytes()
    })

    @Test
    fun theManifestNamesTheFiveEditionsOfTheCatalog() {
        assertEquals(TranslationCatalog.bundledKeys, manifest.keys)
        manifest.values.forEach { entry ->
            assertEquals(entry.key.replace(':', '_') + ".tsvgz", entry.file, "not .gz: the Android build unpacks assets with that extension")
            assertTrue(entry.language.isNotBlank() && entry.source.startsWith("https://quranenc.com/"), entry.key)
            assertEquals(TranslationCatalog.byKey(entry.key)?.language?.name?.lowercase(), entry.language, entry.key)
        }
        // The version of the catalog (the fallback of the "update available" check) is the one the files were built from.
        manifest.values.forEach { assertEquals(TranslationCatalog.byKey(it.key)?.version, it.version, it.key) }
    }

    @Test
    fun everyFileMatchesItsManifestEntry() {
        manifest.values.forEach { entry ->
            val bytes = File(dir, entry.file).readBytes()
            assertEquals(entry.bytes, bytes.size.toLong(), "${entry.key} size")
            assertEquals(entry.sha256, sha256(bytes), "${entry.key} sha256")
            assertEquals(QuranFacts.AYAH_COUNT, entry.ayahs)
        }
    }

    @Test
    fun everyFileUnpacksToAllAyahsWithAText() {
        manifest.values.forEach { entry ->
            val lines = gunzip(File(dir, entry.file).readBytes()).decodeToString().split('\n').filter { it.isNotEmpty() }
            assertEquals(QuranFacts.AYAH_COUNT, lines.size, entry.key)
            var number = 0
            lines.forEach { line ->
                number++
                val fields = line.split('\t')
                assertEquals(4, fields.size, "${entry.key} line $number")
                val (surah, aya) = WholeTranslationLocate.of(number)
                assertEquals(surah.toString(), fields[0], "${entry.key} line $number")
                assertEquals(aya.toString(), fields[1], "${entry.key} line $number")
                assertTrue(TsvText.unescape(fields[2]).isNotBlank(), "${entry.key} ${fields[0]}:${fields[1]} is empty")
                // The escaping round-trips: what the script wrote is what the reader gives back, byte for byte.
                assertEquals(fields[2], TsvText.escape(TsvText.unescape(fields[2])), "${entry.key} line $number")
                assertEquals(fields[3], TsvText.escape(TsvText.unescape(fields[3])), "${entry.key} line $number")
            }
        }
    }

    @Test
    fun escapingRoundTripsTheCharactersThatFrameAFile() {
        val samples = listOf(
            "plain", "", "a\tb", "line one\nline two", "back\\slash", "\\n is not a newline", "\\\\", "trailing\\", "\r\n", "tab\t\tnew\n\nend",
            "[1] Quran “quoted” الله ж",
        )
        samples.forEach { text ->
            val escaped = TsvText.escape(text)
            assertFalse(escaped.contains('\t') || escaped.contains('\n') || escaped.contains('\r'), "framing left in <$text>")
            assertEquals(text, TsvText.unescape(escaped), "<$text>")
        }
        assertEquals("a\\tb\\nc\\\\d", TsvText.escape("a\tb\nc\\d"))
        // A backslash before another character is left as it is.
        assertEquals("\\x", TsvText.unescape("\\x"))
    }

    @Test
    fun theReaderGivesTheSurahsAndTheWholeText() = runBlocking {
        bundled.ensureLoaded()
        assertTrue(bundled.has("qe:tajik_arifi"))
        assertFalse(bundled.has("ru"))
        assertFalse(bundled.has("qe:turkish_shaban"))
        assertEquals("1.0.2", bundled.version("qe:tajik_arifi"))
        assertNull(bundled.version("qe:russian_rwwad"), "QuranEnc lists no version for it")
        assertNull(bundled.version("qe:nobody"))

        val fatiha = bundled.surah("qe:english_saheeh", 1)
        assertEquals(7, fatiha.size)
        assertEquals((1..7).toList(), fatiha.map { it.ayah })
        assertEquals((1..7).toList(), fatiha.map { it.ayahNumber })
        assertTrue(fatiha.all { it.surah == 1 && it.text.isNotBlank() })
        val ikhlas = bundled.surah("qe:english_saheeh", 112)
        assertEquals(listOf(6222, 6223, 6224, 6225), ikhlas.map { it.ayahNumber })

        val all = bundled.all("qe:english_saheeh")
        assertEquals(QuranFacts.AYAH_COUNT, all.size)
        assertEquals(fatiha.first().text, all[1])
        assertEquals((1..QuranFacts.AYAH_COUNT).toList(), all.keys.toList())
        assertTrue(bundled.surah("qe:english_saheeh", 115).isEmpty())
        assertTrue(bundled.surah("ru", 1).isEmpty())
        assertTrue(bundled.all("ru").isEmpty())
    }

    @Test
    fun theTextIsKeptAsQuranEncHasItWithItsFootnoteMarkers() = runBlocking {
        val text = bundled.all("qe:english_saheeh").getValue(QuranFacts.firstAyahNumber(2) + 2)
        // 2:3 of Saheeh International as the API of QuranEnc answers it (checked on 2026-11-23): the markers [9], [10] stay in the text.
        assertEquals("Who believe in the unseen, establish prayer,[9] and spend out of what We[10] have provided for them,", text)
        val notes = bundled.footnotes("qe:english_saheeh")
        assertTrue(notes.getValue(QuranFacts.firstAyahNumber(2) + 2).startsWith("[9] At its proper times"))
        assertTrue(notes.getValue(QuranFacts.firstAyahNumber(2) + 2).contains('\n'), "the line break of the footnotes is kept")
    }

    @Test
    fun onlyTwoDecodedEditionsAreKeptTheLeastRecentlyUsedGoesFirst() = runBlocking {
        bundled.surah("qe:english_saheeh", 1)
        bundled.surah("qe:tajik_arifi", 1)
        bundled.surah("qe:english_saheeh", 2) // english is used again: tajik is now the older one
        assertEquals(listOf("qe:tajik_arifi", "qe:english_saheeh"), bundled.cachedKeys())
        bundled.surah("qe:turkish_rwwad", 1)
        assertEquals(listOf("qe:english_saheeh", "qe:turkish_rwwad"), bundled.cachedKeys())
        // A cached edition is not read again; an evicted one is.
        val before = reads.count { it.endsWith("qe_english_saheeh.tsvgz") }
        bundled.surah("qe:english_saheeh", 3)
        assertEquals(before, reads.count { it.endsWith("qe_english_saheeh.tsvgz") })
        bundled.surah("qe:tajik_arifi", 1)
        assertEquals(2, reads.count { it.endsWith("qe_tajik_arifi.tsvgz") })
    }

    @Test
    fun aMissingManifestOrFileMeansNothingIsBundledNotACrash() = runBlocking {
        val none = BundledTranslations(readBytes = { error("no file") })
        none.ensureLoaded()
        assertFalse(none.has("qe:tajik_arifi"))
        assertTrue(none.keys.isEmpty())
        assertTrue(none.surah("qe:tajik_arifi", 1).isEmpty())

        val brokenFile = BundledTranslations(readBytes = { path ->
            if (path == BundledTranslations.MANIFEST_PATH) File(dir, "index.json").readBytes() else byteArrayOf(1, 2, 3)
        })
        assertTrue(brokenFile.has("qe:tajik_arifi").not(), "not known before the manifest is read")
        brokenFile.ensureLoaded()
        assertTrue(brokenFile.has("qe:tajik_arifi"))
        assertTrue(brokenFile.surah("qe:tajik_arifi", 1).isEmpty())
        assertNotNull(brokenFile.entry("qe:tajik_arifi"))
        Unit
    }

    @Test
    fun aDamagedTextIsRejected() {
        val good = (1..QuranFacts.AYAH_COUNT).joinToString("\n") { n ->
            val (surah, aya) = WholeTranslationLocate.of(n)
            "$surah\t$aya\ttext $n\t"
        } + "\n"
        BundledTranslations.decode(good)
        assertFails("empty text") { BundledTranslations.decode(good.replace("text 5\t", "\t")) }
        assertFails("an ayah is missing") { BundledTranslations.decode(good.substringBeforeLast("\n").substringBeforeLast("\n")) }
        assertFails("out of order") { BundledTranslations.decode(good.replaceFirst("1\t2\t", "1\t3\t")) }
    }

    private fun sha256(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}

/** (surah, ayah in surah) of an ayah number of the Quran. */
internal object WholeTranslationLocate {
    fun of(number: Int): Pair<Int, Int> = tj.app.quran_todo.data.translation.WholeTranslation.locate(number)!!
}
