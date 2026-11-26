package tj.app.quran_todo.sync

import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.Clock
import tj.app.quran_todo.hifz.HifzRepository
import tj.app.quran_todo.hifz.backup.BackupCodec
import tj.app.quran_todo.hifz.backup.BackupData
import tj.app.quran_todo.hifz.backup.BackupFile
import tj.app.quran_todo.hifz.backup.BackupFormat
import tj.app.quran_todo.hifz.backup.BackupHifz
import tj.app.quran_todo.hifz.backup.BackupParse
import tj.app.quran_todo.hifz.backup.BackupSettings
import tj.app.quran_todo.khatm.KhatmStorage
import tj.app.quran_todo.ui.settings.TransferSettings
import tj.app.quran_todo.ui.state.UiPrefs

/**
 * A small string store: on iOS the iCloud key-value store (remote) and `UserDefaults` (the local record of the last sync), implemented
 * in Swift.
 */
interface SyncKeyValueStore {
    fun get(key: String): String?
    fun put(key: String, value: String)
    fun remove(key: String)
}

/** What one [SyncEngine.sync] did. */
class SyncReport(
    /** The progress of this phone changed (the database was rewritten with the merged data). */
    val dataChanged: Boolean,
    /** Settings that the other phone changed later: the caller applies them (they need the app root's setters). Null when none. */
    val settingsToApply: BackupSettings?,
    /** Something was written to iCloud. */
    val pushed: Boolean,
    /** A newer app wrote the data: nothing was done. */
    val remoteTooNew: Boolean,
    /** The data does not fit the store: the log (and, if needed, nothing else) was left out; true when even that did not help. */
    val tooLarge: Boolean,
    /** Bytes written in all (the values of the five keys). */
    val bytes: Int,
    /** When the sync ended (epoch milliseconds). */
    val at: Long,
)

/** One backup file made for iCloud Drive. */
class BackupText(val text: String, val fileName: String)

/**
 * Merges this phone with the iCloud key-value copy and writes the result back (task M). One call does both directions, so a push after
 * a lesson also brings in what another phone did meanwhile, and a notification of an external change is the same call.
 *
 * The rules are in [SyncMerge]. The database is rewritten only when the merge brought something this phone did not have
 * ([HifzRepository.replaceWithBackup] with the merged data, one transaction).
 */
