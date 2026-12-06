package tj.app.quran_todo.ui.settings

import kotlinx.coroutines.runBlocking
import tj.app.quran_todo.data.BundledFiles
import tj.app.quran_todo.data.translation.BundledTranslations
import tj.app.quran_todo.data.translation.TranslationCatalog
import tj.app.quran_todo.data.translation.TsvText
import tj.app.quran_todo.data.translation.gunzip
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.test.assertNull

/** The sample of "Text and font" is the text of the bundled QuranEnc file for 1:2, byte for byte (nothing is altered on the way). */
class ReadingPreviewSourceTest {
    private val dir: File = BundledFiles.translationsDir()
    private val bundled = BundledTranslations(readBytes = { path ->
        File(dir, path.removePrefix(BundledTranslations.PATH_PREFIX)).readBytes()
    })

    @Test
    fun theSampleEqualsTheLineOfTheBundledFileForEveryBundledEdition() = runBlocking {
        // Kalam Sharif is shown under the standard numbering of Al-Fatiha (its own test below), so its 1:2 is not the line "1\t2".
        (TranslationCatalog.bundledKeys - "ru.kalam").forEach { key ->
            val edition = checkNotNull(TranslationCatalog.byKey(key))
            val line = gunzip(File(dir, key.replace(':', '_') + ".tsvgz").readBytes()).decodeToString()
                .split('\n').first { it.startsWith("1\t2\t") }
            val expected = TsvText.unescape(line.split('\t')[2])
            assertEquals(expected, ReadingPreviewSource.bundledText(edition, bundled), key)
            assertNotNull(expected)
        }
    }

    @Test
    fun theSampleOfKalamIsTheFirstLineOfItsFileBecauseOfTheDeclaredMapping() = runBlocking {
        val kalam = checkNotNull(TranslationCatalog.byKey("ru.kalam"))
        val first = gunzip(File(dir, "ru.kalam.tsvgz").readBytes()).decodeToString().split('\n').first { it.startsWith("1\t1\t") }
        assertEquals(TsvText.unescape(first.split('\t')[2]), ReadingPreviewSource.bundledText(kalam, bundled))
    }

    @Test
    fun anEditionThatIsNotBundledGivesNull() = runBlocking {
        val remote = TranslationCatalog.all.first { it.key !in TranslationCatalog.bundledKeys }
        assertNull(ReadingPreviewSource.bundledText(remote, bundled))
    }

    @Test
    fun theRussianSampleIsTheKnownLine() = runBlocking {
        val russian = checkNotNull(TranslationCatalog.byKey("ru.muntahab"))
        assertTrue(checkNotNull(ReadingPreviewSource.bundledText(russian, bundled)).startsWith("Все виды прекраснейшей хвалы Аллаху"))
        val english = checkNotNull(TranslationCatalog.byKey("qc:84"))
        assertEquals("Praise belongs to Allah, the Lord of all the worlds.", ReadingPreviewSource.bundledText(english, bundled))
    }
}
