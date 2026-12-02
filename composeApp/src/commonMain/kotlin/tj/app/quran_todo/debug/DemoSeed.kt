package tj.app.quran_todo.debug

import kotlinx.coroutines.flow.first
import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.hifz.EpochDays
import tj.app.quran_todo.hifz.HifzPresets
import tj.app.quran_todo.hifz.HifzRepository
import tj.app.quran_todo.hifz.model.HifzScope
import tj.app.quran_todo.hifz.model.ReviewGrade
import tj.app.quran_todo.khatm.KhatmPlan
import tj.app.quran_todo.ui.features.FeatureId
import tj.app.quran_todo.ui.platform.KeyValueStore
import tj.app.quran_todo.ui.state.UiPrefs

/**
 * DEBUG ONLY, shared by both platforms (iOS `IosDebugSeed`, Android `MainActivity` extra `qhSeedDemo`): passes the onboarding and
 * fills a fresh install with a calm, believable history for store screenshots. The caller says whether it is a debug build
 * ([isDebug]); in any other build every function here does nothing.
 */
object DemoSeed {
    /** Marks the onboarding and every first-run sheet (what's new, update welcome, feature intros) as seen, straight in the prefs file. */
    fun passOnboarding(store: KeyValueStore, isDebug: Boolean) {
        if (!isDebug) return
        store.putBoolean(UiPrefs.KEY_ONBOARDING_COMPLETED, true)
        store.putBoolean(UiPrefs.KEY_WHATS_NEW_SHOWN, true)
        store.putBoolean(UiPrefs.KEY_UPDATE_WELCOME_SHOWN, true)
        store.putString(UiPrefs.KEY_FEATURE_INTROS, FeatureId.entries.joinToString(",") { it.key })
    }

    /** The same through a live [UiPrefs] (its flows follow): for a process whose prefs object already exists. */
    fun passOnboarding(prefs: UiPrefs, isDebug: Boolean) {
        if (!isDebug) return
        prefs.setOnboardingCompleted()
        prefs.setWhatsNewShown()
        prefs.setUpdateWelcomeShown()
        FeatureId.entries.forEach { prefs.markFeatureIntroSeen(it.key) }
    }

    /**
     * Juz Amma at 5 ayahs a day, 105..114 known by heart (OLD), passages learned every few days, a check on most of the last 30
     * days (a few days off), some difficult ayahs. [withKhatm] adds a reading plan; with [ramadanFirstDay] (the epoch day of 1
     * Ramadan, [today] is then about day 18) the plan is the 30-night khatm of the month with 17 juz read. Skips when a plan exists.
     */
    suspend fun seed(
        hifz: HifzRepository,
        isDebug: Boolean,
        withKhatm: Boolean,
        today: Int = EpochDays.now(),
        ramadanFirstDay: Int? = null,
    ) {
        if (!isDebug) return
        if (withKhatm && hifz.khatm().first() == null) {
            if (ramadanFirstDay != null) {
                hifz.saveKhatm(KhatmPlan(startEpochDay = ramadanFirstDay, targetEpochDay = ramadanFirstDay + 29))
                hifz.markKhatmUpTo(RAMADAN_PAGES_READ, today)
            } else {
                hifz.saveKhatm(KhatmPlan(startEpochDay = today - 5, targetEpochDay = today + 24))
                hifz.markKhatmUpTo(40, today)
            }
        }
        if (hifz.plan().first() != null) return

        hifz.setPlan(HifzScope.JUZ_30, HifzPresets.order(HifzScope.JUZ_30), dailyNewAyahs = 5, targetEpochDay = null, manzilDays = 7, today = today - 40)
        for (surah in 105..114) hifz.markKnown(surah, today = today - 60)
        // New passages on past days (five ayahs at a time); the next surah (100) is left for the lesson of today.
        val learned = listOf(
            Triple(104, 1, 5) to 30, Triple(104, 6, 9) to 27, Triple(103, 1, 3) to 24, Triple(102, 1, 5) to 21,
            Triple(102, 6, 8) to 18, Triple(101, 1, 5) to 15, Triple(101, 6, 11) to 12,
        )
        for ((range, ago) in learned) {
            hifz.completeNew(range.first, range.second, range.third, ReviewGrade.GOOD, today = today - ago)
        }
        // A check on most days of the last month (the simplest record the scheduler logs for any day); a few days off.
        val daysOff = setOf(26, 19, 13, 8)
        for (offset in 29 downTo 1) {
            if (offset in daysOff) continue
            val day = today - offset
            val surah = 105 + (offset * 3) % 10
            hifz.logCheck(surah, 1, minOf(5, QuranFacts.ayahCount(surah)), if (offset % 7 == 0) ReviewGrade.HARD else ReviewGrade.GOOD, today = day)
            if (offset % 3 == 0) {
                val second = 105 + (offset * 7 + 4) % 10
                hifz.logCheck(second, 1, QuranFacts.ayahCount(second), ReviewGrade.GOOD, today = day)
            }
            // The passages learned so far come back too.
            for ((range, ago) in learned) {
                if (ago > offset && (ago - offset) % 4 == 0) {
                    hifz.logCheck(range.first, range.second, range.third, if (offset % 9 == 0) ReviewGrade.HARD else ReviewGrade.GOOD, today = day)
                }
            }
        }
        hifz.markHard(114, setOf(2, 3), today = today)
        hifz.markHard(108, setOf(2), today = today)
        hifz.markHard(111, setOf(3, 4), today = today)
        hifz.markHard(105, setOf(3), today = today)
    }

    /** 17 juz of 20 pages: the khatm of the month on the evening of day 18 of Ramadan. */
    private const val RAMADAN_PAGES_READ = 340
}
