package tj.app.quran_todo.ui.state

import tj.app.quran_todo.ui.platform.MemoryKeyValueStore

/** The platform storages behind [UiPrefs] in memory (the real ones need an Android context). */
class FakeLegacyReaderSettings(
    var themeSaved: Boolean = true,
    var playbackSurah: Int? = null,
    var playbackAyah: Int? = null,
    var translation: Boolean? = null,
) : LegacyReaderSettings {
    override fun themeModeSaved() = themeSaved
    override fun lastPlaybackSurah() = playbackSurah
    override fun lastPlaybackAyahNumber() = playbackAyah
    override fun showTranslation() = translation
    override fun saveShowTranslation(on: Boolean) {
        translation = on
    }
}

/** A [UiPrefs] over memory, for the tests of stage 3. */
fun testUiPrefs(store: MemoryKeyValueStore = MemoryKeyValueStore(), legacy: FakeLegacyReaderSettings = FakeLegacyReaderSettings()) =
    UiPrefs(store, legacy)
