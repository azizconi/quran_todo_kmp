package tj.app.quran_todo.ui.ayah

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import tj.app.quran_todo.common.analytics.AnalyticsEvents
import tj.app.quran_todo.common.analytics.AnalyticsParams
import tj.app.quran_todo.common.analytics.AnalyticsValues
import tj.app.quran_todo.common.analytics.AppTelemetry
import tj.app.quran_todo.common.analytics.ReadingTelemetry
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LanguageStorage
import tj.app.quran_todo.common.mushaf.AyahKey
import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.data.database.dao.AyahNoteDao
import tj.app.quran_todo.data.quran.QuranText
import tj.app.quran_todo.data.translation.TranslationChoice
import tj.app.quran_todo.data.translation.TranslationOrigin
import tj.app.quran_todo.data.translation.TranslationReport
import tj.app.quran_todo.hifz.EpochDayTicker
import tj.app.quran_todo.hifz.HifzRepository
import tj.app.quran_todo.hifz.known.AyahSpan
import tj.app.quran_todo.hifz.known.KnownQuick
import tj.app.quran_todo.hifz.known.KnownStrength
import tj.app.quran_todo.hifz.known.KnownUndo
import tj.app.quran_todo.hifz.model.PassageStage
import tj.app.quran_todo.hifz.model.SurahCoverage
import tj.app.quran_todo.ui.bookmarks.BookmarkStore
import tj.app.quran_todo.ui.common.SurahNames
import tj.app.quran_todo.ui.i18n.ReaderCopy
import tj.app.quran_todo.ui.known.KnownController
import tj.app.quran_todo.ui.i18n.readerCopy
import tj.app.quran_todo.ui.i18n.translationCopy
import tj.app.quran_todo.ui.navigation.DeepLink
import tj.app.quran_todo.ui.navigation.DeepLinkKind
import tj.app.quran_todo.ui.navigation.DeepLinkTarget
import tj.app.quran_todo.ui.reader.AyahSchedule
import tj.app.quran_todo.ui.reader.ayahShareText
import tj.app.quran_todo.ui.reader.cutBismillah
import tj.app.quran_todo.ui.share.ShareCardContent
import tj.app.quran_todo.ui.reader.splitBismillah
import tj.app.quran_todo.ui.similar.SimilarStore
import tj.app.quran_todo.ui.state.HomeViewModel
import tj.app.quran_todo.ui.state.SurahViewModel
import tj.app.quran_todo.ui.state.UiPrefs

/** Where an ayah stands in the memorizing: not in the plan, being learned, or learned (its passage is past the 7-day repetition). */
enum class LearnState { NOT_IN_PLAN, LEARNING, LEARNED }

/** What the one ayah sheet shows. [translation] is the text of the QuranEnc (or other) edition exactly as stored. */
@Immutable
data class AyahSheetUi(
    val loaded: Boolean,
    val surah: Int,
    val ayah: Int,
    val surahName: String,
    val arabic: String,
    val translation: String?,
    val translationSource: String?,
    val bookmarked: Boolean,
    val note: String,
    val similarCount: Int,
    val learn: LearnState,
    /** «Повторение через 3 дня», «Трудный аят · Пора повторить»; null when there is nothing to say. */
    val stateLine: String?,
    val stateDue: Boolean,
    /** The QuranEnc page of this ayah in the shown edition (its form for remarks); null when the edition is not from QuranEnc. */
    val reportUrl: String? = null,
    /**
     * Ayahs 1..[ayah] of the surah that "From the start of the surah to this ayah" would add (the ones no passage covers yet): the
     * number in the label «С начала суры до 2:141 · 141 аят» ([KnownCopy.upToAyah]). 0 = all are marked already: the option is off.
     */
    val knownUpToNewAyahs: Int = 0,
)

/** The lines under the title of the sheet: the difficult mark and when the ayah comes back. */
object AyahSheetLines {
    /** When the ayah of [coverage] comes back (the passage that covers it); null when it is not learned. */
    fun scheduleOf(coverage: SurahCoverage?, ayah: Int, today: Int): AyahSchedule? {
        val passage = coverage?.passages?.firstOrNull { ayah in it } ?: return null
        if (passage.stage == PassageStage.OLD) return AyahSchedule.Circle
        val days = (passage.nextDueEpochDay ?: return AyahSchedule.Circle) - today
        return if (days <= 0) AyahSchedule.Due else AyahSchedule.InDays(days)
    }

