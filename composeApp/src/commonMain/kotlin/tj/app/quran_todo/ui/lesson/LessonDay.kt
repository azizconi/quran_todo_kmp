package tj.app.quran_todo.ui.lesson

import androidx.compose.runtime.Immutable
import tj.app.quran_todo.hifz.model.AyahRange
import tj.app.quran_todo.hifz.model.Passage
import tj.app.quran_todo.hifz.schedule.HifzConstants
import tj.app.quran_todo.hifz.schedule.LessonItem
import tj.app.quran_todo.hifz.schedule.LessonNewState
import tj.app.quran_todo.hifz.schedule.LessonPlan
import tj.app.quran_todo.hifz.schedule.ReturnInfo
import tj.app.quran_todo.hifz.schedule.WelcomeBack
import tj.app.quran_todo.ui.i18n.LessonCopy
import tj.app.quran_todo.ui.i18n.LessonListenCopy

/**
 * The day as the person sees it (UX26-D): a short finite list of blocks, each with a concrete range and minutes. Pure, so it is
 * unit tested; the Lesson tab of both platforms draws it and the lesson screen reads the same rules.
 */

/**
 * One block of today: "New · Al-Mulk 1–5 · ≈6 min". [surah] is the first surah of the block and [startAyah]..[endAyah] the ayahs of it
 * (for Recent: from the first start to the last end of the passages of that surah; for Old the range is not shown, only the name).
 * [moreSurahs] counts the other surahs the block touches. [minutes] is the whole block (done or not), at least 1.
 */
@Immutable
data class LessonDayBlock(
    val block: LessonBlock,
    val surah: Int,
    val surahName: String,
    val startAyah: Int,
    val endAyah: Int,
    val moreSurahs: Int,
    val passages: Int,
    val doneCount: Int,
    val minutes: Int,
    /** Recent: the passage that is next in the block was learned yesterday ("Yesterday's"). */
    val yesterday: Boolean = false,
    /** Old: the mushaf pages of today's portion (sorted; empty when the portion is not counted in pages). */
    val pages: List<Int> = emptyList(),
    /** Old: the circle goes round in this many days ("All the learned text in 7 days"); 0 for the other blocks. */
    val cycleDays: Int = 0,
) {
    val done: Boolean get() = passages > 0 && doneCount >= passages
}

/**
 * The day for the Lesson tab. [blocks] are in the order they are done ([reviewFirst]: review before the new). [next] is the first block
 * with something left. [shortAvailable] says "Short lesson" can be offered now; [shortActive] that it is on today.
 */
@Immutable
data class LessonDayUi(
    val blocks: List<LessonDayBlock>,
    val totalMinutes: Int,
    val next: LessonBlock?,
    val reviewFirst: Boolean,
    val started: Boolean,
    val shortActive: Boolean,
    val shortAvailable: Boolean,
) {
    /** The blocks the short lesson keeps (everything but Recent), in order: "New and Old". */
    val shortBlocks: List<LessonBlock> get() = blocks.map { it.block }.filter { it != LessonBlock.Recent }
}

object LessonDays {
    /**
     * [plan] is the lesson of today as it stands (already shortened when [shortActive]); [shortAvailable] is [ShortLesson.isAvailable] of the
     * plan before it was shortened. [nameOf] gives the name of a surah in the language of the app.
     */
    fun of(
        plan: LessonPlan,
        reviewFirst: Boolean,
        shortActive: Boolean = false,
        shortAvailable: Boolean = false,
        nameOf: (Int) -> String,
    ): LessonDayUi {
        val byBlock = buildList {
            plan.newBlock?.takeIf { it.state != LessonNewState.DEFERRED }?.let { new ->
                add(
                    LessonDayBlock(
                        block = LessonBlock.New,
                        surah = new.surah,
                        surahName = nameOf(new.surah),
                        startAyah = new.startAyah,
                        endAyah = new.endAyah,
                        moreSurahs = 0,
                        passages = 1,
                        doneCount = if (new.state == LessonNewState.DONE) 1 else 0,
                        minutes = HifzConstants.minutes(new.estimateSeconds).coerceAtLeast(1),
                    ),
                )
            }
            reviewBlock(plan.recent, LessonBlock.Recent, nameOf)?.let(::add)
            reviewBlock(plan.old, LessonBlock.Old, nameOf)?.copy(pages = plan.oldPages, cycleDays = plan.oldCycleDays)?.let(::add)
        }
        val order = LessonCards.order(reviewFirst)
        val blocks = byBlock.sortedBy { order.indexOf(it.block) }
        return LessonDayUi(
            blocks = blocks,
            totalMinutes = blocks.sumOf { it.minutes },
            next = blocks.firstOrNull { !it.done }?.block,
            reviewFirst = reviewFirst,
            started = blocks.any { it.doneCount > 0 },
            shortActive = shortActive,
            shortAvailable = shortAvailable,
        )
    }

