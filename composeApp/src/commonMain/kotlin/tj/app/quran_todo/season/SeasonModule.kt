package tj.app.quran_todo.season

import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import org.koin.core.qualifier.named
import org.koin.dsl.module
import tj.app.quran_todo.khatm.HijriConverter
import tj.app.quran_todo.ui.platform.KeyValueStore
import tj.app.quran_todo.ui.state.UiPrefs

/** Koin qualifier of the [KeyValueStore] that keeps the cached calendar file; each platform binds it. */
val SeasonStoreQualifier = named("season_store")

/**
 * The season calendar. A platform binds [HijriConverter], [RegionProvider], [UiPrefs], the shared `HttpClient` and a
 * [KeyValueStore] named [SeasonStoreQualifier]; this module builds the repository and [IslamicCalendar] on top.
 */
val seasonModule = module {
    single {
        val prefs = get<UiPrefs>()
        val base = get<HijriConverter>()
        // The month decides how often the file is fetched; it must not depend on the file being loaded, so Umm al-Qura plus the offset.
        val plain = IslamicCalendar(base, { null }, { prefs.hijriOffset.value })
        CalendarRepository(
            client = get(),
            store = get(SeasonStoreQualifier),
            region = get(),
            nowMillis = { Clock.System.now().toEpochMilliseconds() },
            currentHijriMonth = { plain.hijriDate(todayEpochDay()).month },
        )
    }
    single {
        val prefs = get<UiPrefs>()
        val repository = get<CalendarRepository>()
        IslamicCalendar(
            hijri = get<HijriConverter>(),
            overrides = { repository.overrides() },
            userOffsetDays = { prefs.hijriOffset.value },
        )
    }
}

private fun todayEpochDay(): Int = Clock.System.todayIn(TimeZone.currentSystemDefault()).toEpochDays()

/** Non-blocking refresh at app start: call from a background scope; it swallows every failure. */
suspend fun CalendarRepository.refreshAtStart() {
    refreshIfDue()
}