    /** (text, isDue) for the difficult mark and the schedule, or null when there is nothing to say. */
    fun of(schedule: AyahSchedule?, hard: Boolean, copy: ReaderCopy): Pair<String, Boolean>? {
        val parts = buildList {
            if (hard) add(copy.weakAyah to true)
            when (schedule) {
                AyahSchedule.Circle -> add(copy.inOldCircle to false)
                AyahSchedule.Due -> add(copy.reviewDue to true)
                is AyahSchedule.InDays -> add(copy.reviewIn(schedule.days) to false)
                null -> Unit
            }
        }
        if (parts.isEmpty()) return null
        return parts.joinToString(" · ") { it.first } to parts.any { it.second }
    }

    /** The learning state of [ayah] from the coverage of its surah. */
    fun learnStateOf(coverage: SurahCoverage?, ayah: Int): LearnState = when {
        coverage == null -> LearnState.NOT_IN_PLAN
        ayah in coverage.learnedAyahs -> LearnState.LEARNED
        ayah in coverage.coveredAyahs -> LearnState.LEARNING
        else -> LearnState.NOT_IN_PLAN
    }
}

/** The text of the translation and where it comes from. */
internal class SheetTranslation(val text: String, val source: String, val reportUrl: String? = null)

/** What the sheet reads and writes in the app; the real one is [AppAyahSheetSource], the tests give a fake. */
internal interface AyahSheetSource {
    /** The Arabic text as the database has it (the bismillah line is cut off, the rub el hizb sign stays). */
    val arabic: Flow<String?>
    val translation: Flow<SheetTranslation?>
    val surahName: Flow<String>
    val coverage: Flow<SurahCoverage?>
    val note: Flow<String>
    val similarCount: Flow<Int>
    fun today(): Int
    fun language(): AppLanguage
    suspend fun saveNote(text: String)
    suspend fun learnNext()
    suspend fun markKnown()

    /**
     * Marks this ayah only ([upToAyah] false) or ayahs 1..ayah of the surah ([upToAyah] true) as known and returns the snapshot for
     * "Undo". The default is for sources that cannot undo: it marks the single ayah the old way and returns null.
     */
    suspend fun markKnownSpan(upToAyah: Boolean): KnownUndo? {
        if (!upToAyah) markKnown()
        return null
    }

    suspend fun forget()
}

