package tj.app.quran_todo.common.audio

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.settings.ReaderPracticeSettings
import tj.app.quran_todo.common.settings.SurahReaderPreferences
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AyahInterludeTest {
    private class FakeOutput : ReaderAudioOutput {
        val played = mutableListOf<String>()
        var completion: () -> Unit = {}
        fun complete() = completion()
        override fun play(url: String, onError: () -> Unit, onComplete: () -> Unit) {
            played += url
            completion = onComplete
        }
        override fun pause() {}
        override fun resume() {}
        override fun setPlaybackSpeed(speed: Float) {}
        override fun getPositionMs() = 0L
        override fun getDurationMs() = 1_000L
        override fun stop() {}
    }

    private fun TestScope.session(output: FakeOutput, practice: ReaderPracticeSettings = ReaderPracticeSettings(true, 1, 3, 1, 0)): ReaderAudioSession =
        ReaderAudioSession(
            backgroundScope, output,
            source = { ayah, _ -> ayah.numberInSurah.toString() },
            nowMs = { testScheduler.currentTime }, persistPosition = { _, _ -> },
        ).also { it.configure(1, (1..3).map { number -> ReaderAudioAyah(number, number) }, SurahReaderPreferences(), practice, 1) }

    @Test
    fun theSessionWaitsForTheHookBeforeTheNextAyah() = runTest {
        val output = FakeOutput()
        val session = session(output)
        val gate = CompletableDeferred<Unit>()
        val told = mutableListOf<Pair<Int, Int>>()
        session.interlude = AyahInterlude { surah, ayah ->
            told += surah to ayah
            gate.await()
        }
        session.toggle()
        runCurrent()
        output.complete()
        runCurrent()
        assertEquals(listOf(1 to 1), told)
        assertEquals(listOf("1"), output.played)
        assertTrue(session.state.value.isPlaying)
        advanceTimeBy(5_000)
        runCurrent()
        assertEquals(listOf("1"), output.played)
        gate.complete(Unit)
        runCurrent()
        assertEquals(listOf("1", "2"), output.played)
        session.close()
    }

    @Test
    fun aPauseCutsTheHookShortAndPlayGoesOnToTheNextAyah() = runTest {
        val output = FakeOutput()
        val session = session(output)
        var cancelled = false
        session.interlude = AyahInterlude { _, _ ->
            try {
                delay(60_000)
            } finally {
                cancelled = true
            }
        }
        session.toggle()
        runCurrent()
        output.complete()
        runCurrent()
        assertFalse(cancelled)
        session.toggle() // pause during the spoken translation
        runCurrent()
        assertTrue(cancelled)
        assertFalse(session.state.value.isPlaying)
        assertTrue(session.state.value.canResume)
        advanceTimeBy(120_000)
        runCurrent()
        assertEquals(listOf("1"), output.played)
        session.toggle() // play: the rest of the translation is not read, the next ayah starts
        runCurrent()
        assertEquals(listOf("1", "2"), output.played)
        assertTrue(session.state.value.isPlaying)
        session.close()
    }

    @Test
    fun aStopCutsTheHookShort() = runTest {
        val output = FakeOutput()
        val session = session(output)
        var cancelled = false
        session.interlude = AyahInterlude { _, _ ->
            try {
                delay(60_000)
            } finally {
                cancelled = true
            }
        }
        session.toggle()
        runCurrent()
        output.complete()
        runCurrent()
        session.stop()
        runCurrent()
        assertTrue(cancelled)
        advanceTimeBy(120_000)
        runCurrent()
        assertEquals(listOf("1"), output.played)
        session.close()
    }

    @Test
    fun theHookIsNotCalledInTheEchoMode() = runTest {
        val output = FakeOutput()
        val session = session(output, ReaderPracticeSettings(true, 1, 3, 1, 0, echo = true))
        var calls = 0
        session.interlude = AyahInterlude { _, _ -> calls++ }
        session.toggle()
        runCurrent()
        output.complete()
        runCurrent()
        assertEquals(0, calls)
        session.close()
    }

    @Test
    fun theHookIsNotCalledInTheSequenceOfALesson() = runTest {
        val output = FakeOutput()
        val session = session(output)
        var calls = 0
        session.interlude = AyahInterlude { _, _ -> calls++ }
        session.playScript(listOf(0, 1))
        runCurrent()
        output.complete()
        runCurrent()
        assertEquals(0, calls)
        assertEquals(listOf("1", "2"), output.played)
        session.close()
    }

    @Test
    fun theLastAyahIsReadTooBeforeTheSessionEnds() = runTest {
        val output = FakeOutput()
        val session = session(output, ReaderPracticeSettings(true, 3, 3, 1, 0))
        session.select(2)
        var told = 0
        session.interlude = AyahInterlude { _, ayah -> told = ayah }
        session.toggle()
        runCurrent()
        output.complete()
        runCurrent()
        assertEquals(3, told)
        assertFalse(session.state.value.isPlaying)
        session.close()
    }

    // -- The voice that reads the translation ------------------------------------------------------------------

    private class FakeVoice(var available: Boolean = true) : TranslationVoice {
        val spoken = mutableListOf<Pair<String, AppLanguage>>()
        var stops = 0
        override fun available(language: AppLanguage) = available
        override suspend fun speak(text: String, language: AppLanguage): Boolean {
            spoken += text to language
            return true
        }

        override fun stop() {
            stops++
        }
    }

    @Test
    fun theInterludeReadsTheTranslationAsStored() = runTest {
        val voice = FakeVoice()
        val stored = "  Во имя Аллаха, Милостивого,  Милосердного!\n"
        var asked = 0
        val interlude = TranslationInterlude(
            voice = voice,
            language = { AppLanguage.RU },
            translationOf = { _, _ ->
                asked++
                mapOf(1 to stored, 2 to "Хвала Аллаху")
            },
            voiceLanguage = { it },
        )
        interlude.afterAyah(1, 1)
        interlude.afterAyah(1, 2)
        // The text goes to the voice unchanged; the translation of the surah is asked for once.
        assertEquals(listOf(stored to AppLanguage.RU, "Хвала Аллаху" to AppLanguage.RU), voice.spoken)
        assertEquals(1, asked)
        // An ayah without a translation is silent.
        interlude.afterAyah(1, 3)
        assertEquals(2, voice.spoken.size)
    }

    @Test
    fun withoutAVoiceTheInterludeIsSilentAndSaysSo() = runTest {
        val voice = FakeVoice(available = false)
        val interlude = TranslationInterlude(voice, { AppLanguage.TG }, { _, _ -> mapOf(1 to "x") }, voiceLanguage = { it })
        assertTrue(interlude.voiceMissing())
        interlude.afterAyah(1, 1)
        assertTrue(voice.spoken.isEmpty())
        voice.available = true
        assertFalse(interlude.voiceMissing())
    }

    @Test
    fun theKeysOfASurahAreTheNumbersInsideIt() {
        assertEquals(mapOf(1 to "a", 2 to "b"), TranslationInterlude.byAyahInSurah(2, mapOf(8 to "a", 9 to "b")))
    }
}
