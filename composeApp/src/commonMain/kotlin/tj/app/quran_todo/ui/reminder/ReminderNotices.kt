package tj.app.quran_todo.ui.reminder

import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.hifz.schedule.LessonNewState
import tj.app.quran_todo.hifz.schedule.LessonPlan
import tj.app.quran_todo.ui.i18n.passageRangeLabel
import tj.app.quran_todo.ui.i18n.reminderCopy
import tj.app.quran_todo.ui.state.LastReadPosition

/** What kind of notification it is (the `kind` of the `reminder_shown` event). */
enum class ReminderKind(val analyticsName: String) {
    /** The lesson of the day, a tap opens the lesson. */
    LESSON("lesson"),

    /** There is no lesson to do: "Continue reading", a tap opens the reader. */
    READING("reading"),
}

/** Where a tap on the notification goes. */
sealed interface ReminderTarget {
    /** The lesson of the day, over Home. */
    data object Lesson : ReminderTarget

    /** The Ramadan hub (`quranhifz://ramadan`). */
    data object Ramadan : ReminderTarget

    /** The last ten nights (`quranhifz://ramadan/nights`). */
    data object RamadanNights : ReminderTarget

    /** The Lesson tab with the card of the season (`quranhifz://season`). */
    data object Season : ReminderTarget

    /** The reader at [surah]; [ayah] is the number in the surah, null when only the surah is known. */
    data class Reader(
        val surah: Int,
        val ayah: Int?,
        /** The tap came from something that showed the translation of this ayah (the wide "Ayah of the day" widget): `Dest.Reader.withTranslation`. */
        val withTranslation: Boolean = false,
    ) : ReminderTarget
}

/** The notification as it will be posted. */
data class ReminderNotice(
    val kind: ReminderKind,
    val title: String,
    val body: String,
    val target: ReminderTarget,
)

/**
 * Decides whether a notification is due and what it says, from the lesson of the day (task B4). Pure: the tests feed it lessons
 * made by the real scheduler.
 *
 * - The plan is on pause (`paused`, task F2b): silence, neither about the lesson nor "Continue reading". The person asked for a rest.
 * - The lesson is done (`isComplete`): nothing is shown.
 * - Something is left to do: "Today: An-Naba 1–5 and 3 repetitions · ~12 min"; when part of the lesson is already done the same
 *   line starts with "Left:" and counts only what is left. A new passage that did not fit into the budget today (deferred) is
 *   not in today's lesson, so it is not in the text.
 * - Nothing to do at all (no plan and nothing to repeat) and the person has a reading position: "Continue reading: Al-Kahf, ayah 12".
 * - Otherwise nothing.
 */
object ReminderNotices {
    fun build(
        language: AppLanguage,
        lesson: LessonPlan,
        lastRead: LastReadPosition?,
        surahName: (Int) -> String,
    ): ReminderNotice? = build(language, lesson, lastRead, gentle = false, surahName = surahName)

    /** As above; [gentle] swaps the lesson line for the gentle one of a person who has been away (task U18). */
    fun build(
        language: AppLanguage,
        lesson: LessonPlan,
        lastRead: LastReadPosition?,
        gentle: Boolean,
        surahName: (Int) -> String,
    ): ReminderNotice? {
        if (lesson.paused != null) return null
        if (lesson.isComplete) return null
        val copy = reminderCopy(language)

        val newToLearn = lesson.newBlock?.takeIf { it.state == LessonNewState.PENDING }
        val repetitionsLeft = (lesson.recent + lesson.old).count { !it.done }
        if (newToLearn != null || repetitionsLeft > 0) {
            val partlyDone = lesson.newBlock?.state == LessonNewState.DONE || (lesson.recent + lesson.old).any { it.done }
            // A person who has been away for a few days gets the gentle line (task U18) instead of the list of what is due.
            val body = if (gentle) {
                copy.gentleBody(lesson.remainingMinutes)
            } else {
                copy.lessonBody(
                    newRange = newToLearn?.let { passageRangeLabel(surahName(it.surah), it.startAyah, it.endAyah) },
                    repetitions = repetitionsLeft,
                    minutes = lesson.remainingMinutes,
                    partlyDone = partlyDone,
                )
            }
            return ReminderNotice(ReminderKind.LESSON, copy.lessonTitle, body, ReminderTarget.Lesson)
        }

        val position = lastRead?.let(::readingTarget) ?: return null
        return ReminderNotice(
            kind = ReminderKind.READING,
            title = copy.readingTitle,
            body = copy.readingBody(surahName(position.surah), position.ayah),
            target = position,
        )
    }

    /**
     * The reader target of a reading position. A position kept by an old version has only the global ayah number: it is turned into
     * the number in the surah, or dropped (the surah alone opens) when it does not fit the surah.
     */
    fun readingTarget(position: LastReadPosition): ReminderTarget.Reader? {
        if (position.surah !in 1..SURAH_COUNT) return null
        val inSurah = position.ayahInSurah
            ?: position.legacyGlobalAyah?.let { it - QuranFacts.firstAyahNumber(position.surah) + 1 }
        val ayah = inSurah?.takeIf { it in 1..QuranFacts.ayahCount(position.surah) }
        return ReminderTarget.Reader(position.surah, ayah)
    }

    private const val SURAH_COUNT = 114
}
