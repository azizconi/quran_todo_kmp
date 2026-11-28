package tj.app.quran_todo.common.analytics

import tj.app.quran_todo.ui.navigation.Dest

/**
 * The `screen_name` of every destination (docs/redesign/ANALYTICS_SCREENS_PLAN.md, 3.1). The `when` has no `else`: a new [Dest] does not
 * compile until it gets a name, and `AnalyticsCatalogTest` checks that every name is in [AnalyticsScreens]. [Dest.Home] is the lesson tab
 * ("home", the historic name), [Dest.Progress] the progress tab; the tabs of the Today bar have their own names in `TabId`.
 */
val Dest.analyticsName: String
    get() = when (this) {
        Dest.Onboarding -> AnalyticsScreens.ONBOARDING
        Dest.Home -> AnalyticsScreens.TAB_LESSON
        is Dest.Reader -> AnalyticsScreens.READER
        is Dest.Mushaf -> AnalyticsScreens.MUSHAF
        Dest.Lesson -> AnalyticsScreens.LESSON
        Dest.Plan -> AnalyticsScreens.PLAN
        Dest.Quiz -> AnalyticsScreens.QUIZ
        is Dest.TellApart -> AnalyticsScreens.TELL_APART
        Dest.Memorize -> AnalyticsScreens.MEMORIZE
        Dest.Progress -> AnalyticsScreens.TAB_PROGRESS
        Dest.MySurahs -> AnalyticsScreens.MY_SURAHS
        Dest.MyGoals -> AnalyticsScreens.MY_GOALS
        is Dest.Khatm -> AnalyticsScreens.KHATM
        Dest.Ramadan -> AnalyticsScreens.RAMADAN
        Dest.RamadanNights -> AnalyticsScreens.RAMADAN_NIGHTS
        Dest.RamadanSummary -> AnalyticsScreens.RAMADAN_SUMMARY
        Dest.KhatmByPrayers -> AnalyticsScreens.KHATM_BY_PRAYERS
        is Dest.Feed -> AnalyticsScreens.FEED
        Dest.Bookmarks -> AnalyticsScreens.BOOKMARKS
        Dest.ProgressDetails -> AnalyticsScreens.PROGRESS_DETAILS
        Dest.Notes -> AnalyticsScreens.NOTES
        Dest.Settings -> AnalyticsScreens.SETTINGS
        Dest.Features -> AnalyticsScreens.FEATURES
        Dest.TextSize -> AnalyticsScreens.TEXT_SIZE
        Dest.Downloads -> AnalyticsScreens.DOWNLOADS
        Dest.HardDrill -> AnalyticsScreens.HARD_DRILL
        Dest.Privacy -> AnalyticsScreens.PRIVACY
        Dest.Sources -> AnalyticsScreens.SOURCES
        is Dest.Tafsir -> AnalyticsScreens.TAFSIR
        Dest.Catalog -> AnalyticsScreens.CATALOG
    }
