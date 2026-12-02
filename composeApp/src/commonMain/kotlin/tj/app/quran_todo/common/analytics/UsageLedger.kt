package tj.app.quran_todo.common.analytics

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import tj.app.quran_todo.ui.platform.KeyValueStore
import tj.app.quran_todo.ui.platform.SyncLock
import tj.app.quran_todo.ui.platform.withLock

/** The four things a person does in the app that the ledger counts (docs/redesign/ANALYTICS_SCREENS_PLAN.md, 6; PHASE_5_PLAN, 21-22). */
enum class UsageKind {
    /** New ayahs (or, for a mushaf page, [UsageLedger.AYAHS_PER_PAGE] of them) seen on screen. */
    READING,

    /** Seconds of audio that sounded. */
    LISTENING,

    /** Ayahs met with their translation or tafsir. */
    MEANING,

    /** Steps of a lesson card (listen, read, recall ...). */
    MEMORISING,
}

/** The sums of the ledger over a window of days. [activeDays] is how many of the days had any activity. */
data class UsageTotals(
    val reading: Long = 0,
    val listeningSeconds: Long = 0,
    val meaning: Long = 0,
    val memorising: Long = 0,
    val activeDays: Int = 0,
) {
    operator fun get(kind: UsageKind): Long = when (kind) {
        UsageKind.READING -> reading
        UsageKind.LISTENING -> listeningSeconds
        UsageKind.MEANING -> meaning
        UsageKind.MEMORISING -> memorising
    }

    val isEmpty: Boolean get() = activeDays == 0
}

/**
 * Counters of what the person does, kept on the device for [KEEP_DAYS] days: one row per day with four numbers. No ids, no text, no
 * ayah numbers: only how much. They never leave the device by themselves; [UsageSummary] turns them into a few coarse user properties,
 * and only when the person agreed to the anonymous statistics. Older days are dropped on every write.
 *
 * Stored as one string `day,reading,listening,meaning,memorising;day,...` under [KEY] of [store] (the file of `UiPrefs`; a broken
 * value reads as empty). [today] is the epoch day.
 */
class UsageLedger(
    private val store: KeyValueStore,
    private val today: () -> Int,
) {
    private val lock = SyncLock()
    private var days: MutableMap<Int, LongArray> = parse(store.getString(KEY, null))

    /** Adds [amount] (above 0) of [kind] to today's row. */
    fun add(kind: UsageKind, amount: Long = 1) {
        if (amount <= 0) return
        lock.withLock {
            val day = today()
            val row = days.getOrPut(day) { LongArray(KINDS) }
            row[kind.ordinal] = (row[kind.ordinal] + amount).coerceAtMost(MAX_PER_DAY)
            prune(day)
            store.putString(KEY, encode(days))
            if (kind == UsageKind.READING) firstValue.readingToday(row[kind.ordinal])
        }
    }

    /** The first value of the install (`first_value_reached`): the lesson, the pages and the feed report here; it fires once. */
    val firstValue: FirstValue = FirstValue(store, today)

    /** The sums of the last [windowDays] days up to and including today. */
    fun totals(windowDays: Int): UsageTotals = lock.withLock {
        val last = today()
        val first = last - windowDays + 1
        val sums = LongArray(KINDS)
        var active = 0
        for ((day, row) in days) {
            if (day !in first..last) continue
            var any = false
            for (i in 0 until KINDS) {
                sums[i] += row[i]
                if (row[i] > 0) any = true
            }
            if (any) active++
        }
        UsageTotals(sums[0], sums[1], sums[2], sums[3], active)
    }

    /** Forgets everything (a test; the person turning the statistics off does not need it, the counters stay on the device). */
    fun clear() = lock.withLock {
        days = mutableMapOf()
        store.remove(KEY)
    }

    private fun prune(day: Int) {
        val oldest = day - KEEP_DAYS + 1
        days.keys.removeAll { it < oldest || it > day + FUTURE_SLACK_DAYS }
    }

    companion object {
        const val KEY = "usage_ledger_v1"
        const val KEEP_DAYS = 28

        /** A mushaf page counts as this many ayahs of reading (6236 ayahs over 604 pages). */
        const val AYAHS_PER_PAGE = 10L

        private const val KINDS = 4
        private const val MAX_PER_DAY = 1_000_000L

        // A clock set forward by mistake leaves rows from the "future"; rows further than this are dropped.
        private const val FUTURE_SLACK_DAYS = 2

        internal fun encode(days: Map<Int, LongArray>): String =
            days.entries.sortedBy { it.key }.joinToString(";") { (day, row) -> "$day," + row.joinToString(",") }

        internal fun parse(text: String?): MutableMap<Int, LongArray> {
            val result = mutableMapOf<Int, LongArray>()
            if (text.isNullOrBlank()) return result
            for (part in text.split(';')) {
                val fields = part.split(',')
                if (fields.size != KINDS + 1) continue
                val day = fields[0].toIntOrNull() ?: continue
                val row = LongArray(KINDS)
                var ok = true
                for (i in 0 until KINDS) {
                    val value = fields[i + 1].toLongOrNull()
                    if (value == null || value < 0) {
                        ok = false
                        break
                    }
                    row[i] = value
                }
                if (ok) result[day] = row
            }
            return result
        }
    }
}

/**
 * Turns "the audio is playing" into seconds of listening for the ledger. A view model that watches the playback calls [setPlaying]
 * on every change and [tick] every few seconds; whole seconds are credited, the remainder stays for the next call, and a single credit
 * is capped (a phone that slept while "playing" does not add hours).
 */
class ListeningMeter(
    private val ledger: UsageLedger,
    private val nowMs: () -> Long = MonotonicClock,
) {
    private var since: Long? = null

    fun setPlaying(playing: Boolean) {
        if (playing) {
            if (since == null) since = nowMs()
        } else {
            credit()
            since = null
        }
    }

    fun tick() = credit()

    /** Follows [playing] until the calling coroutine is cancelled (a view model's scope), crediting the time as it passes. */
    suspend fun follow(playing: Flow<Boolean>) {
        try {
            playing.distinctUntilChanged().collectLatest { on ->
                setPlaying(on)
                if (on) while (true) {
                    delay(TICK_MS)
                    tick()
                }
            }
        } finally {
            setPlaying(false)
        }
    }

    private fun credit() {
        val start = since ?: return
        val seconds = ((nowMs() - start) / 1000).coerceAtMost(MAX_CREDIT_SECONDS)
        if (seconds <= 0) return
        ledger.add(UsageKind.LISTENING, seconds)
        since = start + seconds * 1000
    }

    private companion object {
        const val MAX_CREDIT_SECONDS = 600L
        const val TICK_MS = 10_000L
    }
}
