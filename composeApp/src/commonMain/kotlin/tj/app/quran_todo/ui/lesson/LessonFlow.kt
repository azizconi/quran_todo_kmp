package tj.app.quran_todo.ui.lesson

import tj.app.quran_todo.common.settings.ReadingSizes
import tj.app.quran_todo.hifz.model.AyahRange
import tj.app.quran_todo.hifz.schedule.LessonItem
import tj.app.quran_todo.hifz.schedule.LessonNew
import tj.app.quran_todo.hifz.schedule.LessonNewState
import tj.app.quran_todo.hifz.schedule.LessonPlan
import tj.app.quran_todo.hifz.model.ReviewGrade
import tj.app.quran_todo.ui.hifz.HifzSession
import tj.app.quran_todo.ui.hifz.RecallGrading
import tj.app.quran_todo.ui.hifz.RecallResult

/** The three steps of the lesson, in the order they are done. */
enum class LessonBlock { New, Recent, Old }

/** One step of the header: how many cards of the block are done. */
data class LessonStep(val block: LessonBlock, val done: Int, val total: Int) {
    val complete: Boolean get() = total > 0 && done >= total
}

/** The card the person works on now: the new passage, or one repetition of the Recent or Old block. */
sealed interface LessonCard {
    /** Identifies the card across recompositions, rotations and a process death. */
    val key: String
    val block: LessonBlock
    val range: AyahRange

    data class New(val item: LessonNew) : LessonCard {
        override val key: String get() = "new"
        override val block: LessonBlock get() = LessonBlock.New
        override val range: AyahRange get() = AyahRange(item.surah, item.startAyah, item.endAyah)
    }

    /** [position] counts from 1 among the cards of the block, [total] is the size of the block. */
    data class Review(
        val item: LessonItem,
        override val block: LessonBlock,
        val position: Int,
        val total: Int,
    ) : LessonCard {
        override val key: String get() = "p${item.passageId}"
        override val range: AyahRange get() = AyahRange(item.surah, item.startAyah, item.endAyah)
    }
}

/** What the lesson screen derives from the [LessonPlan]. Pure, so it is unit tested. */
object LessonCards {
    /**
     * The first card that is not done: the new passage (when it is to be learned today), then the Recent block, then
     * the Old block. Null when everything is done. A new passage that was moved to the next day does not count.
     *
     * [reviewFirst] puts the new passage last (UX26-D, after a break or while review is behind: the day starts with Recent and Old).
     * [focus] is a block the person jumped to from the title menu: its first card that is not done comes first, when it has one.
     */
    fun current(plan: LessonPlan, reviewFirst: Boolean = false, focus: LessonBlock? = null): LessonCard? {
        if (focus != null) cardOf(plan, focus)?.let { return it }
        for (block in order(reviewFirst)) cardOf(plan, block)?.let { return it }
        return null
    }

    /** The order the blocks of the day are done in. */
    fun order(reviewFirst: Boolean): List<LessonBlock> =
        if (reviewFirst) listOf(LessonBlock.Recent, LessonBlock.Old, LessonBlock.New) else listOf(LessonBlock.New, LessonBlock.Recent, LessonBlock.Old)

    /** The first card of [block] that is not done; null when the block is done or has nothing today. */
    fun cardOf(plan: LessonPlan, block: LessonBlock): LessonCard? = when (block) {
        LessonBlock.New -> plan.newBlock?.takeIf { it.state == LessonNewState.PENDING }?.let { LessonCard.New(it) }
        LessonBlock.Recent -> reviewCard(plan.recent, LessonBlock.Recent)
        LessonBlock.Old -> reviewCard(plan.old, LessonBlock.Old)
    }

    private fun reviewCard(items: List<LessonItem>, block: LessonBlock): LessonCard.Review? {
        val next = items.firstOrNull { !it.done } ?: return null
        return LessonCard.Review(next, block, position = items.count { it.done } + 1, total = items.size)
    }

    /** The steps of the header: only blocks that have something in them, in the order of the lesson ([reviewFirst]: review before the new). */
    fun steps(plan: LessonPlan, reviewFirst: Boolean = false): List<LessonStep> {
        val all = buildList {
            val new = plan.newBlock
            if (new != null && new.state != LessonNewState.DEFERRED) {
                add(LessonStep(LessonBlock.New, done = if (new.state == LessonNewState.DONE) 1 else 0, total = 1))
            }
            if (plan.recent.isNotEmpty()) add(LessonStep(LessonBlock.Recent, plan.recent.count { it.done }, plan.recent.size))
            if (plan.old.isNotEmpty()) add(LessonStep(LessonBlock.Old, plan.old.count { it.done }, plan.old.size))
        }
        val order = order(reviewFirst)
        return all.sortedBy { order.indexOf(it.block) }
    }

    /** The blocks of the lesson that are done completely (and have something in them). */
    fun completeBlocks(plan: LessonPlan): Set<LessonBlock> =
        steps(plan).filter { it.complete }.mapTo(LinkedHashSet()) { it.block }

