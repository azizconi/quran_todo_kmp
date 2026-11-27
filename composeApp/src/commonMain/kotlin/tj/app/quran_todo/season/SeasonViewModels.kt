package tj.app.quran_todo.season

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import tj.app.quran_todo.common.analytics.AppTelemetry
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.ui.reminder.ReminderSurahNames
import tj.app.quran_todo.common.prayer.PrayerName
import tj.app.quran_todo.hifz.EpochDayTicker
import tj.app.quran_todo.hifz.HifzRepository
import tj.app.quran_todo.hifz.model.ReviewLogEntry
import tj.app.quran_todo.khatm.HijriConverter
import tj.app.quran_todo.khatm.KhatmState

/** Minutes after midnight in the time zone of the phone. */
internal fun currentMinuteOfDay(): Int =
    Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).let { it.hour * 60 + it.minute }

/** The card of the season for the Lesson tab ([card] null: nothing to show). */
@Immutable
data class SeasonCardUi(val today: Int = 0, val card: SeasonCard? = null)

/** Picks the card of the season: one at a time, dismissible for the day. The card of Ramadan replaces the old Ramadan card of Home. */
class SeasonCardViewModel(
    /** The day the debug build moved "today" to; a flow of null in a release build and on iOS. */
    debugDay: StateFlow<Int?>,
    private val calendar: IslamicCalendar,
    private val ticker: EpochDayTicker,
    private val prefs: SeasonPrefs,
    private val hifz: HifzRepository,
    private val minuteOfDay: () -> Int = ::currentMinuteOfDay,
) : ViewModel() {
    private val today: Flow<Int> = combine(ticker.day, debugDay) { real, override -> override ?: real }

    private val hasKhatm: Flow<Boolean> = hifz.khatm().map { it != null }.catch { emit(false) }

    /** The minute of the day, again every five minutes: the evening card of Al-Mulk appears while the app is open. */
    private val minutes: Flow<Int> = flow {
        while (true) {
            emit(minuteOfDay())
            delay(MINUTE_TICK_MS)
        }
    }

    val ui: StateFlow<SeasonCardUi> = combine(today, minutes, hasKhatm, prefs.dismissed) { day, minute, khatm, dismissed ->
        val ids = if (dismissed.first == day) dismissed.second else emptySet()
        SeasonCardUi(day, SeasonCards.pick(calendar.seasonsOn(day), minute, khatm, ids))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), SeasonCardUi(ticker.day.value))

    /** "Not today": the card does not come back until tomorrow. */
    fun dismiss() {
        val shown = ui.value
        val card = shown.card ?: return
        prefs.dismiss(shown.today, card.id)
        AppTelemetry.logEvent("season_card_dismissed", mapOf("card" to card.kind.analyticsName))
    }

    /** The card was shown or its button pressed ([action] null for shown). */
    fun track(event: String) {
        val card = ui.value.card ?: return
        AppTelemetry.logEvent(event, mapOf("card" to card.kind.analyticsName))
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val MINUTE_TICK_MS = 5 * 60_000L
    }
}

enum class RamadanPhase { OUTSIDE, BEFORE, DURING, AFTER }

/** One of the last ten nights as the screen draws it. */
@Immutable
data class NightUi(val night: Int, val pack: NightPack, val done: Boolean, val tonight: Boolean)

/** What the hub, the last ten nights, the summary and the khatm by prayers show. */
@Immutable
data class RamadanUi(
    val loaded: Boolean = false,
    val today: Int = 0,
    val phase: RamadanPhase = RamadanPhase.OUTSIDE,
    /** The day of Ramadan, 1..30, while [phase] is DURING. */
    val day: Int = 0,
    val daysLeft: Int = 0,
    /** Days to the first day of Ramadan, while [phase] is BEFORE. */
    val daysUntil: Int = 0,
    /** The juz of the day (the day of the month). */
    val juz: Int = 0,
    val span: RamadanSpan? = null,
    val khatm: KhatmState? = null,
    val nights: List<NightUi> = emptyList(),
    /** The night to read now (21..30), 0 before the last ten nights. */
    val tonight: Int = 0,
    val summary: RamadanSummary? = null,
    /** The summary is shown from the 25th day of Ramadan to the end of the next month's first ten days. */
    val summaryReady: Boolean = false,
    val captionOn: Boolean = false,
    val city: PrayerCity? = null,
    val prayers: List<PrayerName> = emptyList(),
    val prayersPlan: PrayersPlanUi? = null,
)

private data class SeasonPrefsSnapshot(
    val nights: Pair<Int, Set<Int>>,
    val city: String?,
    val prayers: List<PrayerName>,
    val caption: Boolean,
)

