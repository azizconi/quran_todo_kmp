package tj.app.quran_todo.ui.state

import tj.app.quran_todo.common.similar.SimilarMarksMode
import tj.app.quran_todo.ui.platform.MemoryKeyValueStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SimilarMarksModeTest {
    @Test
    fun theOldBooleanIsMigrated() {
        val on = MemoryKeyValueStore().apply { putBoolean(UiPrefs.KEY_SIMILAR_MARKS, true) }
        assertEquals(SimilarMarksMode.Marks, testUiPrefs(on).similarMarksMode.value)
        assertTrue(testUiPrefs(on).similarMarks.value)
        val off = MemoryKeyValueStore().apply { putBoolean(UiPrefs.KEY_SIMILAR_MARKS, false) }
        assertEquals(SimilarMarksMode.Off, testUiPrefs(off).similarMarksMode.value)
        assertEquals(SimilarMarksMode.Off, testUiPrefs().similarMarksMode.value)
        assertTrue(testUiPrefs().similarColorEasyOnly.value)
    }

    @Test
    fun theNewKeyWinsAndTheBooleanFollows() {
        val store = MemoryKeyValueStore().apply { putBoolean(UiPrefs.KEY_SIMILAR_MARKS, false) }
        val prefs = testUiPrefs(store)
        prefs.setSimilarMarksMode(SimilarMarksMode.Color)
        assertTrue(prefs.similarMarks.value)
        assertEquals(true, store.getBoolean(UiPrefs.KEY_SIMILAR_MARKS, false)) // an older version reads it
        assertEquals(SimilarMarksMode.Color, testUiPrefs(store).similarMarksMode.value)
        prefs.setSimilarMarks(false)
        assertEquals(SimilarMarksMode.Off, prefs.similarMarksMode.value)
        prefs.setSimilarMarks(true)
        assertEquals(SimilarMarksMode.Marks, prefs.similarMarksMode.value)
        prefs.setSimilarColorEasyOnly(false)
        assertEquals(false, testUiPrefs(store).similarColorEasyOnly.value)
    }
}