/** The one view model of the sheet of an ayah, the same for the text, the pages and «Листать». */
class AyahSheetViewModel internal constructor(
    private val surah: Int,
    private val ayah: Int,
    private val source: AyahSheetSource,
    private val bookmarks: BookmarkStore,
    private val known: KnownController? = null,
) : ViewModel() {
    constructor(
        surah: Int,
        ayah: Int,
        home: HomeViewModel,
        surahViewModel: SurahViewModel,
        quranText: QuranText,
        hifz: HifzRepository,
        ticker: EpochDayTicker,
        notes: AyahNoteDao,
        bookmarks: BookmarkStore,
        similar: SimilarStore,
        @Suppress("UNUSED_PARAMETER") uiPrefs: UiPrefs,
        known: KnownController,
    ) : this(surah, ayah, AppAyahSheetSource(surah, ayah, home, surahViewModel, quranText, hifz, ticker, notes, similar), bookmarks, known)

    private val language: AppLanguage get() = source.language()
    private val rawArabic = MutableStateFlow<String?>(null)

    private val content = combine(source.arabic, source.translation, source.surahName) { arabic, translation, name ->
        rawArabic.value = arabic
        Triple(arabic, translation, name)
    }

    private val state = combine(source.coverage, source.note, source.similarCount) { coverage, note, similar -> Triple(coverage, note, similar) }

    private val marked: Flow<Boolean> = bookmarks.bookmarks.map { list -> list.any { it.surah == surah && it.ayah == ayah } }

    val ui: StateFlow<AyahSheetUi> = combine(content, state, marked) { (arabic, translation, name), (coverage, note, similar), bookmarked ->
        val copy = readerCopy(language)
        val line = AyahSheetLines.of(
            schedule = AyahSheetLines.scheduleOf(coverage, ayah, source.today()),
            hard = coverage != null && ayah in coverage.hardAyahs,
            copy = copy,
        )
        AyahSheetUi(
            loaded = arabic != null,
            surah = surah,
            ayah = ayah,
            surahName = name,
            arabic = arabic?.let { splitBismillah(surah, ayah, it) }.orEmpty(),
            translation = translation?.text,
            translationSource = translation?.source,
            bookmarked = bookmarked,
            note = note,
            similarCount = similar,
            learn = AyahSheetLines.learnStateOf(coverage, ayah),
            stateLine = line?.first,
            stateDue = line?.second == true,
            reportUrl = translation?.reportUrl,
            knownUpToNewAyahs = KnownQuick.newAyahsUpTo(surah, ayah, coverage?.coveredAyahs.orEmpty()),
        )
    }.distinctUntilChanged().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        AyahSheetUi(false, surah, ayah, "№ $surah", "", null, null, bookmarks.isBookmarked(surah, ayah), "", 0, LearnState.NOT_IN_PLAN, null, false),
    )

    /** The ribbon of the ayah: set when there is none, taken off when there is one. Returns the new state («Успех» only on `true`). */
    fun toggleBookmark(): Boolean {
        val now = bookmarks.toggle(surah, ayah)
        AppTelemetry.logEvent(
            AnalyticsEvents.BOOKMARK_SET,
            mapOf(AnalyticsParams.SETTING_VALUE to if (now) AnalyticsValues.ON else AnalyticsValues.OFF, AnalyticsParams.SOURCE to AnalyticsValues.PLACE_READER),
        )
        return now
    }

    /** Saves the note of the ayah (a blank text removes it). */
    fun saveNote(text: String) {
        if (text.isNotBlank()) log(AnalyticsValues.AYAH_NOTE_SAVED)
        viewModelScope.launch { guarded { source.saveNote(text) } }
    }

    /** «Учить с этой суры»: the plan has only surahs, so the surah of the ayah is what starts (`hifz.learnNext(surah)`). */
    fun learnFromSurah() {
        viewModelScope.launch { guarded { source.learnNext() } }
    }

    /** «Только этот аят» («Я уже знаю этот аят»). Shows the bar «Отмечено · Отменить» through [KnownController] when there is one. */
    fun markKnown() {
        log(AnalyticsValues.AYAH_MARK_KNOWN)
        viewModelScope.launch { guarded { offerKnown(source.markKnownSpan(upToAyah = false), AnalyticsValues.KNOWN_MODE_AYAH) } }
    }

    /**
     * «С начала суры до этого аята»: ayahs 1..ayah of the surah are marked as known (those not covered yet; the rest keeps its schedule).
     * [AyahSheetUi.knownUpToNewAyahs] is the number for the label. Shows the bar «Отмечено N аятов · Отменить».
     */
    fun markKnownUpTo() {
        log(AnalyticsValues.AYAH_MARK_KNOWN)
        viewModelScope.launch {
            guarded { offerKnown(source.markKnownSpan(upToAyah = true), if (ayah == 1) AnalyticsValues.KNOWN_MODE_AYAH else AnalyticsValues.KNOWN_MODE_UP_TO_AYAH) }
        }
    }

    /** The sheet came on screen with the «Знаю наизусть» choice (the person looked at it): `known_sheet_opened`. */
    fun logKnownSheetOpened() = known?.logSheetOpened(AnalyticsValues.KNOWN_FROM_AYAH_SHEET)

    private fun offerKnown(undo: KnownUndo?, mode: String) {
        if (undo != null) known?.offer(undo, AnalyticsValues.KNOWN_FROM_AYAH_SHEET, mode, KnownStrength.SOLID, circleDays = 0)
    }

    /** «Убрать из выученных». */
    fun forget() {
        log(AnalyticsValues.AYAH_FORGET)
        viewModelScope.launch { guarded { source.forget() } }
    }

    private suspend fun guarded(block: suspend () -> Unit) {
        try {
            block()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            AppTelemetry.logError(throwable = error, context = "ayah_sheet_write_failed")
        }
    }

    /**
     * The text «Поделиться → Текст» and «Копировать» put out: the Arabic of the database, the translation exactly as stored, the reference
     * and, under a translation, its source.
     */
    fun shareText(language: AppLanguage): String {
        val copy = readerCopy(language)
        val current = ui.value
        val arabic = rawArabic.value?.let { cutBismillah(surah, ayah, it) } ?: current.arabic
        val sourceLine = current.translationSource?.takeIf { current.translation != null && it.isNotBlank() }
        return ayahShareText(
            arabic = arabic,
            translation = current.translation,
            quranLabel = copy.quranRef,
            surahNumber = surah,
            ayahNumberInSurah = ayah,
            surahName = current.surahName,
            sourceLine = sourceLine,
        )
    }

    /**
     * «Поделиться → Картинка»: what the card says: the Arabic of the database, the translation exactly as stored (the marks `[n]` stay)
     * and the name of its edition as the source. Null while the Arabic is not loaded.
     */
    fun shareCardContent(): ShareCardContent? {
        val current = ui.value
        val arabic = (rawArabic.value?.let { cutBismillah(surah, ayah, it) } ?: current.arabic).takeIf { it.isNotBlank() } ?: return null
        val translation = current.translation?.takeIf { it.isNotBlank() }
        return ShareCardContent(
            surah = surah,
            from = ayah,
            to = ayah,
            arabic = arabic,
            translation = translation,
            source = current.translationSource?.takeIf { translation != null && it.isNotBlank() },
            surahName = current.surahName.takeIf { it.isNotBlank() },
        )
    }

    /** «Поделиться → Ссылка»: `quranhifz://reader/S/A`. */
    fun shareLink(): String = DeepLink.buildForShare(DeepLinkTarget(DeepLinkKind.READER, surah = surah, ayah = ayah))

    /** An action of the sheet for the telemetry ([AnalyticsValues.AYAH_COPY] ...). */
    fun log(action: String) = log(action, AnalyticsValues.PLACE_READER)

    fun log(action: String, from: String) = ReadingTelemetry.logAyahAction(action, from)
}

