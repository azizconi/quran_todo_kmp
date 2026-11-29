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

    /**
     * The plan day the card belongs to (the day the lesson was built for, 0 when unknown). A result is written for this day, never for
     * "today at the moment of the tap", so a lesson that runs past midnight still writes the day it was started on.
     */
    val day: Int

    data class New(val item: LessonNew, override val day: Int = 0) : LessonCard {
        /** `new:<surah>:<a>-<b>:<epochDay>`: a saved position applies only to this very passage on this very day. */
        override val key: String get() = "new:${item.surah}:${item.startAyah}-${item.endAyah}:$day"
        override val block: LessonBlock get() = LessonBlock.New
        override val range: AyahRange get() = AyahRange(item.surah, item.startAyah, item.endAyah)
    }

    /** [position] counts from 1 among the cards of the block, [total] is the size of the block. */
    data class Review(
        val item: LessonItem,
        override val block: LessonBlock,
        val position: Int,
        val total: Int,
        override val day: Int = 0,
    ) : LessonCard {
        /** `p<id>:<a>-<b>:<epochDay>`: the range changes when passages are merged, and every day is a new card. */
        override val key: String get() = "p${item.passageId}:${item.startAyah}-${item.endAyah}:$day"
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
        LessonBlock.New -> plan.newBlock?.takeIf { it.state == LessonNewState.PENDING }?.let { LessonCard.New(it, plan.today) }
        LessonBlock.Recent -> reviewCard(plan.recent, LessonBlock.Recent, plan.today)
        LessonBlock.Old -> reviewCard(plan.old, LessonBlock.Old, plan.today)
    }

    private fun reviewCard(items: List<LessonItem>, block: LessonBlock, day: Int): LessonCard.Review? {
        val next = items.firstOrNull { !it.done } ?: return null
        return LessonCard.Review(next, block, position = items.count { it.done } + 1, total = items.size, day = day)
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
    /**
     * The ayahs answered "With a mistake" in the Recall of earlier parts of this passage (and in earlier rounds of this part). They are
     * not graded then (only the whole passage is), but they are written as difficult ayahs when the passage is stored.
     */
    val partHard: Set<Int> = emptySet(),
    /**
     * How many times the part was read again after "With a mistake" (0 = the ordinary run). While it is above 0, "Read" has
     * [NewSteps.REDO_READS] repeats and is followed by the Recall of the same part again.
     */
    val redo: Int = 0,
) {
    /** The place as a step of [NewSteps]. */
    val step: NewStep get() = NewStep(phase, chunk, repeat)

    fun encode(): String = listOf(
        CodecVersion, key, phase.ordinal.toString(), chunk.toString(), repeat.toString(), redo.toString(),
        partHard.sorted().joinToString(","), recall?.encode().orEmpty(),
    ).joinToString(Separator)

    companion object {
        private const val CodecVersion = "c3"

        /** The version before the re-reads after a mistake: no [partHard], no [redo]. Still read. */
        private const val CodecVersionC2 = "c2"

        /** The first version: no part and no repeat (a new passage was one part). Still read, as part 0 repeat 1. */
        private const val CodecVersionOld = "c1"
        private const val Separator = "~"

        fun first(card: LessonCard) = CardProgress(card.key, CardPhase.first(card))

        fun at(key: String, step: NewStep, recall: HifzSession? = null, partHard: Set<Int> = emptySet(), redo: Int = 0) =
            CardProgress(key, step.phase, recall, step.chunk, step.repeat, partHard, redo)

        /** Reads [encode]'s output (and the output of the older versions); null for anything else, including the empty string. */
        fun decode(text: String?): CardProgress? {
            if (text.isNullOrEmpty()) return null
            val version = text.substringBefore(Separator)
            return when (version) {
                CodecVersion -> decodeCurrent(text)
                CodecVersionC2 -> decodeC2(text)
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

        private fun decodeC2(text: String): CardProgress? {
            val parts = text.split(Separator, limit = 6)
            if (parts.size != 6 || parts[1].isEmpty()) return null
            val phase = parts[2].toIntOrNull()?.let { CardPhase.entries.getOrNull(it) } ?: return null
            val chunk = parts[3].toIntOrNull()?.takeIf { it >= 0 } ?: return null
            val repeat = parts[4].toIntOrNull()?.takeIf { it in 1..NewSteps.MAX_READ_REPEATS } ?: return null
            val recall = if (parts[5].isEmpty()) null else HifzSession.decode(parts[5]) ?: return null
            if ((phase == CardPhase.Recall || phase == CardPhase.Whole) && recall == null) return null
            return CardProgress(parts[1], phase, recall, chunk, repeat)
        }

        private fun decodeCurrent(text: String): CardProgress? {
            val parts = text.split(Separator, limit = 8)
            if (parts.size != 8 || parts[1].isEmpty()) return null
            val phase = parts[2].toIntOrNull()?.let { CardPhase.entries.getOrNull(it) } ?: return null
            val chunk = parts[3].toIntOrNull()?.takeIf { it >= 0 } ?: return null
            val repeat = parts[4].toIntOrNull()?.takeIf { it in 1..NewSteps.MAX_READ_REPEATS } ?: return null
            val redo = parts[5].toIntOrNull()?.takeIf { it in 0..NewSteps.MAX_REDO_ROUNDS } ?: return null
            val partHard = if (parts[6].isEmpty()) {
                emptySet()
            } else {
                parts[6].split(',').mapTo(LinkedHashSet()) { it.toIntOrNull()?.takeIf { ayah -> ayah > 0 } ?: return null }
            }
            val recall = if (parts[7].isEmpty()) null else HifzSession.decode(parts[7]) ?: return null
            if ((phase == CardPhase.Recall || phase == CardPhase.Whole) && recall == null) return null
            return CardProgress(parts[1], phase, recall, chunk, repeat, partHard, redo)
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
     *
     * [cardRange] is the range of the card the position is applied to. A session of another surah or of other ayahs than the card (or,
     * for a part, than the part and the whole card) is somebody else's answers: it is dropped, and the card starts that step again.
     * Null skips this check (the key of the card already holds the range, this is the second line of defence).
     */
    fun of(progress: CardProgress, isNew: Boolean, chunks: List<NewChunk>, cardRange: AyahRange? = null): CardProgress {
        if (!isNew) {
            val own = progress.recall?.takeIf { cardRange == null || it.matches(cardRange.surah, cardRange.startAyah, cardRange.endAyah) }
            val phase = when (progress.phase) {
                CardPhase.Listen, CardPhase.Read, CardPhase.Intro -> CardPhase.Intro
                CardPhase.Recall, CardPhase.Whole -> if (own == null) CardPhase.Intro else CardPhase.Recall
            }
            return progress.copy(
                phase = phase, chunk = 0, repeat = 1, redo = 0, partHard = emptySet(),
                recall = if (phase == CardPhase.Recall) own else null,
            )
        }
        val count = chunks.size.coerceAtLeast(1)
        val chunk = progress.chunk.coerceIn(0, count - 1)
        var phase = if (progress.phase == CardPhase.Intro) CardPhase.Listen else progress.phase
        if (phase == CardPhase.Whole && count <= 1) phase = CardPhase.Recall
        var session = progress.recall
        if (session != null && cardRange != null) {
            val part = chunks.getOrNull(chunk)
            val ofCard = session.matches(cardRange.surah, cardRange.startAyah, cardRange.endAyah)
            val ofPart = part != null && session.matches(cardRange.surah, part.startAyah, part.endAyah)
            val fits = when (phase) {
                CardPhase.Whole -> ofCard
                CardPhase.Recall -> ofPart || ofCard
                else -> true
            }
            if (!fits) session = null
        }
        if (phase == CardPhase.Recall && session != null && count > 1) {
            val expected = chunks.getOrNull(chunk)
            if (expected != null && (session.firstAyah != expected.startAyah || session.lastAyah != expected.endAyah)) phase = CardPhase.Whole
        }
        if ((phase == CardPhase.Recall || phase == CardPhase.Whole) && session == null) phase = CardPhase.Listen
        val keepsSession = phase == CardPhase.Recall || phase == CardPhase.Whole
        val redo = if (phase == CardPhase.Whole) 0 else progress.redo.coerceIn(0, NewSteps.MAX_REDO_ROUNDS)
        val partHard = if (cardRange == null) {
            progress.partHard
        } else {
            progress.partHard.filterTo(LinkedHashSet()) { it in cardRange.startAyah..cardRange.endAyah }
        }
        return CardProgress(
            progress.key, phase, if (keepsSession) session else null,
            chunk = if (phase == CardPhase.Whole) 0 else chunk,
            repeat = if (phase == CardPhase.Read) progress.repeat.coerceIn(1, NewSteps.MAX_READ_REPEATS) else 1,
            partHard = partHard,
            redo = redo,
        )
    }

    private fun HifzSession.matches(surah: Int, first: Int, last: Int): Boolean =
        items.isNotEmpty() && this.surah == surah && firstAyah == first && lastAyah == last
}
