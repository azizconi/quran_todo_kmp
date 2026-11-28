package tj.app.quran_todo.ayahnotif

import kotlin.random.Random

/** A notification that was shown (Android) or planned (iOS): the day, the minute, the place and its theme. */
data class AyahShown(val epochDay: Int, val minuteOfDay: Int, val key: String, val theme: AyahTheme)

/** One planned notification: the day and the minute, the place and its text (exactly the bundled translation). */
data class PlannedAyah(val epochDay: Int, val minuteOfDay: Int, val pick: AyahPick, val text: String)

/**
 * Chooses the place of a day (plan §4). [pool] is the places usable in the person's language with their text ([AyahNotifContent.pool]);
 * [seed] shuffles it once per install, so everyone gets their own order.
 *
 * - No place twice within [NO_REPEAT_DAYS] days.
 * - No two notifications of the same theme in a row.
 * - A special theme ([AyahTheme.FRIDAY], [AyahTheme.RAMADAN]) comes only on its days and goes first there; when every place of it was shown
 *   lately, the usual themes are used.
 * - When the pool is too small for the rule (it never is for the five bundled editions), the place shown longest ago is taken.
 */
class AyahNotifPicker(pool: List<Pair<AyahPick, String>>, seed: Long) {
    private val order: List<Pair<AyahPick, String>> = pool.shuffled(Random(seed))

    fun pick(epochDay: Int, history: List<AyahShown>, preferred: Set<AyahTheme>): Pair<AyahPick, String>? {
        if (order.isEmpty()) return null
        val recent = history.filter { it.epochDay > epochDay - NO_REPEAT_DAYS && it.epochDay <= epochDay }.map { it.key }.toSet()
        val lastTheme = history.filter { it.epochDay <= epochDay }.maxWithOrNull(compareBy({ it.epochDay }, { it.minuteOfDay }))?.theme
        val fresh = order.filter { it.first.key !in recent }
        fresh.firstOrNull { it.first.theme in preferred }?.let { return it }
        val usual = fresh.filter { !it.first.theme.special }
        usual.firstOrNull { it.first.theme != lastTheme }?.let { return it }
        usual.firstOrNull()?.let { return it }
        // Every usual place was shown within the window: the one shown longest ago.
        val lastShown = history.groupBy { it.key }.mapValues { (_, list) -> list.maxOf { it.epochDay } }
        return order.filter { !it.first.theme.special }.minByOrNull { lastShown[it.first.key] ?: Int.MIN_VALUE } ?: order.first()
    }

    companion object {
        const val NO_REPEAT_DAYS = 60
    }
}

/**
 * The days ahead (plan §4), the one rule of both platforms: Android takes the first item for its next alarm, iOS plans all of them.
 *
 * @param today the person's day now, [nowMinute] the minute now.
 * @param openedToday the app was in the foreground today: nothing more today.
 * @param isRamadan the days of Ramadan (and of the last ten nights).
 * @param seasonFridayOn the seasonal Friday notification is on: on Fridays it speaks, the ayah stays silent (one notification a day).
 * @param minuteFor the minute of the notification on a day ([AyahNotifSchedule.minuteOfDay]).
 */
class AyahNotifPlanner(
    private val picker: AyahNotifPicker,
    private val settings: AyahNotifSettings,
    private val isRamadan: (Int) -> Boolean = { false },
    private val seasonFridayOn: Boolean = false,
    private val minuteFor: (Int) -> Int,
) {
    /**
     * The days and minutes a notification is due from [today] on (at most [maxItems]), without choosing the place: Android sets its
     * alarm for the first one.
     */
    fun dueSlots(today: Int, nowMinute: Int, openedToday: Boolean, horizonDays: Int, maxItems: Int): List<Pair<Int, Int>> {
        if (!settings.enabled || maxItems <= 0) return emptyList()
        val out = ArrayList<Pair<Int, Int>>()
        for (day in today until today + horizonDays) {
            if (out.size >= maxItems) break
            if (!AyahNotifSchedule.isDayOn(settings.frequency, day)) continue
            if (AyahNotifSchedule.isFriday(day) && seasonFridayOn) continue
            val minute = minuteFor(day)
            if (AyahNotifSchedule.isQuiet(minute)) continue
            if (day == today && (openedToday || minute <= nowMinute)) continue
            out += day to minute
        }
        return out
    }

    /** [dueSlots] with the place of each: iOS plans all of them; the history of what was already shown keeps the rules. */
    fun plan(
        today: Int,
        nowMinute: Int,
        openedToday: Boolean,
        history: List<AyahShown>,
        horizonDays: Int,
        maxItems: Int,
    ): List<PlannedAyah> {
        val running = AyahNotifHistory.past(history, today, nowMinute).toMutableList()
        val out = ArrayList<PlannedAyah>()
        for ((day, minute) in dueSlots(today, nowMinute, openedToday, horizonDays, maxItems)) {
            val item = pickFor(day, minute, running) ?: break
            out += item
            running += AyahShown(day, minute, item.pick.key, item.pick.theme)
        }
        return out
    }

    /** The place of [day] at [minute] after [history]: Friday and Ramadan themes first on their days. Android calls it when its alarm fires. */
    fun pickFor(day: Int, minute: Int, history: List<AyahShown>): PlannedAyah? {
        val preferred = buildSet {
            if (AyahNotifSchedule.isFriday(day)) add(AyahTheme.FRIDAY)
            if (isRamadan(day)) add(AyahTheme.RAMADAN)
        }
        val (pick, text) = picker.pick(day, history, preferred) ?: return null
        return PlannedAyah(day, minute, pick, text)
    }
}

/** The history as stored: `day:minute:surah:ayah:theme` entries, separated by `,`; the last [KEEP] entries are kept. */
object AyahNotifHistory {
    const val KEEP = 120

    /** Only what is already in the past at [today] [nowMinute]: a planned notification that did not come yet is planned again. */
    fun past(history: List<AyahShown>, today: Int, nowMinute: Int): List<AyahShown> =
        history.filter { it.epochDay < today || (it.epochDay == today && it.minuteOfDay <= nowMinute) }

    fun encode(history: List<AyahShown>): String =
        history.sortedWith(compareBy({ it.epochDay }, { it.minuteOfDay })).takeLast(KEEP)
            .joinToString(",") { "${it.epochDay}:${it.minuteOfDay}:${it.key}:${it.theme.analyticsName}" }

    fun decode(text: String?): List<AyahShown> = text.orEmpty().split(',').mapNotNull { entry ->
        val parts = entry.split(':')
        if (parts.size != 5) return@mapNotNull null
        val day = parts[0].toIntOrNull() ?: return@mapNotNull null
        val minute = parts[1].toIntOrNull() ?: return@mapNotNull null
        val theme = AyahTheme.entries.firstOrNull { it.analyticsName == parts[4] } ?: return@mapNotNull null
        AyahShown(day, minute, "${parts[2]}:${parts[3]}", theme)
    }
}