    private fun reviewBlock(items: List<LessonItem>, block: LessonBlock, nameOf: (Int) -> String): LessonDayBlock? {
        val head = items.firstOrNull() ?: return null
        val sameSurah = items.filter { it.surah == head.surah }
        return LessonDayBlock(
            block = block,
            surah = head.surah,
            surahName = nameOf(head.surah),
            startAyah = sameSurah.minOf { it.startAyah },
            endAyah = sameSurah.maxOf { it.endAyah },
            moreSurahs = items.map { it.surah }.distinct().size - 1,
            passages = items.size,
            doneCount = items.count { it.done },
            minutes = HifzConstants.minutes(items.sumOf { it.estimateSeconds }).coerceAtLeast(1),
            yesterday = block == LessonBlock.Recent && (items.firstOrNull { !it.done } ?: head).yesterday,
        )
    }

    /** The minutes of [block] of [plan] (the whole block), 0 when the block has nothing today. */
    fun blockMinutes(plan: LessonPlan, block: LessonBlock): Int = when (block) {
        LessonBlock.New -> plan.newBlock?.takeIf { it.state != LessonNewState.DEFERRED }
            ?.let { HifzConstants.minutes(it.estimateSeconds).coerceAtLeast(1) } ?: 0
        LessonBlock.Recent -> plan.recent.takeIf { it.isNotEmpty() }
            ?.let { HifzConstants.minutes(it.sumOf { item -> item.estimateSeconds }).coerceAtLeast(1) } ?: 0
        LessonBlock.Old -> plan.old.takeIf { it.isNotEmpty() }
            ?.let { HifzConstants.minutes(it.sumOf { item -> item.estimateSeconds }).coerceAtLeast(1) } ?: 0
    }

    /** The block that comes after [block] in [steps] (the order of the day), or null when [block] is the last one or not one of them. */
    fun nextBlock(steps: List<LessonStep>, block: LessonBlock): LessonBlock? {
        val index = steps.indexOfFirst { it.block == block }
        return if (index < 0) null else steps.getOrNull(index + 1)?.block
    }

    /**
     * The subtitle of the bar of the lesson: "≈4 min" and, when another block follows, "≈4 min · then Old". Null where the day has no
     * such block (a screen then shows no subtitle). Both platforms draw this line as it is.
     */
    fun barSubtitle(copy: LessonCopy, plan: LessonPlan, steps: List<LessonStep>, block: LessonBlock): String? {
        if (steps.none { it.block == block }) return null
        val minutes = blockMinutes(plan, block)
        return if (minutes > 0) copy.barSubtitle(minutes, nextBlock(steps, block)) else null
    }

    /**
     * The range line under the surah name of a card: "Ayahs 4–6 · part 2 of 2" while a part of a new passage is on, "Ayahs 1–6" for the
     * whole passage, a repetition and a passage of one part. No count of ayahs (the range says it).
     */
    fun rangeLine(
        copy: LessonCopy,
        listenCopy: LessonListenCopy,
        range: AyahRange,
        chunks: List<NewChunk>,
        chunkIndex: Int,
        onWhole: Boolean,
    ): String {
        val chunk = chunks.getOrNull(chunkIndex)
        if (onWhole || chunks.size < 2 || chunk == null) return copy.range(range.startAyah, range.endAyah)
        return listenCopy.partRange(copy.range(chunk.startAyah, chunk.endAyah), chunkIndex + 1, chunks.size)
    }

    /** "Step 2 of 3": the 1-based place of [block] among [steps], or 0 when it is not one of them. */
    fun stepNumber(steps: List<LessonStep>, block: LessonBlock): Int = steps.indexOfFirst { it.block == block } + 1
}

