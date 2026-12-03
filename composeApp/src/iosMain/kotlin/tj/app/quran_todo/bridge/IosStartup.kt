package tj.app.quran_todo.bridge

import org.koin.mp.KoinPlatform
import tj.app.quran_todo.common.i18n.LanguageStorage
import tj.app.quran_todo.common.startup.BackgroundWarmup
import tj.app.quran_todo.common.startup.StartupTiming
import tj.app.quran_todo.ui.state.HomeViewModel
import tj.app.quran_todo.common.theme.ThemeStorage
import tj.app.quran_todo.ui.onboarding.OnboardingGate
import tj.app.quran_todo.ui.platform.iosPrefs
import tj.app.quran_todo.ui.state.OnboardingFlags
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.today.TodayPrefs
import tj.app.quran_todo.ui.update.UpdateWelcomeGate

/**
 * The start-of-app decisions for SwiftUI (the iOS twin of `OnboardingGateAndroid` / `OnboardingStartup`): reads the stored flags
 * straight from the preferences file (no Koin needed, so it can run before the first frame) and decides. Call once per launch.
 */
object IosStartup {
    private val prefs get() = iosPrefs(UiPrefs.PREFS_NAME)

    /**
     * Call once when the first screen has appeared (the `.task` of the app root): after a second the background queue loads the chosen
     * translation and then the whole Quran, one after another (see [BackgroundWarmup]). Later calls do nothing.
     */
    fun startBackgroundWarmup() {
        StartupTiming.mark { "first screen appeared" }
        BackgroundWarmup.start(KoinPlatform.getKoin().get<HomeViewModel>())
    }

    fun flags(): OnboardingFlags = OnboardingFlags(
        completed = prefs.getBoolean(UiPrefs.KEY_ONBOARDING_COMPLETED, false),
        v2Started = prefs.getBoolean(UiPrefs.KEY_ONBOARDING_V2_STARTED, false),
        whatsNewShown = prefs.getBoolean(UiPrefs.KEY_WHATS_NEW_SHOWN, false),
        updateWelcomeShown = prefs.getBoolean(UiPrefs.KEY_UPDATE_WELCOME_SHOWN, false),
    )

    /**
     * The gate. iOS has no older version whose users could "update" into this one, so the Android rule «language and font saved, onboarding
     * never started = an existing user» is switched off here ([v2Started] is passed as true): a fresh install always shows the onboarding,
     * even when the language or the font was saved before it was marked as started (a language chosen on its first step, a relaunch).
     */
    fun resolveGate(): OnboardingGate {
        val flags = flags()
        val gate = OnboardingGate.decide(
            completed = flags.completed,
            languageSaved = LanguageStorage.getSavedLanguage() != null,
            fontSaved = ThemeStorage.getSavedReadingFontStyle() != null,
            v2Started = true,
        )
        if (gate == OnboardingGate.ExistingUser) prefs.putBoolean(UiPrefs.KEY_ONBOARDING_COMPLETED, true)
        return gate
    }

    /**
     * Whether the welcome for people who updated is due (phase 5, A): [gate] is the result of [resolveGate] of this launch. Saved goals
     * ([tj.app.quran_todo.ui.today.TodayPrefs.KEY_GOALS]) mean the screen is already the person's own.
     */
    fun updateWelcomePending(gate: OnboardingGate): Boolean {
        val pending = UpdateWelcomeGate.pending(flags(), goalsExplicit = prefs.contains(TodayPrefs.KEY_GOALS), launchGate = gate)
        // People who update come to read: the Quran is the first tab behind the welcome already (written once, never over a stored choice).
        if (pending && !prefs.contains(TodayPrefs.KEY_TODAY_FIRST)) prefs.putBoolean(TodayPrefs.KEY_TODAY_FIRST, false)
        return pending
    }
}
