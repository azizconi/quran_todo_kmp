package tj.app.quran_todo.data

import kotlinx.coroutines.runBlocking
import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.data.translation.BundledTranslations
import tj.app.quran_todo.data.translation.TranslationCatalog
import tj.app.quran_todo.data.translation.TranslationFootnotes
import tj.app.quran_todo.data.translation.TranslationSegment
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Task F4b: the marks `[N]` in the text of the bundled editions and their footnotes belong together. */
class BundledFootnotesTest {
    private val dir: File = BundledFiles.translationsDir()
    private val bundled = BundledTranslations(readBytes = { path ->
        File(dir, path.removePrefix(BundledTranslations.PATH_PREFIX)).readBytes()
    })

    /** Genuine quirks of the source (QuranEnc, checked 2026-11-23); the data is never edited. Key: edition, global ayah number. None now. */
    private val knownMismatches: Map<Pair<String, Int>, Pair<List<Int>, List<Int>>> = emptyMap()

    @Test
    fun everyMarkInTheTextHasAFootnoteAndTheOtherWayRoundExceptTheKnownQuirks() = runBlocking {
        val seenQuirks = mutableSetOf<Pair<String, Int>>()
        var totalMarks = 0
        for (key in TranslationCatalog.bundledKeys) {
            val texts = bundled.all(key)
            val notes = bundled.footnotes(key)
            // An ayah that a declared mapping leaves empty (the basmala of Kalam Sharif) is no key.
            assertEquals(QuranFacts.AYAH_COUNT - (TranslationCatalog.byKey(key)?.ayahRemap?.emptyAyahs(7)?.size ?: 0), texts.size, key)
            for (number in 1..QuranFacts.AYAH_COUNT) {
                val marks = TranslationFootnotes.markerNumbers(texts[number].orEmpty())
                val parsed = TranslationFootnotes.parse(notes[number].orEmpty())
                totalMarks += marks.size
                assertEquals(marks.size, marks.toSet().size, "$key #$number: a mark repeats")
                if (marks.toSet() == parsed.keys) continue
                val quirk = knownMismatches[key to number]
                assertTrue(
                    quirk != null && quirk.first == marks && quirk.second == parsed.keys.toList(),
                    "$key #$number: marks $marks, footnotes ${parsed.keys}",
                )
                seenQuirks += key to number
            }
        }
        assertEquals(knownMismatches.keys, seenQuirks, "an allowlisted quirk no longer occurs: remove it")
        assertTrue(totalMarks > 1000, "the editions have thousands of marks, got $totalMarks")
    }

    @Test
    fun everyFootnoteHasTextAndTheSplitGivesTheTextBack() = runBlocking {
        for (key in TranslationCatalog.bundledKeys) {
            val texts = bundled.all(key)
            for ((number, raw) in bundled.footnotes(key)) {
                TranslationFootnotes.parse(raw).forEach { (n, body) -> assertTrue(body.isNotBlank(), "$key #$number [$n] is empty") }
            }
            for (number in 1..QuranFacts.AYAH_COUNT step 7) {
                val text = texts[number] ?: continue
                val joined = TranslationFootnotes.split(text).joinToString("") {
                    when (it) {
                        is TranslationSegment.Plain -> it.text
                        is TranslationSegment.Marker -> it.raw
                    }
                }
                assertEquals(text, joined, "$key #$number")
            }
        }
    }

    @Test
    fun anAyahOfAnEditionWithNotesHasThemForEveryMark() = runBlocking {
        val key = "qe:uzbek_sadiq"
        val number = bundled.footnotes(key).keys.min()
        val notes = TranslationFootnotes.parse(bundled.footnotes(key).getValue(number))
        val marks = TranslationFootnotes.markerNumbers(bundled.all(key).getValue(number))
        assertTrue(marks.isNotEmpty())
        assertEquals(marks.toSet(), notes.keys)
    }
}
