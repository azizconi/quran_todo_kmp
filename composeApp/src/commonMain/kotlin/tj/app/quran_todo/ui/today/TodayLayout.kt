package tj.app.quran_todo.ui.today

import androidx.compose.runtime.Immutable

/** A card of the Today library. [goal] is the goal the card belongs to (null: any). The season card is automatic and not in the library. */
enum class TodayCardId(val key: String, val goal: Goal?) {
    CONTINUE("continue", null),
    KHATM("khatm", Goal.READ),
    MEANING_FEED("meaning_feed", Goal.MEANING),
    /** For everyone since Today v2 (it was a card of the goal Understand before). */
    DAY_AYAH("day_ayah", null),
    LESSON("lesson", Goal.MEMORIZE),
    PLAN("plan", Goal.MEMORIZE),
    REVIEW("review", Goal.MEMORIZE),
    PROGRESS("progress", Goal.MEMORIZE),
    NOTES("notes", null),

    /** Phase 4: "Learning N · Learned M", opens the list of surahs. Only in the "+" sheet, never in [TodayLayout.default]. */
    MY_SURAHS("my_surahs", Goal.MEMORIZE),

    /** Phase 4: "Listen from where you stopped". Only in the "+" sheet, never in [TodayLayout.default]. */
    LISTEN("listen", null),
    ;

    companion object {
        fun fromKey(key: String?): TodayCardId? = entries.firstOrNull { it.key == key?.trim() }
    }
}

/** The cards of one goal (or of "any goal", [goal] null) that are not on the screen yet. */
@Immutable
data class AddableGroup(val goal: Goal?, val cards: List<TodayCardId>)

/** The order of the cards on the Today screen. Pure: every edit returns a new list. */
object TodayLayout {
    /**
     * The cards a person with [goals] gets before editing anything: the lesson (memorizers), where they stopped, the ayah of the day.
     * The plan, the khatm, the meaning feed, the review and the progress are only in the "+" sheet.
     */
    fun default(goals: Set<Goal>): List<TodayCardId> {
        val list = if (Goal.MEMORIZE in goals) {
            listOf(TodayCardId.LESSON, TodayCardId.CONTINUE, TodayCardId.DAY_AYAH)
        } else {
            listOf(TodayCardId.CONTINUE, TodayCardId.DAY_AYAH)
        }
        return list.filter { allowed(it, goals) }
    }

    /** The cards the screen had before the calm default (2.0.x): eight for memorizers, four for the others. Only for the migration. */
    fun legacyDefault(goals: Set<Goal>): List<TodayCardId> {
        val list = if (Goal.MEMORIZE in goals) {
            listOf(
                TodayCardId.LESSON, TodayCardId.CONTINUE, TodayCardId.PLAN,
                TodayCardId.KHATM, TodayCardId.MEANING_FEED, TodayCardId.DAY_AYAH,
                TodayCardId.REVIEW, TodayCardId.PROGRESS,
            )
        } else {
            listOf(TodayCardId.CONTINUE, TodayCardId.KHATM, TodayCardId.MEANING_FEED, TodayCardId.DAY_AYAH)
        }
        // The old lists were cut by the old rule, when the ayah of the day was a card of the goal Understand.
        return list.filter { if (it == TodayCardId.DAY_AYAH) Goal.MEANING in goals else allowed(it, goals) }
    }

    /**
     * True when [stored] is exactly the old default: the old list of [goals], or the old list of all goals (kept while a goal is off).
     * Such a list was never arranged by the person.
     */
    fun isLegacyDefault(stored: List<TodayCardId>, goals: Set<Goal>): Boolean {
        val list = stored.distinct()
        return list == legacyDefault(goals) || list == legacyDefault(Goal.entries.toSet())
    }

    fun allowed(card: TodayCardId, goals: Set<Goal>): Boolean = card.goal == null || card.goal in goals

    /** The stored list ([stored] null or the old default: not edited, so [default]) without the cards of disabled goals and without repeats. The data stays in the store. */
    fun visible(stored: List<TodayCardId>?, goals: Set<Goal>): List<TodayCardId> {
        // A stored list that is exactly the old default counts as "not edited": the person gets the calm default.
        val list = if (stored == null || isLegacyDefault(stored, goals)) default(goals) else stored
        return list.filter { allowed(it, goals) }.distinct()
    }

