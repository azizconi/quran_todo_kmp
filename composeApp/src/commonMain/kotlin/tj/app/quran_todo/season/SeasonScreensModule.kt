package tj.app.quran_todo.season

import org.koin.dsl.module
import tj.app.quran_todo.ui.reminder.ReminderSurahNames

/**
 * The bindings of the season screens (package J), on top of S's `seasonModule` (the calendar). The platform adds `SeasonPrefs` and the
 * `SeasonNotifyController`; the Android module declares the two view models again with the debug day, as `khatmUiModule` does.
 */
val seasonScreensModule = module {
    single { SeasonSurahNames(ReminderSurahNames(get(), get())) }
    factory {
        SeasonCardViewModel(debugDay = DebugDay.override, calendar = get(), ticker = get(), prefs = get(), hifz = get())
    }
    factory {
        RamadanViewModel(
            debugDay = DebugDay.override,
            hijri = get<IslamicCalendar>().asConverter(),
            hifz = get(), ticker = get(), prefs = get(),
        )
    }
}