/**
 * "Short lesson" (UX26-D): today's lesson without the Recent block. The review that was skipped is not lost: it is not written
 * as done, so it stays due and comes back tomorrow (a passage of the ladder that is not repeated today is due tomorrow as well).
 *
 * The choice is stored as the day it was made on (`UiPrefs.shortLessonDay`) and holds for that day only.
 */
object ShortLesson {
    /**
     * It is offered when today has a Recent block with something left to do, review is not behind (the person is not catching up: then
     * the Recent block is the point of the day), and something else stays in the lesson (a new passage that is to be learned, or the Old
     * block).
     */
    fun isAvailable(plan: LessonPlan): Boolean {
        if (plan.paused != null || plan.isEmpty || plan.isComplete || plan.catchingUp) return false
        if (plan.recent.none { !it.done }) return false
        val newLeft = plan.newBlock?.state == LessonNewState.PENDING
        val oldLeft = plan.old.any { !it.done }
        return newLeft || oldLeft
    }

    /** [plan] without the Recent cards that are not done; what is done today stays in the lesson. Times follow. */
    fun apply(plan: LessonPlan): LessonPlan {
        if (plan.recent.none { !it.done }) return plan
        val recent = plan.recent.filter { it.done }
        val pendingNew = plan.newBlock?.takeIf { it.state == LessonNewState.PENDING }
        val oldItems = plan.old
        val seconds = recent.sumOf { it.estimateSeconds } + oldItems.sumOf { it.estimateSeconds } +
            (plan.newBlock?.takeIf { it.state != LessonNewState.DEFERRED }?.estimateSeconds ?: 0)
        val remaining = oldItems.filter { !it.done }.sumOf { it.estimateSeconds } + (pendingNew?.estimateSeconds ?: 0)
        val isEmpty = recent.isEmpty() && oldItems.isEmpty() && (plan.newBlock == null || plan.newBlock?.state == LessonNewState.DEFERRED)
        val isComplete = !isEmpty && oldItems.all { it.done } && recent.all { it.done } && pendingNew == null
        return plan.copy(
            recent = recent,
            totalMinutes = HifzConstants.minutes(seconds),
            remainingMinutes = HifzConstants.minutes(remaining),
            isEmpty = isEmpty,
            isComplete = isComplete,
        )
    }

    /** [plan] as it is today: shortened when [shortDay] is today's day, as it is otherwise. */
    fun applyFor(plan: LessonPlan, shortDay: Int?): LessonPlan = if (shortDay != null && shortDay == plan.today) apply(plan) else plan

    /**
     * The short lesson is on for [plan] (the lesson as the repository builds it): the person chose it today and there is a Recent card
     * that it skips.
     */
    fun isOn(plan: LessonPlan, shortDay: Int?): Boolean = shortDay != null && shortDay == plan.today && plan.recent.any { !it.done }
}

/** Which way round the day goes (UX26-D). */
object LessonOrder {
    /**
     * Review first: after a break of [WelcomeBack.MIN_MISSED_DAYS] days or more, or while the review is behind (some of it was moved to
     * the next days, [LessonPlan.catchingUp]). The new passage is not locked, it only comes last. The value does not change while the
     * day goes on: the missed days are counted up to yesterday, and a backlog stays a backlog until the days have spread it.
     */
    fun reviewFirst(plan: LessonPlan, info: ReturnInfo?): Boolean =
        plan.catchingUp || (info != null && info.missedDays >= WelcomeBack.MIN_MISSED_DAYS)
}

/**
 * The linking ayahs (the method rule, UX26-D): a new passage starts from the last ayahs of the previous one, so the two are
 * tied together. Nothing is stored: the previous passage is the one that ends right before today's in the same surah.
 */
object LinkAyahs {
    /** At most this many ayahs of the previous passage come first. */
    const val MAX = 2

    /**
     * The ayahs (numbers in the surah) that link today's new passage [surah] [startAyah].. with the previous one: its last [MAX] ayahs.
     * Null when today's passage starts the surah, or no passage of [passages] ends right before it.
     */
    fun range(surah: Int, startAyah: Int, passages: List<Passage>): AyahRange? {
        if (startAyah <= 1) return null
        val previous = passages.filter { it.surah == surah && it.endAyah == startAyah - 1 }.maxByOrNull { it.endAyah - it.startAyah } ?: return null
        val first = maxOf(previous.startAyah, startAyah - MAX)
        return AyahRange(surah, first, startAyah - 1)
    }
}