    /** "Minutes of the lesson" for the `lesson_completed` event: a bucket, never the exact number. */
    fun minutesBucket(minutes: Int): String = when {
        minutes <= 5 -> "le5"
        minutes <= 10 -> "le10"
        minutes <= 15 -> "le15"
        minutes <= 25 -> "le25"
        else -> "gt25"
    }
}

/**
 * Where inside a card the person is. A new passage goes, part by part, Listen, Read, Recall, and then (when it has more than one
 * part) Whole; a repetition goes Intro (the card with "listen first") and Recall. The part and the repeat of Read are in
 * [CardProgress]; the order of the steps is [NewSteps].
 */
enum class CardPhase {
    Listen, Read, Recall, Intro,

    /** The whole new passage from memory, after its last part; graded. Last in the enum so that saved ordinals stay valid. */
    Whole;

    /**
     * The phase after this one in the plain flow of a card of one part, or null after Recall and Whole (the card is finished by
     * grading it). The steps of a card with parts are [NewSteps.next].
     */
    fun next(): CardPhase? = when (this) {
        Listen -> Read
        Read -> Recall
        Intro -> Recall
        Recall, Whole -> null
    }

    companion object {
        fun first(card: LessonCard): CardPhase = if (card is LessonCard.New) Listen else Intro
    }
}

/**
 * The position inside the current card: its phase and, in Recall and Whole, the session with the answers so far. For a new
 * passage [chunk] is the index of the part (0-based) and [repeat] the repeat of "Read" (1-based). It lives in the view model (a
 * rotation keeps it) and is saved as text for the case the process dies; it applies only to the card with the same [key].
 */
data class CardProgress(
    val key: String,
    val phase: CardPhase,
    val recall: HifzSession? = null,
    val chunk: Int = 0,
    val repeat: Int = 1,
) {
    /** The place as a step of [NewSteps]. */
    val step: NewStep get() = NewStep(phase, chunk, repeat)

    fun encode(): String =
        listOf(CodecVersion, key, phase.ordinal.toString(), chunk.toString(), repeat.toString(), recall?.encode().orEmpty()).joinToString(Separator)

    companion object {
        private const val CodecVersion = "c2"

        /** The first version: no part and no repeat (a new passage was one part). Still read, as part 0 repeat 1. */
        private const val CodecVersionOld = "c1"
        private const val Separator = "~"

        fun first(card: LessonCard) = CardProgress(card.key, CardPhase.first(card))

        fun at(key: String, step: NewStep, recall: HifzSession? = null) = CardProgress(key, step.phase, recall, step.chunk, step.repeat)

        /** Reads [encode]'s output (and the output of the first version); null for anything else, including the empty string. */
        fun decode(text: String?): CardProgress? {
            if (text.isNullOrEmpty()) return null
            val version = text.substringBefore(Separator)
            return when (version) {
                CodecVersion -> decodeCurrent(text)
                CodecVersionOld -> decodeOld(text)
                else -> null
            }
        }

        private fun decodeOld(text: String): CardProgress? {
            val parts = text.split(Separator, limit = 4)
            if (parts.size != 4 || parts[1].isEmpty()) return null
            val phase = parts[2].toIntOrNull()?.let { CardPhase.entries.getOrNull(it) } ?: return null
            val recall = if (parts[3].isEmpty()) null else HifzSession.decode(parts[3]) ?: return null
            if (phase == CardPhase.Recall && recall == null) return null
            return CardProgress(parts[1], phase, recall)
        }

        private fun decodeCurrent(text: String): CardProgress? {
            val parts = text.split(Separator, limit = 6)
            if (parts.size != 6 || parts[1].isEmpty()) return null
            val phase = parts[2].toIntOrNull()?.let { CardPhase.entries.getOrNull(it) } ?: return null
            val chunk = parts[3].toIntOrNull()?.takeIf { it >= 0 } ?: return null
            val repeat = parts[4].toIntOrNull()?.takeIf { it in 1..NewSteps.READ_REPEATS } ?: return null
            val recall = if (parts[5].isEmpty()) null else HifzSession.decode(parts[5]) ?: return null
            if ((phase == CardPhase.Recall || phase == CardPhase.Whole) && recall == null) return null
            return CardProgress(parts[1], phase, recall, chunk, repeat)
        }
    }
}

/** The sound of the "Listen" phase of a new passage. */
object ListenPlan {
    /**
     * The ayahs (numbers in the surah) in the order they are played: every ayah [ayahRepeats] times in turn, then the
     * whole passage [passageRepeats] times (each ayah once per pass). A passage of one ayah has no passes of its own
     * (the repeats of the ayah are the passage). [ayahRepeats] is at least 1.
     */
    fun sequence(startAyah: Int, endAyah: Int, ayahRepeats: Int, passageRepeats: Int): List<Int> {
        if (endAyah < startAyah) return emptyList()
        val ayahs = startAyah..endAyah
        val each = ayahs.flatMap { ayah -> List(ayahRepeats.coerceAtLeast(1)) { ayah } }
        if (startAyah == endAyah || passageRepeats <= 0) return each
        return each + List(passageRepeats) { ayahs.toList() }.flatten()
    }

