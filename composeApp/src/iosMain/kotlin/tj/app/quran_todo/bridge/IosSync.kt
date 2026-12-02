package tj.app.quran_todo.bridge

import kotlinx.coroutines.flow.Flow
import org.koin.mp.KoinPlatform
import tj.app.quran_todo.hifz.EpochDays
import tj.app.quran_todo.hifz.HifzRepository
import tj.app.quran_todo.sync.SyncEngine
import tj.app.quran_todo.sync.SyncKeyValueStore
import tj.app.quran_todo.ui.state.UiPrefs

/**
 * iCloud sync for the Swift side (task M): builds the [SyncEngine] over the two stores that Swift implements (the iCloud key-value store
 * and a local record in `UserDefaults`) and the shared database.
 */
object IosSync {
    fun engine(remote: SyncKeyValueStore, local: SyncKeyValueStore, appVersion: String): SyncEngine {
        val koin = KoinPlatform.getKoin()
        return SyncEngine(
            remote = remote,
            local = local,
            hifz = koin.get<HifzRepository>(),
            uiPrefs = koin.get<UiPrefs>(),
            appVersion = { appVersion },
        )
    }

    /** Emits a few seconds after the progress or the khatm changed. */
    fun changes(engine: SyncEngine): Flow<Unit> = engine.changes { EpochDays.now() }
}
