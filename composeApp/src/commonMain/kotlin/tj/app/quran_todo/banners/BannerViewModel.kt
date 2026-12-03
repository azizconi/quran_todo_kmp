package tj.app.quran_todo.banners

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.Clock
import org.koin.core.qualifier.named
import org.koin.dsl.module
import tj.app.quran_todo.common.analytics.AppTelemetry
import tj.app.quran_todo.hifz.EpochDayTicker
import tj.app.quran_todo.hifz.HifzRepository
import tj.app.quran_todo.season.DebugDay
import tj.app.quran_todo.season.IslamicCalendar
import tj.app.quran_todo.season.SeasonCards
import tj.app.quran_todo.season.SeasonPrefs
import tj.app.quran_todo.season.currentMinuteOfDay

/** What the platform knows about the app itself. */
class BannerAppInfo(val platform: BannerPlatform, val appVersion: String)

/** Koin qualifier of the [tj.app.quran_todo.ui.platform.KeyValueStore] of the banners; each platform binds it. */
val BannerStoreQualifier = named("banner_store")

/**
 * The banners (PROMO_BANNERS_PLAN). A platform binds [BannerAppInfo], a store named [BannerStoreQualifier] and the shared
 * `HttpClient`; the season module gives the calendar and [SeasonPrefs]. Android declares the view model again with its debug day.
 */
val bannerModule = module {
    single {
        BannerRepository(
            client = get(), store = get(BannerStoreQualifier), nowMillis = { Clock.System.now().toEpochMilliseconds() }, images = get(),
        )
    }
    single { BannerState(get(BannerStoreQualifier)) }
    single { FeaturesSeen(get(BannerStoreQualifier)).also(FeatureMarks::attach) }
    factory {
        BannerViewModel(
            debugDay = DebugDay.override, ticker = get(), calendar = get(), seasonPrefs = get(), hifz = get(),
            repository = get(), state = get(), features = get(), app = get(),
        )
    }
}

/** App start (background): [FeatureMarks] starts listening, the file is fetched when due, and its photos are downloaded. Never throws. */
suspend fun startBanners(repository: BannerRepository, features: FeaturesSeen) {
    FeatureMarks.attach(features)
    repository.refreshIfDue()
    repository.ensureImages()
}

/** The banner of the home screen; [choice] null shows nothing. */
@Immutable
data class BannerUi(val today: Int = 0, val choice: BannerChoice? = null)

/**
 * Picks the one banner of Today ([BannerRules]) from the file, the season of the day, the person and what this device remembers.
 * The screen passes the language and the Hifz+ state ([bind]): they live in the UI of each platform.
 */
class BannerViewModel(
    debugDay: StateFlow<Int?>,
    ticker: EpochDayTicker,
    private val calendar: IslamicCalendar,
    seasonPrefs: SeasonPrefs,
    hifz: HifzRepository,
    repository: BannerRepository,
    private val state: BannerState,
    features: FeaturesSeen,
    private val app: BannerAppInfo,
    private val minuteOfDay: () -> Int = ::currentMinuteOfDay,
) : ViewModel() {
    private data class Person(val language: String, val hasPlus: Boolean)

    private data class Day(val day: Int, val seasons: Set<String>, val hasSeasonCard: Boolean)

    private val person = MutableStateFlow<Person?>(null)

    private val today: Flow<Int> = combine(ticker.day, debugDay) { real, override -> override ?: real }

    private val hasKhatm: Flow<Boolean> = hifz.khatm().map { it != null }.catch { emit(false) }

    /** The season of the day, and whether Today shows a season card (the same pick as `SeasonCardViewModel`). */
    private val days: Flow<Day> = combine(today, hasKhatm, seasonPrefs.dismissed) { day, khatm, dismissed ->
        val seasons = calendar.seasonsOn(day)
        val closed = if (dismissed.first == day) dismissed.second else emptySet()
        Day(day, BannerSeasons.keys(seasons), SeasonCards.pick(seasons, minuteOfDay(), khatm, closed) != null)
    }

    private data class Inputs(val file: BannerFile?, val images: Map<String, String>)

    private val inputs: Flow<Inputs> = combine(repository.files, repository.imagesReady, ::Inputs)

    val ui: StateFlow<BannerUi> = combine(days, inputs, state.memories, features.seen, person) { day, input, memory, seen, who ->
        if (who == null) return@combine BannerUi(day.day)
        val context = BannerContext(
            epochDay = day.day,
            platform = app.platform,
            appVersion = app.appVersion,
            language = who.language,
            hasPlus = who.hasPlus,
            daysSinceInstall = day.day - state.firstDay(day.day),
            featuresSeen = seen,
            seasons = day.seasons,
            hasSeasonCard = day.hasSeasonCard,
        )
        BannerUi(day.day, BannerRules.pick(input.file, context, memory, input.images))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), BannerUi(ticker.day.value))

    /** The interface language code (`ru`) and whether the person has Hifz+ (always false on Android). */
    fun bind(language: String, hasPlus: Boolean) {
        person.value = Person(language, hasPlus)
    }

    /** The banner is on screen: counts its day (once a day) and logs `banner_shown`. */
    fun shown() {
        val (day, choice) = ui.value.let { it.today to (it.choice ?: return) }
        if (state.markShown(choice.banner.id, day)) log("banner_shown", choice)
    }

    /** The button: the banner never comes back; returns the link the screen opens. */
    fun tapped(): BannerChoice? {
        val choice = ui.value.choice ?: return null
        log("banner_tapped", choice)
        state.dismiss(choice.banner.id)
        return choice
    }

    /** The cross. */
    fun dismiss() {
        val choice = ui.value.choice ?: return
        log("banner_dismissed", choice)
        state.dismiss(choice.banner.id)
    }

    private fun log(event: String, choice: BannerChoice) {
        val kind = choice.target?.kind?.name?.lowercase() ?: "web"
        AppTelemetry.logEvent(event, mapOf("banner_id" to choice.banner.id.take(MAX_PARAM), "link_kind" to kind))
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val MAX_PARAM = 100
    }
}
