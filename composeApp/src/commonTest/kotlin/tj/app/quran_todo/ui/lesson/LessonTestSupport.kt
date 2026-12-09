package tj.app.quran_todo.ui.lesson

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.data.database.entity.quran.AyahEntity
import tj.app.quran_todo.data.database.entity.quran.SurahEntity
import tj.app.quran_todo.data.database.entity.quran.SurahWithAyahs
import tj.app.quran_todo.domain.model.ChapterNameModel
import tj.app.quran_todo.hifz.Fx
import tj.app.quran_todo.hifz.HifzRepository
import tj.app.quran_todo.hifz.ReviewResult
import tj.app.quran_todo.hifz.backup.BackupData
import tj.app.quran_todo.hifz.backup.VerifiedBackup
import tj.app.quran_todo.hifz.known.AyahSpan
import tj.app.quran_todo.hifz.known.KnownPreview
import tj.app.quran_todo.hifz.known.KnownSelection
import tj.app.quran_todo.hifz.known.KnownStrength
import tj.app.quran_todo.hifz.known.KnownUndo
import tj.app.quran_todo.hifz.model.HifzPlan
import tj.app.quran_todo.hifz.model.HifzScope
import tj.app.quran_todo.hifz.model.NewPassageResult
import tj.app.quran_todo.hifz.model.Passage
import tj.app.quran_todo.hifz.model.PassageStage
import tj.app.quran_todo.hifz.model.PlanPause
import tj.app.quran_todo.hifz.model.ReviewGrade
import tj.app.quran_todo.hifz.model.ReviewKind
import tj.app.quran_todo.hifz.model.ReviewLogEntry
import tj.app.quran_todo.hifz.model.SurahCoverage
import tj.app.quran_todo.hifz.model.SurahHifzStatus
import tj.app.quran_todo.hifz.schedule.LessonBuilder
import tj.app.quran_todo.hifz.schedule.LessonInput
import tj.app.quran_todo.hifz.schedule.LessonPlan
import tj.app.quran_todo.hifz.schedule.PassageOps
import tj.app.quran_todo.hifz.schedule.PlanForecast
import tj.app.quran_todo.hifz.schedule.ReturnInfo
import tj.app.quran_todo.khatm.KhatmPlan
import tj.app.quran_todo.khatm.KhatmState

