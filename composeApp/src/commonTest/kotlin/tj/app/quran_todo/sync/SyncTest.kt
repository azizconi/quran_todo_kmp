package tj.app.quran_todo.sync

import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.hifz.backup.BackupHard
import tj.app.quran_todo.hifz.backup.BackupLogEntry
import tj.app.quran_todo.hifz.backup.BackupPassage
import tj.app.quran_todo.hifz.backup.BackupPlan
import tj.app.quran_todo.hifz.backup.BackupSettings
import tj.app.quran_todo.khatm.KhatmPlan
import tj.app.quran_todo.khatm.KhatmStorage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SyncTest {
    private fun passage(
        id: Long = 0, surah: Int = 114, start: Int = 1, end: Int = 6, learned: Int = 20500, stage: String = "R3",
        next: Int? = 20503, last: Int? = 20500, lapses: Int = 0,
    ) = BackupPassage(id, surah, start, end, learned, stage, next, last, lapses)

    private fun entry(ts: Long, surah: Int = 114, kind: String = "NEW", day: Int = 20500) =
        BackupLogEntry(0, null, surah, 1, 6, kind, "GOOD", day, ts)

    // ---- value wrapper ----

    @Test
    fun wrapRoundTripKeepsSemicolonsInThePayload() {
        val v = Versioned(1_773_000_000_000, "a;b;c\nd")
        assertEquals(SyncValue.Ok(v), SyncCodec.unwrap(SyncCodec.wrap(v)))
    }

    @Test
    fun unwrapRecognisesAbsentBrokenAndNewer() {
        assertEquals(SyncValue.Absent, SyncCodec.unwrap(null))
        assertEquals(SyncValue.Broken, SyncCodec.unwrap("garbage"))
        assertEquals(SyncValue.Broken, SyncCodec.unwrap("1;notatime;x"))
        assertEquals(SyncValue.NewerVersion(2), SyncCodec.unwrap("2;5;x"))
    }

    // ---- payload round trips ----

    @Test
    fun planRoundTrip() {
        val plan = BackupPlan("JUZ_30", listOf(114, 113, 112), 5, 20800, 20500, 7)
        assertEquals(plan, SyncCodec.decodePlan(SyncCodec.encodePlan(plan)))
        val noTarget = plan.copy(targetEpochDay = null)
        assertEquals(noTarget, SyncCodec.decodePlan(SyncCodec.encodePlan(noTarget)))
        assertEquals("", SyncCodec.encodePlan(null))
        assertTrue(SyncCodec.isPlanPayloadValid(""))
        assertFalse(SyncCodec.isPlanPayloadValid("nonsense"))
    }

    @Test
    fun passagesRoundTripWithHardAyahsAndNullDays() {
        val passages = listOf(passage(surah = 112, start = 1, end = 4, stage = "OLD", next = null, last = null, lapses = 2), passage())
        val hard = listOf(SyncHard(114, 1, 6, 4, 2))
        val decoded = SyncCodec.decodePassages(SyncCodec.encodePassages(passages, hard))
        assertNotNull(decoded)
        // Sorted by surah on the way out.
        assertEquals(passages.sortedBy { it.surah }, decoded.passages)
        assertEquals(hard, decoded.hard)
    }

    @Test
    fun brokenPassageLineMakesTheWholeGroupUnreadable() {
        assertNull(SyncCodec.decodePassages("P:1,2,3\n"))
        assertNull(SyncCodec.decodePassages("X:1\n"))
    }

    @Test
    fun logRoundTrip() {
        val log = listOf(entry(1_000), entry(2_000, kind = "CHECK"))
        assertEquals(log, SyncCodec.decodeLog(SyncCodec.encodeLog(log)))
        assertNull(SyncCodec.decodeLog("1,2,3"))
    }

    @Test
    fun settingsRoundTripKeepsOnlyTheSyncedSubset() {
        val all = BackupSettings(
            language = "tr", palette = "OCEAN", readingFontSize = 30, reminderEnabled = true, hapticsEnabled = false,
            translationChoice = mapOf("tr" to "qc:210", "ru" to "ru.abuadel"),
        )
        val synced = SyncCodec.syncedSettings(all)
        assertNull(synced.reminderEnabled)
        assertNull(synced.hapticsEnabled)
        val back = SyncCodec.decodeSettings(SyncCodec.encodeSettings(synced))
        assertEquals("tr", back?.language)
        assertEquals(30, back?.readingFontSize)
        // The text does not depend on the order the choices were made in.
        val reordered = SyncCodec.syncedSettings(all.copy(translationChoice = mapOf("ru" to "ru.abuadel", "tr" to "qc:210")))
        assertEquals(SyncCodec.encodeSettings(synced), SyncCodec.encodeSettings(reordered))
        assertNull(SyncCodec.decodeSettings("{not json"))
    }

    // ---- size budget ----

    @Test
    fun aTypicalProgressIsFarUnderTheBudget() {
        val passages = (0 until 300).map { passage(surah = 2, start = it * 2 + 1, end = it * 2 + 2, lapses = it % 3) }
        val hard = (0 until 40).map { SyncHard(2, it * 2 + 1, it * 2 + 2, it * 2 + 1, 2) }
        val log = (0 until SyncFormat.LOG_MAX_ENTRIES).map { entry(1_773_000_000_000 + it * 60_000L, day = 20500 + it / 10) }
        val total = SyncCodec.encodePassages(passages, hard).length + SyncCodec.encodeLog(log).length +
            SyncCodec.encodeSettings(SyncCodec.syncedSettings(BackupSettings(language = "ru", themeMode = "DARK", palette = "FOREST", translationChoice = mapOf("ru" to "ru.abuadel")))).length
        assertTrue(total < 60_000, "typical total was $total")
    }

    @Test
    fun everyAyahAsItsOwnPassageStillFitsTheStore() {
        // The worst case: all 6236 ayahs memorized one by one.
        val passages = ArrayList<BackupPassage>()
        for (surah in 1..QuranFacts.SURAH_COUNT) for (ayah in 1..QuranFacts.ayahCount(surah)) {
            passages += passage(surah = surah, start = ayah, end = ayah, learned = 20500, stage = "R30", next = 20530, last = 20500, lapses = 12)
        }
        assertEquals(6236, passages.size)
        val bytes = SyncCodec.wrap(Versioned(1_773_000_000_000, SyncCodec.encodePassages(passages, emptyList()))).length
        assertTrue(bytes < SyncFormat.MAX_TOTAL_BYTES - 60_000, "worst case was $bytes")
    }

    // ---- last writer wins ----

    @Test
    fun lastWriterWinsTakesTheNewerAndKeepsLocalOnATie() {
        val a = Versioned(10, "a")
        val b = Versioned(20, "b")
        assertEquals(b, SyncMerge.lastWriterWins(a, b))
        assertEquals(b, SyncMerge.lastWriterWins(b, a))
        assertEquals(a, SyncMerge.lastWriterWins(a, Versioned(10, "other")))
        assertEquals(a, SyncMerge.lastWriterWins(a, null))
        assertEquals(b, SyncMerge.lastWriterWins(null, b))
    }

    @Test
    fun localVersionKeepsTheStoredTimeWhileNothingChanged() {
        val base = Versioned(100, "same")
        assertEquals(base, SyncMerge.localVersion("same", base, hasRemote = true, now = 500))
        assertEquals(Versioned(500, "edited"), SyncMerge.localVersion("edited", base, hasRemote = true, now = 500))
    }

    @Test
    fun aNewPhoneLosesToWhatIsAlreadyInICloud() {
        val newcomer = SyncMerge.localVersion("defaults", base = null, hasRemote = true, now = 500)
        assertEquals(0L, newcomer.ts)
        assertEquals(Versioned(9, "icloud"), SyncMerge.lastWriterWins(newcomer, Versioned(9, "icloud")))
        // Nothing in iCloud yet: this phone is the writer.
        assertEquals(500L, SyncMerge.localVersion("mine", base = null, hasRemote = false, now = 500).ts)
    }

    // ---- khatm ----

    private fun khatm(plan: KhatmPlan, page: Int, days: Set<Int>) =
        SyncMerge.khatmPayload(KhatmStorage.encodePlan(plan), page.toString(), KhatmStorage.encodeDays(days))

    @Test
    fun theSameKhatmPlanKeepsTheFurthestPageAndAllDays() {
        val plan = KhatmPlan(20500, 20530)
        val local = Versioned(100, khatm(plan, 40, setOf(20500, 20501)))
        val remote = Versioned(200, khatm(plan, 25, setOf(20501, 20502)))
        val merged = SyncMerge.khatm(local, remote)!!
        assertEquals(khatm(plan, 40, setOf(20500, 20501, 20502)), merged.payload)
        assertEquals(200, merged.ts)
    }

    @Test
    fun aKhatmThatContainsTheOtherIsNotRewritten() {
        val plan = KhatmPlan(20500, 20530)
        val local = Versioned(100, khatm(plan, 40, setOf(20500, 20501)))
        val remote = Versioned(200, khatm(plan, 30, setOf(20500)))
        assertEquals(local, SyncMerge.khatm(local, remote))
    }

    @Test
    fun differentKhatmPlansFollowTheLastWriter() {
        val old = Versioned(100, khatm(KhatmPlan(20500, 20530), 40, setOf(20500)))
        val fresh = Versioned(200, khatm(KhatmPlan(20600, 20690), 0, emptySet()))
        assertEquals(fresh, SyncMerge.khatm(old, fresh))
        assertEquals(fresh, SyncMerge.khatm(fresh, old))
    }

    // ---- passages ----

    @Test
    fun aPassageOnlyTheOtherPhoneHasIsAdded() {
        val local = listOf(passage(id = 1, surah = 114))
        val remote = SyncPassages(listOf(passage(surah = 112, start = 1, end = 4)), emptyList())
        val merged = SyncMerge.passages(local, emptyList(), remote)
        assertTrue(merged.changed)
        assertEquals(2, merged.passages.size)
        assertEquals(listOf(1L, 2L), merged.passages.map { it.id })
        assertEquals(112, merged.passages[1].surah)
    }

    @Test
    fun theFurtherAdvancedRecordOfAPassageWinsAndKeepsTheLocalId() {
        val local = listOf(passage(id = 7, stage = "R3", last = 20500))
        val ahead = passage(stage = "R7", next = 20510, last = 20503)
        val merged = SyncMerge.passages(local, emptyList(), SyncPassages(listOf(ahead), emptyList()))
        assertTrue(merged.changed)
        assertEquals(ahead.copy(id = 7), merged.passages.single())
    }

    @Test
    fun anOlderRemoteRecordNeverReplacesLocalProgress() {
        val local = listOf(passage(id = 7, stage = "R14", last = 20510))
        val older = passage(stage = "R1", last = 20501)
        val merged = SyncMerge.passages(local, emptyList(), SyncPassages(listOf(older), emptyList()))
        assertFalse(merged.changed)
        assertEquals(local, merged.passages)
    }

    @Test
    fun onTheSameDayTheFurtherStageWinsAndEqualKeepsLocal() {
        val local = passage(id = 1, stage = "R3", last = 20500)
        assertTrue(SyncMerge.remoteIsAhead(local, passage(stage = "R7", last = 20500)))
        assertFalse(SyncMerge.remoteIsAhead(local, passage(stage = "R3", last = 20500)))
        assertFalse(SyncMerge.remoteIsAhead(local, passage(stage = "R1", last = 20500)))
    }

    @Test
    fun aRemotePassageThatOverlapsADifferentLocalOneIsIgnored() {
        val local = listOf(passage(id = 1, surah = 2, start = 1, end = 5))
        val remote = SyncPassages(listOf(passage(surah = 2, start = 3, end = 8)), emptyList())
        val merged = SyncMerge.passages(local, emptyList(), remote)
        assertFalse(merged.changed)
        assertEquals(local, merged.passages)
    }

    @Test
    fun difficultAyahsFollowThePassageThatWins() {
        val local = listOf(passage(id = 1, last = 20500), passage(id = 2, surah = 112, start = 1, end = 4))
        val localHard = listOf(BackupHard(1, 3, 2), BackupHard(2, 2, 1))
        // The remote record of 114 is ahead and has other difficult ayahs; 112 is not in the remote at all.
        val remote = SyncPassages(listOf(passage(stage = "R7", last = 20505)), listOf(SyncHard(114, 1, 6, 5, 2)))
        val merged = SyncMerge.passages(local, localHard, remote)
        assertEquals(setOf(BackupHard(1, 5, 2), BackupHard(2, 2, 1)), merged.hard.toSet())
    }

    @Test
    fun difficultAyahsOfALosingRemoteRecordAreNotTaken() {
        val local = listOf(passage(id = 1, stage = "R14", last = 20510))
        val remote = SyncPassages(listOf(passage(stage = "R1", last = 20501)), listOf(SyncHard(114, 1, 6, 2, 2)))
        val merged = SyncMerge.passages(local, emptyList(), remote)
        assertTrue(merged.hard.isEmpty())
        assertFalse(merged.changed)
    }

    @Test
    fun nothingRemoteMeansNothingChanged() {
        val local = listOf(passage(id = 1))
        val merged = SyncMerge.passages(local, emptyList(), null)
        assertFalse(merged.changed)
    }

    // ---- log ----

    @Test
    fun logEntriesAreUnitedWithoutDuplicates() {
        val local = listOf(entry(1_000).copy(id = 5, passageId = 1), entry(2_000).copy(id = 6, passageId = 1))
        val remote = listOf(entry(2_000), entry(3_000), entry(4_000, surah = 112))
        val merged = SyncMerge.log(local, remote) { s, _, _ -> if (s == 114) 1L else null }
        assertTrue(merged.changed)
        assertEquals(4, merged.entries.size)
        assertEquals(listOf(5L, 6L, 7L, 8L), merged.entries.map { it.id })
        assertEquals(1L, merged.entries[2].passageId)
        assertNull(merged.entries[3].passageId)
    }

    @Test
    fun theLogWindowKeepsRecentEntriesOnly() {
        val today = 20600
        val entries = listOf(entry(1, day = today - SyncFormat.LOG_WINDOW_DAYS - 1), entry(2, day = today), entry(3, day = today - 5))
        val window = SyncMerge.logWindow(entries, today)
        assertEquals(listOf(3L, 2L), window.map { it.timestamp })
        val many = (0 until 1000).map { entry(it.toLong(), day = today) }
        assertEquals(SyncFormat.LOG_MAX_ENTRIES, SyncMerge.logWindow(many, today).size)
        assertEquals(999L, SyncMerge.logWindow(many, today).first().timestamp)
    }

    // ---- two phones ----

    @Test
    fun twoPhonesThatMergeEachOthersDataAgree() {
        val a = listOf(passage(id = 1, surah = 114, stage = "R7", last = 20505), passage(id = 2, surah = 113, start = 1, end = 5, last = 20490))
        val b = listOf(passage(id = 1, surah = 114, stage = "R3", last = 20500), passage(id = 2, surah = 112, start = 1, end = 4, last = 20502))
        val aSeesB = SyncMerge.passages(a, emptyList(), SyncCodec.decodePassages(SyncCodec.encodePassages(b, emptyList())))
        val bSeesA = SyncMerge.passages(b, emptyList(), SyncCodec.decodePassages(SyncCodec.encodePassages(a, emptyList())))
        fun natural(list: List<BackupPassage>) = list.map { it.copy(id = 0) }.sortedBy { it.surah }
        assertEquals(natural(aSeesB.passages), natural(bSeesA.passages))
        // Nothing of either phone is lost.
        assertEquals(setOf(112, 113, 114), aSeesB.passages.map { it.surah }.toSet())
        assertIs<List<BackupPassage>>(aSeesB.passages)
    }
}