class SyncEngine(
    private val remote: SyncKeyValueStore,
    private val local: SyncKeyValueStore,
    private val hifz: HifzRepository,
    private val uiPrefs: UiPrefs,
    private val appVersion: () -> String,
    private val clock: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) {
    private val mutex = Mutex()

    /** When the last [sync] ended, epoch milliseconds; null if never. */
    fun lastSyncAt(): Long? = local.get(LAST_SYNC_KEY)?.toLongOrNull()

    /** Forgets the record of the last sync: the next [sync] treats this phone as new (used when the switch is turned off and on). */
    fun forgetLocalRecord() {
        for (key in SyncKeys.ALL) local.remove(BASE + key)
        local.remove(LAST_SYNC_KEY)
    }

    /** Emits (after a pause) when the progress or the khatm changes: the cue for [sync]. */
    @OptIn(FlowPreview::class)
    fun changes(today: () -> Int): Flow<Unit> = merge(
        hifz.khatm().map { },
        hifz.plan().map { },
        hifz.learnedAyahs().map { },
        hifz.reviewLog(today() - 1, today() + 1).map { },
    ).debounce(DEBOUNCE_MS)

    suspend fun sync(): SyncReport = mutex.withLock { syncLocked() }

    private fun base(key: String): Versioned? = (SyncCodec.unwrap(local.get(BASE + key)) as? SyncValue.Ok)?.value

    private fun remoteValue(key: String): SyncValue = SyncCodec.unwrap(remote.get(key))

    private suspend fun syncLocked(): SyncReport {
        val now = clock()
        val today = (now / MS_PER_DAY).toInt()

        val remotes = SyncKeys.ALL.associateWith { remoteValue(it) }
        remotes.values.firstOrNull { it is SyncValue.NewerVersion }?.let {
            return SyncReport(false, null, false, true, false, 0, now)
        }
        fun remoteOk(key: String): Versioned? = (remotes.getValue(key) as? SyncValue.Ok)?.value
        val hasRemote = remotes.values.any { it is SyncValue.Ok }

        val data = hifz.exportBackupData()
        val meta = data.hifz.meta

        // ---- this phone, as groups ----
        val planLocal = SyncCodec.encodePlan(data.hifz.plan)
        val khatmLocal = SyncMerge.khatmPayload(meta[KhatmStorage.PLAN_KEY], meta[KhatmStorage.PAGE_KEY], meta[KhatmStorage.DAYS_KEY])
        val settingsLocal = SyncCodec.encodeSettings(SyncCodec.syncedSettings(TransferSettings.collect(uiPrefs)))

        fun version(key: String, payload: String) = SyncMerge.localVersion(payload, base(key), hasRemote, now)
        val planL = version(SyncKeys.PLAN, planLocal)
        val khatmL = version(SyncKeys.KHATM, khatmLocal)
        val settingsL = version(SyncKeys.SETTINGS, settingsLocal)

        // ---- last writer wins ----
        val planR = remoteOk(SyncKeys.PLAN)?.takeIf { SyncCodec.isPlanPayloadValid(it.payload) }
        val planM = SyncMerge.lastWriterWins(planL, planR)!!
        val khatmM = SyncMerge.khatm(khatmL, remoteOk(SyncKeys.KHATM))!!
        val settingsR = remoteOk(SyncKeys.SETTINGS)?.takeIf { SyncCodec.decodeSettings(it.payload) != null }
        val settingsM = SyncMerge.lastWriterWins(settingsL, settingsR)!!

        // ---- union ----
        val remotePassages = remoteOk(SyncKeys.PASSAGES)?.let { SyncCodec.decodePassages(it.payload) }
        val passages = SyncMerge.passages(data.hifz.passages, data.hifz.hard, remotePassages)
        val idOf = passages.passages.associate { Triple(it.surah, it.startAyah, it.endAyah) to it.id }
        val remoteLog = remoteOk(SyncKeys.LOG)?.let { SyncCodec.decodeLog(it.payload) }
        val log = SyncMerge.log(data.hifz.reviewLog, remoteLog) { s, a, b -> idOf[Triple(s, a, b)] }

        // ---- rewrite the database if the merge brought something ----
        val planChanged = planM.payload != planLocal
        val khatmChanged = khatmM.payload != khatmLocal
        val dataChanged = planChanged || khatmChanged || passages.changed || log.changed
        if (dataChanged) {
            val mergedMeta = meta.filterKeys { it !in KhatmStorage.KEYS }.toMutableMap()
            if (khatmM.payload.isNotEmpty()) {
                val parts = khatmM.payload.split(';')
                mergedMeta[KhatmStorage.PLAN_KEY] = parts[0]
                if (parts.getOrNull(1).orEmpty().isNotEmpty()) mergedMeta[KhatmStorage.PAGE_KEY] = parts[1]
                if (parts.getOrNull(2).orEmpty().isNotEmpty()) mergedMeta[KhatmStorage.DAYS_KEY] = parts[2]
            }
            val merged = BackupFile(
                format = BackupFormat.NAME,
                formatVersion = BackupFormat.VERSION,
                appVersion = appVersion(),
                exportedAt = now,
                dbVersion = BackupFormat.DB_VERSION,
                hifz = BackupHifz(
                    plan = SyncCodec.decodePlan(planM.payload),
                    passages = passages.passages,
                    hard = passages.hard,
                    reviewLog = log.entries,
                    meta = mergedMeta,
                ),
                notes = data.notes,
            )
            when (val parse = BackupCodec.verify(merged)) {
                is BackupParse.Ok -> hifz.replaceWithBackup(parse.backup)
                // A merge that does not verify is not applied; the phone keeps its data and nothing is pushed from it.
                is BackupParse.Failed -> return SyncReport(false, null, false, false, false, 0, now)
            }
        }

        // ---- settings: the other phone's later choice comes back to the caller ----
        val settingsToApply = if (settingsM.payload != settingsLocal) SyncCodec.decodeSettings(settingsM.payload) else null

        // ---- what goes to iCloud ----
        val mergedHard = passages.hard.mapNotNull { h ->
            val p = passages.passages.firstOrNull { it.id == h.passageId } ?: return@mapNotNull null
            SyncHard(p.surah, p.startAyah, p.endAyah, h.ayah, h.clearsAfter)
        }
        val passagesPayload = SyncCodec.encodePassages(passages.passages, mergedHard)
        val logPayload = SyncCodec.encodeLog(SyncMerge.logWindow(log.entries, today))
        val passagesV = unionVersion(SyncKeys.PASSAGES, passagesPayload, remoteOk(SyncKeys.PASSAGES), now)
        var logV = unionVersion(SyncKeys.LOG, logPayload, remoteOk(SyncKeys.LOG), now)

        val fixed = listOf(
            SyncKeys.PLAN to planM, SyncKeys.KHATM to khatmM, SyncKeys.SETTINGS to settingsM, SyncKeys.PASSAGES to passagesV,
        )
        var tooLarge = false
        var total = fixed.sumOf { SyncCodec.wrap(it.second).length } + SyncCodec.wrap(logV).length
        if (total > SyncFormat.MAX_TOTAL_BYTES) {
            // The log is the part that can go: the plan can be rebuilt from the passages, the log only feeds the streak.
            logV = Versioned(logV.ts, "")
            total = fixed.sumOf { SyncCodec.wrap(it.second).length } + SyncCodec.wrap(logV).length
            if (total > SyncFormat.MAX_TOTAL_BYTES) tooLarge = true
        }

        var pushed = false
        if (!tooLarge) {
            val all = fixed + (SyncKeys.LOG to logV)
            for ((key, value) in all) {
                if (remoteOk(key) != value) {
                    remote.put(key, SyncCodec.wrap(value))
                    pushed = true
                }
            }
        }

        // The record of this sync: what both sides now hold.
        for ((key, value) in fixed + (SyncKeys.LOG to logV)) local.put(BASE + key, SyncCodec.wrap(value))
        local.put(LAST_SYNC_KEY, now.toString())

        return SyncReport(dataChanged, settingsToApply, pushed, false, tooLarge, if (tooLarge) 0 else total, now)
    }

    private fun unionVersion(key: String, payload: String, remote: Versioned?, now: Long): Versioned = when {
        remote != null && remote.payload == payload -> remote
        base(key)?.payload == payload -> base(key)!!
        else -> Versioned(now, payload)
    }

    /** The one-file backup for iCloud Drive: the same JSON as the file "Save a copy" writes (settings included). */
    suspend fun makeBackup(): BackupText {
        val data: BackupData = hifz.exportBackupData()
        val exportedAt = clock()
        val file = BackupFile(
            format = BackupFormat.NAME,
            formatVersion = BackupFormat.VERSION,
            appVersion = appVersion(),
            exportedAt = exportedAt,
            dbVersion = BackupFormat.DB_VERSION,
            hifz = data.hifz,
            notes = data.notes,
            settings = TransferSettings.collect(uiPrefs),
        )
        val text = when (val parse = BackupCodec.verify(file)) {
            is BackupParse.Ok -> BackupCodec.encode(parse.backup)
            is BackupParse.Failed -> error("the copy does not verify: ${parse.error}")
        }
        return BackupText(text, BackupFormat.fileName(exportedAt))
    }

    private companion object {
        const val BASE = "base."
        const val LAST_SYNC_KEY = "lastSyncAt"
        const val DEBOUNCE_MS = 4_000L
        const val MS_PER_DAY = 86_400_000L
    }
}