/**
 * A hifz repository in memory for the lesson tests: the lesson is the real [LessonBuilder] over the passages and the log, the writes are the
 * real [PassageOps]; everything else the lesson does not read is empty. [newCalls] and [reviewCalls] record what the lesson wrote and for which day.
 */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class FakeHifz(
    private val plan: HifzPlan? = null,
    passages: List<Passage> = emptyList(),
    log: List<ReviewLogEntry> = emptyList(),
) : HifzRepository {
    class State(val passages: List<Passage>, val log: List<ReviewLogEntry>, val hardFirst: List<Long>)

    data class NewCall(val surah: Int, val start: Int, val end: Int, val grade: ReviewGrade, val hard: Set<Int>, val day: Int)
    data class ReviewCall(val id: Long, val grade: ReviewGrade, val hard: Set<Int>, val day: Int)

    val state = MutableStateFlow(State(passages, log, emptyList()))
    val newCalls = mutableListOf<NewCall>()
    val reviewCalls = mutableListOf<ReviewCall>()
    val hardMarks = mutableListOf<Long>()
    private var nextId = 100L
    private var logId = 1_000L

    private fun lessonOf(today: Int, s: State): LessonPlan = LessonBuilder.build(
        LessonInput(
            today = today, plan = plan, passages = s.passages,
            todayLog = s.log.filter { it.epochDay == today }, metrics = Fx.flat, hardFirst = s.hardFirst,
            yesterdayLog = s.log.filter { it.epochDay == today - 1 },
            firstEver = s.passages.isEmpty() && s.log.none { it.kind != ReviewKind.LISTEN },
        ),
    )

    override fun lesson(today: Int): Flow<LessonPlan> = state.map { lessonOf(today, it) }
    override fun lesson(today: Flow<Int>): Flow<LessonPlan> = today.flatMapLatest { lesson(it) }

    private fun entry(id: Long?, surah: Int, start: Int, end: Int, kind: ReviewKind, grade: ReviewGrade, day: Int) =
        ReviewLogEntry(++logId, id, surah, start, end, kind, grade, day, day * 86_400_000L + logId)

    override suspend fun completeNew(surah: Int, startAyah: Int, endAyah: Int, grade: ReviewGrade, hardAyahs: Set<Int>, today: Int): NewPassageResult {
        newCalls += NewCall(surah, startAyah, endAyah, grade, hardAyahs, today)
        val s = state.value
        if (PassageOps.overlaps(s.passages, surah, startAyah, endAyah)) return NewPassageResult.Overlaps
        val id = nextId++
        val created = PassageOps.newPassage(surah, startAyah, endAyah, hardAyahs, today).copy(id = id)
        state.value = State(s.passages + created, s.log + entry(id, surah, startAyah, endAyah, ReviewKind.NEW, grade, today), s.hardFirst)
        return NewPassageResult.Created(id)
    }

    override suspend fun review(passageId: Long, grade: ReviewGrade, hardAyahs: Set<Int>, today: Int): ReviewResult? {
        reviewCalls += ReviewCall(passageId, grade, hardAyahs, today)
        val s = state.value
        val outcome = PassageOps.review(s.passages, passageId, grade, hardAyahs, today, Fx.flat) ?: return null
        val was = outcome.before
        val log = s.log.map { if (it.passageId in outcome.absorbed && it.epochDay == today) it.copy(passageId = passageId) else it } +
            entry(passageId, was.surah, was.startAyah, was.endAyah, outcome.kind, grade, today)
        state.value = State(outcome.passages, log, s.hardFirst)
        val now = outcome.passages.first { it.id == passageId }
        return ReviewResult(passageId, outcome.kind, now.stage, now.nextDueEpochDay, merged = false)
    }

    override suspend fun markHardFirst(passageId: Long) {
        hardMarks += passageId
        val s = state.value
        state.value = State(s.passages, s.log, s.hardFirst + passageId)
    }

    override fun hardFirst(): Flow<List<Long>> = state.map { it.hardFirst }
    override fun reviewLog(fromDay: Int, toDay: Int): Flow<List<ReviewLogEntry>> =
        state.map { s -> s.log.filter { it.epochDay in fromDay..toDay && it.kind != ReviewKind.LISTEN } }
    override fun listenLog(fromDay: Int, toDay: Int): Flow<List<ReviewLogEntry>> = flowOf(emptyList())
    override fun streak(today: Int): Flow<Int> = flowOf(1)
    override fun streak(today: Flow<Int>): Flow<Int> = flowOf(1)
    override fun returnInfo(today: Flow<Int>): Flow<ReturnInfo> = flowOf(ReturnInfo(missedDays = 0, lastStudyDay = null, startedToday = false, bestStreak = 0))
    override fun lighterUntil(): Flow<Int?> = flowOf(null)
    override fun hardAyahs(): Flow<Map<Int, Set<Int>>> = flowOf(emptyMap())
    override fun forecast(today: Int): Flow<PlanForecast?> = flowOf(null)
    override fun forecast(today: Flow<Int>): Flow<PlanForecast?> = flowOf(null)
    override fun forecast(plan: HifzPlan, today: Int): Flow<PlanForecast> = emptyFlow()
    override fun surahCoverage(surah: Int): Flow<SurahCoverage> = state.map { s ->
        SurahCoverage(surah, 0, emptySet(), emptySet(), emptySet(), s.passages.filter { it.surah == surah }, false, null)
    }

    // -- not used by the lesson ------------------------------------------------------------------------------
    override fun plan(): Flow<HifzPlan?> = flowOf(plan)
    override suspend fun setLighterWeek(today: Int?) = Unit
    override fun pause(today: Int): Flow<PlanPause?> = flowOf(null)
    override fun pause(today: Flow<Int>): Flow<PlanPause?> = flowOf(null)
    override fun khatm(): Flow<KhatmState?> = flowOf(null)
    override suspend fun saveKhatm(plan: KhatmPlan, keepProgress: Boolean) = Unit
    override suspend fun markKhatmPortionRead(today: Int) = Unit
    override suspend fun markKhatmUpTo(page: Int, today: Int) = Unit
    override suspend fun clearKhatm() = Unit
    override fun surahStatuses(): Flow<Map<Int, SurahHifzStatus>> = flowOf(emptyMap())
    override fun coverageStatuses(): Flow<Map<Int, SurahHifzStatus>> = flowOf(emptyMap())
    override fun learnedAyahs(): Flow<Map<Int, Set<Int>>> = flowOf(emptyMap())
    override fun coveredCounts(): Flow<Map<Int, Int>> = flowOf(emptyMap())
    override fun coveredAyahs(): Flow<Map<Int, Set<Int>>> = flowOf(emptyMap())
    override fun oldWeight(): Flow<Int> = flowOf(0)
    override suspend fun estimateMinutes(surah: Int, startAyah: Int, endAyah: Int, isNew: Boolean): Int = 1
    override suspend fun logCheck(surah: Int, startAyah: Int, endAyah: Int, grade: ReviewGrade, hardAyahs: Set<Int>, today: Int) = Unit
    override suspend fun drillHard(surah: Int, remembered: Set<Int>, stillHard: Set<Int>, today: Int) = Unit
    override suspend fun logListened(passageIds: List<Long>, today: Int) = Unit
    override suspend fun markKnown(surah: Int, startAyah: Int, endAyah: Int, today: Int) = Unit
    override suspend fun forget(surah: Int, startAyah: Int, endAyah: Int) = Unit
    override suspend fun markKnown(spans: List<AyahSpan>, strength: KnownStrength, today: Int): KnownUndo = error("unused")
    override suspend fun markKnownWithCircle(spans: List<AyahSpan>, strength: KnownStrength, circleDays: Int, today: Int): KnownUndo = error("unused")
    override suspend fun restore(undo: KnownUndo) = Unit
    override suspend fun setManzilDays(days: Int) = Unit
    override fun manzilDays(): Flow<Int> = MutableStateFlow(7)
    override fun previewKnown(selection: KnownSelection, strength: KnownStrength, circleDays: Int): Flow<KnownPreview> = emptyFlow()
    override suspend fun setPlan(scope: HifzScope, surahOrder: List<Int>, dailyNewAyahs: Int, targetEpochDay: Int?, manzilDays: Int, today: Int) = Unit
    override suspend fun learnNext(surah: Int, today: Int) = Unit
    override suspend fun clearPlan() = Unit
    override suspend fun markHard(surah: Int, ayahs: Set<Int>, today: Int) = Unit
    override suspend fun pausePlan(days: Int, today: Int) = Unit
    override suspend fun resumePlan(today: Int) = Unit
    override suspend fun importLegacyIfNeeded() = Unit
    override suspend fun exportBackupData(): BackupData = error("not used")
    override suspend fun replaceWithBackup(backup: VerifiedBackup) = Unit
}

