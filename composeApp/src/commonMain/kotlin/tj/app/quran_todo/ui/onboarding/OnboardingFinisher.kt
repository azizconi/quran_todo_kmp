package tj.app.quran_todo.ui.onboarding

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import tj.app.quran_todo.hifz.HifzRepository
import tj.app.quran_todo.hifz.schedule.Manzil
import tj.app.quran_todo.ui.today.Goal

/**
 * What the screen settings of the last step write (phase 4): the chosen [goals], the measure of each of them, and whether the Today
 * tab is shown. The measures of goals that were not chosen are not written (their defaults stay).
 */
data class ScreenCommit(
    val goals: Set<Goal>,
    val pages: Int,
    val ayahs: Int,
    val minutes: Int,
    val todayVisible: Boolean,
)

/** Everything the last screen writes. [plan] is null when the goal Memorize is not chosen: no plan is made. [screen] is null in a commit without the screen settings. */
data class OnboardingCommit(
    val known: List<Int>,
    val plan: PlanToSave?,
    val screen: ScreenCommit? = null,
)

/** What came of pressing the last button. */
sealed interface FinishResult {
    /** All written (or, for a repeated press, was written before): the screen leaves. */
    data object Done : FinishResult

    /** A write failed: nothing is marked as finished, the screen stays and the button works again. */
    data class Failed(val error: Throwable) : FinishResult

    /** The first press is still writing: this one does nothing. */
    data object Busy : FinishResult
}

/**
 * The only place the onboarding writes the memorization progress (the model rule: the UI writes only through [HifzRepository]),
 * and only from the last screen. In one coroutine, in this order:
 *
 *  1. `markKnown` for each known surah (a whole surah; the ones already covered are left alone by the repository);
 *  2. `setPlan`, with the length of the circle of the old suggested for what was just marked: the weight of the OLD passages
 *     (`oldWeight()`, read after `markKnown`) goes through [Manzil.suggestedDays], so a person who knows a lot does not start
 *     with a week-long circle that takes an hour a day ([PlanToSave.manzilDays] is only the fallback of a plan made without
 *     this step and is not used here);
 *  3. [writeScreen]: the goals, the measures, the Today tab and the cards (only when the commit has a [OnboardingCommit.screen]);
 *  4. the "onboarding passed" flag ([markPassed]);
 *
 * and then the caller navigates. A failure at any point is reported and nothing after it runs; pressing again repeats the whole
 * sequence, which is safe because every step is idempotent. Once it has succeeded, further presses return [FinishResult.Done]
 * without writing again, and a press during a running write returns [FinishResult.Busy].
 */
class OnboardingFinisher(
    private val hifz: HifzRepository,
    /** Writes the screen settings; repeating it is safe (it only sets values). Runs after the plan and before [markPassed]. */
    private val writeScreen: (ScreenCommit) -> Unit = {},
    private val markPassed: () -> Unit,
) {
    private var running = false
    private var finished = false

    suspend fun finish(commit: OnboardingCommit, today: Int): FinishResult {
        if (finished) return FinishResult.Done
        if (running) return FinishResult.Busy
        running = true
        return try {
            commit.known.forEach { surah -> hifz.markKnown(surah = surah, today = today) }
            commit.plan?.let { plan ->
                val manzilDays = Manzil.suggestedDays(hifz.oldWeight().first())
                hifz.setPlan(
                    scope = plan.scope,
                    surahOrder = plan.surahOrder,
                    dailyNewAyahs = plan.dailyNewAyahs,
                    targetEpochDay = plan.targetEpochDay,
                    manzilDays = manzilDays,
                    today = today,
                )
            }
            commit.screen?.let(writeScreen)
            markPassed()
            finished = true
            FinishResult.Done
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            FinishResult.Failed(error)
        } finally {
            running = false
        }
    }
}
