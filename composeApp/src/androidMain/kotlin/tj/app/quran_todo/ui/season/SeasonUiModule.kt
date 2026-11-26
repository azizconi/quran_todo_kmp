package tj.app.quran_todo.ui.season

import org.koin.android.ext.koin.androidContext
import org.koin.compose.viewmodel.dsl.viewModel
import org.koin.dsl.module
import tj.app.quran_todo.khatm.HijriConverter
import tj.app.quran_todo.season.RamadanViewModel
import tj.app.quran_todo.season.SeasonCardViewModel
import tj.app.quran_todo.season.SeasonNotifyController
import tj.app.quran_todo.season.SeasonPrefs
import tj.app.quran_todo.season.seasonModule
import tj.app.quran_todo.ui.khatm.DebugToday
import tj.app.quran_todo.ui.khatm.IcuHijriConverter
import tj.app.quran_todo.ui.platform.SharedPreferencesStore
import tj.app.quran_todo.ui.reminder.AndroidReminderPlanner

/**
 * The seasons (package J): the card of Home, the Ramadan section and the seasonal notifications. The two view models take the debug day
 * (`DebugToday`) as the khatm one does, so `SET_DATE` shows Ramadan or Dhul Hijjah on an emulator.
 */
val seasonUiModule = module {
    includes(seasonModule)
    single<HijriConverter> { IcuHijriConverter }
    single { SeasonPrefs(SharedPreferencesStore(androidContext(), SeasonPrefs.PREFS_NAME)) }
    single { SeasonNotifyController(prefs = get(), planner = AndroidReminderPlanner(androidContext())) }
    viewModel {
        SeasonCardViewModel(
            debugDay = androidContext().let { context ->
                DebugToday.load(context)
                DebugToday.override
            },
            source = get(), ticker = get(), prefs = get(), hifz = get(),
        )
    }
    viewModel {
        RamadanViewModel(
            debugDay = androidContext().let { context ->
                DebugToday.load(context)
                DebugToday.override
            },
            hijri = get(), hifz = get(), ticker = get(), prefs = get(),
        )
    }
}
