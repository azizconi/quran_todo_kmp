package tj.app.quran_todo.ui.today

import tj.app.quran_todo.data.bundled.QuranFacts
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Golden values taken from `iosApp/iosApp/Features/Widgets/DayAyah.swift` (the table and the stride 11). When the Swift table changes,
 * change [Kotlin table][DayAyah.refs] and this golden with it.
 */
class DayAyahTest {
    private val goldenTable = "1:5,1:6,2:45,2:152,2:153,2:186,2:201,3:8,3:139,3:173,3:200,4:28,6:162,7:56,7:199,8:46,9:51,10:62,13:28,14:7," +
        "14:40,15:99,16:128,17:9,17:80,18:10,18:46,20:25,20:114,23:118,25:74,28:24,29:69,33:41,35:10,36:58,39:10,39:53,40:60,41:34," +
        "42:43,47:7,49:10,49:13,50:16,51:56,54:17,55:13,64:11,65:3,67:2,73:4,76:9,87:14,91:9,93:3,93:5,94:5,94:6,94:7,103:3,112:1"

    @Test
    fun theTableIsTheSwiftTable() {
        assertEquals(goldenTable, DayAyah.refs.joinToString(",") { "${it.surah}:${it.ayah}" })
        assertEquals(62, DayAyah.refs.size)
        assertEquals(11, DayAyah.STRIDE)
    }

    @Test
    fun theDaysPickTheSameAyahsAsSwift() {
        val golden = mapOf(
            0 to (1 to 5), 1 to (4 to 28), 2 to (16 to 128), 3 to (33 to 41), 10 to (64 to 11), 59 to (23 to 118),
            60 to (42 to 43), 61 to (73 to 4), -1 to (73 to 4), -5 to (3 to 8), 19_000 to (103 to 3), 20_420 to (93 to 5),
        )
        for ((day, expected) in golden) {
            assertEquals(DayAyah.Ref(expected.first, expected.second), DayAyah.pick(day), "epoch day $day")
        }
    }

    @Test
    fun everyAyahComesOnceBeforeAnyRepeats() {
        val n = DayAyah.refs.size
        assertEquals(n, (0 until n).map { DayAyah.pick(it) }.toSet().size)
    }

    @Test
    fun everyAyahOfTheTableExists() {
        assertTrue(DayAyah.refs.all { it.surah in 1..114 && it.ayah in 1..QuranFacts.ayahCount(it.surah) })
    }
}
