package tj.app.quran_todo.ui.states

import androidx.compose.runtime.Immutable
import tj.app.quran_todo.ui.ink.InkId

/** The screens that have states of their own (phase 5, decision 6). The text of the Quran in the reader never has a drawing. */
enum class StateScreen {
    TODAY,
    QURAN_LIST,
    BOOKMARKS,
    NOTES,
    SEARCH,
    READER,
    MUSHAF,
    SCROLL,
    TAFSIR,
    MEMORIZE,
    MY_SURAHS,
    PLAN,
    PROGRESS,
    DOWNLOADS,

    /** Any screen that needs the network and has none; the same text everywhere. */
    GENERAL,
}

/** The kinds of state of a screen. */
enum class StateKind {
    EMPTY,
    LOADING,
    FIRST_TIME,
    SUCCESS,
    OFFLINE,
    ERROR,
    PLUS,
    SEASON,
    RETURNING,
}

/** What the one button of a state does; the screen maps it to its own navigation. */
enum class StateAction {
    READ,
    OPEN_AL_FATIHA,
    OPEN_QURAN,
    CLEAR_SEARCH,
    EDIT_SCREEN,
    REVIEW,
    RETRY,
    DOWNLOAD_LATER,
    OPEN_DOWNLOADS,
    DOWNLOAD_FOR_OFFLINE,
    OTHER_TAFSIR,
    MAKE_PLAN,
    START_LESSON,
    REPEAT_MORE,
    NEW_PLAN,
    PICK_SURAHS,
}

/**
 * One state of one screen: what is drawn above the text and what the button does. Exactly one of [ink] (a drawing), [symbol] (an
 * SF Symbol on iOS, with [materialSymbol] as the Material symbol on Android) or nothing. The words are in
 * [tj.app.quran_todo.ui.i18n.StateCopy] under the same screen and kind.
 */
@Immutable
class StateSpec(
    val screen: StateScreen,
    val kind: StateKind,
    val ink: InkId?,
    /** The SF Symbol name (iOS). */
    val symbol: String?,
    /** The name of the Material symbol (Android). */
    val materialSymbol: String?,
    /** The button; null when the state has none. */
    val action: StateAction?,
    /** A second, quieter button (for example "Read as text" next to "Retry"). */
    val secondaryAction: StateAction? = null,
)

/**
 * The catalogue of the states that have a text. The rules of the plan: a drawing belongs to an empty state or to a network error
 * (decision 1); search, an empty Today and the errors of reading get a symbol (decision 5); the reader never has a drawing.
 */
object StateCatalog {
    private fun drawing(screen: StateScreen, kind: StateKind, ink: InkId, action: StateAction?, secondary: StateAction? = null) =
        StateSpec(screen, kind, ink, null, null, action, secondary)

    private fun symbol(
        screen: StateScreen,
        kind: StateKind,
        sf: String,
        material: String,
        action: StateAction?,
        secondary: StateAction? = null,
    ) = StateSpec(screen, kind, null, sf, material, action, secondary)

    private fun plain(screen: StateScreen, kind: StateKind, action: StateAction?) =
        StateSpec(screen, kind, null, null, null, action)

    val all: List<StateSpec> = listOf(
        // Today
        drawing(StateScreen.TODAY, StateKind.FIRST_TIME, InkId.REHAL_ARCH, StateAction.OPEN_AL_FATIHA),
        symbol(StateScreen.TODAY, StateKind.EMPTY, "square.grid.2x2", "grid_view", StateAction.EDIT_SCREEN),
        plain(StateScreen.TODAY, StateKind.SUCCESS, StateAction.READ),
        symbol(StateScreen.TODAY, StateKind.OFFLINE, "wifi.slash", "wifi_off", StateAction.OPEN_DOWNLOADS),
        plain(StateScreen.TODAY, StateKind.RETURNING, StateAction.REVIEW),
        // The Quran list, bookmarks, notes, search
        symbol(StateScreen.QURAN_LIST, StateKind.OFFLINE, "arrow.down.circle.fill", "download_done", null),
        drawing(StateScreen.BOOKMARKS, StateKind.EMPTY, InkId.BOOK_RIBBON, StateAction.OPEN_AL_FATIHA),
        drawing(StateScreen.NOTES, StateKind.EMPTY, InkId.BOOK_QALAM, StateAction.OPEN_QURAN),
        symbol(StateScreen.SEARCH, StateKind.EMPTY, "magnifyingglass", "search", StateAction.CLEAR_SEARCH),
        // Reading: symbols only, never a drawing over the text
        symbol(StateScreen.MUSHAF, StateKind.ERROR, "exclamationmark.arrow.circlepath", "sync_problem", StateAction.RETRY, StateAction.READ),
        symbol(StateScreen.READER, StateKind.OFFLINE, "arrow.down.circle", "download", StateAction.DOWNLOAD_LATER),
        drawing(StateScreen.SCROLL, StateKind.SUCCESS, InkId.HORIZON, null),
        // Tafsir
        drawing(StateScreen.TAFSIR, StateKind.EMPTY, InkId.OPEN_BOOK, StateAction.OTHER_TAFSIR),
        // "Try again" first, "Download the tafsir for later" second (mockup Offline).
        drawing(StateScreen.TAFSIR, StateKind.OFFLINE, InkId.LANTERN, StateAction.RETRY, StateAction.DOWNLOAD_FOR_OFFLINE),
        // Memorize, my surahs, plan, progress
        drawing(StateScreen.MEMORIZE, StateKind.EMPTY, InkId.REHAL_ARCH, StateAction.MAKE_PLAN),
        drawing(StateScreen.MEMORIZE, StateKind.SUCCESS, InkId.ARCH_GOLD, StateAction.REPEAT_MORE),
        plain(StateScreen.MEMORIZE, StateKind.RETURNING, StateAction.START_LESSON),
        drawing(StateScreen.MY_SURAHS, StateKind.EMPTY, InkId.SHELF, StateAction.START_LESSON),
        drawing(StateScreen.PLAN, StateKind.EMPTY, InkId.REHAL_ARCH, StateAction.MAKE_PLAN),
        drawing(StateScreen.PLAN, StateKind.SUCCESS, InkId.ARCH_GOLD, StateAction.NEW_PLAN),
        drawing(StateScreen.PROGRESS, StateKind.EMPTY, InkId.HORIZON, StateAction.START_LESSON),
        // Downloads
        drawing(StateScreen.DOWNLOADS, StateKind.EMPTY, InkId.CHEST, StateAction.PICK_SURAHS),
        symbol(StateScreen.DOWNLOADS, StateKind.ERROR, "exclamationmark.triangle", "error", StateAction.RETRY),
        // Any screen: no network, a general error
        drawing(StateScreen.GENERAL, StateKind.OFFLINE, InkId.LANTERN, StateAction.RETRY),
        symbol(StateScreen.GENERAL, StateKind.ERROR, "exclamationmark.triangle", "error", StateAction.RETRY),
    )

    private val bySlot: Map<Pair<StateScreen, StateKind>, StateSpec> = all.associateBy { it.screen to it.kind }

    /** The state of [screen] and [kind]; null when the pair has none (the screen then shows nothing special). */
    fun spec(screen: StateScreen, kind: StateKind): StateSpec? = bySlot[screen to kind]
}
