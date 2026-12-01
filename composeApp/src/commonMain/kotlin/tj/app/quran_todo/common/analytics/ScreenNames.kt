package tj.app.quran_todo.common.analytics

import tj.app.quran_todo.ui.navigation.Dest
import kotlin.reflect.KClass

/**
 * The `screen_name` of every destination (docs/redesign/ANALYTICS_SCREENS_PLAN.md, 3.1). One map, read by the NavHost (by route class) and by [analyticsName];
 * `AnalyticsCatalogTest` checks that every [Dest] has a name and that every name is in [AnalyticsScreens]. [Dest.Home] is the lesson tab
 * ("home", the historic name), [Dest.Progress] the progress tab; the tabs of the Today bar have their own names in `TabId`.
 */
val destScreenNames: Map<KClass<out Dest>, String> = mapOf(
    Dest.Onboarding::class to AnalyticsScreens.ONBOARDING,
    Dest.Home::class to AnalyticsScreens.TAB_LESSON,
    Dest.Reader::class to AnalyticsScreens.READER,
    Dest.Mushaf::class to AnalyticsScreens.MUSHAF,
    Dest.Lesson::class to AnalyticsScreens.LESSON,
    Dest.Plan::class to AnalyticsScreens.PLAN,
    Dest.Quiz::class to AnalyticsScreens.QUIZ,
    Dest.TellApart::class to AnalyticsScreens.TELL_APART,
    Dest.Memorize::class to AnalyticsScreens.MEMORIZE,
    Dest.Progress::class to AnalyticsScreens.TAB_PROGRESS,
    Dest.MySurahs::class to AnalyticsScreens.MY_SURAHS,
    Dest.MyGoals::class to AnalyticsScreens.MY_GOALS,
    Dest.Khatm::class to AnalyticsScreens.KHATM,
    Dest.Ramadan::class to AnalyticsScreens.RAMADAN,
    Dest.RamadanNights::class to AnalyticsScreens.RAMADAN_NIGHTS,
    Dest.RamadanSummary::class to AnalyticsScreens.RAMADAN_SUMMARY,
    Dest.KhatmByPrayers::class to AnalyticsScreens.KHATM_BY_PRAYERS,
    Dest.Feed::class to AnalyticsScreens.FEED,
    Dest.Bookmarks::class to AnalyticsScreens.BOOKMARKS,
    Dest.Notes::class to AnalyticsScreens.NOTES,
    Dest.Settings::class to AnalyticsScreens.SETTINGS,
    Dest.SettingsPage::class to AnalyticsScreens.SETTINGS_PAGE,
    Dest.TextSize::class to AnalyticsScreens.TEXT_SIZE,
    Dest.Downloads::class to AnalyticsScreens.DOWNLOADS,
    Dest.HardDrill::class to AnalyticsScreens.HARD_DRILL,
    Dest.Privacy::class to AnalyticsScreens.PRIVACY,
    Dest.Sources::class to AnalyticsScreens.SOURCES,
    Dest.Tafsir::class to AnalyticsScreens.TAFSIR,
    Dest.Wallpaper::class to AnalyticsScreens.WALLPAPER,
    Dest.Tarawih::class to AnalyticsScreens.TARAWIH,
    Dest.Catalog::class to AnalyticsScreens.CATALOG,
)


val Dest.analyticsName: String
    get() = destScreenNames.getValue(this::class)
