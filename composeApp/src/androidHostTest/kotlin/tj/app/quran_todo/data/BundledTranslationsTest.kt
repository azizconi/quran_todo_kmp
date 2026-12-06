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

/** The bundled editions (QuranEnc, quran.com 84, alquran.cloud ru.muntahab) (`files/translations`): the files in the source tree are whole, and the reader gives them back. */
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
            val sources = listOf("https://quranenc.com/", "https://api.quran.com/", "https://api.alquran.cloud/", "https://tanzil.net/")
            assertTrue(entry.language.isNotBlank() && sources.any { entry.source.startsWith(it) }, entry.key)
            assertEquals(TranslationCatalog.byKey(entry.key)?.language?.code, entry.language, entry.key)
        }
        // The version of the catalog (the fallback of the "update available" check) is the one the files were built from.
        manifest.values.forEach { assertEquals(TranslationCatalog.byKey(it.key)?.version, it.version, it.key) }
    }

    @Test
    fun kalamIsShownUnderTheStandardAyahsOfAlFatihaAndNothingElseMoves() = runBlocking {
        // The file keeps the lines of Tanzil as they are; the declared mapping (TranslationAyahRemap.kt) puts them under the ayahs.
        val raw = gunzip(File(dir, "ru.kalam.tsvgz").readBytes()).decodeToString().split('\n').filter { it.isNotEmpty() }
            .map { it.split('\t') }.associate { (it[0].toInt() to it[1].toInt()) to TsvText.unescape(it[2]) }
        val fatiha = bundled.surah("ru.kalam", 1)
        assertEquals(listOf(2, 3, 4, 5, 6, 7), fatiha.map { it.ayah }, "1:1 (the basmala) has no text")
        assertEquals(raw.getValue(1 to 1), fatiha.first { it.ayah == 2 }.text)
        assertEquals(raw.getValue(1 to 5), fatiha.first { it.ayah == 6 }.text)
        assertEquals(raw.getValue(1 to 6) + " " + raw.getValue(1 to 7), fatiha.first { it.ayah == 7 }.text)
        assertEquals(listOf(2, 3, 4, 5, 6, 7), fatiha.map { it.ayahNumber }, "global numbers: the basmala is ayah 1")
        assertTrue(fatiha.first { it.ayah == 2 }.text.startsWith("Хвала Аллаху"))
        // Every other surah: line for line.
        for (surah in listOf(2, 7, 19, 20, 112, 114)) {
            val rows = bundled.surah("ru.kalam", surah)
            assertEquals(QuranFacts.ayahCount(surah), rows.size, "surah $surah")
            rows.forEach { assertEquals(raw.getValue(surah to it.ayah), it.text, "$surah:${it.ayah}") }
        }
        val all = bundled.all("ru.kalam")
        assertEquals(QuranFacts.AYAH_COUNT - 1, all.size)
        assertTrue(1 !in all.keys)
        assertEquals(fatiha.first { it.ayah == 7 }.text, all.getValue(7))
        assertEquals(raw.getValue(2 to 1), all.getValue(8))
        assertTrue(bundled.footnotes("ru.kalam").isEmpty())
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
        assertNull(bundled.version("qc:84"), "quran.com lists no version for it")
        assertNull(bundled.version("ru.muntahab"), "alquran.cloud lists no version for it")
        assertNull(bundled.version("qe:nobody"))

        val fatiha = bundled.surah("qc:84", 1)
        assertEquals(7, fatiha.size)
        assertEquals((1..7).toList(), fatiha.map { it.ayah })
        assertEquals((1..7).toList(), fatiha.map { it.ayahNumber })
        assertTrue(fatiha.all { it.surah == 1 && it.text.isNotBlank() })
        val ikhlas = bundled.surah("qc:84", 112)
        assertEquals(listOf(6222, 6223, 6224, 6225), ikhlas.map { it.ayahNumber })

        val all = bundled.all("qc:84")
        assertEquals(QuranFacts.AYAH_COUNT, all.size)
        assertEquals(fatiha.first().text, all[1])
        assertEquals((1..QuranFacts.AYAH_COUNT).toList(), all.keys.toList())
        assertTrue(bundled.surah("qc:84", 115).isEmpty())
        assertTrue(bundled.surah("ru", 1).isEmpty())
        assertTrue(bundled.all("ru").isEmpty())
    }

    @Test
    fun theTextIsKeptAsTheSourceHasItWithItsFootnoteMarkers() = runBlocking {
        // QuranEnc: the marks [N] stay in the text, the notes are kept apart (the first ayah of Uzbek that has some).
        val notes = bundled.footnotes("qe:uzbek_sadiq")
        val first = notes.keys.min()
        assertTrue(Regex("\\[\\d+]").containsMatchIn(bundled.all("qe:uzbek_sadiq").getValue(first)), "the mark stays in the text")
        assertTrue(notes.getValue(first).startsWith("["))

        // quran.com 84: footnote markers and tags are cleaned as the app cleans a download, and no footnotes are kept.
        val usmani = bundled.all("qc:84")
        assertEquals("who believe in the Unseen, and are steadfast in Salāh (prayer), and spend out of what We have provided them;", usmani.getValue(QuranFacts.firstAyahNumber(2) + 2))
        assertTrue(usmani.values.none { '<' in it || '>' in it || "&#" in it })
        assertTrue(bundled.footnotes("qc:84").isEmpty())

        // alquran.cloud ru.muntahab: the text as it comes (the commentary of the edition sits in double brackets), no footnotes.
        assertTrue(bundled.all("ru.muntahab").getValue(1).startsWith("Сура начинается именем Аллаха"))
        assertTrue(bundled.footnotes("ru.muntahab").isEmpty())
    }

    @Test
    fun onlyTwoDecodedEditionsAreKeptTheLeastRecentlyUsedGoesFirst() = runBlocking {
        bundled.surah("qc:84", 1)
        bundled.surah("qe:tajik_arifi", 1)
        bundled.surah("qc:84", 2) // english is used again: tajik is now the older one
        assertEquals(listOf("qe:tajik_arifi", "qc:84"), bundled.cachedKeys())
        bundled.surah("qe:turkish_shahin", 1)
        assertEquals(listOf("qc:84", "qe:turkish_shahin"), bundled.cachedKeys())
        // A cached edition is not read again; an evicted one is.
        val before = reads.count { it.endsWith("qc_84.tsvgz") }
        bundled.surah("qc:84", 3)
        assertEquals(before, reads.count { it.endsWith("qc_84.tsvgz") })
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

    @Test
    fun aDamagedLineEmptiesOnlyItsOwnSurah() = runBlocking {
        val good = (1..QuranFacts.AYAH_COUNT).joinToString("\n") { n ->
            val (surah, aya) = WholeTranslationLocate.of(n)
            "$surah\t$aya\ttext $n\t"
        } + "\n"
        // 2:5 is ayah 12 of the Quran: its text is emptied.
        val damaged = good.replace("text 12\t", "\t")
        val lazy = BundledTranslations(
            readBytes = { path ->
                if (path.endsWith("index.json")) File(dir, "index.json").readBytes() else damaged.encodeToByteArray()
            },
            unzip = { it },
        )
        assertEquals(7, lazy.surah("qe:tajik_arifi", 1).size)
        assertEquals("text 1", lazy.surah("qe:tajik_arifi", 1).first().text)
        assertTrue(lazy.surah("qe:tajik_arifi", 2).isEmpty(), "the surah with the damaged line is not shown")
        assertEquals(200, lazy.surah("qe:tajik_arifi", 3).size)
        assertTrue(lazy.all("qe:tajik_arifi").isEmpty(), "the whole text is not given out with a damaged line")
    }

    private fun sha256(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}

/** (surah, ayah in surah) of an ayah number of the Quran. */
internal object WholeTranslationLocate {
    fun of(number: Int): Pair<Int, Int> = tj.app.quran_todo.data.translation.WholeTranslation.locate(number)!!
}
