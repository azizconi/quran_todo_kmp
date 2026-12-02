package tj.app.quran_todo.debug

/**
 * DEBUG ONLY, for store screenshots (docs/redesign/STORE_SCREENS_V4.md): the frozen states the screens read. Only the debug build of
 * `androidApp` fills them (`DemoHooks` in androidApp/src/debug reads the intent extras); the release build has no code that sets them, so
 * every field stays null there.
 */
object DemoScreenshot {
    /** The frozen state to draw (`memory`, `echo`, `report`, `quiz`, `feed`, `translations`) or null. */
    @Volatile
    var mode: String? = null

    /** The wallpaper look asked for by the debug hooks, or null. */
    @Volatile
    var wallpaperStyle: String? = null

    /** The last ayah of the wallpaper range asked for by the debug hooks (the first is in the link), or null. */
    @Volatile
    var wallpaperTo: Int? = null
}
