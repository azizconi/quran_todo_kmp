package tj.app.quran_todo.sync

import tj.app.quran_todo.hifz.backup.BackupHard
import tj.app.quran_todo.hifz.backup.BackupLogEntry
import tj.app.quran_todo.hifz.backup.BackupPassage
import tj.app.quran_todo.hifz.model.PassageStage
import tj.app.quran_todo.khatm.KhatmStorage

/**
 * The merge rules of the iCloud copy. Pure functions.
 *
 * - Settings and the plan: **last writer wins** per group, by the timestamp of the value.
 * - Progress (passages, the khatm of one plan, the log): **never drops what this phone has**. Passages and log entries are united;
 *   when both phones know the same passage, the one that was reviewed later wins (the further stage on the same day); a remote passage
 *   that overlaps a different local one is ignored. What one phone deletes (a plan that is reset) does not delete the other's progress.
 */
object SyncMerge {

    /** Last writer wins. Equal times keep [local] (no needless rewrite). A missing side loses to a present one. */
    fun lastWriterWins(local: Versioned?, remote: Versioned?): Versioned? = when {
        local == null -> remote
        remote == null -> local
        remote.ts > local.ts -> remote
        else -> local
    }

    /**
     * The version of a local payload: the stored version of the last sync when the payload has not changed since, else "now". A phone that
     * never synced ([base] null) loses against what is already in iCloud ([hasRemote]): it is the newcomer, not the writer.
     */
    fun localVersion(payload: String, base: Versioned?, hasRemote: Boolean, now: Long): Versioned = when {
        base != null && base.payload == payload -> base
        base == null && hasRemote -> Versioned(0L, payload)
        else -> Versioned(now, payload)
    }

    // ---- khatm ----

    /** "plan;page;days" ([KhatmStorage] texts); empty for no khatm. */
    fun khatmPayload(plan: String?, page: String?, days: String?): String =
        if (plan.isNullOrBlank()) "" else "$plan;${page.orEmpty()};${days.orEmpty()}"

    /** The same plan: the furthest page and the union of the days read; a different plan: last writer wins. */
    fun khatm(local: Versioned?, remote: Versioned?): Versioned? {
        if (local == null || remote == null) return lastWriterWins(local, remote)
        val l = parseKhatm(local.payload)
        val r = parseKhatm(remote.payload)
        if (l != null && r != null && l.plan == r.plan) {
            val page = maxOf(l.page, r.page)
            val days = l.days + r.days
            val merged = Versioned(maxOf(local.ts, remote.ts), khatmPayload(
                KhatmStorage.encodePlan(l.plan), page.toString(), KhatmStorage.encodeDays(days),
            ))
            // Keep the exact text of a side when it already holds everything: no rewrite.
            return when (merged.payload) {
                local.payload -> local
                remote.payload -> remote
                else -> merged
            }
        }
        return lastWriterWins(local, remote)
    }

    private class KhatmParts(val plan: tj.app.quran_todo.khatm.KhatmPlan, val page: Int, val days: Set<Int>)

    private fun parseKhatm(payload: String): KhatmParts? {
        if (payload.isEmpty()) return null
        val parts = payload.split(';')
        if (parts.size != 3) return null
        val state = KhatmStorage.decode(parts[0], parts[1], parts[2]) ?: return null
        return KhatmParts(state.plan, state.progress.lastPage, state.progress.readDays)
    }

    // ---- passages ----

    class PassagesMerged(
        val passages: List<BackupPassage>,
        val hard: List<BackupHard>,
        /** True when the result differs from the local data (the database has to be rewritten). */
        val changed: Boolean,
    )

    private fun key(p: BackupPassage) = Triple(p.surah, p.startAyah, p.endAyah)

    /** Which of two records of one passage is further along: the later review, then the further stage. Equal: the local one. */
    fun remoteIsAhead(local: BackupPassage, remote: BackupPassage): Boolean {
        val l = local.lastReviewedEpochDay ?: local.learnedEpochDay
        val r = remote.lastReviewedEpochDay ?: remote.learnedEpochDay
        if (r != l) return r > l
        return rank(remote.stage) > rank(local.stage)
    }