    /** One pass over the passage: what "listen first" of a repetition plays. */
    fun once(startAyah: Int, endAyah: Int): List<Int> = sequence(startAyah, endAyah, ayahRepeats = 1, passageRepeats = 0)

    /** "Listen" of one part of a new passage: every ayah of the part [ayahRepeats] times in turn (with the echo pause), no passes over the part. */
    fun chunk(chunk: NewChunk, ayahRepeats: Int): List<Int> = sequence(chunk.startAyah, chunk.endAyah, ayahRepeats, passageRepeats = 0)
}

/** The two answers "Change" of the result row offers for the whole passage. */
enum class PassageRating { ALL_REMEMBERED, WAS_HARD }

/** What a finished recall of a passage writes (phase 6): derived from the answers to its ayahs, no sheet of four grades. */
object PassageResults {
    /**
     * "Hard" of the result row starts ON when the grade the answers give is [ReviewGrade.FORGOT] (half of the ayahs or more with a
     * mistake) and OFF otherwise; the person can switch it either way. Always false while some ayah is not answered.
     */
    fun hardByDefault(session: HifzSession): Boolean = session.finished && session.suggestedGrade == ReviewGrade.FORGOT

    /**
     * The grade and the difficult ayahs of the finished [session]: no ayah "With a mistake" - [ReviewGrade.GOOD]; fewer than half -
     * [ReviewGrade.HARD]; half or more - [ReviewGrade.FORGOT] ([RecallGrading.suggest]); the lesson never gives EASY. With [rating]:
     * [PassageRating.ALL_REMEMBERED] is GOOD with no difficult ayahs, [PassageRating.WAS_HARD] is HARD with the ayahs marked. Null
     * while some ayah is not answered.
     */
    fun of(session: HifzSession, rating: PassageRating? = null): RecallResult? {
        if (!session.finished) return null
        return when (rating) {
            null -> RecallGrading.resultOf(session)
            PassageRating.ALL_REMEMBERED -> RecallResult(ReviewGrade.GOOD, emptySet())
            PassageRating.WAS_HARD -> RecallResult(ReviewGrade.HARD, session.hardAyahs)
        }
    }
}

/** The shared numbers of the recall of the lesson (both platforms draw the ayah in focus the same way). */
object RecallFocus {
    /** The ayah in focus is this many times larger than the Arabic text of the reading size (capped by the largest reading size). */
    const val SCALE = 1.25f

    /** The factor to draw the ayah in focus with when the Arabic text is [readingSize] (sp or pt): [SCALE], less where it would pass the largest reading size. */
    fun scaleFor(readingSize: Int): Float = if (readingSize <= 0) SCALE else minOf(SCALE, ReadingSizes.MAX.toFloat() / readingSize).coerceAtLeast(1f)
}

/** Fits a saved [CardProgress] to the card it is applied to (a state from an older version, or a card that changed). Pure. */
object CardProgressFit {
    /**
     * [chunks] are the parts of a new passage (empty for a repetition). A repetition has no parts: Listen and Read become Intro, Whole
     * becomes Recall. A new passage has no Intro; the part is kept inside the passage; Whole of a one-part passage is its Recall; a
     * Recall whose session is the whole passage (the first version of the saved state) of a passage with parts is Whole; a Recall or
     * Whole without a session starts again at Listen of that part.
     */
    fun of(progress: CardProgress, isNew: Boolean, chunks: List<NewChunk>): CardProgress {
        if (!isNew) {
            val phase = when (progress.phase) {
                CardPhase.Listen, CardPhase.Read, CardPhase.Intro -> CardPhase.Intro
                CardPhase.Recall, CardPhase.Whole -> if (progress.recall == null) CardPhase.Intro else CardPhase.Recall
            }
            return progress.copy(phase = phase, chunk = 0, repeat = 1, recall = if (phase == CardPhase.Recall) progress.recall else null)
        }
        val count = chunks.size.coerceAtLeast(1)
        val chunk = progress.chunk.coerceIn(0, count - 1)
        var phase = if (progress.phase == CardPhase.Intro) CardPhase.Listen else progress.phase
        if (phase == CardPhase.Whole && count <= 1) phase = CardPhase.Recall
        val session = progress.recall
        if (phase == CardPhase.Recall && session != null && count > 1) {
            val expected = chunks.getOrNull(chunk)
            if (expected != null && (session.firstAyah != expected.startAyah || session.lastAyah != expected.endAyah)) phase = CardPhase.Whole
        }
        if ((phase == CardPhase.Recall || phase == CardPhase.Whole) && session == null) phase = CardPhase.Listen
        val keepsSession = phase == CardPhase.Recall || phase == CardPhase.Whole
        return CardProgress(
            progress.key, phase, if (keepsSession) session else null,
            chunk = if (phase == CardPhase.Whole) 0 else chunk,
            repeat = if (phase == CardPhase.Read) progress.repeat.coerceIn(1, NewSteps.READ_REPEATS) else 1,
        )
    }
}
