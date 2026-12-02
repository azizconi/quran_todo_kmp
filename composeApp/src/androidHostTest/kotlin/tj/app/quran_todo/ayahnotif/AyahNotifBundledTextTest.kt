package tj.app.quran_todo.ayahnotif

import kotlinx.coroutines.runBlocking
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.data.BundledFiles
import tj.app.quran_todo.data.translation.BundledTranslations
import tj.app.quran_todo.data.translation.TsvText
import tj.app.quran_todo.data.translation.gunzip
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The notification text is the bundled QuranEnc text, character for character, in all five languages (plan §10). */
class AyahNotifBundledTextTest {
    private val dir: File = BundledFiles.translationsDir()
    private val bundled = BundledTranslations(readBytes = { path ->
        File(dir, path.removePrefix(BundledTranslations.PATH_PREFIX)).readBytes()
    })

    /** The lines of the file itself, read without the app's code: (surah, ayah) → text. */
    private fun fileTexts(language: AppLanguage): Map<Pair<Int, Int>, String> {
        val key = AyahNotifContent.editionKey(language)
        return gunzip(File(dir, key.replace(':', '_') + ".tsvgz").readBytes()).decodeToString().split('\n')
            .mapNotNull { line ->
                val parts = line.split('\t')
                val surah = parts.getOrNull(0)?.toIntOrNull() ?: return@mapNotNull null
                val ayah = parts.getOrNull(1)?.toIntOrNull() ?: return@mapNotNull null
                (surah to ayah) to TsvText.unescape(parts[2])
            }.toMap()
    }

    @Test
    fun everyLanguageHasEnoughPlacesAndTheirTextIsTheFileText() = runBlocking {
        AppLanguage.entries.forEach { language ->
            val pool = AyahNotifContent.pool(language, bundled)
            val file = fileTexts(language)
            assertTrue(pool.size >= 60, "$language: only ${pool.size} places")
            assertTrue(pool.count { it.first.theme == AyahTheme.FRIDAY } >= 4, "$language: too few Friday places")
            assertTrue(pool.any { it.first.theme == AyahTheme.RAMADAN }, "$language: no Ramadan place")
            pool.forEach { (pick, text) ->
                val expected = pick.ayahs.joinToString(" ") { file.getValue(pick.surah to it) }
                assertEquals(expected, text, "$language ${pick.reference}")
                assertTrue(!Regex("""\[\d{1,5}]""").containsMatchIn(text), "$language ${pick.reference} has a footnote mark")
                assertTrue(text.length <= AyahNotifContent.MAX_CHARS)
                assertTrue(!text.endsWith("…"))
            }
            println("$language: ${pool.size} places")
        }
    }

    @Test
    fun theRussianExampleOfTheOwnerIsThere() = runBlocking {
        val pool = AyahNotifContent.pool(AppLanguage.RU, bundled)
        val sharh = pool.first { it.first.key == "94:5" }
        assertTrue("облегчение" in sharh.second, sharh.second)
    }
}