/**
 * The Ramadan section (package J): the hub (day of the month, the juz of the day, the khatm), the last ten nights, the summary and the
 * khatm by prayers. The khatm itself stays in [HifzRepository.khatm]: reading and marking go through `KhatmViewModel`.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RamadanViewModel(
    debugDay: StateFlow<Int?>,
    private val hijri: HijriConverter,
    private val hifz: HifzRepository,
    private val ticker: EpochDayTicker,
    private val prefs: SeasonPrefs,
    private val nowMillis: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    private val minuteOfDay: () -> Int = ::currentMinuteOfDay,
) : ViewModel() {
    private val today: Flow<Int> = combine(ticker.day, debugDay) { real, override -> override ?: real }

    private val khatm: Flow<KhatmState?> = hifz.khatm().catch { emit(null) }

    private val log: Flow<List<ReviewLogEntry>> = today.flatMapLatest { day ->
        val span = RamadanSpans.around(day, hijri, RamadanSpans.SCREEN_BEFORE_DAYS, RamadanSpans.SCREEN_AFTER_DAYS)
        if (span == null) flowOf(emptyList()) else hifz.reviewLog(span.firstEpochDay, span.lastEpochDay).catch { emit(emptyList()) }
    }

    private val snapshot: Flow<SeasonPrefsSnapshot> = combine(prefs.nights, prefs.cityId, prefs.prayers, prefs.summaryCaption) { n, c, p, s ->
        SeasonPrefsSnapshot(n, c, p, s)
    }

    val ui: StateFlow<RamadanUi> = combine(today, khatm, log, snapshot) { day, plan, entries, saved ->
        build(day, plan, entries, saved)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), RamadanUi(today = ticker.day.value))

    private fun build(day: Int, khatm: KhatmState?, log: List<ReviewLogEntry>, saved: SeasonPrefsSnapshot): RamadanUi {
        val span = RamadanSpans.around(day, hijri, RamadanSpans.SCREEN_BEFORE_DAYS, RamadanSpans.SCREEN_AFTER_DAYS)
        val phase = when {
            span == null -> RamadanPhase.OUTSIDE
            day < span.firstEpochDay -> RamadanPhase.BEFORE
            day > span.lastEpochDay -> RamadanPhase.AFTER
            else -> RamadanPhase.DURING
        }
        val dayOfMonth = if (phase == RamadanPhase.DURING && span != null) day - span.firstEpochDay + 1 else 0
        val minute = minuteOfDay()
        val tonight = if (phase == RamadanPhase.DURING) LastTenNights.currentNight(dayOfMonth, minute) ?: 0 else 0
        val done = if (span != null) saved.nights.takeIf { it.first == span.firstEpochDay }?.second.orEmpty() else emptySet()
        val city = PrayerCities.byId(saved.city)
        val plan = if (city != null && span != null && phase != RamadanPhase.AFTER) {
            runCatching {
                PrayersPlans.build(city, day, nowMillis(), span.lastEpochDay, khatm?.progress?.lastPage?.coerceAtLeast(0) ?: 0, saved.prayers)
            }.getOrNull()
        } else {
            null
        }
        return RamadanUi(
            loaded = true,
            today = day,
            phase = phase,
            day = dayOfMonth,
            daysLeft = if (phase == RamadanPhase.DURING && span != null) span.lastEpochDay - day + 1 else 0,
            daysUntil = if (phase == RamadanPhase.BEFORE && span != null) span.firstEpochDay - day else 0,
            juz = dayOfMonth.coerceIn(0, 30),
            span = span,
            khatm = khatm,
            nights = if (span == null) emptyList() else LastTenNights.packs.map { NightUi(it.night, it, it.night in done, it.night == tonight) },
            tonight = tonight,
            summary = span?.let { RamadanSummaries.build(it, khatm, log) },
            summaryReady = phase == RamadanPhase.AFTER || (phase == RamadanPhase.DURING && dayOfMonth >= SUMMARY_FROM_DAY),
            captionOn = saved.caption,
            city = city,
            prayers = saved.prayers,
            prayersPlan = plan,
        )
    }

    fun toggleNight(night: Int) {
        val span = ui.value.span ?: return
        prefs.toggleNight(span.firstEpochDay, night)
    }

    fun setCity(id: String) = prefs.setCity(id)

    fun setPrayers(prayers: List<PrayerName>) = prefs.setPrayers(prayers)

    fun setSummaryCaption(value: Boolean) = prefs.setSummaryCaption(value)

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val SUMMARY_FROM_DAY = 25
    }
}

/** The 114 surah names in the language of the app (the naming rule of the reminders), for the screens that list passages. */
class SeasonSurahNames(private val names: ReminderSurahNames) {
    /** Index 0 is surah 1. */
    suspend fun list(language: AppLanguage): List<String> {
        val name = names.forLanguage(language)
        return (1..114).map(name)
    }
}
