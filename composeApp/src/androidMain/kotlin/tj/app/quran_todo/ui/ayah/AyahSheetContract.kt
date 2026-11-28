package tj.app.quran_todo.ui.ayah

import androidx.compose.runtime.Immutable

/**
 * What the one ayah sheet asks the screen that shows it to do (stage 3, FROZEN contract: the screens that host the sheet and the sheet
 * itself are written against exactly this). The sheet never navigates by itself; every jump is a closure given here.
 *
 * `(Int, Int)` is (surah, ayah in the surah).
 */
@Immutable
data class AyahSheetActions(
    /** «Слушать отсюда»: the audio starts from this ayah. */
    val onListenFrom: (Int, Int) -> Unit,
    /** «Листать отсюда»: opens «Листать» on this ayah. */
    val onScrollFrom: (Int, Int) -> Unit,
    /** «Смысл и тафсир». */
    val onOpenTafsir: (Int, Int) -> Unit,
    /** «Похожие аяты». */
    val onOpenSimilar: (Int, Int) -> Unit,
    /** «Проверить себя отсюда»; null where the host has no recall (the pages, «Листать»). */
    val onCheckFromHere: ((Int, Int) -> Unit)? = null,
    /** «Учить этот аят» when the ayah is in the plan: opens today's lesson. */
    val onOpenLesson: () -> Unit = {},
)
