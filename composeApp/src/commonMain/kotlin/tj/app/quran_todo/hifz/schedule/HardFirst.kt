package tj.app.quran_todo.hifz.schedule

import tj.app.quran_todo.hifz.model.ReviewGrade

/**
 * "Hard" of a passage (phase 6): a one-tap mark on the card of the result. A marked passage comes first in its block (Recent or
 * Old) the next time, and the mark goes away after the first repetition that is remembered ([ReviewGrade.GOOD] or better).
 *
 * Stored as the key [META_KEY] of `hifz_meta`: the ids of the passages, comma separated, oldest mark first. An id that no
 * passage has any more (merged or forgotten) is simply never found; the repository drops such ids when it writes.
 */
object HardFirst {
    const val META_KEY = "hard_first"

    /** More marks than this are never kept (the oldest go first). */
    const val MAX = 200

    fun decode(text: String?): List<Long> =
        text.orEmpty().split(',').mapNotNull { it.trim().toLongOrNull() }.filter { it > 0 }.distinct()

    fun encode(ids: List<Long>): String = ids.distinct().takeLast(MAX).joinToString(",")

    /** [ids] with [id] marked (at the end; marking twice changes nothing). */
    fun add(ids: List<Long>, id: Long): List<Long> = if (id <= 0 || id in ids) ids else (ids + id).takeLast(MAX)

    fun remove(ids: List<Long>, id: Long): List<Long> = ids - id

    /** A repetition with [grade] takes the mark off. */
    fun clearsOn(grade: ReviewGrade): Boolean = grade == ReviewGrade.GOOD || grade == ReviewGrade.EASY

    /** The ids that are left when [grade] was given to [id]: the mark goes when the grade clears it. */
    fun afterReview(ids: List<Long>, id: Long, grade: ReviewGrade): List<Long> = if (clearsOn(grade)) remove(ids, id) else ids

    /** Marked ones first, the others after them; each group keeps its order. */
    fun <T> markedFirst(items: List<T>, marked: Set<Long>, idOf: (T) -> Long): List<T> =
        items.filter { idOf(it) in marked } + items.filter { idOf(it) !in marked }
}