/** The real source of the sheet: the loaded Quran, the translation of the chosen edition, the plan, the notes and the similar ayahs. */
internal class AppAyahSheetSource(
    private val surah: Int,
    private val ayah: Int,
    private val home: HomeViewModel,
    private val surahViewModel: SurahViewModel,
    private val quranText: QuranText,
    private val hifz: HifzRepository,
    private val ticker: EpochDayTicker,
    private val notes: AyahNoteDao,
    private val similar: SimilarStore,
) : AyahSheetSource {
    private val global = QuranFacts.firstAyahNumber(surah) + ayah - 1

    override fun language(): AppLanguage = LanguageStorage.getSavedLanguage() ?: LanguageStorage.getDeviceLanguage()

    init {
        // The translation of the surah is asked for once; the readers do the same and share the answer.
        surahViewModel.loadTranslations(surah, language(), QuranFacts.ayahCount(surah))
    }

    // One short read of this ayah, not the whole Quran.
    override val arabic: Flow<String?> = flow { emit(quranText.ayah(surah, ayah)?.text) }
        .distinctUntilChanged()

    override val translation: Flow<SheetTranslation?> = surahViewModel.ayahTranslations
        .map { byGlobal -> byGlobal[global]?.takeIf { it.isNotBlank() }?.let { SheetTranslation(it, translationSourceLine(language()), translationReportUrl(surah, ayah, language())) } }
        .distinctUntilChanged { a, b -> a?.text == b?.text && a?.source == b?.source }

    override val surahName: Flow<String> = home.uiState
        .map { state ->
            val russian = state.surahList.firstOrNull { it.surahNumber == surah }?.name
            SurahNames.displayName(language(), russian, state.chapterNames[surah]?.transliteration, "№ $surah")
        }
        .distinctUntilChanged()

    override val coverage: Flow<SurahCoverage?> = hifz.surahCoverage(surah)
    override val note: Flow<String> = notes.getBySurahNumber(surah).map { list -> list.firstOrNull { it.ayahNumber == global }?.note.orEmpty() }

    override val similarCount: Flow<Int> = similar.index.map { it?.count(AyahKey(surah, ayah)) ?: 0 }

    override fun today(): Int = ticker.day.value

    override suspend fun saveNote(text: String) = surahViewModel.upsertNote(global, surah, text)
    override suspend fun learnNext() = hifz.learnNext(surah, ticker.day.value)
    override suspend fun markKnown() = hifz.markKnown(surah, ayah, ayah, ticker.day.value)

    override suspend fun markKnownSpan(upToAyah: Boolean): KnownUndo =
        hifz.markKnown(listOf(AyahSpan(surah, if (upToAyah) 1 else ayah, ayah)), KnownStrength.SOLID, ticker.day.value)

    override suspend fun forget() = hifz.forget(surah, ayah, ayah)
}

/** The page of the ayah on QuranEnc for the shown edition, where the reader can send a remark to the publisher; null for other origins. */
internal fun translationReportUrl(surah: Int, ayah: Int, language: AppLanguage): String? = try {
    TranslationReport.urlFor(TranslationChoice.selection.editionFor(language), surah, ayah, language)
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (_: Exception) {
    null
}

/** «Рувад · QuranEnc.com · версия 1.0.2»: the edition the person reads and where it comes from, as the terms of QuranEnc ask. */
internal fun translationSourceLine(language: AppLanguage): String {
    val edition = try {
        TranslationChoice.selection.editionFor(language)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        return ""
    }
    val origin = when (edition.origin) {
        TranslationOrigin.QURAN_ENC -> translationCopy(language).quranEnc(null)
        TranslationOrigin.ALQURAN_CLOUD -> "alquran.cloud"
        TranslationOrigin.TANZIL -> "tanzil.net"
        TranslationOrigin.QURAN_COM -> "quran.com"
    }
    return "${edition.name.of(language)} · $origin"
}
