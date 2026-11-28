package tj.app.quran_todo.common.analytics

import org.koin.core.module.Module
import org.koin.core.scope.Scope
import org.koin.dsl.module
import tj.app.quran_todo.common.i18n.LanguageStorage
import tj.app.quran_todo.data.translation.TranslationChoice
import tj.app.quran_todo.hifz.EpochDayTicker
import tj.app.quran_todo.ui.platform.KeyValueStore
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.today.Goal
import tj.app.quran_todo.ui.today.GoalsResolver
import tj.app.quran_todo.ui.today.TabId
import tj.app.quran_todo.ui.today.TodayPrefs

/**
 * The two singles of the usage analytics, for both platforms: the [UsageLedger] (counters on the device) and the [UsageSummary]
 * (the weekly user properties, behind the consent of [UiPrefs.analyticsEnabled]). [store] is the file of `UiPrefs` of the platform.
 */
fun usageAnalyticsModule(store: Scope.() -> KeyValueStore): Module = module {
    single {
        val ticker = get<EpochDayTicker>()
        UsageLedger(store = store(), today = { ticker.day.value })
    }
    single {
        val ticker = get<EpochDayTicker>()
        val prefs = get<UiPrefs>()
        UsageSummary(
            ledger = get(),
            store = store(),
            consent = { prefs.analyticsEnabled.value },
            today = { ticker.day.value },
        )
    }
}

/** What [UsageSummary] needs to know about the set-up of the person, read from the preferences. */
fun usageContextOf(uiPrefs: UiPrefs, todayPrefs: TodayPrefs): UsageContext {
    val settings = todayPrefs.settings.value
    val goals = GoalsResolver.resolve(settings.storedGoals, uiPrefs.onboardingGoals.value, hasPlan = false, hasKhatm = false)
    val tabs = settings.tabs
    val language = LanguageStorage.getSavedLanguage() ?: LanguageStorage.getDeviceLanguage()
    val origin = runCatching {
        if (TranslationChoice.selection.editionFor(language).isLegacyDefault) AnalyticsValues.ORIGIN_LEGACY_DEFAULT
        else AnalyticsValues.ORIGIN_CHOSEN
    }.getOrNull()
    return UsageContext(
        goals = Goal.analyticsValue(goals),
        firstTab = if (tabs.launchTab() == TabId.TODAY) AnalyticsValues.SOURCE_TODAY else AnalyticsValues.TAB_QURAN,
        todayVisible = settings.todayVisible,
        translationTextSizeSp = uiPrefs.translationTextSize.value,
        translationOrigin = origin,
    )
}

/** Runs the weekly summary if it is due (one call at the start of the app; a no-op without consent). */
fun UsageSummary.runIfDue(uiPrefs: UiPrefs, todayPrefs: TodayPrefs): Boolean = runIfDue { usageContextOf(uiPrefs, todayPrefs) }
