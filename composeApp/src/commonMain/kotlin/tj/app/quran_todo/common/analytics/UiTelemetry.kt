package tj.app.quran_todo.common.analytics

/**
 * Full coverage of the UI (owner decision 2026-12-01, docs/redesign/ANALYTICS_FULL_PLAN.md): every tap, gesture and surah opening.
 * One entry point for both apps; Swift calls it as `UiTelemetry.shared`. Screen names come from [AnalyticsScreens]; element and
 * gesture ids are snake_case words fixed in code (the gate normalises them anyway), never user text.
 */
object UiTelemetry {
    /** Where the events go; replaced by unit tests. */
    internal var sink: (name: String, params: Map<String, String>) -> Unit = { name, params -> AppTelemetry.logEvent(name, params) }

    /** A tap on a button, row, tab, chip or switch. */
    fun tap(screen: String, element: String) {
        sink(AnalyticsEvents.UI_TAP, mapOf(AnalyticsParams.SCREEN_NAME to screen, AnalyticsParams.ELEMENT to element))
    }

    /** A gesture ([Gestures]) on [element] of [screen]. */
    fun gesture(screen: String, gesture: String, element: String = "content") {
        sink(
            AnalyticsEvents.UI_GESTURE,
            mapOf(AnalyticsParams.SCREEN_NAME to screen, AnalyticsParams.GESTURE to gesture, AnalyticsParams.ELEMENT to element),
        )
    }

    /** A surah (1..114) was opened; [source] says from where, [readingMode] is `list` or `mushaf`. */
    fun surahOpened(surah: Int, source: String, readingMode: String) {
        if (surah !in 1..114) return
        sink(
            AnalyticsEvents.SURAH_OPENED,
            mapOf(AnalyticsParams.SURAH to surah.toString(), AnalyticsParams.SOURCE to source, AnalyticsParams.READING_MODE to readingMode),
        )
    }

    /** The gesture words of `ui_gesture`. */
    object Gestures {
        const val SWIPE_LEFT = "swipe_left"
        const val SWIPE_RIGHT = "swipe_right"
        const val SWIPE_UP = "swipe_up"
        const val SWIPE_DOWN = "swipe_down"
        const val PINCH_IN = "pinch_in"
        const val PINCH_OUT = "pinch_out"
        const val LONG_PRESS = "long_press"
        const val DOUBLE_TAP = "double_tap"
        const val DRAG = "drag"

        /** Back: the system back button or gesture, or the edge swipe of a pushed screen. */
        const val BACK = "back"

        /** A sheet, dialog or menu closed without a choice: a swipe down, a tap on the scrim, the system back. */
        const val DISMISS = "dismiss"
    }
}
