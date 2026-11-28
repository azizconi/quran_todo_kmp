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
            TranslationMigration.runQuietly(migration)
            // Step 2 (phase 5): the old defaults give way to the bundled editions; it needs the choices step 1 pinned.
            TranslationMigrationV2.runQuietly(
                TranslationMigrationV2(
                    choices = TranslationChoice.store,
                    readPrevious = UserSettingsStorage::getTranslationPreviousV2Json,
                    writePrevious = UserSettingsStorage::saveTranslationPreviousV2Json,
                    isDone = UserSettingsStorage::isTranslationMigrationV2Done,
                    markDone = { UserSettingsStorage.saveTranslationMigrationV2Done(true) },
                ),
            )
        }
    }
}
