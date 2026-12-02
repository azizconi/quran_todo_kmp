package tj.app.quran_todo.ui.khatm

import org.koin.android.ext.koin.androidContext
import org.koin.compose.viewmodel.dsl.viewModel
import org.koin.dsl.module
import tj.app.quran_todo.khatm.HijriConverter
import tj.app.quran_todo.season.IslamicCalendar
import tj.app.quran_todo.season.RegionProvider
import tj.app.quran_todo.season.SeasonStoreQualifier
import tj.app.quran_todo.season.seasonModule
import tj.app.quran_todo.ui.platform.SharedPreferencesStore
import tj.app.quran_todo.ui.state.UiPrefs
import java.util.Locale

/**
 * The reading plan and Ramadan (task F5b). The repository, the day ticker, the shared home view model, the playback controller and the
 * preferences are Koin singles that come in through the constructor, never through `koinViewModel`.
 *
 * Also binds the platform side of the season calendar (task S): Umm al-Qura of `android.icu`, the device region code, the store of the
 * cached calendar file (the UI prefs file, own keys).
 */
val khatmUiModule = module {
    includes(seasonModule)
    single<HijriConverter> { IcuHijriConverter }
    single { RegionProvider { Locale.getDefault().country.takeIf { it.isNotBlank() } } }
    single(SeasonStoreQualifier) { SharedPreferencesStore(androidContext(), UiPrefs.PREFS_NAME) as tj.app.quran_todo.ui.platform.KeyValueStore }
    viewModel {
        KhatmViewModel(
            debugDay = androidContext().let { context ->
                DebugToday.load(context)
                DebugToday.override
            },
            hijri = get<IslamicCalendar>().asConverter(),
            hifz = get(),
            ticker = get(),
            uiPrefs = get(),
            playback = get(),
            home = get(),
        )
    }
}
