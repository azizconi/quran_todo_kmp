package tj.app.quran_todo.common.analytics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import org.koin.compose.koinInject
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.theme.ThemeMode
import tj.app.quran_todo.ui.onboarding.OnboardingGate
import tj.app.quran_todo.ui.onboarding.OnboardingStartup
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.state.analyticsName
import tj.app.quran_todo.ui.today.TodayPrefs

/**
 * Keeps the user properties of the telemetry equal to the state of the app (docs/redesign/ANALYTICS_SCREENS_PLAN.md, 3.7): each one is
 * set when the app starts and again whenever its source changes, so Firebase attaches the current state to every event. The values
 * come from the closed lists of [AnalyticsValues] (the language is its two-letter code), never from text the person typed.
 *
 * Set here: `app_lang`, `theme`, `reader_mode`, `reminder`. `onb_state` is set by [UiPrefs] while the onboarding runs; for a person
 * who is past it (or an existing user who only updated) it is set here once at the start.
 */
@Composable
fun TelemetryUserProperties(
    uiPrefs: UiPrefs,
    language: AppLanguage,
    themeMode: ThemeMode,
    followsSystem: Boolean,
) {
    val readerLayout by uiPrefs.readerLayout.collectAsState()
    val reminderEnabled by uiPrefs.reminderEnabled.collectAsState()

    LaunchedEffect(language) {
        AppTelemetry.setUserProperty(AnalyticsUserProps.APP_LANG, language.name.lowercase())
    }
    LaunchedEffect(themeMode, followsSystem) {
        val theme = when {
            followsSystem -> AnalyticsValues.THEME_SYSTEM
            themeMode == ThemeMode.DARK -> AnalyticsValues.THEME_DARK
            else -> AnalyticsValues.THEME_LIGHT
        }
        AppTelemetry.setUserProperty(AnalyticsUserProps.THEME, theme)
    }
    LaunchedEffect(readerLayout) {
        AppTelemetry.setUserProperty(AnalyticsUserProps.READER_MODE, readerLayout.analyticsName)
    }
    // The reciter: at the start (the setter writes it on a change, this covers the saved value of an earlier session).
    val reciter by uiPrefs.reciter.collectAsState()
    LaunchedEffect(reciter) {
        AppTelemetry.setUserProperty(AnalyticsUserProps.RECITER, reciter.id)
    }
    LaunchedEffect(reminderEnabled) {
        AppTelemetry.setUserProperty(AnalyticsUserProps.REMINDER, if (reminderEnabled) AnalyticsValues.ON else AnalyticsValues.OFF)
    }
    // The weekly summary of what the app is used for: due once in 7 days, and only while the person agreed (the choice is read inside).
    val analyticsEnabled by uiPrefs.analyticsEnabled.collectAsState()
    val usageSummary = koinInject<UsageSummary>()
    val todayPrefs = koinInject<TodayPrefs>()
    LaunchedEffect(analyticsEnabled) {
        if (analyticsEnabled) usageSummary.runIfDue(uiPrefs, todayPrefs)
    }
    LaunchedEffect(Unit) {
        // While the onboarding is shown its view model sets the property (in progress); this is for everyone who is past it.
        when (OnboardingStartup.current().gate) {
            OnboardingGate.Passed -> AppTelemetry.setUserProperty(AnalyticsUserProps.ONB_STATE, AnalyticsValues.ONB_DONE)
            OnboardingGate.ExistingUser -> AppTelemetry.setUserProperty(AnalyticsUserProps.ONB_STATE, AnalyticsValues.ONB_EXISTING_USER)
            OnboardingGate.Show -> Unit
        }
    }
}
