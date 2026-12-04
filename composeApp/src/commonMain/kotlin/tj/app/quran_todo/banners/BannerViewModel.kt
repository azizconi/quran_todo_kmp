package tj.app.quran_todo.banners

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.Clock
import org.koin.core.qualifier.named
import org.koin.dsl.module
import tj.app.quran_todo.common.analytics.AppTelemetry
import tj.app.quran_todo.hifz.EpochDayTicker
import tj.app.quran_todo.season.DebugDay
import tj.app.quran_todo.season.IslamicCalendar

/**
 * What the platform knows about the app itself. [bundledImages]: the photos inside the app, `bundle:<name>` → file path
 * ([BuiltInBanners]).
 */
class BannerAppInfo(val platform: BannerPlatform, val appVersion: String, val bundledImages: Map<String, String> = emptyMap())

/** Koin qualifier of the [tj.app.quran_todo.ui.platform.KeyValueStore] of the banners; each platform binds it. */
val BannerStoreQualifier = named("banner_store")

/**
 * The banners (PROMO_BANNERS_PLAN). A platform binds [BannerAppInfo], a store named [BannerStoreQualifier] and the shared
 * `HttpClient`; the season module gives the calendar. Android declares the view model again with its debug day.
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
            debugDay = DebugDay.override, ticker = get(), calendar = get(),
            repository = get(), state = get(), features = get(), app = get(),
        )
    }
}

/**
 * App start (background): [FeatureMarks] starts listening and the file is fetched when due ([always]: on every start, for a debug build,
 * so a new test file shows at once). The photos follow from [BannerViewModel.bind], which knows the language. Never throws.
 */
suspend fun startBanners(repository: BannerRepository, features: FeaturesSeen, always: Boolean = false) {
    FeatureMarks.attach(features)
    if (always) repository.refresh() else repository.refreshIfDue()
}

/**
 * The carousel of banners at the top of Today and of the Quran tab; [banners] empty shows nothing. [holdouts] are the A/B control
 * arms of today: nothing is drawn for them, the view model only counts them.
 */
@Immutable
data class BannerUi(val today: Int = 0, val banners: List<BannerChoice> = emptyList(), val holdouts: List<BannerChoice> = emptyList())

/**
 * The banners of today ([BannerRules]) from the file, the season of the day, the person and what this device remembers. The screen
 * passes the language and the Hifz+ state ([bind]): they live in the UI of each platform.
 */
class BannerViewModel(
    debugDay: StateFlow<Int?>,
    ticker: EpochDayTicker,
    private val calendar: IslamicCalendar,
    private val repository: BannerRepository,
    private val state: BannerState,
    features: FeaturesSeen,
    private val app: BannerAppInfo,
) : ViewModel() {
    private data class Person(val language: String, val hasPlus: Boolean)

    private val person = MutableStateFlow<Person?>(null)

    private val today: Flow<Int> = combine(ticker.day, debugDay) { real, override -> override ?: real }

    private data class Inputs(val file: BannerFile?, val images: Map<String, String>)

    private val inputs: Flow<Inputs> = combine(repository.files, repository.imagesReady, ::Inputs)

    val ui: StateFlow<BannerUi> = combine(today, inputs, state.memories, features.seen, person) { day, input, memory, seen, who ->
        if (who == null) return@combine BannerUi(day)
        val context = BannerContext(
            epochDay = day,
            platform = app.platform,
            appVersion = app.appVersion,
            language = who.language,
            hasPlus = who.hasPlus,
            daysSinceInstall = day - state.firstDay(day),
            featuresSeen = seen,
            seasons = BannerSeasons.keys(calendar.seasonsOn(day)),
        )
        val picked = BannerRules.pick(input.file, context, memory, input.images + app.bundledImages)
        BannerUi(day, picked.filterNot { it.holdout }, picked.filter { it.holdout })
    }.onEach { ui ->
        // The control arms "are on screen" while the carousel is (this flow runs only then): counted like a real banner.
        for (holdout in ui.holdouts) {
            if (state.markShown(holdout.banner.id, ui.today, holdout.variant)) log("banner_holdout", holdout)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), BannerUi(ticker.day.value))

    /** The interface language code (`ru`) and whether the person has Hifz+ (always false on Android). */
    fun bind(language: String, hasPlus: Boolean) {
        person.value = Person(language, hasPlus)
        if (photosFor == language) return
        photosFor = language
        // The photos of this language, again whenever a new file arrives.
        photos?.cancel()
        photos = viewModelScope.launch { repository.files.collect { repository.ensureImages(language) } }
    }

    private var photosFor: String? = null
    private var photos: Job? = null

    /** The banner [id] is the page on screen: logs `banner_shown` once a day per banner. */
    fun shown(id: String) {
        val ui = ui.value
        val choice = ui.banners.firstOrNull { it.banner.id == id } ?: return
        if (state.markShown(id, ui.today, choice.variant)) log("banner_shown", choice)
    }

    /** A tap on the banner: returns it for the screen to open its link. The banner stays: it has no cross (owner 2026-12-03). */
    fun tapped(id: String): BannerChoice? {
        val choice = ui.value.banners.firstOrNull { it.banner.id == id } ?: return null
        log("banner_tapped", choice)
        return choice
    }

    private fun log(event: String, choice: BannerChoice) {
        val kind = if (choice.holdout) "none" else choice.target?.kind?.name?.lowercase() ?: "web"
        val params = buildMap {
            put("banner_id", choice.banner.id.take(MAX_PARAM))
            put("link_kind", kind)
            choice.variant?.let { put("banner_variant", it.take(MAX_PARAM)) }
        }
        AppTelemetry.logEvent(event, params)
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val MAX_PARAM = 100
    }
}
