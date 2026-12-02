package tj.app.quran_todo.common.analytics

import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The events of the old interface (the home, surah and stats ones of the `presentation` package and the old `App.kt` onboarding) were
 * removed from the code. This list documents the names so that nobody puts one back into [AnalyticsEvents] by accident
 * (a cheap regression guard; it scans nothing at runtime).
 */
class RemovedEventNamesTest {
    private val removedEventNames = listOf(
        "home_surah_deleted",
        "home_surah_saved",
        "home_surah_status_changed",
        "home_surah_opened",
        "home_review_completed",
        "home_offline_package_started",
        "home_offline_package_completed",
        "home_offline_package_partial",
        "home_focus_session_completed",
        "home_cloud_sync_started",
        "home_cloud_sync_success",
        "home_cloud_restore_started",
        "home_cloud_restore_skipped",
        "home_cloud_restore_success",
        "home_quran_refresh_started",
        "home_quran_refresh_success",
        "home_quran_refresh_failed",
        "home_filter_changed",
        "home_bulk_status_changed",
        "home_mistakes_filter_toggled",
        "surah_status_changed",
        "surah_translations_loaded",
        "surah_ayah_status_changed",
        "surah_ayah_status_cleared",
        "surah_note_saved",
        "surah_note_cleared",
        "surah_review_completed",
        "stats_report_window_changed",
        "settings_reading_size_changed",
        "tips_reset",
        "whats_new_shown",
        "whats_new_action",
    )

    @Test
    fun removedNamesAreNotInTheCatalog() {
        val catalog = AnalyticsEvents.all.map { it.name }.toSet()
        val back = removedEventNames.filter { it in catalog }
        assertTrue(back.isEmpty(), "Removed events are back in the catalog: $back")
    }

    @Test
    fun removedNamesHaveNoDuplicates() {
        assertTrue(removedEventNames.size == removedEventNames.toSet().size)
    }
}