    /** The cards of a stored comma list (unknown keys are dropped); null when nothing is stored. */
    fun decode(text: String?): List<TodayCardId>? {
        if (text == null) return null
        return text.split(',').mapNotNull { TodayCardId.fromKey(it) }.distinct()
    }

    fun encode(cards: List<TodayCardId>): String = cards.distinct().joinToString(",") { it.key }

    fun remove(cards: List<TodayCardId>, id: TodayCardId): List<TodayCardId> = cards.filter { it != id }

    /** Moves the card at [from] to the place [to] (clamped into the list). */
    fun move(cards: List<TodayCardId>, from: Int, to: Int): List<TodayCardId> {
        if (cards.isEmpty() || from !in cards.indices) return cards
        val target = to.coerceIn(0, cards.lastIndex)
        if (target == from) return cards
        val list = cards.toMutableList()
        list.add(target, list.removeAt(from))
        return list
    }

    fun moveUp(cards: List<TodayCardId>, id: TodayCardId): List<TodayCardId> {
        val index = cards.indexOf(id)
        return if (index <= 0) cards else move(cards, index, index - 1)
    }

    fun moveDown(cards: List<TodayCardId>, id: TodayCardId): List<TodayCardId> {
        val index = cards.indexOf(id)
        return if (index < 0 || index >= cards.lastIndex) cards else move(cards, index, index + 1)
    }

    fun moveFirst(cards: List<TodayCardId>, id: TodayCardId): List<TodayCardId> {
        val index = cards.indexOf(id)
        return if (index <= 0) cards else move(cards, index, 0)
    }

    /** A removed card put back at [index] (clamped into the list): the "Undo" of removing. A card that is there already stays where it is. */
    fun insert(cards: List<TodayCardId>, id: TodayCardId, index: Int): List<TodayCardId> {
        if (id in cards) return cards
        return cards.toMutableList().also { it.add(index.coerceIn(0, cards.size), id) }
    }

    /** A card at the end of the list (the "+" sheet). A card that is there already stays where it is. */
    fun add(cards: List<TodayCardId>, id: TodayCardId): List<TodayCardId> = if (id in cards) cards else cards + id

    /**
     * [goal] was switched on: the default cards of that goal that the stored list lacks are inserted, each before the first stored
     * card that follows it in the default order (at the end when none does).
     */
    fun enable(stored: List<TodayCardId>, goal: Goal): List<TodayCardId> {
        val defaults = default(Goal.entries.toSet())
        val result = stored.toMutableList()
        for (card in defaults.filter { it.goal == goal && it !in result }) {
            val after = defaults.drop(defaults.indexOf(card) + 1)
            val at = result.indexOfFirst { it in after }
            if (at >= 0) result.add(at, card) else result.add(card)
        }
        return result
    }

    /**
     * The cards [goals] allows that are not in [shown], grouped: first the cards of any goal, then one group per enabled goal. Cards of a
     * disabled goal are not offered (the sheet points to "My goals" instead). Empty groups are left out.
     */
    fun addable(shown: List<TodayCardId>, goals: Set<Goal>): List<AddableGroup> {
        val groups: List<Goal?> = listOf<Goal?>(null) + Goal.entries.filter { it in goals }
        return groups.mapNotNull { goal ->
            val cards = TodayCardId.entries.filter { it.goal == goal && it !in shown }
            if (cards.isEmpty()) null else AddableGroup(goal, cards)
        }
    }

    /**
     * The edited [visible] list written back into [stored]: the cards of disabled goals keep their places (so switching the goal on
     * finds them where they were), the visible ones fill the other places in their new order, and the rest of them follow.
     */
    fun commit(stored: List<TodayCardId>?, visible: List<TodayCardId>, goals: Set<Goal>): List<TodayCardId> {
        val queue = ArrayDeque(visible)
        val merged = mutableListOf<TodayCardId>()
        for (card in stored.orEmpty()) {
            if (allowed(card, goals)) queue.removeFirstOrNull()?.let { merged.add(it) } else merged.add(card)
        }
        merged.addAll(queue)
        return merged.distinct()
    }
}
