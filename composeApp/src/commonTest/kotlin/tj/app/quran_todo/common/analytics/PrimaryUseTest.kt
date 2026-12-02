package tj.app.quran_todo.common.analytics

import kotlin.test.Test
import kotlin.test.assertEquals

class PrimaryUseTest {
    private fun use(
        reading: Long = 0,
        listening: Long = 0,
        meaning: Long = 0,
        memorising: Long = 0,
    ) = PrimaryUse.classify(UsageTotals(reading, listening, meaning, memorising, activeDays = 1))

    @Test
    fun nothingIsNone() {
        assertEquals(PrimaryUse.NONE, PrimaryUse.classify(UsageTotals()))
    }

    @Test
    fun tooLittleActivityIsNone() {
        // 119 seconds of listening is under the 120 seconds minimum; 120 is enough.
        assertEquals(PrimaryUse.NONE, use(listening = 119))
        assertEquals(PrimaryUse.LISTENING, use(listening = 120))
        // 7 ayahs are 105 seconds, 8 are 120.
        assertEquals(PrimaryUse.NONE, use(reading = 7))
        assertEquals(PrimaryUse.READING, use(reading = 8))
    }

    @Test
    fun eachKindCanWin() {
        assertEquals(PrimaryUse.READING, use(reading = 200))
        assertEquals(PrimaryUse.LISTENING, use(listening = 3_000))
        assertEquals(PrimaryUse.MEANING, use(meaning = 50))
        assertEquals(PrimaryUse.MEMORISING, use(memorising = 20))
    }

    @Test
    fun anExactHalfOfTheAttentionIsEnough() {
        // Reading 100 ayahs = 1500 s, listening 1500 s: tied, 50 % each, so mixed.
        assertEquals(PrimaryUse.MIXED, use(reading = 100, listening = 1_500))
        // Listening 1500 s vs reading 50 ayahs (750 s) and meaning 25 (750 s): listening has exactly 50 %.
        assertEquals(PrimaryUse.LISTENING, use(reading = 50, listening = 1_500, meaning = 25))
        // A little less of it is under half (1499 of 3029 s): mixed.
        assertEquals(PrimaryUse.MIXED, use(reading = 50, listening = 1_499, meaning = 26))
    }

    @Test
    fun noKindAboveHalfIsMixed() {
        // 40 % / 30 % / 30 %.
        assertEquals(PrimaryUse.MIXED, use(listening = 400, reading = 20, meaning = 10))
    }

    @Test
    fun aTieForFirstIsMixedEvenAboveTheMinimum() {
        assertEquals(PrimaryUse.MIXED, use(listening = 900, meaning = 30))
    }

    @Test
    fun theWeightsOfTheUnits() {
        // One lesson step is worth 90 seconds of attention, a meaning view 30, an ayah 15.
        assertEquals(90, PrimaryUse.MEMORISING_SECONDS)
        assertEquals(30, PrimaryUse.MEANING_SECONDS)
        assertEquals(15, PrimaryUse.READING_SECONDS)
        // 2 lesson steps (180 s) beat 100 s of listening with a share of 64 %.
        assertEquals(PrimaryUse.MEMORISING, use(memorising = 2, listening = 100))
    }

    @Test
    fun namesAreTheClosedWords() {
        assertEquals(
            listOf("reading", "listening", "meaning", "memorising", "mixed", "none"),
            PrimaryUse.entries.map { it.analyticsName },
        )
    }
}
