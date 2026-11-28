package tj.app.quran_todo.ui.today

import tj.app.quran_todo.common.analytics.AnalyticsScreens

/**
 * The three tabs of the app (plan 3, 2.1) as an identity, independent of their order on the bar. It is stored and mapped by [key],
 * never by position. The old `MainTab` keeps compiling until package Z removes it.
 */
enum class TabId(
    val key: String,
    /** The `logScreen` name while the tab is on screen. */
    val screenName: String,
) {
    TODAY("today", AnalyticsScreens.TAB_TODAY),
    QURAN("quran", AnalyticsScreens.TAB_QUARAN),
    SETTINGS("settings", AnalyticsScreens.TAB_SETTINGS),
    ;

    companion object {
        fun fromKey(key: String?): TabId? = entries.firstOrNull { it.key == key }
    }
}

/**
 * Which tabs are on the bar and in which order: Today can be hidden and can stand first or second; the Quran is always there; the
 * Settings are always last.
 */
data class TabConfig(
    val todayVisible: Boolean = true,
    val todayFirst: Boolean = true,
) {
    /** The bar from left to right: [Today, Quran, Settings], [Quran, Today, Settings] or [Quran, Settings]. */
    fun order(): List<TabId> = when {
        !todayVisible -> listOf(TabId.QURAN, TabId.SETTINGS)
        todayFirst -> listOf(TabId.TODAY, TabId.QURAN, TabId.SETTINGS)
        else -> listOf(TabId.QURAN, TabId.TODAY, TabId.SETTINGS)
    }

    /** The tab that opens first, and the "home tab" of links: the first one on the bar. */
    fun launchTab(): TabId = order().first()

    /** What system back does on [selected]: the launch tab, or null (leave the app) when [selected] is already it. */
    fun backTarget(selected: TabId): TabId? = launchTab().takeIf { selected != it }

    /** [id] when it is on the bar, else the Quran (a saved or linked Today while the tab is hidden). */
    fun resolve(id: TabId): TabId = if (id in order()) id else TabId.QURAN

    /** The tab restored from its saved [TabId.key], or the launch tab. */
    fun restore(key: String?): TabId = resolve(TabId.fromKey(key) ?: launchTab())

    companion object {
        val Default = TabConfig()
    }
}