/** The Quran text of the lesson in memory. [surahs] is empty to model "the Quran is not loaded yet". */
class FakeLessonText(surahs: List<SurahWithAyahs> = emptyList()) : LessonText {
    val quran = MutableStateFlow(surahs)
    override val completeQuran: Flow<List<SurahWithAyahs>> = quran
    override fun completeQuranNow(): List<SurahWithAyahs> = quran.value
    override val surahNames: Flow<Map<Int, String>> = flowOf(emptyMap())
    override fun surahNamesNow(): Map<Int, String> = emptyMap()
    override val chapterNames = MutableStateFlow<Map<Int, ChapterNameModel>>(emptyMap())
    override val translations = MutableStateFlow<Map<Int, String>>(emptyMap())
    override val footnotes = MutableStateFlow<Map<Int, String>>(emptyMap())
    override val translationFailedSurah = MutableStateFlow<Int?>(null)
    override fun loadChapterNames(language: AppLanguage) = Unit
    override fun loadTranslations(surah: Int, language: AppLanguage, expectedCount: Int, force: Boolean) = Unit

    companion object {
        /** A surah of [ayahCount] ayahs of the text "text N" (the first global number is [firstGlobal]). */
        fun surah(number: Int, ayahCount: Int, firstGlobal: Int = 1) = SurahWithAyahs(
            surah = SurahEntity(number, "name", "englishName", "translation", "Meccan", "edition"),
            ayahs = (1..ayahCount).map { inSurah ->
                AyahEntity(
                    number = firstGlobal + inSurah - 1, numberInSurah = inSurah,
                    juz = 1, hizbQuarter = 1, manzil = 1, page = 1, ruku = 1, sajda = null,
                    text = "text $inSurah", surahNumber = number,
                )
            },
        )
    }
}

/** The shape of a passage of the tests. */
fun reviewPassage(id: Long, surah: Int, start: Int, end: Int, stage: PassageStage = PassageStage.R1, due: Int? = 0, learned: Int = 0, last: Int? = null) =
    Fx.passage(id, surah, start, end, stage = stage, due = due, last = last, learned = learned)
