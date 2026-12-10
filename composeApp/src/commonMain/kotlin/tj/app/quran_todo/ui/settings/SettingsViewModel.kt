package tj.app.quran_todo.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import tj.app.quran_todo.common.analytics.AnalyticsValues
import tj.app.quran_todo.common.analytics.AppTelemetry
import tj.app.quran_todo.common.analytics.SettingTelemetry
import tj.app.quran_todo.common.audio.Reciter
import tj.app.quran_todo.common.settings.SettingsChangeNotifier
import tj.app.quran_todo.common.settings.SurahReaderPreferences
import tj.app.quran_todo.hifz.HifzRepository
import tj.app.quran_todo.hifz.backup.BackupCodec
import tj.app.quran_todo.hifz.backup.BackupError
import tj.app.quran_todo.hifz.backup.BackupFile
import tj.app.quran_todo.hifz.backup.BackupFormat
import tj.app.quran_todo.hifz.backup.BackupParse
import tj.app.quran_todo.hifz.backup.BackupPreview
import tj.app.quran_todo.hifz.backup.BackupSettings
import tj.app.quran_todo.ui.bookmarks.Bookmark
import tj.app.quran_todo.ui.bookmarks.BookmarkStore
import tj.app.quran_todo.hifz.backup.VerifiedBackup
import tj.app.quran_todo.hifz.backup.preview
import tj.app.quran_todo.ui.reminder.ReminderController
import tj.app.quran_todo.ui.state.HifzHintMode
import tj.app.quran_todo.ui.state.ReaderLayout
import tj.app.quran_todo.ui.state.UiPrefs

/** Something the screen should tell the person with a toast or an Android screen. */
sealed interface SettingsEvent {
    /** The copy is in the file the person chose. */
    data object ExportSaved : SettingsEvent
    data object ExportFailed : SettingsEvent

    /** The copy is written to a temporary file: the screen opens the system share sheet for [uri]. */
    data class ShareReady(val location: String, val fileName: String) : SettingsEvent

    /** The file the person picked is not accepted ([problem] says why); nothing was changed. */
    data class ImportRejected(val problem: ImportProblem) : SettingsEvent

    /** The data of the phone was replaced by the file. */
    data object ImportDone : SettingsEvent

    /** The replacement failed in the database; it was rolled back and the previous data is as it was. */
    data object ImportFailed : SettingsEvent
}

/** Why a picked file is not accepted; one toast text each. */
enum class ImportProblem { NotABackup, NewerVersion, Corrupted, OutOfRange, Unreadable }

fun BackupError.toProblem(): ImportProblem = when (this) {
    BackupError.NotABackup -> ImportProblem.NotABackup
    is BackupError.NewerVersion -> ImportProblem.NewerVersion
    is BackupError.Corrupted -> ImportProblem.Corrupted
    is BackupError.OutOfRange -> ImportProblem.OutOfRange
}

/** A checked file waiting for the person's "Replace": the dialog shows its [preview]; [replacing] while the transaction runs. */
class ImportPrompt(
    val backup: VerifiedBackup,
    val preview: BackupPreview,
    val replacing: Boolean = false,
) {
    fun copy(replacing: Boolean) = ImportPrompt(backup, preview, replacing)
}

/**
 * State and actions of the settings screen. The shared view models and singletons arrive through the constructor, never through
 * `koinViewModel`, so clearing this ViewModel does not touch them.
 *
 * Language, theme, palette, font and `AppSettings` are changed by the screen through the root's
 * `Local*Setter`s (so the whole UI follows at once); this class owns reader preferences, which have
 * no root state, and the Android-only `UiPrefs`.
 *
 * "Transfer and backup" (task B5): the copy is made from [HifzRepository.exportBackupData] and the settings in force, checked
 * by [BackupCodec.verify] and only then written; an import is read and checked off the main thread, shown to the person as an
 * [ImportPrompt] and replaces the data in one transaction ([HifzRepository.replaceWithBackup]). The settings of the file wait
 * in [pendingSettings] until the screen has applied them through the root's setters.
 */