    private fun rank(stage: String): Int = PassageStage.entries.firstOrNull { it.name == stage }?.rank ?: -1

    fun passages(
        local: List<BackupPassage>,
        localHard: List<BackupHard>,
        remote: SyncPassages?,
    ): PassagesMerged {
        if (remote == null) return PassagesMerged(local, localHard, false)
        val result = ArrayList<BackupPassage>(local)
        val index = HashMap<Triple<Int, Int, Int>, Int>()
        result.forEachIndexed { i, p -> index[key(p)] = i }
        var nextId = (local.maxOfOrNull { it.id } ?: 0L) + 1
        var changed = false
        // natural key -> true when the remote record decides the difficult ayahs of that passage
        val remoteDecides = HashSet<Triple<Int, Int, Int>>()

        for (r in remote.passages) {
            val k = key(r)
            val at = index[k]
            if (at != null) {
                if (remoteIsAhead(result[at], r)) {
                    result[at] = r.copy(id = result[at].id)
                    remoteDecides += k
                    changed = true
                }
            } else {
                val overlaps = result.any { it.surah == r.surah && r.startAyah <= it.endAyah && it.startAyah <= r.endAyah }
                if (overlaps) continue
                result += r.copy(id = nextId++)
                index[k] = result.lastIndex
                remoteDecides += k
                changed = true
            }
        }

        val idOf = result.associate { key(it) to it.id }
        val keyOfLocalId = local.associate { it.id to key(it) }
        val hard = ArrayList<BackupHard>()
        for (h in localHard) {
            val k = keyOfLocalId[h.passageId] ?: continue
            if (k in remoteDecides) continue
            hard += h
        }
        for (h in remote.hard) {
            val k = Triple(h.surah, h.startAyah, h.endAyah)
            if (k !in remoteDecides) continue
            val id = idOf[k] ?: continue
            if (h.ayah !in k.second..k.third) continue
            hard += BackupHard(id, h.ayah, h.clearsAfter)
        }
        val hardChanged = hard.toSet() != localHard.toSet()
        return PassagesMerged(result, hard, changed || hardChanged)
    }

    // ---- review log ----

    class LogMerged(val entries: List<BackupLogEntry>, val changed: Boolean)

    private fun logKey(e: BackupLogEntry) = listOf(e.timestamp, e.surah, e.startAyah, e.endAyah, e.kind)

    /**
     * Unites the log: every local entry stays, a remote entry joins when this phone has none with the same time, passage and kind.
     * [passageIdOf] maps a natural key of the merged passages to its id (null when the passage is gone).
     */
    fun log(
        local: List<BackupLogEntry>,
        remote: List<BackupLogEntry>?,
        passageIdOf: (surah: Int, start: Int, end: Int) -> Long?,
    ): LogMerged {
        if (remote == null) return LogMerged(local, false)
        val seen = local.mapTo(HashSet()) { logKey(it) }
        var nextId = (local.maxOfOrNull { it.id } ?: 0L) + 1
        val result = ArrayList<BackupLogEntry>(local)
        for (e in remote) {
            if (!seen.add(logKey(e))) continue
            result += e.copy(id = nextId++, passageId = passageIdOf(e.surah, e.startAyah, e.endAyah))
        }
        return LogMerged(result, result.size != local.size)
    }

    /** The window that goes to iCloud: the newest entries of the last days, at most [SyncFormat.LOG_MAX_ENTRIES]. */
    fun logWindow(entries: List<BackupLogEntry>, today: Int): List<BackupLogEntry> =
        entries.filter { it.epochDay >= today - SyncFormat.LOG_WINDOW_DAYS }
            .sortedByDescending { it.timestamp }
            .take(SyncFormat.LOG_MAX_ENTRIES)
}
