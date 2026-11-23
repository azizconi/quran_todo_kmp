package tj.app.quran_todo.data.translation

import kotlinx.coroutines.CancellationException
import tj.app.quran_todo.common.analytics.AppTelemetry
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.code
import tj.app.quran_todo.data.database.dao.AyahTranslationDao

/** How [TranslationMigration.runOnce] ended. */
enum class TranslationMigrationResult {
    /** An earlier start did it: nothing was done. */
    ALREADY_DONE,

    /** The app was installed before: the old default editions were pinned as the choice of the languages that had none. */
    UPDATED_INSTALL,

    /** A first launch: nothing is pinned, the bundled editions are the defaults. */
    NEW_INSTALL,
}

/**
 * The one-time step of the first start after the update that bundles the translations (the flag [isDone] / [markDone] keeps it from
 * running twice).
 *
 * 1. **Pin the old default.** Before, a language showed its default edition (Kuliev, Elmalili, Ayati, Saheeh of Tanzil, Sodiq of
 *    quran.com) without a stored choice; the default is now a bundled QuranEnc edition, so for someone who already used the app the
 *    old edition is written down as their choice (for every language that has none): the text under the ayah does not change without
 *    being asked. A new install pins nothing and shows the bundled editions.
 * 2. **Clean the duplicates.** A bundled edition that was cached in Room (surah by surah, or whole) in a version that is not newer
 *    than the one inside the app is a copy of it: its rows go, and so does its recorded version. A newer downloaded version stays
 *    (it overrides the bundled file).
 *
 * "The app was installed before" ([wasInstalledBefore]) is true when the platform sees a sign of an earlier run (the onboarding is
 * done, a language is saved) or Room holds rows of `ayah_translation`. All of these exist for anybody who used a version with
 * translations, and none of them exists at the first start of a new install: this runs at the start of the app, before the first
 * screen can write any of them.
 */
class TranslationMigration(
    private val choices: TranslationChoiceStore,
    private val versions: TranslationVersions,
    private val bundled: BundledTranslations,
    private val dao: AyahTranslationDao,
    /** Signs of an earlier run that the platform knows (onboarding passed, language saved); Room is asked here. */
    private val wasInstalledBefore: suspend () -> Boolean,
    private val isDone: () -> Boolean,
    private val markDone: () -> Unit,
) {
    suspend fun runOnce(): TranslationMigrationResult {
        if (isDone()) return TranslationMigrationResult.ALREADY_DONE
        bundled.ensureLoaded()
        val existing = wasInstalledBefore() || dao.countsByEdition().isNotEmpty()
        if (existing) pinOldDefaults()
        removeDuplicates()
        markDone()
        return if (existing) TranslationMigrationResult.UPDATED_INSTALL else TranslationMigrationResult.NEW_INSTALL
    }

    private fun pinOldDefaults() {
        val chosen = choices.choices()
        AppLanguage.entries.filter { it.code !in chosen }.forEach { language ->
            choices.select(language, TranslationCatalog.legacyDefaultFor(language))
        }
    }

    private suspend fun removeDuplicates() {
        val inRoom = dao.countsByEdition().map { it.editionKey }.toSet()
        bundled.keys.filter { it in inRoom }.forEach { key ->
            val stored = versions.downloaded(key)
            val inApp = bundled.version(key)
            // No version at hand on either side means the rows cannot be a newer download: they go.
            val newer = stored != null && inApp != null && compareVersions(stored, inApp) > 0
            if (!newer) {
                dao.deleteByLanguage(key)
                dao.deleteNotesByEdition(key)
                versions.forget(key)
            }
        }
    }

    companion object {
        /** Compares dotted versions number by number (`1.0.10` is newer than `1.0.9`); a part that is not a number counts as 0. */
        fun compareVersions(a: String, b: String): Int {
            val left = a.split('.').map { it.toIntOrNull() ?: 0 }
            val right = b.split('.').map { it.toIntOrNull() ?: 0 }
            for (index in 0 until maxOf(left.size, right.size)) {
                val diff = left.getOrElse(index) { 0 }.compareTo(right.getOrElse(index) { 0 })
                if (diff != 0) return diff
            }
            return 0
        }

        /**
         * Runs the step and never throws: a failure goes to the telemetry (no free text) and leaves the flag unset, so that the next
         * start tries again.
         */
        suspend fun runQuietly(migration: TranslationMigration) {
            try {
                migration.runOnce()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                AppTelemetry.logError(throwable = error, context = "translation_migration_failed")
            }
        }
    }
}
