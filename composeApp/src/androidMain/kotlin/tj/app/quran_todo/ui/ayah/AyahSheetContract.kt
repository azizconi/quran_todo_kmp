package tj.app.quran_todo.ui.ayah

import androidx.compose.runtime.Immutable
import tj.app.quran_todo.ui.mushaf.MemoryEnd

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
    /** The pages: «По памяти отсюда» replaces the text of [onCheckFromHere] (null: the reader's own «Проверьте себя отсюда»). */
    val checkFromHereLabel: String? = null,
    /** The tap event of that row (null: the learn page's own). */
    val checkFromHereEvent: String? = null,
    /** The pages: «По памяти отсюда» as a row of its own, the session starts at exactly this ayah (null: no such row). */
    val memoryFromHere: MemoryFromHere? = null,
    /** «Учить этот аят» when the ayah is in the plan: opens today's lesson. */
    val onOpenLesson: () -> Unit = {},
)

/** «По памяти отсюда» in the ayah sheet: the row's [label], the [ends] to choose from with their labels, and [start] (surah, ayah, end). */
@Immutable
data class MemoryFromHere(
    val label: String,
    val ends: List<Pair<MemoryEnd, String>>,
    val start: (Int, Int, MemoryEnd) -> Unit,
)
