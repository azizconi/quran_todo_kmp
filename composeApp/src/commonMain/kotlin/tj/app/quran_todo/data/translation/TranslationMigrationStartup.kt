package tj.app.quran_todo.data.translation

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import tj.app.quran_todo.common.i18n.LanguageStorage
import tj.app.quran_todo.common.settings.UserSettingsStorage
import tj.app.quran_todo.data.database.dao.AyahTranslationDao

/**
 * Starts [TranslationMigration] in the background when the app starts (Android: `QuranTodoApplication`, iOS: `InitKoinIos`). It is
 * safe to start on every launch: once the flag is set it does nothing. It has to start before the first screen can save a language
 * or finish the onboarding, which is why it is called right after Koin.
 */
object TranslationMigrationStartup {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** [onboardingCompleted] is the flag of the platform (its preferences file); the saved language is read here. */
    fun start(dao: () -> AyahTranslationDao, onboardingCompleted: () -> Boolean) {
        scope.launch {
            val migration = TranslationMigration(
                choices = TranslationChoice.store,
                versions = TranslationVersions.shared,
                bundled = BundledTranslations.shared,
                dao = dao(),
                wasInstalledBefore = { onboardingCompleted() || LanguageStorage.getSavedLanguage() != null },
                isDone = UserSettingsStorage::isTranslationMigrationDone,
                markDone = { UserSettingsStorage.saveTranslationMigrationDone(true) },
            )
            runInOrder(
                step1 = { TranslationMigration.runQuietly(migration) },
                step1Done = UserSettingsStorage::isTranslationMigrationDone,
                // Step 2 (phase 5): the old defaults give way to the bundled editions; it needs the choices step 1 pinned.
                step2 = {
                    TranslationMigrationV2.runQuietly(
                        TranslationMigrationV2(
                            choices = TranslationChoice.store,
                            readPrevious = UserSettingsStorage::getTranslationPreviousV2Json,
                            writePrevious = UserSettingsStorage::saveTranslationPreviousV2Json,
                            isDone = UserSettingsStorage::isTranslationMigrationV2Done,
                            markDone = { UserSettingsStorage.saveTranslationMigrationV2Done(true) },
                        ),
                    )
                },
            )
        }
    }

    /**
     * Runs [step1], then [step2] only when [step1Done] says the first step succeeded (its flag is set). Step 2 moves the choices that
     * step 1 pinned; started after a failed step 1 it would find nothing to move, be marked done, and leave the old edition pinned for
     * good. A failed step 1 therefore leaves both flags unset, and the next start tries both again. Returns whether step 2 ran.
     */
    internal suspend fun runInOrder(step1: suspend () -> Unit, step1Done: () -> Boolean, step2: () -> Unit): Boolean {
        step1()
        if (!step1Done()) return false
        step2()
        return true
    }
}
