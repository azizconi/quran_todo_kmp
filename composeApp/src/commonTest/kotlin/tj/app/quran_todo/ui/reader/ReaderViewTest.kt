package tj.app.quran_todo.ui.reader

import tj.app.quran_todo.ui.platform.MemoryKeyValueStore
import tj.app.quran_todo.ui.state.FakeLegacyReaderSettings
import tj.app.quran_todo.ui.state.ReaderLayout
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.state.testUiPrefs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReaderViewTest {
    @Test
    fun deriveGivesTheViewOfEveryPairOfTheOldSettings() {
        assertEquals(ReaderView.PAGES, ReaderView.derive(ReaderLayout.MUSHAF, true))
        assertEquals(ReaderView.PAGES, ReaderView.derive(ReaderLayout.MUSHAF, false))
        assertEquals(ReaderView.ARABIC_TRANSLATION, ReaderView.derive(ReaderLayout.LIST, true))
        assertEquals(ReaderView.ARABIC, ReaderView.derive(ReaderLayout.LIST, false))
    }

    @Test
    fun theViewsKnowWhatTheyShow() {
        assertEquals(ReaderLayout.MUSHAF, ReaderView.PAGES.layout)
        listOf(ReaderView.ARABIC_TRANSLATION, ReaderView.TRANSLATION, ReaderView.ARABIC).forEach { assertEquals(ReaderLayout.LIST, it.layout) }
        assertFalse(ReaderView.TRANSLATION.showsArabic)
        listOf(ReaderView.ARABIC_TRANSLATION, ReaderView.ARABIC, ReaderView.PAGES).forEach { assertTrue(it.showsArabic) }
        assertTrue(ReaderView.ARABIC_TRANSLATION.showsTranslation)
        assertTrue(ReaderView.TRANSLATION.showsTranslation)
        assertFalse(ReaderView.ARABIC.showsTranslation)
        assertFalse(ReaderView.PAGES.showsTranslation)
    }

    @Test
    fun aVisitThatCameForTheTranslationShowsItAndKeepsAViewThatAlreadyDoes() {
        // The pages and "Arabic" have no translation: the visit reads as Arabic with the translation.
        assertEquals(ReaderView.ARABIC_TRANSLATION, ReaderView.forVisit(ReaderView.PAGES, withTranslation = true))
        assertEquals(ReaderView.ARABIC_TRANSLATION, ReaderView.forVisit(ReaderView.ARABIC, withTranslation = true))
        // A view that shows it is the person's own choice and stays.
        assertEquals(ReaderView.TRANSLATION, ReaderView.forVisit(ReaderView.TRANSLATION, withTranslation = true))
        assertEquals(ReaderView.ARABIC_TRANSLATION, ReaderView.forVisit(ReaderView.ARABIC_TRANSLATION, withTranslation = true))
        // Any other visit is the saved view.
        ReaderView.entries.forEach { assertEquals(it, ReaderView.forVisit(it, withTranslation = false)) }
    }

    @Test
    fun theAyahHasALabelInPlainDigitsWhereverTheTranslationIsShown() {
        assertTrue(ReaderView.ARABIC_TRANSLATION.showsAyahLabel)
        assertTrue(ReaderView.TRANSLATION.showsAyahLabel)
        // The Arabic alone keeps the look of the mushaf; a visit that came for the translation shows it, so it has the label.
        assertFalse(ReaderView.ARABIC.showsAyahLabel)
        assertFalse(ReaderView.PAGES.showsAyahLabel)
        assertTrue(ReaderView.forVisit(ReaderView.PAGES, withTranslation = true).showsAyahLabel)
        assertEquals("94:5", ReaderView.ayahLabel(94, 5))
        assertEquals("2:255", ReaderView.ayahLabel(2, 255))
    }

    @Test
    fun keysRoundTripAndOfferedHasTheFourViews() {
        ReaderView.entries.forEach { assertEquals(it, ReaderView.fromKey(it.key)) }
        assertNull(ReaderView.fromKey("one_by_one"))
        assertNull(ReaderView.fromKey(null))
        assertEquals(4, ReaderView.Offered.size)
        assertEquals(ReaderView.entries.toSet(), ReaderView.Offered.toSet())
    }

    @Test
    fun theViewIsReadFromTheOldSettingsOnAnOldInstall() {
        val store = MemoryKeyValueStore().apply { putString(UiPrefs.KEY_READER_LAYOUT, ReaderLayout.LIST.name) }
        assertEquals(ReaderView.ARABIC_TRANSLATION, testUiPrefs(store, FakeLegacyReaderSettings(translation = true)).readerView.value)
        assertEquals(ReaderView.ARABIC, testUiPrefs(store, FakeLegacyReaderSettings(translation = false)).readerView.value)
        store.putString(UiPrefs.KEY_READER_LAYOUT, ReaderLayout.MUSHAF.name)
        assertEquals(ReaderView.PAGES, testUiPrefs(store, FakeLegacyReaderSettings(translation = true)).readerView.value)
    }

    @Test
    fun setReaderViewWritesTheLayoutAndTheTranslationFlag() {
        val legacy = FakeLegacyReaderSettings()
        val prefs = testUiPrefs(legacy = legacy)

        prefs.setReaderView(ReaderView.TRANSLATION)
        assertEquals(ReaderView.TRANSLATION, prefs.readerView.value)
        assertEquals(ReaderLayout.LIST, prefs.readerLayout.value)
        assertEquals(true, legacy.translation)

        prefs.setReaderView(ReaderView.ARABIC)
        assertEquals(ReaderLayout.LIST, prefs.readerLayout.value)
        assertEquals(false, legacy.translation)

        prefs.setReaderView(ReaderView.ARABIC_TRANSLATION)
        assertEquals(true, legacy.translation)

        // The pages change the layout and leave the translation flag: the text view comes back as it was.
        prefs.setReaderView(ReaderView.PAGES)
        assertEquals(ReaderLayout.MUSHAF, prefs.readerLayout.value)
        assertEquals(true, legacy.translation)
        prefs.setReaderLayout(ReaderLayout.LIST)
        assertEquals(ReaderView.ARABIC_TRANSLATION, prefs.readerView.value)
    }

    @Test
    fun theViewIsStoredAndComesBack() {
        val store = MemoryKeyValueStore()
        val legacy = FakeLegacyReaderSettings()
        testUiPrefs(store, legacy).setReaderView(ReaderView.TRANSLATION)
        assertEquals(ReaderView.TRANSLATION, testUiPrefs(store, legacy).readerView.value)
    }

    @Test
    fun theListLayoutDoesNotResetTheTranslationOnlyView() {
        val prefs = testUiPrefs()
        prefs.setReaderView(ReaderView.TRANSLATION)
        prefs.setReaderLayout(ReaderLayout.LIST)
        assertEquals(ReaderView.TRANSLATION, prefs.readerView.value)
        // The mushaf is the pages; back to the list the view is derived from the flag again.
        prefs.setReaderLayout(ReaderLayout.MUSHAF)
        assertEquals(ReaderView.PAGES, prefs.readerView.value)
        prefs.setReaderLayout(ReaderLayout.LIST)
        assertEquals(ReaderView.ARABIC_TRANSLATION, prefs.readerView.value)
    }

    @Test
    fun theOldTranslationSwitchMovesATextView() {
        val prefs = testUiPrefs()
        prefs.setReaderView(ReaderView.ARABIC)
        prefs.onTranslationSwitched(true)
        assertEquals(ReaderView.ARABIC_TRANSLATION, prefs.readerView.value)
        prefs.onTranslationSwitched(false)
        assertEquals(ReaderView.ARABIC, prefs.readerView.value)
        prefs.setReaderView(ReaderView.PAGES)
        prefs.onTranslationSwitched(true)
        assertEquals(ReaderView.PAGES, prefs.readerView.value)
    }
}