class SettingsViewModel(
    private val uiPrefs: UiPrefs,
    private val hifz: HifzRepository,
    private val io: TransferFiles,
    private val reminder: ReminderController,
    private val bookmarks: BookmarkStore? = null,
    private val clock: () -> Long = { kotlinx.datetime.Clock.System.now().toEpochMilliseconds() },
) : ViewModel() {

    private val _readerPreferences = MutableStateFlow(SurahReaderPreferences.load())
    val readerPreferences: StateFlow<SurahReaderPreferences> = _readerPreferences.asStateFlow()

    val translationTextSize: StateFlow<Int> = uiPrefs.translationTextSize
    val keepScreenOn: StateFlow<Boolean> = uiPrefs.keepScreenOn
    val hapticsEnabled: StateFlow<Boolean> = uiPrefs.hapticsEnabled
    val reduceMotion: StateFlow<Boolean> = uiPrefs.reduceMotion
    val themeFollowsSystem: StateFlow<Boolean> = uiPrefs.themeFollowsSystem
    val analyticsEnabled: StateFlow<Boolean> = uiPrefs.analyticsEnabled

    /** The person's correction of the Hijri date, -2..2 days (task S). */
    val hijriOffset: StateFlow<Int> = uiPrefs.hijriOffset

    fun setHijriOffset(value: Int) = uiPrefs.setHijriOffset(value)

    /** The bookmarks of a restored file join the ones of this phone. */
    fun mergeBookmarks(list: List<Bookmark>) { bookmarks?.merge(list) }

    /** When a copy was last saved or sent (epoch milliseconds); null if never. */
    val lastExportAt: StateFlow<Long?> = uiPrefs.lastExportAt

    private val _events = MutableSharedFlow<SettingsEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<SettingsEvent> = _events.asSharedFlow()

    private val _importPrompt = MutableStateFlow<ImportPrompt?>(null)

    /** The file waiting for "Replace" (the dialog is shown while this is not null). */
    val importPrompt: StateFlow<ImportPrompt?> = _importPrompt.asStateFlow()

    private val _pendingSettings = MutableStateFlow<BackupSettings?>(null)

    /** Settings of an imported file that the screen has not applied yet. */
    val pendingSettings: StateFlow<BackupSettings?> = _pendingSettings.asStateFlow()

    private val _transferBusy = MutableStateFlow(false)

    /** A copy is being made or a file is being read: the transfer rows ignore taps. */
    val transferBusy: StateFlow<Boolean> = _transferBusy.asStateFlow()

    /** Applies [transform] to the reader preferences, saves them and tells the reader. */
    fun updateReaderPreferences(transform: (SurahReaderPreferences) -> SurahReaderPreferences) {
        val next = transform(_readerPreferences.value)
        val previous = _readerPreferences.value
        if (next == previous) return
        _readerPreferences.value = next
        // Quiet while a backup is restored (see `applyTo`).
        SettingTelemetry.logReaderPreferences(previous, next)
        next.save()
        SettingsChangeNotifier.notifyChanged()
    }

    fun setKeepScreenOn(value: Boolean) = uiPrefs.setKeepScreenOn(value)

    fun setTranslationTextSize(value: Int) = uiPrefs.setTranslationTextSize(value)

    fun setHapticsEnabled(value: Boolean) = uiPrefs.setHapticsEnabled(value)

    fun setReduceMotion(value: Boolean) = uiPrefs.setReduceMotion(value)

    fun setTajweed(value: Boolean) = uiPrefs.setTajweed(value)

    fun setWordMeanings(value: Boolean) = uiPrefs.setWordMeanings(value)

    fun setSimilarMarks(value: Boolean) = uiPrefs.setSimilarMarks(value)

    fun setSimilarMarksMode(key: String) {
        tj.app.quran_todo.common.similar.SimilarMarksMode.fromKey(key)?.let(uiPrefs::setSimilarMarksMode)
    }

    fun setSimilarColorEasyOnly(value: Boolean) = uiPrefs.setSimilarColorEasyOnly(value)

    fun setTafsirSource(key: String) = uiPrefs.setTafsirSource(key)

    fun setHifzHintMode(value: HifzHintMode) = uiPrefs.setHifzHintMode(value)

    fun setLessonAyahRepeats(value: Int) = uiPrefs.setLessonAyahRepeats(value)

    fun setLessonPassageRepeats(value: Int) = uiPrefs.setLessonPassageRepeats(value)

    /**
     * The reminder time and switch of an imported copy. The alarm is planned (or cancelled) at once; the notification permission is
     * not asked here, so a reminder that comes in on, on a phone that never allowed notifications, stays quiet and the reminder
     * section of the screen shows why.
     */
    fun setReminderMinuteOfDay(value: Int) =
        reminder.setMinuteOfDay(value, track = false)

    fun setReminderDays(mask: Int) = reminder.setDays(mask)

    fun setReminderEnabled(value: Boolean) =
        reminder.setEnabled(value, track = false)

    /** "System" in the theme control; picking light or dark goes through the root's mode setter. */
    fun setThemeFollowsSystem(value: Boolean) = uiPrefs.setThemeFollowsSystem(value)

    /** Stores the choice and applies it to Firebase right away (see [UiPrefs.setAnalyticsEnabled]). */
    fun setAnalyticsEnabled(value: Boolean) = uiPrefs.setAnalyticsEnabled(value)

    /** [source] is the `source` of `reading_mode_set`: the settings by default, `restore` when a backup brings the choice back. */
    fun setReaderLayout(value: ReaderLayout, source: String = AnalyticsValues.SOURCE_SETTINGS) = uiPrefs.setReaderLayout(value, source)

    fun setReciter(value: Reciter) = uiPrefs.setReciter(value)

    // ------------------------------------------------------------------------------------------------------------
    // Transfer and backup
    // ------------------------------------------------------------------------------------------------------------

    /** The system picker returned the document the person created for the copy ([location] is null when they cancelled). */
    fun exportToFile(location: String?) {
        if (location == null) return
        runTransfer {
            try {
                val made = makeBackup()
                io.writeText(location, made.text)
                uiPrefs.setLastExportAt(made.exportedAt)
                // The temporary file of an earlier "Send a copy" is not needed any more.
                runCatching { io.clearShareFiles() }
                AppTelemetry.logEvent("backup_exported", mapOf("via" to "file"))
                _events.tryEmit(SettingsEvent.ExportSaved)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                AppTelemetry.logError(throwable = error, context = "backup_export_failed", params = mapOf("via" to "file"))
                _events.tryEmit(SettingsEvent.ExportFailed)
            }
        }
    }

    /** Makes the copy in a temporary file of the cache and asks the screen to open the share sheet for it. */
    fun exportForShare() {
        runTransfer {
            try {
                val made = makeBackup()
                val location = io.createShareFile(made.fileName, made.text)
                uiPrefs.setLastExportAt(made.exportedAt)
                AppTelemetry.logEvent("backup_exported", mapOf("via" to "share"))
                _events.tryEmit(SettingsEvent.ShareReady(location, made.fileName))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                AppTelemetry.logError(throwable = error, context = "backup_export_failed", params = mapOf("via" to "share"))
                _events.tryEmit(SettingsEvent.ExportFailed)
            }
        }
    }

    private class MadeBackup(val text: String, val fileName: String, val exportedAt: Long)

    /** The JSON of the copy of now. A copy that the app itself would refuse to import is never written. */
    private suspend fun makeBackup(): MadeBackup {
        val data = hifz.exportBackupData()
        val exportedAt = clock()
        val file = BackupFile(
            format = BackupFormat.NAME,
            formatVersion = BackupFormat.VERSION,
            appVersion = io.appVersion(),
            exportedAt = exportedAt,
            dbVersion = BackupFormat.DB_VERSION,
            hifz = data.hifz,
            notes = data.notes,
            settings = TransferSettings.collect(uiPrefs, bookmarks = bookmarks?.bookmarks?.value.orEmpty()),
        )
        val text = withContext(Dispatchers.Default) {
            when (val parse = BackupCodec.verify(file)) {
                is BackupParse.Ok -> BackupCodec.encode(parse.backup)
                is BackupParse.Failed -> error("the copy does not verify: ${parse.error}")
            }
        }
        return MadeBackup(text, BackupFormat.fileName(exportedAt), exportedAt)
    }

    /** The system picker returned the file the person chose to restore from ([location] is null when they cancelled). */
    fun importFrom(location: String?) {
        if (location == null) return
        runTransfer {
            try {
                when (val read = io.readText(location)) {
                    ReadOutcome.Unreadable -> _events.tryEmit(SettingsEvent.ImportRejected(ImportProblem.Unreadable))
                    // A file this big is not a copy of ours.
                    ReadOutcome.TooLarge -> _events.tryEmit(SettingsEvent.ImportRejected(ImportProblem.NotABackup))
                    is ReadOutcome.Text -> when (val parse = withContext(Dispatchers.Default) { BackupCodec.decode(read.text) }) {
                        is BackupParse.Failed -> _events.tryEmit(SettingsEvent.ImportRejected(parse.error.toProblem()))
                        is BackupParse.Ok -> _importPrompt.value = ImportPrompt(parse.backup, parse.backup.preview())
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                AppTelemetry.logError(throwable = error, context = "backup_import_read_failed")
                _events.tryEmit(SettingsEvent.ImportRejected(ImportProblem.Unreadable))
            }
        }
    }

    /** "Replace": one transaction. On an error the previous data is as it was, and the settings are not touched. */
    fun confirmReplace() {
        val prompt = _importPrompt.value ?: return
        if (prompt.replacing) return
        _importPrompt.value = prompt.copy(replacing = true)
        viewModelScope.launch {
            try {
                hifz.replaceWithBackup(prompt.backup)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                AppTelemetry.logError(throwable = error, context = "backup_import_failed")
                _importPrompt.value = null
                _events.tryEmit(SettingsEvent.ImportFailed)
                return@launch
            }
            AppTelemetry.logEvent("backup_imported")
            _importPrompt.value = null
            _pendingSettings.value = prompt.backup.settings
            _events.tryEmit(SettingsEvent.ImportDone)
        }
    }

    /** "Cancel" in the dialog. Ignored while the replacement runs. */
    fun dismissImportPrompt() {
        if (_importPrompt.value?.replacing == true) return
        _importPrompt.value = null
    }

    /** The screen applied [pendingSettings] to the app root and the preferences. */
    fun consumePendingSettings() {
        _pendingSettings.value = null
    }

    /** One transfer action at a time: a second tap while the first runs is ignored. */
    private fun runTransfer(block: suspend () -> Unit) {
        if (_transferBusy.value) return
        _transferBusy.value = true
        viewModelScope.launch {
            try {
                block()
            } finally {
                _transferBusy.value = false
            }
        }
    }
}
