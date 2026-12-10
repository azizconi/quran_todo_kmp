package tj.app.quran_todo.sync

import kotlinx.serialization.json.Json
import tj.app.quran_todo.hifz.backup.BackupLogEntry
import tj.app.quran_todo.hifz.backup.BackupPassage
import tj.app.quran_todo.hifz.backup.BackupPlan
import tj.app.quran_todo.hifz.backup.BackupSettings
import tj.app.quran_todo.hifz.backup.sanitized

/**
 * The iCloud key-value copy of the progress (task M, wave 2). The store holds at most 1 MB in total, so the data is written as a few
 * compact text values, one per group, never as the backup JSON:
 *
 * | key | group | merge |
 * |---|---|---|
 * | `qh.v1.plan` | the memorization plan | last writer wins |
 * | `qh.v1.khatm` | the reading plan and its progress | same plan: furthest page + union of days; else last writer wins |
 * | `qh.v1.settings` | a subset of the settings | last writer wins |
 * | `qh.v1.passages` | passages and difficult ayahs | union, the further-advanced record of a passage wins |
 * | `qh.v1.log` | the recent review log (a window) | union |
 *
 * A value is `"{formatVersion};{timestampMs};{payload}"`. The payload formats are line based (see the `encode*` functions).
 * Ids of the local database never leave the phone: passages are matched by their natural key (surah, first ayah, last ayah).
 */
object SyncKeys {
    const val PREFIX = "qh.v1."
    const val PLAN = "qh.v1.plan"
    const val KHATM = "qh.v1.khatm"
    const val SETTINGS = "qh.v1.settings"
    const val PASSAGES = "qh.v1.passages"
    const val LOG = "qh.v1.log"

    val ALL: List<String> = listOf(PLAN, KHATM, SETTINGS, PASSAGES, LOG)
}

object SyncFormat {
    /** The version written to every value. An older app that sees a bigger one does nothing and says so. */
    const val VERSION = 1

    /** The store holds 1 MB in all; this is the part we allow ourselves. */
    const val MAX_TOTAL_BYTES = 800_000

    /** The review log is a window: the newest entries of the last [LOG_WINDOW_DAYS] days, at most [LOG_MAX_ENTRIES]. */
    const val LOG_MAX_ENTRIES = 400
    const val LOG_WINDOW_DAYS = 120
}

/** A value of a group: when it was last changed (epoch milliseconds) and its payload. An empty payload means "nothing" (no plan, no khatm). */
data class Versioned(val ts: Long, val payload: String)

sealed interface SyncValue {
    data object Absent : SyncValue
    data class Ok(val value: Versioned) : SyncValue

    /** Written by a newer app: leave it alone. */
    data class NewerVersion(val version: Int) : SyncValue

    /** Unreadable: treated as absent (and overwritten by the next push). */
    data object Broken : SyncValue
}

/** The passages of the payload: ids are 0 (a natural key is the identity); [hard] refers to a passage by its natural key. */
data class SyncPassages(val passages: List<BackupPassage>, val hard: List<SyncHard>)

data class SyncHard(val surah: Int, val startAyah: Int, val endAyah: Int, val ayah: Int, val clearsAfter: Int)

object SyncCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
        explicitNulls = false
    }

    // ---- the value of a key ----

    fun wrap(value: Versioned): String = "${SyncFormat.VERSION};${value.ts};${value.payload}"

    fun unwrap(text: String?): SyncValue {
        if (text == null) return SyncValue.Absent
        val first = text.indexOf(';')
        val second = if (first < 0) -1 else text.indexOf(';', first + 1)
        if (second < 0) return SyncValue.Broken
        val version = text.substring(0, first).toIntOrNull() ?: return SyncValue.Broken
        if (version > SyncFormat.VERSION) return SyncValue.NewerVersion(version)
        if (version < 1) return SyncValue.Broken
        val ts = text.substring(first + 1, second).toLongOrNull() ?: return SyncValue.Broken
        return SyncValue.Ok(Versioned(ts, text.substring(second + 1)))
    }

    // ---- plan ----

    fun encodePlan(plan: BackupPlan?): String = plan?.let {
        "${it.scope}|${it.surahOrder.joinToString(",")}|${it.dailyNewAyahs}|${it.targetEpochDay ?: ""}|${it.startedEpochDay}|${it.manzilDays}"
    }.orEmpty()

    /** Null for "no plan" (empty) and for a payload that does not parse; [isPlanPayloadValid] tells them apart. */
    fun decodePlan(payload: String): BackupPlan? {
        if (payload.isEmpty()) return null
        val p = payload.split('|')
        if (p.size != 6) return null
        val order = p[1].split(',').map { it.toIntOrNull() ?: return null }
        return BackupPlan(
            scope = p[0],
            surahOrder = order,
            dailyNewAyahs = p[2].toIntOrNull() ?: return null,
            targetEpochDay = if (p[3].isEmpty()) null else p[3].toIntOrNull() ?: return null,
            startedEpochDay = p[4].toIntOrNull() ?: return null,
            manzilDays = p[5].toIntOrNull() ?: return null,
        )
    }

    fun isPlanPayloadValid(payload: String): Boolean = payload.isEmpty() || decodePlan(payload) != null

    // ---- passages (+ difficult ayahs) ----

    /** Sorted, so that equal data gives an equal text. */
    fun encodePassages(passages: List<BackupPassage>, hard: List<SyncHard>): String = buildString {
        for (p in passages.sortedWith(compareBy({ it.surah }, { it.startAyah }))) {
            append("P:").append(p.surah).append(',').append(p.startAyah).append(',').append(p.endAyah).append(',')
                .append(p.learnedEpochDay).append(',').append(p.stage).append(',')
                .append(p.nextDueEpochDay ?: "").append(',').append(p.lastReviewedEpochDay ?: "").append(',')
                .append(p.lapses).append('\n')
        }
        for (h in hard.sortedWith(compareBy({ it.surah }, { it.startAyah }, { it.ayah }))) {
            append("H:").append(h.surah).append(',').append(h.startAyah).append(',').append(h.endAyah).append(',')
                .append(h.ayah).append(',').append(h.clearsAfter).append('\n')
        }
    }

    /** Null when a line does not parse (the whole group is then ignored: a half-read progress is worse than none). */
    fun decodePassages(payload: String): SyncPassages? {
        val passages = ArrayList<BackupPassage>()
        val hard = ArrayList<SyncHard>()
        for (line in payload.lineSequence()) {
            if (line.isEmpty()) continue
            if (line.length < 3) return null
            val f = line.substring(2).split(',')
            when {
                line.startsWith("P:") -> {
                    if (f.size != 8) return null
                    passages += BackupPassage(
                        id = 0,
                        surah = f[0].toIntOrNull() ?: return null,
                        startAyah = f[1].toIntOrNull() ?: return null,
                        endAyah = f[2].toIntOrNull() ?: return null,
                        learnedEpochDay = f[3].toIntOrNull() ?: return null,
                        stage = f[4],
                        nextDueEpochDay = if (f[5].isEmpty()) null else f[5].toIntOrNull() ?: return null,
                        lastReviewedEpochDay = if (f[6].isEmpty()) null else f[6].toIntOrNull() ?: return null,
                        lapses = f[7].toIntOrNull() ?: return null,
                    )
                }
                line.startsWith("H:") -> {
                    if (f.size != 5) return null
                    hard += SyncHard(
                        surah = f[0].toIntOrNull() ?: return null,
                        startAyah = f[1].toIntOrNull() ?: return null,
                        endAyah = f[2].toIntOrNull() ?: return null,
                        ayah = f[3].toIntOrNull() ?: return null,
                        clearsAfter = f[4].toIntOrNull() ?: return null,
                    )
                }
                else -> return null
            }
        }
        return SyncPassages(passages, hard)
    }

    // ---- review log (a window) ----

    fun encodeLog(entries: List<BackupLogEntry>): String = buildString {
        for (e in entries.sortedWith(compareBy({ it.timestamp }, { it.surah }, { it.startAyah }))) {
            append(e.surah).append(',').append(e.startAyah).append(',').append(e.endAyah).append(',')
                .append(e.kind).append(',').append(e.grade).append(',').append(e.epochDay).append(',').append(e.timestamp).append('\n')
        }
    }

    fun decodeLog(payload: String): List<BackupLogEntry>? {
        val out = ArrayList<BackupLogEntry>()
        for (line in payload.lineSequence()) {
            if (line.isEmpty()) continue
            val f = line.split(',')
            if (f.size != 7) return null
            out += BackupLogEntry(
                id = 0,
                passageId = null,
                surah = f[0].toIntOrNull() ?: return null,
                startAyah = f[1].toIntOrNull() ?: return null,
                endAyah = f[2].toIntOrNull() ?: return null,
                kind = f[3],
                grade = f[4],
                epochDay = f[5].toIntOrNull() ?: return null,
                timestamp = f[6].toLongOrNull() ?: return null,
            )
        }
        return out
    }

    // ---- settings (a subset) ----

    /**
     * What follows a person to another phone: how the app looks and reads. The reminder, haptics, reduced motion and keep-screen-on stay
     * per device (a phone and a tablet differ), and so does the reader's playback behaviour.
     */
    fun syncedSettings(all: BackupSettings): BackupSettings = BackupSettings(
        language = all.language,
        themeMode = all.themeMode,
        themeFollowsSystem = all.themeFollowsSystem,
        palette = all.palette,
        readingFont = all.readingFont,
        readingFontSize = all.readingFontSize,
        dailyGoal = all.dailyGoal,
        showTranslation = all.showTranslation,
        readerLayout = all.readerLayout,
        translationTextSize = all.translationTextSize,
        reciter = all.reciter,
        lessonAyahRepeats = all.lessonAyahRepeats,
        lessonPassageRepeats = all.lessonPassageRepeats,
        hifzHint = all.hifzHint,
        tajweed = all.tajweed,
        wordMeanings = all.wordMeanings,
        similarMarks = all.similarMarks,
        similarMarksMode = all.similarMarksMode,
        similarColorEasyOnly = all.similarColorEasyOnly,
        tafsir = all.tafsir,
        // Sorted: the same choices must give the same text, or two phones would keep rewriting each other's value.
        translationChoice = all.translationChoice?.toList()?.sortedBy { it.first }?.toMap(),
    )

    fun encodeSettings(settings: BackupSettings): String = json.encodeToString(BackupSettings.serializer(), settings)

    fun decodeSettings(payload: String): BackupSettings? = try {
        json.decodeFromString(BackupSettings.serializer(), payload).sanitized()
    } catch (_: IllegalArgumentException) {
        null
    }
}
